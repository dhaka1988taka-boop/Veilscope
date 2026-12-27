package com.villagetoone.veilscope

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Reads the real magnetometer (µT). Near metal/magnets it genuinely moves — framed as entertainment. */
@Composable
fun rememberMagnetometer(): State<Float> {
    val ctx = LocalContext.current
    val value = remember { mutableStateOf(0f) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val m = hypot(hypot(e.values[0], e.values[1]), e.values[2])
                value.value = m
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    return value
}

private fun vibrate(ctx: Context, ms: Long) {
    val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    else @Suppress("DEPRECATION") v.vibrate(ms)
}

@Composable
fun EmfScreen() {
    val ctx = LocalContext.current
    val raw by rememberMagnetometer()
    // baseline calibration: track a slow min so a spike reads as "activity"
    var baseline by remember { mutableStateOf(45f) }
    LaunchedEffect(raw) { baseline = min(baseline * 0.995f + raw * 0.005f, raw.coerceAtLeast(20f)) }
    val delta = max(0f, raw - baseline)
    // 0..5 "EMF level"
    val level = min(5f, delta / 12f)
    val anim by animateFloatAsState(level, tween(220), label = "lvl")
    val col by animateColorAsState(
        when {
            anim > 3.6f -> Ink.danger
            anim > 2f -> Ink.amber
            anim > 0.7f -> Ink.accent
            else -> Ink.accentDim
        }, tween(220), label = "col"
    )
    LaunchedEffect(anim > 3.6f) { if (anim > 3.6f) vibrate(ctx, 120) }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("EMF Meter · milligauss sim")
        Spacer(Modifier.height(18.dp))
        Panel {
            Text(
                String.format("%.1f", anim),
                color = col, fontFamily = Mono, fontSize = 92.sp, fontWeight = FontWeight.Bold
            )
            Text("EMF LEVEL  (0–5)", color = Ink.muted, fontFamily = Mono, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(18.dp))
            Canvas(Modifier.fillMaxWidth().height(26.dp)) {
                val gap = 6.dp.toPx()
                val bw = (size.width - gap * 4) / 5f
                for (i in 0 until 5) {
                    val on = anim >= i + 0.5f
                    drawRoundRect(
                        color = if (on) col else Ink.surfaceHi,
                        topLeft = Offset(i * (bw + gap), 0f),
                        size = androidx.compose.ui.geometry.Size(bw, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("raw ${raw.toInt()} µT", color = Ink.muted, fontFamily = Mono, fontSize = 12.sp)
                Text("base ${baseline.toInt()} µT", color = Ink.muted, fontFamily = Mono, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        // sweep history line
        Panel {
            Eyebrow("live field")
            Spacer(Modifier.height(10.dp))
            FieldGraph(anim)
        }
        Spacer(Modifier.weight(1f))
        DisclaimerChip("For entertainment. Uses the phone's magnetometer — it reacts to metal and magnets, not spirits.")
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FieldGraph(level: Float) {
    val history = remember { mutableStateListOf<Float>() }
    LaunchedEffect(level) {
        history.add(level)
        if (history.size > 60) history.removeAt(0)
    }
    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
        if (history.size < 2) return@Canvas
        val stepX = size.width / 59f
        val pts = history.mapIndexed { i, v ->
            Offset(i * stepX, size.height - (v / 5f) * size.height)
        }
        for (i in 0 until pts.size - 1) {
            drawLine(Ink.accent, pts[i], pts[i + 1], strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
}
