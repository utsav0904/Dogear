package com.dogear.app.ui.collections

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.model.CollectionSortOrder
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.ui.components.BookmarkImageCollage
import com.dogear.app.ui.components.BookmarkMasonryCard
import com.dogear.app.ui.components.CollectionFormDialog
import com.dogear.app.ui.components.ConfirmDeleteDialog
import com.dogear.app.ui.components.CountPillBadge
import com.dogear.app.ui.components.DogearFab
import com.dogear.app.ui.components.DogearSortMenu
import com.dogear.app.ui.components.EmptyStateView
import com.dogear.app.ui.components.PerspectiveCardDeck
import com.dogear.app.ui.components.SortMenuOption
import com.dogear.app.ui.theme.DogearMotion
import com.dogear.app.util.AdaptiveColors
import com.dogear.app.util.PaletteUtils

private enum class CollectionsTopBarMode { NORMAL, SEARCH, SELECTION }

@Composable
fun CollectionsScreen(
    uiState: CollectionsUiState,
    onOpenCollection: (Long?) -> Unit,
    onNavigateUp: () -> Boolean,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleLayoutStyle: () -> Unit,
    onSelectSortOrder: (CollectionSortOrder) -> Unit,
    onCreateCollection: (name: String, parentId: Long?) -> Unit,
    onRenameCollection: (id: Long, newName: String, newParentId: Long?) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onOpenBookmarkDetail: (Long, Rect?) -> Unit,
    onFabAddInCollection: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    onSelectCollectionStyle: (CollectionStyle) -> Unit = { onToggleLayoutStyle() },
    handleBackInternally: Boolean = true,
    selectedIds: Set<Long> = emptySet(),
    onToggleSelectBookmark: (Long) -> Unit = {},
    onSelectAllBookmarks: () -> Unit = {},
    onClearSelection: () -> Unit = {}
) {
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showViewMenu by remember { mutableStateOf(false) }
    var showFolderMenu by remember { mutableStateOf(false) }

    val viewOptions = remember {
        CollectionStyle.entries.map { style ->
            val icon = when (style) {
                CollectionStyle.GRID -> Icons.Rounded.GridView
                CollectionStyle.CARD -> Icons.Rounded.ViewAgenda
                CollectionStyle.COMPACT -> Icons.Rounded.ViewList
            }
            SortMenuOption(style, style.label, icon)
        }
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCollection by remember { mutableStateOf<CollectionEntity?>(null) }
    var deletingCollection by remember { mutableStateOf<CollectionEntity?>(null) }
    val gridState = rememberLazyStaggeredGridState()

    val selectionMode = selectedIds.isNotEmpty()
    val allVisibleSelected = uiState.bookmarksInCurrent.isNotEmpty() &&
        uiState.bookmarksInCurrent.all { it.bookmark.id in selectedIds }

    val topBarMode = when {
        selectionMode -> CollectionsTopBarMode.SELECTION
        uiState.isSearchActive -> CollectionsTopBarMode.SEARCH
        else -> CollectionsTopBarMode.NORMAL
    }

    val sortOptions = remember {
        CollectionSortOrder.entries.map { sort ->
            val icon = when (sort) {
                CollectionSortOrder.RECENT -> Icons.Rounded.Schedule
                CollectionSortOrder.NAME_AZ -> Icons.Rounded.SortByAlpha
                CollectionSortOrder.COUNT -> Icons.Rounded.FolderOpen
            }
            SortMenuOption(sort, sort.label, icon)
        }
    }

    val activeCol = uiState.breadcrumbs.lastOrNull()
    val activePreviewImages = uiState.activeCollectionPreview?.previewImages.orEmpty()
    val heroImage = activePreviewImages.firstOrNull()
    val firstBmDominant = uiState.bookmarksInCurrent.firstOrNull { it.bookmark.dominantColor != null }?.bookmark?.dominantColor

    var activeAdaptive by remember(uiState.currentCollectionId) {
        mutableStateOf<AdaptiveColors?>(
            PaletteUtils.getCachedBackdrop(heroImage)?.colors
                ?: firstBmDominant?.let { PaletteUtils.buildFrom(it) }
        )
    }

    LaunchedEffect(uiState.currentCollectionId, heroImage) {
        if (uiState.currentCollectionId != null && !heroImage.isNullOrBlank()) {
            val extracted = PaletteUtils.extractBackdropFromUrl(context, heroImage)
            if (extracted != null) {
                activeAdaptive = extracted.colors
            }
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val defaultGlow = MaterialTheme.colorScheme.background
    val targetAmbientGlow = if (activeCol != null && activeAdaptive != null) {
        if (isDark) activeAdaptive!!.backgroundTint else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
    } else {
        defaultGlow
    }
    val ambientGlow by animateColorAsState(
        targetValue = targetAmbientGlow,
        animationSpec = tween(360),
        label = "collectionAmbientGlow"
    )

    BackHandler(enabled = handleBackInternally && uiState.currentCollectionId != null && !selectionMode) {
        onNavigateUp()
    }

    val currentName = activeCol?.name ?: "Collections"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to ambientGlow,
                        0.38f to MaterialTheme.colorScheme.background,
                        1f to MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek transparent-blended top bar morphing between Normal, Search, and Selection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (activeCol != null && activeAdaptive != null && isDark) {
                            ambientGlow.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f)
                        }
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = topBarMode,
                    transitionSpec = { fadeIn(DogearMotion.enterTween(160)) togetherWith fadeOut(DogearMotion.exitTween(120)) },
                    label = "collectionsTopBar",
                    modifier = Modifier.fillMaxWidth()
                ) { mode ->
                    when (mode) {
                        CollectionsTopBarMode.SELECTION -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onClearSelection) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear selection",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${selectedIds.size} selected",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = {
                                        if (allVisibleSelected) onClearSelection()
                                        else onSelectAllBookmarks()
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (allVisibleSelected) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                                        contentDescription = if (allVisibleSelected) "Deselect all" else "Select all",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        CollectionsTopBarMode.SEARCH -> {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = { Text("Search folders & bookmarks…") },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { onToggleSearch(false) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close search")
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            )
                        }

                        CollectionsTopBarMode.NORMAL -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (activeCol != null) {
                                    IconButton(onClick = { onNavigateUp() }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.width(12.dp))
                                }
                                Text(
                                    text = currentName,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onToggleSearch(true) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search collections",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = { showCreateDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.CreateNewFolder,
                                        contentDescription = if (activeCol == null) "New collection" else "New sub-collection",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = "Sort collections",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    DogearSortMenu(
                                        expanded = showSortMenu,
                                        options = sortOptions,
                                        selected = uiState.settings.collectionSortOrder,
                                        onSelect = onSelectSortOrder,
                                        onDismiss = { showSortMenu = false }
                                    )
                                }
                                if (activeCol != null) {
                                    Box {
                                        IconButton(onClick = { showFolderMenu = true }) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "Folder actions",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showFolderMenu,
                                            onDismissRequest = { showFolderMenu = false },
                                            shape = RoundedCornerShape(22.dp),
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            tonalElevation = 4.dp,
                                            shadowElevation = 10.dp
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("New sub-collection") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.CreateNewFolder,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    showFolderMenu = false
                                                    showCreateDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Rename folder") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.Edit,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    showFolderMenu = false
                                                    editingCollection = activeCol
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "Delete folder",
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    showFolderMenu = false
                                                    deletingCollection = activeCol
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Responsive staggered grid adapting smoothly across phones, foldables, and landscape!
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 10.dp,
                    bottom = 178.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                // Header: Root overview strip OR nested Breadcrumb trail + Hero Banner
                item(span = StaggeredGridItemSpan.FullLine, key = "collections_header") {
                    AnimatedContent(
                        targetState = activeCol == null,
                        transitionSpec = { fadeIn(DogearMotion.enterTween(180)) togetherWith fadeOut(DogearMotion.exitTween(120)) },
                        label = "collectionsHeaderMode"
                    ) { isRoot ->
                        if (isRoot) {
                            CollectionsOverviewHeader(
                                folderCount = uiState.allCollections.size,
                                bookmarkCount = uiState.totalBookmarkCount,
                                currentStyle = uiState.settings.collectionStyle,
                                viewOptions = viewOptions,
                                showViewMenu = showViewMenu,
                                onToggleViewMenu = { showViewMenu = it },
                                onSelectStyle = onSelectCollectionStyle
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Breadcrumb trail
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item(key = "breadcrumb_home") {
                                        BreadcrumbChip(
                                            label = "Home",
                                            selected = false,
                                            leadingHome = true,
                                            onClick = { onOpenCollection(null) }
                                        )
                                    }
                                    items(
                                        items = uiState.breadcrumbs,
                                        key = { "bc_${it.id}" }
                                    ) { col ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            BreadcrumbChip(
                                                label = col.name,
                                                selected = col.id == uiState.currentCollectionId,
                                                leadingHome = false,
                                                onClick = { onOpenCollection(col.id) }
                                            )
                                        }
                                    }
                                }

                                // Immersive hero showcase banner for the opened folder
                                activeCol?.let { current ->
                                    CollectionHeroBanner(
                                        name = current.name,
                                        images = activePreviewImages,
                                        bookmarkCount = uiState.bookmarksInCurrent.size,
                                        subFolderCount = uiState.visibleCollections.size,
                                        adaptive = activeAdaptive,
                                        onAddBookmark = { onFabAddInCollection(current.id) },
                                        onNewSubFolder = { showCreateDialog = true },
                                        onEditFolder = { editingCollection = current }
                                    )
                                }
                            }
                        }
                    }
                }

                // Sub-folders section header when inside a folder with nested folders
                val style = uiState.settings.collectionStyle
                if (activeCol != null && uiState.visibleCollections.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "subfolders_label") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SectionCaption(
                                title = "Sub-folders",
                                count = uiState.visibleCollections.size,
                                modifier = Modifier.weight(1f)
                            )
                            CollectionViewModePill(
                                currentStyle = uiState.settings.collectionStyle,
                                viewOptions = viewOptions,
                                expanded = showViewMenu,
                                onExpandedChange = { showViewMenu = it },
                                onSelectStyle = onSelectCollectionStyle
                            )
                        }
                    }
                }

                if (uiState.visibleCollections.isNotEmpty()) {
                    if (style == CollectionStyle.GRID) {
                        items(
                            items = uiState.visibleCollections,
                            key = { "col_${it.collection.id}" },
                            contentType = { "collection_grid" }
                        ) { col ->
                            CollectionShowcaseCard(
                                item = col,
                                onClick = { onOpenCollection(col.collection.id) },
                                onLongClick = { editingCollection = col.collection },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = DogearMotion.enterTween(160),
                                    placementSpec = DogearMotion.offsetSpring,
                                    fadeOutSpec = DogearMotion.exitTween(120)
                                )
                            )
                        }
                    } else if (style == CollectionStyle.CARD) {
                        items(
                            items = uiState.visibleCollections,
                            key = { "col_${it.collection.id}" },
                            span = { StaggeredGridItemSpan.FullLine },
                            contentType = { "collection_hero" }
                        ) { col ->
                            CollectionBannerCard(
                                item = col,
                                onClick = { onOpenCollection(col.collection.id) },
                                onLongClick = { editingCollection = col.collection },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = DogearMotion.enterTween(160),
                                    placementSpec = DogearMotion.offsetSpring,
                                    fadeOutSpec = DogearMotion.exitTween(120)
                                )
                            )
                        }
                    } else {
                        items(
                            items = uiState.visibleCollections,
                            key = { "col_${it.collection.id}" },
                            span = { StaggeredGridItemSpan.FullLine },
                            contentType = { "collection_compact" }
                        ) { col ->
                            CollectionCompactRow(
                                item = col,
                                onClick = { onOpenCollection(col.collection.id) },
                                onLongClick = { editingCollection = col.collection },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = DogearMotion.enterTween(160),
                                    placementSpec = DogearMotion.offsetSpring,
                                    fadeOutSpec = DogearMotion.exitTween(120)
                                )
                            )
                        }
                    }
                }

                if (uiState.currentCollectionId != null) {
                    if (uiState.bookmarksInCurrent.isNotEmpty()) {
                        if (uiState.visibleCollections.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine, key = "col_bookmarks_header") {
                                SectionCaption(
                                    title = "Bookmarks",
                                    count = uiState.bookmarksInCurrent.size,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        items(
                            items = uiState.bookmarksInCurrent,
                            key = { "bm_${it.bookmark.id}" },
                            contentType = { "bookmark_card" }
                        ) { bm ->
                            BookmarkMasonryCard(
                                item = bm,
                                settings = uiState.settings,
                                isSelected = bm.bookmark.id in selectedIds,
                                selectionMode = selectionMode,
                                onClick = { rect ->
                                    if (selectionMode) {
                                        onToggleSelectBookmark(bm.bookmark.id)
                                    } else {
                                        onOpenBookmarkDetail(bm.bookmark.id, rect)
                                    }
                                },
                                onLongClick = { onToggleSelectBookmark(bm.bookmark.id) }
                            )
                        }
                    } else if (uiState.visibleCollections.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "empty_col") {
                            EmptyStateView(
                                icon = Icons.Rounded.FolderOpen,
                                title = "This folder is empty",
                                subtitle = "Save a link into \"$currentName\" or organize with a sub-folder."
                            )
                        }
                    }
                } else if (uiState.visibleCollections.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "empty_root_cols") {
                        EmptyStateView(
                            icon = Icons.Rounded.FolderOpen,
                            title = if (uiState.searchQuery.isNotBlank()) "No matching folders" else "No collections yet",
                            subtitle = "Group your saved links into visual folders. Tap + New to start."
                        )
                    }
                }
            }
        }

        // Rounded square FAB floating cleanly above the frosted dock (hidden while selecting)
        AnimatedVisibility(
            visible = !selectionMode,
            enter = fadeIn(DogearMotion.enterTween(150)) + scaleIn(DogearMotion.expressiveSpring(), initialScale = 0.72f),
            exit = fadeOut(DogearMotion.exitTween(110)) + scaleOut(targetScale = 0.72f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 104.dp)
        ) {
            DogearFab(
                icon = Icons.Rounded.Add,
                contentDescription = "Add collection or bookmark",
                onClick = { onFabAddInCollection(uiState.currentCollectionId) }
            )
        }
    }

    if (showCreateDialog) {
        CollectionFormDialog(
            title = if (uiState.currentCollectionId == null) "New collection" else "New sub-collection",
            confirmLabel = "Create",
            parentCandidates = uiState.allCollections,
            initialParentId = uiState.currentCollectionId,
            onConfirm = { name, parentId ->
                onCreateCollection(name, parentId)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingCollection?.let { target ->
        CollectionFormDialog(
            title = "Edit collection",
            initialName = target.name,
            confirmLabel = "Save",
            parentCandidates = uiState.allCollections.filter { it.id != target.id },
            initialParentId = target.parentId,
            onConfirm = { name, parentId ->
                onRenameCollection(target.id, name, parentId)
                editingCollection = null
            },
            onDismiss = { editingCollection = null }
        )
    }

    deletingCollection?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete \"${target.name}\"?",
            message = "Bookmarks inside won't be deleted—they'll simply be removed from this folder.",
            onConfirm = { onDeleteCollection(target.id) },
            onDismiss = { deletingCollection = null }
        )
    }
}

@Composable
private fun CollectionsOverviewHeader(
    folderCount: Int,
    bookmarkCount: Int,
    currentStyle: CollectionStyle,
    viewOptions: List<SortMenuOption<CollectionStyle>>,
    showViewMenu: Boolean,
    onToggleViewMenu: (Boolean) -> Unit,
    onSelectStyle: (CollectionStyle) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "$folderCount folder${if (folderCount == 1) "" else "s"}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "$bookmarkCount saved",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Spacer(Modifier.weight(1f))
        CollectionViewModePill(
            currentStyle = currentStyle,
            viewOptions = viewOptions,
            expanded = showViewMenu,
            onExpandedChange = onToggleViewMenu,
            onSelectStyle = onSelectStyle
        )
    }
}

@Composable
private fun CollectionViewModePill(
    currentStyle: CollectionStyle,
    viewOptions: List<SortMenuOption<CollectionStyle>>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectStyle: (CollectionStyle) -> Unit
) {
    val activeIcon = when (currentStyle) {
        CollectionStyle.GRID -> Icons.Rounded.GridView
        CollectionStyle.CARD -> Icons.Rounded.ViewAgenda
        CollectionStyle.COMPACT -> Icons.Rounded.ViewList
    }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable { onExpandedChange(true) }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = activeIcon,
                contentDescription = "Change view mode",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = currentStyle.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
        DogearSortMenu(
            expanded = expanded,
            options = viewOptions,
            selected = currentStyle,
            onSelect = onSelectStyle,
            onDismiss = { onExpandedChange(false) },
            title = "VIEW MODE"
        )
    }
}

@Composable
private fun SectionCaption(
    title: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CollectionHeroBanner(
    name: String,
    images: List<String>,
    bookmarkCount: Int,
    subFolderCount: Int,
    adaptive: AdaptiveColors?,
    onAddBookmark: () -> Unit,
    onNewSubFolder: () -> Unit,
    onEditFolder: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val hasImages = images.isNotEmpty()
    val tint = adaptive?.backgroundTint ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = adaptive?.accent ?: MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(shape)
            .background(
                if (hasImages) tint
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
    ) {
        if (hasImages) {
            BookmarkImageCollage(
                images = images,
                domain = name,
                contentDescription = name,
                decodeSizePx = 640,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to tint.copy(alpha = 0.25f),
                                0.50f to tint.copy(alpha = 0.72f),
                                1f to tint.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            )
                        )
                    )
            )
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-10).dp)
                    .size(110.dp)
                    .rotate(-12f)
            )
        }

        val textPrimary = if (hasImages) Color(0xFFF5F6F0) else MaterialTheme.colorScheme.onSurface
        val textSecondary = if (hasImages) Color(0xFFD5D7CC) else MaterialTheme.colorScheme.onSurfaceVariant
        val chipBg = if (hasImages) Color(0x5A0E100C) else MaterialTheme.colorScheme.surfaceContainerHighest
        val chipFg = if (hasImages) Color(0xFFF4F6EE) else MaterialTheme.colorScheme.onSurface

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val summary = buildString {
                    append("$bookmarkCount bookmark${if (bookmarkCount == 1) "" else "s"}")
                    if (subFolderCount > 0) {
                        append(" · $subFolderCount sub-folder${if (subFolderCount == 1) "" else "s"}")
                    }
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = textSecondary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroActionChip(
                    icon = Icons.Rounded.Add,
                    label = "Add link",
                    bg = if (hasImages) accent else MaterialTheme.colorScheme.primary,
                    fg = if (hasImages) (adaptive?.onAccent ?: Color(0xFF171A13)) else MaterialTheme.colorScheme.onPrimary,
                    onClick = onAddBookmark
                )
                HeroActionChip(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = "Sub-folder",
                    bg = chipBg,
                    fg = chipFg,
                    onClick = onNewSubFolder
                )
                HeroActionChip(
                    icon = Icons.Rounded.Edit,
                    label = "Edit",
                    bg = chipBg,
                    fg = chipFg,
                    onClick = onEditFolder
                )
            }
        }
    }
}

@Composable
private fun HeroActionChip(
    icon: ImageVector,
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun BreadcrumbChip(
    label: String,
    selected: Boolean,
    leadingHome: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingHome) {
            Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Immersive full-bleed borderless showcase card (GRID view):
 * multi-image background collage, smooth contrast scrim, floating count pill,
 * sub-folder indicator, and spring press feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionShowcaseCard(
    item: CollectionWithPreview,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.945f else 1f,
        animationSpec = DogearMotion.snappySpring(),
        label = "colCardScale"
    )
    val hasImages = item.previewImages.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(194.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        if (hasImages) {
            BookmarkImageCollage(
                images = item.previewImages,
                domain = item.collection.name,
                contentDescription = item.collection.name,
                decodeSizePx = 380,
                modifier = Modifier.fillMaxSize()
            )
            // Soft full-bleed readability scrim blending into bottom typography
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color(0x280E100C),
                                0.45f to Color(0x400E100C),
                                0.78f to Color(0xC210130E),
                                1f to Color(0xEC10130E)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 18.dp, y = (-22).dp)
                    .size(92.dp)
                    .rotate(-14f)
            )
        }

        // Top badges: optional sub-folder count (left) + item count capsule (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.subCollectionCount > 0) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (hasImages) Color(0x88121510) else MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = if (hasImages) Color(0xFFF3F5EE) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = item.subCollectionCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hasImages) Color(0xFFF3F5EE) else MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (hasImages) Color(0x9A121510) else MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.itemCount.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hasImages) Color(0xFFF5F7F0) else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Bottom title & subtle metadata
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.collection.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (hasImages) Color(0xFFF7F8F3) else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = when {
                item.itemCount == 0 && item.subCollectionCount == 0 -> "Empty folder"
                item.subCollectionCount > 0 -> "${item.itemCount} saved · ${item.subCollectionCount} folder${if (item.subCollectionCount == 1) "" else "s"}"
                else -> "${item.itemCount} saved"
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = if (hasImages) Color(0xFFD2D5CB) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Editorial wide card (CARD view): bold title & stats on the left, rounded collage mosaic on the right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionBannerCard(
    item: CollectionWithPreview,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = DogearMotion.snappySpring(),
        label = "colBannerScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(116.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.collection.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaText = buildString {
                append("${item.itemCount} bookmark${if (item.itemCount == 1) "" else "s"}")
                if (item.subCollectionCount > 0) {
                    append(" · ${item.subCollectionCount} sub-folder${if (item.subCollectionCount == 1) "" else "s"}")
                }
            }
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CountPillBadge(count = item.itemCount)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(126.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (item.previewImages.isNotEmpty()) {
                BookmarkImageCollage(
                    images = item.previewImages,
                    domain = item.collection.name,
                    contentDescription = item.collection.name,
                    decodeSizePx = 320,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

/**
 * Tactile compact list row (COMPACT view) using PerspectiveCardDeck.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionCompactRow(
    item: CollectionWithPreview,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = DogearMotion.snappySpring(),
        label = "colCompactScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PerspectiveCardDeck(
            images = item.previewImages,
            frontWidth = 42.dp,
            frontHeight = 38.dp,
            stepX = 7.dp,
            stepInsetY = 2.dp,
            cornerRadius = 8.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.collection.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.subCollectionCount > 0) {
                Text(
                    text = "${item.subCollectionCount} sub-folder${if (item.subCollectionCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        CountPillBadge(count = item.itemCount)
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
