package com.zilo1002.cangxia.ui.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaneLayoutTest {
    private fun decide(w: Float, h: Float, prefer: Boolean = true, hinge: HingeInfo? = null) =
        decidePaneLayout(widthClassFor(w), heightClassFor(h), w, h, prefer, hinge)

    @Test
    fun sizeClassesFollowMaterialBreakpoints() {
        assertEquals(WidthClass.COMPACT, widthClassFor(411f))
        assertEquals(WidthClass.MEDIUM, widthClassFor(600f))
        assertEquals(WidthClass.MEDIUM, widthClassFor(839f))
        assertEquals(WidthClass.EXPANDED, widthClassFor(840f))
        assertEquals(HeightClass.COMPACT, heightClassFor(411f))
        assertEquals(HeightClass.MEDIUM, heightClassFor(480f))
        assertEquals(HeightClass.EXPANDED, heightClassFor(900f))
    }

    @Test
    fun phonePortraitIsSingleWithoutToggle() {
        val layout = decide(411f, 891f)
        assertEquals(PaneArrangement.SINGLE, layout.arrangement)
        assertFalse(layout.toggleVisible)
        assertEquals(Span(0f, 411f), layout.first)
        assertNull(layout.second)
    }

    @Test
    fun phoneLandscapeStaysSingleEvenThoughWide() {
        // 891 dp wide is "expanded" width, but only 411 dp tall: two panes would be cramped.
        val layout = decide(891f, 411f)
        assertEquals(PaneArrangement.SINGLE, layout.arrangement)
        assertFalse(layout.toggleVisible)
    }

    @Test
    fun tabletLandscapeDefaultsToTwoPanesWithCappedListWidth() {
        val layout = decide(1280f, 800f)
        assertEquals(PaneArrangement.SIDE_BY_SIDE, layout.arrangement)
        assertTrue(layout.toggleVisible)
        assertEquals(Span(0f, PaneRules.LIST_PANE_MAX_DP), layout.first)
        assertEquals(Span(PaneRules.LIST_PANE_MAX_DP, 1280f), layout.second)
        assertFalse(layout.hingeAligned)
    }

    @Test
    fun userChoiceListOnlyKeepsOnePaneButStillOffersToggle() {
        val layout = decide(1280f, 800f, prefer = false)
        assertEquals(PaneArrangement.SINGLE, layout.arrangement)
        assertTrue(layout.toggleVisible)
        assertEquals(Span(0f, 1280f), layout.first)
    }

    @Test
    fun mediumWidthSplitsOnlyWhenWideEnough() {
        assertEquals(PaneArrangement.SINGLE, decide(640f, 900f).arrangement)
        assertFalse(decide(640f, 900f).toggleVisible)
        val tabletPortrait = decide(800f, 1280f)
        assertEquals(PaneArrangement.SIDE_BY_SIDE, tabletPortrait.arrangement)
        assertEquals(Span(0f, 320f), tabletPortrait.first) // 40% of 800, at least 320
    }

    @Test
    fun listPaneWidthIsClamped() {
        assertEquals(320f, listPaneWidthDp(700f))
        assertEquals(360f, listPaneWidthDp(900f))
        assertEquals(420f, listPaneWidthDp(1800f))
    }

    @Test
    fun separatingVerticalFoldAlignsPanesToTheHinge() {
        // Half-opened book posture on a medium-width foldable: the fold itself makes two panes natural.
        val hinge = HingeInfo(HingeOrientation.VERTICAL, 336f, 336f, separating = true, occluding = false)
        val layout = decide(673f, 841f, hinge = hinge)
        assertEquals(PaneArrangement.SIDE_BY_SIDE, layout.arrangement)
        assertTrue(layout.hingeAligned)
        assertEquals(Span(0f, 336f), layout.first)
        assertEquals(Span(336f, 673f), layout.second)
    }

    @Test
    fun dualScreenOccludingHingeNeverHoldsContent() {
        val hinge = HingeInfo(HingeOrientation.VERTICAL, 540f, 566f, separating = true, occluding = true)
        val two = decide(1106f, 720f, hinge = hinge)
        assertEquals(Span(0f, 540f), two.first)
        assertEquals(Span(566f, 1106f), two.second)
        val single = decide(1106f, 720f, prefer = false, hinge = hinge)
        assertEquals(PaneArrangement.SINGLE, single.arrangement)
        assertTrue(single.toggleVisible)
        assertTrue(single.first.end <= 540f || single.first.start >= 566f)
    }

    @Test
    fun flatFoldIsIgnored() {
        // A fully opened foldable reports a non-separating fold: lay out like a tablet.
        val hinge = HingeInfo(HingeOrientation.VERTICAL, 423f, 423f, separating = false, occluding = false)
        val layout = decide(846f, 700f, hinge = hinge)
        assertEquals(PaneArrangement.SIDE_BY_SIDE, layout.arrangement)
        assertFalse(layout.hingeAligned)
        assertEquals(Span(0f, 338.4f).end, layout.first.end, 0.01f)
    }

    @Test
    fun hingeTooCloseToAnEdgeFallsBackToPlainSplit() {
        val hinge = HingeInfo(HingeOrientation.VERTICAL, 100f, 100f, separating = true, occluding = false)
        val layout = decide(1000f, 800f, hinge = hinge)
        assertEquals(PaneArrangement.SIDE_BY_SIDE, layout.arrangement)
        assertFalse(layout.hingeAligned)
    }

    @Test
    fun tabletopPostureStacksReaderAboveListAtTheFold() {
        val hinge = HingeInfo(HingeOrientation.HORIZONTAL, 380f, 380f, separating = true, occluding = false)
        val layout = decide(846f, 760f, hinge = hinge)
        assertEquals(PaneArrangement.STACKED, layout.arrangement)
        assertEquals(Span(0f, 380f), layout.first)
        assertEquals(Span(380f, 760f), layout.second)
        assertTrue(layout.toggleVisible)
        // With 仅列表 chosen, the same posture is a plain single pane (the fold isn't occluding).
        assertEquals(PaneArrangement.SINGLE, decide(846f, 760f, prefer = false, hinge = hinge).arrangement)
    }

    @Test
    fun flipPhoneTabletopStaysSingle() {
        val hinge = HingeInfo(HingeOrientation.HORIZONTAL, 370f, 370f, separating = true, occluding = false)
        val layout = decide(412f, 740f, hinge = hinge)
        assertEquals(PaneArrangement.SINGLE, layout.arrangement)
        assertFalse(layout.toggleVisible)
    }

    @Test
    fun occludingHorizontalHingeKeepsSinglePaneOnTheLargerSide() {
        val hinge = HingeInfo(HingeOrientation.HORIZONTAL, 400f, 430f, separating = true, occluding = true)
        val layout = decide(540f, 900f, hinge = hinge)
        assertEquals(PaneArrangement.SINGLE, layout.arrangement)
        assertFalse(layout.singleAlongX)
        assertEquals(Span(430f, 900f), layout.first)
    }
}
