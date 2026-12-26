package com.dogear.app.ui.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.model.CollectionSortOrder
import com.dogear.app.data.model.CollectionStyle
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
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

data class CollectionsUiState(
    val settings: AppSettings = AppSettings(),
    val currentCollectionId: Long? = null,
    val activeCollectionPreview: CollectionWithPreview? = null,
    val breadcrumbs: List<CollectionEntity> = emptyList(),
    val visibleCollections: List<CollectionWithPreview> = emptyList(),
    val allCollections: List<CollectionEntity> = emptyList(),
    val bookmarksInCurrent: List<BookmarkWithRelations> = emptyList(),
    val totalBookmarkCount: Int = 0,
    val searchQuery: String = "",
    val loaded: Boolean = false,
    val isSearchActive: Boolean = false
)

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val repository: DogearRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val currentCollectionId = MutableStateFlow<Long?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isSearchActive = MutableStateFlow(false)

    private val folderContents = combine(currentCollectionId, repository.observeAllBookmarks()) { id, all ->
        val items = if (id == null) emptyList() else all.filter { item -> item.collections.any { it.id == id } }
        Triple(id, items, all.size)
    }

    private val navInputs = combine(
        folderContents,
        searchQuery,
        isSearchActive
    ) { folder, query, searchActive ->
        Triple(folder, query, searchActive)
    }

    val uiState: StateFlow<CollectionsUiState> = combine(
        settingsRepository.settingsFlow,
        repository.observeCollectionsWithPreviews(),
        navInputs
    ) { settings, allCols, nav ->
        val (activeId, inCol, total) = nav.first
        val query = nav.second
        val searchActive = nav.third

        val colMap = allCols.associateBy { it.collection.id }
        val breadcrumbs = buildBreadcrumbs(activeId, colMap)

        val directChildren = allCols.filter { it.collection.parentId == activeId }
        val filteredChildren = if (query.isNotBlank()) {
            val matchingIds = FuzzySearch.filterCollections(
                (if (activeId == null) allCols else directChildren).map { it.collection },
                query
            ).map { it.id }.toSet()
            allCols.filter { it.collection.id in matchingIds }
        } else {
            directChildren
        }

        val sortedChildren = when (settings.collectionSortOrder) {
            CollectionSortOrder.RECENT -> filteredChildren.sortedByDescending { it.collection.updatedAt }
            CollectionSortOrder.NAME_AZ -> filteredChildren.sortedBy { it.collection.name.lowercase() }
            CollectionSortOrder.COUNT -> filteredChildren.sortedByDescending { it.itemCount }
        }

        val currentBookmarks = if (activeId != null) {
            if (query.isNotBlank()) FuzzySearch.filterBookmarks(inCol, query) else inCol
        } else {
            emptyList()
        }

        CollectionsUiState(
            loaded = true,
            settings = settings,
            currentCollectionId = activeId,
            activeCollectionPreview = activeId?.let { colMap[it] },
            breadcrumbs = breadcrumbs,
            visibleCollections = sortedChildren,
            allCollections = allCols.map { it.collection },
            bookmarksInCurrent = currentBookmarks,
            totalBookmarkCount = total,
            searchQuery = query,
            isSearchActive = searchActive
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CollectionsUiState()
    )

    private fun buildBreadcrumbs(
        activeId: Long?,
        colMap: Map<Long, CollectionWithPreview>
    ): List<CollectionEntity> {
        if (activeId == null) return emptyList()
        val trail = mutableListOf<CollectionEntity>()
        var current = activeId
        val visited = mutableSetOf<Long>()
        while (current != null && visited.add(current)) {
            val col = colMap[current]?.collection ?: break
            trail.add(col)
            current = col.parentId
        }
        return trail.reversed()
    }

    fun openCollection(id: Long?) {
        currentCollectionId.value = id
        searchQuery.value = ""
        isSearchActive.value = false
    }

    fun navigateUp(): Boolean {
        val current = currentCollectionId.value ?: return false
        val parent = uiState.value.breadcrumbs.dropLast(1).lastOrNull()?.id
        currentCollectionId.value = parent
        return true
    }

    fun setSearchActive(active: Boolean) {
        isSearchActive.value = active
        if (!active) searchQuery.value = ""
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleLayoutStyle() {
        val next = when (uiState.value.settings.collectionStyle) {
            CollectionStyle.GRID -> CollectionStyle.CARD
            CollectionStyle.CARD -> CollectionStyle.COMPACT
            CollectionStyle.COMPACT -> CollectionStyle.GRID
        }
        viewModelScope.launch { settingsRepository.setCollectionStyle(next) }
    }

    fun setCollectionStyle(style: CollectionStyle) {
        viewModelScope.launch { settingsRepository.setCollectionStyle(style) }
    }

    fun setSortOrder(order: CollectionSortOrder) {
        viewModelScope.launch { settingsRepository.setCollectionSortOrder(order) }
    }

    fun createCollection(name: String, parentId: Long?) {
        viewModelScope.launch { repository.createCollection(name, parentId) }
    }

    fun renameCollection(id: Long, newName: String, newParentId: Long?) {
        viewModelScope.launch { repository.renameCollection(id, newName, newParentId, updateParent = true) }
    }

    fun deleteCollection(id: Long) {
        viewModelScope.launch {
            if (currentCollectionId.value == id) {
                navigateUp()
            }
            repository.deleteCollection(id)
        }
    }

    fun togglePinBookmark(id: Long, currentlyPinned: Boolean) {
        viewModelScope.launch { repository.setPinned(id, !currentlyPinned) }
    }
}
