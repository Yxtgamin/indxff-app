package com.indxff.user.ui.community

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.Offer
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.CommunityAndStoreUiState

@Composable
fun OffersScreen(
    uiState: CommunityAndStoreUiState,
    onSubmitProof: (offerId: String, imageUrl: String, note: String) -> Unit,
    onClearNotices: () -> Unit,
) {
    val context = LocalContext.current
    var proofOffer by remember { mutableStateOf<Offer?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Partner Offers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Complete partner steps and submit proof to earn non-redeemable virtual points.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
            }
        }
        if (uiState.offers.isEmpty()) {
            item {
                IndxffCard {
                    Text(
                        text = "No live partner offers right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(uiState.offers, key = { it.id }) { offer ->
            val claimed = offer.claimKey in uiState.claimedOfferKeys
            IndxffCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(offer.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        text = "+${offer.reward.toLong()} pts",
                        color = IndxffColors.MetallicGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (offer.desc.isNotBlank()) {
                    Text(offer.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onClearNotices()
                        if (offer.link.startsWith("http://") || offer.link.startsWith("https://")) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(offer.link))) }
                        }
                    }) { Text("Open Link") }

                    Button(
                        enabled = !claimed && !uiState.busy,
                        onClick = { proofOffer = offer },
                    ) { Text(if (claimed) "Claimed" else "Submit Proof") }
                }
            }
        }
    }

    proofOffer?.let { offer ->
        var imageUrl by rememberSaveable { mutableStateOf("") }
        var note by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { proofOffer = null },
            title = { Text("Submit Offer Proof") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Screenshot URL") })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (Optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitProof(offer.id, imageUrl, note)
                    proofOffer = null
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { proofOffer = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun PromotionsScreen(
    uiState: CommunityAndStoreUiState,
    onSubmitPromotion: (platform: String, link: String, days: Int, costPoints: Double) -> Unit,
) {
    val platforms = listOf("YouTube", "Instagram", "Telegram", "Website")
    val dayTiers = listOf(1 to 50.0, 3 to 120.0, 7 to 250.0, 14 to 450.0)
    var platform by rememberSaveable { mutableStateOf(platforms.first()) }
    var link by rememberSaveable { mutableStateOf("") }
    var selectedIdx by rememberSaveable { mutableIntStateOf(0) }
    val (days, cost) = dayTiers[selectedIdx]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Promote Your Channel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    platforms.forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                    }
                }
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Channel / Page URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Duration & Virtual Points Tier", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayTiers.forEachIndexed { idx, (d, pts) ->
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = { selectedIdx = idx },
                            label = { Text("${d}d • ${pts.toLong()} pts") },
                        )
                    }
                }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                IndxffGradientButton(
                    text = if (uiState.busy) "Submitting..." else "Submit Promotion ($days days)",
                    enabled = !uiState.busy,
                    onClick = { onSubmitPromotion(platform, link, days, cost) },
                )
            }
        }

        item {
            Text("My Promotions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(uiState.myPromos, key = { it.id }) { promo ->
            IndxffCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(promo.platform, fontWeight = FontWeight.Bold)
                    Text(
                        text = promo.status,
                        color = when (promo.status.lowercase()) {
                            "approved" -> IndxffColors.SuccessGreen
                            "rejected" -> IndxffColors.DangerRed
                            else -> IndxffColors.MetallicGold
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(promo.link, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
