package com.dogear.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.data.model.HomeFilter
import com.dogear.app.data.model.SortOrder
import com.dogear.app.ui.components.BookmarkMasonryCard
import com.dogear.app.ui.components.DogearFab
import com.dogear.app.ui.components.EmptyStateView
import com.dogear.app.ui.components.PerspectiveCardDeck

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenDrawer: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onClearFilter: () -> Unit,
    onOpenCollectionsTab: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    onOpenBookmarkDetail: (Long, Rect?) -> Unit,
    onTogglePinBookmark: (Long, Boolean) -> Unit,
    onFabClick: () -> Unit,
    onAddUrlMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showOverflow by remember { mutableStateOf(false) }
    val gridState = rememberLazyStaggeredGridState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Top App Bar matching Screenshot 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = uiState.isSearchActive,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "homeTopBar",
                    modifier = Modifier.fillMaxWidth()
                ) { searching ->
                    if (searching) {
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
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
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
                                IconButton(onClick = { showOverflow = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "More options",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflow,
                                    onDismissRequest = { showOverflow = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Add bookmark URL") },
                                        onClick = {
                                            showOverflow = false
                                            onAddUrlMenuClick()
                                        }
                                    )
                                    HorizontalDivider()
                                    SortOrder.entries.forEach { sort ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (uiState.settings.homeSortOrder == sort) {
                                                        "• ${sort.label}"
                                                    } else sort.label
                                                )
                                            },
                                            onClick = {
                                                showOverflow = false
                                                onSelectSortOrder(sort)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Main scrollable staggered grid with Recent Collections header inside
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
                // Recent Collections Carousel (hidden while typing a search query)
                if (!uiState.isSearchActive && uiState.recentCollections.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "recent_collections_header") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenCollectionsTab)
                                    .padding(horizontal = 2.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Recent Collections",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "View all collections",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(
                                    items = uiState.recentCollections,
                                    key = { "recent_${it.collection.id}" },
                                    contentType = { "recent_collection" }
                                ) { col ->
                                    RecentCollectionCard(
                                        item = col,
                                        onClick = { onOpenCollection(col.collection.id) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }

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
                            onClick = { rect -> onOpenBookmarkDetail(item.bookmark.id, rect) },
                            onLongClick = { onTogglePinBookmark(item.bookmark.id, item.bookmark.isPinned) }
                        )
                    }
                }
            }
        }

        // Rounded square FAB floating cleanly above the frosted dock
        DogearFab(
            icon = Icons.Rounded.Add,
            contentDescription = "Add bookmark or collection",
            onClick = onFabClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 104.dp)
        )
    }
}

@Composable
private fun RecentCollectionCard(
    item: CollectionWithPreview,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .width(134.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PerspectiveCardDeck(
            images = item.previewImages,
            frontWidth = 46.dp,
            frontHeight = 40.dp,
            stepX = 9.dp,
            stepInsetY = 2.5.dp,
            cornerRadius = 9.dp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.collection.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "(${item.itemCount})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
