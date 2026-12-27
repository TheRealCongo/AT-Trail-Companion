package org.trailcompanion.at

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import java.io.File
import kotlin.math.abs
import kotlin.math.max

class SavedPos(val lat: Double, val lon: Double, val mile: Double, val offM: Double, val time: Long)

object Store {
    private fun p(ctx: Context) = ctx.getSharedPreferences("at", Context.MODE_PRIVATE)
    fun nobo(ctx: Context) = p(ctx).getBoolean("nobo", true)
    fun setNobo(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("nobo", v).apply()
    fun bgBaro(ctx: Context) = p(ctx).getBoolean("bgBaro", true)
    fun setBgBaro(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("bgBaro", v).apply()
    fun bgRefresh(ctx: Context) = p(ctx).getBoolean("bgRefresh", true)
    fun setBgRefresh(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("bgRefresh", v).apply()
    fun long(ctx: Context, k: String) = p(ctx).getLong(k, 0L)
    fun setLong(ctx: Context, k: String, v: Long) = p(ctx).edit().putLong(k, v).apply()
    fun str(ctx: Context, k: String) = p(ctx).getString(k, "") ?: ""
    fun setStr(ctx: Context, k: String, v: String) = p(ctx).edit().putString(k, v).apply()

    fun pos(ctx: Context): SavedPos? {
        val s = str(ctx, "pos").split(",")
        if (s.size != 5) return null
        return try { SavedPos(s[0].toDouble(), s[1].toDouble(), s[2].toDouble(), s[3].toDouble(), s[4].toLong()) } catch (e: Exception) { null }
    }
    fun setPos(ctx: Context, v: SavedPos) = setStr(ctx, "pos", "${v.lat},${v.lon},${v.mile},${v.offM},${v.time}")
}

object Notify {
    private const val CH = "weather"
    private fun channel(ctx: Context): NotificationManager {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Weather warnings", NotificationManager.IMPORTANCE_HIGH))
        return nm
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = android.app.Notification.Builder(ctx, CH).setSmallIcon(R.drawable.ic_stat_blaze).setContentTitle(title).setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build()
        channel(ctx).notify(id, n)
    }

    /** One notification per new severe weather alert. */
    fun newAlerts(ctx: Context, b: ForecastBundle?) {
        if (b == null) return
        val seen = Store.str(ctx, "seenAlerts").split("|").filter { it.isNotEmpty() }.toMutableList()
        for (a in b.alerts) {
            if (a.id in seen) continue
            seen += a.id
            if (a.severity == "Severe" || a.severity == "Extreme") show(ctx, a.id.hashCode(), a.event, a.headline)
        }
        Store.setStr(ctx, "seenAlerts", seen.takeLast(60).joinToString("|"))
    }
}

class BaroSample(val t: Long, val hPa: Float, val steps: Long)

/** rate is hPa per 3 hours over the time spent in one place; null until there is an hour of it. */
class BaroTrend(val hPa: Float, val time: Long, val rate: Float?, val spanMin: Int, val label: String, val advice: String, val level: Int)

/**
 * Barometer log. Air pressure changes with altitude far more than with weather (about 1 hPa per 28 ft),
 * so a trend only counts while the phone stays in one place: few steps and no fast pressure jumps.
 */
object Baro {
    private const val FILE = "baro.csv"
    private const val PERIOD_MS = 15 * 60_000L

    fun hasSensor(ctx: Context) = ctx.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_PRESSURE) != null

    fun load(ctx: Context): List<BaroSample> {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return emptyList()
        return f.readLines().mapNotNull { l ->
            val s = l.split(","); if (s.size != 3) null else try { BaroSample(s[0].toLong(), s[1].toFloat(), s[2].toLong()) } catch (e: Exception) { null }
        }
    }

    @Synchronized private fun append(ctx: Context, s: BaroSample) {
        val keep = load(ctx).filter { it.t > s.t - 48 * 3600_000L && it.t < s.t - 60_000L } + s
        File(ctx.filesDir, FILE).writeText(keep.joinToString("\n") { "${it.t},${it.hPa},${it.steps}" })
    }

    fun trend(samples: List<BaroSample>, now: Long): BaroTrend? {
        if (samples.isEmpty()) return null
        val last = samples.last()
        if (now - last.t > 45 * 60_000L) return BaroTrend(last.hPa, last.t, null, 0, "No recent reading", "", 0)
        var i = samples.size - 1
        while (i > 0) {
            val a = samples[i - 1]; val b = samples[i]
            val gapMin = (b.t - a.t) / 60_000f
            if (gapMin > 50 || last.t - a.t > 3 * 3600_000L + 5 * 60_000L) break
            val fewSteps = a.steps < 0 || b.steps < 0 || (b.steps >= a.steps && b.steps - a.steps < 80)
            val smooth = abs(b.hPa - a.hPa) < max(0.8f, 0.8f * gapMin / 15f)
            if (!fewSteps || !smooth) break
            i--
        }
        val first = samples[i]
        val spanMin = ((last.t - first.t) / 60_000L).toInt()
        if (spanMin < 55) return BaroTrend(last.hPa, last.t, null, spanMin, "Needs about an hour in one place", "", 0)
        val rate = (last.hPa - first.hPa) / (spanMin / 60f) * 3f
        val r = abs(rate)
        val falling = rate < 0
        val (label, advice, level) = when {
            r < 0.1f -> Triple("Steady", "No change in the weather is signalled.", 0)
            r < 1.6f -> if (falling) Triple("Falling slowly", "Little change likely in the next few hours.", 0) else Triple("Rising slowly", "Settled or slowly improving.", 0)
            r < 3.6f -> if (falling) Triple("Falling", "Weather often worsens within about 12 hours.", 1) else Triple("Rising", "Weather is usually improving.", 0)
            r < 6.0f -> if (falling) Triple("Falling quickly", "Rain or strong wind is likely within a few hours.", 2) else Triple("Rising quickly", "Clearing, often with gusty wind.", 1)
            else -> if (falling) Triple("Falling very fast", "A storm is likely soon. Get below ridges and secure camp.", 2) else Triple("Rising very fast", "Clearing behind a front; expect strong wind.", 1)
        }
        return BaroTrend(last.hPa, last.t, rate, spanMin, label, advice, level)
    }

    /** Take one reading (about 2 seconds), store it and warn on a fast fall. */
    fun sampleOnce(ctx: Context, done: () -> Unit) {
        val app = ctx.applicationContext
        val sm = app.getSystemService(SensorManager::class.java)
        val pressure = sm.getDefaultSensor(Sensor.TYPE_PRESSURE)
        if (pressure == null) { done(); return }
        val stepSensor = if (Build.VERSION.SDK_INT < 29 || app.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED)
            sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) else null
        val wl = app.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "at:baro")
        wl.acquire(6000)
        val h = Handler(Looper.getMainLooper())
        val readings = ArrayList<Float>()
        var steps = -1L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (e.sensor.type == Sensor.TYPE_PRESSURE) readings += e.values[0] else steps = e.values[0].toLong()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(listener, pressure, SensorManager.SENSOR_DELAY_GAME, h)
        if (stepSensor != null) sm.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL, h)
        h.postDelayed({
            sm.unregisterListener(listener)
            try {
                if (readings.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    append(app, BaroSample(now, readings.sorted()[readings.size / 2], steps))
                    val t = trend(load(app), now)
                    if (t != null && t.level == 2 && t.rate != null && t.rate < 0 && now - Store.long(app, "baroWarned") > 3 * 3600_000L) {
                        Store.setLong(app, "baroWarned", now)
                        Notify.show(app, 7, "Pressure ${t.label.lowercase()}", t.advice)
                    }
                }
            } finally {
                if (wl.isHeld) wl.release()
                done()
            }
        }, 2000)
    }

    private fun pending(ctx: Context) = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, BaroReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** Arm (or cancel) the next background reading. Inexact on purpose so Android can batch it. */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (Store.bgBaro(ctx) && hasSensor(ctx)) am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + PERIOD_MS, pending(ctx))
        else am.cancel(pending(ctx))
    }
}

class BaroReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Baro.schedule(ctx)
        if (!Store.bgBaro(ctx)) return
        val pr = goAsync()
        Baro.sampleOnce(ctx) { pr.finish() }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { Baro.schedule(ctx) }
}

/** Hourly forecast refresh that Android only runs while there is a connection. */
class RefreshJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        Thread {
            try { Weather.refresh(applicationContext) } catch (e: Exception) { }
            jobFinished(params, false)
        }.start()
        return true
    }
    override fun onStopJob(params: JobParameters) = false

    companion object {
        fun schedule(ctx: Context) {
            val js = ctx.getSystemService(JobScheduler::class.java)
            if (!Store.bgRefresh(ctx)) { js.cancel(1); return }
            if (js.getPendingJob(1) != null) return
            js.schedule(JobInfo.Builder(1, ComponentName(ctx, RefreshJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(60 * 60_000L).setPersisted(true).build())
        }
    }
}
