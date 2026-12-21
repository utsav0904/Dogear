package com.dogear.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dogear.app.data.model.AppIconOption
import com.dogear.app.data.model.AppLanguage
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.model.BackupSettings
import com.dogear.app.data.model.BrowserPreference
import com.dogear.app.data.model.CollectionSortOrder
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.ColorSchemeOption
import com.dogear.app.data.model.DisplayFont
import com.dogear.app.data.model.HomeViewType
import com.dogear.app.data.model.NavBarSize
import com.dogear.app.data.model.SortOrder
import com.dogear.app.data.model.StartupPage
import com.dogear.app.data.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dogearDataStore: DataStore<Preferences> by preferencesDataStore(name = "dogear_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        val DISPLAY_FONT = stringPreferencesKey("display_font")
        val APP_ICON = stringPreferencesKey("app_icon")
        val LANGUAGE = stringPreferencesKey("language")
        val HOME_VIEW_TYPE = stringPreferencesKey("home_view_type")
        val COLLECTION_STYLE = stringPreferencesKey("collection_style")
        val BROWSER_PREF = stringPreferencesKey("browser_pref")
        val STARTUP_PAGE = stringPreferencesKey("startup_page")
        val SHOW_DOMAIN = booleanPreferencesKey("show_domain")
        val SHOW_SNIPPET = booleanPreferencesKey("show_snippet")
        val SHOW_RATING = booleanPreferencesKey("show_rating")
        val SHOW_FAVICON = booleanPreferencesKey("show_favicon")
        val SHOW_TAGS = booleanPreferencesKey("show_tags_on_card")
        val SHOW_SMART_CATEGORIES = booleanPreferencesKey("show_smart_categories")
        val CUSTOM_CATEGORIES = stringPreferencesKey("custom_categories")
        val IS_PRO = booleanPreferencesKey("is_pro_unlocked")
        val HOME_SORT = stringPreferencesKey("home_sort")
        val COLLECTION_SORT = stringPreferencesKey("collection_sort")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_FOLDER_LABEL = stringPreferencesKey("auto_backup_folder_label")
        val USE_LEGACY_NAV_BAR = booleanPreferencesKey("use_legacy_nav_bar")
        val NAV_BAR_SHOW_LABELS = booleanPreferencesKey("nav_bar_show_labels")
        val NAV_BAR_BLUR = floatPreferencesKey("nav_bar_blur")
        val NAV_BAR_SIZE = stringPreferencesKey("nav_bar_size")
    }

    val settingsFlow: Flow<AppSettings> = context.dogearDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(ThemeMode.DARK),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            colorScheme = prefs[Keys.COLOR_SCHEME].toEnumOrDefault(ColorSchemeOption.OLIVE_FOREST),
            displayFont = prefs[Keys.DISPLAY_FONT].toEnumOrDefault(DisplayFont.DEVELOPER),
            appIcon = prefs[Keys.APP_ICON].toEnumOrDefault(AppIconOption.CREAM_DOG),
            language = prefs[Keys.LANGUAGE].toEnumOrDefault(AppLanguage.ENGLISH),
            homeViewType = prefs[Keys.HOME_VIEW_TYPE].toEnumOrDefault(HomeViewType.DISCOVER),
            collectionStyle = prefs[Keys.COLLECTION_STYLE].toEnumOrDefault(CollectionStyle.GRID),
            browserPreference = prefs[Keys.BROWSER_PREF].toEnumOrDefault(BrowserPreference.CUSTOM_TABS),
            startupPage = prefs[Keys.STARTUP_PAGE].toEnumOrDefault(StartupPage.HOME),
            showDomain = prefs[Keys.SHOW_DOMAIN] ?: true,
            showSnippet = prefs[Keys.SHOW_SNIPPET] ?: true,
            showRating = prefs[Keys.SHOW_RATING] ?: true,
            showFavicon = prefs[Keys.SHOW_FAVICON] ?: true,
            showTagsOnCard = prefs[Keys.SHOW_TAGS] ?: true,
            showSmartCategories = prefs[Keys.SHOW_SMART_CATEGORIES] ?: true,
            customCategories = decodeCategoryList(prefs[Keys.CUSTOM_CATEGORIES]),
            isProUnlocked = true,
            homeSortOrder = prefs[Keys.HOME_SORT].toEnumOrDefault(SortOrder.NEWEST),
            collectionSortOrder = prefs[Keys.COLLECTION_SORT].toEnumOrDefault(CollectionSortOrder.RECENT),
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT],
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupFolderUri = prefs[Keys.AUTO_BACKUP_FOLDER_URI],
            autoBackupFolderLabel = prefs[Keys.AUTO_BACKUP_FOLDER_LABEL],
            useLegacyNavBar = prefs[Keys.USE_LEGACY_NAV_BAR] ?: false,
            navBarShowLabels = prefs[Keys.NAV_BAR_SHOW_LABELS] ?: true,
            navBarBlurIntensity = (prefs[Keys.NAV_BAR_BLUR] ?: 0.72f).coerceIn(0f, 1f),
            navBarSize = prefs[Keys.NAV_BAR_SIZE].toEnumOrDefault(NavBarSize.NORMAL)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.name }
    suspend fun setUseDynamicColor(enabled: Boolean) = update { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    suspend fun setColorScheme(scheme: ColorSchemeOption) = update { it[Keys.COLOR_SCHEME] = scheme.name }
    suspend fun setDisplayFont(font: DisplayFont) = update { it[Keys.DISPLAY_FONT] = font.name }
    suspend fun setAppIcon(icon: AppIconOption) = update { it[Keys.APP_ICON] = icon.name }
    suspend fun setLanguage(language: AppLanguage) = update { it[Keys.LANGUAGE] = language.name }
    suspend fun setHomeViewType(viewType: HomeViewType) = update { it[Keys.HOME_VIEW_TYPE] = viewType.name }
    suspend fun setCollectionStyle(style: CollectionStyle) = update { it[Keys.COLLECTION_STYLE] = style.name }
    suspend fun setBrowserPreference(pref: BrowserPreference) = update { it[Keys.BROWSER_PREF] = pref.name }
    suspend fun setStartupPage(page: StartupPage) = update { it[Keys.STARTUP_PAGE] = page.name }
    suspend fun setShowDomain(show: Boolean) = update { it[Keys.SHOW_DOMAIN] = show }
    suspend fun setShowSnippet(show: Boolean) = update { it[Keys.SHOW_SNIPPET] = show }
    suspend fun setShowRating(show: Boolean) = update { it[Keys.SHOW_RATING] = show }
    suspend fun setShowFavicon(show: Boolean) = update { it[Keys.SHOW_FAVICON] = show }
    suspend fun setShowTagsOnCard(show: Boolean) = update { it[Keys.SHOW_TAGS] = show }
    suspend fun setShowSmartCategories(show: Boolean) = update { it[Keys.SHOW_SMART_CATEGORIES] = show }
    suspend fun addCustomCategory(name: String): String? {
        val cleaned = name.trim().replace("\n", " ").take(36)
        if (cleaned.isEmpty()) return null
        var addedName: String? = cleaned
        update { prefs ->
            val current = decodeCategoryList(prefs[Keys.CUSTOM_CATEGORIES])
            val existing = current.firstOrNull { it.equals(cleaned, ignoreCase = true) }
            if (existing != null) {
                addedName = existing
            } else {
                prefs[Keys.CUSTOM_CATEGORIES] = encodeCategoryList(current + cleaned)
            }
        }
        return addedName
    }
    suspend fun removeCustomCategory(name: String) = update { prefs ->
        val updated = decodeCategoryList(prefs[Keys.CUSTOM_CATEGORIES])
            .filterNot { it.equals(name.trim(), ignoreCase = true) }
        prefs[Keys.CUSTOM_CATEGORIES] = encodeCategoryList(updated)
    }
    suspend fun setProUnlocked(unlocked: Boolean) = update { it[Keys.IS_PRO] = unlocked }
    suspend fun setHomeSortOrder(sort: SortOrder) = update { it[Keys.HOME_SORT] = sort.name }
    suspend fun setCollectionSortOrder(sort: CollectionSortOrder) = update { it[Keys.COLLECTION_SORT] = sort.name }
    suspend fun setLastBackupAt(timestamp: Long) = update { it[Keys.LAST_BACKUP_AT] = timestamp }
    suspend fun setAutoBackupEnabled(enabled: Boolean) = update { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    suspend fun setAutoBackupFolder(uri: String?, label: String?) = update { prefs ->
        if (uri.isNullOrBlank()) {
            prefs.remove(Keys.AUTO_BACKUP_FOLDER_URI)
            prefs.remove(Keys.AUTO_BACKUP_FOLDER_LABEL)
        } else {
            prefs[Keys.AUTO_BACKUP_FOLDER_URI] = uri
            prefs[Keys.AUTO_BACKUP_FOLDER_LABEL] = label ?: uri
        }
    }
    suspend fun setUseLegacyNavBar(useLegacy: Boolean) = update { it[Keys.USE_LEGACY_NAV_BAR] = useLegacy }
    suspend fun setNavBarShowLabels(show: Boolean) = update { it[Keys.NAV_BAR_SHOW_LABELS] = show }
    suspend fun setNavBarBlurIntensity(intensity: Float) = update { it[Keys.NAV_BAR_BLUR] = intensity.coerceIn(0f, 1f) }
    suspend fun setNavBarSize(size: NavBarSize) = update { it[Keys.NAV_BAR_SIZE] = size.name }

    /**
     * Atomically restores all portable user settings from a backup payload while preserving
     * device-local SAF auto-backup folder permissions and timestamps.
     */
    suspend fun restoreSettings(backup: BackupSettings) = update { prefs ->
        prefs[Keys.THEME_MODE] = backup.themeMode.toEnumOrDefault(ThemeMode.DARK).name
        prefs[Keys.USE_DYNAMIC_COLOR] = backup.useDynamicColor
        prefs[Keys.COLOR_SCHEME] = backup.colorScheme.toEnumOrDefault(ColorSchemeOption.OLIVE_FOREST).name
        prefs[Keys.DISPLAY_FONT] = backup.displayFont.toEnumOrDefault(DisplayFont.DEVELOPER).name
        prefs[Keys.APP_ICON] = backup.appIcon.toEnumOrDefault(AppIconOption.CREAM_DOG).name
        prefs[Keys.LANGUAGE] = backup.language.toEnumOrDefault(AppLanguage.ENGLISH).name
        prefs[Keys.HOME_VIEW_TYPE] = backup.homeViewType.toEnumOrDefault(HomeViewType.DISCOVER).name
        prefs[Keys.COLLECTION_STYLE] = backup.collectionStyle.toEnumOrDefault(CollectionStyle.GRID).name
        prefs[Keys.BROWSER_PREF] = backup.browserPreference.toEnumOrDefault(BrowserPreference.CUSTOM_TABS).name
        prefs[Keys.STARTUP_PAGE] = backup.startupPage.toEnumOrDefault(StartupPage.HOME).name
        prefs[Keys.SHOW_DOMAIN] = backup.showDomain
        prefs[Keys.SHOW_SNIPPET] = backup.showSnippet
        prefs[Keys.SHOW_RATING] = backup.showRating
        prefs[Keys.SHOW_FAVICON] = backup.showFavicon
        prefs[Keys.SHOW_TAGS] = backup.showTagsOnCard
        prefs[Keys.SHOW_SMART_CATEGORIES] = backup.showSmartCategories
        prefs[Keys.CUSTOM_CATEGORIES] = encodeCategoryList(
            backup.customCategories
                .map { it.trim().replace("\n", " ").take(36) }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
        )
        prefs[Keys.HOME_SORT] = backup.homeSortOrder.toEnumOrDefault(SortOrder.NEWEST).name
        prefs[Keys.COLLECTION_SORT] = backup.collectionSortOrder.toEnumOrDefault(CollectionSortOrder.RECENT).name
        prefs[Keys.USE_LEGACY_NAV_BAR] = backup.useLegacyNavBar
        prefs[Keys.NAV_BAR_SHOW_LABELS] = backup.navBarShowLabels
        prefs[Keys.NAV_BAR_BLUR] = backup.navBarBlurIntensity.coerceIn(0f, 1f)
        prefs[Keys.NAV_BAR_SIZE] = backup.navBarSize.toEnumOrDefault(NavBarSize.NORMAL).name
    }

    private fun encodeCategoryList(list: List<String>): String =
        list.joinToString("\u001F")

    private fun decodeCategoryList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\u001F")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }

    private suspend fun update(transform: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dogearDataStore.edit { transform(it) }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }
}
