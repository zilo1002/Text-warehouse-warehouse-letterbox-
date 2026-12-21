package com.zilo1002.cangxia.ui.templates
import com.zilo1002.cangxia.ui.theme.ThemeText

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.templates.FieldDraft
import com.zilo1002.cangxia.data.templates.UserTemplate
import androidx.compose.material.icons.outlined.Image
import com.zilo1002.cangxia.data.templates.UserTemplateStore
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr

private val EditorBg = androidx.compose.ui.graphics.Color(0xFFF0EEE6)

/** One row of the field list, with a key that stays put while rows move. */
private data class FieldRow(val rowId: Long, val label: String, val image: Boolean = false)

/** What a field label may hold while typing: no colons or line breaks, at most [UserTemplate.MAX_LABEL] characters. */
internal fun typedLabel(raw: String): String = raw.replace(Regex("[:：\\r\\n\\t]"), "").take(UserTemplate.MAX_LABEL)

/**
 * 2.2.2 新建模板 / 编辑模板: the template's name and its fields (add, remove, move up / down), with a live preview
 * of the labelled card. [id] null makes a new template.
 */
@Composable
fun UserTemplateEditorScreen(id: String?, onBack: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val previous = remember(id) { id?.let { UserTemplateStore.get(context, it) } }
    var name by rememberSaveable { mutableStateOf(previous?.name.orEmpty()) }
    val initial = remember(id) { previous?.fields?.map { FieldDraft(it.label, it.image) } ?: List(3) { FieldDraft("") } }
    var nextRow by remember { mutableLongStateOf(initial.size.toLong()) }
    val rows = remember { mutableStateListOf<FieldRow>().apply { initial.forEachIndexed { k, f -> add(FieldRow(k.toLong(), f.label, f.image)) } } }
    val draft = UserTemplate.buildFields(id ?: "upreview", name, rows.map { FieldDraft(it.label, it.image) }, previous, System.currentTimeMillis())
    val preview = remember(draft?.name, draft?.fields) { draft?.toLetterTemplate() }

    fun save() {
        val t = UserTemplate.buildFields(id ?: UserTemplateStore.newId(), name, rows.map { FieldDraft(it.label, it.image) }, previous, System.currentTimeMillis()) ?: return
        UserTemplateStore.save(context, t)
        onSaved()
    }

    Column(Modifier.fillMaxSize().background(EditorBg).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk) }
            ThemeText(tr(if (id == null) R.string.template_new_title else R.string.template_edit_title), style = MaterialTheme.typography.titleLarge,
                color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = EditorBg)
            TextButton(onClick = ::save, enabled = draft != null) {
                ThemeText(tr(R.string.save), color = if (draft != null) CangxiaAccentDark else CangxiaMuted, fontWeight = FontWeight.Medium, backgroundForOutline = EditorBg)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).readableWidth().padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.replace(Regex("[\\r\\n\\t]"), "").take(UserTemplate.MAX_NAME) },
                label = { ThemeText(tr(R.string.template_editor_name), backgroundForOutline = EditorBg) },
                placeholder = { ThemeText(tr(R.string.template_editor_name_hint), backgroundForOutline = EditorBg) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))
            ThemeText(tr(R.string.template_editor_fields), style = MaterialTheme.typography.titleSmall, color = CangxiaInk, backgroundForOutline = EditorBg)
            ThemeText(tr(R.string.template_editor_rules), style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp), backgroundForOutline = EditorBg)
            rows.forEachIndexed { i, row ->
                androidx.compose.runtime.key(row.rowId) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = row.label,
                            onValueChange = { v -> rows[i] = row.copy(label = typedLabel(v)) },
                            placeholder = { ThemeText(tr(if (row.image) R.string.template_editor_image_hint else R.string.template_editor_field_hint), backgroundForOutline = EditorBg) },
                            // 2.2.4 图片框: an image box is marked with a picture icon.
                            leadingIcon = if (row.image) {
                                { Icon(Icons.Outlined.Image, contentDescription = tr(R.string.template_editor_image_box), tint = CangxiaMuted) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { rows.add(i - 1, rows.removeAt(i)) }, enabled = i > 0, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr(R.string.template_move_up), tint = if (i > 0) CangxiaInk else CangxiaBorder)
                        }
                        IconButton(onClick = { rows.add(i + 1, rows.removeAt(i)) }, enabled = i < rows.size - 1, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr(R.string.template_move_down), tint = if (i < rows.size - 1) CangxiaInk else CangxiaBorder)
                        }
                        IconButton(onClick = { rows.removeAt(i) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = tr(R.string.template_editor_remove_field), tint = CangxiaMuted)
                        }
                    }
                }
            }
            if (rows.size < UserTemplate.MAX_FIELDS) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { rows.add(FieldRow(nextRow++, "")) }) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = CangxiaInk, modifier = Modifier.size(18.dp))
                        ThemeText(tr(R.string.template_editor_add_field), color = CangxiaInk, modifier = Modifier.padding(start = 6.dp), backgroundForOutline = EditorBg)
                    }
                    // 2.2.4 图片框: a picture place with a label, for templates with pictures and words.
                    TextButton(onClick = { rows.add(FieldRow(nextRow++, "", image = true)) }) {
                        Icon(Icons.Outlined.Image, contentDescription = null, tint = CangxiaInk, modifier = Modifier.size(18.dp))
                        ThemeText(tr(R.string.template_editor_add_image), color = CangxiaInk, modifier = Modifier.padding(start = 6.dp), backgroundForOutline = EditorBg)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            ThemeText(tr(R.string.template_editor_preview), style = MaterialTheme.typography.titleSmall, color = CangxiaInk, backgroundForOutline = EditorBg)
            Spacer(Modifier.height(8.dp))
            if (preview != null) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, CangxiaBorder, RoundedCornerShape(10.dp))) {
                    TemplateSampleCanvas(preview)
                }
            } else {
                ThemeText(tr(R.string.template_editor_need), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted, backgroundForOutline = EditorBg)
            }
            Spacer(Modifier.height(24.dp).navigationBarsPadding())
        }
    }
}
