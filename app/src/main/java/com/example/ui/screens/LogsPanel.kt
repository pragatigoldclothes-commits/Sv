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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.FirestoreAuditLog
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.BlockedCrimson
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceBorder
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifyingAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsPanel(
    logs: List<FirestoreAuditLog>,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val filtered = remember(logs, filter) {
        when (filter) {
            "BLOCKED" -> logs.filter { it.status == "BLOCKED" }
            "EXECUTED" -> logs.filter { it.status == "EXECUTED" || it.status == "VERIFIED" }
            "BRIDGE" -> logs.filter { it.status == "BRIDGE_REQUIRED" || it.status == "DRAFTED" }
            else -> logs
        }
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
                text = "Security & Activity Log (${logs.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            IconButton(onClick = onClearLogs) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear audit logs", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL", "EXECUTED", "BLOCKED", "BRIDGE").forEach { item ->
                val selected = item == filter
                Surface(
                    onClick = { filter = item },
                    color = if (selected) AuroraCyan.copy(alpha = 0.2f) else CosmicSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (selected) AuroraCyan else CosmicSurfaceBorder)
                ) {
                    Text(
                        text = item,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AuroraCyan else TextSecondary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)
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
                    Icon(Icons.Rounded.History, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No matching audit entries", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Try switching to Intruder mode on the orb and sending a command to inspect a blocked security event.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { log ->
                    val statusColor = when (log.status) {
                        "BLOCKED" -> BlockedCrimson
                        "BRIDGE_REQUIRED", "DRAFTED" -> VerifyingAmber
                        "CANCELLED" -> TextMuted
                        else -> VerifiedEmerald
                    }
                    Surface(
                        color = CosmicSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = fmt.format(log.createdAt?.toDate() ?: Date()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = statusColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = log.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${log.tier} • ${log.voiceScorePercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuroraCyan
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(log.command, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(log.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
