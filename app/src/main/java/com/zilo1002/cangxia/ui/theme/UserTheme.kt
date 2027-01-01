package com.zilo1002.cangxia.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.zilo1002.cangxia.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 2.2.9 自定义主题 (theme id "user"): a built-in theme as the base (paper, ink, pattern), a group of button colours
 * worked out from one colour (accent, its dark and soft tones, the text on it), and an optional background picture.
 * 2.5.1.3: the base picker UI was removed from the custom-theme editor, but [UserThemeConfig.base] is kept in
 * storage as the hidden rendering foundation — saved themes keep rendering with exactly their colours
 * (no migration, no recolour), and new configs seed it from the currently selected built-in palette.
 * with its transparency. Kept on this device (preferences "user_theme" + files/user_theme/); built-in ids unchanged.
 */

/** 2.6.0 自定义工具栏样式. Stored as fixed words; "" / unknown = 普通左右滑动 (the old bar). */
enum class ToolbarStyle(val stored: String) {
    NORMAL(""), CAPSULE("capsule"), TWO_ROW("two_row"), TABS("tabs"), PANEL("panel"),
    DOCK("dock"), SIDE("side"), FAN("fan"), DRAG("drag"), DUAL("dual");
    companion object { fun fromStored(raw: String?): ToolbarStyle = entries.firstOrNull { it.stored == raw } ?: NORMAL }
}

/** 2.6.0 选中笔记四按钮样式. "" / unknown = 默认普通. */
enum class SelectionStyle(val stored: String) {
    NORMAL(""), CAPSULE("capsule"), BUBBLE("bubble"), PANEL("panel"), SIDE("side");
    /** 2.6.6.2: 气囊型 only 右上/左下, 竖边收纳型 only 左下/右下; the first is the fallback. */
    val allowedPositions: List<SelectionPosition> get() = when (this) {
        CAPSULE -> listOf(SelectionPosition.TOP_RIGHT, SelectionPosition.BOTTOM_LEFT)
        SIDE -> listOf(SelectionPosition.BOTTOM_RIGHT, SelectionPosition.BOTTOM_LEFT)
        else -> listOf(SelectionPosition.TOP_RIGHT, SelectionPosition.TOP_LEFT, SelectionPosition.BOTTOM_LEFT, SelectionPosition.BOTTOM_RIGHT)
    }
    companion object { fun fromStored(raw: String?): SelectionStyle = entries.firstOrNull { it.stored == raw } ?: NORMAL }
}

/** 2.6.0 选中笔记四按钮位置（2.6.6.0 起四个角）. "" / unknown = 右上 (current). */
enum class SelectionPosition(val stored: String) {
    TOP_RIGHT(""), TOP_LEFT("top_left"), BOTTOM_LEFT("bottom_left"), BOTTOM_RIGHT("bottom_right");
    val isBottom: Boolean get() = this == BOTTOM_LEFT || this == BOTTOM_RIGHT
    val isLeft: Boolean get() = this == TOP_LEFT || this == BOTTOM_LEFT
    companion object { fun fromStored(raw: String?): SelectionPosition = entries.firstOrNull { it.stored == raw } ?: TOP_RIGHT }
}

/** 2.6.0 竖边收纳型所在角. "" / unknown = 右下角. */
enum class SelectionSideCorner(val stored: String) {
    BOTTOM_RIGHT(""), BOTTOM_LEFT("bottom_left");
    companion object { fun fromStored(raw: String?): SelectionSideCorner = entries.firstOrNull { it.stored == raw } ?: BOTTOM_RIGHT }
}

/** 2.6.0 阅读模式右上角菜单. "" / unknown = 上下滑动 (current); "full" = 全显. */
enum class ReaderMenuStyle(val stored: String) {
    SCROLL(""), FULL("full");
    companion object { fun fromStored(raw: String?): ReaderMenuStyle = entries.firstOrNull { it.stored == raw } ?: SCROLL }
}

data class UserThemeConfig(
    // 2.5.1.3: no longer user-editable (picker removed); retained for saved-theme rendering compatibility.
    // encode() still writes it so re-saving an old theme in the new editor never loses its base colours.
    val base: String = "warm",
    /** The button colour (ARGB) the group is built from. */
    val accent: Int = 0xFFD97757.toInt(),
    /** File name of the background picture in files/user_theme ("" = none). */
    val image: String = "",
    /** 透明度 of the picture, 0 (solid) – 1 (invisible). */
    val transparency: Float = .4f,
    /** 2.4.9.8: font key chosen for the theme ("" / "default" = follow the base theme's typography). */
    val fontFamily: String = "",
    /** 2.4.9.8: text colour (ARGB) chosen for the theme; null (absent) = follow the base theme's ink. */
    val textColor: Int? = null,
    /** 2.5.1.5: 毛玻璃背景开关. Absent in archives saved before 2.5.1.5 = off (the old look). */
    val glassEnabled: Boolean = false,
    /** 2.5.1.5: 毛玻璃浓度 0..1 (absent = .5). */
    val glassIntensity: Float = .5f,
    /** 2.5.1.5: card fill as a fixed stored string — "" (absent = legacy: the base theme's own
     *  card look, e.g. a frosted-based saved theme stays glass), else "solid"/"glass"/"transparent". */
    val cardMaterial: String = "",
    /** 2.5.1.5: outline colour (ARGB) chosen for theme text; null (absent) = automatic dark/light
     *  by ground. Only written when the writer actually picked one, so old archives stay untouched. */
    val outlineColor: Int? = null,
    /** 2.5.1.9: automatic conditional outlines can be disabled without changing the chosen ink. */
    val outlineEnabled: Boolean = true,
    /** 2.5.1.8: 卡片颜色 (ARGB) chosen for this theme; null (absent) = follow the base paper.
     *  Only written when actually picked, so old archives keep rendering exactly as before. */
    val cardColor: Int? = null,
    /** 2.5.6.7: 背景颜色 (ARGB) chosen for this theme; null (absent) = follow the base background.
     *  The background picture is laid over it at [transparency], exactly as over the base colour. */
    val backgroundColor: Int? = null,
    /** 2.5.6.7: 卡片浓度 — the card fill's own glass strength; null (absent) = follow
     *  [glassIntensity], so themes saved before the card got its own slider render unchanged. */
    val cardGlassIntensity: Float? = null,
    /** 2.5.2.1: menu and editor toolbar overrides are independent from cards and each other. */
    val menuMaterial: String = "",
    val menuColor: Int? = null,
    val menuGlassIntensity: Float? = null,
    val toolbarMaterial: String = "",
    val toolbarColor: Int? = null,
    val toolbarGlassIntensity: Float? = null,
    /** 2.6.0: 自定义工具栏样式 stored word (see [ToolbarStyle]); "" = 普通左右滑动. */
    val toolbarStyle: String = "",
    /** 2.6.0: 可拖浮动型工具栏位置 (0..1 fractions of the editor area); null = default spot. */
    val toolbarFloatX: Float? = null,
    val toolbarFloatY: Float? = null,
    /** 2.6.0: 选中笔记四按钮位置/样式/竖边角 stored words; "" = 右上/默认普通/右下角. */
    val selectionPosition: String = "",
    val selectionStyle: String = "",
    val selectionSideCorner: String = "",
    /** 2.6.0: 非默认选中样式的背景色与四按钮色 (ARGB); null = follow palette. */
    val selectionBgColor: Int? = null,
    val selectionTagColor: Int? = null,
    val selectionLockColor: Int? = null,
    val selectionMoveColor: Int? = null,
    val selectionDeleteColor: Int? = null,
    /** 选中操作背景材质: ""/"solid" = 实色 (old look), "glass" = 毛玻璃, "transparent" = 透明. */
    val selectionBgMaterial: String = "",
    /** 透明背景的不透明度 0..1; null = default .35. Only used when material is transparent. */
    val selectionBgOpacity: Float? = null,
    /** 2.6.0: 阅读模式右上角菜单 stored word (see [ReaderMenuStyle]); "" = 上下滑动. */
    val readerMenuStyle: String = "",
) {
    val toolbarStyleEnum: ToolbarStyle get() = ToolbarStyle.fromStored(toolbarStyle)
    val selectionStyleEnum: SelectionStyle get() = SelectionStyle.fromStored(selectionStyle)
    val selectionPositionEnum: SelectionPosition get() = SelectionPosition.fromStored(selectionPosition).let { pos ->
        val allowed = selectionStyleEnum.allowedPositions
        if (pos in allowed) pos else allowed.first()
    }
    val selectionSideCornerEnum: SelectionSideCorner get() = SelectionSideCorner.fromStored(selectionSideCorner)
    val readerMenuStyleEnum: ReaderMenuStyle get() = ReaderMenuStyle.fromStored(readerMenuStyle)

    fun encode(): String = JSONObject().put("base", base).put("accent", accent).put("image", image).put("transparency", transparency.toDouble())
        .put("fontFamily", fontFamily).put("glassEnabled", glassEnabled).put("glassIntensity", glassIntensity.toDouble()).put("cardMaterial", cardMaterial)
        .apply { if (textColor != null) put("textColor", textColor) }
        .apply { if (outlineColor != null) put("outlineColor", outlineColor) }
        .put("outlineEnabled", outlineEnabled)
        .apply { if (cardColor != null) put("cardColor", cardColor) }
        .apply { if (backgroundColor != null) put("backgroundColor", backgroundColor) }
        .apply { if (cardGlassIntensity != null) put("cardGlassIntensity", cardGlassIntensity.toDouble()) }
        .put("menuMaterial", menuMaterial).put("toolbarMaterial", toolbarMaterial)
        .apply { if (menuColor != null) put("menuColor", menuColor) }
        .apply { if (toolbarColor != null) put("toolbarColor", toolbarColor) }
        .apply { if (menuGlassIntensity != null) put("menuGlassIntensity", menuGlassIntensity.toDouble()) }
        .apply { if (toolbarGlassIntensity != null) put("toolbarGlassIntensity", toolbarGlassIntensity.toDouble()) }
        .apply { if (toolbarStyle.isNotEmpty()) put("toolbarStyle", toolbarStyle) }
        .apply { if (toolbarFloatX != null) put("toolbarFloatX", toolbarFloatX.toDouble()) }
        .apply { if (toolbarFloatY != null) put("toolbarFloatY", toolbarFloatY.toDouble()) }
        .apply { if (selectionPosition.isNotEmpty()) put("selectionPosition", selectionPosition) }
        .apply { if (selectionStyle.isNotEmpty()) put("selectionStyle", selectionStyle) }
        .apply { if (selectionSideCorner.isNotEmpty()) put("selectionSideCorner", selectionSideCorner) }
        .apply { if (selectionBgColor != null) put("selectionBgColor", selectionBgColor) }
        .apply { if (selectionTagColor != null) put("selectionTagColor", selectionTagColor) }
        .apply { if (selectionLockColor != null) put("selectionLockColor", selectionLockColor) }
        .apply { if (selectionMoveColor != null) put("selectionMoveColor", selectionMoveColor) }
        .apply { if (selectionDeleteColor != null) put("selectionDeleteColor", selectionDeleteColor) }
        .apply { if (selectionBgMaterial.isNotEmpty() && selectionBgMaterial != "solid") put("selectionBgMaterial", selectionBgMaterial) }
        .apply { if (selectionBgOpacity != null) put("selectionBgOpacity", selectionBgOpacity.toDouble()) }
        .apply { if (readerMenuStyle.isNotEmpty()) put("readerMenuStyle", readerMenuStyle) }.toString()

    companion object {
        /** 2.5.1.5: the only stored card-material strings (fixed words, never enum names). */
        private val CARD_MATERIALS = setOf("solid", "glass", "transparent")

        fun parse(raw: String?): UserThemeConfig? = runCatching {
            if (raw.isNullOrBlank()) return null
            val o = JSONObject(raw)
            UserThemeConfig(
                base = o.optString("base", "warm"),
                accent = o.optInt("accent", 0xFFD97757.toInt()),
                image = o.optString("image", ""),
                transparency = o.optDouble("transparency", .4).toFloat().coerceIn(0f, 1f),
                // 2.4.9.8: settings saved before fonts/text colours existed parse to the defaults
                // (follow the base theme) — the old theme itself is kept exactly as it was.
                fontFamily = o.optString("fontFamily", ""),
                textColor = if (!o.has("textColor") || o.isNull("textColor")) null else o.optInt("textColor"),
                // 2.5.1.5: archives saved before glass/cards/outlines existed parse to the defaults
                // (glass off, legacy card look, automatic outline colour) — appearance unchanged.
                glassEnabled = o.optBoolean("glassEnabled", false),
                glassIntensity = o.optDouble("glassIntensity", .5).toFloat().coerceIn(0f, 1f),
                cardMaterial = o.optString("cardMaterial", "").takeIf { it in CARD_MATERIALS }.orEmpty(),
                outlineColor = if (!o.has("outlineColor") || o.isNull("outlineColor")) null else o.optInt("outlineColor"),
                outlineEnabled = o.optBoolean("outlineEnabled", true),
                cardColor = if (!o.has("cardColor") || o.isNull("cardColor")) null else o.optInt("cardColor"),
                backgroundColor = if (!o.has("backgroundColor") || o.isNull("backgroundColor")) null else o.optInt("backgroundColor"),
                cardGlassIntensity = if (!o.has("cardGlassIntensity") || o.isNull("cardGlassIntensity")) null else o.optDouble("cardGlassIntensity", .5).toFloat().coerceIn(0f, 1f),
                menuMaterial = o.optString("menuMaterial", "").takeIf { it in CARD_MATERIALS }.orEmpty(),
                menuColor = if (!o.has("menuColor") || o.isNull("menuColor")) null else o.optInt("menuColor"),
                menuGlassIntensity = if (!o.has("menuGlassIntensity") || o.isNull("menuGlassIntensity")) null else o.optDouble("menuGlassIntensity", .5).toFloat().coerceIn(0f, 1f),
                toolbarMaterial = o.optString("toolbarMaterial", "").takeIf { it in CARD_MATERIALS }.orEmpty(),
                toolbarColor = if (!o.has("toolbarColor") || o.isNull("toolbarColor")) null else o.optInt("toolbarColor"),
                toolbarGlassIntensity = if (!o.has("toolbarGlassIntensity") || o.isNull("toolbarGlassIntensity")) null else o.optDouble("toolbarGlassIntensity", .5).toFloat().coerceIn(0f, 1f),
                // 2.6.0: absent = the old behaviour exactly (normal bar, top-right actions, scrolling reader menu).
                toolbarStyle = ToolbarStyle.fromStored(o.optString("toolbarStyle", "")).stored,
                toolbarFloatX = if (!o.has("toolbarFloatX") || o.isNull("toolbarFloatX")) null else o.optDouble("toolbarFloatX", 0.0).toFloat().coerceIn(0f, 1f),
                toolbarFloatY = if (!o.has("toolbarFloatY") || o.isNull("toolbarFloatY")) null else o.optDouble("toolbarFloatY", 0.0).toFloat().coerceIn(0f, 1f),
                // 2.6.6.0: 竖边收纳型 used to ignore the position and sit at its own bottom corner;
                // such themes now read as that corner so they look the same as before.
                selectionPosition = SelectionPosition.fromStored(o.optString("selectionPosition", "")).let { pos ->
                    if (pos == SelectionPosition.TOP_RIGHT && SelectionStyle.fromStored(o.optString("selectionStyle", "")) == SelectionStyle.SIDE) {
                        if (SelectionSideCorner.fromStored(o.optString("selectionSideCorner", "")) == SelectionSideCorner.BOTTOM_LEFT) SelectionPosition.BOTTOM_LEFT
                        else SelectionPosition.BOTTOM_RIGHT
                    } else pos
                }.stored,
                selectionStyle = SelectionStyle.fromStored(o.optString("selectionStyle", "")).stored,
                selectionSideCorner = SelectionSideCorner.fromStored(o.optString("selectionSideCorner", "")).stored,
                selectionBgColor = if (!o.has("selectionBgColor") || o.isNull("selectionBgColor")) null else o.optInt("selectionBgColor"),
                selectionTagColor = if (!o.has("selectionTagColor") || o.isNull("selectionTagColor")) null else o.optInt("selectionTagColor"),
                selectionLockColor = if (!o.has("selectionLockColor") || o.isNull("selectionLockColor")) null else o.optInt("selectionLockColor"),
                selectionMoveColor = if (!o.has("selectionMoveColor") || o.isNull("selectionMoveColor")) null else o.optInt("selectionMoveColor"),
                selectionDeleteColor = if (!o.has("selectionDeleteColor") || o.isNull("selectionDeleteColor")) null else o.optInt("selectionDeleteColor"),
                selectionBgMaterial = o.optString("selectionBgMaterial", "").takeIf { it in CARD_MATERIALS }.orEmpty(),
                selectionBgOpacity = if (!o.has("selectionBgOpacity") || o.isNull("selectionBgOpacity")) null else o.optDouble("selectionBgOpacity", .35).toFloat().coerceIn(0f, 1f),
                readerMenuStyle = ReaderMenuStyle.fromStored(o.optString("readerMenuStyle", "")).stored,
            )
        }.getOrNull()
    }
}


/**
 * 2.5.5.6: a custom theme saved as its own independent copy (「另存」). The working theme (the single
 * legacy "user" slot above) keeps working exactly as before; a saved copy snapshots the whole config
 * (base, accent, picture, transparency, font, text/card/menu/toolbar colours and materials, glass,
 * outlines) plus its own name, so later edits to either side never change the other.
 */
data class SavedUserTheme(
    val id: String,
    val name: String,
    val config: UserThemeConfig,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("config", JSONObject(config.encode()))

    companion object {
        fun fromJson(item: JSONObject?): SavedUserTheme? {
            if (item == null) return null
            val id = item.optString("id").trim()
            if (!id.matches(Regex("[A-Za-z0-9_-]{1,64}"))) return null
            val name = item.optString("name").trim().ifBlank { id }
            val cfg = UserThemeConfig.parse(item.optJSONObject("config")?.toString()) ?: return null
            return SavedUserTheme(id, name, cfg)
        }
    }
}

fun parseSavedUserThemes(raw: String?): List<SavedUserTheme> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { SavedUserTheme.fromJson(array.optJSONObject(it)) }.distinctBy { it.id }
    }.getOrDefault(emptyList())
}

fun savedUserThemesToJson(themes: List<SavedUserTheme>): String =
    JSONArray().apply { themes.forEach { put(it.toJson()) } }.toString()

private val SAVED_USER_THEME_NUMBER = Regex("""^(?:自定义主题|自訂主題|Custom theme|Custom Theme|カスタムテーマ|사용자 지정 테마)\s*(\d+)$""")

/** 2.5.5.6: the next free auto-name number — max existing same-pattern number + 1, never a collision. */
fun nextSavedUserThemeNumber(names: Collection<String>): Int =
    names.mapNotNull { SAVED_USER_THEME_NUMBER.matchEntire(it.trim())?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull()?.plus(1) ?: 1

/** Appends [entry] unless its id is already there (a save-as never overwrites an existing copy). */
fun appendedSavedTheme(existing: List<SavedUserTheme>, entry: SavedUserTheme): List<SavedUserTheme> =
    if (existing.any { it.id == entry.id }) existing else existing + entry

/** Renames one saved copy in [existing]; null when the name is blank or the id is unknown. */
fun renamedSavedThemes(existing: List<SavedUserTheme>, id: String, newName: String): List<SavedUserTheme>? {
    val clean = newName.trim()
    if (clean.isEmpty() || existing.none { it.id == id }) return null
    return existing.map { if (it.id == id) it.copy(name = clean) else it }
}

/** Replaces one saved copy by id; null when the id is unknown. */
fun replacedSavedTheme(existing: List<SavedUserTheme>, updated: SavedUserTheme): List<SavedUserTheme>? =
    if (existing.none { it.id == updated.id }) null else existing.map { if (it.id == updated.id) updated else it }

/** Removes one saved copy; every other copy is untouched. */
fun withoutSavedTheme(existing: List<SavedUserTheme>, id: String): List<SavedUserTheme> =
    existing.filter { it.id != id }

/** The group of button colours made from one colour. */
data class ButtonColorSet(val accent: Color, val accentDark: Color, val accentSoft: Color, val onAccent: Color)

/**
 * 2.5.6.7 参考色: the three reference tones shown under every custom-theme colour group —
 * the colour itself, a deeper tone (mixed toward black) and a softer tone (mixed toward the
 * theme paper) — the same derivation the button group has always shown. Every tone is a real
 * choice: tapping one sets that group's colour to it.
 */
fun referenceTones(main: Color, paper: Color, isDark: Boolean = false): List<Color> {
    fun mix(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)
    val solid = main.copy(alpha = 1f)
    return listOf(
        solid,
        if (isDark) mix(solid, Color.White, .18f) else mix(solid, Color.Black, .35f),
        mix(paper.copy(alpha = 1f), solid, if (isDark) .32f else .28f),
    )
}

object UserTheme {
    const val KEY = "user"
    private const val PREF = "user_theme"
    private const val DIR = "user_theme"
    private const val PREF_THEMES = "user_themes"
    private const val PREF_ACTIVE_SAVED = "user_theme_active_saved"

    /** Ready-made button colours (赤陶, 海蓝, 松绿, 葡萄紫, 樱粉, 琥珀, 石墨, 薄荷). */
    val PRESETS: List<Int> = listOf(0xFFD97757, 0xFF3E6FA8, 0xFF3F7D5C, 0xFF7B5EA7, 0xFFE0909F, 0xFFD9A13D, 0xFF4A4F57, 0xFF3FA38F).map { it.toInt() }

    var config by mutableStateOf<UserThemeConfig?>(null)
        private set

    /** 2.6.0: the custom config only while the custom theme is the active palette; null otherwise,
     *  so style settings never leak into built-in themes. */
    fun currentCustomConfig(): UserThemeConfig? =
        if (CangxiaPalettes.current.key == KEY) config else null

    /** 2.6.0: persists the 可拖浮动型 toolbar spot into the active custom config (working slot only). */
    fun saveToolbarFloatPosition(context: Context, x: Float, y: Float) {
        val cfg = config ?: return
        if (CangxiaPalettes.current.key != KEY) return
        val next = cfg.copy(toolbarFloatX = x.coerceIn(0f, 1f), toolbarFloatY = y.coerceIn(0f, 1f))
        if (next == cfg) return
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit()
            .putString(PREF, next.encode()).apply()
        config = next
        // Keep an active saved copy in sync so re-applying it does not lose the spot.
        activeSavedId?.let { id ->
            savedThemes.firstOrNull { it.id == id }?.let { entry ->
                replacedSavedTheme(savedThemes, entry.copy(config = next))?.let { savedThemes = it }
                persistSavedThemes(context)
            }
        }
    }

    /** 2.5.5.6: independently saved custom-theme copies (「另存」), in creation order. */
    var savedThemes by mutableStateOf<List<SavedUserTheme>>(emptyList())
        private set

    /** The saved copy currently loaded as the working "user" theme, or null for the plain working theme. */
    var activeSavedId by mutableStateOf<String?>(null)
        private set
    var image by mutableStateOf<ImageBitmap?>(null)
        private set

    /**
     * 2.4.9.9: average colour of [image] (null while it loads / when there is none). The theme picture
     * itself is a backdrop, so text sitting on it must be judged against the picture blended over the
     * base background ([themeEffectiveBackdropColor]) — judging a dark photo against the light base
     * palette flipped a chosen white ink to black (真机反馈).
     */
    var imageAverageColor by mutableStateOf<Color?>(null)
        private set

    /**
     * 2.5.1.6: the picture's lightest-10% and darkest-10% average colours. The whole-picture
     * average alone let a white preview title pass judgement over a dark photo while the same
     * title crossed a light cookie/plate corner and vanished — the extremes are the other
     * grounds such text really sits on.
     */
    var imageLightColor by mutableStateOf<Color?>(null)
        private set
    var imageDarkColor by mutableStateOf<Color?>(null)
        private set

    /**
     * Decoded theme pictures by file name (small process cache). Entering the custom-theme
     * editor for a saved copy used to start with no picture and pop it in after an async
     * decode — the entry flash. The editor now seeds its first frame from here.
     */
    private val pictureCache = java.util.concurrent.ConcurrentHashMap<String, Triple<ImageBitmap, Color, Pair<Color, Color>>>()

    fun peekPicture(fileName: String): Triple<ImageBitmap, Color, Pair<Color, Color>>? =
        if (fileName.isEmpty()) null else pictureCache[fileName]

    /**
     * 2.6.5.2: decode the editor's picture into [pictureCache] before the custom-theme editor
     * opens (call off the main thread), so its first frame already has the preview picture.
     * [savedThemeId] null = the working custom theme. No-op when cached or there is no picture.
     */
    fun preloadPicture(context: Context, savedThemeId: String?) {
        val name = (savedThemeId?.let { id -> savedThemes.firstOrNull { it.id == id }?.config } ?: config)?.image.orEmpty()
        if (name.isEmpty() || pictureCache[name] != null) return
        decodeDetailedExtremes(File(dir(context), name))
    }

    /**
     * 2.5.1.5: the colour actually behind text that sits directly on the home backdrop right now —
     * the current palette's background with the user picture's average colour blended over it at
     * its real transparency (built-in themes have no picture). Used to judge whether outside-note
     * theme text needs its fine outline; the text colour itself is never changed by the judgement.
     */
    fun currentBackdropEffectiveColor(): Color {
        val palette = CangxiaPalettes.current
        return if (palette.key == KEY) {
            themeEffectiveBackdropColor(palette.background, imageAverageColor, config?.transparency ?: 1f)
        } else {
            palette.background.copy(alpha = 1f)
        }
    }

    /**
     * 2.5.1.6: every colour actually visible behind text sitting directly on the home backdrop —
     * the base background with the picture's average AND its lightest/darkest extremes blended at
     * the picture's real transparency (plus the frosted wash when glass is on, since that wash is
     * drawn over background+picture at the very bottom). Judging against the average alone missed
     * local light/dark corners of the picture.
     */
    fun currentBackdropOutlineGrounds(): List<Color> {
        val palette = CangxiaPalettes.current
        val base = if (palette.key == KEY) {
            backdropOutlineGrounds(palette.background, imageAverageColor, imageLightColor, imageDarkColor, config?.transparency ?: 1f)
        } else {
            listOf(palette.background.copy(alpha = 1f))
        }
        return if (palette.glassEnabled) {
            base.map { opaqueOver(palette.paper.copy(alpha = glassWashAlpha(palette.glassIntensity)), it) }.distinct()
        } else base
    }

    /** The ink to display on the theme backdrop + picture for [palette] (see [themeBackdropInk]). */
    fun backdropInk(palette: CangxiaPaletteOption = CangxiaPalettes.current): Color =
        themeBackdropInk(
            palette,
            if (palette.key == KEY) imageAverageColor else null,
            config?.transparency ?: 1f,
        )

    fun buttonSet(accent: Color, base: CangxiaPaletteOption): ButtonColorSet {
        fun mix(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)
        val dark = if (base.isDark) accent else mix(accent, Color.Black, .35f)
        val soft = mix(base.paper, accent, if (base.isDark) .32f else .28f)
        val on = if (contrastRatio(Color.White, accent) >= contrastRatio(Color(0xFF1F1E1D), accent)) Color.White else Color(0xFF1F1E1D)
        return ButtonColorSet(accent, dark, soft, on)
    }

    /** The theme for [cfg] (the picture replaces the base theme's pattern). */
    fun palette(cfg: UserThemeConfig, hasImage: Boolean = cfg.image.isNotEmpty()): CangxiaPaletteOption {
        val base = CangxiaPalettes.options.firstOrNull { it.key == cfg.base } ?: CangxiaPalettes.options.first()
        val set = buttonSet(Color(cfg.accent), base)
        val chosenInk = cfg.textColor?.let { Color(it) }
        // 2.5.1.5/2.5.1.6: an explicitly picked card fill wins; archives without one
        // (cardMaterial "") keep the base theme's own card look exactly (frosted-based saved
        // themes stay glass) — but only an explicit pick is stored as a non-null material, so
        // home card paths can tell "the writer chose this" (applies everywhere) from a legacy
        // archive (old per-view gating unchanged). Display is identical either way.
        val explicitMaterial = when (cfg.cardMaterial) {
            "glass" -> ThemeCardMaterial.GLASS
            "transparent" -> ThemeCardMaterial.TRANSPARENT
            "solid" -> ThemeCardMaterial.SOLID
            else -> null
        }
        val material = explicitMaterial ?: base.card.effectiveMaterial
        return base.copy(
            key = KEY, nameRes = R.string.palette_user,
            background = cfg.backgroundColor?.let { Color(it) } ?: base.background,
            ink = chosenInk ?: base.ink,
            themeFontKey = cfg.fontFamily.takeIf { it.isNotBlank() && it != "default" } ?: "",
            themeTextColor = chosenInk,
            glassEnabled = cfg.glassEnabled,
            glassIntensity = cfg.glassIntensity.coerceIn(0f, 1f),
            outlineColor = cfg.outlineColor?.let { Color(it) },
            outlineEnabled = cfg.outlineEnabled,
            cardColor = cfg.cardColor?.let { Color(it) },
            cardGlassIntensity = cfg.cardGlassIntensity?.coerceIn(0f, 1f),
            menuSurface = ThemeSurfaceOverride(
                material = cfg.menuMaterial.takeIf { it.isNotBlank() }?.let { ThemeCardMaterial.valueOf(it.uppercase()) },
                color = cfg.menuColor?.let { Color(it) }, intensity = cfg.menuGlassIntensity,
            ),
            toolbarSurface = ThemeSurfaceOverride(
                material = cfg.toolbarMaterial.takeIf { it.isNotBlank() }?.let { ThemeCardMaterial.valueOf(it.uppercase()) },
                color = cfg.toolbarColor?.let { Color(it) }, intensity = cfg.toolbarGlassIntensity,
            ),
            accent = set.accent, accentDark = set.accentDark, accentSoft = set.accentSoft,
            pattern = if (hasImage) ThemePattern.NONE else base.pattern,
            card = base.card.copy(
                onAccent = set.onAccent, stripe = base.card.stripe.map { set.accent },
                glass = material == ThemeCardMaterial.GLASS, material = explicitMaterial,
            ),
        )
    }

    fun load(context: Context) {
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        val cfg = UserThemeConfig.parse(prefs.getString(PREF, null))
        savedThemes = parseSavedUserThemes(prefs.getString(PREF_THEMES, null))
        activeSavedId = prefs.getString(PREF_ACTIVE_SAVED, null)?.takeIf { id -> savedThemes.any { it.id == id } }
        config = cfg
        CangxiaPalettes.userPalette = cfg?.let { palette(it) }
        loadImageFor(context, cfg)
    }

    private fun loadImageFor(context: Context, cfg: UserThemeConfig?) {
        val cached = cfg?.image?.let { peekPicture(it) }
        image = cached?.first
        imageAverageColor = cached?.second
        imageLightColor = cached?.third?.first
        imageDarkColor = cached?.third?.second
        if (cfg != null && cfg.image.isNotEmpty() && cached == null) Thread {
            val decoded = decodeDetailedExtremes(File(dir(context), cfg.image))
            // A newer apply/save may have switched the picture meanwhile; publish only when still current.
            if (config?.image == cfg.image) {
                image = decoded?.first
                imageAverageColor = decoded?.second
                imageLightColor = decoded?.third?.first
                imageDarkColor = decoded?.third?.second
            }
        }.start()
    }

    fun save(context: Context, cfg: UserThemeConfig) {
        // Saving the plain working theme makes it the standalone theme again (no saved copy active).
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit()
            .putString(PREF, cfg.encode()).remove(PREF_ACTIVE_SAVED).apply()
        activeSavedId = null
        // Pictures no longer used are removed; pictures belonging to saved copies (2.5.5.6) stay.
        val keep = savedThemes.map { it.config.image }.toSet() + cfg.image
        dir(context).listFiles().orEmpty().filter { it.name !in keep }.forEach { it.delete() }
        load(context)
    }

    // commit() 同步落盘是有意为之（刚另存就导出备份/被杀进程也不能丢副本），不是误用 apply。
    @SuppressLint("ApplySharedPref")
    private fun persistSavedThemes(context: Context) {
        val edit = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit()
            .putString(PREF_THEMES, savedUserThemesToJson(savedThemes))
        if (activeSavedId == null) edit.remove(PREF_ACTIVE_SAVED) else edit.putString(PREF_ACTIVE_SAVED, activeSavedId)
        // 2.5.5.7: commit 同步落盘——刚点完「另存」就导出备份或被系统杀掉，副本也不能丢。
        edit.commit()
    }

    private fun newSavedId(): String =
        "u" + System.currentTimeMillis().toString(36) + "_" + System.nanoTime().mod(1000000L).toString(36)

    /** The config for a save-as copy: its picture is duplicated under a new file name (or dropped when gone), so the copy owns its whole set. */
    private fun copiedConfigForSaveAs(context: Context, cfg: UserThemeConfig, id: String): UserThemeConfig {
        if (cfg.image.isBlank()) return cfg
        val source = File(dir(context), cfg.image.substringAfterLast('/'))
        if (!source.isFile) return cfg.copy(image = "")
        val stored = "bg_save_" + id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".img"
        return try {
            source.copyTo(File(dir(context), stored), overwrite = true)
            cfg.copy(image = stored)
        } catch (e: Exception) {
            cfg.copy(image = "")
        }
    }

    /**
     * 2.5.5.6「另存」: snapshots the whole current custom set as a new independent saved copy,
     * auto-named 自定义主题1, 自定义主题2, … (next free number after the largest existing one,
     * in the current locale's wording). The working theme — and every earlier copy — is untouched.
     */
    fun saveAs(context: Context, cfg: UserThemeConfig, name: String? = null): SavedUserTheme {
        val cleanName = name?.trim()?.ifEmpty { null }
            ?: context.getString(R.string.user_theme_auto_name_format, nextSavedUserThemeNumber(savedThemes.map { it.name }))
        val id = newSavedId()
        val entry = SavedUserTheme(id, cleanName, copiedConfigForSaveAs(context, cfg, id))
        savedThemes = appendedSavedTheme(savedThemes, entry)
        persistSavedThemes(context)
        return entry
    }

    /** Loads a saved copy as the working "user" theme (legacy slot included, so every existing path follows it). */
    fun applySavedTheme(context: Context, id: String): Boolean {
        val entry = savedThemes.firstOrNull { it.id == id } ?: return false
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit()
            .putString(PREF, entry.config.encode()).putString(PREF_ACTIVE_SAVED, id).apply()
        activeSavedId = id
        config = entry.config
        CangxiaPalettes.userPalette = palette(entry.config)
        loadImageFor(context, entry.config)
        return true
    }

    /** Renames a saved copy; the name is persisted with the list and survives restarts and backups. */
    fun renameSavedTheme(context: Context, id: String, newName: String): Boolean {
        val renamed = renamedSavedThemes(savedThemes, id, newName) ?: return false
        savedThemes = renamed
        persistSavedThemes(context)
        return true
    }

    /** Saves edits back into one saved copy (and reapplies it when it is the active one). */
    fun updateSavedTheme(context: Context, id: String, name: String, cfg: UserThemeConfig): Boolean {
        val current = savedThemes.firstOrNull { it.id == id } ?: return false
        val updated = SavedUserTheme(id, name.trim().ifBlank { current.name }, cfg)
        replacedSavedTheme(savedThemes, updated)?.let { savedThemes = it } ?: return false
        persistSavedThemes(context)
        if (activeSavedId == id) {
            applySavedTheme(context, id)
        } else {
            val oldImage = current.config.image
            val keep = savedThemes.map { it.config.image }.toSet() + listOfNotNull(config?.image)
            if (oldImage.isNotBlank() && oldImage !in keep) runCatching { File(dir(context), oldImage).delete() }
        }
        return true
    }

    /** Deletes one saved copy; other copies — and a picture the working theme may still show — are untouched. */
    fun deleteSavedTheme(context: Context, id: String): Boolean {
        val removed = savedThemes.firstOrNull { it.id == id } ?: return false
        savedThemes = withoutSavedTheme(savedThemes, id)
        if (activeSavedId == id) activeSavedId = null
        persistSavedThemes(context)
        val keep = savedThemes.map { it.config.image }.toSet() + listOfNotNull(config?.image)
        if (removed.config.image.isNotBlank() && removed.config.image !in keep) {
            runCatching { File(dir(context), removed.config.image).delete() }
        }
        return true
    }

    /**
     * 2.5.5.6 backup restore: merges saved copies by id (the backup's copy wins for the same id,
     * local-only copies stay) and restores the working theme + active copy when present.
     * [readEntry] returns the bytes of a "user_theme_media/…" entry, or null to skip its picture.
     * Backups from older versions simply never call this with anything to install.
     */
    fun installFromBackup(context: Context, savedArray: JSONArray?, currentTheme: JSONObject?, readEntry: (String) -> ByteArray?) {
        fun installImage(entryName: String, tag: String): String? {
            if (entryName.isBlank()) return ""
            val bytes = readEntry(entryName) ?: return null
            val base = entryName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9_.-]"), "_").ifBlank { return null }
            val file = File(dir(context), "bg_restore_" + tag + "_" + base)
            return try {
                file.writeBytes(bytes)
                file.name
            } catch (e: Exception) {
                null
            }
        }
        var merged = savedThemes
        if (savedArray != null) {
            for (i in 0 until savedArray.length()) {
                val item = savedArray.optJSONObject(i) ?: continue
                val id = item.optString("id").trim()
                if (!id.matches(Regex("[A-Za-z0-9_-]{1,64}"))) continue
                val rawName = item.optString("name").trim()
                if (rawName.isEmpty()) continue
                val name = rawName
                val parsed = UserThemeConfig.parse(item.optJSONObject("config")?.toString()) ?: continue
                val storedImage = installImage(item.optString("imageEntry"), id)
                val cfg = if (storedImage == null) parsed.copy(image = "") else parsed.copy(image = storedImage)
                val entry = SavedUserTheme(id, name, cfg)
                merged = if (merged.any { it.id == id }) replacedSavedTheme(merged, entry) ?: merged else appendedSavedTheme(merged, entry)
            }
        }
        savedThemes = merged
        if (currentTheme != null) {
            val parsed = UserThemeConfig.parse(currentTheme.optJSONObject("config")?.toString())
            if (parsed != null) {
                val storedImage = installImage(currentTheme.optString("imageEntry"), "current")
                val cfg = if (storedImage == null) parsed.copy(image = "") else parsed.copy(image = storedImage)
                context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit().putString(PREF, cfg.encode()).apply()
            }
        }
        val wantedActive = currentTheme?.optString("activeSavedId")?.trim().orEmpty()
        activeSavedId = wantedActive.takeIf { want -> merged.any { it.id == want } }
        persistSavedThemes(context)
        load(context)
        if (activeSavedId != null) applySavedTheme(context, activeSavedId!!)
    }

    fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    /** Copies a picked picture into files/user_theme; returns its file name or null. */
    fun importImage(context: Context, uri: Uri): String? = runCatching {
        val name = "bg_" + System.currentTimeMillis() + ".img"
        context.contentResolver.openInputStream(uri)?.use { input -> File(dir(context), name).outputStream().use { input.copyTo(it) } } ?: return null
        name
    }.getOrNull()

    fun decode(file: File): ImageBitmap? = decodeDetailed(file)?.first

    /** [decode] plus the picture's average colour (2.4.9.9, for [themeBackdropInk]). */
    fun decodeDetailed(file: File): Pair<ImageBitmap, Color>? = runCatching {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        bitmap.asImageBitmap() to averageColorOfBitmap(bitmap)
    }.getOrNull()

    /** 2.5.1.6: [decodeDetailed] plus the (lightest-10%, darkest-10%) extreme averages. */
    fun decodeDetailedExtremes(file: File): Triple<ImageBitmap, Color, Pair<Color, Color>>? = runCatching {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val pixels = IntArray(24 * 24)
        small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (small !== bitmap) small.recycle()
        Triple(bitmap.asImageBitmap(), averageColorOfPixels(pixels), extremeColorsOfPixels(pixels))
            .also { decoded ->
                if (pictureCache.size > 4) pictureCache.clear()
                pictureCache[file.name] = decoded
            }
    }.getOrNull()

    private fun averageColorOfBitmap(bitmap: Bitmap): Color {
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val pixels = IntArray(24 * 24)
        small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (small !== bitmap) small.recycle()
        return averageColorOfPixels(pixels)
    }
}

/**
 * 2.4.9.9: average opaque colour of ARGB [pixels] (alpha ignored, like photo average luminance).
 * Empty input counts as mid-grey. This is a whole-picture representative only — never a per-pixel
 * or per-region judgement.
 */
/**
 * 2.5.1.6: (lightest-10% average, darkest-10% average) of ARGB [pixels] by perceived luminance —
 * the local extremes a line of theme text can really sit on inside one picture. Empty input
 * counts as mid-grey both ways, like [averageColorOfPixels].
 */
fun extremeColorsOfPixels(pixels: IntArray): Pair<Color, Color> {
    if (pixels.isEmpty()) return Color(0xFF808080) to Color(0xFF808080)
    val sorted = pixels.sortedBy { p ->
        299L * ((p shr 16) and 0xFF) + 587L * ((p shr 8) and 0xFF) + 114L * (p and 0xFF)
    }
    val take = maxOf(1, (sorted.size + 9) / 10)
    val dark = averageColorOfPixels(sorted.take(take).toIntArray())
    val light = averageColorOfPixels(sorted.takeLast(take).toIntArray())
    return light to dark
}

/**
 * 2.5.1.6: the distinct grounds behind backdrop text — [background] with each available picture
 * sample (average / lightest / darkest) blended over it at opacity 1 − [transparency], exactly
 * how [themePicture] draws them. No picture sample means just the base background.
 */
fun backdropOutlineGrounds(
    background: Color,
    pictureAverage: Color?,
    pictureLight: Color?,
    pictureDark: Color?,
    transparency: Float,
): List<Color> {
    val samples = listOfNotNull(pictureAverage, pictureLight, pictureDark)
    if (samples.isEmpty()) return listOf(background.copy(alpha = 1f))
    return samples.map { themeEffectiveBackdropColor(background, it, transparency) }.distinct()
}

fun averageColorOfPixels(pixels: IntArray): Color {
    if (pixels.isEmpty()) return Color(0xFF808080)
    var r = 0L; var g = 0L; var b = 0L
    for (p in pixels) {
        r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
    }
    val n = pixels.size.toLong()
    fun avg(sum: Long): Float = ((sum + n / 2) / n).toFloat() / 255f
    return Color(avg(r), avg(g), avg(b), 1f)
}

/**
 * 2.4.9.9: the colour actually behind text on the theme backdrop: the base [background] with the
 * picture's average colour laid over it at opacity 1 − [transparency] — exactly how [themePicture]
 * draws. Without a picture (or fully transparent) it is just the base background.
 */
fun themeEffectiveBackdropColor(background: Color, pictureAverage: Color?, transparency: Float): Color {
    if (pictureAverage == null) return background.copy(alpha = 1f)
    val alpha = (1f - transparency).coerceIn(0f, 1f)
    return lerp(background.copy(alpha = 1f), pictureAverage.copy(alpha = 1f), alpha)
}

/**
 * 2.4.9.9: display ink for surfaces sitting directly on the theme backdrop + user picture (home top
 * bar, group headers, the settings preview) — judged against [themeEffectiveBackdropColor], so a
 * chosen white on a dark photo stays white instead of flipping black. Paper surfaces keep using
 * [readableInk] against the paper; the saved choice is never rewritten either way.
 */
fun themeBackdropInk(palette: CangxiaPaletteOption, pictureAverage: Color?, transparency: Float): Color =
    readableInk(palette.ink, themeEffectiveBackdropColor(palette.background, pictureAverage, transparency))

/** Draws [image] cropped to fill, at opacity 1 − [transparency], over what the modifier before it painted. */
fun Modifier.themePicture(image: ImageBitmap?, transparency: Float): Modifier = if (image == null) this else drawBehind {
    val w = size.width; val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind
    val scale = maxOf(w / image.width, h / image.height)
    val sw = (w / scale).toInt().coerceIn(1, image.width)
    val sh = (h / scale).toInt().coerceIn(1, image.height)
    drawImage(
        image, srcOffset = IntOffset((image.width - sw) / 2, (image.height - sh) / 2), srcSize = IntSize(sw, sh),
        dstSize = IntSize(w.toInt(), h.toInt()), alpha = (1f - transparency).coerceIn(0f, 1f),
    )
}

/** The current theme's picture (only for 自定义主题). */
fun Modifier.userThemePicture(): Modifier =
    if (CangxiaPalettes.current.key != UserTheme.KEY) this else themePicture(UserTheme.image, UserTheme.config?.transparency ?: 1f)
