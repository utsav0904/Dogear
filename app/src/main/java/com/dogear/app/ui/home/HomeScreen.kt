package com.dogear.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dogear.app.data.model.HomeFilter
import com.dogear.app.data.model.SortOrder
import com.dogear.app.ui.components.BookmarkMasonryCard
import com.dogear.app.ui.components.DogearFab
import com.dogear.app.ui.components.DogearSortMenu
import com.dogear.app.ui.components.EmptyStateView
import com.dogear.app.ui.components.SortMenuOption
import com.dogear.app.ui.theme.DogearMotion

private enum class HomeTopBarMode { NORMAL, SEARCH, SELECTION }

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenDrawer: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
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
    val gridState = rememberLazyStaggeredGridState()
    val selectionMode = selectedIds.isNotEmpty()
    val allVisibleSelected = uiState.bookmarks.isNotEmpty() &&
        uiState.bookmarks.all { it.bookmark.id in selectedIds }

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

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Top App Bar smoothly morphing between Normal, Search, and Selection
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

            // Main scrollable staggered grid
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = 178.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp,
                modifier = Modifier.fillMaxSize()
            ) {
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
                            activeTag != null -> "Tag: #${activeTag.name}"
                            else -> uiState.activeFilter.label
                        }
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.activeFilter != HomeFilter.ALL || uiState.activeTagId != null) {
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
                    items(
                        items = uiState.bookmarks,
                        key = { it.bookmark.id },
                        contentType = { "bookmark_card" }
                    ) { item ->
                        BookmarkMasonryCard(
                            item = item,
                            settings = uiState.settings,
                            isSelected = item.bookmark.id in selectedIds,
                            selectionMode = selectionMode,
                            onClick = { rect ->
                                if (selectionMode) {
                                    onToggleSelectBookmark(item.bookmark.id)
                                } else {
                                    onOpenBookmarkDetail(item.bookmark.id, rect)
                                }
                            },
                            onLongClick = { onToggleSelectBookmark(item.bookmark.id) }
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
                contentDescription = "Add bookmark or collection",
                onClick = onFabClick
            )
        }
    }
}
