package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.util.tr

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.lang.ref.WeakReference
import kotlinx.coroutines.launch
import org.json.JSONObject
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.editor.sampleEnvelopeColor
import com.zilo1002.cangxia.ui.editor.stackEnvelopeColorHex
import com.zilo1002.cangxia.util.formatDate
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * JavaScript ↔ Android bridge for the letter-pile page. Methods run on WebView's JavaBridge thread,
 * so every callback is posted to the main thread.
 */
internal class LetterStackBridge(private val main: Handler) {
    @Volatile var payload: String = "[]"
    @Volatile var delivered: String? = null
    @Volatile var onOpen: (Long) -> Unit = {}
    @Volatile var onLongPress: (Long) -> Unit = {}
    /** 2.5.2.7: right-swipe on a pulled envelope asks for the shared importance picker. */
    @Volatile var onImportance: (Long) -> Unit = {}
    @Volatile var onState: (Int) -> Unit = {}
    /** 1.8.0: the letter's uploaded picture for the opened card (see [LetterStackPhoto]); "" when it has none. */
    @Volatile var onPhoto: (Long) -> String = { "" }
    @Volatile var onSticker: (String) -> String = { "" }
    /** 1.8.1: (the page's id, note id) of a letter whose picture the page wants ahead of time. */
    @Volatile var onPrefetchPhoto: (String, Long) -> Unit = { _, _ -> }
    @Volatile var pageMode: String = LetterStackMode.DRAW.js
    @Volatile var pageTheme: String = ""
    @Volatile var pageStrings: String = "{}"

    /** The page's labels in the UI language (1.6.2), as JSON; read when the page loads. */
    @JavascriptInterface
    fun getStrings(): String = pageStrings

    /** 信封抽取 ("draw") or 信封叠放 ("pile"); read once when the page loads, later changes use LetterStack.setMode(). */
    @JavascriptInterface
    fun getMode(): String = pageMode

    /** The interface palette's page colours (background / hint text), as JSON. */
    @JavascriptInterface
    fun getTheme(): String = pageTheme

    @JavascriptInterface
    fun getLetters(): String = payload.also { delivered = it }

    /** Blind draw (信封抽取): the page asks which pile index the reel stops on. */
    @JavascriptInterface
    fun drawLetterIndex(count: Int): Int = letterStackBlindDrawIndex(count, Random.Default)

    @JavascriptInterface
    fun getPhoto(id: String?): String {
        val noteId = letterStackNoteIdFromJs(id) ?: return ""
        return runCatching { onPhoto(noteId) }.getOrDefault("")
    }

    /** 1.8.1: asks for the letter's picture ahead of time; it arrives later through LetterStack.setPhoto(). */
    @JavascriptInterface
    fun prefetchPhoto(id: String?) {
        val raw = id ?: return
        val noteId = letterStackNoteIdFromJs(raw) ?: return
        main.post { onPrefetchPhoto(raw, noteId) }
    }

    /** 2.0.0: a drawn sticker (a picture in the media folder) as a data URL, or "". */
    @JavascriptInterface
    fun getSticker(fileName: String?): String {
        val name = fileName ?: return ""
        return runCatching { onSticker(name) }.getOrDefault("")
    }

    @JavascriptInterface
    fun openLetter(id: String?) {
        val noteId = letterStackNoteIdFromJs(id) ?: return
        main.post { onOpen(noteId) }
    }

    @JavascriptInterface
    fun longPressLetter(id: String?) {
        val noteId = letterStackNoteIdFromJs(id) ?: return
        main.post { onLongPress(noteId) }
    }

    /** 2.5.2.7: the page's right-swipe on the pulled letter; opens the Compose importance dialog. */
    @JavascriptInterface
    fun setImportance(id: String?) {
        val noteId = letterStackNoteIdFromJs(id) ?: return
        main.post { onImportance(noteId) }
    }

    @JavascriptInterface
    fun onStateChanged(state: Int) {
        main.post { onState(state) }
    }
}

/** 1.8.1: envelope colours sampled from letters' uploaded pictures, shared by every visit to the pile. */
internal object LetterStackEnvelopeColors {
    private val cache = ConcurrentHashMap<String, String>()

    fun colorHex(context: Context, note: Note): String =
        stackEnvelopeColorHex(note.backgroundKey, note.envelopeBackgroundPath) { path ->
            cache[path] ?: sampleEnvelopeColor(context, path)?.also { cache[path] = it }
        }
}

/**
 * 1.8.1: one letter-pile WebView kept for the whole app, so returning to 信封抽取 / 信封叠放 (from the reader, the
 * calendar, another layout) shows the page at once instead of starting Chromium and reloading it. The view's
 * context is a [MutableContextWrapper] pointed at the current activity only while it is on screen and at the
 * application otherwise, so no activity is kept alive; it is destroyed when the activity finishes for good.
 * Main thread only.
 */
internal object LetterStackWebViewHolder {
    val bridge = LetterStackBridge(Handler(Looper.getMainLooper()))
    private var view: WebView? = null
    private var wrapper: MutableContextWrapper? = null
    private var owner: Any? = null
    private var observed: WeakReference<ComponentActivity>? = null

    /** The page was asked to load / finished loading in [view]. */
    var loadRequested = false
    var pageLoaded = false
    /** The labels the loaded page read; a language change reloads it. */
    var loadedStrings: String? = null
    /** The pile state the page last reported (see [letterStackBackResets]). */
    var lastState = 0
    /** Re-pointed at the showing composition; runs after [pageLoaded] is set. */
    var onPageFinished: () -> Unit = {}

    fun hasView(): Boolean = view != null

    @SuppressLint("SetJavaScriptEnabled")
    fun acquire(context: Context, token: Any): WebView {
        val activity = context.findComponentActivity()
        val existing = view
        val webView = if (existing != null) {
            wrapper?.baseContext = context
            (existing.parent as? ViewGroup)?.removeView(existing)
            existing.onResume()
            existing
        } else {
            val contextWrapper = MutableContextWrapper(context)
            wrapper = contextWrapper
            loadRequested = false
            pageLoaded = false
            loadedStrings = null
            lastState = 0
            createLetterStackWebView(contextWrapper).also { view = it }
        }
        owner = token
        if (activity != null && observed?.get() !== activity) {
            observed = WeakReference(activity)
            activity.lifecycle.addObserver(LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY && !activity.isChangingConfigurations) destroy()
            })
        }
        return webView
    }

    /** The composition showing [webView] left; keeps the page (detached, paused) for the next visit. */
    fun release(webView: WebView, token: Any) {
        if (owner !== token || view !== webView) return
        owner = null
        detachCallbacks()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.onPause()
        wrapper?.baseContext = webView.context.applicationContext
    }

    private fun detachCallbacks() {
        onPageFinished = {}
        bridge.onOpen = {}
        bridge.onLongPress = {}
        bridge.onImportance = {}
        bridge.onState = { lastState = it }
        bridge.onPrefetchPhoto = { _, _ -> }
        bridge.onPhoto = { "" }
        bridge.onSticker = { "" }
    }

    private fun destroy() {
        val webView = view ?: return
        view = null
        owner = null
        detachCallbacks()
        loadRequested = false
        pageLoaded = false
        loadedStrings = null
        lastState = 0
        bridge.delivered = null
        wrapper?.baseContext = webView.context.applicationContext
        wrapper = null
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.removeJavascriptInterface("CangxiaBridge")
        webView.webViewClient = WebViewClient()
        webView.destroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createLetterStackWebView(context: Context): WebView = WebView(context).apply {
        setBackgroundColor(AndroidColor.TRANSPARENT)
        isLongClickable = false
        setOnLongClickListener { true } // no text-selection / context menu; the page handles long press
        isHapticFeedbackEnabled = false
        overScrollMode = WebView.OVER_SCROLL_NEVER
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = false
            allowFileAccess = false // android_asset stays readable; nothing else on disk is
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            blockNetworkLoads = true
            blockNetworkImage = true
            cacheMode = WebSettings.LOAD_NO_CACHE
            setGeolocationEnabled(false)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = true
            // 1.7.5: big system font scales made the letter card's buttons wrap; cap the page's text zoom.
            textZoom = textZoom.coerceAtMost(115)
        }
        webViewClient = object : WebViewClient() {
            // The page never navigates; refuse anything that tries.
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val url = request?.url?.toString().orEmpty()
                return if (url.startsWith("file:///android_asset/letter_stack/")) null
                // 2.0.0: the shipped sticker pictures for the opened card.
                else if (Regex("file:///android_asset/stickers/[a-z]+/[0-9A-Za-z_-]+\\.webp").matches(url)) null
                else WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                pageLoaded = true
                // In case notes changed while the page was loading.
                if (bridge.delivered != bridge.payload) {
                    view?.evaluateJavascript("window.LetterStack&&LetterStack.refresh()", null)
                }
                onPageFinished()
            }
        }
        addJavascriptInterface(bridge, "CangxiaBridge")
    }
}

private fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context? = this
    while (current != null) {
        if (current is ComponentActivity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}

/**
 * 信封抽取 / 信封叠放: hosts the bundled CSS-3D letter pile (assets/letter_stack/index.html). The pile keeps
 * the 10-letter height above 10 letters. In [LetterStackMode.DRAW] tap 1 spins the blind-draw reel and pulls a
 * random note; in [LetterStackMode.PILE] tap 1 opens a freely scrollable reel and the centred card is pulled.
 * Then tap 2 opens the flap, tap 3 unfolds the letter on a paper card (1.7.3); tapping the card hands the note to
 * [onOpenNote] (the app's own reader).
 * Local asset only: no network, no file access.
 */
@Composable
internal fun LetterStackWebView(
    notes: List<Note>,
    mode: LetterStackMode,
    /** Page colours for the interface palette, from [letterStackThemeJson]. */
    themeJson: String,
    /** Returns true when it navigated to the reader; false (e.g. in selection mode) puts the letter back. */
    onOpenNote: (Note) -> Boolean,
    onLongPressNote: (Note) -> Unit,
    modifier: Modifier = Modifier,
    /** 2.5.2.7: saves the importance picked from the shared dialog after a page right-swipe. */
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val holder = LetterStackWebViewHolder
    val payload by produceState(initialValue = "", notes) {
        value = withContext(Dispatchers.Default) {
            letterStackPayloadJson(
                notes = notes,
                envelopeColorHex = { note -> LetterStackEnvelopeColors.colorHex(appContext, note) },
                formatDate = { formatDate(it) },
                paperColors = ::letterStackPaperColors,
            )
        }
    }
    val currentNotes by rememberUpdatedState(notes)
    val currentOpen by rememberUpdatedState(onOpenNote)
    val currentLongPress by rememberUpdatedState(onLongPressNote)
    val currentImportance by rememberUpdatedState(onSetImportance)
    var importanceFor by remember { mutableStateOf<Note?>(null) }
    val scope = rememberCoroutineScope()
    val token = remember { Any() }
    // A kept page may still show a pulled envelope or the opened letter (1.7.3), so back keeps working on it.
    var pileState by remember { mutableIntStateOf(if (holder.hasView()) holder.lastState else 0) }
    var pageReady by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val bridge = holder.bridge
    // Point the shared bridge at this composition (its callbacks are reset when the view is released).
    fun attachCallbacks() {
        bridge.onOpen = { id ->
            val note = selectEnvelopeStackNote(currentNotes, id)
            val navigated = note != null && currentOpen(note)
            if (!navigated) webView?.evaluateJavascript("window.LetterStack&&LetterStack.reset()", null)
        }
        bridge.onLongPress = { id -> selectEnvelopeStackNote(currentNotes, id)?.let { currentLongPress(it) } }
        bridge.onImportance = { id -> selectEnvelopeStackNote(currentNotes, id)?.let { importanceFor = it } }
        bridge.onState = { state -> holder.lastState = state; pileState = state }
        bridge.onPhoto = { id -> selectEnvelopeStackNote(currentNotes, id)?.let { LetterStackPhoto.json(appContext, it) }.orEmpty() }
        bridge.onSticker = { name ->
            // Only a drawn sticker some letter of the pile really has.
            if (!com.zilo1002.cangxia.data.StickerLayer.isPlainFileName(name) || currentNotes.none { it.stickers.contains(name) }) ""
            else {
                val f = com.zilo1002.cangxia.data.MediaFiles.file(appContext, name)
                if (!f.isFile || f.length() > 4_000_000) "" else "data:image/png;base64," + android.util.Base64.encodeToString(f.readBytes(), android.util.Base64.NO_WRAP)
            }
        }
        // 1.8.1: the pulled letter's picture is prepared off the main thread and handed to the page before it opens.
        bridge.onPrefetchPhoto = { jsId, id ->
            val note = selectEnvelopeStackNote(currentNotes, id)
            if (note != null) scope.launch {
                val json = withContext(Dispatchers.IO) { runCatching { LetterStackPhoto.json(appContext, note) }.getOrDefault("") }
                webView?.evaluateJavascript(
                    "window.LetterStack&&LetterStack.setPhoto&&LetterStack.setPhoto(${JSONObject.quote(jsId)},${JSONObject.quote(json)})",
                    null,
                )
            }
        }
        holder.onPageFinished = { pageReady = true }
    }
    bridge.pageMode = mode.js
    bridge.pageTheme = themeJson
    // A system-language change recreates the activity; the kept page is reloaded when its labels differ.
    bridge.pageStrings = remember(androidx.compose.ui.platform.LocalConfiguration.current) { letterStackStringsJson() }

    // Switching between 信封抽取 and 信封叠放 keeps the page and only changes how the pile plays.
    LaunchedEffect(mode, pageReady) {
        if (pageReady) webView?.evaluateJavascript("window.LetterStack&&LetterStack.setMode('${mode.js}')", null)
    }
    LaunchedEffect(themeJson, pageReady) {
        if (pageReady && themeJson.isNotEmpty()) {
            webView?.evaluateJavascript("window.LetterStack&&LetterStack.applyTheme($themeJson)", null)
        }
    }

    // Load the page only once the first payload is ready, so it opens on the real pile instead of
    // flashing an empty one; later changes are pushed with LetterStack.refresh().
    LaunchedEffect(payload, webView, pageReady) {
        val view = webView ?: return@LaunchedEffect
        if (payload.isEmpty()) return@LaunchedEffect
        bridge.payload = payload
        if (!holder.loadRequested || holder.loadedStrings != bridge.pageStrings) {
            holder.loadRequested = true
            holder.pageLoaded = false
            holder.loadedStrings = bridge.pageStrings
            holder.lastState = 0
            pileState = 0
            pageReady = false
            view.loadUrl(LETTER_STACK_ASSET_URL)
        } else if (pageReady && bridge.delivered != payload) {
            view.evaluateJavascript("window.LetterStack&&LetterStack.refresh()", null)
        }
    }

    // System back first closes the chooser reel or puts a pulled envelope back into the pile.
    BackHandler(enabled = letterStackBackResets(pileState)) {
        webView?.evaluateJavascript("window.LetterStack&&LetterStack.reset()", null)
    }

    // 1.7.3: the opened letter stays on its card while the full reader is open, so coming back shows it again.
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            holder.acquire(ctx, token).also { view ->
                attachCallbacks()
                webView = view
                pageReady = holder.pageLoaded
            }
        },
        onRelease = { view ->
            if (webView === view) webView = null
            pageReady = false
            holder.release(view, token)
        },
    )
    importanceFor?.let { note ->
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceFor = null }, onSave = currentImportance)
    }
}

/** Labels of the bundled letter-pile page, from string resources (see assets/letter_stack/index.html `T`). */
internal fun letterStackStringsJson(): String = org.json.JSONObject()
    .put("lang", tr(R.string.ls_lang))
    .put("untitled", tr(R.string.untitled_short))
    .put("pick", tr(R.string.ls_pick))
    .put("prev", tr(R.string.ls_prev))
    .put("next", tr(R.string.ls_next))
    .put("scene", tr(R.string.ls_scene))
    .put("drawing", tr(R.string.ls_drawing))
    .put("choosing", tr(R.string.ls_choosing))
    .put("empty", tr(R.string.ls_empty))
    .put("idleDraw", tr(R.string.ls_idle_draw))
    .put("idlePile", tr(R.string.ls_idle_pile))
    .put("hint1", tr(R.string.ls_hint1))
    .put("hint2", tr(R.string.ls_hint2))
    .put("hint3", tr(R.string.ls_hint3))
    .put("hint4", tr(R.string.ls_hint4))
    .put("reset", tr(R.string.ls_reset))
    .put("redraw", tr(R.string.ls_redraw))
    .toString()
