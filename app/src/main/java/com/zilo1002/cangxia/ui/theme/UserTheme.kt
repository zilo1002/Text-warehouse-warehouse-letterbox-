package com.zilo1002.cangxia.ui.theme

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
    /** 2.5.2.1: menu and editor toolbar overrides are independent from cards and each other. */
    val menuMaterial: String = "",
    val menuColor: Int? = null,
    val menuGlassIntensity: Float? = null,
    val toolbarMaterial: String = "",
    val toolbarColor: Int? = null,
    val toolbarGlassIntensity: Float? = null,
) {
    fun encode(): String = JSONObject().put("base", base).put("accent", accent).put("image", image).put("transparency", transparency.toDouble())
        .put("fontFamily", fontFamily).put("glassEnabled", glassEnabled).put("glassIntensity", glassIntensity.toDouble()).put("cardMaterial", cardMaterial)
        .apply { if (textColor != null) put("textColor", textColor) }
        .apply { if (outlineColor != null) put("outlineColor", outlineColor) }
        .put("outlineEnabled", outlineEnabled)
        .apply { if (cardColor != null) put("cardColor", cardColor) }
        .put("menuMaterial", menuMaterial).put("toolbarMaterial", toolbarMaterial)
        .apply { if (menuColor != null) put("menuColor", menuColor) }
        .apply { if (toolbarColor != null) put("toolbarColor", toolbarColor) }
        .apply { if (menuGlassIntensity != null) put("menuGlassIntensity", menuGlassIntensity.toDouble()) }
        .apply { if (toolbarGlassIntensity != null) put("toolbarGlassIntensity", toolbarGlassIntensity.toDouble()) }.toString()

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
                menuMaterial = o.optString("menuMaterial", "").takeIf { it in CARD_MATERIALS }.orEmpty(),
                menuColor = if (!o.has("menuColor") || o.isNull("menuColor")) null else o.optInt("menuColor"),
                menuGlassIntensity = if (!o.has("menuGlassIntensity") || o.isNull("menuGlassIntensity")) null else o.optDouble("menuGlassIntensity", .5).toFloat().coerceIn(0f, 1f),
                toolbarMaterial = o.optString("toolbarMaterial", "").takeIf { it in CARD_MATERIALS }.orEmpty(),
                toolbarColor = if (!o.has("toolbarColor") || o.isNull("toolbarColor")) null else o.optInt("toolbarColor"),
                toolbarGlassIntensity = if (!o.has("toolbarGlassIntensity") || o.isNull("toolbarGlassIntensity")) null else o.optDouble("toolbarGlassIntensity", .5).toFloat().coerceIn(0f, 1f),
            )
        }.getOrNull()
    }
}

/** The group of button colours made from one colour. */
data class ButtonColorSet(val accent: Color, val accentDark: Color, val accentSoft: Color, val onAccent: Color)

object UserTheme {
    const val KEY = "user"
    private const val PREF = "user_theme"
    private const val DIR = "user_theme"

    /** Ready-made button colours (赤陶, 海蓝, 松绿, 葡萄紫, 樱粉, 琥珀, 石墨, 薄荷). */
    val PRESETS: List<Int> = listOf(0xFFD97757, 0xFF3E6FA8, 0xFF3F7D5C, 0xFF7B5EA7, 0xFFE0909F, 0xFFD9A13D, 0xFF4A4F57, 0xFF3FA38F).map { it.toInt() }

    var config by mutableStateOf<UserThemeConfig?>(null)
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
            ink = chosenInk ?: base.ink,
            themeFontKey = cfg.fontFamily.takeIf { it.isNotBlank() && it != "default" } ?: "",
            themeTextColor = chosenInk,
            glassEnabled = cfg.glassEnabled,
            glassIntensity = cfg.glassIntensity.coerceIn(0f, 1f),
            outlineColor = cfg.outlineColor?.let { Color(it) },
            outlineEnabled = cfg.outlineEnabled,
            cardColor = cfg.cardColor?.let { Color(it) },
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
        val cfg = UserThemeConfig.parse(context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).getString(PREF, null))
        config = cfg
        CangxiaPalettes.userPalette = cfg?.let { palette(it) }
        image = null
        imageAverageColor = null
        imageLightColor = null
        imageDarkColor = null
        if (cfg != null && cfg.image.isNotEmpty()) Thread {
            val decoded = decodeDetailedExtremes(File(dir(context), cfg.image))
            image = decoded?.first
            imageAverageColor = decoded?.second
            imageLightColor = decoded?.third?.first
            imageDarkColor = decoded?.third?.second
        }.start()
    }

    fun save(context: Context, cfg: UserThemeConfig) {
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit().putString(PREF, cfg.encode()).apply()
        // Pictures no longer used are removed.
        dir(context).listFiles().orEmpty().filter { it.name != cfg.image }.forEach { it.delete() }
        load(context)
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
