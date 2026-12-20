package com.dogear.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dogear.app.BuildConfig
import com.dogear.app.data.model.AppIconOption
import com.dogear.app.data.model.AppLanguage
import com.dogear.app.data.model.BrowserPreference
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.ColorSchemeOption
import com.dogear.app.data.model.DisplayFont
import com.dogear.app.data.model.NavBarSize
import com.dogear.app.data.model.StartupPage
import com.dogear.app.data.model.ThemeMode
import com.dogear.app.ui.components.DogearBottomBar
import com.dogear.app.ui.components.DogearTab
import com.dogear.app.ui.components.formatTimestamp
import com.dogear.app.ui.theme.fontFamilyFor

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenManageTags: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings

    var showThemeDialog by remember { mutableStateOf(false) }
    var showSchemeDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCollectionStyleDialog by remember { mutableStateOf(false) }
    var showBrowserDialog by remember { mutableStateOf(false) }
    var showStartupDialog by remember { mutableStateOf(false) }
    var showCustomizeCardDialog by remember { mutableStateOf(false) }
    var showNavBarDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showImportExportDialog by remember { mutableStateOf(false) }
    var showDevMessageDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportJsonBackup(context, it) } }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importJsonBackup(context, it) } }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri -> uri?.let { viewModel.exportBrowserHtml(context, it) } }

    val importHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importBrowserHtml(context, it) } }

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
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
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
                        subtitle = settings.lastBackupAt?.let {
                            "Google Drive & local · Last: ${formatTimestamp(it)}"
                        } ?: "Google Drive & local JSON archive",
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
                        icon = Icons.Rounded.ImportExport,
                        title = "Browser Import & Export",
                        subtitle = "Netscape HTML (Chrome, Safari, Firefox)",
                        onClick = { showImportExportDialog = true }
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
                            "Liquid Glass · ${settings.navBarSize.label} · ${(settings.navBarBlurIntensity * 100).toInt()}% blur"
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
                        icon = Icons.Rounded.Email,
                        title = "Support & Feedback",
                        subtitle = "support@dogear.app",
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@dogear.app"))
                                context.startActivity(intent)
                            }
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Info,
                        title = "Developer Message",
                        subtitle = "Built with care for quiet collecting",
                        onClick = { showDevMessageDialog = true }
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
        OptionPickerDialog(
            title = "Theme mode",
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
        OptionPickerDialog(
            title = "Pick color scheme",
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
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Display font", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DisplayFont.entries.forEach { fontOption ->
                        val previewFamily = fontFamilyFor(fontOption)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (fontOption == settings.displayFont) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else Color.Transparent
                                )
                                .clickable {
                                    viewModel.setDisplayFont(fontOption)
                                    showFontDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = fontOption == settings.displayFont,
                                onClick = {
                                    viewModel.setDisplayFont(fontOption)
                                    showFontDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = fontOption.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = previewFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = fontOption.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontDialog = false }) { Text("Close") }
            }
        )
    }
    if (showAppIconDialog) {
        AlertDialog(
            onDismissRequest = { showAppIconDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("App icon", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose your launcher icon. Some launchers take a moment to refresh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppIconOption.entries.forEach { option ->
                        val selected = option == settings.appIcon
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    viewModel.setAppIcon(context, option)
                                    showAppIconDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconMiniPreview(option = option, sizeDp = 42)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppIconDialog = false }) { Text("Close") }
            }
        )
    }
    if (showLanguageDialog) {
        OptionPickerDialog(
            title = "Language",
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
    if (showCollectionStyleDialog) {
        OptionPickerDialog(
            title = "Collection Style",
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
        OptionPickerDialog(
            title = "Browser Preference",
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
        OptionPickerDialog(
            title = "Startup Page",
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
        AlertDialog(
            onDismissRequest = { showNavBarDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Navigation Bar", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            settings = settings,
                            onSelectTab = { previewTab = it },
                            applySystemInsets = false
                        )
                    }

                    ToggleDialogRow(
                        label = "Use legacy nav bar",
                        checked = settings.useLegacyNavBar,
                        onCheckedChange = viewModel::setUseLegacyNavBar
                    )
                    ToggleDialogRow(
                        label = "Show text labels",
                        checked = settings.navBarShowLabels,
                        onCheckedChange = viewModel::setNavBarShowLabels
                    )

                    if (!settings.useLegacyNavBar) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Glass blur", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${(settings.navBarBlurIntensity * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.navBarBlurIntensity,
                                onValueChange = viewModel::setNavBarBlurIntensity,
                                valueRange = 0f..1f
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Bar size", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NavBarSize.entries.forEach { sizeOption ->
                                    FilterChip(
                                        selected = settings.navBarSize == sizeOption,
                                        onClick = { viewModel.setNavBarSize(sizeOption) },
                                        label = { Text(sizeOption.label) },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showNavBarDialog = false }, shape = RoundedCornerShape(50)) {
                    Text("Done")
                }
            }
        )
    }
    if (showCustomizeCardDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeCardDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Customize Bookmark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToggleDialogRow("Show domain caption", settings.showDomain, viewModel::setShowDomain)
                    ToggleDialogRow("Show snippet text", settings.showSnippet, viewModel::setShowSnippet)
                    ToggleDialogRow("Show star ratings", settings.showRating, viewModel::setShowRating)
                    ToggleDialogRow("Show site favicon", settings.showFavicon, viewModel::setShowFavicon)
                    ToggleDialogRow("Show tag chips", settings.showTagsOnCard, viewModel::setShowTagsOnCard)
                }
            },
            confirmButton = {
                Button(onClick = { showCustomizeCardDialog = false }, shape = RoundedCornerShape(50)) {
                    Text("Done")
                }
            }
        )
    }
    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Backup & Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = buildString {
                            append("Back up all bookmarks, nested collections, tags, notes, and schedules to Google Drive or a local JSON file.")
                            settings.lastBackupAt?.let {
                                append("\n\nLast backup: ${formatTimestamp(it)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showBackupDialog = false
                            viewModel.backupToGoogleDrive(context)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Backup to Google Drive") }
                    Button(
                        onClick = {
                            showBackupDialog = false
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Restore from Google Drive / File") }
                    TextButton(
                        onClick = {
                            showBackupDialog = false
                            exportJsonLauncher.launch("dogear-backup.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export Local JSON Backup") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text("Close") }
            }
        )
    }
    if (showImportExportDialog) {
        AlertDialog(
            onDismissRequest = { showImportExportDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Browser Import & Export") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Compatible with Netscape HTML bookmarks exported from Chrome, Safari, Firefox, and Edge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showImportExportDialog = false
                            importHtmlLauncher.launch(arrayOf("text/html", "*/*"))
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Import HTML Bookmarks") }
                    Button(
                        onClick = {
                            showImportExportDialog = false
                            exportHtmlLauncher.launch("dogear-bookmarks.html")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export HTML Bookmarks") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImportExportDialog = false }) { Text("Close") }
            }
        )
    }
    if (showDevMessageDialog) {
        AlertDialog(
            onDismissRequest = { showDevMessageDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("A note from the developer") },
            text = {
                Text(
                    "Dogear is built to stay calm, local-first, and respectful of your attention. Every bookmark lives right on your device in Room — no ads, no forced accounts, and fast sharing straight from any app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showDevMessageDialog = false }) { Text("Close") }
            }
        )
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
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(option) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
