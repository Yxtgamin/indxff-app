package com.indxff.user.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.indxff.core.model.UserProfile
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.ValidationUtils

@Composable
fun LeaderboardScreen(players: List<UserProfile>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Leaderboard",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Ranked by winning virtual points earned in INDxFF tournaments.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (players.isEmpty()) {
            item {
                IndxffCard {
                    Text(
                        text = "Leaderboard standings will appear once player scores are available.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val top3 = players.take(3)
                    top3.forEachIndexed { idx, user ->
                        PodiumCard(
                            rank = idx + 1,
                            user = user,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            itemsIndexed(players.drop(3)) { idx, user ->
                val rank = idx + 4
                IndxffCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("#$rank  ${user.displayName}", fontWeight = FontWeight.Bold)
                            Text(
                                text = "${user.matches} matches",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = ValidationUtils.formatPoints(user.winning),
                            fontWeight = FontWeight.Bold,
                            color = IndxffColors.MetallicGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumCard(
    rank: Int,
    user: UserProfile,
    modifier: Modifier = Modifier,
) {
    val accent = when (rank) {
        1 -> IndxffColors.MetallicGold
        2 -> Color(0xFFB8C2D6)
        else -> Color(0xFFCD7F32)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = accent)
            Text("#$rank", fontWeight = FontWeight.ExtraBold, color = accent)
            Text(
                text = user.displayName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = ValidationUtils.formatPoints(user.winning),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
