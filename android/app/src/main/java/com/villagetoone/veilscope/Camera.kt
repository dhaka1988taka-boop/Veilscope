package com.villagetoone.veilscope

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

private enum class Mode(val label: String) { THERMAL("Thermal"), NIGHT("Night Vision"), NORMAL("Normal") }

private fun thermalMatrix() = ColorMatrix(floatArrayOf(
    1.6f, 1.2f, 0.3f, 0f, -40f,
    0.5f, 0.9f, 0.2f, 0f, -30f,
    -0.6f, -0.7f, -0.3f, 0f, 190f,
    0f, 0f, 0f, 1f, 0f
))
private fun nightMatrix() = ColorMatrix(floatArrayOf(
    0f, 0f, 0f, 0f, 0f,
    0.4f, 1.3f, 0.2f, 0f, 0f,
    0f, 0f, 0f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f
))

@Composable
fun CameraScreen() {
    val ctx = LocalContext.current
    var hasCam by remember { mutableStateOf(hasCamPerm(ctx)) }
    var mode by remember { mutableStateOf(Mode.THERMAL) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCam = it }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("Thermal / Night Vision · camera filter")
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().weight(1f)
                .background(Ink.surface, RoundedCornerShape(18.dp))
                .border(1.dp, Ink.line, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCam) {
                CameraFeed(mode)
                // scanlines + reticle overlay
                Canvas(Modifier.fillMaxSize()) {
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.Black.copy(alpha = 0.10f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 1.5f)
                        y += 4f
                    }
                    val c = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                    drawCircle(Ink.accent.copy(alpha = 0.6f), 26f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📷", fontSize = 40.sp)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.background(Ink.cyan.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .border(1.dp, Ink.cyan, RoundedCornerShape(12.dp))
                            .clickable { perm.launch(Manifest.permission.CAMERA) }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) { Text("ALLOW CAMERA", color = Ink.cyan, fontFamily = Mono, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Mode.values().forEach { m ->
                val on = m == mode
                Box(
                    Modifier.weight(1f)
                        .background(if (on) Ink.accent.copy(alpha = 0.18f) else Ink.surfaceHi, RoundedCornerShape(12.dp))
                        .border(1.dp, if (on) Ink.accent else Ink.line, RoundedCornerShape(12.dp))
                        .clickable { mode = m }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) { Text(m.label, color = if (on) Ink.accent else Ink.muted, fontFamily = Mono, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(12.dp))
        DisclaimerChip("A styled camera filter — not a real heat camera. Phones have no thermal sensor; this colors the normal view.")
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CameraFeed(mode: Mode) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            val pv = PreviewView(c)
            pv.scaleType = PreviewView.ScaleType.FILL_CENTER
            val future = ProcessCameraProvider.getInstance(c)
            future.addListener({
                runCatching {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                }
            }, ContextCompat.getMainExecutor(c))
            pv
        },
        update = { pv ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val cm = when (mode) {
                    Mode.THERMAL -> thermalMatrix()
                    Mode.NIGHT -> nightMatrix()
                    Mode.NORMAL -> null
                }
                pv.setRenderEffect(
                    cm?.let { RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(it)) }
                )
            }
        }
    )
}

private fun hasCamPerm(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
