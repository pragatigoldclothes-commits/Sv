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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.FirestoreTask
import com.example.services.ActionRouter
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
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifyingAmber

@Composable
fun TasksPanel(
    tasks: List<FirestoreTask>,
    onToggleDone: (FirestoreTask) -> Unit,
    onToggleTimer: (FirestoreTask) -> Unit,
    onDelete: (String) -> Unit,
    onAddManual: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filters = listOf("ALL", "TIMER", "REMINDER", "ALARM", "NOTE")
    val filtered = remember(tasks, selectedFilter) {
        if (selectedFilter == "ALL") tasks else tasks.filter { it.type == selectedFilter }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tasks & Timers (${tasks.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_task_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filters.forEach { f ->
                val selected = f == selectedFilter
                Surface(
                    onClick = { selectedFilter = f },
                    color = if (selected) AuroraCyan.copy(alpha = 0.2f) else CosmicSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (selected) AuroraCyan else CosmicSurfaceBorder)
                ) {
                    Text(
                        text = f.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AuroraCyan else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            }
        }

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
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(38.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No active tasks yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Say \"Set timer 2 min\" or \"Remind me to call Dad\" in Chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onToggleDone = { onToggleDone(task) },
                        onToggleTimer = { onToggleTimer(task) },
                        onDelete = { onDelete(task.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var type by remember { mutableStateOf("REMINDER") }
        var title by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        var timeLabel by remember { mutableStateOf("7:00 AM") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = CosmicSurfaceElevated,
            title = { Text("Create Item", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("REMINDER", "ALARM", "NOTE", "TIMER").forEach { t ->
                            Surface(
                                onClick = { type = t },
                                color = if (type == t) AuroraCyan.copy(alpha = 0.25f) else CosmicSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (type == t) AuroraCyan else CosmicSurfaceBorder)
                            ) {
                                Text(
                                    t.take(4),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (type == t) AuroraCyan else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Details") }, maxLines = 2)
                    if (type == "ALARM") {
                        OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Alarm Time") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddManual(type, title, detail, timeLabel)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun TaskCard(
    task: FirestoreTask,
    onToggleDone: () -> Unit,
    onToggleTimer: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (task.type) {
        "TIMER" -> AuroraCyan
        "ALARM" -> VerifyingAmber
        "NOTE" -> IrisViolet
        else -> VerifiedEmerald
    }
    val icon = when (task.type) {
        "TIMER" -> Icons.Rounded.Timer
        "ALARM" -> Icons.Rounded.Alarm
        "NOTE" -> Icons.Rounded.Description
        else -> Icons.Rounded.NotificationsActive
    }

    Surface(
        color = CosmicSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (task.running) AuroraCyan.copy(alpha = 0.6f) else CosmicSurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = task.type, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.done) TextMuted else TextPrimary
                )
                if (task.type == "TIMER") {
                    Text(
                        text = ActionRouter.formatDuration(task.remainingSeconds.toInt()),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (task.done) VerifiedEmerald else AuroraCyan
                    )
                } else if (task.detail.isNotBlank() || task.targetTimeLabel.isNotBlank()) {
                    Text(
                        text = task.targetTimeLabel.ifBlank { task.detail },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (task.type == "TIMER") {
                IconButton(onClick = onToggleTimer) {
                    Icon(
                        imageVector = if (task.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (task.running) "Pause timer" else "Resume timer",
                        tint = AuroraCyan
                    )
                }
            } else {
                IconButton(onClick = onToggleDone) {
                    Icon(
                        imageVector = if (task.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Toggle done",
                        tint = if (task.done) VerifiedEmerald else TextMuted
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete item", tint = BlockedCrimson, modifier = Modifier.size(20.dp))
            }
        }
    }
}
