package com.villagetoone.veilscope

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AuraColor(val name: String, val color: Color, val meaning: String)

private val AURAS = listOf(
    AuraColor("Violet", Color(0xFF9B5CFF), "intuition, vision, a seeker's mind"),
    AuraColor("Indigo", Color(0xFF5C6CFF), "deep calm and quiet wisdom"),
    AuraColor("Emerald", Color(0xFF39FF88), "healing, growth, a giving heart"),
    AuraColor("Gold", Color(0xFFFFC24B), "warmth, confidence, good fortune"),
    AuraColor("Crimson", Color(0xFFFF4660), "passion, energy, strong will"),
    AuraColor("Cyan", Color(0xFF35E0FF), "clarity, honesty, free spirit"),
    AuraColor("Silver", Color(0xFFD7E0EA), "a sensitive soul, open to the unseen")
)

@Composable
fun AuraCamScreen() {
    val ctx = LocalContext.current
    var hasCam by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var reading by remember { mutableStateOf<AuraColor?>(null) }
    var anomaly by remember { mutableStateOf(false) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCam = it }

    val inf = rememberInfiniteTransition(label = "aura")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "t")
    val breathe by inf.animateFloat(0.85f, 1.12f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("Aura Cam · biofield effect")
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().weight(1f)
                .background(Ink.surface, RoundedCornerShape(18.dp))
                .border(1.dp, Ink.line, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCam) {
                AuraFeed()
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2, size.height * 0.42f)
                    val r = size.minDimension * 0.55f * breathe
                    // layered rotating aura rings
                    for (k in 0 until 3) {
                        val ang = (t + k * 0.33f) * 2 * Math.PI
                        val off = Offset(c.x + (cos(ang) * 40).toFloat(), c.y + (sin(ang) * 40).toFloat())
                        val hue = AURAS[(Random(k).nextInt(AURAS.size))].color
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(hue.copy(alpha = 0.0f), hue.copy(alpha = 0.22f), Color.Transparent),
                                center = off, radius = r
                            ),
                            radius = r, center = off
                        )
                    }
                    if (anomaly) {
                        // faint silhouette in a corner
                        val sx = size.width * 0.82f; val sy = size.height * 0.2f
                        drawCircle(Color.Black.copy(alpha = 0.33f), 22f, Offset(sx, sy))
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.3f),
                            topLeft = Offset(sx - 16f, sy + 18f),
                            size = androidx.compose.ui.geometry.Size(32f, 54f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                        )
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔮", fontSize = 40.sp)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.background(Color(0xFF9B5CFF).copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF9B5CFF), RoundedCornerShape(12.dp))
                            .clickable { perm.launch(Manifest.permission.CAMERA) }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) { Text("ALLOW CAMERA", color = Color(0xFF9B5CFF), fontFamily = Mono, fontWeight = FontWeight.Bold) }
                }
            }
            androidx.compose.animation.AnimatedVisibility(reading != null, modifier = Modifier.align(Alignment.BottomCenter)) {
                reading?.let { a ->
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp)
                            .background(Ink.bg.copy(alpha = 0.82f), RoundedCornerShape(14.dp))
                            .border(1.dp, a.color, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text("${a.name} aura", color = a.color, fontFamily = Mono, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(a.meaning, color = Ink.text, fontFamily = Mono, fontSize = 13.sp)
                        if (anomaly) {
                            Spacer(Modifier.height(6.dp))
                            Text("✦ a faint figure lingers at the edge of the frame…", color = Ink.danger, fontFamily = Mono, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth()
                .background(Color(0xFF9B5CFF).copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .border(1.5.dp, Color(0xFF9B5CFF), RoundedCornerShape(14.dp))
                .clickable(enabled = hasCam) {
                    reading = AURAS[Random.nextInt(AURAS.size)]
                    anomaly = Random.nextFloat() < 0.18f
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) { Text("✦ CAPTURE AURA READING", color = Color(0xFFBFA0FF), fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        Spacer(Modifier.height(12.dp))
        DisclaimerChip("For entertainment. Auras can't be measured by a phone — the colors and readings are a fun effect.")
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AuraFeed() {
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
                    val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA))
                        CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                }
            }, ContextCompat.getMainExecutor(c))
            pv
        }
    )
}
