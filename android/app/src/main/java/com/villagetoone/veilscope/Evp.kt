package com.villagetoone.veilscope

import android.Manifest
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun EvpScreen() {
    val ctx = LocalContext.current
    val dir = remember { File(ctx.filesDir, "evp").apply { mkdirs() } }
    var files by remember { mutableStateOf(listFiles(dir)) }
    var recording by remember { mutableStateOf(false) }
    var hasMic by remember { mutableStateOf(false) }
    val recorder = remember { mutableStateOf<MediaRecorder?>(null) }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }
    var current by remember { mutableStateOf<String?>(null) }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasMic = it }

    fun startRec() {
        val f = File(dir, "EVP_${SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date())}.m4a")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setOutputFile(f.absolutePath)
        r.prepare(); r.start()
        recorder.value = r; recording = true; current = f.name
    }
    fun stopRec() {
        runCatching { recorder.value?.stop(); recorder.value?.release() }
        recorder.value = null; recording = false; files = listFiles(dir)
    }
    fun play(name: String) {
        runCatching { player.value?.stop(); player.value?.release() }
        val p = MediaPlayer()
        p.setDataSource(File(dir, name).absolutePath); p.prepare(); p.start()
        player.value = p; current = name
    }
    DisposableEffect(Unit) { onDispose { runCatching { recorder.value?.release(); player.value?.release() } } }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("EVP Recorder · catch a voice")
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(130.dp)
                .background(if (recording) Ink.danger.copy(alpha = 0.2f) else Ink.surfaceHi, CircleShape)
                .border(2.dp, if (recording) Ink.danger else Ink.accent, CircleShape)
                .clickable {
                    if (recording) stopRec()
                    else if (hasMic) startRec()
                    else perm.launch(Manifest.permission.RECORD_AUDIO)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(if (recording) "◼ STOP" else "● REC", color = if (recording) Ink.danger else Ink.accent, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Spacer(Modifier.height(8.dp))
        if (!hasMic) Text("tap to allow microphone", color = Ink.muted, fontFamily = Mono, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Panel(Modifier.weight(1f)) {
            Eyebrow("sessions")
            Spacer(Modifier.height(8.dp))
            if (files.isEmpty()) Text("no recordings yet — record, then listen back closely.", color = Ink.muted, fontFamily = Mono, fontSize = 13.sp)
            LazyColumn {
                items(files) { name ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { play(name) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (current == name) "▶" else "▷", color = Ink.accent, fontFamily = Mono, fontSize = 16.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(name.removeSuffix(".m4a"), color = Ink.text, fontFamily = Mono, fontSize = 14.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        DisclaimerChip("A real microphone recorder. Any 'voices' you hear are ordinary audio — interpret for fun.")
        Spacer(Modifier.height(16.dp))
    }
}

private fun listFiles(dir: File): List<String> =
    dir.listFiles()?.filter { it.extension == "m4a" }?.sortedDescending()?.map { it.name } ?: emptyList()
