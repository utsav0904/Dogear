package com.dogear.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dogear.app.data.local.entity.BookmarkEntity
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
import com.dogear.app.ui.share.PendingSaveBookmark
import com.dogear.app.util.BookmarkCategorizer
import com.dogear.app.util.FuzzySearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val isScrapingUrl: Boolean = false,
    val pendingSave: PendingSaveBookmark? = null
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
    private val isScrapingUrl = MutableStateFlow(false)
    private val pendingSave = MutableStateFlow<PendingSaveBookmark?>(null)

    private data class FilterInputs(
        val query: String,
        val searchActive: Boolean,
        val filter: HomeFilter,
        val tagId: Long?,
        val categoryKey: String?,
        val scraping: Boolean,
        val pending: PendingSaveBookmark?
    )

    private val searchInputs = combine(
        searchQuery,
        isSearchActive,
        activeFilter
    ) { query, active, filter ->
        Triple(query, active, filter)
    }

    private val modalInputs = combine(
        activeTagId,
        selectedCategoryKey,
        isScrapingUrl,
        pendingSave
    ) { tagId, categoryKey, scraping, pending ->
        listOf(tagId, categoryKey, scraping, pending)
    }

    private val filterFlow = combine(searchInputs, modalInputs) { s, m ->
        FilterInputs(
            query = s.first,
            searchActive = s.second,
            filter = s.third,
            tagId = m[0] as Long?,
            categoryKey = m[1] as String?,
            scraping = m[2] as Boolean,
            pending = m[3] as PendingSaveBookmark?
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        settingsRepository.settingsFlow,
        repository.observeCollectionsWithPreviews(),
        repository.observeAllTags(),
        repository.observeAllBookmarks(),
        filterFlow
    ) { settings, collections, tags, allBookmarks, filters ->
        val filteredByCategory = when {
            filters.tagId != null -> allBookmarks.filter { item ->
                item.tags.any { it.id == filters.tagId }
            }
            filters.filter == HomeFilter.PINNED -> allBookmarks.filter { it.bookmark.isPinned }
            filters.filter == HomeFilter.REMINDERS -> allBookmarks.filter { it.bookmark.reminderAt != null }
            filters.filter == HomeFilter.EXPIRING -> allBookmarks.filter { it.bookmark.expiresAt != null }
            filters.filter == HomeFilter.UNSORTED -> allBookmarks.filter { it.collections.isEmpty() }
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

        val sortedAllInScope = sortBookmarks(filteredByCategory, settings.homeSortOrder)
        val categoryGroups = sortedGroupEntries.mapNotNull { (key, _) ->
            val option = optionByKey[key] ?: return@mapNotNull null
            CategoryGroup(
                option = option,
                items = sortedAllInScope.filter { categorizedMap[it.bookmark.id]?.key == key }
            )
        }

        val effectiveCategoryKey = if (
            filters.categoryKey != null &&
            categoryGroups.none { it.option.key == filters.categoryKey }
        ) {
            null
        } else {
            filters.categoryKey
        }

        val effectiveCategoryLabel = effectiveCategoryKey
            ?.let { optionByKey[it]?.label }
            ?: "All"

        val categoryFiltered = if (effectiveCategoryKey == null) {
            filteredByCategory
        } else {
            filteredByCategory.filter { categorizedMap[it.bookmark.id]?.key == effectiveCategoryKey }
        }

        val searched = if (filters.query.isNotBlank()) {
            FuzzySearch.filterBookmarks(categoryFiltered, filters.query)
        } else {
            sortBookmarks(categoryFiltered, settings.homeSortOrder)
        }

        val recentBookmarks = allBookmarks
            .sortedByDescending { it.bookmark.createdAt }
            .take(6)

        val recentCols = collections
            .sortedByDescending { it.collection.updatedAt }
            .take(8)

        HomeUiState(
            settings = settings,
            recentCollections = recentCols,
            allCollections = collections,
            allTags = tags,
            bookmarks = searched,
            searchQuery = filters.query,
            isSearchActive = filters.searchActive,
            activeFilter = filters.filter,
            activeTagId = filters.tagId,
            selectedCategoryKey = effectiveCategoryKey,
            selectedCategoryLabel = effectiveCategoryLabel,
            categoryGroups = categoryGroups,
            recentBookmarks = recentBookmarks,
            isScrapingUrl = filters.scraping,
            pendingSave = filters.pending
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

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

    fun startAddUrl(url: String, defaultCollectionId: Long? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            isScrapingUrl.value = true
            val metadata = repository.scrapeMetadata(url)
            val autoTagIds = metadata.suggestedTags
                .take(2)
                .mapNotNull { tagName ->
                    val id = repository.createTag(tagName)
                    id.takeIf { it > 0 }
                }
                .toSet()
            pendingSave.value = PendingSaveBookmark(
                metadata = metadata,
                selectedCollectionIds = if (defaultCollectionId != null) setOf(defaultCollectionId) else emptySet(),
                selectedTagIds = autoTagIds
            )
            isScrapingUrl.value = false
            onDone()
        }
    }

    fun updatePendingSave(transform: (PendingSaveBookmark) -> PendingSaveBookmark) {
        pendingSave.value = pendingSave.value?.let(transform)
    }

    fun dismissPendingSave() {
        pendingSave.value = null
    }

    fun commitPendingSave(onSaved: () -> Unit = {}) {
        val current = pendingSave.value ?: return
        viewModelScope.launch {
            val m = current.metadata
            repository.saveBookmark(
                bookmark = BookmarkEntity(
                    url = m.url,
                    domain = m.domain,
                    title = m.title,
                    description = m.description,
                    note = current.note,
                    imageUrl = m.imageUrl,
                    imageUrls = m.imageUrls,
                    faviconUrl = m.faviconUrl,
                    rating = m.rating,
                    reviewCount = m.reviewCount,
                    aspectRatio = m.suggestedAspectRatio,
                    reminderAt = current.reminderAt,
                    expiresAt = current.expiresAt
                ),
                collectionIds = current.selectedCollectionIds.toList(),
                tagIds = current.selectedTagIds.toList()
            )
            pendingSave.value = null
            onSaved()
        }
    }

    fun createCollection(name: String, parentId: Long? = null) {
        viewModelScope.launch { repository.createCollection(name, parentId) }
    }

    fun createTag(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.createTag(name)
            if (id > 0) onCreated(id)
        }
    }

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
