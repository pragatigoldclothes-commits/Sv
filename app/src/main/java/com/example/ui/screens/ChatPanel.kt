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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AssistantState
import com.example.data.FirestoreChatMessage
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.BlockedCrimson
import com.example.ui.theme.BlockedCrimsonBg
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

private val QuickCommands = listOf(
    "Set timer 2 min",
    "Remind me to drink water",
    "Remember my WiFi code is 4821",
    "Draft WhatsApp to Rahul saying on my way",
    "Call Mom",
    "Lock screen",
    "Aaj ka din kaise plan karun?"
)

@Composable
fun ChatPanel(
    messages: List<FirestoreChatMessage>,
    liveTranscript: String,
    assistantState: AssistantState,
    onSendCommand: (String) -> Unit,
    onMicClick: () -> Unit,
    onApproveDraft: (String, String, String, String) -> Unit,
    onCancelDraft: (String) -> Unit,
    onOpenDialer: (String) -> Unit,
    onOpenSystemTimer: (Int, String) -> Unit,
    onOpenSystemTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var composerText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Quick bilingual command chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QuickCommands) { cmd ->
                Surface(
                    onClick = { onSendCommand(cmd) },
                    color = CosmicSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, CosmicSurfaceBorder)
                ) {
                    Text(
                        text = cmd,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        if (liveTranscript.isNotBlank()) {
            Surface(
                color = AuroraCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Heard: $liveTranscript",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuroraCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Transcript list
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        color = CosmicSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, CosmicSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Beauty is listening",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap a starter command above, speak in Hindi/Hinglish/English, or type below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        onApproveDraft = onApproveDraft,
                        onCancelDraft = onCancelDraft,
                        onOpenDialer = onOpenDialer,
                        onOpenSystemTimer = onOpenSystemTimer,
                        onOpenSystemTab = onOpenSystemTab
                    )
                }
            }
        }

        // Composer row
        Surface(
            color = CosmicSurfaceElevated,
            border = BorderStroke(1.dp, CosmicSurfaceBorder),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier.testTag("chat_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_mic_button),
                        tint = if (assistantState == AssistantState.LISTENING) VerifiedEmerald else AuroraCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }

                OutlinedTextField(
                    value = composerText,
                    onValueChange = { composerText = it },
                    placeholder = { Text("Ask Beauty in Hindi / Hinglish / English…", maxLines = 1) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AuroraCyan,
                        unfocusedBorderColor = CosmicSurfaceBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedPlaceholderColor = TextMuted,
                        unfocusedPlaceholderColor = TextMuted,
                        focusedContainerColor = CosmicVoid.copy(alpha = 0.7f),
                        unfocusedContainerColor = CosmicVoid.copy(alpha = 0.5f)
                    )
                )

                IconButton(
                    onClick = {
                        if (composerText.isNotBlank()) {
                            onSendCommand(composerText)
                            composerText = ""
                        }
                    },
                    modifier = Modifier.testTag("send_command_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send command",
                        tint = if (composerText.isNotBlank()) AuroraCyan else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: FirestoreChatMessage,
    onApproveDraft: (String, String, String, String) -> Unit,
    onCancelDraft: (String) -> Unit,
    onOpenDialer: (String) -> Unit,
    onOpenSystemTimer: (Int, String) -> Unit,
    onOpenSystemTab: () -> Unit
) {
    val isUser = message.sender == "USER"
    val isBlocked = message.actionStatus == "BLOCKED"
    val bgColor = when {
        isUser -> IrisViolet.copy(alpha = 0.22f)
        isBlocked -> BlockedCrimsonBg
        else -> CosmicSurface
    }
    val borderColor = when {
        isUser -> IrisViolet.copy(alpha = 0.5f)
        isBlocked -> BlockedCrimson.copy(alpha = 0.7f)
        else -> CosmicSurfaceBorder
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 18.dp
            ),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(0.90f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isUser) "YOU" else "BEAUTY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) IrisViolet else if (isBlocked) BlockedCrimson else AuroraCyan,
                            fontWeight = FontWeight.Bold
                        )
                        message.tier?.let { tier ->
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = when (tier) {
                                    "TIER 2" -> VerifyingAmber.copy(alpha = 0.16f)
                                    "TIER 3", "LOCK" -> BlockedCrimson.copy(alpha = 0.16f)
                                    else -> VerifiedEmerald.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = tier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (tier) {
                                        "TIER 2" -> VerifyingAmber
                                        "TIER 3", "LOCK" -> BlockedCrimson
                                        else -> VerifiedEmerald
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    message.voiceScorePercent?.let { score ->
                        Text(
                            text = "Voice $score%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBlocked) BlockedCrimson else VerifiedEmerald
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                // Tier 1 Timer System Handoff
                if (message.actionType == "TIMER") {
                    Spacer(modifier = Modifier.height(10.dp))
                    val secs = message.actionPayload?.toIntOrNull() ?: 60
                    OutlinedButton(
                        onClick = { onOpenSystemTimer(secs, message.actionTitle ?: "Beauty Timer") },
                        border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Clock App", color = AuroraCyan, style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Tier 2 Editable WhatsApp/SMS Draft Preview
                if (message.actionType == "DRAFT_WHATSAPP" || message.actionType == "DRAFT_SMS") {
                    val channel = if (message.actionType == "DRAFT_WHATSAPP") "WhatsApp" else "SMS"
                    var draftBody by remember(message.id) { mutableStateOf(message.actionPayload.orEmpty()) }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = CosmicVoid.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VerifyingAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = message.actionTitle ?: "$channel Draft",
                                style = MaterialTheme.typography.labelMedium,
                                color = VerifyingAmber
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (message.actionStatus == "PENDING_APPROVAL") {
                                OutlinedTextField(
                                    value = draftBody,
                                    onValueChange = { draftBody = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VerifyingAmber,
                                        unfocusedBorderColor = CosmicSurfaceBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onApproveDraft(
                                                message.id,
                                                channel,
                                                message.actionRecipient ?: "Contact",
                                                draftBody
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = CosmicVoid),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Approve", style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = { onCancelDraft(message.id) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel draft", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else {
                                Text(
                                    text = "Status: ${message.actionStatus ?: "COMPLETED"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VerifiedEmerald
                                )
                            }
                        }
                    }
                }

                // Tier 3 Native Bridge Diagnostics Card
                if (message.actionStatus == "REQUIRES_BRIDGE") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = BlockedCrimsonBg.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BlockedCrimson.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Construction, contentDescription = null, tint = VerifyingAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.tier3_warning),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VerifyingAmber
                                )
                            }
                            message.actionPayload?.let { mod ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Module: $mod",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (message.actionType == "CALL") {
                                    Button(
                                        onClick = { onOpenDialer(message.actionRecipient.orEmpty()) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Dialer")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenSystemTab,
                                    border = BorderStroke(1.dp, VerifyingAmber.copy(alpha = 0.6f)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Diagnostics", color = VerifyingAmber)
                                }
                            }
                        }
                    }
                }

                if (isBlocked) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = BlockedCrimson, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Logged in Security Audit Log",
                            style = MaterialTheme.typography.labelSmall,
                            color = BlockedCrimson
                        )
                    }
                }
            }
        }
    }
}
