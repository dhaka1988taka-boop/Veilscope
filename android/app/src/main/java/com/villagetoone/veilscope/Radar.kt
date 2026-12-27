package com.villagetoone.veilscope

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Blip(val angle: Float, val dist: Float, val label: String, var life: Float)

private val TAGS = listOf("presence", "faint", "moving", "cold spot", "echo", "signal", "watching", "near", "unknown")

@Composable
fun RadarScreen() {
    val blips = remember { mutableStateListOf<Blip>() }
    val sweep = rememberInfiniteTransition(label = "r")
    val angle by sweep.animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "a")

    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1400, 3200))
            if (blips.size < 5) blips.add(
                Blip(Random.nextFloat() * 360f, 0.25f + Random.nextFloat() * 0.7f,
                    TAGS[Random.nextInt(TAGS.size)], 1f)
            )
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(80)
            blips.forEach { it.life -= 0.012f }
            blips.removeAll { it.life <= 0f }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("Ghost Radar · proximity sweep")
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2, size.height / 2)
                val rad = size.minDimension / 2 * 0.92f
                // rings
                for (f in listOf(0.25f, 0.5f, 0.75f, 1f))
                    drawCircle(Ink.line, rad * f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                drawLine(Ink.line, Offset(c.x - rad, c.y), Offset(c.x + rad, c.y), 2f)
                drawLine(Ink.line, Offset(c.x, c.y - rad), Offset(c.x, c.y + rad), 2f)
                // sweep wedge
                rotate(angle, c) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, Ink.accent.copy(alpha = 0.35f)), c
                        ),
                        startAngle = -40f, sweepAngle = 40f, useCenter = true,
                        topLeft = Offset(c.x - rad, c.y - rad),
                        size = androidx.compose.ui.geometry.Size(rad * 2, rad * 2)
                    )
                    drawLine(Ink.accent, c, Offset(c.x + rad, c.y), 3f)
                }
                // blips
                blips.forEach { b ->
                    val a = Math.toRadians(b.angle.toDouble())
                    val p = Offset(c.x + (cos(a) * rad * b.dist).toFloat(), c.y + (sin(a) * rad * b.dist).toFloat())
                    drawCircle(Ink.danger.copy(alpha = b.life), 9f * b.life + 3f, p)
                    drawCircle(Ink.danger.copy(alpha = b.life * 0.3f), 20f, p)
                }
            }
            Text("⟐", color = Ink.accent, fontSize = 20.sp)
        }
        Spacer(Modifier.height(18.dp))
        Panel {
            Eyebrow("detections")
            Spacer(Modifier.height(8.dp))
            if (blips.isEmpty()) Text("scanning…", color = Ink.muted, fontFamily = Mono, fontSize = 14.sp)
            blips.takeLast(4).forEach {
                Text("• ${it.label}  ·  ${(it.dist * 10).toInt()}m", color = Ink.text, fontFamily = Mono, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        DisclaimerChip("For entertainment. The blips and tags are generated at random.")
        Spacer(Modifier.height(16.dp))
    }
}
