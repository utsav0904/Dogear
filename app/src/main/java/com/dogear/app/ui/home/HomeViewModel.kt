package com.dogear.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.local.entity.TagEntity
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.model.CategoryOption
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.data.model.HomeFilter
import com.dogear.app.data.model.HomeViewType
import com.dogear.app.data.model.SmartCategory
import com.dogear.app.data.model.SortOrder
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.util.BookmarkCategorizer
import com.dogear.app.util.FuzzySearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryGroup(
    val option: CategoryOption,
    val items: List<BookmarkWithRelations>
)

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val recentCollections: List<CollectionWithPreview> = emptyList(),
    val allCollections: List<CollectionWithPreview> = emptyList(),
    val allTags: List<TagEntity> = emptyList(),
    val bookmarks: List<BookmarkWithRelations> = emptyList(),
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val activeFilter: HomeFilter = HomeFilter.ALL,
    val activeTagId: Long? = null,
    val selectedCategoryKey: String? = null,
    val selectedCategoryLabel: String = "All",
    val categoryGroups: List<CategoryGroup> = emptyList(),
    val recentBookmarks: List<BookmarkWithRelations> = emptyList(),
    val loaded: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: DogearRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val isSearchActive = MutableStateFlow(false)
    private val activeFilter = MutableStateFlow(HomeFilter.ALL)
    private val activeTagId = MutableStateFlow<Long?>(null)
    private val selectedCategoryKey = MutableStateFlow<String?>(null)
    private val library = combine(
        repository.observeAllBookmarks(),
        activeFilter,
        activeTagId,
        selectedCategoryKey,
        settingsRepository.settingsFlow.map { it.homeSortOrder }.distinctUntilChanged()
    ) { allBookmarks, filter, tagId, categoryKey, sortOrder ->
        val filteredByCategory = when {
            tagId != null -> allBookmarks.filter { item ->
                item.tags.any { it.id == tagId }
            }
            filter == HomeFilter.PINNED -> allBookmarks.filter { it.bookmark.isPinned }
            filter == HomeFilter.REMINDERS -> allBookmarks.filter { it.bookmark.reminderAt != null }
            filter == HomeFilter.EXPIRING -> allBookmarks.filter { it.bookmark.expiresAt != null }
            filter == HomeFilter.UNSORTED -> allBookmarks.filter { it.collections.isEmpty() }
            else -> allBookmarks
        }

        // Compute smart & custom category groups off the main thread
        val categorizedMap = filteredByCategory.associate {
            it.bookmark.id to BookmarkCategorizer.resolveCategory(it)
        }
        val optionByKey = categorizedMap.values.associateBy { it.key }
        val sortedGroupEntries = categorizedMap.values
            .groupingBy { it.key }
            .eachCount()
            .entries
            .sortedWith(
                compareBy<Map.Entry<String, Int>> { if (it.key == SmartCategory.OTHER.name) 1 else 0 }
                    .thenByDescending { it.value }
                    .thenBy { optionByKey[it.key]?.label?.lowercase() ?: it.key.lowercase() }
            )

        val sortedAllInScope = sortBookmarks(filteredByCategory, sortOrder)
        val byCategory = sortedAllInScope.groupBy { categorizedMap[it.bookmark.id]?.key }
        val categoryGroups = sortedGroupEntries.mapNotNull { (key, _) ->
            val option = optionByKey[key] ?: return@mapNotNull null
            CategoryGroup(
                option = option,
                items = byCategory[key].orEmpty()
            )
        }

        val effectiveCategoryKey = if (
            categoryKey != null &&
            categoryGroups.none { it.option.key == categoryKey }
        ) {
            null
        } else {
            categoryKey
        }

        val effectiveCategoryLabel = effectiveCategoryKey
            ?.let { optionByKey[it]?.label }
            ?: "All"

        HomeUiState(
            bookmarks = if (effectiveCategoryKey == null) sortedAllInScope else byCategory[effectiveCategoryKey].orEmpty(),
            activeFilter = filter,
            activeTagId = tagId,
            selectedCategoryKey = effectiveCategoryKey,
            selectedCategoryLabel = effectiveCategoryLabel,
            categoryGroups = categoryGroups,
            recentBookmarks = allBookmarks.sortedByDescending { it.bookmark.createdAt }.take(6),
            loaded = true
        )
    }

    private val results = combine(library, searchQuery) { state, query ->
        state.copy(
            searchQuery = query,
            bookmarks = if (query.isBlank()) state.bookmarks else FuzzySearch.filterBookmarks(state.bookmarks, query)
        )
    }

    private val folders = repository.observeCollectionsWithPreviews().map { collections ->
        collections to collections.sortedByDescending { it.collection.updatedAt }.take(8)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        results,
        settingsRepository.settingsFlow,
        folders,
        repository.observeAllTags(),
        isSearchActive
    ) { state, settings, collections, tags, active ->
        state.copy(
            settings = settings,
            recentCollections = collections.second,
            allCollections = collections.first,
            allTags = tags,
            isSearchActive = active
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun sortBookmarks(
        items: List<BookmarkWithRelations>,
        sortOrder: SortOrder
    ): List<BookmarkWithRelations> {
        val comparator = when (sortOrder) {
            SortOrder.NEWEST -> compareByDescending<BookmarkWithRelations> { it.bookmark.isPinned }
                .thenByDescending { it.bookmark.createdAt }
            SortOrder.OLDEST -> compareByDescending<BookmarkWithRelations> { it.bookmark.isPinned }
                .thenBy { it.bookmark.createdAt }
            SortOrder.TITLE_AZ -> compareByDescending<BookmarkWithRelations> { it.bookmark.isPinned }
                .thenBy { it.bookmark.title.lowercase() }
            SortOrder.DOMAIN -> compareByDescending<BookmarkWithRelations> { it.bookmark.isPinned }
                .thenBy { it.bookmark.domain.lowercase() }
            SortOrder.RATING -> compareByDescending<BookmarkWithRelations> { it.bookmark.isPinned }
                .thenByDescending { it.bookmark.rating ?: -1f }
        }
        return items.sortedWith(comparator)
    }

    fun setSearchActive(active: Boolean) {
        isSearchActive.value = active
        if (!active) searchQuery.value = ""
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectFilter(filter: HomeFilter) {
        activeTagId.value = null
        activeFilter.value = filter
    }

    fun selectTagFilter(tagId: Long?) {
        activeTagId.value = tagId
        if (tagId != null) activeFilter.value = HomeFilter.ALL
    }

    fun selectCategoryKey(key: String?) {
        selectedCategoryKey.value = key
    }

    fun setSortOrder(sortOrder: SortOrder) {
        viewModelScope.launch { settingsRepository.setHomeSortOrder(sortOrder) }
    }

    fun setHomeViewType(viewType: HomeViewType) {
        viewModelScope.launch { settingsRepository.setHomeViewType(viewType) }
    }

    fun createCollection(name: String, parentId: Long? = null) {
        viewModelScope.launch { repository.createCollection(name, parentId) }
    }

    suspend fun createPickerCollection(name: String): Long = repository.createCollection(name)

    suspend fun createTag(name: String): Long = repository.createTag(name)

    fun togglePin(id: Long, currentlyPinned: Boolean) {
        viewModelScope.launch { repository.setPinned(id, !currentlyPinned) }
    }

    fun setPinnedBatch(ids: Set<Long>, isPinned: Boolean) {
        viewModelScope.launch { repository.setPinnedBatch(ids, isPinned) }
    }

    fun moveBookmarksToCollections(bookmarkIds: Set<Long>, collectionIds: Set<Long>) {
        viewModelScope.launch { repository.moveBookmarksToCollections(bookmarkIds, collectionIds) }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteBookmarks(ids: Set<Long>) {
        viewModelScope.launch { repository.deleteBookmarks(ids) }
    }
}
