package com.dogear.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.model.allImages
import com.dogear.app.ui.theme.DogearMotion
import com.dogear.app.ui.theme.OliveStarGold

private val MasonryCardShape = RoundedCornerShape(18.dp)
private val MasonryTopShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
private val TagChipShape = RoundedCornerShape(6.dp)
private val BadgePillShape = RoundedCornerShape(50)

/**
 * Shared smart collage renderer using high-speed AsyncImage with explicit pixel decode sizes:
 * - 4+ images -> crisp 2x2 grid collage
 * - 3 images  -> 1 large left + 2 stacked right
 * - 2 images  -> 50/50 side-by-side split
 * - 1 image   -> full-bleed hero image
 * - 0 images  -> tinted placeholder art
 */
@Composable
fun BookmarkImageCollage(
    images: List<String>,
    domain: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    decodeSizePx: Int = 480
) {
    val context = LocalContext.current
    val gap = 2.dp

    when {
        images.size >= 4 -> {
            Column(
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    FastCollageCell(context, images[0], domain, contentDescription, decodeSizePx / 2, Modifier.weight(1f).fillMaxHeight())
                    FastCollageCell(context, images[1], domain, null, decodeSizePx / 2, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    FastCollageCell(context, images[2], domain, null, decodeSizePx / 2, Modifier.weight(1f).fillMaxHeight())
                    FastCollageCell(context, images[3], domain, null, decodeSizePx / 2, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        images.size == 3 -> {
            Row(
                modifier = modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                FastCollageCell(context, images[0], domain, contentDescription, decodeSizePx, Modifier.weight(1.4f).fillMaxHeight())
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    FastCollageCell(context, images[1], domain, null, decodeSizePx / 2, Modifier.weight(1f).fillMaxWidth())
                    FastCollageCell(context, images[2], domain, null, decodeSizePx / 2, Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
        images.size == 2 -> {
            Row(
                modifier = modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                FastCollageCell(context, images[0], domain, contentDescription, (decodeSizePx * 0.65f).toInt(), Modifier.weight(1f).fillMaxHeight())
                FastCollageCell(context, images[1], domain, null, (decodeSizePx * 0.65f).toInt(), Modifier.weight(1f).fillMaxHeight())
            }
        }
        images.size == 1 -> {
            FastCollageCell(context, images[0], domain, contentDescription, decodeSizePx, modifier.fillMaxSize())
        }
        else -> {
            BookmarkPlaceholderArt(domain = domain, modifier = modifier)
        }
    }
}

@Composable
private fun FastCollageCell(
    context: android.content.Context,
    url: String,
    domain: String,
    contentDescription: String?,
    decodeSizePx: Int,
    modifier: Modifier = Modifier
) {
    var failed by remember(url) { mutableStateOf(false) }
    val request = remember(context, url, decodeSizePx) {
        ImageRequest.Builder(context)
            .data(url)
            .size(decodeSizePx)
            .crossfade(120)
            .build()
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (failed) {
            BookmarkPlaceholderArt(domain = domain)
        } else {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkMasonryCard(
    item: BookmarkWithRelations,
    settings: AppSettings,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    fixedAspectRatio: Float? = null,
    uniformLines: Boolean = false
) {
    val bookmark = item.bookmark
    val images = remember(bookmark.id, bookmark.imageUrl, bookmark.imageUrls) { item.allImages() }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clampedRatio = fixedAspectRatio ?: bookmark.aspectRatio.coerceIn(0.68f, 1.55f)

    // Store LayoutCoordinates reference ONLY — read boundsInRoot() exclusively on tap (zero scroll cost!)
    val coordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val targetScale = when {
        pressed -> 0.955f
        isSelected -> 0.965f
        else -> 1f
    }
    val pressScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = DogearMotion.snappySpring(),
        label = "cardPressScale"
    )
    val selectionMod = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MasonryCardShape)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordsRef[0] = it }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MasonryCardShape
            )
            .then(selectionMod)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (selectionMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    val rect = coordsRef[0]?.takeIf { it.isAttached }?.boundsInRoot()
                    onClick(rect)
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(clampedRatio)
                .clip(MasonryTopShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            BookmarkImageCollage(
                images = images,
                domain = bookmark.domain,
                contentDescription = bookmark.title,
                decodeSizePx = 480
            )

            // Subtle selection scrim over thumbnail while selected
            androidx.compose.animation.AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(DogearMotion.enterTween(120)),
                exit = fadeOut(DogearMotion.exitTween(100))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                )
            }

            // Selection badge at top-left (filled checkmark when selected, subtle ring in selection mode)
            androidx.compose.animation.AnimatedVisibility(
                visible = selectionMode,
                enter = fadeIn(DogearMotion.enterTween(120)) + scaleIn(DogearMotion.smoothSpring(), initialScale = 0.7f),
                exit = fadeOut(DogearMotion.exitTween(100)) + scaleOut(targetScale = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color(0x99161B12)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFFE6EAD9),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (bookmark.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                ) {
                    BadgeChip(
                        icon = Icons.Rounded.PushPin,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (bookmark.reminderAt != null || bookmark.expiresAt != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (bookmark.reminderAt != null) {
                        BadgeChip(icon = Icons.Rounded.NotificationsActive)
                    }
                    if (bookmark.expiresAt != null) {
                        BadgeChip(icon = Icons.Rounded.Schedule)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp)
        ) {
            if (settings.showDomain) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (settings.showFavicon && !bookmark.faviconUrl.isNullOrBlank()) {
                        val favRequest = remember(context, bookmark.faviconUrl) {
                            ImageRequest.Builder(context)
                                .data(bookmark.faviconUrl)
                                .size(40)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = favRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = bookmark.domain,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(3.dp))
            }

            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                minLines = if (uniformLines) 2 else 1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (settings.showRating && bookmark.rating != null) {
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = String.format("%.1f", bookmark.rating),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = OliveStarGold,
                        modifier = Modifier.size(12.dp)
                    )
                    if (settings.showSnippet && bookmark.description.isNotBlank()) {
                        Text(
                            text = "· ${bookmark.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (settings.showSnippet && bookmark.description.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = bookmark.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Single-pass Row instead of 2-pass FlowRow for smooth staggered scrolling
            if (settings.showTagsOnCard && item.tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item.tags.take(2).forEach { tag ->
                        Text(
                            text = "#${tag.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, TagChipShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(
    icon: ImageVector,
    text: String? = null,
    tint: Color = Color(0xFFE6EAD9)
) {
    Row(
        modifier = Modifier
            .background(Color(0xB8181E13), BadgePillShape)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        if (!text.isNullOrBlank()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE6EAD9)
            )
        }
    }
}

@Composable
fun BookmarkPlaceholderArt(
    domain: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = domain.take(18),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Horizontal editorial list card (Home LIST view).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkListCard(
    item: BookmarkWithRelations,
    settings: AppSettings,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionMode: Boolean = false
) {
    val bookmark = item.bookmark
    val images = remember(bookmark.id, bookmark.imageUrl, bookmark.imageUrls) { item.allImages() }
    val haptic = LocalHapticFeedback.current
    val coordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.97f
            isSelected -> 0.98f
            else -> 1f
        },
        animationSpec = DogearMotion.snappySpring(),
        label = "listCardScale"
    )
    val selectionMod = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MasonryCardShape)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordsRef[0] = it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MasonryCardShape)
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .then(selectionMod)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (selectionMode) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick(coordsRef[0]?.takeIf { it.isAttached }?.boundsInRoot())
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            BookmarkImageCollage(
                images = images,
                domain = bookmark.domain,
                contentDescription = bookmark.title,
                decodeSizePx = 280
            )
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color(0x99161B12)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFFE6EAD9),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (bookmark.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    BadgeChip(icon = Icons.Rounded.PushPin, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (settings.showDomain) {
                Text(
                    text = bookmark.domain,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (settings.showRating && bookmark.rating != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = String.format("%.1f", bookmark.rating),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = OliveStarGold,
                        modifier = Modifier.size(12.dp)
                    )
                    if (settings.showSnippet && bookmark.description.isNotBlank()) {
                        Text(
                            text = "· ${bookmark.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (settings.showSnippet && bookmark.description.isNotBlank()) {
                Text(
                    text = bookmark.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if ((settings.showTagsOnCard && item.tags.isNotEmpty()) || bookmark.reminderAt != null || bookmark.expiresAt != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.showTagsOnCard) {
                        item.tags.take(2).forEach { tag ->
                            Text(
                                text = "#${tag.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, TagChipShape)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (bookmark.reminderAt != null) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (bookmark.expiresAt != null) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dense single-row bookmark card (Home COMPACT view).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkCompactCard(
    item: BookmarkWithRelations,
    settings: AppSettings,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionMode: Boolean = false
) {
    val bookmark = item.bookmark
    val images = remember(bookmark.id, bookmark.imageUrl, bookmark.imageUrls) { item.allImages() }
    val haptic = LocalHapticFeedback.current
    val coordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.975f
            isSelected -> 0.985f
            else -> 1f
        },
        animationSpec = DogearMotion.snappySpring(),
        label = "compactCardScale"
    )
    val shape = RoundedCornerShape(14.dp)
    val selectionMod = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordsRef[0] = it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .then(selectionMod)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (selectionMode) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick(coordsRef[0]?.takeIf { it.isAttached }?.boundsInRoot())
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            BookmarkImageCollage(
                images = images.take(1),
                domain = bookmark.domain,
                contentDescription = bookmark.title,
                decodeSizePx = 140
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (settings.showDomain) {
                Text(
                    text = bookmark.domain,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (bookmark.isPinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        if (bookmark.reminderAt != null) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = "Reminder set",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        if (selectionMode) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Spotify-style compact Quick Access tile for the 2-column top grid on Home (Discover mode).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkQuickTile(
    item: BookmarkWithRelations,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionMode: Boolean = false
) {
    val bookmark = item.bookmark
    val images = remember(bookmark.id, bookmark.imageUrl, bookmark.imageUrls) { item.allImages() }
    val haptic = LocalHapticFeedback.current
    val coordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.945f
            isSelected -> 0.96f
            else -> 1f
        },
        animationSpec = DogearMotion.snappySpring(),
        label = "quickTileScale"
    )
    val shape = RoundedCornerShape(12.dp)
    val selectionMod = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .onGloballyPositioned { coordsRef[0] = it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .then(selectionMod)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (selectionMode) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick(coordsRef[0]?.takeIf { it.isAttached }?.boundsInRoot())
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            BookmarkImageCollage(
                images = images.take(1),
                domain = bookmark.domain,
                contentDescription = bookmark.title,
                decodeSizePx = 160
            )
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color(0x99161B12)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFFE6EAD9),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 9.dp)
        )
        if (bookmark.isPinned && !selectionMode) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 7.dp)
                    .size(12.dp)
            )
        }
    }
}

/**
 * Spotify-style horizontal carousel card for Smart Category shelves on Home (Discover mode).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkShelfCard(
    item: BookmarkWithRelations,
    settings: AppSettings,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionMode: Boolean = false
) {
    val bookmark = item.bookmark
    val images = remember(bookmark.id, bookmark.imageUrl, bookmark.imageUrls) { item.allImages() }
    val haptic = LocalHapticFeedback.current
    val coordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.945f
            isSelected -> 0.96f
            else -> 1f
        },
        animationSpec = DogearMotion.snappySpring(),
        label = "shelfCardScale"
    )
    val mediaShape = RoundedCornerShape(14.dp)
    val selectionMod = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, mediaShape)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .width(154.dp)
            .onGloballyPositioned { coordsRef[0] = it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (selectionMode) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick(coordsRef[0]?.takeIf { it.isAttached }?.boundsInRoot())
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(mediaShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .then(selectionMod)
        ) {
            BookmarkImageCollage(
                images = images,
                domain = bookmark.domain,
                contentDescription = bookmark.title,
                decodeSizePx = 360
            )
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color(0x99161B12)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFFE6EAD9),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (bookmark.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    BadgeChip(icon = Icons.Rounded.PushPin, tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (settings.showRating && bookmark.rating != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .background(Color(0xC2141712), BadgePillShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = String.format("%.1f", bookmark.rating),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF3F5EE)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = OliveStarGold,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (settings.showDomain) {
                Text(
                    text = bookmark.domain,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
