package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AssistantLanguage
import com.example.core.DefaultEnrollmentPhrases
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceBorder
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.viewmodel.EnrollmentUiState
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun EnrollmentScreen(
    state: EnrollmentUiState,
    language: AssistantLanguage,
    onLanguageChange: (AssistantLanguage) -> Unit,
    onNameChange: (String) -> Unit,
    onRecordPhrase: () -> Unit,
    onComplete: () -> Unit
) {
    val activeStep = minOf(state.currentStep, 2)
    val activePhrase = DefaultEnrollmentPhrases[activeStep]
    val allRecorded = state.capturedEmbeddings.size >= 3
    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_beauty_hero_banner)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Subtle nebula hero backdrop at top
        AsyncImage(
            model = R.drawable.img_beauty_hero_banner,
            contentDescription = stringResource(R.string.cd_hero_banner),
            placeholder = previewHero,
            error = previewHero,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .alpha(0.42f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Lock Badge + Language Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CosmicSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = AuroraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "VOICE LOCK",
                            style = MaterialTheme.typography.labelMedium,
                            color = AuroraCyan
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistantLanguage.entries.forEach { lang ->
                        val selected = lang == language
                        Surface(
                            onClick = { onLanguageChange(lang) },
                            color = if (selected) AuroraCyan.copy(alpha = 0.2f) else CosmicSurface,
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) AuroraCyan else CosmicSurfaceBorder
                            ),
                            modifier = Modifier.testTag("enroll_lang_${lang.code}")
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) AuroraCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Enroll Owner Voice",
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Record 3 short phrases locally so Beauty executes commands exclusively for you. Runs safely offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = state.ownerName,
                onValueChange = onNameChange,
                label = { Text("Your Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AuroraCyan,
                    unfocusedBorderColor = CosmicSurfaceBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = AuroraCyan,
                    unfocusedLabelColor = TextMuted,
                    focusedContainerColor = CosmicSurface.copy(alpha = 0.7f),
                    unfocusedContainerColor = CosmicSurface.copy(alpha = 0.5f)
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Step progress indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (i in 0..2) {
                    val done = i < state.capturedEmbeddings.size
                    val isCurrent = i == activeStep && !allRecorded
                    val barColor by animateColorAsState(
                        when {
                            done -> VerifiedEmerald
                            isCurrent -> AuroraCyan
                            else -> CosmicSurfaceBorder
                        },
                        label = "step_color"
                    )
                    Surface(
                        color = if (done) VerifiedEmerald.copy(alpha = 0.14f) else CosmicSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, barColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = barColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Phrase ${i + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (done) VerifiedEmerald else TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Main phrase prompt & live waveform card
            Surface(
                color = CosmicSurfaceElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(AuroraCyan.copy(alpha = 0.6f), IrisViolet.copy(alpha = 0.45f)))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (allRecorded) "ALL 3 VOICEPRINTS CAPTURED" else "SAY PHRASE ${activeStep + 1} OF 3",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allRecorded) VerifiedEmerald else AuroraCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (allRecorded) {
                            "Beauty has built your local 16-dimension owner voiceprint embedding."
                        } else {
                            "“${activePhrase.textFor(language)}”"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Live Waveform Visualizer
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        val bars = 28
                        val gap = 6f
                        val barW = (size.width - gap * (bars - 1)) / bars
                        val midY = size.height / 2f
                        for (i in 0 until bars) {
                            val shape = abs(sin((i + 1) * 0.45f + state.liveAudioLevel * 6f))
                            val h = if (state.isRecording) {
                                maxOf(8f, size.height * (0.15f + 0.80f * state.liveAudioLevel * shape))
                            } else if (allRecorded) {
                                12f + 16f * shape
                            } else {
                                8f
                            }
                            drawRoundRect(
                                color = when {
                                    allRecorded -> VerifiedEmerald
                                    state.isRecording -> if (i % 2 == 0) AuroraCyan else IrisViolet
                                    else -> CosmicSurfaceBorder
                                },
                                topLeft = Offset(i * (barW + gap), midY - h / 2f),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (state.statusNote.isNotBlank()) {
                        Text(
                            text = state.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (!allRecorded) {
                        Button(
                            onClick = onRecordPhrase,
                            enabled = !state.isRecording,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraCyan,
                                contentColor = CosmicVoid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("record_phrase_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isRecording) "Recording Voiceprint…" else "Record Phrase ${activeStep + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = onComplete,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VerifiedEmerald,
                                contentColor = CosmicVoid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("complete_enrollment_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Activate Beauty Voice Lock",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Local fallback PIN enabled (demo default: 2026) — configurable in System Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
