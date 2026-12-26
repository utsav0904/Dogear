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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.activity.viewModels
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.ui.components.CollectionPickerDialog
import com.dogear.app.ui.components.EditBookmarkDialog
import com.dogear.app.ui.components.ExpirationDialog
import com.dogear.app.ui.components.NoteDialog
import com.dogear.app.ui.components.ReminderDialog
import com.dogear.app.ui.components.TagPickerDialog
import com.dogear.app.ui.share.SaveViewModel
import com.dogear.app.ui.share.ShareSaveOverlay
import com.dogear.app.ui.theme.DogearTheme
import com.dogear.app.util.UrlUtils
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Translucent Activity launched from the Android System Share Sheet (ACTION_SEND text/plain).
 * The preview can be skipped without losing the URL or leaving the sharing app.
 */
@AndroidEntryPoint
class ShareReceiverActivity : ComponentActivity() {

    private val save: SaveViewModel by viewModels()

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

        save.start(extractedUrl, hintTitle = hintTitle)
        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val collections by repository.observeCollectionsWithPreviews().collectAsStateWithLifecycle(initialValue = emptyList())
            val tags by remember { repository.observeAllTags() }.collectAsStateWithLifecycle(initialValue = emptyList())

            LaunchedEffect(save.saved) {
                if (save.saved) {
                    Toast.makeText(this@ShareReceiverActivity, "Saved to Dogear", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            var showNoteDialog by remember { mutableStateOf(false) }
            var showReminderDialog by remember { mutableStateOf(false) }
            var showExpirationDialog by remember { mutableStateOf(false) }
            var showEditDialog by remember { mutableStateOf(false) }
            var showCollectionsDialog by remember { mutableStateOf(false) }
            var showTagsDialog by remember { mutableStateOf(false) }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) showReminderDialog = true
                else Toast.makeText(this@ShareReceiverActivity, "Enable notifications to receive reminders", Toast.LENGTH_LONG).show()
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

            DogearTheme(settings = settings, updateSystemBars = false) {
                if (!save.saved) ShareSaveOverlay(
                    isLoading = save.loading,
                    pending = save.pending,
                    collections = collections,
                    isSaving = save.saving,
                    error = save.error,
                    onSkipPreview = save::skipPreview,
                    onDismiss = {
                        if (!save.saving) {
                            save.dismiss()
                            finish()
                        }
                    },
                    onSave = save::save,
                    onToggleCollection = { colId ->
                        save.updatePendingSave { p ->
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

                val current = save.pending
                if (current != null) {
                    if (showNoteDialog) {
                        NoteDialog(
                            initialNote = current.note,
                            onSave = { note ->
                                save.updatePendingSave { it.copy(note = note) }
                                showNoteDialog = false
                            },
                            onDismiss = { showNoteDialog = false }
                        )
                    }
                    if (showReminderDialog) {
                        ReminderDialog(
                            currentReminderAt = current.reminderAt,
                            onSelect = { ts -> save.updatePendingSave { it.copy(reminderAt = ts) } },
                            onDismiss = { showReminderDialog = false }
                        )
                    }
                    if (showExpirationDialog) {
                        ExpirationDialog(
                            currentExpiresAt = current.expiresAt,
                            onSelect = { ts -> save.updatePendingSave { it.copy(expiresAt = ts) } },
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
                                save.updatePendingSave { draft ->
                                    draft.copy(
                                        metadata = draft.metadata.copy(
                                            title = title.ifBlank { UrlUtils.extractDomain(normalized) },
                                            url = normalized,
                                            domain = UrlUtils.extractDomain(normalized),
                                            description = desc
                                        )
                                    )
                                }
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
                                save.updatePendingSave { it.copy(selectedCollectionIds = ids) }
                                showCollectionsDialog = false
                            },
                            onCreateCollection = { repository.createCollection(it) },
                            onDismiss = { showCollectionsDialog = false }
                        )
                    }
                    if (showTagsDialog) {
                        TagPickerDialog(
                            allTags = tags,
                            selectedIds = current.selectedTagIds,
                            onConfirm = { ids ->
                                save.updatePendingSave { it.copy(selectedTagIds = ids) }
                                showTagsDialog = false
                            },
                            onCreateTag = { repository.createTag(it) },
                            onDismiss = { showTagsDialog = false }
                        )
                    }
                }
            }
        }
    }
}
