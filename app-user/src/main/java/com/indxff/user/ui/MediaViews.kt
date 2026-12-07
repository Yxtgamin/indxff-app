package com.indxff.user.ui

import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.indxff.core.data.Repos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Small in-memory cache so a photo is downloaded from chat_media only once. */
object MediaCache {
    val map = HashMap<String, String>()
    suspend fun get(mid: String): String? =
        map[mid] ?: Repos.chat.loadMedia(mid)?.also { map[mid] = it }
}

@Composable
fun ImageMessage(mid: String, w: Int, h: Int) {
    val data by produceState<String?>(null, mid) { value = MediaCache.get(mid) }
    var big by remember { mutableStateOf(false) }
    val ratio = if (w > 0 && h > 0) (w.toFloat() / h).coerceIn(0.5f, 2f) else 1f
    val d = data
    if (d == null) {
        Box(Modifier.width(200.dp).aspectRatio(ratio).clip(RoundedCornerShape12), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    } else {
        UrlImage(d, Modifier.width(220.dp).aspectRatio(ratio).clip(RoundedCornerShape12).clickable { big = true }, ContentScale.Crop)
        if (big) Dialog(onDismissRequest = { big = false }) {
            UrlImage(d, Modifier.fillMaxWidth().clip(RoundedCornerShape12).clickable { big = false }, ContentScale.Fit)
        }
    }
}

private val RoundedCornerShape12 = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)

@Composable
fun VoiceMessage(mid: String, dur: Int, color: Color) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val player = remember { ExoPlayer.Builder(ctx).build() }
    DisposableEffect(Unit) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) { player.pause(); player.seekTo(0); playing = false }
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l); player.release() }
    }
    Row(
        Modifier.clickable(enabled = !loading) {
            if (playing) { player.pause(); return@clickable }
            scope.launch {
                if (player.mediaItemCount == 0) {
                    loading = true
                    val data = MediaCache.get(mid)
                    val file = data?.let {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val f = File(ctx.cacheDir, "voice_$mid.m4a")
                                f.writeBytes(Base64.decode(it.substringAfter("base64,"), Base64.DEFAULT)); f
                            }.getOrNull()
                        }
                    }
                    loading = false
                    if (file == null) { failed = true; return@launch }
                    player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                    player.prepare()
                }
                player.play()
            }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = color)
        else Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play", tint = color, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (failed) "Could not play" else "Voice message  %d:%02d".format(dur / 60, dur % 60), color = color, fontWeight = FontWeight.SemiBold)
    }
}
