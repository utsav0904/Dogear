package com.dogear.app.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.model.HomeFilter
import com.dogear.app.data.model.StartupPage
import com.dogear.app.ui.collections.CollectionsScreen
import com.dogear.app.ui.collections.CollectionsViewModel
import com.dogear.app.ui.components.AddActionChooserDialog
import com.dogear.app.ui.components.AddBookmarkUrlDialog
import com.dogear.app.ui.components.CollectionFormDialog
import com.dogear.app.ui.components.CollectionPickerDialog
import com.dogear.app.ui.components.ConfirmDeleteDialog
import com.dogear.app.ui.components.DogearBottomBar
import com.dogear.app.ui.components.DogearDialog
import com.dogear.app.ui.components.DogearDialogHeader
import com.dogear.app.ui.components.DogearSelectionBar
import com.dogear.app.ui.components.DogearSheetDivider
import com.dogear.app.ui.components.DogearSheetGroup
import com.dogear.app.ui.components.DogearSheetTextField
import com.dogear.app.ui.components.DogearTab
import com.dogear.app.ui.components.EditBookmarkDialog
import com.dogear.app.ui.components.ExpirationDialog
import com.dogear.app.ui.components.NoteDialog
import com.dogear.app.ui.components.ReminderDialog
import com.dogear.app.ui.components.TagPickerDialog
import com.dogear.app.ui.detail.BookmarkDetailOverlay
import com.dogear.app.ui.detail.DetailViewModel
import com.dogear.app.ui.home.HomeScreen
import com.dogear.app.ui.home.HomeViewModel
import com.dogear.app.ui.settings.AboutScreen
import com.dogear.app.ui.settings.LicensesScreen
import com.dogear.app.ui.settings.ManageTagsScreen
import com.dogear.app.ui.settings.SettingsScreen
import com.dogear.app.ui.settings.SettingsViewModel
import com.dogear.app.ui.share.SaveViewModel
import com.dogear.app.ui.share.ShareSaveOverlay
import com.dogear.app.ui.theme.DogearMotion
import com.dogear.app.util.BookmarkCategorizer
import com.dogear.app.util.BrowserUtils
import com.dogear.app.util.PaletteUtils
import com.dogear.app.util.UrlUtils
import kotlinx.coroutines.launch

private enum class SubScreen { NONE, MANAGE_TAGS, ABOUT, LICENSES }

@Composable
fun DogearApp(
    deepLinkBookmarkId: Long?,
    onDeepLinkConsumed: () -> Unit,
    homeViewModel: HomeViewModel = hiltViewModel(),
    collectionsViewModel: CollectionsViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    save: SaveViewModel = hiltViewModel(),
    detailViewModel: DetailViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val collectionsState by collectionsViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val activeDetail by detailViewModel.selectedBookmark.collectAsStateWithLifecycle()
    val isRefreshingDetail by detailViewModel.isRefreshing.collectAsStateWithLifecycle()

    // Track exact tapped card rect + keep item mounted while zoom-out exit animation finishes
    var detailSourceRect by remember { mutableStateOf<Rect?>(null) }
    var isDetailVisible by remember { mutableStateOf(false) }
    var displayedDetail by remember { mutableStateOf<BookmarkWithRelations?>(null) }

    LaunchedEffect(activeDetail) {
        if (activeDetail != null) {
            displayedDetail = activeDetail
            isDetailVisible = true
        } else {
            isDetailVisible = false
        }
    }

    val detailPredictiveProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    var contentPredictiveProgress by remember { mutableFloatStateOf(0f) }

    // Static GPU-cached frosted blur ONLY while overlay is mounted (avoids per-frame RenderEffect rebuilds!)
    val blurModifier = if (displayedDetail != null) {
        Modifier.blur(16.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    var currentTab by remember { mutableStateOf(DogearTab.HOME) }
    val tabBackStack = remember { mutableStateListOf(DogearTab.HOME) }
    val settingsListState = rememberLazyListState()
    val homeGrid = androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState()
    val collectionGrid = androidx.compose.runtime.key(collectionsState.currentCollectionId) {
        androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState()
    }
    var initializedStartTab by remember { mutableStateOf(false) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    var selectedBookmarkIds by remember { mutableStateOf(emptySet<Long>()) }
    var homeEntryCollectionId by remember { mutableStateOf<Long?>(null) }
    var showBulkMoveDialog by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    fun toggleBookmarkSelection(id: Long) {
        selectedBookmarkIds = if (id in selectedBookmarkIds) {
            selectedBookmarkIds - id
        } else {
            selectedBookmarkIds + id
        }
    }

    fun clearSelection() {
        selectedBookmarkIds = emptySet()
    }

    fun navigateToTab(tab: DogearTab) {
        clearSelection()
        subScreen = SubScreen.NONE
        homeEntryCollectionId = null
        // Always land on the root/main page of the tab, never a nested sub-page
        if (collectionsState.currentCollectionId != null || collectionsState.isSearchActive) {
            collectionsViewModel.openCollection(null)
        }
        if (tab != currentTab) {
            homeViewModel.setSearchActive(false)
            homeViewModel.selectCategoryKey(null)
            if (currentTab == DogearTab.SETTINGS || tab == DogearTab.SETTINGS) {
                scope.launch { settingsListState.scrollToItem(0) }
            }
        }
        if (tab == DogearTab.HOME) {
            tabBackStack.clear()
            tabBackStack.add(DogearTab.HOME)
        } else {
            tabBackStack.remove(tab)
            tabBackStack.add(tab)
        }
        currentTab = tab
    }

    // Apply startup page preference once on initial load
    LaunchedEffect(settingsState.settings.startupPage) {
        if (!initializedStartTab) {
            val start = when (settingsState.settings.startupPage) {
                StartupPage.HOME -> DogearTab.HOME
                StartupPage.COLLECTIONS -> DogearTab.COLLECTIONS
            }
            tabBackStack.clear()
            tabBackStack.add(start)
            currentTab = start
            initializedStartTab = true
        }
    }

    // Handle deep link from reminder notifications
    LaunchedEffect(deepLinkBookmarkId) {
        if (deepLinkBookmarkId != null && deepLinkBookmarkId > 0L) {
            clearSelection()
            detailViewModel.openBookmark(deepLinkBookmarkId)
            onDeepLinkConsumed()
        }
    }

    // Show settings import/export/backup snackbar status messages
    LaunchedEffect(settingsState.statusMessage) {
        settingsState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            settingsViewModel.clearStatusMessage()
        }
    }

    // Notification permission launcher for reminders on Android 13+
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingPermissionAction?.invoke()
        else android.widget.Toast.makeText(context, "Enable notifications to receive reminders", android.widget.Toast.LENGTH_LONG).show()
        pendingPermissionAction = null
    }

    fun ensureNotificationPermission(onReady: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingPermissionAction = onReady
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onReady()
        }
    }

    // Creation & modal dialog states
    var showAddChooser by remember { mutableStateOf(false) }
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var addUrlTargetCollectionId by remember { mutableStateOf<Long?>(null) }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var createCollectionParentId by remember { mutableStateOf<Long?>(null) }

    // Pending-save sheet sub-dialogs (when adding via FAB)
    var showPendingNote by remember { mutableStateOf(false) }
    var showPendingReminder by remember { mutableStateOf(false) }
    var showPendingExpiration by remember { mutableStateOf(false) }
    var showPendingEdit by remember { mutableStateOf(false) }
    var showPendingCollections by remember { mutableStateOf(false) }
    var showPendingTags by remember { mutableStateOf(false) }

    // Detail overlay sub-dialogs
    var showDetailEdit by remember { mutableStateOf(false) }
    var showDetailNote by remember { mutableStateOf(false) }
    var showDetailReminder by remember { mutableStateOf(false) }
    var showDetailExpiration by remember { mutableStateOf(false) }
    var showDetailCategory by remember { mutableStateOf(false) }
    var showDetailDelete by remember { mutableStateOf(false) }

    val selectedBookmarkItems = remember(selectedBookmarkIds, homeState.bookmarks, collectionsState.bookmarksInCurrent) {
        if (selectedBookmarkIds.isEmpty()) emptyList()
        else (homeState.bookmarks + collectionsState.bookmarksInCurrent)
            .distinctBy { it.bookmark.id }
            .filter { it.bookmark.id in selectedBookmarkIds }
    }
    val allSelectedPinned = selectedBookmarkItems.isNotEmpty() &&
        selectedBookmarkItems.all { it.bookmark.isPinned }

    // Predictive back for Bookmark Detail Overlay
    PredictiveBackHandler(enabled = activeDetail != null) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                detailPredictiveProgress.snapTo(backEvent.progress)
            }
            detailViewModel.close()
        } catch (_: CancellationException) {
            scope.launch { detailPredictiveProgress.animateTo(0f, DogearMotion.smoothSpring()) }
        }
    }

    // Predictive back for clearing bookmark multi-selection
    PredictiveBackHandler(enabled = activeDetail == null && selectedBookmarkIds.isNotEmpty()) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                contentPredictiveProgress = backEvent.progress * 0.4f
            }
            contentPredictiveProgress = 0f
            clearSelection()
        } catch (_: CancellationException) {
            contentPredictiveProgress = 0f
        }
    }

    // Predictive back for Settings sub-screens (Manage Tags / About / Licenses)
    PredictiveBackHandler(enabled = activeDetail == null && selectedBookmarkIds.isEmpty() && subScreen != SubScreen.NONE) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                contentPredictiveProgress = backEvent.progress
            }
            contentPredictiveProgress = 0f
            subScreen = SubScreen.NONE
        } catch (_: CancellationException) {
            contentPredictiveProgress = 0f
        }
    }

    // Predictive back from any Home category / tag / drawer filter / search back to main Home view
    val canResetHomeFilter = activeDetail == null &&
        selectedBookmarkIds.isEmpty() &&
        subScreen == SubScreen.NONE &&
        currentTab == DogearTab.HOME &&
        (homeState.isSearchActive ||
            homeState.selectedCategoryKey != null ||
            homeState.activeFilter != HomeFilter.ALL ||
            homeState.activeTagId != null)

    PredictiveBackHandler(enabled = canResetHomeFilter) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                contentPredictiveProgress = backEvent.progress
            }
            contentPredictiveProgress = 0f
            if (homeState.isSearchActive) {
                homeViewModel.setSearchActive(false)
            } else {
                homeViewModel.selectCategoryKey(null)
                homeViewModel.selectFilter(HomeFilter.ALL)
                homeViewModel.selectTagFilter(null)
            }
        } catch (_: CancellationException) {
            contentPredictiveProgress = 0f
        }
    }

    // Predictive back for tab history (Settings / Collections root / Home-opened folder -> back immediately!)
    val atHomeOpenedCollection = currentTab == DogearTab.COLLECTIONS &&
        homeEntryCollectionId != null &&
        collectionsState.currentCollectionId == homeEntryCollectionId
    val canPopTab = activeDetail == null &&
        !(currentTab == DogearTab.COLLECTIONS && collectionsState.isSearchActive) &&
        selectedBookmarkIds.isEmpty() &&
        subScreen == SubScreen.NONE &&
        (currentTab != DogearTab.HOME) &&
        (currentTab != DogearTab.COLLECTIONS ||
            collectionsState.currentCollectionId == null ||
            atHomeOpenedCollection)

    PredictiveBackHandler(enabled = canPopTab) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                contentPredictiveProgress = backEvent.progress
            }
            contentPredictiveProgress = 0f
            if (atHomeOpenedCollection) {
                homeEntryCollectionId = null
                collectionsViewModel.openCollection(null)
            }
            if (tabBackStack.size > 1) {
                tabBackStack.removeAt(tabBackStack.lastIndex)
                currentTab = tabBackStack.last()
            } else {
                navigateToTab(DogearTab.HOME)
            }
        } catch (_: CancellationException) {
            contentPredictiveProgress = 0f
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier),
            drawerState = drawerState,
            gesturesEnabled = currentTab == DogearTab.HOME && !isDetailVisible && subScreen == SubScreen.NONE,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawerContentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(290.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = "Dogear",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        Text(
                            text = "${settingsState.bookmarkCount} bookmarks · ${settingsState.collectionCount} folders",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        Spacer(Modifier.height(10.dp))

                        val filterIcons = mapOf(
                            HomeFilter.ALL to Icons.Rounded.Bookmark,
                            HomeFilter.PINNED to Icons.Rounded.PushPin,
                            HomeFilter.REMINDERS to Icons.Rounded.NotificationsActive,
                            HomeFilter.EXPIRING to Icons.Rounded.Schedule,
                            HomeFilter.UNSORTED to Icons.Rounded.FolderOpen
                        )

                        HomeFilter.entries.forEach { filter ->
                            val selected = homeState.activeTagId == null && homeState.activeFilter == filter
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = filterIcons[filter] ?: Icons.Rounded.Bookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = { Text(filter.label) },
                                selected = selected,
                                onClick = {
                                    homeViewModel.selectFilter(filter)
                                    navigateToTab(DogearTab.HOME)
                                    scope.launch { drawerState.close() }
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    unselectedContainerColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(50)
                            )
                        }

                        if (homeState.allTags.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "TAGS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            homeState.allTags.forEach { tag ->
                                val selected = homeState.activeTagId == tag.id
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Label,
                                            contentDescription = null,
                                            tint = Color(tag.colorHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text("#${tag.name}") },
                                    selected = selected,
                                    onClick = {
                                        homeViewModel.selectTagFilter(tag.id)
                                        navigateToTab(DogearTab.HOME)
                                        scope.launch { drawerState.close() }
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedContainerColor = Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (subScreen == SubScreen.NONE) 88.dp else 16.dp)
                    )
                }
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = contentPredictiveProgress
                                if (p > 0f) {
                                    val s = 1f - p * 0.06f
                                    scaleX = s
                                    scaleY = s
                                    translationX = p * 16.dp.toPx()
                                }
                            },
                        targetState = Pair(currentTab, subScreen),
                        transitionSpec = {
                            val dir = when {
                                targetState.second != initialState.second ->
                                    if (targetState.second != SubScreen.NONE) 1 else -1
                                else -> targetState.first.ordinal.compareTo(initialState.first.ordinal)
                            }
                            if (dir != 0) {
                                (slideInHorizontally(DogearMotion.enterTween(220)) { (it * 0.08f * dir).toInt() } +
                                    fadeIn(DogearMotion.enterTween(180))) togetherWith
                                    (slideOutHorizontally(DogearMotion.exitTween(160)) { (-it * 0.06f * dir).toInt() } +
                                        fadeOut(DogearMotion.exitTween(120)))
                            } else {
                                fadeIn(DogearMotion.enterTween(160)) togetherWith
                                    fadeOut(DogearMotion.exitTween(110))
                            }
                        },
                        label = "mainTabContent"
                    ) { (tab, sub) ->
                        when {
                            sub == SubScreen.MANAGE_TAGS -> {
                                ManageTagsScreen(
                                    tags = settingsState.tags,
                                    onBack = { subScreen = SubScreen.NONE },
                                    onCreateTag = settingsViewModel::createTag,
                                    onUpdateTag = settingsViewModel::updateTag,
                                    onDeleteTag = settingsViewModel::deleteTag
                                )
                            }
                            sub == SubScreen.ABOUT -> {
                                AboutScreen(
                                    browserPreference = settingsState.settings.browserPreference,
                                    onBack = { subScreen = SubScreen.NONE },
                                    onOpenLicenses = { subScreen = SubScreen.LICENSES }
                                )
                            }
                            sub == SubScreen.LICENSES -> {
                                LicensesScreen(onBack = { subScreen = SubScreen.NONE })
                            }
                            tab == DogearTab.HOME -> {
                                HomeScreen(
                                    uiState = homeState,
                                    gridState = homeGrid,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    onToggleSearch = homeViewModel::setSearchActive,
                                    onSearchQueryChange = homeViewModel::setSearchQuery,
                                    onSelectSortOrder = homeViewModel::setSortOrder,
                                    onSelectViewType = homeViewModel::setHomeViewType,
                                    onSelectCategory = homeViewModel::selectCategoryKey,
                                    onOpenCollectionsTab = { navigateToTab(DogearTab.COLLECTIONS) },
                                    onOpenCollection = { colId ->
                                        clearSelection()
                                        subScreen = SubScreen.NONE
                                        homeEntryCollectionId = colId
                                        collectionsViewModel.openCollection(colId)
                                        tabBackStack.remove(DogearTab.COLLECTIONS)
                                        tabBackStack.add(DogearTab.COLLECTIONS)
                                        currentTab = DogearTab.COLLECTIONS
                                    },
                                    onClearFilter = {
                                        homeViewModel.selectFilter(HomeFilter.ALL)
                                        homeViewModel.selectTagFilter(null)
                                        homeViewModel.selectCategoryKey(null)
                                    },
                                    onOpenBookmarkDetail = { id, rect ->
                                        detailSourceRect = rect
                                        detailViewModel.openBookmark(id)
                                    },
                                    onFabClick = {
                                        addUrlTargetCollectionId = null
                                        createCollectionParentId = null
                                        showAddChooser = true
                                    },
                                    selectedIds = selectedBookmarkIds,
                                    onToggleSelectBookmark = ::toggleBookmarkSelection,
                                    onSelectAllBookmarks = {
                                        selectedBookmarkIds = homeState.bookmarks.map { it.bookmark.id }.toSet()
                                    },
                                    onClearSelection = ::clearSelection
                                )
                            }
                            tab == DogearTab.COLLECTIONS -> {
                                CollectionsScreen(
                                    uiState = collectionsState,
                                    gridState = collectionGrid,
                                    onOpenCollection = { colId ->
                                        clearSelection()
                                        if (colId == null) homeEntryCollectionId = null
                                        collectionsViewModel.openCollection(colId)
                                    },
                                    onNavigateUp = {
                                        clearSelection()
                                        if (homeEntryCollectionId != null &&
                                            collectionsState.currentCollectionId == homeEntryCollectionId
                                        ) {
                                            homeEntryCollectionId = null
                                            collectionsViewModel.openCollection(null)
                                            if (tabBackStack.size > 1) {
                                                tabBackStack.removeAt(tabBackStack.lastIndex)
                                                currentTab = tabBackStack.last()
                                            } else {
                                                navigateToTab(DogearTab.HOME)
                                            }
                                            true
                                        } else {
                                            collectionsViewModel.navigateUp()
                                        }
                                    },
                                    handleBackInternally = activeDetail == null && currentTab == DogearTab.COLLECTIONS &&
                                        (!atHomeOpenedCollection || collectionsState.isSearchActive),
                                    onToggleSearch = collectionsViewModel::setSearchActive,
                                    onSearchQueryChange = collectionsViewModel::setSearchQuery,
                                    onToggleLayoutStyle = collectionsViewModel::toggleLayoutStyle,
                                    onSelectSortOrder = collectionsViewModel::setSortOrder,
                                    onCreateCollection = collectionsViewModel::createCollection,
                                    onRenameCollection = collectionsViewModel::renameCollection,
                                    onDeleteCollection = collectionsViewModel::deleteCollection,
                                    onOpenBookmarkDetail = { id, rect ->
                                        detailSourceRect = rect
                                        detailViewModel.openBookmark(id)
                                    },
                                    onFabAddInCollection = { parentId ->
                                        addUrlTargetCollectionId = parentId
                                        createCollectionParentId = parentId
                                        showAddChooser = true
                                    },
                                    selectedIds = selectedBookmarkIds,
                                    onToggleSelectBookmark = ::toggleBookmarkSelection,
                                    onSelectAllBookmarks = {
                                        selectedBookmarkIds = collectionsState.bookmarksInCurrent
                                            .map { it.bookmark.id }
                                            .toSet()
                                    },
                                    onClearSelection = ::clearSelection,
                                    onSelectCollectionStyle = collectionsViewModel::setCollectionStyle
                                )
                            }
                            tab == DogearTab.SETTINGS -> {
                                SettingsScreen(
                                    uiState = settingsState,
                                    viewModel = settingsViewModel,
                                    onOpenManageTags = { subScreen = SubScreen.MANAGE_TAGS },
                                    onOpenAbout = { subScreen = SubScreen.ABOUT },
                                    onOpenLicenses = { subScreen = SubScreen.LICENSES },
                                    listState = settingsListState
                                )
                            }
                        }
                    }

                    // Liquid-glass floating capsule nav bar morphing into multi-select action bar
                    if (subScreen == SubScreen.NONE) {
                        AnimatedContent(
                            targetState = selectedBookmarkIds.isNotEmpty(),
                            transitionSpec = {
                                (slideInVertically(DogearMotion.enterTween(200)) { it / 2 } +
                                    fadeIn(DogearMotion.enterTween(150))) togetherWith
                                    (slideOutVertically(DogearMotion.exitTween(140)) { it / 2 } +
                                        fadeOut(DogearMotion.exitTween(110)))
                            },
                            label = "bottomBarMorph",
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) { inSelectionMode ->
                            if (inSelectionMode) {
                                DogearSelectionBar(
                                    allSelectedPinned = allSelectedPinned,
                                    settings = settingsState.settings,
                                    onPinToggle = {
                                        val ids = selectedBookmarkIds
                                        val count = ids.size
                                        val nextPinned = !allSelectedPinned
                                        homeViewModel.setPinnedBatch(ids, nextPinned)
                                        clearSelection()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (nextPinned) {
                                                    if (count == 1) "Pinned bookmark" else "Pinned $count bookmarks"
                                                } else {
                                                    if (count == 1) "Unpinned bookmark" else "Unpinned $count bookmarks"
                                                }
                                            )
                                        }
                                    },
                                    onMove = { showBulkMoveDialog = true },
                                    onCopy = {
                                        val urls = selectedBookmarkItems.joinToString("\n") { it.bookmark.url }
                                        val count = selectedBookmarkItems.size
                                        if (urls.isNotBlank()) {
                                            BrowserUtils.copyToClipboard(context, urls)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (count == 1) "Link copied" else "Copied $count links"
                                                )
                                            }
                                        }
                                        clearSelection()
                                    },
                                    onShare = {
                                        val sharePayload = selectedBookmarkItems.joinToString("\n\n") {
                                            "${it.bookmark.title}\n${it.bookmark.url}"
                                        }
                                        if (sharePayload.isNotBlank()) {
                                            BrowserUtils.shareText(context, sharePayload)
                                        }
                                        clearSelection()
                                    },
                                    onDelete = { showBulkDeleteDialog = true }
                                )
                            } else {
                                DogearBottomBar(
                                    currentRoute = currentTab.route,
                                    settings = settingsState.settings,
                                    onSelectTab = ::navigateToTab
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating adaptive Bookmark Detail Overlay zooming straight out of the tapped card
        displayedDetail?.let { detailItem ->
            BookmarkDetailOverlay(
                item = detailItem,
                visible = isDetailVisible,
                sourceRect = detailSourceRect,
                predictiveBackProgress = { detailPredictiveProgress.value },
                isRefreshing = isRefreshingDetail,
                onDismiss = { detailViewModel.close() },
                onExitAnimationEnd = {
                    if (!isDetailVisible) {
                        scope.launch { detailPredictiveProgress.snapTo(0f) }
                        displayedDetail = null
                        detailSourceRect = null
                    }
                },
                onRefresh = {
                    detailViewModel.refreshMetadata(detailItem.bookmark.id) { updated ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (updated) "Preview refreshed" else "No newer preview found"
                            )
                        }
                    }
                },
                onOpenUrl = { toolbarTint ->
                    BrowserUtils.openUrl(
                        context = context,
                        rawUrl = detailItem.bookmark.url,
                        preference = settingsState.settings.browserPreference,
                        toolbarColor = toolbarTint
                    )
                },
                onCopyLink = {
                    BrowserUtils.copyToClipboard(context, detailItem.bookmark.url)
                    scope.launch { snackbarHostState.showSnackbar("Link copied") }
                },
                onShare = {
                    BrowserUtils.shareText(
                        context,
                        "${detailItem.bookmark.title}\n${detailItem.bookmark.url}"
                    )
                },
                onDeleteRequest = { showDetailDelete = true },
                onEditRequest = { showDetailEdit = true },
                onNoteRequest = { showDetailNote = true },
                onReminderRequest = {
                    ensureNotificationPermission { showDetailReminder = true }
                },
                onExpirationRequest = { showDetailExpiration = true },
                onCategoryRequest = { showDetailCategory = true },
                onTogglePin = {
                    val currentlyPinned = detailItem.bookmark.isPinned
                    detailViewModel.togglePin(detailItem.bookmark.id, currentlyPinned)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (currentlyPinned) "Unpinned bookmark" else "Pinned to top"
                        )
                    }
                },
                onColorExtracted = { argb ->
                    detailViewModel.saveDominantColor(detailItem.bookmark.id, argb)
                }
            )
        }

        // In-app Save Bookmark bottom sheet overlay (when adding via FAB)
        val pending = save.pending
        if (save.loading || pending != null) {
            ShareSaveOverlay(
                isLoading = save.loading,
                pending = pending,
                collections = homeState.allCollections,
                isSaving = save.saving,
                error = save.error,
                onSkipPreview = save::skipPreview,
                onDismiss = save::dismiss,
                onSave = save::save,
                onToggleCollection = { colId ->
                    save.updatePendingSave { p ->
                        val next = if (p.selectedCollectionIds.contains(colId)) {
                            p.selectedCollectionIds - colId
                        } else {
                            p.selectedCollectionIds + colId
                        }
                        p.copy(selectedCollectionIds = next)
                    }
                },
                onNoteClick = { showPendingNote = true },
                onReminderClick = {
                    ensureNotificationPermission { showPendingReminder = true }
                },
                onMoveToCollectionClick = { showPendingCollections = true },
                onExpirationClick = { showPendingExpiration = true },
                onEditClick = { showPendingEdit = true },
                onManageTagsClick = { showPendingTags = true }
            )
        }
    }

    LaunchedEffect(save.saved) {
        if (save.saved) {
            save.dismiss()
            scope.launch { snackbarHostState.showSnackbar("Bookmark saved") }
        }
    }

    // FAB & Add URL dialogs
    if (showAddChooser) {
        AddActionChooserDialog(
            onAddBookmark = { showAddUrlDialog = true },
            onCreateCollection = { showCreateCollectionDialog = true },
            onDismiss = { showAddChooser = false }
        )
    }

    if (showAddUrlDialog) {
        AddBookmarkUrlDialog(
            isLoading = save.loading,
            onSubmitUrl = { url ->
                showAddUrlDialog = false
                save.start(url, defaultCollectionId = addUrlTargetCollectionId)
            },
            onDismiss = { showAddUrlDialog = false }
        )
    }

    if (showCreateCollectionDialog) {
        CollectionFormDialog(
            title = if (createCollectionParentId == null) "New collection" else "New sub-collection",
            confirmLabel = "Create",
            parentCandidates = collectionsState.allCollections,
            initialParentId = createCollectionParentId,
            onConfirm = { name, parentId ->
                homeViewModel.createCollection(name, parentId)
                showCreateCollectionDialog = false
            },
            onDismiss = { showCreateCollectionDialog = false }
        )
    }

    // Pending-save sheet sub-dialogs
    save.pending?.let { current ->
        if (showPendingNote) {
            NoteDialog(
                initialNote = current.note,
                onSave = { note ->
                    save.updatePendingSave { it.copy(note = note) }
                    showPendingNote = false
                },
                onDismiss = { showPendingNote = false }
            )
        }
        if (showPendingReminder) {
            ReminderDialog(
                currentReminderAt = current.reminderAt,
                onSelect = { ts -> save.updatePendingSave { it.copy(reminderAt = ts) } },
                onDismiss = { showPendingReminder = false }
            )
        }
        if (showPendingExpiration) {
            ExpirationDialog(
                currentExpiresAt = current.expiresAt,
                onSelect = { ts -> save.updatePendingSave { it.copy(expiresAt = ts) } },
                onDismiss = { showPendingExpiration = false }
            )
        }
        if (showPendingEdit) {
            EditBookmarkDialog(
                initialTitle = current.metadata.title,
                initialUrl = current.metadata.url,
                initialDescription = current.metadata.description,
                onSave = { title, url, desc ->
                    val normalized = UrlUtils.normalizeUrl(url)
                    save.updatePendingSave { p ->
                        p.copy(
                            metadata = p.metadata.copy(
                                title = title.ifBlank { UrlUtils.extractDomain(normalized) },
                                url = normalized,
                                domain = UrlUtils.extractDomain(normalized),
                                description = desc
                            )
                        )
                    }
                    showPendingEdit = false
                },
                onDismiss = { showPendingEdit = false }
            )
        }
        if (showPendingCollections) {
            CollectionPickerDialog(
                collections = homeState.allCollections,
                selectedIds = current.selectedCollectionIds,
                onConfirm = { ids ->
                    save.updatePendingSave { it.copy(selectedCollectionIds = ids) }
                    showPendingCollections = false
                },
                onCreateCollection = homeViewModel::createPickerCollection,
                onDismiss = { showPendingCollections = false }
            )
        }
        if (showPendingTags) {
            TagPickerDialog(
                allTags = homeState.allTags,
                selectedIds = current.selectedTagIds,
                onConfirm = { ids ->
                    save.updatePendingSave { it.copy(selectedTagIds = ids) }
                    showPendingTags = false
                },
                onCreateTag = homeViewModel::createTag,
                onDismiss = { showPendingTags = false }
            )
        }
    }

    // Detail overlay sub-dialogs dynamically themed from the active bookmark's palette
    activeDetail?.let { detailItem ->
        val bm = detailItem.bookmark
        val primaryImg = bm.imageUrl?.takeIf { it.isNotBlank() } ?: bm.imageUrls.firstOrNull { it.isNotBlank() }
        val baseScheme = MaterialTheme.colorScheme
        val detailScheme = remember(bm.id, primaryImg, bm.dominantColor, baseScheme) {
            val adaptive = PaletteUtils.getCachedBackdrop(primaryImg)?.colors
                ?: bm.dominantColor?.let { PaletteUtils.buildFrom(it) }
                ?: PaletteUtils.fallback()
            PaletteUtils.buildColorScheme(adaptive, baseScheme)
        }
        MaterialTheme(
            colorScheme = detailScheme,
            typography = MaterialTheme.typography
        ) {
            if (showDetailEdit) {
                EditBookmarkDialog(
                    initialTitle = bm.title,
                    initialUrl = bm.url,
                    initialDescription = bm.description,
                    onSave = { title, url, desc ->
                        detailViewModel.editBookmark(bm.id, title, url, desc)
                        showDetailEdit = false
                    },
                    onDismiss = { showDetailEdit = false }
                )
            }
            if (showDetailNote) {
                NoteDialog(
                    initialNote = bm.note,
                    onSave = { note ->
                        detailViewModel.updateNote(bm.id, note)
                        showDetailNote = false
                    },
                    onDismiss = { showDetailNote = false }
                )
            }
            if (showDetailReminder) {
                ReminderDialog(
                    currentReminderAt = bm.reminderAt,
                    onSelect = { ts ->
                        detailViewModel.updateReminder(bm.id, ts)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (ts != null) "Reminder scheduled" else "Reminder removed"
                            )
                        }
                    },
                    onDismiss = { showDetailReminder = false }
                )
            }
            if (showDetailExpiration) {
                ExpirationDialog(
                    currentExpiresAt = bm.expiresAt,
                    onSelect = { ts ->
                        detailViewModel.updateExpiration(bm.id, ts)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (ts != null) "Auto-expiration set" else "Expiration removed"
                            )
                        }
                    },
                    onDismiss = { showDetailExpiration = false }
                )
            }
            if (showDetailCategory) {
                val autoCategory = remember(detailItem) {
                    BookmarkCategorizer.autoCategorize(detailItem)
                }
                val currentOption = BookmarkCategorizer.parseManualOption(bm.manualCategory)
                val allOptions = remember(settingsState.settings.customCategories) {
                    BookmarkCategorizer.allOptions(settingsState.settings.customCategories)
                }
                val customOptions = remember(allOptions) { allOptions.filter { it.isCustom } }
                val builtInOptions = remember(allOptions) { allOptions.filterNot { it.isCustom } }
                var newCategoryName by remember { mutableStateOf("") }

                DogearDialog(onDismissRequest = { showDetailCategory = false }) {
                    DogearDialogHeader(
                        icon = Icons.Rounded.Category,
                        title = "Bookmark category",
                        subtitle = "Pick a category or create your own",
                        onDismiss = { showDetailCategory = false }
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
                            placeholder = "Create category…",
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
                                    val draft = newCategoryName
                                    newCategoryName = ""
                                    detailViewModel.createAndAssignCategory(bm.id, draft) { savedName ->
                                        if (savedName != null) {
                                            showDetailCategory = false
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Moved to $savedName")
                                            }
                                        }
                                    }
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 330.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        DogearSheetGroup {
                            CategorySheetRow(
                                label = "Auto (${autoCategory.label})",
                                subtitle = "Automatically classified from link details",
                                isAuto = true,
                                selected = currentOption == null,
                                onClick = {
                                    detailViewModel.updateManualCategoryKey(bm.id, null)
                                    showDetailCategory = false
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Category set to Auto (${autoCategory.label})")
                                    }
                                }
                            )
                            customOptions.forEach { option ->
                                DogearSheetDivider()
                                CategorySheetRow(
                                    label = option.label,
                                    subtitle = "Custom category",
                                    isAuto = false,
                                    selected = currentOption?.key == option.key,
                                    onClick = {
                                        detailViewModel.updateManualCategoryKey(bm.id, option.key)
                                        showDetailCategory = false
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Moved to ${option.label}")
                                        }
                                    }
                                )
                            }
                            builtInOptions.forEach { option ->
                                DogearSheetDivider()
                                CategorySheetRow(
                                    label = option.label,
                                    subtitle = null,
                                    isAuto = false,
                                    selected = currentOption?.key == option.key,
                                    onClick = {
                                        detailViewModel.updateManualCategoryKey(bm.id, option.key)
                                        showDetailCategory = false
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Moved to ${option.label}")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            if (showDetailDelete) {
                ConfirmDeleteDialog(
                    title = "Delete bookmark?",
                    message = "Remove \"${bm.title}\" from Dogear?",
                    onConfirm = {
                        detailViewModel.deleteBookmark(bm.id)
                        scope.launch { snackbarHostState.showSnackbar("Bookmark deleted") }
                    },
                    onDismiss = { showDetailDelete = false }
                )
            }
        }
    }

    // Bulk multi-select dialogs (adopt bookmark palette when a single bookmark is selected)
    val singleSelectedBm = selectedBookmarkItems.singleOrNull()?.bookmark
    val baseBulkScheme = MaterialTheme.colorScheme
    val bulkDialogScheme = remember(singleSelectedBm?.id, singleSelectedBm?.dominantColor, singleSelectedBm?.imageUrl, baseBulkScheme) {
        if (singleSelectedBm == null) {
            baseBulkScheme
        } else {
            val img = singleSelectedBm.imageUrl?.takeIf { it.isNotBlank() }
                ?: singleSelectedBm.imageUrls.firstOrNull { it.isNotBlank() }
            val adaptive = PaletteUtils.getCachedBackdrop(img)?.colors
                ?: singleSelectedBm.dominantColor?.let { PaletteUtils.buildFrom(it) }
            if (adaptive != null) PaletteUtils.buildColorScheme(adaptive, baseBulkScheme) else baseBulkScheme
        }
    }

    MaterialTheme(
        colorScheme = bulkDialogScheme,
        typography = MaterialTheme.typography
    ) {
        if (showBulkMoveDialog && selectedBookmarkIds.isNotEmpty()) {
            val sharedCollectionIds = remember(selectedBookmarkItems) {
                if (selectedBookmarkItems.isEmpty()) emptySet()
                else selectedBookmarkItems
                    .map { item -> item.collections.map { it.id }.toSet() }
                    .reduce { acc, set -> acc.intersect(set) }
            }
            val count = selectedBookmarkIds.size
            CollectionPickerDialog(
                collections = homeState.allCollections,
                selectedIds = sharedCollectionIds,
                title = if (count == 1) "Move bookmark" else "Move $count bookmarks",
                subtitle = "Choose destination collections",
                onConfirm = { chosenIds ->
                    val ids = selectedBookmarkIds
                    homeViewModel.moveBookmarksToCollections(ids, chosenIds)
                    showBulkMoveDialog = false
                    clearSelection()
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (count == 1) "Updated collection" else "Moved $count bookmarks"
                        )
                    }
                },
                onCreateCollection = homeViewModel::createPickerCollection,
                onDismiss = { showBulkMoveDialog = false }
            )
        }

        if (showBulkDeleteDialog && selectedBookmarkIds.isNotEmpty()) {
            val count = selectedBookmarkIds.size
            ConfirmDeleteDialog(
                title = if (count == 1) "Delete bookmark?" else "Delete $count bookmarks?",
                message = if (count == 1) {
                    "Remove \"${selectedBookmarkItems.firstOrNull()?.bookmark?.title ?: "this bookmark"}\" from Dogear?"
                } else {
                    "Remove $count selected bookmarks from Dogear? This cannot be undone."
                },
                confirmLabel = if (count == 1) "Delete" else "Delete $count",
                onConfirm = {
                    val ids = selectedBookmarkIds
                    homeViewModel.deleteBookmarks(ids)
                    clearSelection()
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (count == 1) "Bookmark deleted" else "Deleted $count bookmarks"
                        )
                    }
                },
                onDismiss = { showBulkDeleteDialog = false }
            )
        }
    }
}

@Composable
private fun CategorySheetRow(
    label: String,
    subtitle: String?,
    isAuto: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isAuto) Icons.Rounded.AutoAwesome else Icons.Rounded.Category,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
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
