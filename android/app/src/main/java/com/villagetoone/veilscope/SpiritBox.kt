package com.villagetoone.veilscope

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

private val WORDS = listOf(
    "cold", "behind", "leave", "seven", "listen", "here", "mother", "run", "wait", "door",
    "yes", "no", "help", "water", "name", "child", "find", "stay", "old", "night",
    "fire", "below", "window", "sorry", "lost", "near", "follow", "danger", "light", "home",
    "open", "quiet", "hungry", "angry", "friend", "trapped", "hide", "whisper", "shadow", "come",
    "attic", "basement", "mirror", "grave", "nine", "three", "hello", "goodbye", "forever", "awake"
)

@Composable
fun SpiritBoxScreen() {
    val ctx = LocalContext.current
    var scanning by remember { mutableStateOf(false) }
    var freq by remember { mutableStateOf(88.1f) }
    var word by remember { mutableStateOf("") }
    var speak by remember { mutableStateOf(true) }

    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) engine?.language = Locale.US
        }
        engine
    }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    LaunchedEffect(scanning) {
        while (scanning) {
            // sweep the dial
            repeat(Random.nextInt(8, 18)) {
                freq += Random.nextInt(-4, 5) * 0.1f
                if (freq < 88f) freq = 108f
                if (freq > 108f) freq = 88f
                delay(60)
            }
            // surface a fragment
            if (Random.nextFloat() < 0.75f) {
                val w = WORDS[Random.nextInt(WORDS.size)]
                word = w
                if (speak) tts.speak(w, TextToSpeech.QUEUE_FLUSH, null, "sb")
                delay(Random.nextLong(700, 1500))
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "sb")
    val pulse by inf.animateFloat(0.6f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "p")

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("Spirit Box · frequency sweep")
        Spacer(Modifier.height(22.dp))
        Panel {
            Text(
                String.format(Locale.US, "%.1f MHz", freq),
                color = if (scanning) Ink.cyan else Ink.muted,
                fontFamily = Mono, fontSize = 24.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                AnimatedVisibility(word.isNotEmpty() && scanning) {
                    Text(
                        word.uppercase(),
                        color = Ink.accent, fontFamily = Mono, fontSize = 46.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(pulse)
                    )
                }
                if (!scanning) Text(
                    "— idle —", color = Ink.muted, fontFamily = Mono, fontSize = 18.sp
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier.size(120.dp)
                .background(if (scanning) Ink.danger.copy(alpha = 0.18f) else Ink.surfaceHi, CircleShape)
                .border(2.dp, if (scanning) Ink.danger else Ink.accent, CircleShape)
                .clickable { scanning = !scanning },
            contentAlignment = Alignment.Center
        ) {
            Text(if (scanning) "STOP" else "SCAN", color = if (scanning) Ink.danger else Ink.accent, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { speak = !speak }) {
            Text(if (speak) "🔊 voice on" else "🔇 voice off", color = Ink.muted, fontFamily = Mono, fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        DisclaimerChip("For entertainment. Words are chosen at random from a word list — this is not real communication.")
        Spacer(Modifier.height(16.dp))
    }
}
