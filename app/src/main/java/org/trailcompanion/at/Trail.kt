package org.trailcompanion.at

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sqrt

class Stop(
    val type: String, val name: String, val lat: Double, val lon: Double,
    val mile: Double, val offM: Int, val extra: List<String>,
)

/** Weekly normals: avg high, avg low, warm high, cold low (F), rain-day %, snow-day %. */
class ClimatePoint(val mile: Double, val elevFt: Int, val weeks: Array<IntArray>)

class TrailPos(val mile: Double, val offM: Double)

/** The bundled trail: centerline with mileage (south to north), stops and climate normals. */
object Trail {
    lateinit var lat: DoubleArray; private set
    lateinit var lon: DoubleArray; private set
    lateinit var mile: FloatArray; private set
    var stops: List<Stop> = emptyList(); private set
    var climate: List<ClimatePoint> = emptyList(); private set
    var climateYears = ""; private set
    @Volatile private var loaded = false

    val totalMiles: Double get() = mile[mile.size - 1].toDouble()

    fun load(ctx: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val bb = ByteBuffer.wrap(ctx.assets.open("trail.bin").use { it.readBytes() }).order(ByteOrder.LITTLE_ENDIAN)
            val n = bb.int
            val la = DoubleArray(n); val lo = DoubleArray(n)
            for (i in 0 until n) { la[i] = bb.int / 1e6; lo[i] = bb.int / 1e6 }
            val mi = FloatArray(n) { bb.float }
            lat = la; lon = lo; mile = mi

            val sj = JSONArray(ctx.assets.open("stops.json").use { it.readBytes().decodeToString() })
            stops = List(sj.length()) { i ->
                val o = sj.getJSONObject(i)
                val x = o.optJSONArray("x")
                Stop(o.getString("t"), o.getString("n"), o.getDouble("la"), o.getDouble("lo"), o.getDouble("mi"),
                    o.getInt("off"), if (x == null) emptyList() else List(x.length()) { x.getString(it) })
            }
            val cj = JSONObject(ctx.assets.open("climate.json").use { it.readBytes().decodeToString() })
            climateYears = cj.optString("years")
            val pts = cj.getJSONArray("points")
            climate = List(pts.length()) { i ->
                val o = pts.getJSONObject(i)
                val w = o.getJSONArray("w")
                ClimatePoint(o.getDouble("mi"), o.getInt("el"), Array(w.length()) { k ->
                    val r = w.getJSONArray(k); IntArray(r.length()) { r.getInt(it) }
                })
            }
            loaded = true
        }
    }

    /** Nearest point on the trail to a position: its trail mile and how far off the trail it is. */
    fun project(pLat: Double, pLon: Double): TrailPos {
        val kx = 111320.0 * cos(Math.toRadians(pLat)); val ky = 110540.0
        var best = Double.MAX_VALUE; var j = 0
        for (i in lat.indices) {
            val dx = (lon[i] - pLon) * kx; val dy = (lat[i] - pLat) * ky
            val d = dx * dx + dy * dy
            if (d < best) { best = d; j = i }
        }
        var bd = sqrt(best); var bm = mile[j].toDouble()
        for (a in intArrayOf(j - 1, j)) {
            if (a < 0 || a + 1 >= lat.size) continue
            val ax = (lon[a] - pLon) * kx; val ay = (lat[a] - pLat) * ky
            val bx = (lon[a + 1] - pLon) * kx; val by = (lat[a + 1] - pLat) * ky
            val l2 = (bx - ax) * (bx - ax) + (by - ay) * (by - ay)
            if (l2 == 0.0) continue
            val t = ((-ax) * (bx - ax) + (-ay) * (by - ay)) / l2
            val tc = t.coerceIn(0.0, 1.0)
            val d = hypot(ax + tc * (bx - ax), ay + tc * (by - ay))
            if (d < bd) { bd = d; bm = mile[a] + tc * (mile[a + 1] - mile[a]) }
        }
        return TrailPos(bm, bd)
    }

    /** Latitude and longitude of a trail mile. */
    fun pointAt(mi: Double): Pair<Double, Double> {
        val m = mi.coerceIn(0.0, totalMiles).toFloat()
        var i = java.util.Arrays.binarySearch(mile, m)
        if (i < 0) i = -i - 1
        i = i.coerceIn(0, mile.size - 1)
        return lat[i] to lon[i]
    }

    fun climateAt(mi: Double): ClimatePoint? = climate.minByOrNull { kotlin.math.abs(it.mile - mi) }

    fun trailGeoJson(): String {
        val sb = StringBuilder(lat.size * 22)
        sb.append("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[")
        for (i in lat.indices) {
            if (i > 0) sb.append(',')
            sb.append('[').append(lon[i]).append(',').append(lat[i]).append(']')
        }
        return sb.append("]}}").toString()
    }
}

object StopKind {
    val order = listOf("shelter", "camp", "water", "road", "town")
    fun label(t: String) = when (t) {
        "shelter" -> "Shelter"; "camp" -> "Campsite"; "water" -> "Water"; "road" -> "Road access"; "town" -> "Town"; else -> t
    }
    fun plural(t: String) = when (t) {
        "shelter" -> "Shelters"; "camp" -> "Campsites"; "water" -> "Water"; "road" -> "Road access"; "town" -> "Towns"; else -> t
    }
    fun short(t: String) = when (t) {
        "shelter" -> "Shelter"; "camp" -> "Camp"; "water" -> "Water"; "road" -> "Road"; "town" -> "Town"; else -> t
    }
    fun mark(t: String) = when (t) {
        "shelter" -> "\uD83C\uDFE0"; "camp" -> "\u26FA"; "water" -> "\uD83D\uDCA7"; "road" -> "\uD83D\uDE97"; "town" -> "\uD83C\uDFD8\uFE0F"; else -> "\u2022"
    }
    fun color(t: String) = when (t) {
        "shelter" -> "#8D4E1F"; "camp" -> "#2E7D32"; "water" -> "#1565C0"; "road" -> "#546E7A"; "town" -> "#6A1B9A"; else -> "#333333"
    }
}
