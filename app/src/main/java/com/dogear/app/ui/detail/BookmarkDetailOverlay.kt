package com.dogear.app.ui.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.model.allImages
import com.dogear.app.ui.components.BookmarkImageCollage
import com.dogear.app.ui.components.formatTimestamp
import com.dogear.app.ui.theme.DogearMotion
import com.dogear.app.ui.theme.OliveStarGold
import com.dogear.app.util.BookmarkCategorizer
import com.dogear.app.util.PaletteUtils
import com.dogear.app.util.UrlUtils

private val DetailCardShape = RoundedCornerShape(22.dp)
private val DetailTopMediaShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
private val ActionTileShape = RoundedCornerShape(14.dp)
private val OpenButtonShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookmarkDetailOverlay(
    item: BookmarkWithRelations,
    visible: Boolean,
    sourceRect: Rect?,
    predictiveBackProgress: Float = 0f,
    isRefreshing: Boolean,
    onDismiss: () -> Unit,
    onExitAnimationEnd: () -> Unit,
    onRefresh: () -> Unit,
    onOpenUrl: (Color) -> Unit,
    onCopyLink: () -> Unit,
    onShare: () -> Unit,
    onDeleteRequest: () -> Unit,
    onEditRequest: () -> Unit,
    onNoteRequest: () -> Unit,
    onReminderRequest: () -> Unit,
    onExpirationRequest: () -> Unit,
    onCategoryRequest: () -> Unit = {},
    onTogglePin: () -> Unit,
    onColorExtracted: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val bookmark = item.bookmark
    val images = remember(bookmark.id, bookmark.imageUrl, bookmark.imageUrls) { item.allImages() }
    val primaryImage = images.firstOrNull()

    val cachedBackdrop = remember(primaryImage) { PaletteUtils.getCachedBackdrop(primaryImage) }
    var adaptiveColors by remember(bookmark.id) {
        mutableStateOf(
            cachedBackdrop?.colors
                ?: bookmark.dominantColor?.let { PaletteUtils.buildFrom(it) }
                ?: PaletteUtils.fallback()
        )
    }

    LaunchedEffect(bookmark.id, primaryImage) {
        if (!primaryImage.isNullOrBlank()) {
            val extracted = PaletteUtils.extractBackdropFromUrl(context, primaryImage)
            if (extracted != null) {
                adaptiveColors = extracted.colors
                val argb = extracted.colors.dominant.toArgb()
                if (bookmark.dominantColor != argb) {
                    onColorExtracted(argb)
                }
            }
        }
    }

    // Smooth bouncy GPU zoom-out from the exact tapped masonry card rect
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = DogearMotion.spatialSpring()
            )
        } else {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = DogearMotion.exitTween(180)
            )
            onExitAnimationEnd()
        }
    }

    val screenW = with(density) { config.screenWidthDp.dp.toPx() }
    val screenH = with(density) { config.screenHeightDp.dp.toPx() }
    val startOffsetX = sourceRect?.let { it.center.x - screenW / 2f } ?: 0f
    val startOffsetY = sourceRect?.let { it.center.y - screenH / 2f } ?: (screenH * 0.14f)
    val startScale = sourceRect?.let { (it.width / (screenW - 32f)).coerceIn(0.42f, 0.92f) } ?: 0.88f

    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    // 1:1 finger tracking via Animatable.snapTo, smooth spring settle ONLY on release (zero recomposition!)
    val dragYAnim = remember(bookmark.id) { Animatable(0f) }

    // Ensure slow pull-down-and-release with zero fling always settles cleanly
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (!scrollState.isScrollInProgress && dragYAnim.value > 0f) {
            if (dragYAnim.value > 165f) {
                onDismiss()
            } else {
                dragYAnim.animateTo(0f, DogearMotion.smoothSpring())
            }
        }
    }

    val pullToDismissConnection = remember(bookmark.id, scrollState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = dragYAnim.value
                if (current > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-current)
                    scope.launch { dragYAnim.snapTo((current + consumed).coerceAtLeast(0f)) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && scrollState.value == 0) {
                    val next = (dragYAnim.value + available.y * 0.78f).coerceAtMost(420f)
                    scope.launch { dragYAnim.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = dragYAnim.value
                if (current > 155f || (current > 40f && available.y > 1400f)) {
                    onDismiss()
                    return available
                }
                if (current > 0f) {
                    dragYAnim.animateTo(0f, DogearMotion.smoothSpring())
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val tintBg by animateColorAsState(
        targetValue = adaptiveColors.backgroundTint,
        animationSpec = tween(300),
        label = "detailTintBg"
    )
    val accentColor by animateColorAsState(
        targetValue = adaptiveColors.accent,
        animationSpec = tween(300),
        label = "detailAccent"
    )
    val onAccentColor by animateColorAsState(
        targetValue = adaptiveColors.onAccent,
        animationSpec = tween(300),
        label = "detailOnAccent"
    )

    val baseScheme = MaterialTheme.colorScheme
    val adaptiveScheme = remember(adaptiveColors, baseScheme) {
        PaletteUtils.buildColorScheme(adaptiveColors, baseScheme)
    }
    val cardBg = adaptiveScheme.surfaceContainerLow.copy(alpha = 0.93f)
    val tileBg = adaptiveScheme.surfaceContainerHigh.copy(alpha = 0.86f)
    val dividerColor = adaptiveScheme.onSurface.copy(alpha = 0.08f)
    val primaryText = adaptiveScheme.onSurface
    val secondaryText = adaptiveScheme.onSurfaceVariant

    // Root transparent scrim over the cached blurred Home/Collections screen — draw-phase alpha ONLY!
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val pNow = progress.value
                val pbNow = predictiveBackProgress.coerceIn(0f, 1f)
                val effP = (pNow * (1f - pbNow * 0.22f)).coerceIn(0f, 1f)
                val scrimAlpha = (0.58f * effP * (1f - (dragYAnim.value / 900f))).coerceIn(0f, 0.64f)
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            tintBg.copy(alpha = scrimAlpha),
                            Color(0xFF0E0D0A).copy(alpha = (scrimAlpha + 0.12f * pNow).coerceIn(0f, 0.72f))
                        )
                    )
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        // Floating animated column zooming out directly from the tapped card (draw/layer phase ONLY!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    val pNow = progress.value
                    val pbNow = predictiveBackProgress.coerceIn(0f, 1f)
                    val dragNow = dragYAnim.value.coerceAtLeast(0f)
                    val dragRatio = (dragNow / 420f).coerceIn(0f, 1f)
                    val inv = 1f - pNow
                    translationX = startOffsetX * inv
                    translationY = startOffsetY * inv + dragNow + (pbNow * 48f)
                    val s = (startScale + (1f - startScale) * pNow) * (1f - pbNow * 0.12f) * (1f - dragRatio * 0.06f)
                    scaleX = s
                    scaleY = s
                    alpha = (pNow * 1.45f * (1f - pbNow * 0.35f) * (1f - dragRatio * 0.22f)).coerceIn(0f, 1f)
                }
        ) {
            // Subtle floating corner controls (Close & Refresh)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragYAnim.value > 160f) onDismiss()
                                else scope.launch { dragYAnim.animateTo(0f, DogearMotion.smoothSpring()) }
                            },
                            onDragCancel = {
                                scope.launch { dragYAnim.animateTo(0f, DogearMotion.smoothSpring()) }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                val next = (dragYAnim.value + dragAmount).coerceAtLeast(0f)
                                scope.launch { dragYAnim.snapTo(next) }
                            }
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color(0x991C1A16),
                    contentColor = primaryText,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Subtle swipe pill
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x55FFFFFF))
                )

                Surface(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    shape = CircleShape,
                    color = Color(0x991C1A16),
                    contentColor = primaryText,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = accentColor
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh preview",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(pullToDismissConnection)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Floating Preview Card matching video frame_05 & frame_08
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DetailCardShape)
                        .background(cardBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    val mediaHeight = when {
                        images.size >= 4 -> 256.dp
                        images.size == 3 -> 242.dp
                        images.size == 2 -> 212.dp
                        images.size == 1 -> {
                            val estWidth = (config.screenWidthDp - 28).coerceAtLeast(280)
                            (estWidth / bookmark.aspectRatio.coerceIn(0.75f, 1.6f)).dp.coerceIn(210.dp, 400.dp)
                        }
                        else -> 184.dp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(mediaHeight)
                            .clip(DetailTopMediaShape)
                            .background(Color(0x33000000))
                    ) {
                        BookmarkImageCollage(
                            images = images,
                            domain = bookmark.domain,
                            contentDescription = bookmark.title,
                            decodeSizePx = 920
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FaviconBadge(
                                faviconUrl = bookmark.faviconUrl,
                                domain = bookmark.domain,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor
                            )
                            Text(
                                text = bookmark.domain,
                                style = MaterialTheme.typography.bodySmall,
                                color = accentColor.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = bookmark.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = primaryText
                        )

                        if (bookmark.rating != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = String.format("%.1f", bookmark.rating),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = primaryText
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = OliveStarGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (bookmark.reviewCount != null && bookmark.reviewCount > 0) {
                                    Text(
                                        text = "(${bookmark.reviewCount})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText
                                    )
                                }
                                if (bookmark.description.isNotBlank()) {
                                    Text(
                                        text = "· ${bookmark.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else if (bookmark.description.isNotBlank()) {
                            Text(
                                text = bookmark.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryText
                            )
                        }

                        if (bookmark.note.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0x18FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "NOTE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = bookmark.note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = primaryText
                                    )
                                }
                            }
                        }

                        if (item.collections.isNotEmpty() || item.tags.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.collections.forEach { col ->
                                    Text(
                                        text = col.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryText,
                                        modifier = Modifier
                                            .background(Color(0x24FFFFFF), RoundedCornerShape(50))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                item.tags.forEach { tag ->
                                    Text(
                                        text = "#${tag.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        modifier = Modifier
                                            .background(accentColor.copy(alpha = 0.20f), RoundedCornerShape(50))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Floating Action Card matching video frame_05 & frame_08
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DetailCardShape)
                        .background(cardBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(ActionTileShape)
                                .background(tileBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyLink()
                                }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = primaryText,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Copy link",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = primaryText
                                )
                                Text(
                                    text = UrlUtils.shortenUrl(bookmark.url, 26),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(ActionTileShape)
                                .background(tileBg)
                                .clickable(onClick = onShare),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share bookmark",
                                tint = primaryText,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(ActionTileShape)
                                .background(tileBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeleteRequest()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete bookmark",
                                tint = primaryText,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = dividerColor)
                    DetailActionRow(
                        icon = Icons.Rounded.Edit,
                        label = "Edit bookmark",
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onEditRequest
                    )

                    HorizontalDivider(color = dividerColor)
                    DetailActionRow(
                        icon = Icons.Rounded.Description,
                        label = "Set note",
                        subtitle = bookmark.note.takeIf { it.isNotBlank() },
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onNoteRequest
                    )

                    HorizontalDivider(color = dividerColor)
                    DetailActionRow(
                        icon = Icons.Rounded.NotificationsNone,
                        label = "Set reminder",
                        subtitle = bookmark.reminderAt?.let { formatTimestamp(it) }
                            ?: "Get notified so you don't forget this link",
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onReminderRequest
                    )

                    HorizontalDivider(color = dividerColor)
                    DetailActionRow(
                        icon = Icons.Rounded.CalendarToday,
                        label = "Set expiration",
                        subtitle = bookmark.expiresAt?.let { "Deletes ${formatTimestamp(it)}" }
                            ?: "Deletes bookmark after selected time",
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onExpirationRequest
                    )

                    HorizontalDivider(color = dividerColor)
                    val manualCat = BookmarkCategorizer.parseManualOverride(bookmark.manualCategory)
                    val effectiveCat = manualCat ?: BookmarkCategorizer.autoCategorize(item)
                    DetailActionRow(
                        icon = Icons.Rounded.Category,
                        label = "Category",
                        subtitle = if (manualCat != null) "${effectiveCat.label} · Manual" else "${effectiveCat.label} · Auto",
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onCategoryRequest
                    )

                    HorizontalDivider(color = dividerColor)
                    DetailActionRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (bookmark.isPinned) "Unpin from Top" else "Pin to Top",
                        subtitle = "Keep this bookmark on top for quicker access",
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePin()
                        }
                    )
                }

                Spacer(Modifier.height(86.dp))
            }
        }

        // Bottom-right floating rounded-square "Open" button with bouncy pop-in & press scale
        val openInteraction = remember { MutableInteractionSource() }
        val openPressed by openInteraction.collectIsPressedAsState()
        val openPressScale by animateFloatAsState(
            targetValue = if (openPressed) 0.90f else 1f,
            animationSpec = DogearMotion.expressiveSpring(),
            label = "openBtnScale"
        )
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenUrl(tintBg)
            },
            interactionSource = openInteraction,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp)
                .graphicsLayer {
                    val pNow = progress.value.coerceIn(0f, 1f)
                    alpha = pNow
                    val s = (0.76f + 0.24f * pNow) * openPressScale
                    scaleX = s
                    scaleY = s
                },
            shape = OpenButtonShape,
            color = accentColor,
            contentColor = onAccentColor,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun FaviconBadge(
    faviconUrl: String?,
    domain: String,
    accentColor: Color,
    onAccentColor: Color
) {
    val context = LocalContext.current
    val fallbackLetter = domain.firstOrNull()?.uppercaseChar()?.toString() ?: "D"

    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = fallbackLetter,
            style = MaterialTheme.typography.labelSmall,
            color = if (faviconUrl.isNullOrBlank()) onAccentColor else accentColor
        )
        if (!faviconUrl.isNullOrBlank()) {
            val request = remember(context, faviconUrl) {
                ImageRequest.Builder(context)
                    .data(faviconUrl)
                    .size(48)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun DetailActionRow(
    icon: ImageVector,
    label: String,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primaryText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = primaryText
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = secondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}
