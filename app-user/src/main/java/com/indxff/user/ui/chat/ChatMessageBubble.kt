package com.indxff.user.ui.chat

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.indxff.core.ui.theme.IndxffColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_REACTIONS = listOf("👍", "❤️", "🔥", "😂", "😮")

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatMessageBubble(
    senderLabel: String?,
    text: String,
    kind: String,
    mid: String,
    durSec: Int,
    ts: Long,
    reactions: Map<String, String>,
    isMine: Boolean,
    mediaDataUrl: String?,
    isPlayingVoice: Boolean,
    onTogglePlayVoice: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
) {
    var showReactionMenu by remember { mutableStateOf(false) }
    val alignment = if (isMine) Alignment.End else Alignment.Start
    val bubbleColor = if (isMine) IndxffColors.ElectricBlue else MaterialTheme.colorScheme.surface
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val timeStr = remember(ts) {
        if (ts > 0L) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts)) else ""
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { showReactionMenu = true },
                ),
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isMine) 14.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 14.dp,
            ),
            color = bubbleColor,
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!senderLabel.isNullOrBlank() && !isMine) {
                    Text(
                        text = senderLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = IndxffColors.MetallicGold,
                        fontWeight = FontWeight.Bold,
                    )
                }

                when (kind) {
                    "img" -> MediaImagePreview(mediaDataUrl = mediaDataUrl)
                    "voice" -> VoiceNotePill(
                        durSec = durSec,
                        isPlaying = isPlayingVoice,
                        hasMedia = !mediaDataUrl.isNullOrBlank(),
                        isMine = isMine,
                        onToggle = { onTogglePlayVoice(mid) },
                    )
                }

                if (text.isNotBlank()) {
                    Text(text = text, color = textColor, style = MaterialTheme.typography.bodyMedium)
                }

                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End),
                )
            }

            DropdownMenu(
                expanded = showReactionMenu,
                onDismissRequest = { showReactionMenu = false },
            ) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    QUICK_REACTIONS.forEach { emoji ->
                        DropdownMenuItem(
                            text = { Text(emoji) },
                            onClick = {
                                showReactionMenu = false
                                onToggleReaction(emoji)
                            },
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
        }

        if (reactions.isNotEmpty()) {
            val grouped = reactions.values.groupingBy { it }.eachCount()
            FlowRow(
                modifier = Modifier.padding(top = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                grouped.forEach { (emoji, count) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        onClick = { onToggleReaction(emoji) },
                    ) {
                        Text(
                            text = if (count > 1) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaImagePreview(mediaDataUrl: String?) {
    if (mediaDataUrl.isNullOrBlank()) {
        Text("Loading photo...", style = MaterialTheme.typography.bodySmall)
        return
    }
    if (mediaDataUrl.startsWith("data:")) {
        val bitmap = remember(mediaDataUrl) {
            runCatching {
                val base64Part = mediaDataUrl.substringAfter("base64,", "")
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Chat image",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 220.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        }
    } else {
        AsyncImage(
            model = mediaDataUrl,
            contentDescription = "Chat image",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 220.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
    }
}

@Composable
private fun VoiceNotePill(
    durSec: Int,
    isPlaying: Boolean,
    hasMedia: Boolean,
    isMine: Boolean,
    onToggle: () -> Unit,
) {
    val tint = if (isMine) Color.White else IndxffColors.ElectricBlue
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onToggle, enabled = hasMedia, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Play voice note",
                tint = tint,
            )
        }
        Text(
            text = if (hasMedia) "Voice Note • ${durSec}s" else "Loading audio...",
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}
