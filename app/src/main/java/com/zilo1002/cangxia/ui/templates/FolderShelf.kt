package com.zilo1002.cangxia.ui.templates

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.templates.FolderNameCheck
import com.zilo1002.cangxia.data.templates.UserFolderStore
import com.zilo1002.cangxia.data.templates.UserFolders
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr

/**
 * 2.2.3: one shelf of folders — the built-in 收藏 and 最近使用 (fixed names) and the writer's own (by id, "d…").
 * Adding, removing and moving a template work the same whichever kind of folder it is.
 */
object ShelfFolders {
    fun isBuiltIn(key: String) = key == TemplateFolders.FAVORITES || key == TemplateFolders.RECENT

    /** The built-in names in the current language: a writer's folder may not take them. */
    fun reservedNames(): List<String> = listOf(tr(R.string.template_folder_favorites), tr(R.string.template_folder_recent))

    fun name(context: Context, key: String): String = when (key) {
        TemplateFolders.FAVORITES -> tr(R.string.template_folder_favorites)
        TemplateFolders.RECENT -> tr(R.string.template_folder_recent)
        else -> UserFolderStore.get(context, key)?.name.orEmpty()
    }

    /** Every folder in shelf order: 收藏, 最近使用, then the writer's. */
    fun keys(context: Context): List<String> =
        listOf(TemplateFolders.FAVORITES, TemplateFolders.RECENT) + UserFolderStore.list(context).map { it.id }

    fun ids(context: Context, key: String): List<String> =
        if (isBuiltIn(key)) TemplateMarketPrefs.folder(context, key) else UserFolderStore.get(context, key)?.templateIds.orEmpty()

    fun contains(context: Context, key: String, id: String): Boolean = id in ids(context, key)

    fun add(context: Context, key: String, id: String) =
        if (isBuiltIn(key)) TemplateMarketPrefs.addTo(context, key, id) else UserFolderStore.add(context, key, id)

    fun remove(context: Context, key: String, id: String) =
        if (isBuiltIn(key)) TemplateMarketPrefs.remove(context, key, id) else UserFolderStore.remove(context, key, id)

    fun moveWithin(context: Context, key: String, id: String, delta: Int) =
        if (isBuiltIn(key)) TemplateMarketPrefs.move(context, key, id, delta) else UserFolderStore.moveTemplate(context, key, id, delta)

    /** 移到文件夹: out of [from], first in [to]. */
    fun move(context: Context, from: String, to: String, id: String) {
        if (from == to) return
        remove(context, from, id)
        if (contains(context, to, id)) remove(context, to, id)
        add(context, to, id)
    }
}

/**
 * 新建文件夹 / 重命名文件夹: one line, at most [UserFolders.MAX_NAME] characters, not empty and not a name already on
 * the shelf. [renaming] is the folder id being renamed, null for a new folder. [onDone] gets the folder's id.
 */
@Composable
fun FolderNameDialog(renaming: String?, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    val context = LocalContext.current
    val initial = renaming?.let { UserFolderStore.get(context, it)?.name }.orEmpty()
    var name by rememberSaveable(renaming) { mutableStateOf(initial) }
    var touched by rememberSaveable(renaming) { mutableStateOf(false) }
    val reserved = ShelfFolders.reservedNames()
    val check = UserFolders.check(name, UserFolderStore.list(context), reserved, renaming)
    val error = when (check) {
        FolderNameCheck.OK -> null
        FolderNameCheck.EMPTY -> if (touched) tr(R.string.template_folder_name_empty) else null
        FolderNameCheck.DUPLICATE -> tr(R.string.template_folder_name_taken)
        FolderNameCheck.FULL -> tr(R.string.template_folder_name_full)
    }
    fun confirm() {
        if (check != FolderNameCheck.OK) { touched = true; return }
        if (renaming == null) {
            UserFolderStore.create(context, name, reserved)?.let { onDone(it.id) }
        } else if (UserFolderStore.rename(context, renaming, name, reserved)) {
            onDone(renaming)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(if (renaming == null) R.string.template_new_folder else R.string.template_folder_rename_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = UserFolders.limit(it.replace(Regex("[\\r\\n\\t]"), " ")); touched = true },
                label = { ThemeText(tr(R.string.template_folder_name_label), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                placeholder = { ThemeText(tr(R.string.template_folder_name_hint), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface) },
                singleLine = true,
                isError = error != null,
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        ThemeText(error.orEmpty(), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        ThemeText(tr(R.string.template_folder_name_counter, name.codePointCount(0, name.length), UserFolders.MAX_NAME), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { confirm() }, enabled = check == FolderNameCheck.OK) {
                ThemeText(tr(if (renaming == null) R.string.template_folder_create else R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 删除文件夹: only the grouping goes, never a template or a letter. */
@Composable
fun DeleteFolderDialog(folderId: String, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    val context = LocalContext.current
    val name = UserFolderStore.get(context, folderId)?.name.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(R.string.template_folder_delete_title, name), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(tr(R.string.template_folder_delete_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = {
            TextButton(onClick = { UserFolderStore.delete(context, folderId); onDeleted() }) {
                ThemeText(tr(R.string.delete), color = CangxiaAccentDark, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/**
 * 添加到文件夹 ([from] null): every folder with a tick where the template already is; a tap adds it there, or takes
 * it out of a ticked one. 移到文件夹 ([from] = the open folder): the other folders; a tap moves it. Both end with
 * 新建文件夹, which makes a folder and puts the template in it.
 */
@Composable
fun FolderPickerDialog(templateId: String, from: String?, onDismiss: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    var naming by rememberSaveable { mutableStateOf(false) }
    if (naming) {
        FolderNameDialog(renaming = null, onDismiss = { naming = false }) { newId ->
            if (from == null) ShelfFolders.add(context, newId, templateId) else ShelfFolders.move(context, from, newId, templateId)
            naming = false
            onChanged()
            onDismiss()
        }
        return
    }
    val keys = ShelfFolders.keys(context).filter { it != from }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(if (from == null) R.string.template_pick_folder_add else R.string.template_pick_folder_move), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (from == null) {
                    ThemeText(tr(R.string.template_pick_folder_note), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted,
                        modifier = Modifier.padding(bottom = 8.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                }
                keys.forEach { key ->
                    val inIt = from == null && ShelfFolders.contains(context, key, templateId)
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            when {
                                from != null -> ShelfFolders.move(context, from, key, templateId)
                                inIt -> ShelfFolders.remove(context, key, templateId)
                                else -> ShelfFolders.add(context, key, templateId)
                            }
                            onChanged()
                            onDismiss()
                        }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ThemeText(ShelfFolders.name(context, key), color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        if (inIt) Icon(Icons.Filled.Check, contentDescription = tr(R.string.template_folder_contains), tint = CangxiaAccentDark,
                            modifier = Modifier.size(20.dp))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable { naming = true }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = CangxiaMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    ThemeText(tr(R.string.template_new_folder), color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}
