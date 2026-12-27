package com.villagetoone.veilscope

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Tool(val title: String, val glyph: String, val tint: Long, val tag: String) {
    EMF("EMF Meter", "〜", 0xFF39FF88, "field strength"),
    SPIRIT("Spirit Box", "📻", 0xFF35E0FF, "word sweep"),
    RADAR("Ghost Radar", "◎", 0xFFFF4660, "proximity"),
    EVP("EVP Recorder", "●", 0xFFFFC24B, "voice capture"),
    CAMERA("Night Vision", "👁", 0xFF9B8CFF, "thermal filter"),
    AURA("Aura Cam", "🔮", 0xFF9B5CFF, "biofield effect"),
    SKY("Sky Scanner", "✦", 0xFF35E0FF, "real UFO check")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
private fun App() {
    var tool by remember { mutableStateOf<Tool?>(null) }
    Column(
        Modifier.fillMaxSize().background(Ink.bg).statusBarsPadding().navigationBarsPadding()
    ) {
        TopBar(tool) { tool = null }
        Box(Modifier.weight(1f)) {
            when (tool) {
                null -> Home { tool = it }
                Tool.EMF -> EmfScreen()
                Tool.SPIRIT -> SpiritBoxScreen()
                Tool.RADAR -> RadarScreen()
                Tool.EVP -> EvpScreen()
                Tool.CAMERA -> CameraScreen()
                Tool.AURA -> AuraCamScreen()
                Tool.SKY -> SkyScreen()
            }
        }
    }
}

@Composable
private fun TopBar(tool: Tool?, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (tool != null) {
            Text("‹ back", color = Ink.muted, fontFamily = Mono, fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.weight(1f))
            Text(tool.title.uppercase(), color = Color(tool.tint), fontFamily = Mono, fontSize = 13.sp, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(44.dp))
        } else {
            Column {
                Text("VEILSCOPE", color = Ink.text, fontFamily = Mono, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                Text("ghost · emf · spirit box · ufo", color = Ink.muted, fontFamily = Mono, fontSize = 11.sp, letterSpacing = 1.sp)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Ink.accent))
        }
    }
}

@Composable
private fun Home(onOpen: (Tool) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        val rows = Tool.values().toList().chunked(2)
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { t ->
                    ToolCard(t, Modifier.weight(1f)) { onOpen(t) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.weight(1f))
        // ad placeholder band (wired to AdMob later)
        Box(
            Modifier.fillMaxWidth().height(56.dp)
                .background(Ink.surface, RoundedCornerShape(12.dp))
                .border(1.dp, Ink.line, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Text("advertisement", color = Ink.muted.copy(alpha = 0.5f), fontFamily = Mono, fontSize = 11.sp, letterSpacing = 2.sp) }
        Spacer(Modifier.height(10.dp))
        Text(
            "For entertainment only. Veilscope does not detect real ghosts, spirits or paranormal activity.",
            color = Ink.muted.copy(alpha = 0.7f), fontFamily = Mono, fontSize = 10.sp, textAlign = TextAlign.Center,
            lineHeight = 15.sp, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun ToolCard(t: Tool, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(140.dp)
            .background(Ink.surface, RoundedCornerShape(18.dp))
            .border(1.dp, Ink.line, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(t.glyph, fontSize = 30.sp, color = Color(t.tint))
        Column {
            Text(t.title, color = Ink.text, fontFamily = Mono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(t.tag, color = Ink.muted, fontFamily = Mono, fontSize = 11.sp)
        }
    }
}
