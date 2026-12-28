package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AssistantLanguage
import com.example.core.AssistantState
import com.example.core.DashboardTab
import com.example.core.DiagnosticStatus
import com.example.core.DiagnosticTestResult
import com.example.core.ExecutionMode
import com.example.core.OwnerVoiceSettings
import com.example.core.PermissionItem
import com.example.core.VerificationCaller
import com.example.data.FirestoreAuditLog
import com.example.data.FirestoreChatMessage
import com.example.data.FirestoreMemory
import com.example.data.FirestoreTask
import com.example.services.ActionRouter
import com.example.ui.components.OrbitalAvatarCanvas
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.BlockedCrimson
import com.example.ui.theme.BlockedCrimsonBg
import com.example.ui.theme.CosmicAbyss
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
fun DashboardScreen(
    userDisplayName: String,
    userEmail: String?,
    settings: OwnerVoiceSettings,
    assistantState: AssistantState,
    activeTab: DashboardTab,
    audioLevel: Float,
    liveTranscript: String,
    lastVoiceScore: Int?,
    lastVerificationMessage: String?,
    statusBanner: String?,
    messages: List<FirestoreChatMessage>,
    memories: List<FirestoreMemory>,
    tasks: List<FirestoreTask>,
    auditLogs: List<FirestoreAuditLog>,
    permissions: List<PermissionItem>,
    testResults: List<DiagnosticTestResult>,
    isRunningTests: Boolean,
    showPinDialog: Boolean,
    pinError: String?,
    onSelectTab: (DashboardTab) -> Unit,
    onAvatarTap: () -> Unit,
    onMicClick: () -> Unit,
    onBargeIn: () -> Unit,
    onCancelCommand: () -> Unit,
    onSendCommand: (String) -> Unit,
    onToggleMode: () -> Unit,
    onLanguageChange: (AssistantLanguage) -> Unit,
    onSimulatedCallerChange: (VerificationCaller) -> Unit,
    onApproveDraft: (String, String, String, String) -> Unit,
    onCancelDraft: (String) -> Unit,
    onOpenDialer: (String) -> Unit,
    onOpenSystemTimer: (Int, String) -> Unit,
    onAddMemory: (String, String, String, String) -> Unit,
    onUpdateMemory: (FirestoreMemory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onToggleTaskDone: (FirestoreTask) -> Unit,
    onToggleTimer: (FirestoreTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddManualTask: (String, String, String, String) -> Unit,
    onClearLogs: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onOpenPermissionSettings: (PermissionItem) -> Unit,
    onRunDiagnostics: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onPinFallbackToggle: (Boolean) -> Unit,
    onUpdatePin: (String) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onContinuousVoiceToggle: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechVolumeChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onReEnroll: () -> Unit,
    onOpenPinDialog: () -> Unit,
    onDismissPinDialog: () -> Unit,
    onVerifyPin: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onSignOut: () -> Unit
) {
    if (activeTab != DashboardTab.CHAT) {
        BackHandler { onSelectTab(DashboardTab.CHAT) }
    }

    val workingPermCount = remember(permissions) {
        permissions.count { it.status == DiagnosticStatus.WORKING }
    }
    val runningTimer = remember(tasks) {
        tasks.firstOrNull { it.type == "TIMER" && it.running && !it.done }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicVoid)
    ) {
        val isExpanded = maxWidth >= 720.dp

        Scaffold(
            containerColor = CosmicVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = CosmicAbyss,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        DashboardTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                DashboardTab.CHAT -> Icons.Rounded.ChatBubble
                                DashboardTab.MEMORY -> Icons.Rounded.Psychology
                                DashboardTab.TASKS -> Icons.Rounded.TaskAlt
                                DashboardTab.LOGS -> Icons.Rounded.History
                                DashboardTab.SYSTEM -> Icons.Rounded.Tune
                            }
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AuroraCyan,
                                    selectedTextColor = AuroraCyan,
                                    indicatorColor = AuroraCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = CosmicAbyss,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        DashboardTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                DashboardTab.CHAT -> Icons.Rounded.ChatBubble
                                DashboardTab.MEMORY -> Icons.Rounded.Psychology
                                DashboardTab.TASKS -> Icons.Rounded.TaskAlt
                                DashboardTab.LOGS -> Icons.Rounded.History
                                DashboardTab.SYSTEM -> Icons.Rounded.Tune
                            }
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AuroraCyan,
                                    selectedTextColor = AuroraCyan,
                                    indicatorColor = AuroraCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // TOP STATUS BAR
                    DashboardTopBar(
                        settings = settings,
                        workingPermCount = workingPermCount,
                        totalPermCount = permissions.size,
                        onToggleMode = onToggleMode,
                        onLanguageChange = onLanguageChange,
                        onPermsClick = { onSelectTab(DashboardTab.SYSTEM) }
                    )

                    // Optional Status / Security Banner
                    AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                        statusBanner?.let { banner ->
                            val isMismatch = banner.contains("mismatch", true) || banner.contains("Error", true)
                            Surface(
                                color = if (isMismatch) BlockedCrimsonBg else CosmicSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isMismatch) BlockedCrimson else AuroraCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = banner,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isMismatch && settings.pinFallbackEnabled) {
                                        TextButton(onClick = onOpenPinDialog) {
                                            Icon(Icons.Rounded.Key, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("PIN", color = AuroraCyan)
                                        }
                                    }
                                    IconButton(onClick = onDismissBanner) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss banner", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Live Running Timer Strip
                    AnimatedVisibility(visible = runningTimer != null) {
                        runningTimer?.let { timer ->
                            Surface(
                                color = AuroraCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(timer.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                    Text(
                                        text = ActionRouter.formatDuration(timer.remainingSeconds.toInt()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AuroraCyan
                                    )
                                }
                            }
                        }
                    }

                    // Compact Cosmic Orbital Stage (always visible on Chat, ultra-compact elsewhere)
                    if (activeTab == DashboardTab.CHAT) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OrbitalAvatarCanvas(
                                state = assistantState,
                                audioLevel = audioLevel,
                                diameter = 148.dp,
                                onTap = onAvatarTap
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val stateColor = when (assistantState) {
                                    AssistantState.BLOCKED -> BlockedCrimson
                                    AssistantState.VERIFYING_OWNER -> VerifyingAmber
                                    AssistantState.EXECUTING, AssistantState.LISTENING -> VerifiedEmerald
                                    AssistantState.THINKING -> IrisViolet
                                    else -> AuroraCyan
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = assistantState.label.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = stateColor
                                    )
                                    lastVoiceScore?.let { sc ->
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "$sc%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (assistantState == AssistantState.BLOCKED) BlockedCrimson else VerifiedEmerald
                                        )
                                    }
                                }

                                Text(
                                    text = lastVerificationMessage ?: "Owner Voice Lock Armed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                // Owner / Intruder Voice Lock Simulator Toggle
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VerificationCaller.entries.forEach { caller ->
                                        val selected = settings.simulatedCaller == caller
                                        val chipColor = if (caller == VerificationCaller.OWNER) VerifiedEmerald else BlockedCrimson
                                        Surface(
                                            onClick = { onSimulatedCallerChange(caller) },
                                            color = if (selected) chipColor.copy(alpha = 0.2f) else CosmicSurface,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, if (selected) chipColor else CosmicSurfaceBorder),
                                            modifier = Modifier.testTag("caller_${caller.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = if (caller == VerificationCaller.OWNER) "✓ Owner" else "✕ Intruder",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) chipColor else TextMuted,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                // Barge-in & Cancel buttons
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onBargeIn,
                                        border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp).testTag("barge_in_button")
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = stringResource(R.string.cd_barge_in), tint = AuroraCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Barge-in", style = MaterialTheme.typography.labelSmall, color = AuroraCyan)
                                    }
                                    OutlinedButton(
                                        onClick = onCancelCommand,
                                        border = BorderStroke(1.dp, BlockedCrimson.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp).testTag("cancel_command_button")
                                    ) {
                                        Icon(Icons.Rounded.StopCircle, contentDescription = stringResource(R.string.cd_cancel_command), tint = BlockedCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cancel", style = MaterialTheme.typography.labelSmall, color = BlockedCrimson)
                                    }
                                }
                            }
                        }
                    }

                    // Active Tab Body
                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            DashboardTab.CHAT -> ChatPanel(
                                messages = messages,
                                liveTranscript = liveTranscript,
                                assistantState = assistantState,
                                onSendCommand = onSendCommand,
                                onMicClick = onMicClick,
                                onApproveDraft = onApproveDraft,
                                onCancelDraft = onCancelDraft,
                                onOpenDialer = onOpenDialer,
                                onOpenSystemTimer = onOpenSystemTimer,
                                onOpenSystemTab = { onSelectTab(DashboardTab.SYSTEM) }
                            )
                            DashboardTab.MEMORY -> MemoryPanel(
                                memories = memories,
                                onAddMemory = onAddMemory,
                                onUpdateMemory = onUpdateMemory,
                                onDeleteMemory = onDeleteMemory
                            )
                            DashboardTab.TASKS -> TasksPanel(
                                tasks = tasks,
                                onToggleDone = onToggleTaskDone,
                                onToggleTimer = onToggleTimer,
                                onDelete = onDeleteTask,
                                onAddManual = onAddManualTask
                            )
                            DashboardTab.LOGS -> LogsPanel(
                                logs = auditLogs,
                                onClearLogs = onClearLogs
                            )
                            DashboardTab.SYSTEM -> SystemPanel(
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                settings = settings,
                                permissions = permissions,
                                testResults = testResults,
                                isRunningTests = isRunningTests,
                                onRefreshPermissions = onRefreshPermissions,
                                onOpenSettings = onOpenPermissionSettings,
                                onRunTests = onRunDiagnostics,
                                onSensitivityChange = onSensitivityChange,
                                onPinFallbackToggle = onPinFallbackToggle,
                                onUpdatePin = onUpdatePin,
                                onBiometricToggle = onBiometricToggle,
                                onContinuousVoiceToggle = onContinuousVoiceToggle,
                                onSpeechRateChange = onSpeechRateChange,
                                onSpeechVolumeChange = onSpeechVolumeChange,
                                onSpeechPitchChange = onSpeechPitchChange,
                                onTestVoice = onTestVoice,
                                onReEnroll = onReEnroll,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onDismissPinDialog,
            containerColor = CosmicSurfaceElevated,
            title = { Text("Owner PIN Fallback", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Voice verification blocked this command. Enter your backup PIN to authorize once (demo default: 2026).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    pinError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = BlockedCrimson)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onVerifyPin(pinInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid)
                ) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = onDismissPinDialog) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun DashboardTopBar(
    settings: OwnerVoiceSettings,
    workingPermCount: Int,
    totalPermCount: Int,
    onToggleMode: () -> Unit,
    onLanguageChange: (AssistantLanguage) -> Unit,
    onPermsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Brand + Voice Lock Status Pill
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = VerifiedEmerald.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Beauty", style = MaterialTheme.typography.labelMedium, color = VerifiedEmerald)
                }
            }

            // Permissions Health Badge
            Surface(
                onClick = onPermsClick,
                color = CosmicSurface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, CosmicSurfaceBorder),
                modifier = Modifier.testTag("permissions_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = "Permissions health",
                        tint = if (workingPermCount >= 4) VerifiedEmerald else VerifyingAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$workingPermCount/$totalPermCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        // Right controls: Mode Toggle + Language Cycle
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val isAuto = settings.executionMode == ExecutionMode.AUTONOMOUS
            Surface(
                onClick = onToggleMode,
                color = if (isAuto) IrisViolet.copy(alpha = 0.2f) else CosmicSurface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, if (isAuto) IrisViolet else CosmicSurfaceBorder),
                modifier = Modifier.testTag("execution_mode_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isAuto) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                        contentDescription = "Execution mode",
                        tint = if (isAuto) IrisViolet else AuroraCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isAuto) "Auto" else "Confirm",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAuto) IrisViolet else TextPrimary
                    )
                }
            }

            Surface(
                onClick = {
                    val entries = AssistantLanguage.entries
                    val next = entries[(entries.indexOf(settings.language) + 1) % entries.size]
                    onLanguageChange(next)
                },
                color = CosmicSurface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.4f)),
                modifier = Modifier.testTag("language_cycle_button")
            ) {
                Text(
                    text = settings.language.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = AuroraCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
        }
    }
}
