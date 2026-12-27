package org.trailcompanion.at

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class Hour(
    val t: Long, val temp: Double, val feels: Double, val pop: Int, val precip: Double,
    val snow: Double, val code: Int, val wind: Double, val gust: Double,
)

class Day(
    val t: Long, val hi: Double, val lo: Double, val pop: Int, val precip: Double,
    val code: Int, val sunrise: Long, val sunset: Long,
)

class Alert(val id: String, val event: String, val severity: String, val headline: String, val ends: Long, val instruction: String, val points: List<Int>)

/** Forecast for one place. mile is the trail mile it was fetched for; ahead is its offset from the hiker then. */
class PointForecast(val mile: Double, val ahead: Int, val lat: Double, val lon: Double, val elevFt: Int, val hours: List<Hour>, val days: List<Day>)

class ForecastBundle(val fetched: Long, val points: List<PointForecast>, val alerts: List<Alert>, val alertsOk: Boolean)

class Summary(
    val hi: Double, val lo: Double, val feelsLo: Double, val feelsHi: Double, val maxPop: Int, val precip: Double,
    val snow: Double, val maxGust: Double, val worst: Int, val firstWet: Long?,
)

object Sky {
    /** WMO weather code to plain words. */
    fun text(code: Int) = when (code) {
        0 -> "Clear"; 1 -> "Mostly clear"; 2 -> "Partly cloudy"; 3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"; 56, 57 -> "Freezing drizzle"
        61 -> "Light rain"; 63 -> "Rain"; 65 -> "Heavy rain"; 66, 67 -> "Freezing rain"
        71 -> "Light snow"; 73 -> "Snow"; 75 -> "Heavy snow"; 77 -> "Snow grains"
        80 -> "Light showers"; 81 -> "Showers"; 82 -> "Violent showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"; 96, 99 -> "Thunderstorm with hail"
        else -> "Unknown"
    }

    fun mark(code: Int, night: Boolean = false) = when (code) {
        0, 1 -> if (night) "\uD83C\uDF19" else "\u2600\uFE0F"
        2 -> "\u26C5"; 3 -> "\u2601\uFE0F"; 45, 48 -> "\uD83C\uDF2B\uFE0F"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "\uD83C\uDF27\uFE0F"
        56, 57, 66, 67 -> "\uD83E\uDDCA"
        71, 73, 75, 77, 85, 86 -> "\u2744\uFE0F"
        95, 96, 99 -> "\u26C8\uFE0F"
        else -> "\u2022"
    }

    /** How bad a code is for a hiker, to pick the worst hour of a window. */
    fun rank(code: Int) = when (code) {
        0 -> 0; 1 -> 1; 2 -> 2; 3 -> 3; 45, 48 -> 4
        51, 53, 55 -> 5; 80 -> 6; 61 -> 6; 81, 63 -> 7; 71, 77, 85 -> 8; 73, 86 -> 9
        65, 82 -> 10; 56, 57, 66, 67 -> 11; 75 -> 11; 95 -> 12; 96, 99 -> 13
        else -> 0
    }
}

object Net {
    fun get(url: String, accept: String? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 25000
        c.setRequestProperty("User-Agent", "ATTrailCompanion/1.0 (Android hiking app)")
        if (accept != null) c.setRequestProperty("Accept", accept)
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}

object Weather {
    private const val FILE = "forecast.json"
    val AHEAD = intArrayOf(0, 10, 20, 30, 40)
    const val SPRINGER_LAT = 34.62670; const val SPRINGER_LON = -84.19383

    /** Fetch forecasts for the hiker's position and four points ahead, plus alerts, and save them. Throws on failure. */
    fun refresh(ctx: Context) {
        Trail.load(ctx)
        val pos = Store.pos(ctx)
        val dir = if (Store.nobo(ctx)) 1 else -1
        val baseMile = pos?.mile ?: 0.0
        val lats = ArrayList<Double>(); val lons = ArrayList<Double>(); val miles = ArrayList<Double>(); val aheads = ArrayList<Int>()
        for (a in AHEAD) {
            val m = baseMile + dir * a
            if (a > 0 && (m < 0 || m > Trail.totalMiles)) continue
            val (la, lo) = if (a == 0) (pos?.lat ?: SPRINGER_LAT) to (pos?.lon ?: SPRINGER_LON) else Trail.pointAt(m)
            lats += la; lons += lo; miles += m; aheads += a
        }
        fun list(v: List<Double>) = v.joinToString(",") { String.format(Locale.US, "%.4f", it) }
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${list(lats)}&longitude=${list(lons)}" +
            "&hourly=temperature_2m,apparent_temperature,precipitation_probability,precipitation,snowfall,weather_code,wind_speed_10m,wind_gusts_10m" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,weather_code,sunrise,sunset" +
            "&forecast_days=7&temperature_unit=fahrenheit&wind_speed_unit=mph&precipitation_unit=inch&timeformat=unixtime&timezone=auto"
        val body = Net.get(url).trim()
        val arr = if (body.startsWith("[")) JSONArray(body) else JSONArray().put(JSONObject(body))
        if (arr.length() != lats.size) throw IOException("forecast count mismatch")

        val points = JSONArray()
        for (i in 0 until arr.length()) {
            points.put(JSONObject().put("mile", miles[i]).put("ahead", aheads[i]).put("lat", lats[i]).put("lon", lons[i]).put("om", arr.getJSONObject(i)))
        }
        // alerts are US National Weather Service; a failure here must not lose the forecast
        val alerts = LinkedHashMap<String, JSONObject>()
        var alertsOk = true
        for (i in lats.indices) {
            try {
                val p = String.format(Locale.US, "%.4f,%.4f", lats[i], lons[i])
                val fs = JSONObject(Net.get("https://api.weather.gov/alerts/active?point=$p", "application/geo+json")).optJSONArray("features") ?: JSONArray()
                for (k in 0 until fs.length()) {
                    val pr = fs.getJSONObject(k).getJSONObject("properties")
                    val id = pr.optString("id", pr.optString("headline"))
                    val o = alerts.getOrPut(id) {
                        JSONObject().put("id", id).put("event", pr.optString("event")).put("severity", pr.optString("severity"))
                            .put("headline", pr.optString("headline")).put("instruction", if (pr.isNull("instruction")) "" else pr.optString("instruction"))
                            .put("ends", parseTime(if (pr.isNull("ends")) pr.optString("expires") else pr.optString("ends"))).put("pts", JSONArray())
                    }
                    o.getJSONArray("pts").put(i)
                }
            } catch (e: Exception) { alertsOk = false }
        }
        val out = JSONObject().put("fetched", System.currentTimeMillis()).put("points", points)
            .put("alerts", JSONArray(alerts.values.toList())).put("alertsOk", alertsOk)
        val tmp = File(ctx.filesDir, "$FILE.tmp")
        tmp.writeText(out.toString())
        tmp.renameTo(File(ctx.filesDir, FILE))
        Notify.newAlerts(ctx, load(ctx))
    }

    private fun parseTime(s: String): Long = try { java.time.OffsetDateTime.parse(s).toInstant().toEpochMilli() } catch (e: Exception) { 0L }

    fun load(ctx: Context): ForecastBundle? {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return null
        return try {
            val o = JSONObject(f.readText())
            val ps = o.getJSONArray("points")
            val points = List(ps.length()) { i ->
                val p = ps.getJSONObject(i); val om = p.getJSONObject("om")
                val h = om.getJSONObject("hourly"); val d = om.getJSONObject("daily")
                fun num(a: JSONArray, k: Int) = if (a.isNull(k)) 0.0 else a.getDouble(k)
                val ht = h.getJSONArray("time")
                val hours = List(ht.length()) { k ->
                    Hour(ht.getLong(k) * 1000, num(h.getJSONArray("temperature_2m"), k), num(h.getJSONArray("apparent_temperature"), k),
                        num(h.getJSONArray("precipitation_probability"), k).roundToInt(), num(h.getJSONArray("precipitation"), k),
                        num(h.getJSONArray("snowfall"), k), num(h.getJSONArray("weather_code"), k).toInt(),
                        num(h.getJSONArray("wind_speed_10m"), k), num(h.getJSONArray("wind_gusts_10m"), k))
                }
                val dt = d.getJSONArray("time")
                val days = List(dt.length()) { k ->
                    Day(dt.getLong(k) * 1000, num(d.getJSONArray("temperature_2m_max"), k), num(d.getJSONArray("temperature_2m_min"), k),
                        num(d.getJSONArray("precipitation_probability_max"), k).roundToInt(), num(d.getJSONArray("precipitation_sum"), k),
                        num(d.getJSONArray("weather_code"), k).toInt(), d.getJSONArray("sunrise").optLong(k) * 1000, d.getJSONArray("sunset").optLong(k) * 1000)
                }
                PointForecast(p.getDouble("mile"), p.getInt("ahead"), p.getDouble("lat"), p.getDouble("lon"),
                    (om.optDouble("elevation", 0.0) * 3.28084).roundToInt(), hours, days)
            }
            val al = o.getJSONArray("alerts")
            val alerts = List(al.length()) { i ->
                val a = al.getJSONObject(i); val pts = a.getJSONArray("pts")
                Alert(a.getString("id"), a.getString("event"), a.getString("severity"), a.getString("headline"), a.getLong("ends"),
                    a.getString("instruction"), List(pts.length()) { pts.getInt(it) })
            }
            ForecastBundle(o.getLong("fetched"), points, alerts, o.optBoolean("alertsOk", true))
        } catch (e: Exception) { null }
    }

    /** Hours of a forecast from now for the next n hours (starting with the hour in progress). */
    fun window(p: PointForecast, now: Long, n: Int): List<Hour> =
        p.hours.filter { it.t + 3600_000 > now && it.t < now + n * 3600_000L }

    fun summarize(hs: List<Hour>): Summary? {
        if (hs.isEmpty()) return null
        return Summary(
            hs.maxOf { it.temp }, hs.minOf { it.temp }, hs.minOf { it.feels }, hs.maxOf { it.feels }, hs.maxOf { it.pop },
            hs.sumOf { it.precip }, hs.sumOf { it.snow }, hs.maxOf { it.gust },
            hs.maxByOrNull { Sky.rank(it.code) }!!.code, hs.firstOrNull { it.pop >= 40 || it.precip >= 0.01 }?.t,
        )
    }

    /** Plain warnings a hiker should act on, from the forecast window. */
    fun hazards(s: Summary): List<String> {
        val out = ArrayList<String>()
        if (s.worst in intArrayOf(95, 96, 99)) out += "Thunderstorms: plan to be off exposed ridges and balds."
        if (s.worst in intArrayOf(56, 57, 66, 67)) out += "Freezing rain: rock and roots will be iced."
        if (s.feelsLo <= 20) out += "Dangerous cold: feels like ${s.feelsLo.roundToInt()}\u00B0."
        else if (s.feelsLo <= 32 && s.precip >= 0.1) out += "Cold and wet: feels like ${s.feelsLo.roundToInt()}\u00B0 with rain. Hypothermia weather."
        if (s.snow >= 0.5) out += String.format(Locale.US, "Snow: about %.1f in.", s.snow)
        if (s.maxGust >= 40) out += "Strong wind: gusts to ${s.maxGust.roundToInt()} mph, more on ridges."
        if (s.precip >= 1.0) out += String.format(Locale.US, "Heavy rain: about %.1f in. Streams may run high.", s.precip)
        if (s.feelsHi >= 95) out += "Heat: feels like ${s.feelsHi.roundToInt()}\u00B0. Carry extra water."
        return out
    }

    fun weekOfYear(ms: Long): Int {
        val d = Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).dayOfYear
        return ((d - 1) / 7).coerceAtMost(51)
    }

    /** The saved forecast point closest to a trail mile. */
    fun nearest(b: ForecastBundle, mile: Double): PointForecast = b.points.minByOrNull { abs(it.mile - mile) }!!
}
