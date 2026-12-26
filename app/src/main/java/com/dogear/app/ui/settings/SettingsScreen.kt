package com.dogear.app.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dogear.app.BuildConfig
import com.dogear.app.R
import com.dogear.app.data.model.AppIconOption
import com.dogear.app.data.model.AppLanguage
import com.dogear.app.data.model.BrowserPreference
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.ColorSchemeOption
import com.dogear.app.data.model.DisplayFont
import com.dogear.app.data.model.HomeViewType
import com.dogear.app.data.model.NavBarSize
import com.dogear.app.data.model.SmartCategory
import com.dogear.app.data.model.StartupPage
import com.dogear.app.data.model.ThemeMode
import com.dogear.app.ui.components.DogearBottomBar
import com.dogear.app.ui.components.DogearDialog
import com.dogear.app.ui.components.DogearDialogHeader
import com.dogear.app.ui.components.DogearOptionPickerDialog
import com.dogear.app.ui.components.DogearSheetButton
import com.dogear.app.ui.components.DogearSheetDivider
import com.dogear.app.ui.components.DogearSheetGroup
import com.dogear.app.ui.components.DogearSheetSecondaryButton
import com.dogear.app.ui.components.DogearSheetTextField
import com.dogear.app.ui.components.DogearTab
import com.dogear.app.ui.components.formatTimestamp
import com.dogear.app.ui.theme.fontFamilyFor
import com.dogear.app.util.BrowserUtils
import com.dogear.app.util.LocalAutoBackupHelper

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenManageTags: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val settings = uiState.settings

    var showThemeDialog by remember { mutableStateOf(false) }
    var showSchemeDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showHomeViewDialog by remember { mutableStateOf(false) }
    var showCollectionStyleDialog by remember { mutableStateOf(false) }
    var showBrowserDialog by remember { mutableStateOf(false) }
    var showStartupDialog by remember { mutableStateOf(false) }
    var showCustomizeCardDialog by remember { mutableStateOf(false) }
    var showNavBarDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportJsonBackup(context, it) } }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importJsonBackup(context, it) } }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> uri?.let { viewModel.setAutoBackupFolder(context, it) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${uiState.bookmarkCount} saved · ${uiState.collectionCount} folders",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Theme Section
            item {
                SettingsSection(title = "THEME") {
                    SettingsRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Theme mode",
                        subtitle = settings.themeMode.label,
                        onClick = { showThemeDialog = true }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.ColorLens,
                        title = "Use dynamic themes",
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "Match wallpaper colors (Material You)"
                        } else "Requires Android 12+",
                        checked = settings.useDynamicColor,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        onCheckedChange = viewModel::setUseDynamicColor
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Pick color scheme",
                        subtitle = settings.colorScheme.label,
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(settings.colorScheme.seedHex))
                            )
                        },
                        onClick = { showSchemeDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.FontDownload,
                        title = "Display font",
                        subtitle = "${settings.displayFont.label} · ${settings.displayFont.subtitle}",
                        onClick = { showFontDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Apps,
                        title = "App icon",
                        subtitle = settings.appIcon.label,
                        trailing = {
                            AppIconMiniPreview(option = settings.appIcon, sizeDp = 24)
                        },
                        onClick = { showAppIconDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Language,
                        title = "Language",
                        subtitle = settings.language.label,
                        onClick = { showLanguageDialog = true }
                    )
                }
            }

            // Data Management Section
            item {
                SettingsSection(title = "DATA MANAGEMENT") {
                    SettingsRow(
                        icon = Icons.Rounded.Backup,
                        title = "Backup & Restore",
                        subtitle = buildString {
                            if (settings.autoBackupEnabled && !settings.autoBackupFolderLabel.isNullOrBlank()) {
                                append("Auto 6h · ${settings.autoBackupFolderLabel}")
                            } else {
                                append("Local auto-sync & Google Drive")
                            }
                            settings.lastBackupAt?.let { append(" · ${formatTimestamp(it)}") }
                        },
                        onClick = { showBackupDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Label,
                        title = "Manage Tags",
                        subtitle = "${uiState.tags.size} tags created",
                        onClick = onOpenManageTags
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Category,
                        title = "Manage Categories",
                        subtitle = if (settings.customCategories.isEmpty()) {
                            "${SmartCategory.entries.size - 1} built-in · Tap to add custom"
                        } else {
                            "${settings.customCategories.size} custom · ${SmartCategory.entries.size - 1} built-in"
                        },
                        onClick = { showManageCategoriesDialog = true }
                    )
                }
            }

            // Appearance & Behavior Section
            item {
                SettingsSection(title = "APPEARANCE & BEHAVIOR") {
                    SettingsRow(
                        icon = Icons.Rounded.ViewStream,
                        title = "Navigation Bar",
                        subtitle = if (settings.useLegacyNavBar) {
                            "Legacy full-width bar"
                        } else {
                            "Liquid Glass · ${settings.navBarSize.label} · ${(settings.navBarBlurIntensity * 100).toInt()}% transparency"
                        },
                        onClick = { showNavBarDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Tune,
                        title = "Customize Bookmark",
                        subtitle = "Domain, snippet, rating, favicon & tags",
                        onClick = { showCustomizeCardDialog = true }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Smart Categories",
                        subtitle = "Auto-filter Home by Hotels, Cafes, Food & more",
                        checked = settings.showSmartCategories,
                        onCheckedChange = viewModel::setShowSmartCategories
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Dashboard,
                        title = "Home View Style",
                        subtitle = settings.homeViewType.label,
                        onClick = { showHomeViewDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.ViewModule,
                        title = "Collection Style",
                        subtitle = settings.collectionStyle.label,
                        onClick = { showCollectionStyleDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.OpenInBrowser,
                        title = "Browser Preference",
                        subtitle = settings.browserPreference.label,
                        onClick = { showBrowserDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Home,
                        title = "Startup Page",
                        subtitle = settings.startupPage.label,
                        onClick = { showStartupDialog = true }
                    )
                }
            }

            // Contact & About Section
            item {
                SettingsSection(title = "CONTACT & ABOUT") {
                    SettingsRow(
                        icon = Icons.Rounded.BugReport,
                        title = "Report an issue or feature request",
                        subtitle = "github.com/utsav0904/Dogear/issues",
                        onClick = {
                            BrowserUtils.openUrl(context, GITHUB_ISSUES_URL, settings.browserPreference)
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Info,
                        title = "Developer Message",
                        subtitle = "About Dogear, GitHub & copyright",
                        onClick = onOpenAbout
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Description,
                        title = "Open-source licenses",
                        subtitle = "Dogear v${BuildConfig.VERSION_NAME}",
                        onClick = onOpenLicenses
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    // Dialogs
    if (showThemeDialog) {
        DogearOptionPickerDialog(
            title = "Theme mode",
            icon = Icons.Rounded.DarkMode,
            subtitle = "Choose light, dark, or match system",
            options = ThemeMode.entries,
            selected = settings.themeMode,
            labelOf = { it.label },
            onSelect = {
                viewModel.setThemeMode(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }
    if (showSchemeDialog) {
        DogearOptionPickerDialog(
            title = "Pick color scheme",
            icon = Icons.Rounded.Palette,
            subtitle = "Select Dogear's tonal accent palette",
            options = ColorSchemeOption.entries,
            selected = settings.colorScheme,
            labelOf = { it.label },
            onSelect = {
                viewModel.setColorScheme(it)
                showSchemeDialog = false
            },
            onDismiss = { showSchemeDialog = false }
        )
    }
    if (showFontDialog) {
        DogearDialog(onDismissRequest = { showFontDialog = false }) {
            DogearDialogHeader(
                icon = Icons.Rounded.FontDownload,
                title = "Display font",
                subtitle = "Applies immediately across the app",
                onDismiss = { showFontDialog = false }
            )
            Spacer(Modifier.height(14.dp))
            DogearSheetGroup(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                DisplayFont.entries.forEachIndexed { index, fontOption ->
                    val selected = fontOption == settings.displayFont
                    val previewFamily = fontFamilyFor(fontOption)
                    if (index > 0) DogearSheetDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                else Color.Transparent
                            )
                            .clickable {
                                viewModel.setDisplayFont(fontOption)
                                showFontDialog = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fontOption.label,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = previewFamily,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = fontOption.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAppIconDialog) {
        DogearDialog(onDismissRequest = { showAppIconDialog = false }) {
            DogearDialogHeader(
                icon = Icons.Rounded.Apps,
                title = "App icon",
                subtitle = "Some launchers take a moment to refresh",
                onDismiss = { showAppIconDialog = false }
            )
            Spacer(Modifier.height(14.dp))
            DogearSheetGroup(
                modifier = Modifier
                    .heightIn(max = 390.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                AppIconOption.entries.forEachIndexed { index, option ->
                    val selected = option == settings.appIcon
                    if (index > 0) DogearSheetDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                else Color.Transparent
                            )
                            .clickable {
                                viewModel.setAppIcon(context, option)
                                showAppIconDialog = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconMiniPreview(option = option, sizeDp = 42)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLanguageDialog) {
        DogearOptionPickerDialog(
            title = "Language",
            icon = Icons.Rounded.Language,
            subtitle = "Preferred display language",
            options = AppLanguage.entries,
            selected = settings.language,
            labelOf = { it.label },
            onSelect = {
                viewModel.setLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
    if (showHomeViewDialog) {
        DogearOptionPickerDialog(
            title = "Home View Style",
            icon = Icons.Rounded.Dashboard,
            subtitle = "How bookmarks appear on the Home feed",
            options = HomeViewType.entries,
            selected = settings.homeViewType,
            labelOf = { it.label },
            onSelect = {
                viewModel.setHomeViewType(it)
                showHomeViewDialog = false
            },
            onDismiss = { showHomeViewDialog = false }
        )
    }
    if (showCollectionStyleDialog) {
        DogearOptionPickerDialog(
            title = "Collection Style",
            icon = Icons.Rounded.ViewModule,
            subtitle = "How folders are laid out on Collections",
            options = CollectionStyle.entries,
            selected = settings.collectionStyle,
            labelOf = { it.label },
            onSelect = {
                viewModel.setCollectionStyle(it)
                showCollectionStyleDialog = false
            },
            onDismiss = { showCollectionStyleDialog = false }
        )
    }
    if (showBrowserDialog) {
        DogearOptionPickerDialog(
            title = "Browser Preference",
            icon = Icons.Rounded.OpenInBrowser,
            subtitle = "How opened bookmark links launch",
            options = BrowserPreference.entries,
            selected = settings.browserPreference,
            labelOf = { it.label },
            onSelect = {
                viewModel.setBrowserPreference(it)
                showBrowserDialog = false
            },
            onDismiss = { showBrowserDialog = false }
        )
    }
    if (showStartupDialog) {
        DogearOptionPickerDialog(
            title = "Startup Page",
            icon = Icons.Rounded.Home,
            subtitle = "First tab shown when opening Dogear",
            options = StartupPage.entries,
            selected = settings.startupPage,
            labelOf = { it.label },
            onSelect = {
                viewModel.setStartupPage(it)
                showStartupDialog = false
            },
            onDismiss = { showStartupDialog = false }
        )
    }
    if (showNavBarDialog) {
        var previewTab by remember { mutableStateOf(DogearTab.HOME) }
        var glass by remember { mutableStateOf(settings.navBarBlurIntensity) }
        DogearDialog(onDismissRequest = { showNavBarDialog = false }) {
            DogearDialogHeader(
                icon = Icons.Rounded.ViewStream,
                title = "Navigation Bar",
                subtitle = "Customize dock style, transparency & size",
                onDismiss = { showNavBarDialog = false }
            )
            Spacer(Modifier.height(14.dp))
            // Live interactive preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                DogearBottomBar(
                    currentRoute = previewTab.route,
                    settings = settings.copy(navBarBlurIntensity = glass),
                    onSelectTab = { previewTab = it },
                    applySystemInsets = false
                )
            }
            Spacer(Modifier.height(12.dp))
            DogearSheetGroup {
                ToggleDialogRow(
                    label = "Use legacy nav bar",
                    checked = settings.useLegacyNavBar,
                    onCheckedChange = viewModel::setUseLegacyNavBar
                )
                DogearSheetDivider()
                ToggleDialogRow(
                    label = "Show text labels",
                    checked = settings.navBarShowLabels,
                    onCheckedChange = viewModel::setNavBarShowLabels
                )
            }

            if (!settings.useLegacyNavBar) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Transparency", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${(glass * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = glass,
                        onValueChange = { glass = it },
                        onValueChangeFinished = { viewModel.setNavBarBlurIntensity(glass) },
                        valueRange = 0f..1f
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NavBarSize.entries.forEach { sizeOption ->
                        val selected = settings.navBarSize == sizeOption
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { viewModel.setNavBarSize(sizeOption) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sizeOption.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            DogearSheetButton(
                text = "Done",
                onClick = { showNavBarDialog = false }
            )
        }
    }
    if (showCustomizeCardDialog) {
        DogearDialog(onDismissRequest = { showCustomizeCardDialog = false }) {
            DogearDialogHeader(
                icon = Icons.Rounded.Tune,
                title = "Customize Bookmark",
                subtitle = "Choose what appears on feed cards",
                onDismiss = { showCustomizeCardDialog = false }
            )
            Spacer(Modifier.height(14.dp))
            DogearSheetGroup {
                ToggleDialogRow("Show domain caption", settings.showDomain, viewModel::setShowDomain)
                DogearSheetDivider()
                ToggleDialogRow("Show snippet text", settings.showSnippet, viewModel::setShowSnippet)
                DogearSheetDivider()
                ToggleDialogRow("Show star ratings", settings.showRating, viewModel::setShowRating)
                DogearSheetDivider()
                ToggleDialogRow("Show site favicon", settings.showFavicon, viewModel::setShowFavicon)
                DogearSheetDivider()
                ToggleDialogRow("Show tag chips", settings.showTagsOnCard, viewModel::setShowTagsOnCard)
            }
            Spacer(Modifier.height(18.dp))
            DogearSheetButton(
                text = "Done",
                onClick = { showCustomizeCardDialog = false }
            )
        }
    }
    if (showBackupDialog) {
        val hasFolder = !settings.autoBackupFolderUri.isNullOrBlank()
        DogearDialog(onDismissRequest = { showBackupDialog = false }) {
            DogearDialogHeader(
                icon = Icons.Rounded.Backup,
                title = "Backup & Restore",
                subtitle = settings.lastBackupAt?.let { "Last backup: ${formatTimestamp(it)}" }
                    ?: "Auto-sync every 6h or manual export",
                onDismiss = { showBackupDialog = false }
            )
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "AUTO LOCAL SYNC (OPTIONAL)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                DogearSheetGroup {
                    ToggleDialogRow(
                        label = "Auto-backup every 6 hours",
                        checked = settings.autoBackupEnabled && hasFolder,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasFolder) {
                                autoBackupFolderLauncher.launch(null)
                            } else {
                                viewModel.setAutoBackupEnabled(enabled)
                            }
                        }
                    )
                    DogearSheetDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { autoBackupFolderLauncher.launch(null) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Backup folder",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = settings.autoBackupFolderLabel ?: "Tap to choose a local folder",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (hasFolder) {
                        DogearSheetDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.runAutoBackupNow(context) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sync now",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Updates ${LocalAutoBackupHelper.AUTO_BACKUP_FILE_NAME}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Includes bookmarks, folders, tags, categories, notes, schedules & all app settings. Optional auto-sync updates one rolling JSON file every ~6 hrs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                if (hasFolder) {
                    Spacer(Modifier.height(10.dp))
                    DogearSheetSecondaryButton(
                        text = "Turn Off & Clear Folder",
                        isDestructive = true,
                        onClick = { viewModel.clearAutoBackupFolder(context) }
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = "MANUAL BACKUP & RESTORE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                DogearSheetButton(
                    text = "Restore from Backup File",
                    onClick = {
                        showBackupDialog = false
                        importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                )
                Spacer(Modifier.height(10.dp))
                DogearSheetSecondaryButton(
                    text = "Export Local JSON Backup",
                    onClick = {
                        showBackupDialog = false
                        exportJsonLauncher.launch("dogear-backup.json")
                    }
                )
                Spacer(Modifier.height(10.dp))
                DogearSheetSecondaryButton(
                    text = "Backup to Google Drive",
                    onClick = {
                        showBackupDialog = false
                        viewModel.backupToGoogleDrive(context)
                    }
                )
            }
        }
    }

    if (showManageCategoriesDialog) {
        var newCategoryName by remember { mutableStateOf("") }
        DogearDialog(onDismissRequest = { showManageCategoriesDialog = false }) {
            DogearDialogHeader(
                icon = Icons.Rounded.Category,
                title = "Manage categories",
                subtitle = "Create custom shelves for Home",
                onDismiss = { showManageCategoriesDialog = false }
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DogearSheetTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    placeholder = "New category name…",
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (newCategoryName.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable(enabled = newCategoryName.isNotBlank()) {
                            viewModel.addCustomCategory(newCategoryName)
                            newCategoryName = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create category",
                        tint = if (newCategoryName.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (settings.customCategories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No custom categories yet. Create one above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    DogearSheetGroup {
                        settings.customCategories.forEachIndexed { index, catName ->
                            if (index > 0) DogearSheetDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Category,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = catName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.removeCustomCategory(catName) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete $catName",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Built-in categories (${SmartCategory.entries.size - 1}) are detected automatically. Deleting a custom category reverts its bookmarks back to Auto. Custom categories are included in backups.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            content = content
        )
    }
}

@Composable
private fun AppIconMiniPreview(
    option: AppIconOption,
    sizeDp: Int
) {
    when (option) {
        AppIconOption.CREAM_DOG -> {
            Image(
                painter = painterResource(id = R.drawable.ic_dogear_cream_logo),
                contentDescription = option.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            )
            return
        }
        AppIconOption.OLIVE_FOLD -> {
            Image(
                painter = painterResource(id = R.drawable.ic_dogear_logo),
                contentDescription = option.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            )
            return
        }
        else -> Unit
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(Color(option.bgHex)),
        contentAlignment = Alignment.Center
    ) {
        // Stylized mini dog-eared bookmark matching each adaptive vector icon
        Box(
            modifier = Modifier
                .size(width = (sizeDp * 0.42f).dp, height = (sizeDp * 0.56f).dp)
                .clip(
                    RoundedCornerShape(
                        topStart = (sizeDp * 0.08f).dp,
                        topEnd = (sizeDp * 0.18f).dp,
                        bottomStart = (sizeDp * 0.06f).dp,
                        bottomEnd = (sizeDp * 0.06f).dp
                    )
                )
                .background(Color(option.fgHex))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size((sizeDp * 0.16f).dp)
                    .clip(RoundedCornerShape(bottomStart = (sizeDp * 0.06f).dp))
                    .background(Color(option.foldHex))
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ToggleDialogRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
