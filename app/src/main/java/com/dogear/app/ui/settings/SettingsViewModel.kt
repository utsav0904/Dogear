package com.dogear.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.lifecycle.viewModelScope
import com.dogear.app.data.local.entity.TagEntity
import com.dogear.app.data.model.AppIconOption
import com.dogear.app.data.model.AppLanguage
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.model.BrowserPreference
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.ColorSchemeOption
import com.dogear.app.data.model.DisplayFont
import com.dogear.app.data.model.HomeViewType
import com.dogear.app.data.model.NavBarSize
import com.dogear.app.data.model.StartupPage
import com.dogear.app.data.model.ThemeMode
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.util.BookmarkCategorizer
import com.dogear.app.util.LauncherIconManager
import com.dogear.app.util.LocalAutoBackupHelper
import com.dogear.app.worker.BookmarkWorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val tags: List<TagEntity> = emptyList(),
    val bookmarkCount: Int = 0,
    val collectionCount: Int = 0,
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val repository: DogearRepository,
    private val workScheduler: BookmarkWorkScheduler
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        repository.observeAllTags(),
        repository.observeAllBookmarks(),
        repository.observeAllCollections(),
        statusMessage
    ) { settings, tags, bookmarks, collections, message ->
        SettingsUiState(
            settings = settings,
            tags = tags,
            bookmarkCount = bookmarks.size,
            collectionCount = collections.size,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setUseDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsRepository.setUseDynamicColor(enabled) }
    fun setColorScheme(scheme: ColorSchemeOption) = viewModelScope.launch { settingsRepository.setColorScheme(scheme) }
    fun setDisplayFont(font: DisplayFont) = viewModelScope.launch { settingsRepository.setDisplayFont(font) }
    fun setAppIcon(context: Context, icon: AppIconOption) = viewModelScope.launch {
        settingsRepository.setAppIcon(icon)
        runCatching { LauncherIconManager.applyIcon(context, icon) }
        statusMessage.value = "App icon updated to ${icon.label}"
    }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepository.setLanguage(lang) }
    fun setHomeViewType(viewType: HomeViewType) = viewModelScope.launch { settingsRepository.setHomeViewType(viewType) }
    fun setCollectionStyle(style: CollectionStyle) = viewModelScope.launch { settingsRepository.setCollectionStyle(style) }
    fun setBrowserPreference(pref: BrowserPreference) = viewModelScope.launch { settingsRepository.setBrowserPreference(pref) }
    fun setStartupPage(page: StartupPage) = viewModelScope.launch { settingsRepository.setStartupPage(page) }
    fun setShowDomain(show: Boolean) = viewModelScope.launch { settingsRepository.setShowDomain(show) }
    fun setShowSnippet(show: Boolean) = viewModelScope.launch { settingsRepository.setShowSnippet(show) }
    fun setShowRating(show: Boolean) = viewModelScope.launch { settingsRepository.setShowRating(show) }
    fun setShowFavicon(show: Boolean) = viewModelScope.launch { settingsRepository.setShowFavicon(show) }
    fun setShowTagsOnCard(show: Boolean) = viewModelScope.launch { settingsRepository.setShowTagsOnCard(show) }
    fun setShowSmartCategories(show: Boolean) = viewModelScope.launch { settingsRepository.setShowSmartCategories(show) }
    fun setProUnlocked(unlocked: Boolean) = viewModelScope.launch { settingsRepository.setProUnlocked(unlocked) }
    fun setUseLegacyNavBar(useLegacy: Boolean) = viewModelScope.launch { settingsRepository.setUseLegacyNavBar(useLegacy) }
    fun setNavBarShowLabels(show: Boolean) = viewModelScope.launch { settingsRepository.setNavBarShowLabels(show) }
    fun setNavBarBlurIntensity(intensity: Float) = viewModelScope.launch { settingsRepository.setNavBarBlurIntensity(intensity) }
    fun setNavBarSize(size: NavBarSize) = viewModelScope.launch { settingsRepository.setNavBarSize(size) }

    // Tag CRUD
    fun createTag(name: String, colorHex: Long) = viewModelScope.launch {
        repository.createTag(name, colorHex)
    }

    fun updateTag(id: Long, name: String, colorHex: Long) = viewModelScope.launch {
        repository.updateTag(id, name, colorHex)
    }

    fun deleteTag(id: Long) = viewModelScope.launch {
        repository.deleteTag(id)
    }

    // Custom Categories CRUD
    fun addCustomCategory(name: String) = viewModelScope.launch {
        val cleaned = name.trim().replace("\n", " ").take(36)
        if (cleaned.isEmpty()) return@launch
        val builtInMatch = com.dogear.app.data.model.SmartCategory.entries.firstOrNull {
            it != com.dogear.app.data.model.SmartCategory.ALL && it.label.equals(cleaned, ignoreCase = true)
        }
        if (builtInMatch != null) {
            statusMessage.value = "\"${builtInMatch.label}\" is already a built-in category"
            return@launch
        }
        val saved = settingsRepository.addCustomCategory(cleaned)
        if (saved != null) {
            statusMessage.value = "Category \"$saved\" ready"
        }
    }

    fun removeCustomCategory(name: String) = viewModelScope.launch {
        settingsRepository.removeCustomCategory(name)
        repository.clearManualCategory(BookmarkCategorizer.customKey(name))
        statusMessage.value = "Deleted category \"$name\""
    }

    // Automatic local SAF folder backup (every 6 hours via WorkManager)
    fun setAutoBackupFolder(context: Context, uri: Uri) = viewModelScope.launch {
        val label = LocalAutoBackupHelper.formatFolderDisplayName(uri)
        val permFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val permissionResult = runCatching {
            context.contentResolver.takePersistableUriPermission(uri, permFlags)
        }
        if (permissionResult.isFailure && !LocalAutoBackupHelper.hasPersistedWritePermission(context, uri)) {
            statusMessage.value = "Could not persist folder access: ${permissionResult.exceptionOrNull()?.localizedMessage}"
            return@launch
        }

        settingsRepository.setAutoBackupFolder(uri.toString(), label)
        settingsRepository.setAutoBackupEnabled(true)
        workScheduler.scheduleAutoBackup()

        val backupResult = withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = repository.exportBackupJson(uiState.value.settings)
                LocalAutoBackupHelper.writeBackupToTreeUri(context, uri, jsonText).getOrThrow()
                settingsRepository.setLastBackupAt(System.currentTimeMillis())
            }
        }
        statusMessage.value = backupResult.fold(
            onSuccess = { "Auto-backup set to $label (every 6h)" },
            onFailure = { "Folder saved, first backup failed: ${it.localizedMessage}" }
        )
    }

    fun setAutoBackupEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setAutoBackupEnabled(enabled)
        if (enabled && !uiState.value.settings.autoBackupFolderUri.isNullOrBlank()) {
            workScheduler.scheduleAutoBackup()
            statusMessage.value = "Auto-backup scheduled every 6 hours"
        } else {
            workScheduler.cancelAutoBackup()
            if (!enabled) statusMessage.value = "Auto-backup paused"
        }
    }

    fun runAutoBackupNow(context: Context) = viewModelScope.launch {
        val rawUri = uiState.value.settings.autoBackupFolderUri
        if (rawUri.isNullOrBlank()) {
            statusMessage.value = "Choose a backup folder first"
            return@launch
        }
        val uri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: run {
            statusMessage.value = "Invalid backup folder"
            return@launch
        }
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = repository.exportBackupJson(uiState.value.settings)
                LocalAutoBackupHelper.writeBackupToTreeUri(context, uri, jsonText).getOrThrow()
                settingsRepository.setLastBackupAt(System.currentTimeMillis())
            }
        }
        statusMessage.value = result.fold(
            onSuccess = { "Backed up to ${uiState.value.settings.autoBackupFolderLabel ?: "selected folder"}" },
            onFailure = { "Backup failed: ${it.localizedMessage}" }
        )
    }

    fun clearAutoBackupFolder(context: Context) = viewModelScope.launch {
        val rawUri = uiState.value.settings.autoBackupFolderUri
        if (!rawUri.isNullOrBlank()) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.releasePersistableUriPermission(Uri.parse(rawUri), flags)
            }
        }
        workScheduler.cancelAutoBackup()
        settingsRepository.setAutoBackupEnabled(false)
        settingsRepository.setAutoBackupFolder(null, null)
        statusMessage.value = "Auto-backup disabled and folder cleared"
    }

    // JSON Backup & Restore (Local & Google Drive)
    fun backupToGoogleDrive(context: Context) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = repository.exportBackupJson(uiState.value.settings)
                val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val file = File(dir, "dogear-backup-$stamp.json")
                file.writeText(jsonText, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                settingsRepository.setLastBackupAt(System.currentTimeMillis())
                uri
            }
        }
        result.fold(
            onSuccess = { uri ->
                val driveIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Dogear Backup")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    setPackage("com.google.android.apps.docs")
                }
                val launchedDrive = runCatching {
                    driveIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(driveIntent)
                }.isSuccess
                if (!launchedDrive) {
                    val chooser = Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Dogear Backup")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        },
                        "Save backup to Google Drive"
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    runCatching { context.startActivity(chooser) }
                }
                statusMessage.value = "Backup ready — choose your Google Drive folder"
            },
            onFailure = {
                statusMessage.value = "Google Drive backup failed: ${it.localizedMessage}"
            }
        )
    }

    fun exportJsonBackup(context: Context, uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = repository.exportBackupJson(uiState.value.settings)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open destination file")
                settingsRepository.setLastBackupAt(System.currentTimeMillis())
            }
        }
        statusMessage.value = result.fold(
            onSuccess = { "Full backup exported (bookmarks, tags, categories & settings)" },
            onFailure = { "Backup failed: ${it.localizedMessage}" }
        )
    }

    fun importJsonBackup(context: Context, uri: Uri) = viewModelScope.launch {
        val previousIcon = uiState.value.settings.appIcon
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read backup file")
                val summary = repository.restoreBackupJson(raw).getOrThrow()
                summary.restoredSettings?.let { restored ->
                    settingsRepository.restoreSettings(restored)
                }
                summary
            }
        }
        result.fold(
            onSuccess = { summary ->
                summary.restoredSettings?.appIcon?.let { iconName ->
                    val targetIcon = runCatching { AppIconOption.valueOf(iconName) }.getOrNull()
                    if (targetIcon != null && targetIcon != previousIcon) {
                        runCatching { LauncherIconManager.applyIcon(context, targetIcon) }
                    }
                }
                val parts = buildList {
                    add("${summary.bookmarkCount} bookmarks")
                    if (summary.collectionCount > 0) add("${summary.collectionCount} folders")
                    if (summary.tagCount > 0) add("${summary.tagCount} tags")
                    if (summary.restoredSettings != null) add("settings")
                }
                statusMessage.value = "Restored ${parts.joinToString(", ")}"
            },
            onFailure = {
                statusMessage.value = "Restore failed: ${it.localizedMessage}"
            }
        )
    }
}
