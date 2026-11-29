package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlin.math.ln
import com.zilo1002.cangxia.data.Note

/** Phone pile sits on a white tabletop; retain the tilted reference pose when it fits. */
internal const val STACK_PILE_ROTATION_X_DEGREES = 35f
internal const val STACK_PILE_ROTATION_Z_DEGREES = 6f
internal const val STACK_PILE_CAMERA_DISTANCE_DP = 1800f
internal const val STACK_PILE_VIEWPORT_FRACTION = .78f
internal const val STACK_PILE_WIDTH_FRACTION = .92f
internal const val STACK_PILE_LEFT_INSET_DP = 8f
internal const val STACK_PILE_TOP_INSET_DP = 8f
internal const val STACK_ENVELOPE_SLOT_HEIGHT_DP = 184f
internal const val STACK_ENVELOPE_ART_HEIGHT_DP = 176f
internal const val STACK_ENVELOPE_OVERLAP_DP = 58f
internal const val STACK_ENVELOPE_MIN_TOUCH_BAND_DP = 72f
internal const val STACK_ENVELOPE_COMPRESSION_PER_E_FOLD_DP = 6.4f
internal const val STACK_ENVELOPE_PULL_DISTANCE_DP = 82f

/** A pulled envelope rises above every resting envelope, regardless of its pile index. */
internal fun stackEnvelopeZIndex(noteCount: Int, index: Int, isPulling: Boolean): Float =
    if (isPulling) noteCount.toFloat() + 10f else (noteCount - index).toFloat()

/** Animation state is keyed by the stable note ID rendered by the envelope. */
internal fun stackEnvelopeIsPulling(noteId: Long, pullingNoteId: Long?): Boolean = noteId == pullingNoteId

/** Positive Y is toward the lower/front edge of the tabletop; negative Y retreats up the screen. */
internal fun stackEnvelopePullTranslationYDp(progress: Float): Float =
    STACK_ENVELOPE_PULL_DISTANCE_DP * progress.coerceIn(0f, 1f)

/**
 * Reduce the layer pitch logarithmically as the archive grows, without a total pile-height cap.
 * Keep at least a 72dp exposed band so older envelopes remain individually tappable; the LazyColumn
 * continues to scroll for arbitrarily large collections.
 */
internal fun stackEnvelopeOverlapDp(noteCount: Int): Float {
    val count = noteCount.coerceAtLeast(1).toFloat()
    val initialPitch = STACK_ENVELOPE_SLOT_HEIGHT_DP - STACK_ENVELOPE_OVERLAP_DP
    val pitch = (initialPitch - ln(count) * STACK_ENVELOPE_COMPRESSION_PER_E_FOLD_DP)
        .coerceAtLeast(STACK_ENVELOPE_MIN_TOUCH_BAND_DP)
    return STACK_ENVELOPE_SLOT_HEIGHT_DP - pitch
}

/** Exposed visual/touch band as a fraction of the envelope artwork for this collection size. */
internal fun stackEnvelopeVisibleFraction(noteCount: Int): Float =
    ((STACK_ENVELOPE_SLOT_HEIGHT_DP - stackEnvelopeOverlapDp(noteCount)) / STACK_ENVELOPE_ART_HEIGHT_DP)
        .coerceIn(0f, 1f)

/** Slight horizontal progression gives the pile the reference's diagonal, layered edge. */
internal fun stackEnvelopeDiagonalOffsetDp(index: Int): Float = index.coerceAtLeast(0).coerceAtMost(8) * 3f

/** The physical envelope pile stays newest-first while each envelope remains independently tappable. */
internal fun envelopeStackNotes(notes: List<Note>): List<Note> = notes.sortedByDescending { it.createdAt }

internal fun selectEnvelopeStackNote(notes: List<Note>, noteId: Long): Note? =
    notes.firstOrNull { it.id == noteId }

/** The visible/hit-tested LazyColumn item index maps directly to that real record, never a random pick. */
internal fun envelopeStackNoteAtPosition(notes: List<Note>, hitTestedIndex: Int): Note? =
    notes.getOrNull(hitTestedIndex)
