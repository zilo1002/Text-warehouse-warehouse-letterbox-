package com.zilo1002.cangxia.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import java.lang.ref.WeakReference

/**
 * Localised UI text outside composables (toasts, PDFs, share cards, error messages, view models).
 *
 * All text lives in Android string resources: values/ (English, the fallback for any other system language),
 * values-zh (简体中文), values-zh-rTW / values-zh-rHK (繁體中文), values-ja, values-ko. The app follows the system
 * language (and Android 13+ per-app language); a language change recreates the activity, which re-attaches here,
 * so every string read after that comes from the new configuration.
 */
object L10n {
    @Volatile private var appContext: Context? = null
    @Volatile private var activity: WeakReference<Context>? = null

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    /** Called from MainActivity.onCreate, so strings follow the activity's (current) configuration. */
    fun attach(activityContext: Context) {
        init(activityContext)
        activity = WeakReference(activityContext)
    }

    val resources: Resources
        get() = (activity?.get() ?: appContext ?: currentApplication()?.also { appContext = it }
            ?: error("L10n used before any context was attached")).resources

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun currentApplication(): Context? = runCatching {
        Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as Context?
    }.getOrNull()
}

/** A string resource in the current UI language; [args] are format arguments (%1$s, %1$d …). */
fun tr(@StringRes id: Int, vararg args: Any): String =
    if (args.isEmpty()) L10n.resources.getString(id) else L10n.resources.getString(id, *args)

/** A plural resource; when no [args] are given the count itself is the only format argument. */
fun trPlural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
    if (args.isEmpty()) L10n.resources.getQuantityString(id, count, count)
    else L10n.resources.getQuantityString(id, count, *args)
