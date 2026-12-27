package org.trailcompanion.at

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.roundToInt

/** Bug reports and ideas, sent to a small relay that writes them onto the project's public issue list. No account needed. */
object Report {
    const val SHORTEST = 10
    const val LONGEST = 1000

    /** What goes along with the words. The trail mile is only added when the hiker switches it on. */
    fun about(ctx: Context, state: AppState, withMile: Boolean): LinkedHashMap<String, String> = linkedMapOf(
        "version" to BuildConfig.VERSION_NAME,
        "android" to Build.VERSION.RELEASE,
        "phone" to "${Build.MANUFACTURER} ${Build.MODEL}",
        "direction" to if (state.nobo) "northbound" else "southbound",
        "map" to if (MapFile.ready) "downloaded" else "not downloaded",
        "barometer" to if (ctx.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_PRESSURE) != null) "yes" else "no",
        "mile" to (state.pos?.takeIf { withMile }?.let { it.mile.roundToInt().toString() } ?: "not shared"),
    )

    /** Sends on a worker thread and answers on the main one: the issue number, or a plain reason it failed. */
    fun send(kind: String, text: String, about: Map<String, String>, done: (number: Int?, problem: String?) -> Unit) {
        thread {
            val result: Pair<Int?, String?> = try {
                val c = URL(BuildConfig.REPORT_URL).openConnection() as HttpURLConnection
                c.connectTimeout = 15000; c.readTimeout = 25000
                c.requestMethod = "POST"; c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("User-Agent", "ATTrailCompanion/${BuildConfig.VERSION_NAME} (Android hiking app)")
                try {
                    c.outputStream.use { it.write(JSONObject().put("kind", kind).put("text", text).put("about", JSONObject(about)).toString().toByteArray()) }
                    when (val code = c.responseCode) {
                        201 -> JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getInt("number") to null
                        429 -> null to "Too many reports just now. Wait a minute and send it again."
                        else -> null to "The report desk could not take it ($code). Try again later; your words are kept here."
                    }
                } finally { c.disconnect() }
            } catch (e: Exception) { null to "No connection. Your words are kept here: send it when there is signal." }
            Handler(Looper.getMainLooper()).post { done(result.first, result.second) }
        }
    }
}

@Composable
fun ReportScreen(state: AppState, close: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalLook.current
    var kind by rememberSaveable { mutableStateOf("bug") }
    var text by rememberSaveable { mutableStateOf("") }
    var withMile by rememberSaveable { mutableStateOf(false) }
    var sending by rememberSaveable { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf<Int?>(null) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    val about = Report.about(ctx, state, withMile)

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TrailHeader("Bugs and ideas", tall = false, onBack = close)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            if (sent != null) {
                Panel {
                    Label("Sent")
                    Text("Thank you. It is number $sent on the list.", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 2.dp))
                    Small("Reports are public at github.com/TheRealCongo/AT-Trail-Companion/issues, where you can follow what happens to it.")
                    Box(Modifier.padding(top = 10.dp)) { PillButton("Done", close) }
                }
                return@Column
            }
            Panel {
                Label("What is it?")
                Segmented(listOf("bug" to "Something is wrong", "idea" to "I have an idea"), kind, Modifier.padding(top = 8.dp)) { kind = it }
                OutlinedTextField(
                    value = text, onValueChange = { if (it.length <= Report.LONGEST) text = it }, enabled = !sending,
                    placeholder = { Text(if (kind == "bug") "What happened, and what were you doing?" else "What would make this better on the trail?") },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(170.dp),
                )
                Small("${text.trim().length} of ${Report.LONGEST}. No account needed. Please leave out names, phone numbers and anything private: reports are posted on a public page.")
            }
            Panel {
                Label("Sent along with it")
                Spacer(Modifier.height(4.dp))
                Small(about.entries.joinToString("\n") { "${it.key.replaceFirstChar(Char::uppercase)}: ${it.value}" }, c.ink)
                SwitchRow("Include my trail mile", "Helps with a wrong or missing stop. It shows on the public page.", withMile) { withMile = it }
            }
            Panel {
                problem?.let { Text(it, color = c.warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp)) }
                when {
                    sending -> Small("Sending\u2026")
                    text.trim().length < Report.SHORTEST -> Small("Write at least ${Report.SHORTEST} letters to send.")
                    else -> PillButton(if (kind == "bug") "Send bug report" else "Send idea") {
                        sending = true; problem = null
                        Report.send(kind, text.trim(), about) { number, why -> sending = false; sent = number; problem = why }
                    }
                }
            }
        }
    }
}
