package com.zilo1002.cangxia.data

/**
 * 2.5.1.2 timeline weather/place source: the writer picks where the timeline's weather+place
 * line gets its place from — the phone's own position (only after they tap it on and grant
 * permission), or a place they typed by hand (resolved once to coordinates and kept on this
 * device). A hand-entered choice wins while it stands; switching back to the phone clears it.
 * Notes' own saved location/weather stays a fallback only when neither source produced a place.
 * Pure rules (persisted storage lives in [DevicePlaceStore]); unit-tested.
 */
enum class TimelinePlaceSource { DEVICE, MANUAL }

/** The writer's current timeline place choice; [manual] is the stored hand-entered place, if any. */
data class TimelinePlaceChoice(
    val source: TimelinePlaceSource = TimelinePlaceSource.DEVICE,
    val manual: PhotoLocation? = null,
) {
    /** A manual choice counts only with a name and real coordinates (0,0 is no place). */
    val hasManual: Boolean
        get() = source == TimelinePlaceSource.MANUAL && manual != null &&
            manual.name.isNotBlank() && (manual.lat != 0.0 || manual.lng != 0.0)
}

/** What one timeline group header shows under its label. */
enum class TimelinePlaceRowMode {
    /** A weather+place (or place-only) line from the chosen source / note fallback. */
    LINE,

    /** No place from any source: the header area instead offers the tappable enable/choose row. */
    ENABLE_PROMPT,
}

object TimelinePlaceLogic {
    /** The place the weather is looked up for: manual first, then the phone (when enabled). */
    fun effective(
        choice: TimelinePlaceChoice,
        devicePlace: PhotoLocation?,
        deviceEnabled: Boolean,
    ): PhotoLocation? = when {
        choice.hasManual -> choice.manual
        deviceEnabled -> devicePlace
        else -> null
    }

    /** LINE when the chosen source has a place, or when any note fallback exists (the caller
     *  passes [hasNoteFallback] from the group's notes); otherwise the enable/choose prompt. */
    fun rowMode(
        choice: TimelinePlaceChoice,
        devicePlace: PhotoLocation?,
        deviceEnabled: Boolean,
        hasNoteFallback: Boolean,
    ): TimelinePlaceRowMode =
        if (effective(choice, devicePlace, deviceEnabled) != null || hasNoteFallback) TimelinePlaceRowMode.LINE
        else TimelinePlaceRowMode.ENABLE_PROMPT
}
