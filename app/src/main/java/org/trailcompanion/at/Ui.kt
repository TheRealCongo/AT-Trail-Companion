package org.trailcompanion.at

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------- look: "Classic Trail" (parchment, forest green, ridge-and-pines header) ----------

class Look(
    val dark: Boolean, val page: Color, val card: Color, val ink: Color, val mute: Color, val line: Color,
    val track: Color, val pill: Color, val onPill: Color, val accent: Color, val onAccent: Color,
    val alert: Color, val onAlert: Color, val warn: Color, val danger: Color, val calm: Color, val rain: Color,
    val skyTop: Color, val skyBottom: Color, val ridgeFar: Color, val ridgeMid: Color, val ridgeNear: Color, val onSky: Color,
)

private val LightLook = Look(
    dark = false, page = Color(0xFFF1E6CB), card = Color(0xFFFBF4E1), ink = Color(0xFF1E2B1F), mute = Color(0xFF5C644F), line = Color(0xFFDDCFAC),
    track = Color(0xFFE2D5B2), pill = Color(0xFF1F3D2B), onPill = Color(0xFFFBF4E1), accent = Color(0xFF3F7D3A), onAccent = Color.White,
    alert = Color(0xFFF4A261), onAlert = Color(0xFF2A1A05), warn = Color(0xFF9A5200), danger = Color(0xFFB3261E), calm = Color(0xFF3F7D3A), rain = Color(0xFF1565C0),
    skyTop = Color(0xFFD3DEC6), skyBottom = Color(0xFFEDE6CC), ridgeFar = Color(0xFF9FB59B), ridgeMid = Color(0xFF557F5E), ridgeNear = Color(0xFF1F3D2B), onSky = Color(0xFF16291C),
)
private val DarkLook = Look(
    dark = true, page = Color(0xFF12241A), card = Color(0xFF1C3526), ink = Color(0xFFF2E9D3), mute = Color(0xFFA9B89D), line = Color(0xFF2C4A37),
    track = Color(0xFF0C1A12), pill = Color(0xFF9CC27C), onPill = Color(0xFF0E2014), accent = Color(0xFF9CC27C), onAccent = Color(0xFF0E2014),
    alert = Color(0xFFF4A261), onAlert = Color(0xFF2A1A05), warn = Color(0xFFFFB95C), danger = Color(0xFFFF8A80), calm = Color(0xFF9CC27C), rain = Color(0xFF7FB8FF),
    skyTop = Color(0xFF0C1811), skyBottom = Color(0xFF1B3626), ridgeFar = Color(0xFF2C5B40), ridgeMid = Color(0xFF1F4631), ridgeNear = Color(0xFF0A150E), onSky = Color(0xFFF2E9D3),
)
val LocalLook = staticCompositionLocalOf { LightLook }

private fun scheme(c: Look) = if (c.dark) darkColorScheme(
    primary = c.accent, onPrimary = c.onAccent, background = c.page, onBackground = c.ink, surface = c.page, onSurface = c.ink,
    surfaceVariant = c.track, onSurfaceVariant = c.mute, surfaceContainer = c.card, secondaryContainer = Color(0xFF2C5B40), onSecondaryContainer = c.ink,
    error = c.danger, outline = c.line,
) else lightColorScheme(
    primary = c.accent, onPrimary = c.onAccent, background = c.page, onBackground = c.ink, surface = c.page, onSurface = c.ink,
    surfaceVariant = c.track, onSurfaceVariant = c.mute, surfaceContainer = c.card, secondaryContainer = Color(0xFFCFDDB4), onSecondaryContainer = c.ink,
    error = c.danger, outline = c.line,
)

@Composable
fun Panel(color: Color? = null, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalLook.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp), color = color ?: c.card, contentColor = c.ink,
        shadowElevation = if (c.dark) 0.dp else 2.dp, border = if (c.dark && color == null) BorderStroke(1.dp, c.line) else null,
    ) {
        val m = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        Column(m.padding(14.dp), content = content)
    }
}

@Composable fun Label(s: String) = Text(s, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LocalLook.current.accent)
@Composable fun Small(s: String, color: Color = LocalLook.current.mute) = Text(s, fontSize = 13.sp, color = color, lineHeight = 18.sp)

/** A pill-shaped either/or switch. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    val c = LocalLook.current
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(c.track).padding(3.dp)) {
        for ((v, label) in options) {
            val on = v == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (on) c.pill else Color.Transparent)
                    .clickable { onSelect(v) }.defaultMinSize(minHeight = 42.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) c.onPill else c.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1) }
        }
    }
}

@Composable
fun PillButton(text: String, onClick: () -> Unit) {
    val c = LocalLook.current
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(c.accent).clickable(onClick = onClick).defaultMinSize(minHeight = 40.dp).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = c.onAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
}

@Composable
fun Chevron(down: Boolean, color: Color, modifier: Modifier = Modifier) = Canvas(modifier.size(12.dp)) {
    val w = size.width; val h = size.height; val p = Path()
    if (down) { p.moveTo(w * .1f, h * .3f); p.lineTo(w * .5f, h * .72f); p.lineTo(w * .9f, h * .3f) }
    else { p.moveTo(w * .3f, h * .1f); p.lineTo(w * .72f, h * .5f); p.lineTo(w * .3f, h * .9f) }
    drawPath(p, color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color) =
    Box(Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }

@Composable
fun Gear(onClick: () -> Unit) =
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text("\u2699\uFE0F", fontSize = 22.sp) }

// ---------- header art: sky, two ridgelines and a row of pines, drawn rather than shipped as a picture ----------

private val FAR = floatArrayOf(.35f, .62f, .45f, .92f, .55f, .72f, 1f, .6f, .78f, .4f)
private val MID = floatArrayOf(.72f, .4f, .66f, .35f, .2f, .3f, .22f, .5f, .42f, .78f)
private val PINES = listOf(
    .02f to 1f, .065f to .72f, .11f to 1.18f, .16f to .84f, .215f to .6f, .27f to .42f,
    .70f to .45f, .76f to .66f, .815f to .95f, .865f to .7f, .915f to 1.15f, .96f to .8f, .995f to 1.05f,
)

private fun DrawScope.ridge(ys: FloatArray, base: Float, amp: Float, color: Color) {
    val n = ys.size - 1; val p = Path()
    p.moveTo(0f, size.height); p.lineTo(0f, base - ys[0] * amp)
    for (i in 1..n) {
        val x0 = size.width * (i - 1) / n; val x1 = size.width * i / n; val mid = (x0 + x1) / 2
        p.cubicTo(mid, base - ys[i - 1] * amp, mid, base - ys[i] * amp, x1, base - ys[i] * amp)
    }
    p.lineTo(size.width, size.height); p.close(); drawPath(p, color)
}

private fun DrawScope.pine(x: Float, ground: Float, h: Float, color: Color) {
    for (k in 0..2) {
        val top = ground - h + k * h * .24f; val bottom = top + h * .46f; val half = h * .42f * (.42f + k * .29f)
        val p = Path(); p.moveTo(x, top); p.lineTo(x + half, bottom); p.lineTo(x - half, bottom); p.close(); drawPath(p, color)
    }
    drawRect(color, Offset(x - h * .04f, ground - h * .12f), Size(h * .08f, h * .12f))
}

/** [skyFrom]: the sky stays one flat colour down to here (the status bar), so a status-bar strip laid over it never shows an edge. */
private fun DrawScope.scene(c: Look, tall: Boolean, skyFrom: Float) {
    val d = density; val h = size.height
    drawRect(Brush.verticalGradient(listOf(c.skyTop, c.skyBottom), startY = skyFrom, endY = h))
    val amp = (if (tall) 48f else 22f) * d
    ridge(FAR, h - (if (tall) 30f else 12f) * d, amp, c.ridgeFar)
    ridge(MID, h - (if (tall) 12f else 5f) * d, amp * .85f, c.ridgeMid)
    val ph = (if (tall) 34f else 17f) * d
    for ((x, s) in PINES) pine(size.width * x, h - 3f * d, ph * s, c.ridgeNear)
    drawRect(c.ridgeNear, Offset(0f, h - 5f * d), Size(size.width, 5f * d))
}

@Composable
fun TrailHeader(title: String, tall: Boolean, onBack: (() -> Unit)? = null, right: @Composable (() -> Unit)? = null) {
    val c = LocalLook.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().height(top + 52.dp + (if (tall) 64.dp else 24.dp)).drawBehind { scene(c, tall, top.toPx()) }) {
        Row(Modifier.padding(top = top).height(52.dp).fillMaxWidth().padding(start = if (onBack != null) 4.dp else 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) { Text("\u2190", fontSize = 26.sp, color = c.onSky) }
            else {
                // a white blaze, the trail's own marker
                Canvas(Modifier.width(9.dp).height(26.dp)) { drawRect(Color.White); drawRect(Color(0x55000000), style = Stroke(1.5f)) }
                Spacer(Modifier.width(10.dp))
            }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.onSky, modifier = Modifier.weight(1f))
            right?.invoke()
        }
    }
}

// ---------- words ----------

private val zone: ZoneId get() = ZoneId.systemDefault()
private val HOUR = DateTimeFormatter.ofPattern("h a", Locale.US)
private val DAY = DateTimeFormatter.ofPattern("EEE", Locale.US)
private val STAMP = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US)
private val CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
fun hourText(ms: Long): String = HOUR.format(Instant.ofEpochMilli(ms).atZone(zone))
fun dayText(ms: Long): String = DAY.format(Instant.ofEpochMilli(ms).atZone(zone))
fun stampText(ms: Long): String = STAMP.format(Instant.ofEpochMilli(ms).atZone(zone))
fun clockText(ms: Long): String = CLOCK.format(Instant.ofEpochMilli(ms).atZone(zone))

fun ago(ms: Long, now: Long): String {
    val m = ((now - ms) / 60_000L).coerceAtLeast(0)
    return when {
        m < 2 -> "just now"; m < 90 -> "$m min ago"; m < 48 * 60 -> "${m / 60} h ago"; else -> "${m / 1440} days ago"
    }
}
fun miles(mi: Double): String = String.format(Locale.US, "%.1f mi", mi)
fun offText(m: Double): String = if (m < 160) "${(m * 1.09361).roundToInt()} yd" else String.format(Locale.US, "%.1f mi", m / 1609.344)
fun deg(v: Double) = "${v.roundToInt()}\u00B0"
private fun feet(v: Int) = String.format(Locale.US, "%,d ft", v)
private const val INHG = 0.02953f
private const val DOT = " \u2022 "

// ---------- app frame ----------

@Composable
fun App(state: AppState) {
    val c = if (isSystemInDarkTheme()) DarkLook else LightLook
    CompositionLocalProvider(LocalLook provides c) {
        MaterialTheme(colorScheme = scheme(c)) {
            var settings by rememberSaveable { mutableStateOf(false) }
            var report by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = settings) { if (report) report = false else settings = false }
            Scaffold(
                containerColor = c.page, contentColor = c.ink, contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!settings) NavigationBar(containerColor = c.card) {
                        listOf("\u26C5" to "Weather", "\u26FA" to "Stops", "\uD83D\uDDFA\uFE0F" to "Map").forEachIndexed { i, (mark, name) ->
                            NavigationBarItem(
                                selected = state.tab == i, onClick = { state.tab = i }, icon = { Text(mark, fontSize = 20.sp) },
                                label = { Text(name, fontWeight = if (state.tab == i) FontWeight.Bold else FontWeight.Normal) },
                                colors = NavigationBarItemDefaults.colors(selectedTextColor = c.ink, unselectedTextColor = c.mute),
                            )
                        }
                    }
                },
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    val open = { settings = true }
                    when {
                        !state.loaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                        report -> ReportScreen(state) { report = false }
                        settings -> SettingsScreen(state, { report = true }) { settings = false }
                        state.tab == 0 -> WeatherScreen(state, open)
                        state.tab == 1 -> StopsScreen(state, open)
                        else -> MapScreen(state, open)
                    }
                }
            }
        }
    }
}

@Composable
fun SwitchRow(title: String, note: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp); Small(note) }
        Switch(checked = checked, onCheckedChange = onChange)
    }

@Composable
fun SettingsScreen(state: AppState, report: () -> Unit, close: () -> Unit) {
    val ctx = LocalContext.current
    var bgBaro by remember { mutableStateOf(Store.bgBaro(ctx)) }
    var bgRefresh by remember { mutableStateOf(Store.bgRefresh(ctx)) }
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TrailHeader("Settings", tall = false, onBack = close)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            Panel {
                Label("Direction")
                Segmented(listOf(true to "Northbound", false to "Southbound"), state.nobo, Modifier.padding(top = 8.dp)) { state.nobo = it; Store.setNobo(ctx, it) }
                Spacer(Modifier.height(8.dp))
                Small(if (state.nobo) "Georgia to Maine. \"Ahead\" means north." else "Maine to Georgia. \"Ahead\" means south.", LocalLook.current.mute)
            }
            Panel {
                Label("Background tasks")
                SwitchRow("Barometer in background", "A 2 second reading every 15 minutes, for the storm warning. Sensor only, no GPS.", bgBaro) { bgBaro = it; Store.setBgBaro(ctx, it); Baro.schedule(ctx) }
                SwitchRow("Forecast refresh in background", "About once an hour, only while there is a connection.", bgRefresh) { bgRefresh = it; Store.setBgRefresh(ctx, it); RefreshJob.schedule(ctx) }
                Spacer(Modifier.height(8.dp))
                Small("Turn both off to save the most battery. Weather still refreshes when the app is opened with signal. GPS is used only while the app is open.")
            }
            Panel {
                Label("Bugs and ideas")
                Spacer(Modifier.height(4.dp))
                Small("Found something wrong, or a stop that is missing? Have an idea? Tell us from here. No account needed.")
                Box(Modifier.padding(top = 10.dp)) { PillButton("Report a bug or send an idea", report) }
            }
            Panel {
                Label("Data credits")
                Spacer(Modifier.height(4.dp))
                Small("Forecast: Open-Meteo.com (CC BY 4.0). Alerts: US National Weather Service. Trail, shelters, campsites and parking: National Park Service and Appalachian Trail Conservancy. Map, water and towns: \u00A9 OpenStreetMap contributors, map tiles by Protomaps. Typical weather: ${Trail.climateYears} history from Open-Meteo.")
            }
            Panel {
                Label("Good to know")
                Spacer(Modifier.height(4.dp))
                Small("Miles are measured on the map from Springer Mountain and run slightly short of guidebook miles. Water sources can be dry. A forecast is not a guarantee: carry what the mountains need.")
                Spacer(Modifier.height(6.dp))
                Small("No account. No ads. No tracking.", LocalLook.current.ink)
                Spacer(Modifier.height(6.dp))
                Small("Version ${BuildConfig.VERSION_NAME}. Free software under the GNU General Public License 3: the source is at github.com/TheRealCongo/AT-Trail-Companion.")
            }
        }
    }
}

// ---------- weather ----------

@Composable
fun WeatherScreen(state: AppState, openSettings: () -> Unit) {
    val c = LocalLook.current
    val now = state.now
    var sel by remember { mutableIntStateOf(0) }
    var more by remember { mutableStateOf(false) }
    val b = state.bundle
    val target = (state.mile + state.dir * Weather.AHEAD[sel]).coerceIn(0.0, Trail.totalMiles)
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TrailHeader("AT Companion", tall = true) { Gear(openSettings) }
        Where(state)
        Segmented(Weather.AHEAD.indices.map { it to (if (Weather.AHEAD[it] == 0) "Here" else "${Weather.AHEAD[it]} mi") }, sel, Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { sel = it }
        Freshness(state)
        if (!MapFile.ready) MapPrompt()

        val p = b?.let { Weather.nearest(it, target) }
        val idx = if (b != null && p != null) b.points.indexOf(p) else -1
        if (b != null && p != null) {
            if (abs(p.mile - target) > 7) Panel {
                Small("The saved forecast is for mile ${p.mile.roundToInt()}, ${miles(abs(p.mile - target))} from this spot. Refresh when there is signal.", c.warn)
            }
            for (a in b.alerts.filter { idx in it.points && (it.ends == 0L || it.ends > now) }) AlertCard(a)
            if (!b.alertsOk) Panel { Small("Weather alerts could not be checked on the last refresh.", c.warn) }

            val hs = Weather.window(p, now, 24)
            val s = Weather.summarize(hs)
            if (s == null) Panel { Small("The saved forecast has run out. Typical weather for this week is below.", c.warn) }
            else {
                val cur = hs.first()
                // now
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Small(if (sel == 0) "Now, here" else "Now, ${Weather.AHEAD[sel]} mi ahead near mile ${target.roundToInt()}")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Sky.mark(cur.code, isNight(p, cur.t)), fontSize = 52.sp)
                        Spacer(Modifier.width(12.dp))
                        Text("${cur.temp.roundToInt()}\u00B0F", fontSize = 54.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(Sky.text(cur.code), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Feels like ${deg(cur.feels)}", fontSize = 15.sp)
                        }
                    }
                    Text("Wind ${cur.wind.roundToInt()} mph   |   Gusts ${cur.gust.roundToInt()} mph", fontSize = 15.sp)
                    Small("Forecast point at ${feet(p.elevFt)}")
                }
                Panel {
                    Label("Next 24 hours")
                    Text(summaryText(s), fontSize = 16.sp, lineHeight = 22.sp)
                    for (h in Weather.hazards(s)) Text("\u26A0\uFE0F $h", color = c.warn, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Spacer(Modifier.weight(2.2f))
                        for (t in listOf("Temp", "Rain/snow", "Gusts")) Text(t, Modifier.weight(1f), fontSize = 11.sp, color = c.mute, textAlign = TextAlign.End, maxLines = 1)
                    }
                    val shown = if (more) hs else hs.take(6)
                    for (h in shown) HourRow(h, isNight(p, h.t))
                    if (hs.size > 6) Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).clickable { more = !more }.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (more) "Fewer hours" else "${hs.size - 6} more hours", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp)); Chevron(down = !more, color = c.ink)
                    }
                }
                val later = p.days.filter { it.t + 24 * 3600_000L > now }.take(7)
                if (later.isNotEmpty()) Panel {
                    Label("Days ahead")
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        for (d in later) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dayText(d.t), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(Sky.mark(d.code), fontSize = 20.sp)
                            Text(deg(d.hi), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(deg(d.lo), fontSize = 14.sp, color = c.mute)
                            Text(if (d.pop >= 30) "${d.pop}%" else "", fontSize = 11.sp, color = c.rain, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    later.first().let {
                        if (it.sunrise > 0) Text("Sunrise ${clockText(it.sunrise)}$DOT Sunset ${clockText(it.sunset)}", Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center, fontSize = 14.sp, color = c.mute)
                    }
                }
            }
        }
        BaroCard(state)
        ClimateCard(target, now, p?.let { Weather.summarize(Weather.window(it, now, 24)) })
        Spacer(Modifier.height(10.dp))
    }
    // keeps scrolled text out from under the clock and battery icons
    Box(Modifier.fillMaxWidth().height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()).background(c.skyTop))
    }
}

private fun isNight(p: PointForecast, t: Long): Boolean {
    val d = p.days.lastOrNull { it.t <= t } ?: return false
    return d.sunrise > 0 && (t < d.sunrise - 1800_000L || t > d.sunset)
}

private fun summaryText(s: Summary): String {
    val sb = StringBuilder()
    sb.append(Sky.text(s.worst)).append(if (Sky.rank(s.worst) >= 5) " at its worst. " else ". ")
    sb.append("${deg(s.lo)} to ${deg(s.hi)}")
    if (s.feelsLo < s.lo - 4) sb.append(", feels as low as ${deg(s.feelsLo)}")
    sb.append(". ")
    if (s.maxPop >= 20 || s.precip >= 0.01) {
        sb.append("Chance of rain or snow up to ${s.maxPop}%")
        s.firstWet?.let { sb.append(", from about ${hourText(it)}") }
        if (s.precip >= 0.05) sb.append(String.format(Locale.US, ", about %.1f in", s.precip))
        sb.append(". ")
    } else sb.append("Dry. ")
    sb.append("Gusts to ${s.maxGust.roundToInt()} mph.")
    return sb.toString()
}

@Composable
private fun HourRow(h: Hour, night: Boolean) {
    val c = LocalLook.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(hourText(h.t), Modifier.weight(1.2f), fontSize = 15.sp)
        Text(Sky.mark(h.code, night), Modifier.weight(1f), fontSize = 18.sp)
        Text(deg(h.temp), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
        Text("${h.pop}%", Modifier.weight(1f), fontSize = 15.sp, color = if (h.pop >= 30) c.rain else c.mute, fontWeight = if (h.pop >= 30) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.End)
        Text("${h.gust.roundToInt()} mph", Modifier.weight(1f), fontSize = 15.sp, textAlign = TextAlign.End, maxLines = 1)
    }
}

@Composable
private fun Where(state: AppState) {
    val pos = state.pos
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp)) {
        if (pos == null) {
            Text("Waiting for GPS", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Small("Until there is a fix, everything is shown from Springer Mountain, mile 0.")
        } else {
            Text("Mile ${String.format(Locale.US, "%.1f", pos.mile)}$DOT${if (state.nobo) "Northbound" else "Southbound"}", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            val near = Trail.stops.filter { it.type != "water" && abs(it.mile - pos.mile) < 1.0 }.minByOrNull { abs(it.mile - pos.mile) }
            val bits = ArrayList<String>()
            if (pos.offM > 400) bits += "${offText(pos.offM)} off the trail"
            if (near != null) bits += "near ${near.name}"
            bits += "GPS fix ${ago(pos.time, state.now)}"
            Text("\uD83D\uDCCD ${bits.joinToString(DOT)}", fontSize = 14.sp, color = LocalLook.current.mute, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun Freshness(state: AppState) {
    val c = LocalLook.current
    val b = state.bundle; val now = state.now
    val fresh = b != null && now - b.fetched < 3 * 3600_000L
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), shape = RoundedCornerShape(50), color = c.card, contentColor = c.ink,
        shadowElevation = if (c.dark) 0.dp else 2.dp, border = if (c.dark) BorderStroke(1.dp, c.line) else null,
    ) {
        Row(Modifier.padding(start = 16.dp, end = 5.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(11.dp).clip(CircleShape).background(if (fresh) c.calm else c.alert))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                when {
                    b == null -> Text(if (state.refreshing) "Getting the first forecast\u2026" else "No forecast saved yet. Needs a connection once.", fontSize = 14.sp, color = c.warn)
                    fresh -> Text("Updated ${ago(b.fetched, now)}", fontSize = 14.sp)
                    else -> Text("No signal since ${stampText(b.fetched)} (${ago(b.fetched, now)}). Showing the saved forecast.", fontSize = 13.sp, color = c.warn, lineHeight = 17.sp)
                }
                state.error?.let { Text(it, fontSize = 13.sp, color = c.warn) }
            }
            if (state.refreshing) Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) }
            else PillButton("Refresh") { state.refresh(auto = false) }
        }
    }
}

@Composable
private fun AlertCard(a: Alert) {
    val c = LocalLook.current
    var open by remember { mutableStateOf(false) }
    Panel(c.alert, onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("\u26A0\uFE0F", fontSize = 26.sp)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(a.event, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = c.onAlert)
                Text(a.headline, fontSize = 13.sp, color = c.onAlert, lineHeight = 18.sp, maxLines = if (open) 12 else 2, overflow = TextOverflow.Ellipsis)
            }
            Chevron(down = open, color = c.onAlert)
        }
        if (open && a.instruction.isNotBlank()) Text(a.instruction, fontSize = 14.sp, color = c.onAlert, lineHeight = 19.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun BaroCard(state: AppState) {
    val c = LocalLook.current
    val ctx = LocalContext.current
    val t = state.baro
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Label("Barometer (works with no signal)") }
            if (t?.rate != null) when (t.level) {
                2 -> Chip("Warn", c.danger, if (c.dark) Color(0xFF2A0A07) else Color.White)
                1 -> Chip("Watch", c.alert, c.onAlert)
                else -> Chip("Calm", c.calm, c.onAccent)
            }
        }
        when {
            !Baro.hasSensor(ctx) -> Small("This phone has no pressure sensor, so there is no pressure warning.")
            t == null -> Small("Taking the first reading\u2026")
            else -> {
                val reading = String.format(Locale.US, "%.2f inHg", t.hPa * INHG)
                Text(t.label, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
                if (t.rate != null) {
                    Text(t.advice, fontSize = 14.sp)
                    Small(String.format(Locale.US, "Now %s, %+.2f per 3 hours, measured over %d h %02d min in one place.", reading, t.rate * INHG, t.spanMin / 60, t.spanMin % 60))
                } else Small("Now $reading. " + "A trend only counts while camped or resting: climbing changes pressure much faster than weather does. ${if (t.spanMin > 0) "${t.spanMin} min so far." else ""}")
            }
        }
    }
}

@Composable
private fun ClimateCard(mile: Double, now: Long, next24: Summary?) {
    val c = LocalLook.current
    val cp = Trail.climateAt(mile) ?: return
    val w = cp.weeks[Weather.weekOfYear(now)]
    Panel {
        Label("Typical this week near mile ${cp.mile.roundToInt()}")
        Text("Highs around ${w[0]}\u00B0, lows around ${w[1]}\u00B0", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
        Small("Warm days reach ${w[2]}\u00B0 and cold nights drop to ${w[3]}\u00B0. Rain on about ${(w[4] / 10.0).roundToInt()} days in 10" +
            (if (w[5] >= 5) ", snow on about ${(w[5] / 10.0).roundToInt().coerceAtLeast(1)} in 10" else "") +
            ". From ${Trail.climateYears} records at ${feet(cp.elevFt)}; ridges run colder and windier.")
        if (next24 != null) {
            val d = next24.lo - w[1]
            if (abs(d) >= 8) Text("The coming night is about ${abs(d).roundToInt()}\u00B0 ${if (d < 0) "colder" else "warmer"} than usual.",
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (d < 0) c.warn else c.ink, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ---------- stops ----------

@Composable
private fun RowScope.KindTab(mark: String, label: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalLook.current
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) c.track else Color.Transparent).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(mark, fontSize = 22.sp)
        Text(label, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, color = if (on) c.ink else c.mute, maxLines = 1)
    }
}

@Composable
fun StopsScreen(state: AppState, openSettings: () -> Unit) {
    val c = LocalLook.current
    var kind by remember { mutableStateOf("all") }
    var ahead by remember { mutableStateOf(true) }
    val mile = state.mile; val dir = state.dir
    val list = remember(kind, ahead, (mile * 10).roundToInt(), dir) {
        Trail.stops.asSequence()
            .filter { kind == "all" || it.type == kind }
            .map { it to (it.mile - mile) * dir * (if (ahead) 1 else -1) }
            .filter { it.second > -0.05 }
            .sortedBy { it.second }.toList()
    }
    Column(Modifier.fillMaxSize()) {
        TrailHeader("Stops", tall = false) { Gear(openSettings) }
        Segmented(listOf(true to "Ahead", false to "Behind"), ahead, Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp)) { ahead = it }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
            KindTab("\u26F0\uFE0F", "All", kind == "all") { kind = "all" }
            for (k in StopKind.order) KindTab(StopKind.mark(k), StopKind.short(k), kind == k) { kind = k }
        }
        if (state.pos == null) Box(Modifier.padding(horizontal = 18.dp, vertical = 2.dp)) { Small("No GPS fix yet: distances are from Springer Mountain, mile 0.", c.warn) }
        Surface(Modifier.fillMaxSize().padding(top = 4.dp), color = c.card, contentColor = c.ink, shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp), shadowElevation = if (c.dark) 0.dp else 3.dp) {
            if (list.isEmpty()) Box(Modifier.padding(20.dp)) { Small("Nothing of this kind ${if (ahead) "ahead" else "behind"}.") }
            LazyColumn(Modifier.fillMaxSize()) {
                items(list) { (s, d) ->
                    Row(Modifier.fillMaxWidth().clickable { state.focus = s; state.tab = 2 }.padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(StopKind.mark(s.type), fontSize = 24.sp, modifier = Modifier.width(42.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val bits = arrayListOf(String.format(Locale.US, "Mile %.1f", s.mile))
                            if (s.offM > 60) bits += "${offText(s.offM.toDouble())} off trail"
                            bits += s.extra
                            Small(bits.joinToString(DOT))
                        }
                        Text(miles(abs(d)), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp))
                        Chevron(down = false, color = c.mute)
                    }
                    HorizontalDivider(color = c.line, modifier = Modifier.padding(start = 56.dp))
                }
            }
        }
    }
}
