package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.util.tr

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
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
    @Volatile var onState: (Int) -> Unit = {}
    /** 1.8.0: the letter's uploaded picture for the opened card (see [LetterStackPhoto]); "" when it has none. */
    @Volatile var onPhoto: (Long) -> String = { "" }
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

    @JavascriptInterface
    fun onStateChanged(state: Int) {
        main.post { onState(state) }
    }
}

/**
 * 信封抽取 / 信封叠放: hosts the bundled CSS-3D letter pile (assets/letter_stack/index.html). The pile keeps
 * the 10-letter height above 10 letters. In [LetterStackMode.DRAW] tap 1 spins the blind-draw reel and pulls a
 * random note; in [LetterStackMode.PILE] tap 1 opens a freely scrollable reel and the centred card is pulled.
 * Then tap 2 opens the flap, tap 3 unfolds the letter on a paper card (1.7.3); tapping the card hands the note to
 * [onOpenNote] (the app's own reader).
 * Local asset only: no network, no file access.
 */
@SuppressLint("SetJavaScriptEnabled")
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
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val photoColorCache = remember { ConcurrentHashMap<String, String>() }
    val payload by produceState(initialValue = "", notes) {
        value = withContext(Dispatchers.Default) {
            letterStackPayloadJson(
                notes = notes,
                envelopeColorHex = { note ->
                    stackEnvelopeColorHex(note.backgroundKey, note.envelopeBackgroundPath) { path ->
                        photoColorCache[path] ?: sampleEnvelopeColor(appContext, path)?.also { photoColorCache[path] = it }
                    }
                },
                formatDate = { formatDate(it) },
                paperColors = ::letterStackPaperColors,
            )
        }
    }
    val currentNotes by rememberUpdatedState(notes)
    val currentOpen by rememberUpdatedState(onOpenNote)
    val currentLongPress by rememberUpdatedState(onLongPressNote)
    var pileState by remember { mutableIntStateOf(0) }
    var pageReady by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loadRequested by remember { mutableStateOf(false) }
    val bridge = remember {
        LetterStackBridge(Handler(Looper.getMainLooper())).apply {
            onOpen = { id ->
                val note = selectEnvelopeStackNote(currentNotes, id)
                val navigated = note != null && currentOpen(note)
                if (!navigated) webView?.evaluateJavascript("window.LetterStack&&LetterStack.reset()", null)
            }
            onLongPress = { id -> selectEnvelopeStackNote(currentNotes, id)?.let { currentLongPress(it) } }
            onState = { state -> pileState = state }
            onPhoto = { id -> selectEnvelopeStackNote(currentNotes, id)?.let { LetterStackPhoto.json(appContext, it) }.orEmpty() }
        }
    }
    bridge.pageMode = mode.js
    bridge.pageTheme = themeJson
    // A system-language change recreates the activity, so the page reloads and reads these again.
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
        if (!loadRequested) {
            loadRequested = true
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
            WebView(ctx).apply {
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
                        else WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                        // In case notes changed while the page was loading.
                        if (bridge.delivered != bridge.payload) {
                            view?.evaluateJavascript("window.LetterStack&&LetterStack.refresh()", null)
                        }
                    }
                }
                addJavascriptInterface(bridge, "CangxiaBridge")
                webView = this
            }
        },
        onRelease = { view ->
            if (webView === view) webView = null
            pageReady = false
            loadRequested = false
            view.stopLoading()
            view.removeJavascriptInterface("CangxiaBridge")
            view.webViewClient = WebViewClient()
            view.destroy()
        },
    )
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
