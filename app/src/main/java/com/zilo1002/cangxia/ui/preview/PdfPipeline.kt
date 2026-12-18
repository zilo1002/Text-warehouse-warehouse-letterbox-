package com.zilo1002.cangxia.ui.preview

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger

/** 2.3.2: what a PDF job ended with. */
sealed interface PdfResult<out T> {
    data class Done<T>(val value: T) : PdfResult<T>
    /** A newer live page (or 预览 / 导出) was asked for before this live page was finished; keep the one shown. */
    data object Superseded : PdfResult<Nothing>
    data class Failed(val error: Throwable) : PdfResult<Nothing>
}

/** 2.3.2: 预览 / 导出 took longer than its limit. */
class PdfTimeoutException : RuntimeException("timeout")

/**
 * 2.3.2: runs the options sheet's live first page and 预览 / 导出 one at a time.
 *
 * 2.3.1 cancelled jobs by interrupting their thread and shared one generation counter between the live page and 预览:
 * a cancelled or stale live page wiped the page already shown, a thread interrupt surfaced as a CancellationException
 * that was swallowed (the page stayed 「…」), and the 25 s limit gave up silently. Now:
 *  - a newer live page only stops an older *live page* (at its next page break) — 预览 / 导出 is never stopped by one;
 *  - 预览 / 导出 stops a live page still drawing, then runs; it ends Done, or Failed with the real error;
 *  - nothing interrupts threads; cancelling the caller's coroutine stops the job at its next page break.
 */
class PdfPipeline(private val dispatcher: CoroutineDispatcher = Dispatchers.IO, private val thumbTimeoutMs: Long = PdfJobs.THUMB_TIMEOUT_MS) {
    private val mutex = Mutex()
    private val thumbTicket = AtomicInteger(0)

    private class Superseded : RuntimeException("newer PDF wanted")

    /** The live first page. [block] gets a checkpoint to call between pages. */
    suspend fun <T> thumb(block: (checkpoint: () -> Unit) -> T): PdfResult<T> {
        val ticket = thumbTicket.incrementAndGet()
        // The live page gives up after [thumbTimeoutMs] instead of holding the pipeline (2.3.2 dropped this limit,
        // so a long letter's live page could block paper/column switches and the preview button for a long time).
        return withTimeoutOrNull(thumbTimeoutMs) { run({ if (ticket != thumbTicket.get()) throw Superseded() }, block) }
            ?: PdfResult.Failed(PdfTimeoutException())
    }

    /** 预览 / 导出: never superseded; gives up after [timeoutMs] with [PdfTimeoutException]. */
    suspend fun <T> export(timeoutMs: Long, block: (checkpoint: () -> Unit) -> T): PdfResult<T> {
        thumbTicket.incrementAndGet()
        return try {
            withTimeout(timeoutMs) { run({}, block) }
        } catch (e: TimeoutCancellationException) {
            PdfResult.Failed(PdfTimeoutException())
        }
    }

    private suspend fun <T> run(stale: () -> Unit, block: (checkpoint: () -> Unit) -> T): PdfResult<T> {
        val job = currentCoroutineContext()[Job]
        return try {
            mutex.withLock {
                stale()
                withContext(dispatcher) {
                    PdfResult.Done(block {
                        if (job != null && !job.isActive) throw CancellationException("PDF job cancelled")
                        stale()
                    })
                }
            }
        } catch (e: Superseded) {
            PdfResult.Superseded
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            PdfResult.Failed(e)
        }
    }

    companion object {
        /** A short reason for a toast: the error's message, or its type when it has none. */
        fun shortReason(e: Throwable): String {
            val root = generateSequence(e) { it.cause?.takeIf { c -> c !== it } }.last()
            val msg = (e.message ?: root.message)?.trim()?.takeIf { it.isNotEmpty() }
            return (msg ?: (root::class.java.simpleName.ifEmpty { "Error" })).take(80)
        }
    }
}
