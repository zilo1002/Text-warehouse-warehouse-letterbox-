package com.zilo1002.cangxia.ui.preview

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.3.2: the options sheet's live page, an option change and 预览, in the order the sheet asks for them. */
class PdfPipelineTest {
    /** A fake PDF job: [pages] pages of [msPerPage], a checkpoint between pages. */
    private fun job(tag: String, pages: Int = 6, msPerPage: Long = 30): (() -> Unit) -> String = { checkpoint ->
        repeat(pages) { checkpoint(); Thread.sleep(msPerPage) }
        tag
    }

    @Test
    fun thumbThenOptionChangeThenPreviewEndsWithPreview() = runBlocking {
        val pipeline = PdfPipeline(Dispatchers.IO)
        val first = async { pipeline.thumb(job("thumb-1")) }
        delay(40)
        // 分栏 changed: the sheet cancels the first live page and asks for another.
        first.cancel()
        val second = async { pipeline.thumb(job("thumb-2")) }
        delay(40)
        // 预览 while the second live page is still drawing.
        val preview = pipeline.export(10_000) { cp -> job("preview")(cp) }
        assertEquals(PdfResult.Done("preview"), preview)
        assertEquals(PdfResult.Superseded, second.await())
        // The sheet asks again after coming back: works.
        assertEquals(PdfResult.Done("thumb-3"), pipeline.thumb(job("thumb-3")))
    }

    @Test
    fun newerThumbStopsOlderOneButStillRenders() = runBlocking {
        val pipeline = PdfPipeline(Dispatchers.IO)
        val a = async { pipeline.thumb(job("a")) }
        delay(20)
        val b = async { pipeline.thumb(job("b")) }
        assertEquals(PdfResult.Superseded, a.await())
        assertEquals(PdfResult.Done("b"), b.await())
    }

    @Test
    fun failureCarriesItsReason() = runBlocking {
        val pipeline = PdfPipeline(Dispatchers.IO)
        val r = pipeline.export(10_000) { error("boom") }
        assertTrue(r is PdfResult.Failed)
        assertEquals("boom", PdfPipeline.shortReason((r as PdfResult.Failed).error))
        val t = pipeline.export(50) { cp -> job("slow", pages = 50, msPerPage = 20)(cp) }
        assertTrue((t as PdfResult.Failed).error is PdfTimeoutException)
    }

    @Test
    fun thumbTimesOutInsteadOfHoldingThePipeline() = runBlocking {
        val pipeline = PdfPipeline(Dispatchers.IO, thumbTimeoutMs = 50)
        val started = System.nanoTime()
        val r = pipeline.thumb { cp -> job("slow-thumb", pages = 50, msPerPage = 20)(cp) }
        assertTrue(r is PdfResult.Failed)
        assertTrue((r as PdfResult.Failed).error is PdfTimeoutException)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue("thumb took ${elapsedMs} ms", elapsedMs < 5_000)
    }
}
