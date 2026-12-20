package com.dogear.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.dogear.app.data.local.entity.BookmarkEntity
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.ui.components.CollectionPickerDialog
import com.dogear.app.ui.components.EditBookmarkDialog
import com.dogear.app.ui.components.ExpirationDialog
import com.dogear.app.ui.components.NoteDialog
import com.dogear.app.ui.components.ReminderDialog
import com.dogear.app.ui.components.TagPickerDialog
import com.dogear.app.ui.share.PendingSaveBookmark
import com.dogear.app.ui.share.ShareSaveOverlay
import com.dogear.app.ui.theme.DogearTheme
import com.dogear.app.util.UrlUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Translucent Activity launched from the Android System Share Sheet (ACTION_SEND text/plain).
 * Displays a minimal "Loading Bookmark" indicator while asynchronously scraping metadata,
 * then smoothly animates into the Save Bookmark sheet over the previous app.
 */
@AndroidEntryPoint
class ShareReceiverActivity : ComponentActivity() {

    @Inject
    lateinit var repository: DogearRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sharedText = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }
        val sharedSubject = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_SUBJECT)
            else -> null
        }
        val extractedUrl = UrlUtils.extractFirstUrl(sharedText)
        val hintTitle = extractedUrl?.let { UrlUtils.extractHintTitle(sharedText, it, sharedSubject) }

        if (extractedUrl == null) {
            Toast.makeText(this, "No valid link found in shared text", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            val settings by settingsRepository.settingsFlow.collectAsState(initial = AppSettings())
            val collections by repository.observeCollectionsWithPreviews().collectAsState(initial = emptyList())
            val tags by repository.observeAllTags().collectAsState(initial = emptyList())
            val scope = rememberCoroutineScope()

            var isLoading by remember { mutableStateOf(true) }
            var isSaving by remember { mutableStateOf(false) }
            var pending by remember { mutableStateOf<PendingSaveBookmark?>(null) }

            var showNoteDialog by remember { mutableStateOf(false) }
            var showReminderDialog by remember { mutableStateOf(false) }
            var showExpirationDialog by remember { mutableStateOf(false) }
            var showEditDialog by remember { mutableStateOf(false) }
            var showCollectionsDialog by remember { mutableStateOf(false) }
            var showTagsDialog by remember { mutableStateOf(false) }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                showReminderDialog = true
            }

            fun openReminderPicker() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@ShareReceiverActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    showReminderDialog = true
                }
            }

            LaunchedEffect(extractedUrl) {
                val metadata = repository.scrapeMetadata(extractedUrl, hintTitle = hintTitle)
                val autoTagIds = metadata.suggestedTags
                    .take(2)
                    .mapNotNull { tagName ->
                        val id = repository.createTag(tagName)
                        id.takeIf { it > 0 }
                    }
                    .toSet()
                // Brief floor so the smooth loading transition doesn't flicker on instant responses
                delay(160)
                pending = PendingSaveBookmark(
                    metadata = metadata,
                    selectedTagIds = autoTagIds
                )
                isLoading = false
            }

            DogearTheme(settings = settings, updateSystemBars = false) {
                ShareSaveOverlay(
                    isLoading = isLoading,
                    pending = pending,
                    collections = collections,
                    isSaving = isSaving,
                    onDismiss = { finish() },
                    onSave = {
                        val current = pending ?: return@ShareSaveOverlay
                        isSaving = true
                        scope.launch {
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
                            Toast.makeText(this@ShareReceiverActivity, "Saved to Dogear", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    },
                    onToggleCollection = { colId ->
                        pending = pending?.let { p ->
                            val updated = if (p.selectedCollectionIds.contains(colId)) {
                                p.selectedCollectionIds - colId
                            } else {
                                p.selectedCollectionIds + colId
                            }
                            p.copy(selectedCollectionIds = updated)
                        }
                    },
                    onNoteClick = { showNoteDialog = true },
                    onReminderClick = { openReminderPicker() },
                    onMoveToCollectionClick = { showCollectionsDialog = true },
                    onExpirationClick = { showExpirationDialog = true },
                    onEditClick = { showEditDialog = true },
                    onManageTagsClick = { showTagsDialog = true }
                )

                val current = pending
                if (current != null) {
                    if (showNoteDialog) {
                        NoteDialog(
                            initialNote = current.note,
                            onSave = { note ->
                                pending = current.copy(note = note)
                                showNoteDialog = false
                            },
                            onDismiss = { showNoteDialog = false }
                        )
                    }
                    if (showReminderDialog) {
                        ReminderDialog(
                            currentReminderAt = current.reminderAt,
                            onSelect = { ts -> pending = current.copy(reminderAt = ts) },
                            onDismiss = { showReminderDialog = false }
                        )
                    }
                    if (showExpirationDialog) {
                        ExpirationDialog(
                            currentExpiresAt = current.expiresAt,
                            onSelect = { ts -> pending = current.copy(expiresAt = ts) },
                            onDismiss = { showExpirationDialog = false }
                        )
                    }
                    if (showEditDialog) {
                        EditBookmarkDialog(
                            initialTitle = current.metadata.title,
                            initialUrl = current.metadata.url,
                            initialDescription = current.metadata.description,
                            onSave = { title, url, desc ->
                                val normalized = UrlUtils.normalizeUrl(url)
                                pending = current.copy(
                                    metadata = current.metadata.copy(
                                        title = title.ifBlank { UrlUtils.extractDomain(normalized) },
                                        url = normalized,
                                        domain = UrlUtils.extractDomain(normalized),
                                        description = desc
                                    )
                                )
                                showEditDialog = false
                            },
                            onDismiss = { showEditDialog = false }
                        )
                    }
                    if (showCollectionsDialog) {
                        CollectionPickerDialog(
                            collections = collections,
                            selectedIds = current.selectedCollectionIds,
                            onConfirm = { ids ->
                                pending = current.copy(selectedCollectionIds = ids)
                                showCollectionsDialog = false
                            },
                            onCreateCollection = { name ->
                                scope.launch {
                                    val newId = repository.createCollection(name)
                                    if (newId > 0) {
                                        pending = pending?.let { p ->
                                            p.copy(selectedCollectionIds = p.selectedCollectionIds + newId)
                                        }
                                    }
                                }
                            },
                            onDismiss = { showCollectionsDialog = false }
                        )
                    }
                    if (showTagsDialog) {
                        TagPickerDialog(
                            allTags = tags,
                            selectedIds = current.selectedTagIds,
                            onConfirm = { ids ->
                                pending = current.copy(selectedTagIds = ids)
                                showTagsDialog = false
                            },
                            onCreateTag = { name ->
                                scope.launch {
                                    val newId = repository.createTag(name)
                                    if (newId > 0) {
                                        pending = pending?.let { p ->
                                            p.copy(selectedTagIds = p.selectedTagIds + newId)
                                        }
                                    }
                                }
                            },
                            onDismiss = { showTagsDialog = false }
                        )
                    }
                }
            }
        }
    }
}
