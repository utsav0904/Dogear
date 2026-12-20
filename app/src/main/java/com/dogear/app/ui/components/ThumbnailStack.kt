package com.dogear.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

/**
 * Side-by-side slightly overlapping 3-thumbnail strip matching video frame_06 & frame_03.
 * Uses fast AsyncImage (NO SubcomposeLayout overhead) + 140px decode size for 120Hz scrolling.
 */
@Composable
fun OverlappingThumbnailStack(
    images: List<String>,
    modifier: Modifier = Modifier,
    itemSize: Dp = 36.dp,
    overlap: Dp = 10.dp,
    cornerRadius: Dp = 9.dp,
    showEmptySlots: Boolean = true
) {
    val slotCount = if (showEmptySlots) 3 else images.size.coerceIn(1, 3)
    val totalWidth = itemSize + (itemSize - overlap) * (slotCount - 1)
    val borderColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val emptyBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
    val context = LocalContext.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(modifier = modifier.size(width = totalWidth, height = itemSize)) {
        for (index in 0 until slotCount) {
            val imageUrl = images.getOrNull(index)
            val xOffset = (itemSize - overlap) * index

            Box(
                modifier = Modifier
                    .offset(x = xOffset)
                    .size(itemSize)
                    .zIndex((slotCount - index).toFloat())
                    .clip(shape)
                    .background(emptyBg)
                    .border(
                        width = 1.5.dp,
                        color = borderColor,
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (imageUrl != null) {
                    FastThumbImage(
                        context = context,
                        url = imageUrl,
                        iconSize = itemSize * 0.40f
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f),
                        modifier = Modifier.size(itemSize * 0.36f)
                    )
                }
            }
        }
    }
}

/**
 * Perspective stacked card deck matching Reference Screenshot 1 (Recent Collections).
 * Uses fast AsyncImage + 160px decode size.
 */
@Composable
fun PerspectiveCardDeck(
    images: List<String>,
    modifier: Modifier = Modifier,
    frontWidth: Dp = 62.dp,
    frontHeight: Dp = 62.dp,
    stepX: Dp = 7.dp,
    stepInsetY: Dp = 3.dp,
    cornerRadius: Dp = 12.dp,
    extraCount: Int = 0
) {
    val context = LocalContext.current
    val visibleLayers = images.size.coerceIn(1, 3)
    val totalWidth = frontWidth + stepX * (visibleLayers - 1)
    val borderColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val subtleOutline = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    Box(modifier = modifier.size(width = totalWidth, height = frontHeight)) {
        for (layer in (visibleLayers - 1) downTo 0) {
            val layerHeight = (frontHeight - stepInsetY * (layer * 2)).coerceAtLeast(18.dp)
            val layerWidth = (frontWidth - 2.dp * layer).coerceAtLeast(18.dp)
            val xOffset = stepX * layer + 2.dp * layer
            val yOffset = stepInsetY * layer
            val radius = (cornerRadius - 1.5.dp * layer).coerceAtLeast(6.dp)
            val shape = remember(radius) { RoundedCornerShape(radius) }
            val url = images.getOrNull(layer)

            Box(
                modifier = Modifier
                    .offset(x = xOffset, y = yOffset)
                    .size(width = layerWidth, height = layerHeight)
                    .zIndex((visibleLayers - layer).toFloat())
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(
                        width = 1.5.dp,
                        color = borderColor,
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (url != null) {
                    FastThumbImage(
                        context = context,
                        url = url,
                        iconSize = (layerHeight * 0.36f).coerceAtMost(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size((layerHeight * 0.38f).coerceAtMost(26.dp))
                    )
                }

                if (layer == 0 && extraCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xDD1C2317))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+$extraCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFE6EAD9)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FastThumbImage(
    context: android.content.Context,
    url: String,
    iconSize: Dp
) {
    var failed by remember(url) { mutableStateOf(false) }
    val request = remember(context, url) {
        ImageRequest.Builder(context)
            .data(url)
            .size(160)
            .crossfade(140)
            .build()
    }

    if (failed) {
        Icon(
            imageVector = Icons.Rounded.Bookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
            modifier = Modifier.size(iconSize)
        )
    } else {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = Modifier.fillMaxSize()
        )
    }
}
