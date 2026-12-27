package org.trailcompanion.at

import android.content.Context
import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import android.net.ConnectivityManager
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import androidx.compose.ui.platform.LocalView
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * The offline map is one file, downloaded once on first run and kept in app storage.
 * Its exact size and fingerprint are known in advance, so a partial or damaged download is never used.
 */
object MapFile {
    const val SIZE = 153_029_613L
    const val SIZE_TEXT = "146 MB"
    private const val SHA256 = "4043bdf0142bdbc0e147143c9a03091bc27457b13f267ae609eeee63ca372fb0"
    private const val NAME = "at.pmtiles"

    var ready by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var progress by mutableFloatStateOf(0f); private set
    var error by mutableStateOf<String?>(null); private set

    fun file(ctx: Context) = File(ctx.filesDir, NAME)
    private fun part(ctx: Context) = File(ctx.filesDir, "$NAME.part")

    fun check(ctx: Context) {
        ready = file(ctx).length() == SIZE
        if (!ready && !busy) progress = part(ctx).length().toFloat() / SIZE
    }

    fun metered(ctx: Context) = ctx.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered

    /** Starts or continues the download. Safe to call again after a failure: it picks up where it stopped. */
    fun download(ctx: Context) {
        if (busy || ready) return
        val app = ctx.applicationContext
        busy = true; error = null
        thread {
            val err = try { fetch(app); null }
                catch (e: Problem) { e.message }
                catch (e: Exception) { "The download stopped. Check the connection and continue: it picks up where it left off." }
            Handler(Looper.getMainLooper()).post { busy = false; error = err; check(app) }
        }
    }

    private class Problem(msg: String) : IOException(msg)

    private fun fetch(ctx: Context) {
        val part = part(ctx)
        if (part.length() > SIZE) part.delete()
        var have = part.length()
        if (StatFs(ctx.filesDir.path).availableBytes < SIZE - have + 20_000_000L) throw Problem("Not enough free storage. The map needs about 150 MB.")
        if (have < SIZE) {
            val c = URL(BuildConfig.MAP_URL).openConnection() as HttpURLConnection
            c.connectTimeout = 20000; c.readTimeout = 30000
            c.setRequestProperty("User-Agent", "ATTrailCompanion/${BuildConfig.VERSION_NAME} (Android hiking app)")
            c.setRequestProperty("Accept-Encoding", "identity")
            if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
            try {
                val code = c.responseCode
                if (code != 200 && code != 206) throw Problem("The map server answered $code. Try again later.")
                if (code == 200) have = 0   // the server sent the whole file again
                c.inputStream.use { input ->
                    FileOutputStream(part, code == 206).use { out ->
                        val buf = ByteArray(1 shl 16)
                        while (true) {
                            val n = input.read(buf); if (n < 0) break
                            out.write(buf, 0, n); have += n; progress = have.toFloat() / SIZE
                        }
                    }
                }
            } finally { c.disconnect() }
        }
        if (part.length() < SIZE) throw IOException("short")
        val md = MessageDigest.getInstance("SHA-256")
        part.inputStream().use { input -> val buf = ByteArray(1 shl 16); while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        if (part.length() != SIZE || md.digest().joinToString("") { "%02x".format(it) } != SHA256) {
            part.delete(); progress = 0f
            throw Problem("The downloaded map was damaged and has been removed. Download it again.")
        }
        if (!part.renameTo(file(ctx))) throw Problem("The map could not be saved. Free some storage and try again.")
    }
}

/** The one-time "download the offline map" step, shown on the Weather page and the Map tab until it is done. */
@Composable
fun MapPrompt() {
    val ctx = LocalContext.current
    val c = LocalLook.current
    val view = LocalView.current
    DisposableEffect(MapFile.busy) { view.keepScreenOn = MapFile.busy; onDispose { view.keepScreenOn = false } }
    Panel {
        Label("Offline map")
        if (MapFile.busy) {
            Text("Downloading the trail map\u2026", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 2.dp))
            LinearProgressIndicator(progress = { MapFile.progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
            Small("${(MapFile.progress * 146).toInt()} of ${MapFile.SIZE_TEXT}. Keep the app open until it finishes.")
        } else {
            val started = MapFile.progress > 0.001f
            Text(if (started) "Map download paused" else "Download the trail map", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 2.dp))
            Small("One download (${MapFile.SIZE_TEXT}) puts the whole trail on this phone, so the map works with no signal. Do it before leaving town." +
                (if (started) " ${(MapFile.progress * 100).toInt()}% is already saved." else ""))
            MapFile.error?.let { Text(it, color = c.warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp)) }
            val metered = MapFile.metered(ctx)
            if (metered) Text("This phone is on mobile data, not Wi-Fi. The download will use ${MapFile.SIZE_TEXT} of your data.", color = c.warn, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            Box(Modifier.padding(top = 10.dp)) {
                PillButton(when { started -> "Continue download"; metered -> "Download on mobile data"; else -> "Download map" }) { MapFile.download(ctx) }
            }
        }
    }
}

private fun stopsGeoJson(): String {
    val fs = JSONArray()
    for (s in Trail.stops) {
        fs.put(JSONObject().put("type", "Feature")
            .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(s.lon).put(s.lat)))
            .put("properties", JSONObject().put("n", s.name).put("t", s.type).put("c", StopKind.color(s.type)).put("mi", s.mile)
                .put("rank", if (s.type == "water") 2 else 1)))
    }
    return JSONObject().put("type", "FeatureCollection").put("features", fs).toString()
}

private fun pointJson(lat: Double, lon: Double) = "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":[$lon,$lat]}}"
private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"

@Composable
fun MapScreen(state: AppState, openSettings: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TrailHeader("Map", tall = false) { Gear(openSettings) }
        Box(Modifier.weight(1f)) { MapBody(state) }
    }
}

@Composable
private fun MapButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalLook.current
    Surface(Modifier.size(48.dp), shape = CircleShape, color = c.card, contentColor = c.ink, shadowElevation = 4.dp) {
        Box(Modifier.clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun MapBody(state: AppState) {
    val ctx = LocalContext.current
    if (!MapFile.ready) {
        Column(Modifier.fillMaxSize().padding(vertical = 12.dp), verticalArrangement = Arrangement.Center) { MapPrompt() }
        return
    }

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Stop?>(null) }
    val mapView = remember { MapLibre.getInstance(ctx.applicationContext); MapView(ctx).apply { onCreate(null) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)   // replays ON_START and ON_RESUME for a screen that is already showing
        onDispose { lifecycle.removeObserver(obs); mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = {
            mapView.getMapAsync { m ->
                val json = ctx.assets.open("style.json").use { it.readBytes().decodeToString() }
                    .replace("__PMTILES_URL__", "pmtiles://file://" + MapFile.file(ctx).absolutePath)
                m.setMinZoomPreference(4.0); m.setMaxZoomPreference(17.5)
                m.uiSettings.isRotateGesturesEnabled = false
                m.uiSettings.isTiltGesturesEnabled = false
                val start = state.focus?.let { LatLng(it.lat, it.lon) } ?: state.pos?.let { LatLng(it.lat, it.lon) } ?: LatLng(Weather.SPRINGER_LAT, Weather.SPRINGER_LON)
                m.cameraPosition = CameraPosition.Builder().target(start).zoom(if (state.focus != null) 14.5 else 12.5).build()
                m.setStyle(Style.Builder().fromJson(json)) { style ->
                    style.addSource(GeoJsonSource("trail", Trail.trailGeoJson()))
                    style.addLayer(LineLayer("trail-case", "trail").withProperties(
                        PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(6f), PropertyFactory.lineOpacity(0.85f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
                    style.addLayer(LineLayer("trail-line", "trail").withProperties(
                        PropertyFactory.lineColor("#C62828"), PropertyFactory.lineWidth(3f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
                    style.addSource(GeoJsonSource("stops", stopsGeoJson()))
                    style.addLayer(CircleLayer("stops-dot", "stops").withProperties(
                        PropertyFactory.circleColor(Expression.toColor(Expression.get("c"))), PropertyFactory.circleRadius(6f),
                        PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f)).apply { minZoom = 9.5f })
                    style.addLayer(SymbolLayer("stops-name", "stops").withProperties(
                        PropertyFactory.textField(Expression.get("n")), PropertyFactory.textFont(arrayOf("NotoSansMedium")),
                        PropertyFactory.textSize(12f), PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP), PropertyFactory.textOffset(arrayOf(0f, 0.8f)),
                        PropertyFactory.textColor("#1C1F1A"), PropertyFactory.textHaloColor("#FFFFFF"), PropertyFactory.textHaloWidth(1.6f),
                        PropertyFactory.symbolSortKey(Expression.get("rank"))).apply { minZoom = 12f })
                    style.addSource(GeoJsonSource("me", EMPTY))
                    style.addLayer(CircleLayer("me-halo", "me").withProperties(PropertyFactory.circleColor("#1E88E5"), PropertyFactory.circleRadius(16f), PropertyFactory.circleOpacity(0.22f)))
                    style.addLayer(CircleLayer("me-dot", "me").withProperties(PropertyFactory.circleColor("#1E88E5"), PropertyFactory.circleRadius(7f),
                        PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f)))
                    styleReady = true
                }
                m.addOnMapClickListener { ll ->
                    val px = m.projection.toScreenLocation(ll)
                    val hit = m.queryRenderedFeatures(RectF(px.x - 28, px.y - 28, px.x + 28, px.y + 28), "stops-dot").firstOrNull()
                    picked = hit?.let { f ->
                        val n = f.getStringProperty("n"); val mi = f.getNumberProperty("mi").toDouble()
                        Trail.stops.firstOrNull { it.name == n && abs(it.mile - mi) < 0.011 }
                    }
                    true
                }
                map = m
            }
            mapView
        })

        val pos = state.pos
        LaunchedEffect(styleReady, pos) {
            if (styleReady) map?.style?.getSourceAs<GeoJsonSource>("me")?.setGeoJson(if (pos == null) EMPTY else pointJson(pos.lat, pos.lon))
        }
        val focus = state.focus
        LaunchedEffect(map, focus) {
            if (map != null && focus != null) {
                map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(focus.lat, focus.lon), 14.5))
                picked = focus; state.focus = null
            }
        }

        val c = LocalLook.current
        Column(Modifier.align(Alignment.TopEnd).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pos != null) MapButton({ map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(pos.lat, pos.lon), 14.0)) }) {
                Canvas(Modifier.size(24.dp)) {   // "find me" crosshair
                    val r = size.minDimension / 2; val o = center
                    drawCircle(c.ink, r * .58f, o, style = Stroke(2.dp.toPx())); drawCircle(c.ink, r * .18f, o)
                    for ((dx, dy) in listOf(0f to -1f, 0f to 1f, -1f to 0f, 1f to 0f))
                        drawLine(c.ink, Offset(o.x + dx * r * .58f, o.y + dy * r * .58f), Offset(o.x + dx * r, o.y + dy * r), 2.dp.toPx())
                }
            }
            MapButton({ map?.animateCamera(CameraUpdateFactory.zoomIn()) }) { Text("+", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
            MapButton({ map?.animateCamera(CameraUpdateFactory.zoomOut()) }) { Text("\u2212", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        }
        picked?.let { s ->
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)) {
                Panel(onClick = { picked = null }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(StopKind.mark(s.type), fontSize = 28.sp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(s.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            val d = (s.mile - state.mile) * state.dir
                            val bits = arrayListOf(StopKind.label(s.type), "${miles(abs(d))} ${if (d >= 0) "ahead" else "behind"}", String.format(java.util.Locale.US, "mile %.1f", s.mile))
                            if (s.offM > 60) bits += "${offText(s.offM.toDouble())} off trail"
                            bits += s.extra
                            Small(bits.joinToString(" \u2022 "))
                        }
                        Text("\u2715", fontSize = 18.sp, color = c.mute)
                    }
                }
            }
        }
    }
}
