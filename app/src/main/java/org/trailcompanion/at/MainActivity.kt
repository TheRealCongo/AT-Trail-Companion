package org.trailcompanion.at

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.concurrent.thread
import kotlin.math.abs

class AppState(private val ctx: Context) {
    var loaded by mutableStateOf(false)
    var pos by mutableStateOf(Store.pos(ctx))
    var bundle by mutableStateOf<ForecastBundle?>(null)
    var nobo by mutableStateOf(Store.nobo(ctx))
    var refreshing by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var baro by mutableStateOf<BaroTrend?>(null)
    var now by mutableLongStateOf(System.currentTimeMillis())
    var tab by mutableIntStateOf(0)
    var focus by mutableStateOf<Stop?>(null)
    private val main = Handler(Looper.getMainLooper())

    val mile: Double get() = pos?.mile ?: 0.0
    val dir: Int get() = if (nobo) 1 else -1

    private var again = false

    /** [queue]: if a refresh is already running, run one more when it ends (the position changed under it). */
    fun refresh(auto: Boolean, queue: Boolean = false) {
        if (refreshing) { if (queue) again = true; return }
        refreshing = true; error = null
        thread {
            val err = try { Weather.refresh(ctx); null } catch (e: Exception) { if (auto) null else "No connection. Showing saved data." }
            val b = Weather.load(ctx)
            main.post {
                bundle = b; refreshing = false; error = err
                if (again) { again = false; refresh(auto = true) }
            }
        }
    }

    fun readBaro() {
        Baro.sampleOnce(ctx) { thread { val t = Baro.trend(Baro.load(ctx), System.currentTimeMillis()); main.post { baro = t } } }
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var state: AppState
    private val main = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { state.now = System.currentTimeMillis(); main.postDelayed(this, 60_000) }
    }
    private val listener = LocationListener { loc -> onLocation(loc) }
    private var lastMoveRefresh = 0L
    private var lastFixNanos = 0L

    /** Age of a fix by the phone's uptime clock, which neither a wrong wall clock nor a wrong GPS date can upset. */
    private fun ageMs(loc: Location) = ((SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos) / 1_000_000L).coerceAtLeast(0)
    private val askPerms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { startLocation() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state = AppState(applicationContext)
        MapFile.check(applicationContext)
        thread {
            Trail.load(applicationContext)
            val b = Weather.load(applicationContext)
            val t = Baro.trend(Baro.load(applicationContext), System.currentTimeMillis())
            main.post {
                state.bundle = b; state.baro = t; state.loaded = true
                startLocation()
                if (b == null || System.currentTimeMillis() - b.fetched > 30 * 60_000L) state.refresh(auto = true)
            }
        }
        val want = ArrayList<String>()
        want += Manifest.permission.ACCESS_FINE_LOCATION
        if (Build.VERSION.SDK_INT >= 33) want += Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 29) want += Manifest.permission.ACTIVITY_RECOGNITION
        val missing = want.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) askPerms.launch(missing.toTypedArray())
        setContent { App(state) }
    }

    override fun onResume() {
        super.onResume()
        main.post(tick)
        Baro.schedule(this)
        RefreshJob.schedule(this)
        state.readBaro()
        if (state.loaded) {
            startLocation()
            val b = state.bundle
            if (b == null || System.currentTimeMillis() - b.fetched > 30 * 60_000L) state.refresh(auto = true)
        }
    }

    override fun onPause() {
        super.onPause()
        main.removeCallbacks(tick)
        getSystemService(LocationManager::class.java).removeUpdates(listener)
    }

    /** GPS runs only while the app is on screen. */
    private fun startLocation() {
        if (!state.loaded || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val lm = getSystemService(LocationManager::class.java)
        try {
            for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
                if (p !in lm.allProviders) continue
                lm.getLastKnownLocation(p)?.let { if (ageMs(it) < 10 * 60_000L) onLocation(it) }
                lm.requestLocationUpdates(p, 20_000L, 25f, listener, Looper.getMainLooper())
            }
        } catch (e: SecurityException) { }
    }

    private fun onLocation(loc: Location) {
        if (!state.loaded) return
        if (loc.elapsedRealtimeNanos < lastFixNanos) return   // the two providers can answer out of order
        lastFixNanos = loc.elapsedRealtimeNanos
        val now = System.currentTimeMillis()
        val tp = Trail.project(loc.latitude, loc.longitude)
        val p = SavedPos(loc.latitude, loc.longitude, tp.mile, tp.offM, now - ageMs(loc))
        Store.setPos(this, p)
        state.pos = p
        // a forecast fetched for somewhere else (phone was off for a stretch) is replaced as soon as the fix lands
        val here = state.bundle?.points?.firstOrNull { it.ahead == 0 }
        if (here != null && abs(here.mile - p.mile) > 3 && now - lastMoveRefresh > 2 * 60_000L) {
            lastMoveRefresh = now
            state.refresh(auto = true, queue = true)
        }
    }
}
