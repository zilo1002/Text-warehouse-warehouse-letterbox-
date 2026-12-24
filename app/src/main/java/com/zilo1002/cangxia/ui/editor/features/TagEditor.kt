package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon

/**
 * Tag editor: a "#" input row (TextField + add button) above a FlowRow
 * of tag chips, each with a delete ✕.
 *
 * Adding strips a leading "#" and surrounding blanks, ignores empty
 * input and drops duplicates. Tags are stored without the "#"; chips
 * render them with it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditor(
    tags: List<String>,
    existingTags: List<String> = emptyList(),
    onTagsChange: (List<String>) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var existingMenu by remember { mutableStateOf(false) }

    fun addTag() {
        // 2.0.8: tags are stored comma-joined, so a comma (either width) splits the input into several tags.
        val added = com.zilo1002.cangxia.data.TagText.split(input).filter { it !in tags }
        if (added.isNotEmpty()) onTagsChange(tags + added)
        input = ""
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { ThemeText(text = stringResource(R.string.m2_tag_hint), color = CangxiaMuted, backgroundForOutline = CangxiaPaper) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addTag() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CangxiaPaper.copy(alpha = 0.55f),
                    unfocusedContainerColor = CangxiaPaper.copy(alpha = 0.55f),
                    focusedIndicatorColor = CangxiaAccentDark,
                    unfocusedIndicatorColor = CangxiaBorder,
                    cursorColor = CangxiaAccentDark,
                    focusedTextColor = CangxiaInk,
                    unfocusedTextColor = CangxiaInk,
                    focusedPlaceholderColor = CangxiaMuted,
                    unfocusedPlaceholderColor = CangxiaMuted,
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box {
                TextButton(onClick = { existingMenu = true }, enabled = existingTags.isNotEmpty()) { ThemeText(tr(R.string.existing_tags), fontSize = 12.sp, backgroundForOutline = CangxiaPaper) }
                // 2.5.5.9 三套场景主题：已有标签菜单落弹窗统一面板色与描边。
                val tagMenuSurface = com.zilo1002.cangxia.ui.theme.scenePopupPanelColor()
                    ?: com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)
                com.zilo1002.cangxia.ui.theme.ScenePopupTheme {
                DropdownMenu(expanded = existingMenu, onDismissRequest = { existingMenu = false }, containerColor = tagMenuSurface, border = com.zilo1002.cangxia.ui.theme.scenePopupBorder()) {
                    existingTags.forEach { tag ->
                        DropdownMenuItem(
                            text = { ThemeText("#$tag", backgroundForOutline = tagMenuSurface) },
                            leadingIcon = { Checkbox(checked = tag in tags, onCheckedChange = null) },
                            onClick = { onTagsChange(com.zilo1002.cangxia.data.TagSelection.toggle(tags.toSet(), tag).toList()) },
                        )
                    }
                }
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            // 2.5.1.8: 标签「+」在米白编辑底上时主题墨字形可能看不见 (真机截图圈出), 只在实际底色
            // 对比不足时给它加用户自选色的细描边, 图标原色形状不变、对比够时不加。
            IconButton(onClick = { addTag() }) {
                OutlinedThemeIcon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.m2_tag_add),
                    tint = CangxiaInk,
                    background = CangxiaPaper,
                    chosenOutline = CangxiaPalettes.current.outlineColor,
                )
            }
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (tag in tags) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CangxiaPaper,
                        modifier = Modifier.border(1.dp, CangxiaBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ThemeText(text = "#$tag", fontSize = 14.sp, color = CangxiaInk, backgroundForOutline = CangxiaPaper)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Default.Close,
                                contentDescription = tr(R.string.remove_tag_cd, tag),
                                tint = CangxiaMuted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onTagsChange(tags - tag) },
                            )
                        }
                    }
                }
            }
        }
    }
}
