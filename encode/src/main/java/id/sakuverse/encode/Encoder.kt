package id.sakuverse.encode

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File

object Encoder {
    enum class Result { DONE, STOPPED, FAILED }

    /** Hardsub ASS. Dipanggil dari background thread (ffprobe sinkron). */
    fun hardsubAss(
        context: Context,
        video: Uri,
        subtitle: File,
        output: Uri,
        onProgress: (Int) -> Unit,
        onFinish: (Result, String) -> Unit,
    ): Long {
        FFmpegKitConfig.setFontDirectory(context, "/system/fonts", emptyMap())

        // Parameter SAF hanya sekali pakai, jadi ffprobe dan ffmpeg minta masing-masing.
        val probe = FFprobeKit.getMediaInformation(FFmpegKitConfig.getSafParameterForRead(context, video))
        val durationMs = (probe.mediaInformation?.duration?.toDoubleOrNull() ?: 0.0) * 1000

        val filter = "ass=filename='${subtitle.absolutePath}':fontsdir=/system/fonts"
        val args = arrayOf(
            "-y", "-i", FFmpegKitConfig.getSafParameterForRead(context, video),
            "-vf", filter,
            "-c:v", "libx264", "-preset", "superfast", "-pix_fmt", "yuv420p",
            "-c:a", "copy",
            FFmpegKitConfig.getSafParameterForWrite(context, output),
        )
        val session = FFmpegKit.executeWithArgumentsAsync(
            args,
            { s ->
                val result = when {
                    ReturnCode.isSuccess(s.returnCode) -> Result.DONE
                    ReturnCode.isCancel(s.returnCode) -> Result.STOPPED
                    else -> Result.FAILED
                }
                onFinish(result, s.allLogsAsString.takeLast(1500))
            },
            null,
            { stats ->
                if (durationMs > 0) onProgress((stats.time.toDouble() * 100 / durationMs).toInt().coerceIn(0, 100))
            },
        )
        return session.sessionId
    }

    /** Berhenti rapi: FFmpeg menutup file, hasil sampai titik ini tetap tersimpan. */
    fun stop(sessionId: Long) = FFmpegKit.cancel(sessionId)
}
