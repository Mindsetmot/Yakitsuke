package id.sakuverse.yakitsuke

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.sakuverse.encode.Encoder
import io.github.peerless2012.ass.Ass
import java.io.File
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Surface(Modifier.fillMaxSize()) { Screen() } } }
    }

    @Composable
    private fun Screen() {
        var video by remember { mutableStateOf<Uri?>(null) }
        var sub by remember { mutableStateOf<Uri?>(null) }
        var progress by remember { mutableIntStateOf(0) }
        var session by remember { mutableStateOf<Long?>(null) }
        var busy by remember { mutableStateOf(false) }
        var status by remember { mutableStateOf("Siap") }

        fun done(text: String) = runOnUiThread {
            status = text; busy = false; session = null
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { video = it ?: video }
        val pickSub = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { sub = it ?: sub }
        val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { out ->
            val v = video; val s = sub
            if (out == null || v == null || s == null) return@rememberLauncherForActivityResult
            busy = true; progress = 0; status = "Memproses..."
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            thread {
                try {
                    val file = File(cacheDir, "input.ass")
                    contentResolver.openInputStream(s)!!.use { i -> file.outputStream().use { i.copyTo(it) } }
                    val id = Encoder.hardsubAss(applicationContext, v, file, out,
                        onProgress = { p -> runOnUiThread { progress = p } },
                        onFinish = { r, log ->
                            done(when (r) {
                                Encoder.Result.DONE -> "Selesai!"
                                Encoder.Result.STOPPED -> "Dihentikan, hasil sampai sini disimpan."
                                Encoder.Result.FAILED -> "Gagal:\n$log"
                            })
                        })
                    runOnUiThread { if (busy) session = id }
                } catch (e: Throwable) {
                    done("Gagal: $e")
                }
            }
        }

        Column(
            Modifier.safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Yakitsuke 0.1 (tes hardsub ASS)", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { pickVideo.launch(arrayOf("video/*")) }, enabled = !busy) {
                Text(if (video == null) "Pilih video" else "Video dipilih")
            }
            OutlinedButton(onClick = { pickSub.launch(arrayOf("*/*")) }, enabled = !busy) {
                Text(if (sub == null) "Pilih subtitle .ass" else "Subtitle dipilih")
            }
            Button(onClick = { saveAs.launch("hasil_VEncode.mp4") }, enabled = !busy && video != null && sub != null) {
                Text("Mulai hardsub")
            }
            if (busy) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                Text("$progress%")
                Button(onClick = { session?.let(Encoder::stop) }, enabled = session != null) { Text("Stop") }
            }
            OutlinedButton(enabled = !busy, onClick = {
                status = try { Ass().createTrack(); "ass-kt OK" } catch (e: Throwable) { "ass-kt gagal: $e" }
            }) { Text("Tes ass-kt") }
            Text(status)
        }
    }
}
