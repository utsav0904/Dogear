package com.dogear.app.ui.collections

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.model.CollectionSortOrder
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.ui.components.BookmarkMasonryCard
import com.dogear.app.ui.components.CollectionFormDialog
import com.dogear.app.ui.components.ConfirmDeleteDialog
import com.dogear.app.ui.components.CountPillBadge
import com.dogear.app.ui.components.DogearFab
import com.dogear.app.ui.components.DogearSortMenu
import com.dogear.app.ui.components.EmptyStateView
import com.dogear.app.ui.components.OverlappingThumbnailStack
import com.dogear.app.ui.components.SortMenuOption
import com.dogear.app.ui.theme.DogearMotion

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
    selectedIds: Set<Long> = emptySet(),
    onToggleSelectBookmark: (Long) -> Unit = {},
    onSelectAllBookmarks: () -> Unit = {},
    onClearSelection: () -> Unit = {}
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showFolderMenu by remember { mutableStateOf(false) }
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

    BackHandler(enabled = uiState.currentCollectionId != null && !selectionMode) {
        onNavigateUp()
    }

    val currentName = uiState.breadcrumbs.lastOrNull()?.name ?: "Collections"

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Top bar smoothly morphing between Normal, Search, and Selection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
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
                                placeholder = { Text("Search collections…") },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { onToggleSearch(false) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close search")
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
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
                                if (uiState.currentCollectionId != null) {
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
                                    style = MaterialTheme.typography.headlineMedium,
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
                                IconButton(onClick = onToggleLayoutStyle) {
                                    val icon = when (uiState.settings.collectionStyle) {
                                        CollectionStyle.GRID -> Icons.Rounded.GridView
                                        CollectionStyle.CARD -> Icons.Rounded.ViewAgenda
                                        CollectionStyle.COMPACT -> Icons.Rounded.ViewList
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = "Toggle layout",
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
                                val activeCol = uiState.breadcrumbs.lastOrNull()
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

            // Breadcrumb chip bar matching Screenshot 2
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "breadcrumb_home") {
                    BreadcrumbChip(
                        label = "Home",
                        selected = uiState.breadcrumbs.isEmpty(),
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

            // Content: nested collections + (when drilled in) staggered masonry bookmarks
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 2.dp,
                    bottom = 178.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                val style = uiState.settings.collectionStyle
                if (uiState.visibleCollections.isNotEmpty()) {
                    if (style == CollectionStyle.GRID) {
                        items(
                            items = uiState.visibleCollections,
                            key = { "col_${it.collection.id}" },
                            contentType = { "collection_grid" }
                        ) { col ->
                            CollectionGridCard(
                                item = col,
                                onClick = { onOpenCollection(col.collection.id) },
                                onLongClick = { editingCollection = col.collection },
                                modifier = Modifier.animateItem()
                            )
                        }
                    } else {
                        items(
                            items = uiState.visibleCollections,
                            key = { "col_${it.collection.id}" },
                            span = { StaggeredGridItemSpan.FullLine },
                            contentType = { "collection_list" }
                        ) { col ->
                            CollectionListCard(
                                item = col,
                                compact = style == CollectionStyle.COMPACT,
                                onClick = { onOpenCollection(col.collection.id) },
                                onLongClick = { editingCollection = col.collection },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }

                if (uiState.currentCollectionId != null) {
                    if (uiState.bookmarksInCurrent.isNotEmpty()) {
                        if (uiState.visibleCollections.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine, key = "col_bookmarks_header") {
                                Text(
                                    text = "Bookmarks (${uiState.bookmarksInCurrent.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 2.dp)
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
                                title = "Empty collection",
                                subtitle = "Add bookmarks to \"$currentName\" or create a nested sub-collection."
                            )
                        }
                    }
                } else if (uiState.visibleCollections.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "empty_root_cols") {
                        EmptyStateView(
                            icon = Icons.Rounded.FolderOpen,
                            title = if (uiState.searchQuery.isNotBlank()) "No matching folders" else "No collections yet",
                            subtitle = "Tap + to create a collection folder."
                        )
                    }
                }
            }
        }

        // Rounded square FAB floating cleanly above the frosted dock (hidden while selecting)
        AnimatedVisibility(
            visible = !selectionMode,
            enter = fadeIn(DogearMotion.enterTween(160)) + scaleIn(DogearMotion.smoothSpring(), initialScale = 0.8f),
            exit = fadeOut(DogearMotion.exitTween(120)) + scaleOut(targetScale = 0.8f),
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
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingHome) {
            Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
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
 * 2-column dark olive folder card matching Screenshot 2.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionGridCard(
    item: CollectionWithPreview,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = item.collection.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.subCollectionCount > 0) {
                Text(
                    text = "${item.subCollectionCount} sub-folder${if (item.subCollectionCount > 1) "s" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OverlappingThumbnailStack(
                images = item.previewImages,
                itemSize = 34.dp,
                overlap = 10.dp,
                cornerRadius = 8.dp,
                showEmptySlots = true
            )
            CountPillBadge(count = item.itemCount)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionListCard(
    item: CollectionWithPreview,
    compact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OverlappingThumbnailStack(
            images = item.previewImages,
            itemSize = if (compact) 30.dp else 40.dp,
            overlap = if (compact) 12.dp else 16.dp,
            cornerRadius = 8.dp,
            showEmptySlots = true
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.collection.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                val metaText = buildString {
                    append("${item.itemCount} bookmark${if (item.itemCount == 1) "" else "s"}")
                    if (item.subCollectionCount > 0) {
                        append(" · ${item.subCollectionCount} sub-folder${if (item.subCollectionCount == 1) "" else "s"}")
                    }
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        CountPillBadge(count = item.itemCount)
    }
}
