package com.dogear.app.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.local.entity.TagEntity
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.ui.theme.DogearMotion
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val SheetShape = RoundedCornerShape(28.dp)
private val GroupShape = RoundedCornerShape(18.dp)
private val FieldShape = RoundedCornerShape(16.dp)

@Composable
fun dogearFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary
)

/**
 * Shared Dogear modal sheet matching ShareSaveSheet & Liquid Glass nav bar aesthetics:
 * full-width bottom-anchored rounded sheet, drag handle pill, subtle top specular rim,
 * smooth slide-up entrance, edge-to-edge scrim, and IME/nav-bar aware insets.
 */
@Composable
fun DogearDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    usePlatformDefaultWidth: Boolean = false,
    dismissOnClickOutside: Boolean = true,
    contentPadding: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val enterProgress = remember { Animatable(0f) }
    val dragYAnim = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    fun dismissSmoothly() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            enterProgress.animateTo(0f, animationSpec = DogearMotion.exitTween(150))
            onDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, animationSpec = DogearMotion.spatialSpring())
    }

    Dialog(
        onDismissRequest = { if (dismissOnClickOutside) dismissSmoothly() else onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val pNow = enterProgress.value
                    val dragRatio = (dragYAnim.value.coerceAtLeast(0f) / 360f).coerceIn(0f, 1f)
                    val a = (0.36f * pNow * (1f - dragRatio * 0.65f)).coerceIn(0f, 0.38f)
                    drawRect(Color(0xFF070907).copy(alpha = a))
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = dismissOnClickOutside,
                    onClick = ::dismissSmoothly
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 10.dp)
                    .graphicsLayer {
                        val pNow = enterProgress.value
                        val dragNow = dragYAnim.value
                        val dragRatio = (dragNow.coerceAtLeast(0f) / 360f).coerceIn(0f, 1f)
                        val s = (0.95f + 0.05f * pNow) * (1f - dragRatio * 0.03f)
                        scaleX = s
                        scaleY = s
                        translationY = (1f - pNow) * 200f + dragNow
                        alpha = (pNow * 1.45f * (1f - dragRatio * 0.35f)).coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = SheetShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                shadowElevation = 18.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Interactive 1:1 swipe-down drag handle zone matching ShareSaveSheet
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(dismissOnClickOutside) {
                                if (!dismissOnClickOutside) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragYAnim.value > 115f) dismissSmoothly()
                                        else scope.launch { dragYAnim.animateTo(0f, DogearMotion.smoothSpring()) }
                                    },
                                    onDragCancel = {
                                        scope.launch { dragYAnim.animateTo(0f, DogearMotion.smoothSpring()) }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        val next = dragYAnim.value + dragAmount
                                        val clamped = if (next < 0f) (next * 0.20f).coerceAtLeast(-20f) else next
                                        scope.launch { dragYAnim.snapTo(clamped) }
                                    }
                                )
                            }
                            .padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (contentPadding) {
                                    Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp)
                                } else {
                                    Modifier
                                }
                            ),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun DogearDialogHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    isDestructive: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val badgeBg = if (isDestructive) MaterialTheme.colorScheme.errorContainer
    else MaterialTheme.colorScheme.secondaryContainer
    val badgeTint = if (isDestructive) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(6.dp))
            trailing()
        }
        if (onDismiss != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Grouped borderless rounded card matching ShareSaveSheet & SettingsScreen.
 */
@Composable
fun DogearSheetGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(GroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        content = content
    )
}

@Composable
fun DogearSheetDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

/**
 * External-labeled borderless tonal text field (matches BookmarkDetailOverlay's NOTE aesthetic).
 * Zero floating-label clipping over rounded corners.
 */
@Composable
fun DogearSheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    maxLines = if (singleLine) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            enabled = enabled,
            trailingIcon = trailingIcon,
            shape = FieldShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Full-width rounded pill CTA button pinned cleanly at the bottom of Dogear sheets.
 */
@Composable
fun DogearSheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDestructive: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = DogearMotion.snappySpring(),
        label = "sheetBtnScale"
    )
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        colors = if (isDestructive) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        } else {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
fun DogearSheetSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    val bg = if (isDestructive) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (isDestructive) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = DogearMotion.snappySpring(),
        label = "sheetSecBtnScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = fg
        )
    }
}

/**
 * Reusable grouped tonal option picker sheet matching Dogear's Settings & Save sheet aesthetic.
 */
@Composable
fun <T> DogearOptionPickerDialog(
    title: String,
    icon: ImageVector,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    optionSubtitleOf: ((T) -> String?)? = null
) {
    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = icon,
            title = title,
            subtitle = subtitle,
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        DogearSheetGroup(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option == selected
                if (index > 0) DogearSheetDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            else Color.Transparent
                        )
                        .clickable { onSelect(option) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                        val optSub = optionSubtitleOf?.invoke(option)
                        if (!optSub.isNullOrBlank()) {
                            Text(
                                text = optSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddActionChooserDialog(
    onAddBookmark: () -> Unit,
    onCreateCollection: () -> Unit,
    onDismiss: () -> Unit
) {
    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.Add,
            title = "Create new",
            subtitle = "Save a web link or organize into a folder",
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        DogearSheetGroup {
            SheetMenuActionRow(
                icon = Icons.Rounded.Link,
                title = "Add bookmark URL",
                subtitle = "Auto-fetches title, image & details",
                onClick = {
                    onDismiss()
                    onAddBookmark()
                }
            )
            DogearSheetDivider()
            SheetMenuActionRow(
                icon = Icons.Rounded.CreateNewFolder,
                title = "New collection",
                subtitle = "Organize bookmarks in nested folders",
                onClick = {
                    onDismiss()
                    onCreateCollection()
                }
            )
        }
    }
}

@Composable
private fun SheetMenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AddBookmarkUrlDialog(
    isLoading: Boolean,
    initialUrl: String = "",
    onSubmitUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlText by remember { mutableStateOf(initialUrl) }
    val valid = urlText.trim().isNotEmpty() && urlText.contains('.')

    DogearDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        dismissOnClickOutside = !isLoading
    ) {
        DogearDialogHeader(
            icon = Icons.Rounded.Link,
            title = "Add bookmark",
            subtitle = "Paste a link and Dogear fetches its preview",
            onDismiss = if (!isLoading) onDismiss else null
        )
        Spacer(Modifier.height(18.dp))
        DogearSheetTextField(
            value = urlText,
            onValueChange = { urlText = it },
            label = "Link URL",
            placeholder = "https://example.com",
            singleLine = true,
            enabled = !isLoading
        )
        if (isLoading) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Fetching page metadata…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        DogearSheetButton(
            text = if (isLoading) "Fetching…" else "Fetch & Save",
            enabled = valid && !isLoading,
            onClick = { onSubmitUrl(urlText.trim()) }
        )
    }
}

@Composable
fun EditBookmarkDialog(
    initialTitle: String,
    initialUrl: String,
    initialDescription: String,
    onSave: (title: String, url: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var description by remember { mutableStateOf(initialDescription) }

    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.Edit,
            title = "Edit bookmark",
            subtitle = "Update title, link, or summary",
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DogearSheetTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                placeholder = "Bookmark title",
                singleLine = true
            )
            DogearSheetTextField(
                value = url,
                onValueChange = { url = it },
                label = "URL",
                placeholder = "https://example.com",
                singleLine = true
            )
            DogearSheetTextField(
                value = description,
                onValueChange = { description = it },
                label = "Description",
                placeholder = "Short summary or excerpt",
                singleLine = false,
                minLines = 3,
                maxLines = 5
            )
        }
        Spacer(Modifier.height(18.dp))
        DogearSheetButton(
            text = "Save changes",
            enabled = url.isNotBlank(),
            onClick = { onSave(title, url, description) }
        )
    }
}

@Composable
fun NoteDialog(
    initialNote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf(initialNote) }

    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.Description,
            title = "Set note",
            subtitle = "Add personal context or takeaways",
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        DogearSheetTextField(
            value = note,
            onValueChange = { note = it },
            label = "Personal note",
            placeholder = "Why did you save this?",
            singleLine = false,
            minLines = 4,
            maxLines = 7
        )
        Spacer(Modifier.height(18.dp))
        DogearSheetButton(
            text = "Save note",
            onClick = { onSave(note) }
        )
        if (initialNote.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            DogearSheetSecondaryButton(
                text = "Clear note",
                isDestructive = true,
                onClick = { onSave("") }
            )
        }
    }
}

private enum class ScheduleStep { PRESETS, DATE, TIME }

@Composable
fun ReminderDialog(
    currentReminderAt: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val hour = 3_600_000L
    val day = 24 * hour
    val presets = remember(now) {
        listOf(
            "15 min" to (now + 15 * 60_000L),
            "1 hour" to (now + hour),
            "3 hours" to (now + 3 * hour),
            "Tomorrow" to (now + day),
            "3 days" to (now + 3 * day),
            "1 week" to (now + 7 * day)
        )
    }

    SchedulePickerDialog(
        title = "Set reminder",
        icon = Icons.Rounded.NotificationsActive,
        description = "Get a notification at the chosen time",
        currentTimestamp = currentReminderAt,
        currentPrefix = "Scheduled:",
        clearLabel = "Remove reminder",
        confirmLabel = "Set reminder",
        presets = presets,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}

@Composable
fun ExpirationDialog(
    currentExpiresAt: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val hour = 3_600_000L
    val day = 24 * hour
    val presets = remember(now) {
        listOf(
            "1 hour" to (now + hour),
            "24 hours" to (now + day),
            "3 days" to (now + 3 * day),
            "7 days" to (now + 7 * day),
            "2 weeks" to (now + 14 * day),
            "30 days" to (now + 30 * day)
        )
    }

    SchedulePickerDialog(
        title = "Set expiration",
        icon = Icons.Rounded.Schedule,
        description = "Auto-delete this bookmark after the selected time",
        currentTimestamp = currentExpiresAt,
        currentPrefix = "Auto-deletes:",
        clearLabel = "Never expire",
        confirmLabel = "Set expiration",
        presets = presets,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}

/**
 * Full-width bottom-sheet scheduler matching Dogear's design language:
 * PRESETS (balanced 3×2 equal-width grid + single-line Custom date & time card)
 * -> DATE (Material 3 DatePicker with full breathing room)
 * -> TIME (Material 3 TimePicker / TimeInput + future-time validation).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchedulePickerDialog(
    title: String,
    icon: ImageVector,
    description: String,
    currentTimestamp: Long?,
    currentPrefix: String,
    clearLabel: String,
    confirmLabel: String,
    presets: List<Pair<String, Long>>,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(ScheduleStep.PRESETS) }
    var useKeyboardInput by remember { mutableStateOf(false) }

    val initialLocalMillis = remember(currentTimestamp) {
        val now = System.currentTimeMillis()
        if (currentTimestamp != null && currentTimestamp > now) currentTimestamp
        else now + 3_600_000L
    }
    val initialUtcDateMillis = remember(initialLocalMillis) {
        localMillisToUtcMidnight(initialLocalMillis)
    }
    val todayUtcMidnight = remember {
        localMillisToUtcMidnight(System.currentTimeMillis())
    }
    val initialCal = remember(initialLocalMillis) {
        Calendar.getInstance().apply { timeInMillis = initialLocalMillis }
    }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcDateMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis >= todayUtcMidnight
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year >= currentYear
            }
        }
    )

    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialCal.get(Calendar.MINUTE),
        is24Hour = is24Hour
    )

    val selectedDateUtc = datePickerState.selectedDateMillis ?: todayUtcMidnight
    val combinedTimestamp = combineUtcDateAndLocalTime(
        utcDateMillis = selectedDateUtc,
        hourOfDay = timePickerState.hour,
        minute = timePickerState.minute
    )
    val isFutureTime = combinedTimestamp > System.currentTimeMillis()
    val haptic = LocalHapticFeedback.current

    DogearDialog(
        onDismissRequest = onDismiss,
        contentPadding = step != ScheduleStep.DATE
    ) {
        AnimatedContent(
            modifier = Modifier.clipToBounds(),
            targetState = step,
            transitionSpec = {
                val dir = targetState.ordinal.compareTo(initialState.ordinal)
                (slideInHorizontally(DogearMotion.enterTween(200)) { (it * 0.16f * dir).toInt() } +
                    fadeIn(DogearMotion.enterTween(160))) togetherWith
                    (slideOutHorizontally(DogearMotion.exitTween(140)) { (-it * 0.12f * dir).toInt() } +
                        fadeOut(DogearMotion.exitTween(110)))
            },
            label = "scheduleStep"
        ) { currentStep ->
            when (currentStep) {
                ScheduleStep.PRESETS -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DogearDialogHeader(
                            icon = icon,
                            title = title,
                            subtitle = if (currentTimestamp != null) {
                                "$currentPrefix ${formatTimestamp(currentTimestamp)}"
                            } else description,
                            onDismiss = onDismiss
                        )
                        Spacer(Modifier.height(18.dp))
                        // Balanced 3×2 equal-width preset grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presets.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { (label, timestamp) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelect(timestamp)
                                                    onDismiss()
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        // Single-line full-width custom date & time action tile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(GroupShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
                                .clickable { step = ScheduleStep.DATE }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditCalendar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom date & time",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Pick an exact day, hour & minute",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (currentTimestamp != null) {
                            Spacer(Modifier.height(12.dp))
                            DogearSheetSecondaryButton(
                                text = clearLabel,
                                isDestructive = true,
                                onClick = {
                                    onSelect(null)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                ScheduleStep.DATE -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 18.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { step = ScheduleStep.PRESETS }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Choose date",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = formatDateOnly(selectedDateUtc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DatePicker(
                            state = datePickerState,
                            title = null,
                            headline = null,
                            showModeToggle = false,
                            colors = DatePickerDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                                headlineContentColor = MaterialTheme.colorScheme.onSurface,
                                weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                navigationContentColor = MaterialTheme.colorScheme.onSurface,
                                yearContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                currentYearContentColor = MaterialTheme.colorScheme.primary,
                                selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                                selectedYearContainerColor = MaterialTheme.colorScheme.primary,
                                dayContentColor = MaterialTheme.colorScheme.onSurface,
                                disabledDayContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                                selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                                todayContentColor = MaterialTheme.colorScheme.primary,
                                todayDateBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                            )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            DogearSheetButton(
                                text = "Next: Choose time",
                                enabled = datePickerState.selectedDateMillis != null,
                                onClick = { step = ScheduleStep.TIME }
                            )
                        }
                    }
                }

                ScheduleStep.TIME -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { step = ScheduleStep.DATE }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Change date",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Choose time",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable { step = ScheduleStep.DATE }
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = formatDateOnly(selectedDateUtc),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                                Icon(
                                    imageVector = if (useKeyboardInput) Icons.Rounded.AccessTime else Icons.Rounded.Keyboard,
                                    contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Switch to text input",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        val timeColors = TimePickerDefaults.colors(
                            clockDialColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
                            selectorColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            periodSelectorBorderColor = Color.Transparent,
                            periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            periodSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            periodSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            timeSelectorSelectedContentColor = MaterialTheme.colorScheme.primary,
                            timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface
                        )
                        if (useKeyboardInput) {
                            TimeInput(state = timePickerState, colors = timeColors)
                        } else {
                            TimePicker(state = timePickerState, colors = timeColors)
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isFutureTime) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isFutureTime) formatTimestamp(combinedTimestamp)
                                else "Choose a time in the future",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isFutureTime) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        DogearSheetButton(
                            text = confirmLabel,
                            enabled = isFutureTime,
                            onClick = {
                                onSelect(combinedTimestamp)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionPickerDialog(
    collections: List<CollectionWithPreview>,
    selectedIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onCreateCollection: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Move to collection",
    subtitle: String? = null
) {
    val selected = remember { mutableStateListOf<Long>().apply { addAll(selectedIds) } }
    var newName by remember { mutableStateOf("") }

    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.AutoMirrored.Rounded.DriveFileMove,
            title = title,
            subtitle = subtitle ?: "Choose one or more folders",
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DogearSheetTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = "Create a new collection…",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(FieldShape)
                    .background(
                        if (newName.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .clickable(enabled = newName.isNotBlank()) {
                        onCreateCollection(newName.trim())
                        newName = ""
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create collection",
                    tint = if (newName.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (collections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GroupShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No collections yet. Create one above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .clip(GroupShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                items(collections.size, key = { collections[it].collection.id }) { index ->
                    val item = collections[index]
                    val isChecked = selected.contains(item.collection.id)
                    if (index > 0) DogearSheetDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isChecked) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                else Color.Transparent
                            )
                            .clickable {
                                if (isChecked) selected.remove(item.collection.id)
                                else selected.add(item.collection.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.previewImages.isNotEmpty()) {
                            OverlappingThumbnailStack(
                                images = item.previewImages,
                                itemSize = 30.dp,
                                overlap = 12.dp,
                                cornerRadius = 8.dp,
                                showEmptySlots = false
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.collection.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.itemCount} item${if (item.itemCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedCircleCheckbox(
                            checked = isChecked,
                            onToggle = {
                                if (isChecked) selected.remove(item.collection.id)
                                else selected.add(item.collection.id)
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        DogearSheetButton(
            text = "Done",
            onClick = { onConfirm(selected.toSet()) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagPickerDialog(
    allTags: List<TagEntity>,
    selectedIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onCreateTag: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val selected = remember { mutableStateListOf<Long>().apply { addAll(selectedIds) } }
    var newTagName by remember { mutableStateOf("") }

    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.Label,
            title = "Manage Tags",
            subtitle = "Attach tags for faster search & filtering",
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DogearSheetTextField(
                value = newTagName,
                onValueChange = { newTagName = it },
                placeholder = "Create a new tag…",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(FieldShape)
                    .background(
                        if (newTagName.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .clickable(enabled = newTagName.isNotBlank()) {
                        onCreateTag(newTagName.trim())
                        newTagName = ""
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add tag",
                    tint = if (newTagName.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (allTags.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GroupShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tags yet. Create your first tag above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allTags.forEach { tag ->
                    val isSelected = selected.contains(tag.id)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .clickable {
                                if (isSelected) selected.remove(tag.id)
                                else selected.add(tag.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(tag.colorHex))
                            )
                        }
                        Text(
                            text = "#${tag.name}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        DogearSheetButton(
            text = "Save tags",
            onClick = { onConfirm(selected.toSet()) }
        )
    }
}

@Composable
fun CollectionFormDialog(
    title: String,
    initialName: String = "",
    confirmLabel: String = "Save",
    parentCandidates: List<CollectionEntity> = emptyList(),
    initialParentId: Long? = null,
    onConfirm: (name: String, parentId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedParentId by remember { mutableStateOf(initialParentId) }

    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.CreateNewFolder,
            title = title,
            subtitle = "Give your folder a clear name",
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(16.dp))
        DogearSheetTextField(
            value = name,
            onValueChange = { name = it },
            label = "Collection name",
            placeholder = "e.g. Travel, Recipes, Design",
            singleLine = true
        )
        if (parentCandidates.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "PARENT FOLDER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 190.dp)
                    .clip(GroupShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                item {
                    ParentOptionRow(
                        label = "Home (root)",
                        selected = selectedParentId == null,
                        onClick = { selectedParentId = null }
                    )
                }
                items(parentCandidates, key = { it.id }) { col ->
                    DogearSheetDivider()
                    ParentOptionRow(
                        label = col.name,
                        selected = selectedParentId == col.id,
                        onClick = { selectedParentId = col.id }
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        DogearSheetButton(
            text = confirmLabel,
            enabled = name.isNotBlank(),
            onClick = { onConfirm(name.trim(), selectedParentId) }
        )
    }
}

@Composable
private fun ParentOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Folder,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Delete"
) {
    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.DeleteOutline,
            title = title,
            isDestructive = true,
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Spacer(Modifier.height(20.dp))
        DogearSheetButton(
            text = confirmLabel,
            isDestructive = true,
            onClick = {
                onConfirm()
                onDismiss()
            }
        )
        Spacer(Modifier.height(10.dp))
        DogearSheetSecondaryButton(
            text = "Cancel",
            onClick = onDismiss
        )
    }
}

private fun localMillisToUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
    }.timeInMillis
}

private fun combineUtcDateAndLocalTime(
    utcDateMillis: Long,
    hourOfDay: Int,
    minute: Int
): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcDateMillis
    }
    return Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            hourOfDay,
            minute,
            0
        )
    }.timeInMillis
}

private fun formatDateOnly(utcMillis: Long): String {
    val formatter = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(utcMillis))
}

fun formatTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return formatter.format(Date(millis))
}
