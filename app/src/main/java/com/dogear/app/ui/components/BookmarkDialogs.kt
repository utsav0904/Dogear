package com.dogear.app.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

private val DialogShape = RoundedCornerShape(26.dp)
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
 * Shared borderless tonal dialog shell matching Dogear's olive Material 3 aesthetic.
 */
@Composable
fun DogearDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    usePlatformDefaultWidth: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    contentPadding: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = usePlatformDefaultWidth,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Surface(
            modifier = modifier
                .then(
                    if (!usePlatformDefaultWidth) {
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .widthIn(max = 420.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                ),
            shape = DialogShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 4.dp,
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (contentPadding) Modifier.padding(22.dp) else Modifier),
                content = content
            )
        }
    }
}

@Composable
fun DogearDialogHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    isDestructive: Boolean = false,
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
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeTint,
                modifier = Modifier.size(21.dp)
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
            trailing()
        }
    }
}

/**
 * Reusable borderless tonal option picker dialog with optional subtitles and leading badges.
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
        DogearDialogHeader(icon = icon, title = title, subtitle = subtitle)
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val isSelected = option == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable { onSelect(option) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) { Text("Close") }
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
            subtitle = "Save a web link or organize into a folder"
        )
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PillActionRow(
                icon = Icons.Rounded.Link,
                title = "Add bookmark URL",
                subtitle = "Auto-fetches title, image & details",
                onClick = {
                    onDismiss()
                    onAddBookmark()
                }
            )
            PillActionRow(
                icon = Icons.Rounded.CreateNewFolder,
                title = "New collection",
                subtitle = "Organize bookmarks in folders",
                onClick = {
                    onDismiss()
                    onCreateCollection()
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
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
            title = "Add Bookmark",
            subtitle = "Paste a link and Dogear will fetch its preview"
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = urlText,
            onValueChange = { urlText = it },
            label = { Text("URL") },
            placeholder = { Text("https://example.com") },
            singleLine = true,
            enabled = !isLoading,
            shape = FieldShape,
            colors = dogearFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        if (isLoading) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onSubmitUrl(urlText.trim()) },
                enabled = valid && !isLoading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Fetch & Save")
            }
        }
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
            subtitle = "Update title, link, or summary"
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                shape = FieldShape,
                colors = dogearFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL") },
                singleLine = true,
                shape = FieldShape,
                colors = dogearFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                maxLines = 4,
                shape = FieldShape,
                colors = dogearFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onSave(title, url, description) },
                enabled = url.isNotBlank(),
                shape = RoundedCornerShape(50)
            ) {
                Text("Save")
            }
        }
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
            icon = Icons.Rounded.Edit,
            title = "Set note",
            subtitle = "Add personal context or takeaways"
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Personal note") },
            placeholder = { Text("Why did you save this?") },
            minLines = 3,
            maxLines = 6,
            shape = FieldShape,
            colors = dogearFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (initialNote.isNotBlank()) {
                TextButton(onClick = { onSave("") }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onSave(note) }, shape = RoundedCornerShape(50)) {
                    Text("Save note")
                }
            }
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
        description = "Dogear will send a notification at the chosen time.",
        currentTimestamp = currentReminderAt,
        currentPrefix = "Scheduled:",
        clearLabel = "Remove",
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
            "30 days" to (now + 30 * day)
        )
    }

    SchedulePickerDialog(
        title = "Set expiration",
        icon = Icons.Rounded.Schedule,
        description = "Automatically delete this bookmark after the selected time.",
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
 * Unified 3-step borderless tonal scheduler for both Reminders and Expirations:
 * PRESETS (quick tonal chips + Custom date & time row) -> DATE (M3 DatePicker) -> TIME (M3 TimePicker/TimeInput).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    DogearDialog(
        onDismissRequest = onDismiss,
        usePlatformDefaultWidth = step != ScheduleStep.DATE,
        contentPadding = step != ScheduleStep.DATE
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                fadeIn(DogearMotion.enterTween(160)) togetherWith fadeOut(DogearMotion.exitTween(120))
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
                            } else description
                        )
                        Spacer(Modifier.height(16.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { (label, timestamp) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            onSelect(timestamp)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 15.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
                                .clickable { step = ScheduleStep.DATE }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditCalendar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom date & time…",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Pick an exact day, hour & minute",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentTimestamp != null) {
                                TextButton(onClick = {
                                    onSelect(null)
                                    onDismiss()
                                }) {
                                    Text(clearLabel, color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            TextButton(onClick = onDismiss) { Text("Cancel") }
                        }
                    }
                }

                ScheduleStep.DATE -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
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
                        }
                        DatePicker(
                            state = datePickerState,
                            title = null,
                            headline = null,
                            showModeToggle = false,
                            colors = DatePickerDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                                dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDismiss) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { step = ScheduleStep.TIME },
                                enabled = datePickerState.selectedDateMillis != null,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("Next: Time")
                            }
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
                        }
                        Spacer(Modifier.height(14.dp))
                        val timeColors = TimePickerDefaults.colors(
                            clockDialColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
                            selectorColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isFutureTime) {
                                formatTimestamp(combinedTimestamp)
                            } else {
                                "Please choose a time in the future"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isFutureTime) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDismiss) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onSelect(combinedTimestamp)
                                    onDismiss()
                                },
                                enabled = isFutureTime,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(confirmLabel)
                            }
                        }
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
            subtitle = subtitle ?: "Choose one or more folders"
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text("New collection…") },
                singleLine = true,
                shape = FieldShape,
                colors = dogearFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreateCollection(newName.trim())
                        newName = ""
                    }
                },
                enabled = newName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (collections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(16.dp),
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
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(collections, key = { it.collection.id }) { item ->
                    val isChecked = selected.contains(item.collection.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isChecked) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .clickable {
                                if (isChecked) selected.remove(item.collection.id)
                                else selected.add(item.collection.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.collection.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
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
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(selected.toSet()) },
                shape = RoundedCornerShape(50)
            ) {
                Text("Done")
            }
        }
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
            subtitle = "Attach tags for faster filtering"
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newTagName,
                onValueChange = { newTagName = it },
                placeholder = { Text("Create tag…") },
                singleLine = true,
                shape = FieldShape,
                colors = dogearFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newTagName.isNotBlank()) {
                        onCreateTag(newTagName.trim())
                        newTagName = ""
                    }
                },
                enabled = newTagName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add tag")
            }
        }
        Spacer(Modifier.height(14.dp))
        if (allTags.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(16.dp),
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
                            .padding(horizontal = 13.dp, vertical = 8.dp),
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(selected.toSet()) },
                shape = RoundedCornerShape(50)
            ) {
                Text("Save tags")
            }
        }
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
            subtitle = "Give your folder a clear name"
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Collection name") },
            singleLine = true,
            shape = FieldShape,
            colors = dogearFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        if (parentCandidates.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Parent folder (optional)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 170.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    ParentOptionRow(
                        label = "Home (root)",
                        selected = selectedParentId == null,
                        onClick = { selectedParentId = null }
                    )
                }
                items(parentCandidates, key = { it.id }) { col ->
                    ParentOptionRow(
                        label = col.name,
                        selected = selectedParentId == col.id,
                        onClick = { selectedParentId = col.id }
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(name.trim(), selectedParentId) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(50)
            ) {
                Text(confirmLabel)
            }
        }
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
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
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
            isDestructive = true
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(confirmLabel)
            }
        }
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
