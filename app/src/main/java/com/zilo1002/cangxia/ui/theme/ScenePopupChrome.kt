package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.BiasAlignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Typography
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * 2.5.5.9 三套场景主题（深海灯塔信 / 落日邮筒 / 夜雪松金）编辑页弹窗统一外观：
 * 灯塔——深海军蓝面、奶油字、薄荷/珊瑚强调、低对比细线；
 * 落日——桃奶油纸面、酒红棕衬线字、焦橙强调；
 * 夜雪松金——奶油纸面金边（压在深松绿罩上）、酒红标题、金强调，把手处一小枝松叶红果。
 * 其它主题返回 null，弹窗保持原样。纯函数，供弹窗与单测共用。
 */
data class ScenePopupStyle(
    /** 面板底色。 */
    val panel: Color,
    /** 正文字色。 */
    val ink: Color,
    /** 次要字色。 */
    val muted: Color,
    /** 标题字色。 */
    val title: Color,
    /** 主强调（选中、按钮）。 */
    val accent: Color,
    /** 主强调上的字色。 */
    val onAccent: Color,
    /** 次强调（灯塔薄荷 / 落日橄榄 / 圣诞浆果红）。 */
    val accent2: Color,
    /** 分隔细线。 */
    val line: Color,
    /** 面板描边。 */
    val border: Color,
    val borderWidthDp: Float,
    val cornerDp: Int,
    /** 标题（落日连正文）用衬线。 */
    val serifTitles: Boolean,
    val serifBody: Boolean,
    /** 弹窗下的罩色。 */
    val scrim: Color,
    val isDark: Boolean,
)

val LighthousePanelNavy = Color(0xFF16264A)
val ChristmasWineTitle = Color(0xFF8A1F2C)

fun scenePopupStyle(palette: CangxiaPaletteOption): ScenePopupStyle? = when {
    palette.isLighthouseLetter -> ScenePopupStyle(
        panel = LighthousePanelNavy,
        ink = palette.ink,
        muted = palette.muted,
        title = palette.ink,
        accent = palette.accent,
        onAccent = palette.card.onAccent ?: Color(0xFF211C12),
        accent2 = LighthouseMint,
        line = palette.ink.copy(alpha = .14f),
        border = palette.ink.copy(alpha = .16f),
        borderWidthDp = 1f,
        cornerDp = 24,
        serifTitles = false,
        serifBody = false,
        scrim = Color(0xFF050B1A).copy(alpha = .45f),
        isDark = true,
    )
    palette.isSunsetPostbox -> ScenePopupStyle(
        panel = palette.paper,
        ink = palette.ink,
        muted = palette.muted,
        title = palette.ink,
        accent = palette.accent,
        onAccent = palette.card.onAccent ?: Color.White,
        accent2 = SunsetOlive,
        line = palette.border.copy(alpha = .7f),
        border = palette.accent.copy(alpha = .45f),
        borderWidthDp = 1.2f,
        cornerDp = 26,
        serifTitles = true,
        serifBody = true,
        scrim = Color(0xFF521E2E).copy(alpha = .22f),
        isDark = false,
    )
    palette.isChristmasB -> ScenePopupStyle(
        panel = palette.paper,
        ink = palette.ink,
        muted = palette.muted,
        title = ChristmasWineTitle,
        accent = palette.accent,
        onAccent = palette.card.onAccent ?: Color(0xFF2E2110),
        accent2 = ChristmasBerry,
        line = palette.accent.copy(alpha = .35f),
        border = palette.accent,
        borderWidthDp = 1.6f,
        cornerDp = 26,
        serifTitles = true,
        serifBody = false,
        scrim = palette.background.copy(alpha = .55f),
        isDark = false,
    )
    else -> null
}

/**
 * 2.5.5.9 场景弹窗内的 Material 配色/字体/圆角：容器全落面板色、标题衬线带标题色、强调跟主题。
 * 其它主题原样透传。
 */
@Composable
fun ScenePopupTheme(content: @Composable () -> Unit) {
    val style = scenePopupStyle(CangxiaPalettes.current)
    if (style == null) {
        content()
        return
    }
    val base = MaterialTheme.colorScheme
    val scheme = base.copy(
        primary = style.accent,
        onPrimary = style.onAccent,
        secondary = style.accent,
        onSecondary = style.onAccent,
        secondaryContainer = style.accent.copy(alpha = .22f),
        onSecondaryContainer = style.ink,
        tertiary = style.accent2,
        surface = style.panel,
        onSurface = style.ink,
        onSurfaceVariant = style.muted,
        surfaceTint = Color.Transparent,
        surfaceBright = style.panel,
        surfaceDim = style.panel,
        surfaceContainerLowest = style.panel,
        surfaceContainerLow = style.panel,
        surfaceContainer = style.panel,
        surfaceContainerHigh = style.panel,
        surfaceContainerHighest = style.panel,
        outline = style.border,
        outlineVariant = style.line,
    )
    val t = MaterialTheme.typography
    fun TextStyle.title() = copy(color = style.title, fontFamily = if (style.serifTitles) FontFamily.Serif else fontFamily)
    fun TextStyle.body() = if (style.serifBody) copy(fontFamily = FontFamily.Serif) else this
    val typography = Typography(
        displayLarge = t.displayLarge.title(), displayMedium = t.displayMedium.title(), displaySmall = t.displaySmall.title(),
        headlineLarge = t.headlineLarge.title(), headlineMedium = t.headlineMedium.title(), headlineSmall = t.headlineSmall.title(),
        titleLarge = t.titleLarge.title(), titleMedium = t.titleMedium.title(), titleSmall = t.titleSmall.body(),
        bodyLarge = t.bodyLarge.body(), bodyMedium = t.bodyMedium.body(), bodySmall = t.bodySmall.body(),
        labelLarge = t.labelLarge.body(), labelMedium = t.labelMedium.body(), labelSmall = t.labelSmall.body(),
    )
    MaterialTheme(colorScheme = scheme, typography = typography, shapes = MaterialTheme.shapes, content = content)
}

/** 2.5.5.9 场景下拉菜单 / 对话框描边（其它主题 null）。 */
@Composable
fun scenePopupBorder(): BorderStroke? = scenePopupStyle(CangxiaPalettes.current)?.let { BorderStroke(it.borderWidthDp.dp, it.border) }

/** 2.5.5.9 场景下拉菜单 / 对话框底色（其它主题 null）。 */
@Composable
fun scenePopupPanelColor(): Color? = scenePopupStyle(CangxiaPalettes.current)?.panel

/**
 * Kill the platform Dialog window enter/exit animation (fade + scale). The
 * default animation left the dialog text ghosted over the home cards for
 * ~0.5s after closing (and semi-transparent on entry). Call as the first
 * statement inside a Dialog/AlertDialog slot; the window then appears and
 * disappears in one clean frame, dim included.
 */
@Composable
fun CleanDialogWindow() {
    val view = LocalView.current
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.setWindowAnimations(0)
    }
}


/**
 * Same-window opaque dialog overlay (no platform Dialog window): the whole
 * screen is covered by an opaque ground in the same frame the dialog opens,
 * so no home/drawer text can ghost through a semi-transparent scrim or a
 * window fade. Used for every drawer-opened dialog. Tap outside / Back
 * dismisses, like AlertDialog did.
 */
@Composable
fun OpaqueOverlayDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    zIndex: Float = 20f,
    /**
     * 2.6.5.3: draw in its own full-screen window (备份与恢复). The activity is adjustResize and
     * the home frame pads by the IME; back from the system file picker (renamed with the keyboard
     * up) the activity's window/content stays keyboard-short for ~2s, and anything drawn inside
     * it (2.6.5.2's ignoreIme included) is clipped to that short area. A separate dialog window
     * with adjustNothing is sized from the screen, not from the stale activity window.
     */
    ownWindow: Boolean = false,
    /** 2.6.5.2: -1 top .. 0 centre; a dialog set a little above centre keeps its bottom buttons clear of a Toast. */
    verticalBias: Float = 0f,
) {
    if (ownWindow) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = onDismissRequest,
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val dialogWindow = (LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            SideEffect {
                dialogWindow?.let { w ->
                    w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                    w.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                    w.setDimAmount(0f)
                    w.setWindowAnimations(0)
                }
            }
            OpaqueOverlayBody(
                onDismissRequest, title, text, confirmButton, dismissButton,
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
                ground = CangxiaBackground.copy(alpha = 1f), verticalBias = verticalBias, scroll = true,
            )
        }
        return
    }
    androidx.activity.compose.BackHandler { onDismissRequest() }
    OpaqueOverlayBody(
        onDismissRequest, title, text, confirmButton, dismissButton,
        Modifier.zIndex(zIndex).fillMaxSize(),
        ground = CangxiaBackground.copy(alpha = 1f), verticalBias = verticalBias, scroll = false,
    )
}

@Composable
private fun OpaqueOverlayBody(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?,
    modifier: Modifier,
    ground: Color,
    verticalBias: Float,
    scroll: Boolean,
) {
    val card = MaterialTheme.colorScheme.surface.copy(alpha = 1f)
    Box(
        modifier.background(ground)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismissRequest() }
            .padding(24.dp),
        contentAlignment = BiasAlignment(0f, verticalBias),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = card,
            shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            androidx.compose.foundation.layout.Column(
                Modifier.padding(24.dp).heightIn(max = 760.dp)
                    .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            ) {
                if (title != null) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.headlineSmall,
                    ) { title() }
                    Spacer(Modifier.height(16.dp))
                }
                if (text != null) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                    ) { text() }
                    Spacer(Modifier.height(24.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (dismissButton != null) dismissButton()
                    confirmButton()
                }
            }
        }
    }
}

/**
 * 2.5.5.9 编辑页弹出底板的统一外壳。三套场景主题：面板色、主题圆角、主题罩色，
 * 把手处画主题小装饰，并从把手处向下画整张底板的描边（与圣诞纸纹）——底板会把它裁到自身圆角形状里，
 * 所以描边随底板一起拖动。其它主题与原 ModalBottomSheet 完全相同。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    scrimColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = CangxiaPalettes.current
    val style = scenePopupStyle(palette)
    if (style == null) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            scrimColor = scrimColor ?: BottomSheetDefaults.ScrimColor,
            content = content,
        )
        return
    }
    val corner = style.cornerDp.dp
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = corner, topEnd = corner),
        containerColor = style.panel,
        contentColor = style.ink,
        tonalElevation = 0.dp,
        scrimColor = scrimColor ?: style.scrim,
        dragHandle = { ScenePopupHandle(style, palette.isChristmasB, palette.isSunsetPostbox) },
    ) {
        val scope = this
        ScenePopupTheme { scope.content() }
    }
}

/** 把手：主题小装饰 + 向下铺满整张底板的描边（底板 Surface 自身裁剪到圆角）。 */
@Composable
private fun ScenePopupHandle(style: ScenePopupStyle, christmas: Boolean, sunset: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(if (christmas) 30.dp else 24.dp)
            .drawBehind {
                // 足够高的圆角框：底板延伸到屏底，超出部分被底板裁掉。
                val bw = style.borderWidthDp.dp.toPx()
                val tall = 6000.dp.toPx()
                val r = style.cornerDp.dp.toPx()
                if (christmas) drawChristmasPaperTexture(size.width, 1000.dp.toPx())
                drawRoundRect(
                    style.border,
                    topLeft = Offset(bw / 2f, bw / 2f),
                    size = Size(size.width - bw, tall),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(bw),
                )
                if (christmas) {
                    // 金边内再走一道细金线，像信纸的双线框。
                    val inset = 5.dp.toPx()
                    drawRoundRect(
                        style.border.copy(alpha = .45f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, tall),
                        cornerRadius = CornerRadius(r - inset, r - inset),
                        style = Stroke(.8.dp.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.padding(top = 6.dp).size(width = 64.dp, height = if (christmas) 18.dp else 10.dp)) {
            val w = size.width
            val h = size.height
            val lw = 1.6.dp.toPx()
            when {
                christmas -> {
                    // 金色细把手 + 正中一小枝松叶红果。
                    drawLine(style.accent, Offset(0f, h * .55f), Offset(w * .32f, h * .55f), lw, StrokeCap.Round)
                    drawLine(style.accent, Offset(w * .68f, h * .55f), Offset(w, h * .55f), lw, StrokeCap.Round)
                    val leaf = ChristmasPineLight
                    for ((cx, rot) in listOf(w * .42f to -30f, w * .58f to 30f)) {
                        withTransform({ rotate(rot, Offset(cx, h * .5f)) }) {
                            val p = Path().apply {
                                moveTo(cx - w * .07f, h * .5f)
                                quadraticTo(cx, h * .1f, cx + w * .07f, h * .5f)
                                quadraticTo(cx, h * .9f, cx - w * .07f, h * .5f)
                                close()
                            }
                            drawPath(p, leaf)
                        }
                    }
                    drawCircle(style.accent2, h * .14f, Offset(w * .47f, h * .66f))
                    drawCircle(style.accent2, h * .14f, Offset(w * .53f, h * .66f))
                    drawCircle(style.accent2, h * .14f, Offset(w * .50f, h * .46f))
                }
                sunset -> {
                    // 焦橙细把手，正中一枚小半日。
                    drawLine(style.accent.copy(alpha = .7f), Offset(0f, h * .7f), Offset(w, h * .7f), lw, StrokeCap.Round)
                    drawArc(style.accent, 180f, 180f, true, Offset(w * .5f - h * .55f, h * .7f - h * .55f), Size(h * 1.1f, h * 1.1f))
                }
                else -> {
                    // 灯塔：薄荷细把手，右端一粒珊瑚光点。
                    drawLine(style.accent2.copy(alpha = .8f), Offset(w * .15f, h * .5f), Offset(w * .78f, h * .5f), lw, StrokeCap.Round)
                    drawCircle(style.accent, h * .22f, Offset(w * .88f, h * .5f))
                }
            }
        }
    }
}

/** 2.5.5.9 弹窗标题字色：场景主题用其标题色（圣诞酒红），其它主题仍是主题墨色。 */
val CangxiaPopupTitleInk: Color
    @Composable get() = scenePopupStyle(CangxiaPalettes.current)?.title ?: CangxiaInk

/** 2.5.5.9 弹窗标题字体：落日 / 圣诞用衬线，其它主题不指定（跟原样）。 */
val CangxiaPopupTitleFamily: FontFamily?
    @Composable get() = if (scenePopupStyle(CangxiaPalettes.current)?.serifTitles == true) FontFamily.Serif else null
