package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.core.DiagnosticStatus
import com.example.core.DiagnosticTestResult
import com.example.core.OwnerVoiceSettings
import com.example.core.PermissionItem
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
fun SystemPanel(
    userDisplayName: String,
    userEmail: String?,
    settings: OwnerVoiceSettings,
    permissions: List<PermissionItem>,
    testResults: List<DiagnosticTestResult>,
    isRunningTests: Boolean,
    onRefreshPermissions: () -> Unit,
    onOpenSettings: (PermissionItem) -> Unit,
    onRunTests: () -> Unit,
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
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showChangePinDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cloud Account Card
        item {
            Surface(
                color = CosmicSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userDisplayName.ifBlank { "Google Account" }, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            userEmail ?: "Cloud Firestore Sync Active",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, BlockedCrimson.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = BlockedCrimson, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sign Out", color = BlockedCrimson, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        // Diagnostics Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Permissions & Diagnostics", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                TextButton(onClick = onRefreshPermissions) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", color = AuroraCyan)
                }
            }
        }

        // Permissions checklist
        items(permissions, key = { it.id }) { item ->
            val badgeColor = when (item.status) {
                DiagnosticStatus.WORKING -> VerifiedEmerald
                DiagnosticStatus.NEEDS_SETUP -> VerifyingAmber
                DiagnosticStatus.OS_RESTRICTED -> BlockedCrimson
            }
            Surface(
                color = CosmicSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CosmicSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = badgeColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = item.status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (item.isRuntimePermission && item.status != DiagnosticStatus.WORKING && item.permissionName != null) {
                        Button(
                            onClick = { permissionLauncher.launch(item.permissionName) },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Grant", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onOpenSettings(item) },
                            border = BorderStroke(1.dp, CosmicSurfaceBorder),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Open settings", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Capability test runner
        item {
            Button(
                onClick = onRunTests,
                enabled = !isRunningTests,
                colors = ButtonDefaults.buttonColors(containerColor = IrisViolet, contentColor = CosmicVoid),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("run_diagnostics_button")
            ) {
                if (isRunningTests) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CosmicVoid, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Running Live Capability Tests…")
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run All Capability Tests")
                }
            }
        }

        items(testResults, key = { it.id }) { res ->
            val color = when (res.status) {
                DiagnosticStatus.WORKING -> VerifiedEmerald
                DiagnosticStatus.NEEDS_SETUP -> VerifyingAmber
                DiagnosticStatus.OS_RESTRICTED -> BlockedCrimson
            }
            Surface(
                color = CosmicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${res.name} (${res.tier})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(res.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(res.status.label, style = MaterialTheme.typography.labelSmall, color = color)
                        Text("${res.latencyMs}ms", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
        }

        // Settings Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Voice Lock & Assistant Settings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        item {
            Surface(
                color = CosmicSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CosmicSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Sensitivity slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Match Sensitivity", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "${(settings.sensitivityThreshold * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = AuroraCyan
                            )
                        }
                        Slider(
                            value = settings.sensitivityThreshold,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.50f..0.95f,
                            colors = SliderDefaults.colors(
                                thumbColor = AuroraCyan,
                                activeTrackColor = AuroraCyan,
                                inactiveTrackColor = CosmicSurfaceBorder
                            ),
                            modifier = Modifier.testTag("sensitivity_slider")
                        )
                        Text(
                            "Higher threshold makes Voice Lock stricter against mismatches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    HorizontalDivider(color = CosmicSurfaceBorder)

                    // Voice Style & Volume Controls
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Beauty Voice Output", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onTestVoice,
                                border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("test_voice_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Test voice", tint = AuroraCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test Voice", color = AuroraCyan, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        // Speed slider
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Voice Speed", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = "${"%.2f".format(settings.speechRate)}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuroraCyan
                                )
                            }
                            Slider(
                                value = settings.speechRate,
                                onValueChange = onSpeechRateChange,
                                valueRange = 0.85f..1.75f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AuroraCyan,
                                    activeTrackColor = AuroraCyan,
                                    inactiveTrackColor = CosmicSurfaceBorder
                                ),
                                modifier = Modifier.testTag("voice_speed_slider")
                            )
                        }

                        // Volume slider
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Voice Volume", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = "${(settings.speechVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuroraCyan
                                )
                            }
                            Slider(
                                value = settings.speechVolume,
                                onValueChange = onSpeechVolumeChange,
                                valueRange = 0.40f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AuroraCyan,
                                    activeTrackColor = AuroraCyan,
                                    inactiveTrackColor = CosmicSurfaceBorder
                                ),
                                modifier = Modifier.testTag("voice_volume_slider")
                            )
                        }

                        // Pitch slider
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Voice Tone / Pitch", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = "${"%.2f".format(settings.speechPitch)}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuroraCyan
                                )
                            }
                            Slider(
                                value = settings.speechPitch,
                                onValueChange = onSpeechPitchChange,
                                valueRange = 0.90f..1.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AuroraCyan,
                                    activeTrackColor = AuroraCyan,
                                    inactiveTrackColor = CosmicSurfaceBorder
                                ),
                                modifier = Modifier.testTag("voice_pitch_slider")
                            )
                        }
                    }

                    HorizontalDivider(color = CosmicSurfaceBorder)

                    // Continuous session toggle
                    SettingToggleRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "Continuous Voice Session",
                        subtitle = "Automatically resume listening after Beauty finishes speaking",
                        checked = settings.continuousVoiceEnabled,
                        onCheckedChange = onContinuousVoiceToggle
                    )

                    // Manual PIN fallback toggle
                    SettingToggleRow(
                        icon = Icons.Rounded.Key,
                        title = "Manual PIN Fallback",
                        subtitle = "Allow unlocking blocked commands with backup PIN",
                        checked = settings.pinFallbackEnabled,
                        onCheckedChange = onPinFallbackToggle
                    )

                    // Biometric fallback toggle
                    SettingToggleRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric Fallback",
                        subtitle = "Enable Android biometric prompt fallback when configured",
                        checked = settings.biometricFallbackEnabled,
                        onCheckedChange = onBiometricToggle
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showChangePinDialog = true },
                            border = BorderStroke(1.dp, CosmicSurfaceBorder),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Change PIN", color = TextPrimary)
                        }
                        Button(
                            onClick = onReEnroll,
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("re_enroll_voice_button")
                        ) {
                            Text("Re-enroll Voice")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showChangePinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = CosmicSurfaceElevated,
            title = { Text("Update Fallback PIN", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("4–6 digit PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPin.length >= 4) {
                            onUpdatePin(newPin)
                            showChangePinDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = CosmicVoid)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CosmicVoid,
                checkedTrackColor = AuroraCyan,
                uncheckedTrackColor = CosmicSurface
            )
        )
    }
}
