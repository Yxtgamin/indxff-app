package com.indxff.user.data

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Records short AAC voice notes (.m4a) and plays remote/data-URI voice messages via Media3 ExoPlayer.
 */
class VoiceAudioHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartedAt: Long = 0L

    private var player: ExoPlayer? = null
    private val _playingMid = MutableStateFlow<String?>(null)
    val playingMid: StateFlow<String?> = _playingMid.asStateFlow()

    fun startRecording(): Result<Unit> = runCatching {
        stopRecording(discard = true)
        val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioSamplingRate(16000)
        mr.setAudioEncodingBitRate(32000)
        mr.setOutputFile(outFile.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        recordingFile = outFile
        recordingStartedAt = System.currentTimeMillis()
    }

    fun stopRecording(discard: Boolean = false): Pair<String, Int>? {
        val file = recordingFile
        val durSec = ((System.currentTimeMillis() - recordingStartedAt) / 1000L).toInt().coerceAtLeast(1)
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        recordingFile = null
        if (discard || file == null || !file.exists()) {
            file?.delete()
            return null
        }
        val bytes = file.readBytes()
        file.delete()
        if (bytes.isEmpty()) return null
        val dataUrl = "data:audio/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        return dataUrl to durSec
    }

    fun togglePlayback(mid: String, audioUrlOrData: String) {
        if (_playingMid.value == mid) {
            stopPlayback()
            return
        }
        stopPlayback()
        val uri = if (audioUrlOrData.startsWith("data:")) {
            val base64Part = audioUrlOrData.substringAfter("base64,", "")
            val decoded = runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull() ?: return
            val tmp = File(context.cacheDir, "play_${mid.hashCode()}.m4a")
            tmp.writeBytes(decoded)
            Uri.fromFile(tmp)
        } else {
            Uri.parse(audioUrlOrData)
        }
        val exo = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
            addListener(object : androidx.media3.common.Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                        _playingMid.value = null
                    }
                }
            })
        }
        player = exo
        _playingMid.value = mid
    }

    fun stopPlayback() {
        runCatching { player?.release() }
        player = null
        _playingMid.value = null
    }

    fun encodeImageUriDataUrl(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            if (bytes.size > 2_000_000) return@runCatching null
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }.getOrNull()
}
