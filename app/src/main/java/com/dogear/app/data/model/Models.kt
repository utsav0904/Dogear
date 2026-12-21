package com.dogear.app.data.model

import androidx.compose.runtime.Immutable
import com.dogear.app.data.local.entity.BookmarkEntity
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.local.entity.TagEntity
import kotlinx.serialization.Serializable

@Immutable
data class CollectionWithPreview(
    val collection: CollectionEntity,
    val itemCount: Int,
    val subCollectionCount: Int,
    val previewImages: List<String>
)

@Immutable
data class ScrapedMetadata(
    val url: String,
    val domain: String,
    val title: String,
    val description: String = "",
    val imageUrl: String? = null,
    val imageUrls: List<String> = emptyList(),
    val faviconUrl: String? = null,
    val rating: Float? = null,
    val reviewCount: Int? = null,
    val suggestedAspectRatio: Float = 1.15f,
    val suggestedTags: List<String> = emptyList(),
    val subtitle: String? = null
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ColorSchemeOption(
    val label: String,
    val seedHex: Long
) {
    OLIVE_FOREST("Olive Forest", 0xFF9DB87E),
    OCEAN_SLATE("Ocean Slate", 0xFF7EB4C9),
    TERRACOTTA("Terracotta Clay", 0xFFD99A7E),
    LAVENDER_DUSK("Lavender Dusk", 0xFFB8A0D9),
    MIDNIGHT_AMBER("Midnight Amber", 0xFFD9BE78)
}

enum class DisplayFont(val label: String, val subtitle: String) {
    DEVELOPER("JetBrains Mono", "Crisp developer monospace"),
    MANROPE("Manrope", "Clean modern geometric sans"),
    ROBOTO_MONO("Roboto Mono", "Compact terminal monospace"),
    FIRA_SANS("Fira Sans", "Sharp humanist sans"),
    UBUNTU("Ubuntu", "Warm rounded modern sans"),
    EDITORIAL("Noto Serif", "Classic editorial serif"),
    SYSTEM("System", "Device default font")
}

enum class AppIconOption(
    val label: String,
    val subtitle: String,
    val bgHex: Long,
    val fgHex: Long,
    val foldHex: Long
) {
    CREAM_DOG("Dogear Paper", "Default peeking dog on warm cream", 0xFFF7E2C8, 0xFFEA580C, 0xFF1A1412),
    OLIVE_FOLD("Dogear Classic", "Previous dog emblem on charcoal", 0xFF100D0D, 0xFFF3DEC0, 0xFFDF7422),
    NIGHT_SAGE("Night Sage", "Minimal matte obsidian", 0xFF111410, 0xFFB6D497, 0xFF3E5231),
    WARM_AMBER("Warm Amber", "Cream fold on espresso bronze", 0xFF241C14, 0xFFE9CF9B, 0xFFB9824E),
    SLATE_MIST("Slate Mist", "Layered mint on midnight slate", 0xFF131C22, 0xFF8BC6D8, 0xFF4C7D8F)
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    JAPANESE("ja", "日本語"),
    HINDI("hi", "हिन्दी")
}

enum class CollectionStyle(val label: String) {
    CARD("Card"),
    COMPACT("Compact"),
    GRID("Grid")
}

enum class HomeViewType(val label: String) {
    DISCOVER("Discover"),
    MASONRY("Masonry"),
    GRID("Grid"),
    LIST("List"),
    COMPACT("Compact")
}

enum class BrowserPreference(val label: String) {
    CUSTOM_TABS("Chrome Custom Tabs"),
    EXTERNAL("External Browser")
}

enum class StartupPage(val label: String, val route: String) {
    HOME("Home", "home"),
    COLLECTIONS("Collections", "collections")
}

enum class NavBarSize(val label: String, val heightDp: Int, val iconDp: Int, val horizontalMarginDp: Int) {
    COMPACT("Compact", 52, 19, 32),
    NORMAL("Normal", 60, 21, 22),
    LARGE("Large", 68, 23, 14)
}

enum class SortOrder(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    TITLE_AZ("Title A–Z"),
    DOMAIN("Domain A–Z"),
    RATING("Highest rated")
}

enum class CollectionSortOrder(val label: String) {
    RECENT("Recently updated"),
    NAME_AZ("Name A–Z"),
    COUNT("Most items")
}

enum class HomeFilter(val label: String) {
    ALL("All Bookmarks"),
    PINNED("Pinned"),
    REMINDERS("With Reminders"),
    EXPIRING("Expiring Soon"),
    UNSORTED("Unsorted")
}

enum class SmartCategory(val label: String) {
    ALL("All"),
    HOTELS("Hotels"),
    RESTAURANTS("Restaurants"),
    CAFES("Cafes"),
    FOOD("Food & Recipes"),
    TRAVEL("Travel"),
    SHOPPING("Shopping"),
    VIDEOS("Videos"),
    TECH("Tech & Dev"),
    BOOKS("Books"),
    ARTICLES("Articles"),
    SOCIAL("Social"),
    OTHER("Other")
}

@Immutable
data class CategoryOption(
    val key: String,
    val label: String,
    val builtIn: SmartCategory? = null,
    val isCustom: Boolean = false
)

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColor: Boolean = false,
    val colorScheme: ColorSchemeOption = ColorSchemeOption.OLIVE_FOREST,
    val displayFont: DisplayFont = DisplayFont.DEVELOPER,
    val appIcon: AppIconOption = AppIconOption.CREAM_DOG,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val homeViewType: HomeViewType = HomeViewType.DISCOVER,
    val collectionStyle: CollectionStyle = CollectionStyle.GRID,
    val browserPreference: BrowserPreference = BrowserPreference.CUSTOM_TABS,
    val startupPage: StartupPage = StartupPage.HOME,
    val showDomain: Boolean = true,
    val showSnippet: Boolean = true,
    val showRating: Boolean = true,
    val showFavicon: Boolean = true,
    val showTagsOnCard: Boolean = true,
    val showSmartCategories: Boolean = true,
    val customCategories: List<String> = emptyList(),
    val isProUnlocked: Boolean = true,
    val homeSortOrder: SortOrder = SortOrder.NEWEST,
    val collectionSortOrder: CollectionSortOrder = CollectionSortOrder.RECENT,
    val lastBackupAt: Long? = null,
    val autoBackupEnabled: Boolean = false,
    val autoBackupFolderUri: String? = null,
    val autoBackupFolderLabel: String? = null,
    val useLegacyNavBar: Boolean = false,
    val navBarShowLabels: Boolean = true,
    val navBarBlurIntensity: Float = 0.72f,
    val navBarSize: NavBarSize = NavBarSize.NORMAL
)

@Serializable
data class BackupBookmark(
    val id: Long,
    val url: String,
    val domain: String,
    val title: String,
    val description: String = "",
    val note: String = "",
    val imageUrl: String? = null,
    val imageUrls: List<String> = emptyList(),
    val faviconUrl: String? = null,
    val rating: Float? = null,
    val reviewCount: Int? = null,
    val aspectRatio: Float = 1.1f,
    val dominantColor: Int? = null,
    val manualCategory: String? = null,
    val isPinned: Boolean = false,
    val reminderAt: Long? = null,
    val expiresAt: Long? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val collectionIds: List<Long> = emptyList(),
    val tagIds: List<Long> = emptyList()
)

@Serializable
data class BackupCollection(
    val id: Long,
    val name: String,
    val parentId: Long? = null,
    val colorAccent: Int? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)

@Serializable
data class BackupTag(
    val id: Long,
    val name: String,
    val colorHex: Long = 0xFF6A8A4B,
    val createdAt: Long = 0
)

@Serializable
data class BackupSettings(
    val themeMode: String = ThemeMode.DARK.name,
    val useDynamicColor: Boolean = false,
    val colorScheme: String = ColorSchemeOption.OLIVE_FOREST.name,
    val displayFont: String = DisplayFont.DEVELOPER.name,
    val appIcon: String = AppIconOption.CREAM_DOG.name,
    val language: String = AppLanguage.ENGLISH.name,
    val homeViewType: String = HomeViewType.DISCOVER.name,
    val collectionStyle: String = CollectionStyle.GRID.name,
    val browserPreference: String = BrowserPreference.CUSTOM_TABS.name,
    val startupPage: String = StartupPage.HOME.name,
    val showDomain: Boolean = true,
    val showSnippet: Boolean = true,
    val showRating: Boolean = true,
    val showFavicon: Boolean = true,
    val showTagsOnCard: Boolean = true,
    val showSmartCategories: Boolean = true,
    val customCategories: List<String> = emptyList(),
    val homeSortOrder: String = SortOrder.NEWEST.name,
    val collectionSortOrder: String = CollectionSortOrder.RECENT.name,
    val useLegacyNavBar: Boolean = false,
    val navBarShowLabels: Boolean = true,
    val navBarBlurIntensity: Float = 0.72f,
    val navBarSize: String = NavBarSize.NORMAL.name
)

@Serializable
data class BackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val collections: List<BackupCollection> = emptyList(),
    val tags: List<BackupTag> = emptyList(),
    val bookmarks: List<BackupBookmark> = emptyList(),
    val settings: BackupSettings? = null
)

data class RestoreSummary(
    val bookmarkCount: Int,
    val collectionCount: Int,
    val tagCount: Int,
    val restoredSettings: BackupSettings?
)

fun AppSettings.toBackupSettings(): BackupSettings = BackupSettings(
    themeMode = themeMode.name,
    useDynamicColor = useDynamicColor,
    colorScheme = colorScheme.name,
    displayFont = displayFont.name,
    appIcon = appIcon.name,
    language = language.name,
    homeViewType = homeViewType.name,
    collectionStyle = collectionStyle.name,
    browserPreference = browserPreference.name,
    startupPage = startupPage.name,
    showDomain = showDomain,
    showSnippet = showSnippet,
    showRating = showRating,
    showFavicon = showFavicon,
    showTagsOnCard = showTagsOnCard,
    showSmartCategories = showSmartCategories,
    customCategories = customCategories,
    homeSortOrder = homeSortOrder.name,
    collectionSortOrder = collectionSortOrder.name,
    useLegacyNavBar = useLegacyNavBar,
    navBarShowLabels = navBarShowLabels,
    navBarBlurIntensity = navBarBlurIntensity,
    navBarSize = navBarSize.name
)

fun BookmarkWithRelations.allImages(): List<String> {
    val result = linkedSetOf<String>()
    bookmark.imageUrl?.takeIf { it.isNotBlank() }?.let(result::add)
    bookmark.imageUrls.filter { it.isNotBlank() }.forEach(result::add)
    return result.toList()
}

fun BookmarkEntity.primaryImage(): String? =
    imageUrl?.takeIf { it.isNotBlank() } ?: imageUrls.firstOrNull { it.isNotBlank() }

fun CollectionEntity.displayTitle(): String = name.trim().ifEmpty { "Untitled" }
fun TagEntity.displayHash(): String = "#${name.trim()}"
