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
import com.dogear.app.data.model.NavBarSize
import com.dogear.app.data.model.StartupPage
import com.dogear.app.data.model.ThemeMode
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.util.LauncherIconManager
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
    private val repository: DogearRepository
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
    fun setCollectionStyle(style: CollectionStyle) = viewModelScope.launch { settingsRepository.setCollectionStyle(style) }
    fun setBrowserPreference(pref: BrowserPreference) = viewModelScope.launch { settingsRepository.setBrowserPreference(pref) }
    fun setStartupPage(page: StartupPage) = viewModelScope.launch { settingsRepository.setStartupPage(page) }
    fun setShowDomain(show: Boolean) = viewModelScope.launch { settingsRepository.setShowDomain(show) }
    fun setShowSnippet(show: Boolean) = viewModelScope.launch { settingsRepository.setShowSnippet(show) }
    fun setShowRating(show: Boolean) = viewModelScope.launch { settingsRepository.setShowRating(show) }
    fun setShowFavicon(show: Boolean) = viewModelScope.launch { settingsRepository.setShowFavicon(show) }
    fun setShowTagsOnCard(show: Boolean) = viewModelScope.launch { settingsRepository.setShowTagsOnCard(show) }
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

    // JSON Backup & Restore (Local & Google Drive)
    fun backupToGoogleDrive(context: Context) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = repository.exportBackupJson()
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
                val jsonText = repository.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open destination file")
                settingsRepository.setLastBackupAt(System.currentTimeMillis())
            }
        }
        statusMessage.value = result.fold(
            onSuccess = { "Backup exported successfully" },
            onFailure = { "Backup failed: ${it.localizedMessage}" }
        )
    }

    fun importJsonBackup(context: Context, uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read backup file")
                repository.restoreBackupJson(raw).getOrThrow()
            }
        }
        statusMessage.value = result.fold(
            onSuccess = { count -> "Restored $count bookmarks" },
            onFailure = { "Restore failed: ${it.localizedMessage}" }
        )
    }

    // Netscape HTML Browser Import / Export
    fun exportBrowserHtml(context: Context, uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val html = repository.exportBrowserHtml()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open destination file")
            }
        }
        statusMessage.value = result.fold(
            onSuccess = { "Browser bookmarks HTML exported" },
            onFailure = { "Export failed: ${it.localizedMessage}" }
        )
    }

    fun importBrowserHtml(context: Context, uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val html = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read HTML file")
                repository.importBrowserHtml(html).getOrThrow()
            }
        }
        statusMessage.value = result.fold(
            onSuccess = { count -> "Imported $count new bookmarks" },
            onFailure = { "Import failed: ${it.localizedMessage}" }
        )
    }
}
