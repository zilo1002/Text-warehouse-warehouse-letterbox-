package com.zilo1002.cangxia.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.AutoBackup
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.Draft
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteRevision
import com.zilo1002.cangxia.data.NoteRepository
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.MediaKinds
import com.zilo1002.cangxia.data.NoteComment
import com.zilo1002.cangxia.data.Warehouse
import com.zilo1002.cangxia.data.WarehouseTree
import com.zilo1002.cangxia.data.AppLockStore
import com.zilo1002.cangxia.data.AppSecurityQuestion
import com.zilo1002.cangxia.data.FormatRestore
import com.zilo1002.cangxia.data.PendingAttachment
import com.zilo1002.cangxia.util.toDayEndMillis
import com.zilo1002.cangxia.util.toDayStartMillis
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Draft key for editing note [noteId], or for one 新建 session. [newSession] is a token the editor keeps in
 * saved state, so the same session survives rotation / process death and gets its own text back, while
 * every fresh 新建 gets a new key and therefore always opens blank.
 */
fun draftKey(noteId: Long?, newSession: String): String =
    if (noteId == null || noteId <= 0) "new:${newSession.ifBlank { "0" }}" else "note:$noteId"

/** True for drafts of never-saved letters (1.6.0 "new:<session>" and the 1.5.x shared "new"). */
fun isNewLetterDraftKey(key: String): Boolean = key == "new" || key.startsWith("new:")

/**
 * What the editor opened with [key] may restore: only a draft saved under exactly that key. A fresh 新建 has a
 * key nothing was ever saved under, so it restores nothing (blank title, body and settings), while editing an
 * existing note still restores that note's own unsaved edits.
 */
fun draftToRestore(key: String, draft: Draft?): Draft? = draft?.takeIf { it.key == key }

class CangxiaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NoteRepository(AppDatabase.get(application))
    private val prefs =
        application.getSharedPreferences("cangxia_prefs", Context.MODE_PRIVATE)

    /** All letters, newest first by creation time. */
    val notes: StateFlow<List<Note>> = repository.observeAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _daysWithNotes = MutableStateFlow<Set<String>>(emptySet())
    /** "yyyy-MM-dd" keys of days that have at least one letter. */
    val daysWithNotes: StateFlow<Set<String>> = _daysWithNotes

    private val _eyeManual =
        MutableStateFlow(prefs.getBoolean("eye_protection", false))
    private val _eyeAutoEnabled =
        MutableStateFlow(prefs.getBoolean("eye_auto_enabled", false))
    private val _eyeAutoStartMinute =
        MutableStateFlow(prefs.getInt("eye_auto_start_minute", 1260))
    private val _eyeAutoEndMinute =
        MutableStateFlow(prefs.getInt("eye_auto_end_minute", 420))
    private val _eyeProtection = MutableStateFlow(false)
    /** 2.4.0: the effective state every screen reads — scheduled while 定时护眼 is on, else the manual switch. */
    val eyeProtection: StateFlow<Boolean> = _eyeProtection
    val eyeAutoEnabled: StateFlow<Boolean> = _eyeAutoEnabled
    val eyeAutoStartMinute: StateFlow<Int> = _eyeAutoStartMinute
    val eyeAutoEndMinute: StateFlow<Int> = _eyeAutoEndMinute

    // 2.5.1.7 夜间模式 (shared overlay with eye protection in MainActivity)
    private val _nightMode = MutableStateFlow(prefs.getBoolean("night_mode", false))
    val nightMode: StateFlow<Boolean> = _nightMode
    fun setNightMode(on: Boolean) {
        _nightMode.value = on
        prefs.edit().putBoolean("night_mode", on).apply()
    }

    private fun refreshEyeProtection() {
        val now = java.time.LocalDateTime.now()
        _eyeProtection.value = if (_eyeAutoEnabled.value) {
            com.zilo1002.cangxia.data.EyeSchedule.shouldBeOn(
                com.zilo1002.cangxia.data.EyeSchedule.minuteOfDay(now.hour, now.minute),
                true, _eyeAutoStartMinute.value, _eyeAutoEndMinute.value,
            )
        } else {
            _eyeManual.value
        }
    }

    fun setEyeAutoEnabled(enabled: Boolean) {
        _eyeAutoEnabled.value = enabled
        prefs.edit().putBoolean("eye_auto_enabled", enabled).apply()
        refreshEyeProtection()
    }

    fun setEyeAutoStartMinute(minute: Int) {
        val v = minute.coerceIn(0, 1439)
        _eyeAutoStartMinute.value = v
        prefs.edit().putInt("eye_auto_start_minute", v).apply()
        refreshEyeProtection()
    }

    fun setEyeAutoEndMinute(minute: Int) {
        val v = minute.coerceIn(0, 1439)
        _eyeAutoEndMinute.value = v
        prefs.edit().putInt("eye_auto_end_minute", v).apply()
        refreshEyeProtection()
    }

    // 2.5.1.7 邮仓 / 碎碎念 / 应用锁
    val warehouses: StateFlow<List<Warehouse>> = repository.observeWarehouses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val allComments: StateFlow<List<NoteComment>> = repository.observeComments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _selectedWarehouse = MutableStateFlow(prefs.getLong("selected_warehouse", 0L))
    val selectedWarehouse: StateFlow<Long> = _selectedWarehouse
    fun selectWarehouse(id: Long) {
        _selectedWarehouse.value = id
        prefs.edit().putLong("selected_warehouse", id).apply()
    }

    private val _appLockEnabled = MutableStateFlow(AppLockStore.isEnabled(application))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled
    private val _appSecurityQuestions = MutableStateFlow(AppLockStore.questions(application))
    val appSecurityQuestions: StateFlow<List<AppSecurityQuestion>> = _appSecurityQuestions

    fun setAppPattern(hash: String) {
        AppLockStore.setPatternHash(getApplication(), hash)
        _appLockEnabled.value = AppLockStore.isEnabled(getApplication())
    }

    fun clearAppLock() {
        AppLockStore.clear(getApplication())
        _appLockEnabled.value = false
        _appSecurityQuestions.value = emptyList()
    }

    fun setAppSecurityQuestions(pairs: List<Pair<String, String>>) {
        AppLockStore.setQuestions(getApplication(), pairs)
        _appSecurityQuestions.value = AppLockStore.questions(getApplication())
    }

    private val _backupStatus = MutableStateFlow<AutoBackup.Status?>(null)
    /** Auto-backup settings, last backup times and whether the home reminder shows. */
    val backupStatus: StateFlow<AutoBackup.Status?> = _backupStatus

    private val _updateBanner = MutableStateFlow<com.zilo1002.cangxia.data.ApkCandidate?>(null)
    /** A newer 仓匣 install package found by the once-a-day check of the 安装更新包 folder (home banner). */
    val updateBanner: StateFlow<com.zilo1002.cangxia.data.ApkCandidate?> = _updateBanner

    private var trashPurgeRunning = false

    /** 回收站: removes letters deleted 30+ days ago. 2.0.9: also runs each time 仓匣 comes back to the front. */
    fun purgeExpiredTrash() {
        if (trashPurgeRunning) return
        trashPurgeRunning = true
        viewModelScope.launch {
            try {
                runCatching { repository.expiredTrashIds().forEach { deleteNoteForever(it) } }
            } finally {
                trashPurgeRunning = false
            }
        }
    }

    fun dismissUpdateBanner() {
        _updateBanner.value = null
    }

    init {
        refreshEyeProtection()
        viewModelScope.launch {
            while (true) {
                refreshEyeProtection()
                kotlinx.coroutines.delay(30_000)
            }
        }
        // 回收站: letters deleted more than 30 days ago are removed for good.
        purgeExpiredTrash()
        // 安装更新包: at most once a day, and only when a folder was granted earlier, look for a newer package.
        viewModelScope.launch {
            _updateBanner.value = withContext(Dispatchers.IO) {
                runCatching { com.zilo1002.cangxia.data.UpdatePackages.dailyCheck(getApplication()) }.getOrNull()
            }
        }
        refreshDays()
        // 2.5.5.3 备份页首帧: 同步预载备份状态（只读偏好）——备份与恢复点开时不再先是 null 的
        // 「从未备份/开关不可用」空壳，状态回来再长高跳一下；下方异步刷新随后修正 hasNotes。
        _backupStatus.value = runCatching { AutoBackup.status(getApplication(), hasNotes = false) }.getOrNull()
        // 防丢信: a weekly automatic backup runs on app start when one is due.
        viewModelScope.launch {
            runCatching { AutoBackup.runIfDue(getApplication(), AppDatabase.get(getApplication())) }
            refreshBackupStatus()
        }
    }

    fun refreshBackupStatus() {
        viewModelScope.launch {
            _backupStatus.value = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val hasNotes = runCatching { AppDatabase.get(app).noteDao().count() > 0 }.getOrDefault(false)
                AutoBackup.status(app, hasNotes)
            }
        }
    }

    /** Turn on automatic backup into [tree] and write the first archive straight away. */
    suspend fun enableAutoBackup(tree: Uri): Result<String> {
        val app = getApplication<Application>()
        val result = runCatching { withContext(Dispatchers.IO) { AutoBackup.enable(app, tree) } }
            .fold(onSuccess = { AutoBackup.runNow(app, AppDatabase.get(app)) }, onFailure = { Result.failure(it) })
        refreshBackupStatus()
        return result
    }

    fun disableAutoBackup() {
        AutoBackup.disable(getApplication())
        refreshBackupStatus()
    }

    suspend fun runAutoBackupNow(): Result<String> {
        val app = getApplication<Application>()
        val result = AutoBackup.runNow(app, AppDatabase.get(app))
        refreshBackupStatus()
        return result
    }

    fun dismissBackupReminder() {
        AutoBackup.dismissReminder(getApplication())
        refreshBackupStatus()
    }

    fun refreshDays() {
        viewModelScope.launch {
            _daysWithNotes.value = repository.getDaysWithNotes().toSet()
        }
    }

    fun toggleEyeProtection() {
        // 2.4.0: flips the manual switch; while 定时护眼 is on the schedule decides what is shown.
        val next = !_eyeManual.value
        _eyeManual.value = next
        prefs.edit().putBoolean("eye_protection", next).apply()
        refreshEyeProtection()
    }

    fun notesOnDay(date: LocalDate): Flow<List<Note>> =
        repository.observeNotesOnDay(date.toDayStartMillis(), date.toDayEndMillis())

    suspend fun getNote(id: Long): Note? = repository.getNote(id)

    /** 2.2.0 月度回顾: the numbers of one month, from the letters on this device. */
    suspend fun monthStats(month: java.time.YearMonth): com.zilo1002.cangxia.data.templates.MonthStats =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { repository.monthStats(month) }

    /** Saves a letter and returns its id. Editing keeps the original createdAt. */
    suspend fun saveNote(
        id: Long?,
        title: String,
        body: String,
        envelopeStyle: String,
    ): Long {
        val savedId = repository.saveNote(id, title, body, envelopeStyle)
        refreshDays()
        return savedId
    }

    suspend fun loadDraft(key: String): Draft? = repository.loadDraft(key)

    /** Saves a letter with all milestone-2 fields and its attachments. */
    suspend fun saveNoteFull(
        id: Long?,
        title: String,
        body: String,
        envelopeStyle: String,
        mood: String,
        tags: String,
        backgroundKey: String,
        fontFamily: String,
        fontSizeSp: Float,
        fontColorHex: String,
        textAlign: String,
        fold: String,
        foldPaperSize: String = com.zilo1002.cangxia.ui.editor.features.DEFAULT_PAPER_SIZE, // 原版输出 is the default for new letters
        envelopeColorHex: String,
        envelopeBackgroundPath: String,
        envelopeCropX: Float,
        envelopeCropY: Float,
        envelopePatternKey: String = "none",
        pendingAttachments: List<PendingAttachment>,
        createdAt: Long? = null,
        paraStyle: String = "",
        stickers: String = "",
        templateId: String = "",
        locationLat: Double? = null,
        locationLng: Double? = null,
        locationName: String? = null,
        weatherText: String? = null,
        weatherTempC: Double? = null,
        warehouseId: Long? = null,
    ): Long {
        val savedId = repository.saveNoteFull(
            id = id,
            title = title,
            body = body,
            envelopeStyle = envelopeStyle,
            mood = mood,
            tags = tags,
            backgroundKey = backgroundKey,
            fontFamily = fontFamily,
            fontSizeSp = fontSizeSp,
            fontColorHex = fontColorHex,
            textAlign = textAlign,
            fold = fold,
            foldPaperSize = foldPaperSize,
            envelopeColorHex = envelopeColorHex,
            envelopeBackgroundPath = envelopeBackgroundPath,
            envelopeCropX = envelopeCropX,
            envelopeCropY = envelopeCropY,
            envelopePatternKey = envelopePatternKey,
            pendingAttachments = pendingAttachments,
            createdAt = createdAt,
            paraStyle = paraStyle,
            stickers = stickers,
            templateId = templateId,
            locationLat = locationLat,
            locationLng = locationLng,
            locationName = locationName,
            weatherText = weatherText,
            weatherTempC = weatherTempC,
            warehouseId = warehouseId ?: if (id == null) _selectedWarehouse.value else null,
        )
        refreshDays()
        if (id == null) _homeScrollTop.value += 1
        return savedId
    }

    suspend fun updateNoteWeather(id: Long, text: String, tempC: Double) = repository.updateNoteWeather(id, text, tempC)

    private val _homeScrollTop = kotlinx.coroutines.flow.MutableStateFlow(0)

    /** 2.0.6: bumps after a new letter is saved, so home opens at the top again (where the new letter is). */
    val homeScrollTop: StateFlow<Int> = _homeScrollTop

    /** Attachments of a note, in display order, as a live stream. */
    val galleryAttachments: StateFlow<List<Attachment>> = repository.observeGalleryAttachments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val allAttachments: StateFlow<List<Attachment>> = repository.observeAllAttachments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeAttachments(noteId: Long): Flow<List<Attachment>> =
        repository.observeAttachments(noteId)

    suspend fun deleteAttachment(attachment: Attachment) =
        repository.deleteAttachment(attachment)

    /** 1.8.0: deleting a letter moves it to the 回收站; it is removed for good after 30 days or from the trash. */
    suspend fun deleteNote(id: Long): Boolean {
        val moved = repository.moveToTrash(id)
        if (moved) refreshDays()
        return moved
    }

    /** 1.8.6 置顶: pinned letters list first on every home view. */
    suspend fun setPinned(id: Long, pinned: Boolean): Boolean = repository.setPinned(id, pinned)

    /** 2.2.9 笔记连线密码. */
    suspend fun setLockHash(id: Long, hash: String): Boolean = repository.setLockHash(id, hash)
    suspend fun setNoteImportance(id: Long, importance: Int): Boolean = repository.setImportance(id, importance)
    suspend fun setNoteTags(id: Long, tags: String): Boolean = repository.setTags(id, tags)

    suspend fun toggleChoice(id: Long, at: Int, snapshot: Boolean): Note? = repository.toggleChoice(id, at, snapshot)

    /** Letters in the 回收站, most recently deleted first. */
    // 2.5.5.8 进入回收站弹一下: the initial value is null (still loading), not an empty list — a
    // cold subscription used to show the empty state for a frame and then swap in the real list.
    val trash: StateFlow<List<Note>?> = repository.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun restoreNote(id: Long): Boolean {
        val restored = repository.restoreFromTrash(id)
        if (restored) refreshDays()
        return restored
    }

    /** Removes a letter, its attachments and their files for good. */
    suspend fun deleteNoteForever(id: Long): Boolean {
        val files = repository.deleteNote(id) ?: return false
        withContext(Dispatchers.IO) { files.distinct().forEach { MediaFiles.delete(getApplication(), it) } }
        refreshDays()
        return true
    }

    suspend fun emptyTrash(): Int {
        val ids = repository.trashIds()
        ids.forEach { deleteNoteForever(it) }
        return ids.size
    }

    /** A note together with its attachments, in display order. */
    suspend fun loadNoteWithAttachments(id: Long): Pair<Note?, List<Attachment>> =
        repository.getNote(id) to repository.getAttachments(id)

    suspend fun noteRevisions(id: Long): List<NoteRevision> = repository.noteRevisions(id)

    suspend fun restoreRevision(noteId: Long, revisionId: Long): Boolean {
        val restored = repository.restoreRevision(noteId, revisionId)
        if (restored) refreshDays()
        return restored
    }

    suspend fun saveDraft(key: String, title: String, body: String, envelopeStyle: String, richJson: String) {
        repository.saveDraft(key, title, body, envelopeStyle, richJson)
    }

    suspend fun deleteDraft(key: String) = repository.deleteDraft(key)
    suspend fun deleteStaleNewDrafts(keep: String) = repository.deleteStaleNewDrafts(keep)

    suspend fun renameTag(oldTag: String, newTag: String) = repository.renameTag(oldTag, newTag)

    suspend fun deleteTag(tag: String) = repository.deleteTag(tag)

    // 2.5.1.7 邮仓与碎碎念
    suspend fun createWarehouse(name: String, parentId: Long = 0L): Long = repository.createWarehouse(name, parentId)

    suspend fun renameWarehouse(id: Long, name: String) = repository.renameWarehouse(id, name)

    suspend fun deleteWarehouse(id: Long): Boolean {
        val subtree = WarehouseTree.subtreeIds(repository.allWarehousesOnce(), id)
        val files = repository.deleteWarehouse(id)
        withContext(Dispatchers.IO) { files.forEach { MediaFiles.delete(getApplication(), it) } }
        if (_selectedWarehouse.value in subtree) selectWarehouse(0L)
        return true
    }

    /** 笔记跨仓移动: ownership only (see repository). */
    suspend fun moveNotes(ids: Collection<Long>, warehouseId: Long) = repository.moveNotesToWarehouse(ids, warehouseId)

    /**
     * Add a 碎碎念 under a note; media is copied into app storage first (never an external uri).
     * 2.5.1.8: returns false when a picked attachment could not be copied in — then NOTHING is
     * stored (no empty-path record masquerading as sent media, and no silent text-only record);
     * the caller keeps the draft and tells the writer it failed.
     */
    suspend fun addComment(noteId: Long, text: String, mediaUri: Uri? = null): Boolean {
        var path = ""
        var kind = ""
        if (mediaUri != null) {
            val copied = withContext(Dispatchers.IO) { MediaFiles.copyUri(getApplication<Application>(), mediaUri) }
            path = commentInsertPath(mediaRequested = true, copiedPath = copied) ?: return false
            val mime = getApplication<Application>().contentResolver.getType(mediaUri).orEmpty()
            kind = MediaKinds.kindForPicked(mime, path)
        }
        repository.addComment(noteId, text, path, kind)
        return true
    }

    suspend fun deleteComment(id: Long) {
        val file = repository.deleteComment(id)
        if (file.isNotBlank()) withContext(Dispatchers.IO) { MediaFiles.delete(getApplication(), file) }
    }

    /** Zip (full fidelity, optionally a subset) / epub / pdf for the selected notes. */
    suspend fun exportSelected(destination: Uri, noteIds: Set<Long>, format: String) {
        when (format) {
            "epub" -> com.zilo1002.cangxia.ui.preview.BookExport.exportEpubToUri(getApplication(), AppDatabase.get(getApplication()), noteIds, destination)
            "txt" -> com.zilo1002.cangxia.ui.preview.PlainTextExport.exportToUri(getApplication(), AppDatabase.get(getApplication()), noteIds, destination)
            "pdf" -> com.zilo1002.cangxia.ui.preview.BookExport.exportPdfToUri(getApplication(), AppDatabase.get(getApplication()), noteIds, destination)
            else -> {
                BackupManager.export(getApplication(), AppDatabase.get(getApplication()), destination, noteIds)
                AutoBackup.recordBackup(getApplication())
                refreshBackupStatus()
            }
        }
    }

    suspend fun exportBackup(destination: Uri) {
        BackupManager.export(getApplication(), AppDatabase.get(getApplication()), destination)
        AutoBackup.recordBackup(getApplication())
        refreshBackupStatus()
    }

    suspend fun inspectBackup(source: Uri): BackupManager.Summary =
        FormatRestore.inspectAny(getApplication(), AppDatabase.get(getApplication()), source)

    suspend fun restoreBackup(source: Uri, replaceConflicts: Boolean = false): BackupManager.RestoreResult {
        val result = FormatRestore.restoreAny(getApplication(), AppDatabase.get(getApplication()), source, replaceConflicts)
        refreshDays()
        refreshBackupStatus()
        return result
    }

    suspend fun planImportBatch(sources: List<Uri>): FormatRestore.BatchPlan =
        FormatRestore.planBatch(getApplication(), sources)

    suspend fun restoreImportSingles(items: List<FormatRestore.BatchImportItem>): FormatRestore.BatchSinglesOutcome {
        val outcome = FormatRestore.restoreSinglesBatch(getApplication(), AppDatabase.get(getApplication()), items)
        if (outcome.importedNotes > 0) refreshDays()
        return outcome
    }
}

/**
 * 2.5.1.8 评论落库的纯判定 (可单测): 没有附件时路径为空串; 请求了附件时只有复制成功的文件名
 * 才能落库, 复制失败返回 null 表示整条不落库——绝不存空路径假装媒体已发送, 也不静默只存文字。
 */
internal fun commentInsertPath(mediaRequested: Boolean, copiedPath: String?): String? =
    if (!mediaRequested) "" else copiedPath?.takeIf { it.isNotBlank() }
