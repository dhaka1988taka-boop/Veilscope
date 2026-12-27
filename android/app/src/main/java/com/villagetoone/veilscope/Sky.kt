package com.villagetoone.veilscope

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*

private data class Plane(val call: String, val country: String, val altM: Double, val headingDeg: Double, val km: Double)
private data class SkyResult(val issKm: Double?, val issVisibleHint: Boolean, val planes: List<Plane>, val error: String?)

@Composable
fun SkyScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SkyResult?>(null) }
    var hasLoc by remember { mutableStateOf(hasLocationPerm(ctx)) }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasLoc = it }

    fun scan() {
        loading = true
        scope.launch {
            val r = withContext(Dispatchers.IO) { runScan(ctx) }
            result = r; loading = false
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Eyebrow("Sky Scanner · real data")
        Spacer(Modifier.height(6.dp))
        Text(
            "Point at a light in the sky — find out if it's a plane, a satellite, or the ISS.",
            color = Ink.muted, fontFamily = Mono, fontSize = 12.sp, lineHeight = 17.sp
        )
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth()
                .background(if (loading) Ink.surfaceHi else Ink.cyan.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .border(1.5.dp, Ink.cyan, RoundedCornerShape(14.dp))
                .clickable(enabled = !loading) {
                    if (hasLoc) scan() else perm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (loading) "SCANNING…" else if (hasLoc) "SCAN THE SKY" else "ALLOW LOCATION & SCAN",
                color = Ink.cyan, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 16.sp
            )
        }
        Spacer(Modifier.height(18.dp))

        result?.let { r ->
            if (r.error != null) {
                Panel { Text(r.error, color = Ink.amber, fontFamily = Mono, fontSize = 13.sp, lineHeight = 18.sp) }
                Spacer(Modifier.height(14.dp))
            }
            Panel {
                Eyebrow("International Space Station", Ink.cyan)
                Spacer(Modifier.height(8.dp))
                if (r.issKm != null) {
                    Text("${r.issKm.toInt()} km away", color = Ink.text, fontFamily = Mono, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (r.issVisibleHint) "Close to overhead — if it's dark, look up!" else "Below the horizon right now.",
                        color = if (r.issVisibleHint) Ink.accent else Ink.muted, fontFamily = Mono, fontSize = 13.sp
                    )
                } else Text("ISS position unavailable", color = Ink.muted, fontFamily = Mono, fontSize = 13.sp)
            }
            Spacer(Modifier.height(14.dp))
            Panel {
                Eyebrow("Aircraft overhead", Ink.cyan)
                Spacer(Modifier.height(8.dp))
                if (r.planes.isEmpty()) Text("No aircraft detected nearby. A light that isn't a plane or the ISS is worth a second look. 👀", color = Ink.muted, fontFamily = Mono, fontSize = 13.sp, lineHeight = 18.sp)
                r.planes.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(p.call.ifBlank { "unknown" }, color = Ink.text, fontFamily = Mono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(p.country, color = Ink.muted, fontFamily = Mono, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${p.km.toInt()} km", color = Ink.accent, fontFamily = Mono, fontSize = 14.sp)
                            Text("${(p.altM / 1000).round1()} km up · ${compass(p.headingDeg)}", color = Ink.muted, fontFamily = Mono, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        DisclaimerChip("Live data: ISS from wheretheiss.at, aircraft from the OpenSky Network. Real positions, not simulated.")
        Spacer(Modifier.height(16.dp))
    }
}

private fun Double.round1() = (this * 10).roundToInt() / 10.0
private fun compass(deg: Double): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    return dirs[(((deg % 360) + 360) % 360 / 45).roundToInt() % 8]
}

private fun hasLocationPerm(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun lastLocation(ctx: Context): Location? {
    if (!hasLocationPerm(ctx)) return null
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return runCatching {
        listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { if (lm.isProviderEnabled(it)) lm.getLastKnownLocation(it) else null }
            .maxByOrNull { it.time }
    }.getOrNull()
}

private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

private fun httpGet(urlStr: String): String? = runCatching {
    val c = (URL(urlStr).openConnection() as HttpURLConnection)
    c.connectTimeout = 8000; c.readTimeout = 8000
    c.setRequestProperty("User-Agent", "Veilscope/0.1")
    if (c.responseCode != 200) { c.disconnect(); return null }
    val s = c.inputStream.bufferedReader().readText(); c.disconnect(); s
}.getOrNull()

private fun runScan(ctx: Context): SkyResult {
    val loc = lastLocation(ctx)
        ?: return SkyResult(null, false, emptyList(), "Couldn't get your location yet. Turn on Location, step near a window, and scan again.")
    val lat = loc.latitude; val lon = loc.longitude

    // ISS (keyless, reliable)
    var issKm: Double? = null; var issHint = false
    httpGet("https://api.wheretheiss.at/v1/satellites/25544")?.let {
        runCatching {
            val o = JSONObject(it)
            issKm = haversine(lat, lon, o.getDouble("latitude"), o.getDouble("longitude"))
            issHint = (issKm ?: 9999.0) < 1200
        }
    }

    // Aircraft via OpenSky (anonymous; may be rate-limited)
    val planes = mutableListOf<Plane>()
    var err: String? = null
    val d = 0.6
    val url = "https://opensky-network.org/api/states/all?lamin=${lat - d}&lomin=${lon - d}&lamax=${lat + d}&lomax=${lon + d}"
    val body = httpGet(url)
    if (body == null) err = "Aircraft data is busy right now (the free sky service limits requests). The ISS reading above is still live — try aircraft again in a minute."
    else runCatching {
        val states = JSONObject(body).optJSONArray("states") ?: JSONArray()
        for (i in 0 until states.length()) {
            val s = states.getJSONArray(i)
            val plat = s.optDouble(6, Double.NaN); if (plat.isNaN()) continue
            val plon = s.optDouble(5, Double.NaN); if (plon.isNaN()) continue
            val call = s.optString(1, "").trim()
            val country = s.optString(2, "")
            var alt = s.optDouble(7, Double.NaN); if (alt.isNaN()) alt = s.optDouble(13, 0.0)
            val track = s.optDouble(10, 0.0)
            planes.add(Plane(call, country, alt, track, haversine(lat, lon, plat, plon)))
        }
    }
    planes.sortBy { it.km }
    return SkyResult(issKm, issHint, planes.take(6), err)
}
