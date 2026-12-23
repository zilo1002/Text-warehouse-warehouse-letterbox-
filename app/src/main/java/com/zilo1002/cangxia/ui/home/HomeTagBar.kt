package com.zilo1002.cangxia.ui.home
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme
import com.zilo1002.cangxia.ui.theme.UserTheme

import android.content.SharedPreferences
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop
import com.zilo1002.cangxia.ui.theme.themeTextOutlineColorMulti
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.isPaperMinimal
import com.zilo1002.cangxia.ui.theme.isDeskCreamPink
import com.zilo1002.cangxia.ui.theme.DeskHandPink
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.util.tr

/**
 * 2.2.3 标签分类: once the writer has tagged a letter, 列表 / 网格 / 瀑布流 / 卡片 / 动态 show a row of tags on top —
 * a triangle, 全部, then every tag. Triangle pointing right = the row is open; turned back up = closed (only the
 * triangle stays). 表格 shows a 标签 column after 心情 instead. Without any tag neither appears.
 * The filter is the existing home tag filter (the same one 标签管理 › a tag uses), so nothing new is stored on letters.
 */
internal object HomeTagBar {
    /** The views that show the tag row. */
    val modes = setOf(HomeViewMode.LIST, HomeViewMode.GRID, HomeViewMode.WATERFALL, HomeViewMode.CARDS, HomeViewMode.FEED)

    /** Every tag on the writer's letters, in the order 标签管理 lists them. */
    fun allTags(notes: List<Note>): List<String> = notes.flatMap(::tagsOf).distinct().sorted()

    /** Whether [viewMode] shows the row: one of [modes], and at least one tag exists. */
    fun shows(viewMode: String, tags: List<String>): Boolean = tags.isNotEmpty() && viewMode in modes

    /** Whether 表格 shows its 标签 column: only once some letter has a tag. */
    fun tableShowsTags(tags: List<String>): Boolean = tags.isNotEmpty()

    /** A remembered tag that no letter carries any more falls back to 全部 (null). */
    fun validSelection(selected: String?, tags: List<String>): String? = selected?.takeIf { it in tags }

    /** A letter's 标签 cell: its tags joined, or blank when it has none. */
    fun tableCell(note: Note): String = tagsOf(note).distinct().joinToString(" · ")

    /** Closing the row goes back to 全部, so a hidden row never leaves a filter on. */
    fun afterToggle(open: Boolean, selected: String?): Pair<Boolean, String?> = !open to (if (open) null else selected)
}

/** The row's open / closed state and the chosen tag, kept across launches. */
class HomeTagBarPreference(private val prefs: SharedPreferences) {
    fun isOpen(): Boolean = prefs.getBoolean(KEY_OPEN, true)
    fun setOpen(open: Boolean) { prefs.edit().putBoolean(KEY_OPEN, open).apply() }
    fun selected(): String? = prefs.getString(KEY_SELECTED, null)?.takeIf { it.isNotEmpty() }
    fun setSelected(tag: String?) {
        prefs.edit().apply { if (tag == null) remove(KEY_SELECTED) else putString(KEY_SELECTED, tag) }.apply()
    }

    companion object {
        const val KEY_OPEN = "home_tag_bar_open"
        const val KEY_SELECTED = "home_tag_bar_selected"
    }
}

/** Home interface tag chips use the same literal theme ink as the top bar; selected pills use the
 *  existing on-accent color only when their own accent surface needs it. No automatic theme-ink flip. */
internal fun homeTagFilterLabelColor(palette: com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption, selected: Boolean): Color =
    if (selected) palette.card.onAccent
        ?: if (palette.isDark) com.zilo1002.cangxia.ui.theme.CangxiaDarkOnAccent else Color.White
    else palette.ink

internal fun homeTagFilterOutlineColor(
    palette: com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption,
    selected: Boolean,
    backgrounds: List<Color>,
): Color? {
    if (!palette.outlineEnabled) return null
    return themeTextOutlineColorMulti(homeTagFilterLabelColor(palette, selected), backgrounds, palette.outlineColor)
}

/** The row itself: ▸ 全部 · tag · tag …, scrolling sideways when it is long. */
@Composable
internal fun HomeTagFilterBar(
    tags: List<String>,
    selected: String?,
    open: Boolean,
    onToggle: () -> Unit,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = CangxiaPalettes.current
    // Up (0°) = closed; turned a quarter to the right (90°) = open.
    val rotation by animateFloatAsState(if (open) 90f else 0f, label = "tagBarTriangle")
    val toggleLabel = tr(if (open) R.string.tag_bar_collapse else R.string.tag_bar_expand)
    Row(modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onToggle, modifier = Modifier.size(40.dp).semantics { contentDescription = toggleLabel }) {
            Icon(Icons.Filled.ArrowDropUp, contentDescription = null, tint = CangxiaMuted, modifier = Modifier.size(28.dp).rotate(rotation))
        }
        if (!open) {
            ThemeText(tr(R.string.tag_bar_title), color = CangxiaInkOnThemeBackdrop, modifier = Modifier.padding(start = 2.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
            return@Row
        }
        val chipColors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = palette.accent,
            selectedLabelColor = palette.card.onAccent ?: if (palette.isDark) com.zilo1002.cangxia.ui.theme.CangxiaDarkOnAccent else Color.White,
        )
        // 2.4.9.7 方案 A: 纸笺极简 shows plain text labels (ink + caramel underline when selected, muted grey when not, no capsule).
        if (palette.isPaperMinimal) {
            LazyRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                item(key = "all") {
                    PaperMinimalTagLabel(text = tr(R.string.tag_bar_all), selected = selected == null, onClick = { onSelect(null) })
                }
                items(tags, key = { "tag-$it" }) { tag ->
                    PaperMinimalTagLabel(text = "#$tag", selected = selected == tag, onClick = { onSelect(if (selected == tag) null else tag) })
                }
            }
        } else {
        LazyRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            item(key = "all") {
                FilterChip(
                    modifier = if (palette.isDeskCreamPink) Modifier.graphicsLayer { rotationZ = -1.5f } else Modifier,
                    selected = selected == null,
                    onClick = { onSelect(null) },
                    label = {
                        val isSelected = selected == null
                        ThemeText(
                            tr(R.string.tag_bar_all),
                            color = homeTagFilterLabelColor(palette, isSelected),
                            backgroundsForOutline = if (isSelected) listOf(palette.accent) else UserTheme.currentBackdropOutlineGrounds(),
                            chosenOutline = palette.outlineColor,
                        )
                    },
                    colors = chipColors,
                    shape = RoundedCornerShape(50),
                )
            }
            itemsIndexed(tags, key = { _, it -> "tag-$it" }) { index, tag ->
                FilterChip(
                    // 2.5.2.8 上班猫奶油粉: 每枚标签是微倾的奶油粉便利贴（逐张倾斜，非整行同一角度；选中变玫瑰见 chipColors）。
                    modifier = if (palette.isDeskCreamPink) Modifier.graphicsLayer { rotationZ = when (index % 3) { 0 -> -2f; 1 -> 1.5f; else -> -1f } } else Modifier,
                    selected = selected == tag,
                    onClick = { onSelect(if (selected == tag) null else tag) },
                    label = {
                        val isSelected = selected == tag
                        ThemeText(
                            "#$tag",
                            color = homeTagFilterLabelColor(palette, isSelected),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            backgroundsForOutline = if (isSelected) listOf(palette.accent) else UserTheme.currentBackdropOutlineGrounds(),
                            chosenOutline = palette.outlineColor,
                        )
                    },
                    colors = chipColors, shape = RoundedCornerShape(50),
                )
            }
        }
        }
    }
}

/** 2.4.9.7 方案 A: one plain text category label; selected = ink with a 2dp caramel underline, unselected = muted grey. No capsule. */
@Composable
private fun PaperMinimalTagLabel(text: String, selected: Boolean, onClick: () -> Unit) {
    val palette = CangxiaPalettes.current
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 6.dp),
    ) {
        ThemeText(
            text = text,
            color = CangxiaInkOnThemeBackdrop,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
            chosenOutline = palette.outlineColor,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 2.dp)
                .background(if (selected) palette.accent else Color.Transparent),
        )
    }
}
