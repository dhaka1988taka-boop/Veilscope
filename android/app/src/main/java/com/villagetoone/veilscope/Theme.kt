package com.villagetoone.veilscope

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Ink {
    val bg = Color(0xFF05060A)
    val surface = Color(0xFF0C0F16)
    val surfaceHi = Color(0xFF151A26)
    val line = Color(0xFF232B3A)
    val accent = Color(0xFF39FF88)      // spectral green
    val accentDim = Color(0xFF1C7D4C)
    val cyan = Color(0xFF35E0FF)
    val danger = Color(0xFFFF4660)
    val amber = Color(0xFFFFC24B)
    val text = Color(0xFFE6F0EA)
    val muted = Color(0xFF7C8A82)
}

val Mono = FontFamily.Monospace

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Ink.surface, RoundedCornerShape(18.dp))
            .border(1.dp, Ink.line, RoundedCornerShape(18.dp))
            .padding(18.dp),
        content = content
    )
}

@Composable
fun Eyebrow(text: String, color: Color = Ink.muted) {
    Text(
        text.uppercase(),
        color = color,
        fontFamily = Mono,
        fontSize = 11.sp,
        letterSpacing = 3.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
fun DisclaimerChip(text: String) {
    Text(
        text,
        color = Ink.muted,
        fontFamily = Mono,
        fontSize = 10.sp,
        letterSpacing = 0.5.sp,
        modifier = Modifier
            .background(Ink.surfaceHi, RoundedCornerShape(8.dp))
            .border(1.dp, Ink.line, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

val fogBrush = Brush.verticalGradient(listOf(Color(0xFF0A1420), Ink.bg))
