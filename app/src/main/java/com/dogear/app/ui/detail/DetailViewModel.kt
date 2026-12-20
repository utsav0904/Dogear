package com.dogear.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.local.entity.TagEntity
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: DogearRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val activeBookmarkId = MutableStateFlow<Long?>(null)
    val isRefreshing = MutableStateFlow(false)

    val selectedBookmark: StateFlow<BookmarkWithRelations?> = activeBookmarkId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeBookmark(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val allTags: StateFlow<List<TagEntity>> = repository.observeAllTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCollections: StateFlow<List<CollectionWithPreview>> = repository.observeCollectionsWithPreviews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun openBookmark(id: Long) {
        activeBookmarkId.value = id
    }

    fun close() {
        activeBookmarkId.value = null
    }

    fun editBookmark(id: Long, title: String, url: String, description: String) {
        viewModelScope.launch { repository.updateBookmarkDetails(id, title, url, description) }
    }

    fun updateNote(id: Long, note: String) {
        viewModelScope.launch { repository.updateNote(id, note) }
    }

    fun updateReminder(id: Long, reminderAt: Long?) {
        viewModelScope.launch { repository.updateReminder(id, reminderAt) }
    }

    fun updateExpiration(id: Long, expiresAt: Long?) {
        viewModelScope.launch { repository.updateExpiration(id, expiresAt) }
    }

    fun updateTags(id: Long, tagIds: Set<Long>) {
        viewModelScope.launch { repository.setBookmarkTags(id, tagIds.toList()) }
    }

    fun togglePin(id: Long, currentlyPinned: Boolean) {
        viewModelScope.launch { repository.setPinned(id, !currentlyPinned) }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
            if (activeBookmarkId.value == id) activeBookmarkId.value = null
        }
    }

    fun saveDominantColor(id: Long, argb: Int) {
        viewModelScope.launch { repository.updateDominantColor(id, argb) }
    }

    fun unlockProPreview() {
        viewModelScope.launch { settingsRepository.setProUnlocked(true) }
    }

    fun createTag(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.createTag(name)
            if (id > 0) onCreated(id)
        }
    }

    fun refreshMetadata(id: Long, onResult: (Boolean) -> Unit) {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            val updated = runCatching { repository.refreshBookmarkMetadata(id) }.getOrDefault(false)
            isRefreshing.value = false
            onResult(updated)
        }
    }
}
