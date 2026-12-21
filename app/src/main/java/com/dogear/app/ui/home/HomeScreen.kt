package com.dogear.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dogear.app.data.model.HomeFilter
import com.dogear.app.data.model.HomeViewType
import com.dogear.app.data.model.SmartCategory
import com.dogear.app.data.model.SortOrder
import com.dogear.app.ui.components.BookmarkCompactCard
import com.dogear.app.ui.components.BookmarkListCard
import com.dogear.app.ui.components.BookmarkMasonryCard
import com.dogear.app.ui.components.BookmarkQuickTile
import com.dogear.app.ui.components.BookmarkShelfCard
import com.dogear.app.ui.components.DogearFab
import com.dogear.app.ui.components.DogearSortMenu
import com.dogear.app.ui.components.EmptyStateView
import com.dogear.app.ui.components.SortMenuOption
import com.dogear.app.ui.theme.DogearMotion
import com.dogear.app.util.PaletteUtils

private enum class HomeTopBarMode { NORMAL, SEARCH, SELECTION }

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenDrawer: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onSelectViewType: (HomeViewType) -> Unit = {},
    onSelectCategory: (SmartCategory) -> Unit = {},
    onClearFilter: () -> Unit,
    onOpenBookmarkDetail: (Long, Rect?) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedIds: Set<Long> = emptySet(),
    onToggleSelectBookmark: (Long) -> Unit = {},
    onSelectAllBookmarks: () -> Unit = {},
    onClearSelection: () -> Unit = {}
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showViewMenu by remember { mutableStateOf(false) }
    val gridState = rememberLazyStaggeredGridState()
    val selectionMode = selectedIds.isNotEmpty()
    val allVisibleSelected = uiState.bookmarks.isNotEmpty() &&
        uiState.bookmarks.all { it.bookmark.id in selectedIds }

    val viewOptions = remember {
        HomeViewType.entries.map { vt ->
            val icon = when (vt) {
                HomeViewType.DISCOVER -> Icons.Rounded.ViewCarousel
                HomeViewType.MASONRY -> Icons.Rounded.Dashboard
                HomeViewType.GRID -> Icons.Rounded.GridView
                HomeViewType.LIST -> Icons.Rounded.ViewAgenda
                HomeViewType.COMPACT -> Icons.Rounded.ViewList
            }
            SortMenuOption(vt, vt.label, icon)
        }
    }

    val topBarMode = when {
        selectionMode -> HomeTopBarMode.SELECTION
        uiState.isSearchActive -> HomeTopBarMode.SEARCH
        else -> HomeTopBarMode.NORMAL
    }

    val sortOptions = remember {
        SortOrder.entries.map { sort ->
            val icon = when (sort) {
                SortOrder.NEWEST -> Icons.Rounded.Schedule
                SortOrder.OLDEST -> Icons.Rounded.History
                SortOrder.TITLE_AZ -> Icons.Rounded.SortByAlpha
                SortOrder.DOMAIN -> Icons.Rounded.Language
                SortOrder.RATING -> Icons.Rounded.Star
            }
            SortMenuOption(sort, sort.label, icon)
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val firstHeroColor = uiState.bookmarks.firstOrNull { it.bookmark.dominantColor != null }?.bookmark?.dominantColor
    val ambientTarget = if (
        isDark &&
        uiState.settings.homeViewType == HomeViewType.DISCOVER &&
        firstHeroColor != null
    ) {
        remember(firstHeroColor) { PaletteUtils.buildFrom(firstHeroColor).backgroundTint }
    } else {
        MaterialTheme.colorScheme.background
    }
    val ambientTopGlow by animateColorAsState(
        targetValue = ambientTarget,
        animationSpec = DogearMotion.enterTween(380),
        label = "homeAmbientGlow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to ambientTopGlow,
                        0.32f to MaterialTheme.colorScheme.background,
                        1f to MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar smoothly morphing between Normal, Search, and Selection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDark && uiState.settings.homeViewType == HomeViewType.DISCOVER) {
                            ambientTopGlow.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = topBarMode,
                    transitionSpec = {
                        (scaleIn(DogearMotion.expressiveSpring(), initialScale = 0.96f) +
                            fadeIn(DogearMotion.enterTween(160))) togetherWith
                            fadeOut(DogearMotion.exitTween(110))
                    },
                    label = "homeTopBar",
                    modifier = Modifier.fillMaxWidth()
                ) { mode ->
                    when (mode) {
                        HomeTopBarMode.SELECTION -> {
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

                        HomeTopBarMode.SEARCH -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = { Text("Search title, URL, notes, #tags…") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(50),
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, contentDescription = null)
                                    },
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
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        HomeTopBarMode.NORMAL -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onOpenDrawer) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Menu",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Dogear",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { onToggleSearch(true) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search bookmarks",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box {
                                    val viewIcon = when (uiState.settings.homeViewType) {
                                        HomeViewType.DISCOVER -> Icons.Rounded.ViewCarousel
                                        HomeViewType.MASONRY -> Icons.Rounded.Dashboard
                                        HomeViewType.GRID -> Icons.Rounded.GridView
                                        HomeViewType.LIST -> Icons.Rounded.ViewAgenda
                                        HomeViewType.COMPACT -> Icons.Rounded.ViewList
                                    }
                                    IconButton(onClick = { showViewMenu = true }) {
                                        Icon(
                                            imageVector = viewIcon,
                                            contentDescription = "Change view type",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    DogearSortMenu(
                                        expanded = showViewMenu,
                                        options = viewOptions,
                                        selected = uiState.settings.homeViewType,
                                        onSelect = onSelectViewType,
                                        onDismiss = { showViewMenu = false },
                                        title = "VIEW TYPE"
                                    )
                                }
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = "Sort bookmarks",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    DogearSortMenu(
                                        expanded = showSortMenu,
                                        options = sortOptions,
                                        selected = uiState.settings.homeSortOrder,
                                        onSelect = onSelectSortOrder,
                                        onDismiss = { showSortMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Smart Category horizontal pill strip (hidden when empty, disabled, or searching)
            val showCategoryBar = uiState.settings.showSmartCategories &&
                !uiState.isSearchActive &&
                !selectionMode &&
                uiState.categoryCounts.isNotEmpty()
            AnimatedVisibility(
                visible = showCategoryBar,
                enter = expandVertically(DogearMotion.expressiveSpring()) + fadeIn(DogearMotion.enterTween(160)),
                exit = shrinkVertically(DogearMotion.exitTween(140)) + fadeOut(DogearMotion.exitTween(110))
            ) {
                val totalInScope = remember(uiState.categoryCounts) {
                    uiState.categoryCounts.sumOf { it.second }
                }
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isDark && uiState.settings.homeViewType == HomeViewType.DISCOVER) {
                                ambientTopGlow.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "cat_all") {
                        SmartCategoryChip(
                            label = "All",
                            count = totalInScope,
                            icon = Icons.Rounded.AutoAwesome,
                            selected = uiState.selectedCategory == SmartCategory.ALL,
                            onClick = { onSelectCategory(SmartCategory.ALL) }
                        )
                    }
                    items(
                        items = uiState.categoryCounts,
                        key = { "cat_${it.first.name}" }
                    ) { (category, count) ->
                        SmartCategoryChip(
                            label = category.label,
                            count = count,
                            icon = iconForCategory(category),
                            selected = uiState.selectedCategory == category,
                            onClick = {
                                if (uiState.selectedCategory == category) {
                                    onSelectCategory(SmartCategory.ALL)
                                } else {
                                    onSelectCategory(category)
                                }
                            }
                        )
                    }
                }
            }

            // Main scrollable Home content: Spotify-style Discover shelves OR Masonry/Grid/List/Compact
            val viewType = uiState.settings.homeViewType
            val isUnfilteredDiscover = viewType == HomeViewType.DISCOVER &&
                uiState.selectedCategory == SmartCategory.ALL &&
                uiState.activeFilter == HomeFilter.ALL &&
                uiState.activeTagId == null &&
                uiState.searchQuery.isBlank()

            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = 178.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = if (viewType == HomeViewType.COMPACT) 8.dp else 10.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                if (isUnfilteredDiscover && uiState.bookmarks.isNotEmpty()) {
                    // Section 1: Spotify-style 2-column Quick Access tiles (pinned + most recent)
                    val quickItems = uiState.bookmarks.take(6)
                    item(span = StaggeredGridItemSpan.FullLine, key = "discover_quick_grid") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { item ->
                                        BookmarkQuickTile(
                                            item = item,
                                            isSelected = item.bookmark.id in selectedIds,
                                            selectionMode = selectionMode,
                                            onClick = { rect ->
                                                if (selectionMode) onToggleSelectBookmark(item.bookmark.id)
                                                else onOpenBookmarkDetail(item.bookmark.id, rect)
                                            },
                                            onLongClick = { onToggleSelectBookmark(item.bookmark.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Section 2: Horizontal category shelves (Hotels, Cafes, Restaurants, Tech & Dev, etc.)
                    uiState.categoryGroups.forEach { (category, groupItems) ->
                        if (groupItems.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine, key = "shelf_${category.name}") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectCategory(category) }
                                            .padding(horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = iconForCategory(category),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = category.label,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "See all",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = "See all ${category.label}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(end = 4.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(
                                            items = groupItems.take(12),
                                            key = { "sc_${category.name}_${it.bookmark.id}" },
                                            contentType = { "shelf_card" }
                                        ) { item ->
                                            BookmarkShelfCard(
                                                item = item,
                                                settings = uiState.settings,
                                                isSelected = item.bookmark.id in selectedIds,
                                                selectionMode = selectionMode,
                                                onClick = { rect ->
                                                    if (selectionMode) onToggleSelectBookmark(item.bookmark.id)
                                                    else onOpenBookmarkDetail(item.bookmark.id, rect)
                                                },
                                                onLongClick = { onToggleSelectBookmark(item.bookmark.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Active filter chip + section header
                    item(span = StaggeredGridItemSpan.FullLine, key = "all_bookmarks_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val activeTag = uiState.allTags.firstOrNull { it.id == uiState.activeTagId }
                            val sectionTitle = when {
                                uiState.searchQuery.isNotBlank() -> "Search Results (${uiState.bookmarks.size})"
                                uiState.selectedCategory != SmartCategory.ALL -> "${uiState.selectedCategory.label} (${uiState.bookmarks.size})"
                                activeTag != null -> "Tag: #${activeTag.name}"
                                else -> uiState.activeFilter.label
                            }
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (uiState.activeFilter != HomeFilter.ALL ||
                                uiState.activeTagId != null ||
                                uiState.selectedCategory != SmartCategory.ALL
                            ) {
                                FilterChip(
                                    selected = true,
                                    onClick = onClearFilter,
                                    label = { Text("Clear") },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Clear filter",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }
                    }

                    if (uiState.bookmarks.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "empty_home") {
                            EmptyStateView(
                                icon = Icons.Rounded.BookmarkBorder,
                                title = if (uiState.searchQuery.isNotBlank()) "No matches found" else "No bookmarks yet",
                                subtitle = if (uiState.searchQuery.isNotBlank()) {
                                    "Try another keyword or clear your filter."
                                } else {
                                    "Tap + to add a URL or share any link directly from Chrome or other apps."
                                }
                            )
                        }
                    } else {
                        when (viewType) {
                            HomeViewType.DISCOVER, HomeViewType.MASONRY -> {
                                items(
                                    items = uiState.bookmarks,
                                    key = { it.bookmark.id },
                                    contentType = { "bookmark_masonry" }
                                ) { item ->
                                    BookmarkMasonryCard(
                                        item = item,
                                        settings = uiState.settings,
                                        isSelected = item.bookmark.id in selectedIds,
                                        selectionMode = selectionMode,
                                        onClick = { rect ->
                                            if (selectionMode) onToggleSelectBookmark(item.bookmark.id)
                                            else onOpenBookmarkDetail(item.bookmark.id, rect)
                                        },
                                        onLongClick = { onToggleSelectBookmark(item.bookmark.id) }
                                    )
                                }
                            }
                            HomeViewType.GRID -> {
                                items(
                                    items = uiState.bookmarks,
                                    key = { it.bookmark.id },
                                    contentType = { "bookmark_grid" }
                                ) { item ->
                                    BookmarkMasonryCard(
                                        item = item,
                                        settings = uiState.settings,
                                        isSelected = item.bookmark.id in selectedIds,
                                        selectionMode = selectionMode,
                                        fixedAspectRatio = 1.05f,
                                        uniformLines = true,
                                        onClick = { rect ->
                                            if (selectionMode) onToggleSelectBookmark(item.bookmark.id)
                                            else onOpenBookmarkDetail(item.bookmark.id, rect)
                                        },
                                        onLongClick = { onToggleSelectBookmark(item.bookmark.id) }
                                    )
                                }
                            }
                            HomeViewType.LIST -> {
                                items(
                                    items = uiState.bookmarks,
                                    key = { it.bookmark.id },
                                    span = { StaggeredGridItemSpan.FullLine },
                                    contentType = { "bookmark_list" }
                                ) { item ->
                                    BookmarkListCard(
                                        item = item,
                                        settings = uiState.settings,
                                        isSelected = item.bookmark.id in selectedIds,
                                        selectionMode = selectionMode,
                                        onClick = { rect ->
                                            if (selectionMode) onToggleSelectBookmark(item.bookmark.id)
                                            else onOpenBookmarkDetail(item.bookmark.id, rect)
                                        },
                                        onLongClick = { onToggleSelectBookmark(item.bookmark.id) }
                                    )
                                }
                            }
                            HomeViewType.COMPACT -> {
                                items(
                                    items = uiState.bookmarks,
                                    key = { it.bookmark.id },
                                    span = { StaggeredGridItemSpan.FullLine },
                                    contentType = { "bookmark_compact" }
                                ) { item ->
                                    BookmarkCompactCard(
                                        item = item,
                                        settings = uiState.settings,
                                        isSelected = item.bookmark.id in selectedIds,
                                        selectionMode = selectionMode,
                                        onClick = { rect ->
                                            if (selectionMode) onToggleSelectBookmark(item.bookmark.id)
                                            else onOpenBookmarkDetail(item.bookmark.id, rect)
                                        },
                                        onLongClick = { onToggleSelectBookmark(item.bookmark.id) }
                                    )
                                }
                            }
                        }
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
                contentDescription = "Add bookmark or collection",
                onClick = onFabClick
            )
        }
    }
}

private fun iconForCategory(category: SmartCategory): ImageVector = when (category) {
    SmartCategory.ALL -> Icons.Rounded.AutoAwesome
    SmartCategory.HOTELS -> Icons.Rounded.Hotel
    SmartCategory.RESTAURANTS -> Icons.Rounded.Restaurant
    SmartCategory.CAFES -> Icons.Rounded.LocalCafe
    SmartCategory.FOOD -> Icons.Rounded.Fastfood
    SmartCategory.TRAVEL -> Icons.Rounded.Flight
    SmartCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    SmartCategory.VIDEOS -> Icons.Rounded.PlayCircle
    SmartCategory.TECH -> Icons.Rounded.Code
    SmartCategory.BOOKS -> Icons.Rounded.MenuBook
    SmartCategory.ARTICLES -> Icons.Rounded.Article
    SmartCategory.SOCIAL -> Icons.Rounded.Forum
    SmartCategory.OTHER -> Icons.Rounded.Category
}

@Composable
private fun SmartCategoryChip(
    label: String,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = DogearMotion.snappySpring(),
        label = "catChipScale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = DogearMotion.enterTween(160),
        label = "catChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface,
        animationSpec = DogearMotion.enterTween(160),
        label = "catChipFg"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.20f)
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = DogearMotion.enterTween(160),
        label = "catBadgeBg"
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(start = 11.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) fg else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(badgeBg)
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
