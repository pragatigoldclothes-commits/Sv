package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.data.FirestoreMemory
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VerifiedEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun categoryColor(category: String): Color = when (category.lowercase()) {
    "work" -> IrisViolet
    "prefs", "preference" -> VerifiedEmerald
    "family", "people" -> NebulaRose
    else -> AuroraCyan
}

@Composable
fun MemoryGraphCanvas(
    memories: List<FirestoreMemory>,
    selectedId: String?,
    onSelect: (FirestoreMemory) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val infinite = rememberInfiniteTransition(label = "memory_graph")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "drift"
    )

    val nodes = remember(memories) {
        memories.take(14).mapIndexed { idx, memory ->
            val angle = idx * (2f * PI.toFloat() / maxOf(1, minOf(14, memories.size)))
            val ring = if (idx % 2 == 0) 0.30f else 0.19f
            Triple(memory, 0.5f + cos(angle) * ring, 0.5f + sin(angle) * ring)
        }
    }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(nodes) {
                    detectTapGestures { tap ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val hit = nodes.minByOrNull { (_, nx, ny) ->
                            hypot(nx * w - tap.x, ny * h - tap.y)
                        }
                        if (hit != null && hypot(hit.second * w - tap.x, hit.third * h - tap.y) < 90f) {
                            onSelect(hit.first)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            // Orbital guide rings
            drawCircle(
                color = AuroraCyan.copy(alpha = 0.08f),
                radius = minOf(w, h) * 0.22f,
                center = center,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = IrisViolet.copy(alpha = 0.08f),
                radius = minOf(w, h) * 0.36f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Compute drifting node positions
            val positions = nodes.mapIndexed { idx, (memory, bx, by) ->
                val dx = sin(drift + idx * 1.1f) * 8f
                val dy = cos(drift + idx * 0.9f) * 7f
                memory to Offset(bx * w + dx, by * h + dy)
            }

            // Edges from center hub & shared categories/tags
            positions.forEach { (memory, pos) ->
                drawLine(
                    color = categoryColor(memory.category).copy(alpha = 0.18f),
                    start = center,
                    end = pos,
                    strokeWidth = 1.4f
                )
            }
            for (i in positions.indices) {
                for (j in i + 1 until positions.size) {
                    val (a, pa) = positions[i]
                    val (b, pb) = positions[j]
                    val sameCat = a.category.equals(b.category, true)
                    if (sameCat) {
                        drawLine(
                            color = categoryColor(a.category).copy(alpha = 0.28f),
                            start = pa,
                            end = pb,
                            strokeWidth = 1.5f
                        )
                    }
                }
            }

            // Center Beauty Hub
            drawCircle(color = AuroraCyan.copy(alpha = 0.25f), radius = 30f, center = center)
            drawCircle(color = AuroraCyan, radius = 12f, center = center)

            // Draw memory nodes + crisp labels
            positions.forEach { (memory, pos) ->
                val color = categoryColor(memory.category)
                val isSelected = memory.id == selectedId
                val nodeR = if (isSelected) 22f else 15f
                drawCircle(color = color.copy(alpha = 0.22f), radius = nodeR + 10f, center = pos)
                drawCircle(color = color, radius = nodeR, center = pos)
                val shortLabel = memory.title.take(14)
                val textLayout = textMeasurer.measure(
                    text = shortLabel,
                    style = TextStyle(color = TextPrimary, fontSize = 10.sp)
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(pos.x - textLayout.size.width / 2f, pos.y + nodeR + 8f)
                )
            }
        }
    }
}
