package com.dogear.app.ui.share

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dogear.app.R
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.data.model.ScrapedMetadata
import com.dogear.app.ui.components.BookmarkImageCollage
import com.dogear.app.ui.components.OverlappingThumbnailStack
import com.dogear.app.ui.components.formatTimestamp
import com.dogear.app.ui.theme.DogearMotion
import com.dogear.app.ui.theme.OliveStarGold

data class PendingSaveBookmark(
    val metadata: ScrapedMetadata,
    val note: String = "",
    val reminderAt: Long? = null,
    val expiresAt: Long? = null,
    val selectedCollectionIds: Set<Long> = emptySet(),
    val selectedTagIds: Set<Long> = emptySet()
)

@Composable
fun ShareSaveOverlay(
    isLoading: Boolean,
    pending: PendingSaveBookmark?,
    collections: List<CollectionWithPreview>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onToggleCollection: (Long) -> Unit,
    onNoteClick: () -> Unit,
    onReminderClick: () -> Unit,
    onMoveToCollectionClick: () -> Unit,
    onExpirationClick: () -> Unit,
    onEditClick: () -> Unit,
    onManageTagsClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA0C100A))
            .clickable(enabled = !isSaving, onClick = onDismiss)
    ) {
        AnimatedContent(
            targetState = isLoading || pending == null,
            transitionSpec = {
                if (targetState) {
                    fadeIn(DogearMotion.enterTween(180)) togetherWith fadeOut(DogearMotion.exitTween(140))
                } else {
                    (slideInVertically(animationSpec = DogearMotion.enterTween(280)) { it / 3 } +
                        fadeIn(DogearMotion.enterTween(220))) togetherWith
                        fadeOut(DogearMotion.exitTween(150))
                }
            },
            label = "shareOverlayTransition",
            modifier = Modifier.align(Alignment.BottomCenter)
        ) { loading ->
            if (loading) {
                // Sleek bottom loading sheet matching video frame_02
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(enabled = false) {}
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .size(width = 38.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            strokeWidth = 4.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.loading_bookmark),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (pending != null) {
                SaveBookmarkSheetContent(
                    pending = pending,
                    collections = collections,
                    isSaving = isSaving,
                    onDismiss = onDismiss,
                    onSave = onSave,
                    onToggleCollection = onToggleCollection,
                    onNoteClick = onNoteClick,
                    onReminderClick = onReminderClick,
                    onMoveToCollectionClick = onMoveToCollectionClick,
                    onExpirationClick = onExpirationClick,
                    onEditClick = onEditClick,
                    onManageTagsClick = onManageTagsClick
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveBookmarkSheetContent(
    pending: PendingSaveBookmark,
    collections: List<CollectionWithPreview>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onToggleCollection: (Long) -> Unit,
    onNoteClick: () -> Unit,
    onReminderClick: () -> Unit,
    onMoveToCollectionClick: () -> Unit,
    onExpirationClick: () -> Unit,
    onEditClick: () -> Unit,
    onManageTagsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val meta = pending.metadata
    val previewImages = meta.imageUrls.ifEmpty { listOfNotNull(meta.imageUrl) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = false) {}
            .navigationBarsPadding()
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outline)
            )
        }

        // Compact header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Save Bookmark",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Scrollable sheet body matching video frame_03
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Full-width rich collage preview card matching video frame_03
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    BookmarkImageCollage(
                        images = previewImages,
                        domain = meta.domain,
                        contentDescription = meta.title,
                        decodeSizePx = 760
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = meta.domain,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = meta.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (meta.rating != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = String.format("%.1f", meta.rating),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = OliveStarGold,
                                modifier = Modifier.size(13.dp)
                            )
                            val metaSubtitle = meta.subtitle ?: meta.description
                            if (metaSubtitle.isNotBlank()) {
                                Text(
                                    text = "· $metaSubtitle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (meta.description.isNotBlank()) {
                        Text(
                            text = meta.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (meta.suggestedTags.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            meta.suggestedTags.forEach { t ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "#$t",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action card group 1: Note + Reminder (matching video frame_03)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                SheetActionRow(
                    icon = Icons.Outlined.Description,
                    title = "Set note",
                    subtitle = pending.note.takeIf { it.isNotBlank() },
                    onClick = onNoteClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                SheetActionRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Set reminder",
                    subtitle = pending.reminderAt?.let { formatTimestamp(it) }
                        ?: "Get notified so you don't forget your bookmark",
                    onClick = onReminderClick
                )
            }

            // Action card group 2: Collection + Expiration + Edit + Tags (matching video frame_03)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                SheetActionRow(
                    icon = Icons.Outlined.Folder,
                    title = "Move to collection",
                    subtitle = if (pending.selectedCollectionIds.isNotEmpty()) {
                        "${pending.selectedCollectionIds.size} selected"
                    } else "Choose a collection to organize.",
                    onClick = onMoveToCollectionClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                SheetActionRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Set expiration",
                    subtitle = pending.expiresAt?.let { "Deletes ${formatTimestamp(it)}" }
                        ?: "Deletes bookmark after selected time",
                    onClick = onExpirationClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                SheetActionRow(
                    icon = Icons.Outlined.Edit,
                    title = "Edit bookmark",
                    onClick = onEditClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                SheetActionRow(
                    icon = Icons.Outlined.Tag,
                    title = "Manage Tags",
                    subtitle = if (pending.selectedTagIds.isNotEmpty()) {
                        "${pending.selectedTagIds.size} tags selected"
                    } else "Add tags to this bookmark",
                    onClick = onManageTagsClick
                )
            }

            // Suggested collections section matching video frame_03 (rounded square checkboxes)
            if (collections.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Suggested Collections",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                collections.take(4).forEach { col ->
                    val isSelected = pending.selectedCollectionIds.contains(col.collection.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCollection(col.collection.id)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OverlappingThumbnailStack(
                            images = col.previewImages,
                            itemSize = 40.dp,
                            overlap = 14.dp,
                            cornerRadius = 9.dp,
                            showEmptySlots = true
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = col.collection.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${col.itemCount} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RoundedSquareCheckbox(
                            checked = isSelected,
                            onToggle = { onToggleCollection(col.collection.id) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }

        // Full-width sage-green "Save" button pinned at bottom (matching video frame_03)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSave()
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun RoundedSquareCheckbox(
    checked: Boolean,
    onToggle: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.06f else 1f,
        animationSpec = DogearMotion.smoothSpring(),
        label = "sqCheckScale"
    )
    val bg by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = DogearMotion.enterTween(160),
        label = "sqCheckBg"
    )
    val border by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = DogearMotion.enterTween(160),
        label = "sqCheckBorder"
    )

    Box(
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(1.8.dp, border, shape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
