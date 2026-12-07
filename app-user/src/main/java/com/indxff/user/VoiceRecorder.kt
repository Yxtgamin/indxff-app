package com.indxff.user

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import java.io.File

/** Records a short voice note (AAC, 24 kbps, like the web app) and returns it as a data: url. */
class VoiceRecorder(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var startMs = 0L

    fun start(): Boolean {
        val f = File(ctx.cacheDir, "rec_${System.currentTimeMillis()}.m4a")
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(24000)
            r.setAudioSamplingRate(16000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r; file = f; startMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            runCatching { r.release() }
            false
        }
    }

    /** Returns (data-url, seconds) or null if it was too short or failed. */
    fun stop(): Pair<String, Int>? {
        val r = rec ?: return null
        rec = null
        val secs = ((System.currentTimeMillis() - startMs) / 1000).toInt()
        val f = file
        try { r.stop() } catch (e: Exception) { runCatching { r.release() }; f?.delete(); return null }
        r.release()
        if (f == null || secs < 1) { f?.delete(); return null }
        val bytes = f.readBytes()
        f.delete()
        return "data:audio/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP) to secs
    }

    fun cancel() {
        val r = rec ?: return
        rec = null
        runCatching { r.stop() }
        runCatching { r.release() }
        file?.delete()
    }
}
