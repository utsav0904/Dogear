package com.dogear.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dogear.app.data.local.entity.TagEntity
import com.dogear.app.ui.components.ConfirmDeleteDialog
import com.dogear.app.ui.components.DogearDialog
import com.dogear.app.ui.components.DogearDialogHeader
import com.dogear.app.ui.components.DogearFab
import com.dogear.app.ui.components.EmptyStateView
import com.dogear.app.ui.components.dogearFieldColors

private val tagColorOptions = listOf(
    0xFF8FA86B,
    0xFF6B998F,
    0xFFB89B5E,
    0xFFA67B65,
    0xFF8A7BA8,
    0xFF6F8F54,
    0xFFB08D6E,
    0xFF7B9EB8
)

@Composable
fun ManageTagsScreen(
    tags: List<TagEntity>,
    onBack: () -> Unit,
    onCreateTag: (String, Long) -> Unit,
    onUpdateTag: (Long, String, Long) -> Unit,
    onDeleteTag: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TagEntity?>(null) }
    var deleting by remember { mutableStateOf<TagEntity?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Manage Tags",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (tags.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Label,
                    title = "No tags yet",
                    subtitle = "Create tags to slice across collections."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tags, key = { it.id }) { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(tag.colorHex))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "#${tag.name}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editing = tag }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit tag")
                            }
                            IconButton(onClick = { deleting = tag }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete tag",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        DogearFab(
            icon = Icons.Rounded.Add,
            contentDescription = "Create tag",
            onClick = { showCreate = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
        )
    }

    if (showCreate) {
        TagFormDialog(
            title = "Create tag",
            initialName = "",
            initialColor = tagColorOptions.first(),
            onSave = { name, color ->
                onCreateTag(name, color)
                showCreate = false
            },
            onDismiss = { showCreate = false }
        )
    }

    editing?.let { target ->
        TagFormDialog(
            title = "Edit tag",
            initialName = target.name,
            initialColor = target.colorHex,
            onSave = { name, color ->
                onUpdateTag(target.id, name, color)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    deleting?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete #${target.name}?",
            message = "This removes the tag from all bookmarks.",
            onConfirm = { onDeleteTag(target.id) },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun TagFormDialog(
    title: String,
    initialName: String,
    initialColor: Long,
    onSave: (String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var colorHex by remember { mutableLongStateOf(initialColor) }

    DogearDialog(onDismissRequest = onDismiss) {
        DogearDialogHeader(
            icon = Icons.Rounded.Label,
            title = title,
            subtitle = "Pick a name and accent color"
        )
        Spacer(Modifier.size(16.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tag name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = dogearFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.size(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            tagColorOptions.forEach { hex ->
                val selected = hex == colorHex
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 2.5.dp else 0.dp,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { colorHex = hex }
                )
            }
        }
        Spacer(Modifier.size(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onSave(name.trim(), colorHex) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(50)
            ) { Text("Save") }
        }
    }
}
