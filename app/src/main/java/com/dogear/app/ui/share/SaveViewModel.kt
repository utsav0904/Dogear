package com.dogear.app.ui.share

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dogear.app.data.local.entity.BookmarkEntity
import com.dogear.app.data.model.ScrapedMetadata
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.util.UrlUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class SaveViewModel @Inject constructor(private val repository: DogearRepository) : ViewModel() {
    var pending by mutableStateOf<PendingSaveBookmark?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var saved by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var preview: Job? = null
    private var fallback: PendingSaveBookmark? = null

    fun start(url: String, defaultCollectionId: Long? = null, hintTitle: String? = null) {
        if (loading || saving || pending != null || saved) return
        val normalized = UrlUtils.normalizeUrl(url)
        val domain = UrlUtils.extractDomain(normalized)
        val draft = PendingSaveBookmark(
            metadata = ScrapedMetadata(normalized, domain, hintTitle.orEmpty().ifBlank { domain }),
            selectedCollectionIds = setOfNotNull(defaultCollectionId)
        )
        fallback = draft
        loading = true
        preview = viewModelScope.launch {
            try {
                val metadata = repository.scrapeMetadata(url, hintTitle)
                ensureActive()
                val tags = metadata.suggestedTags.take(2).mapNotNull {
                    repository.createTag(it).takeIf { id -> id > 0 }
                }.toSet()
                ensureActive()
                pending = draft.copy(metadata = metadata, selectedTagIds = tags)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ensureActive()
                pending = draft
                error = "Preview unavailable. You can still save this link."
            } finally {
                if (isActive) loading = false
            }
        }
    }

    fun skipPreview() {
        if (!loading) return
        preview?.cancel()
        pending = fallback
        loading = false
    }

    fun updatePendingSave(transform: (PendingSaveBookmark) -> PendingSaveBookmark) {
        if (!saving) pending = pending?.let(transform)
    }

    fun dismiss() {
        if (saving) return
        preview?.cancel()
        fallback = null
        pending = null
        loading = false
        error = null
        saved = false
    }

    fun save() {
        val current = pending ?: return
        if (saving || saved) return
        saving = true
        error = null
        viewModelScope.launch {
            try {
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
                saved = true
                pending = null
                fallback = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Couldn’t save this bookmark. Try again."
            } finally {
                saving = false
            }
        }
    }
}
