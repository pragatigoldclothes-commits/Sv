package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AssistantState
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.BlockedCrimson
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifyingAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarDot(val x: Float, val y: Float, val radius: Float, val phase: Float)

@Composable
fun OrbitalAvatarCanvas(
    state: AssistantState,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 196.dp,
    onTap: () -> Unit = {}
) {
    val infinite = rememberInfiniteTransition(label = "orbital_avatar")
    val spinFast by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing)),
        label = "spin_fast"
    )
    val spinSlow by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing)),
        label = "spin_slow"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulse"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "wave_phase"
    )

    val stars = remember {
        List(28) { idx ->
            val angle = idx * 1.97f
            val dist = 0.34f + ((idx * 17) % 100) / 620f
            StarDot(
                x = 0.5f + cos(angle) * dist,
                y = 0.5f + sin(angle) * dist,
                radius = if (idx % 3 == 0) 2.6f else 1.5f,
                phase = idx * 0.6f
            )
        }
    }

    val (primaryGlow, secondaryGlow) = when (state) {
        AssistantState.IDLE -> AuroraCyan to IrisViolet
        AssistantState.LISTENING -> AuroraCyan to VerifiedEmerald
        AssistantState.VERIFYING_OWNER -> VerifyingAmber to AuroraCyan
        AssistantState.THINKING -> IrisViolet to NebulaRose
        AssistantState.SPEAKING -> NebulaRose to AuroraCyan
        AssistantState.EXECUTING -> VerifiedEmerald to AuroraCyan
        AssistantState.BLOCKED -> BlockedCrimson to Color(0xFFFF8A5B)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_beauty_avatar_core)
    } else null

    Box(
        modifier = modifier
            .size(diameter)
            .clip(CircleShape)
            .testTag("orbital_avatar_button")
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        // 60fps orbital ring canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val baseR = minOf(w, h) * 0.42f

            // Ambient radial nebula glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = if (state == AssistantState.IDLE) 0.24f else 0.40f),
                        secondaryGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * 1.18f * pulse
                ),
                center = Offset(cx, cy),
                radius = baseR * 1.18f * pulse
            )

            // Twinkling starfield dots
            stars.forEach { star ->
                val twinkle = 0.3f + 0.7f * ((sin(wavePhase + star.phase) + 1f) * 0.5f)
                drawCircle(
                    color = primaryGlow.copy(alpha = twinkle * 0.65f),
                    radius = star.radius,
                    center = Offset(star.x * w, star.y * h)
                )
            }

            // Outer dashed orbital gyro arc
            rotate(degrees = spinSlow, pivot = Offset(cx, cy)) {
                drawArc(
                    color = secondaryGlow.copy(alpha = 0.65f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR * 1.02f, cy - baseR * 1.02f),
                    size = Size(baseR * 2.04f, baseR * 2.04f),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryGlow.copy(alpha = 0.55f),
                    startAngle = 180f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR * 1.02f, cy - baseR * 1.02f),
                    size = Size(baseR * 2.04f, baseR * 2.04f),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                )
            }

            // Radar sweep during Owner Verification
            if (state == AssistantState.VERIFYING_OWNER) {
                rotate(degrees = spinFast * 2f, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, VerifyingAmber.copy(alpha = 0.65f))
                        ),
                        startAngle = 0f,
                        sweepAngle = 95f,
                        useCenter = true,
                        topLeft = Offset(cx - baseR * 0.94f, cy - baseR * 0.94f),
                        size = Size(baseR * 1.88f, baseR * 1.88f)
                    )
                }
            }

            // Middle luminous segmented ring
            rotate(degrees = if (state == AssistantState.THINKING) spinFast * 1.8f else spinFast, pivot = Offset(cx, cy)) {
                val segCount = 3
                for (i in 0 until segCount) {
                    drawArc(
                        color = if (i % 2 == 0) primaryGlow.copy(alpha = 0.9f) else secondaryGlow.copy(alpha = 0.75f),
                        startAngle = i * 120f,
                        sweepAngle = if (state == AssistantState.BLOCKED) 105f else 78f,
                        useCenter = false,
                        topLeft = Offset(cx - baseR * 0.87f, cy - baseR * 0.87f),
                        size = Size(baseR * 1.74f, baseR * 1.74f),
                        style = Stroke(width = if (state == AssistantState.BLOCKED) 4.5f else 3.2f, cap = StrokeCap.Round)
                    )
                }
            }

            // Audio-reactive radial equalizer spikes
            val spikeCount = 36
            val boost = when (state) {
                AssistantState.LISTENING,
                AssistantState.SPEAKING -> 0.6f + audioLevel * 1.25f
                AssistantState.EXECUTING,
                AssistantState.THINKING -> 0.55f
                AssistantState.BLOCKED -> 0.8f
                else -> 0.22f
            }
            val innerR = baseR * 0.73f
            for (i in 0 until spikeCount) {
                val angle = (i * (360f / spikeCount)) * (PI / 180.0)
                val harmonic = (sin(wavePhase * 2f + i * 0.65f) + 1f) * 0.5f
                val spikeLen = baseR * (0.04f + 0.14f * boost * harmonic)
                val x1 = cx + (cos(angle) * innerR).toFloat()
                val y1 = cy + (sin(angle) * innerR).toFloat()
                val x2 = cx + (cos(angle) * (innerR + spikeLen)).toFloat()
                val y2 = cy + (sin(angle) * (innerR + spikeLen)).toFloat()
                drawLine(
                    color = primaryGlow.copy(alpha = 0.38f + 0.52f * harmonic),
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }

            // Core orbiting nodes
            val nodeCount = if (state == AssistantState.THINKING) 5 else 2
            for (i in 0 until nodeCount) {
                val angleRad = (spinFast * 1.3f + i * (360f / nodeCount)) * (PI / 180.0)
                val nx = cx + (cos(angleRad) * baseR * 0.87f).toFloat()
                val ny = cy + (sin(angleRad) * baseR * 0.87f).toFloat()
                drawCircle(color = CosmicVoid, radius = 6f, center = Offset(nx, ny))
                drawCircle(
                    color = if (i % 2 == 0) primaryGlow else secondaryGlow,
                    radius = 4.2f,
                    center = Offset(nx, ny)
                )
            }
        }

        // Holographic avatar portrait masked softly inside the orbital core
        val coreSize = diameter * 0.56f
        Box(
            modifier = Modifier
                .size(coreSize)
                .clip(CircleShape)
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(listOf(primaryGlow, secondaryGlow)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = R.drawable.img_beauty_avatar_core,
                contentDescription = stringResource(R.string.cd_avatar_core),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (state == AssistantState.BLOCKED) 0.55f else 0.96f)
            )
            if (state == AssistantState.BLOCKED) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = BlockedCrimson.copy(alpha = 0.28f))
                }
            }
        }
    }
}
