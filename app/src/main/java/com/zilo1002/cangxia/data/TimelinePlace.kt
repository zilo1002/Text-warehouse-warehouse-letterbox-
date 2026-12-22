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

/** One location fix seen by the phone store (2.5.1.5): coordinates + when the fix was taken. */
data class LocationFixCandidate(val lat: Double, val lng: Double, val timeMs: Long)

/** A refresh can keep a cached place without having obtained an accepted location fix. */
data class TimelinePlaceRefreshOutcome(
    val place: PhotoLocation?,
    val hasConfirmedFix: Boolean,
)

object TimelinePlaceLogic {
    /** A last-known fix this fresh is trusted without waking GPS (2.5.1.5). */
    const val FRESH_FIX_WINDOW_MS = 5 * 60 * 1000L

    /** Ordinary timeline resumes reuse the cached place for this long instead of re-asking the
     *  phone; an explicit tap/grant forces a fresh read (see DevicePlaceStore.refresh). */
    const val DEVICE_PLACE_CACHE_MIN_MS = 60 * 1000L

    /** True when [candidate] was taken within [windowMs] before [nowMs] (a fix stamped slightly
     *  in the future by clock skew still counts as fresh). */
    fun isFreshFix(candidate: LocationFixCandidate?, nowMs: Long, windowMs: Long = FRESH_FIX_WINDOW_MS): Boolean =
        candidate != null && candidate.timeMs > 0L && nowMs - candidate.timeMs <= windowMs

    fun hasUsableCoordinates(fix: LocationFixCandidate): Boolean =
        fix.lat.isFinite() && fix.lng.isFinite() && fix.lat in -90.0..90.0 &&
            fix.lng in -180.0..180.0 && (fix.lat != 0.0 || fix.lng != 0.0)

    /** The newest usable fix (real, in-range coordinates) among [candidates], or null. */
    fun freshestFix(candidates: List<LocationFixCandidate>): LocationFixCandidate? =
        candidates.filter(::hasUsableCoordinates).maxByOrNull { it.timeMs }

    /** 2.5.1.5 fix order: a fresh last-known fix wins; else the first freshly fetched current fix;
     *  else the newest last-known of any age (better stale than blank). */
    fun pickFix(
        lastKnown: List<LocationFixCandidate>,
        current: List<LocationFixCandidate>,
        nowMs: Long,
    ): LocationFixCandidate? =
        freshestFix(lastKnown.filter { isFreshFix(it, nowMs) })
            ?: current.firstOrNull(::hasUsableCoordinates)
            ?: freshestFix(lastKnown)

    /** A refresh may report success only when its selected place came from a fresh last-known
     *  fix or a requested current fix, not merely from an older fallback/cache. */
    fun confirmsLocationFix(
        picked: LocationFixCandidate?,
        lastKnown: List<LocationFixCandidate>,
        current: List<LocationFixCandidate>,
        nowMs: Long,
    ): Boolean {
        val selected = picked ?: return false
        if (!hasUsableCoordinates(selected)) return false
        val freshLastKnown = freshestFix(lastKnown.filter { isFreshFix(it, nowMs) })
        return selected == freshLastKnown || current.any { it == selected && hasUsableCoordinates(it) }
    }

    /** Keep the success hint scoped to a successful, explicitly requested phone-location refresh. */
    fun shouldShowLocationUpdatedNotice(
        userRequested: Boolean,
        deviceSyncEnabled: Boolean,
        source: TimelinePlaceSource,
        outcome: TimelinePlaceRefreshOutcome,
    ): Boolean = userRequested && deviceSyncEnabled && source == TimelinePlaceSource.DEVICE &&
        outcome.place != null && outcome.hasConfirmedFix

    /** True when a non-force refresh may keep the cached place: it was saved within the throttle. */
    fun shouldUseCached(cachedAtMs: Long, nowMs: Long, force: Boolean): Boolean =
        !force && cachedAtMs > 0L && nowMs - cachedAtMs in 0 until DEVICE_PLACE_CACHE_MIN_MS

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
