package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.FirestoreMemory
import com.example.ui.components.MemoryGraphCanvas
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.BlockedCrimson
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceBorder
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MemoryPanel(
    memories: List<FirestoreMemory>,
    onAddMemory: (String, String, String, String) -> Unit,
    onUpdateMemory: (FirestoreMemory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var graphMode by remember { mutableStateOf(false) }
    var selectedMemory by remember { mutableStateOf<FirestoreMemory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<FirestoreMemory?>(null) }

    val filtered = remember(memories, searchQuery) {
        if (searchQuery.isBlank()) memories
        else memories.filter {
            it.title.contains(searchQuery, true) ||
                it.content.contains(searchQuery, true) ||
                it.category.contains(searchQuery, true) ||
                it.tags.contains(searchQuery, true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Header + View Toggle + Add
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Memory Graph (${memories.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { graphMode = !graphMode },
                    modifier = Modifier.testTag("toggle_memory_graph")
                ) {
                    Icon(
                        imageVector = if (graphMode) Icons.Rounded.List else Icons.Rounded.Hub,
                        contentDescription = "Toggle graph or list view",
                        tint = AuroraCyan
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_memory_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search memories, tags, categories…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("memory_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AuroraCyan,
                unfocusedBorderColor = CosmicSurfaceBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = CosmicSurface,
                unfocusedContainerColor = CosmicSurface
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Surface(
                color = CosmicSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CosmicSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = IrisViolet, modifier = Modifier.size(38.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No memories stored yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Say \"Remember my favorite tea is ginger chai\" or tap Add above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else if (graphMode) {
            Surface(
                color = CosmicSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CosmicSurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                MemoryGraphCanvas(
                    memories = filtered,
                    selectedId = selectedMemory?.id,
                    onSelect = { selectedMemory = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
            selectedMemory?.let { mem ->
                Spacer(modifier = Modifier.height(10.dp))
                MemoryCard(
                    memory = mem,
                    onEdit = { editingMemory = mem },
                    onDelete = {
                        onDeleteMemory(mem.id)
                        selectedMemory = null
                    }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { memory ->
                    MemoryCard(
                        memory = memory,
                        onEdit = { editingMemory = memory },
                        onDelete = { onDeleteMemory(memory.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        MemoryEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { title, content, cat, tags ->
                onAddMemory(title, content, cat, tags)
                showAddDialog = false
            }
        )
    }

    editingMemory?.let { mem ->
        MemoryEditorDialog(
            initial = mem,
            onDismiss = { editingMemory = null },
            onSave = { title, content, cat, tags ->
                onUpdateMemory(mem.copy(title = title, content = content, category = cat, tags = tags))
                editingMemory = null
            }
        )
    }
}

@Composable
private fun MemoryCard(
    memory: FirestoreMemory,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = CosmicSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CosmicSurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = IrisViolet.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = memory.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = IrisViolet,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (memory.tags.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "#${memory.tags.split(",").firstOrNull()?.trim().orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(memory.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(memory.content, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = AuroraCyan, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = BlockedCrimson, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: FirestoreMemory?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var tags by remember { mutableStateOf(initial?.tags ?: "owner") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicSurfaceElevated,
        title = { Text(if (initial == null) "Add Memory" else "Edit Memory", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("What Beauty should remember") }, maxLines = 3)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Personal / Work / Prefs)") }, singleLine = true)
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, category, tags) },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
