package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminCommunityUiState
import com.indxff.admin.vm.AdminTournamentsUiState
import com.indxff.core.model.Banner
import com.indxff.core.model.Offer
import com.indxff.core.model.OfferProof
import com.indxff.core.model.PromoRequest
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminBannersScreen(
    uiState: AdminTournamentsUiState,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var image by rememberSaveable { mutableStateOf("") }
    var link by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Add Home Banner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = image, onValueChange = { image = it }, label = { Text("Image URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("Target Link (optional)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (image.isNotBlank()) {
                            onSaveBanner(Banner(title = title.trim(), image = image.trim(), link = link.trim(), order = uiState.banners.size))
                            title = ""; image = ""; link = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save Banner") }
            }
        }
        items(uiState.banners, key = { it.id }) { b ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(b.title.ifBlank { "Banner" }, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { onDeleteBanner(b.id) }) { Text("Delete", color = IndxffColors.DangerRed) }
                }
                Text(b.image, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AdminOffersScreen(
    uiState: AdminCommunityUiState,
    onSaveOffer: (Offer) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onReviewProof: (OfferProof, Boolean, Double) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var platform by rememberSaveable { mutableStateOf("YouTube") }
    var link by rememberSaveable { mutableStateOf("") }
    var rewardStr by rememberSaveable { mutableStateOf("10") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Create Offer Task", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = platform, onValueChange = { platform = it }, label = { Text("Platform") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rewardStr, onValueChange = { rewardStr = it }, label = { Text("Reward Pts") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("Action URL") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (title.isNotBlank() && link.isNotBlank()) {
                            onSaveOffer(Offer(title = title.trim(), platform = platform.trim(), link = link.trim(), reward = rewardStr.toDoubleOrNull() ?: 10.0))
                            title = ""; link = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Publish Offer") }
            }
        }
        items(uiState.offers, key = { it.id }) { o ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(o.title, fontWeight = FontWeight.Bold)
                    Text("${o.reward.toLong()} pts", color = IndxffColors.MetallicGold)
                }
                Text("${o.platform} • ${o.link}", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { onDeleteOffer(o.id) }) { Text("Delete", color = IndxffColors.DangerRed) }
            }
        }
        item { Text("Pending Offer Proofs (${uiState.offerProofs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.offerProofs, key = { it.id }) { p ->
            val reward = uiState.offers.firstOrNull { it.id == p.offerId }?.reward ?: 10.0
            IndxffCard {
                Text("Offer: ${p.offerId.take(10)} • ${p.status}", fontWeight = FontWeight.Bold)
                Text("UID: ${p.uid.take(12)} • ${p.note.ifBlank { p.imageUrl }}", style = MaterialTheme.typography.bodySmall)
                if (p.status.equals("Pending", ignoreCase = true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onReviewProof(p, true, reward) }) { Text("Approve (+${reward.toLong()})") }
                        OutlinedButton(onClick = { onReviewProof(p, false, 0.0) }) { Text("Reject") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPromosScreen(
    uiState: AdminCommunityUiState,
    onReviewPromo: (PromoRequest, Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Promotion Requests (${uiState.promos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.promos, key = { it.id }) { p ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${p.platform} (${p.targetClicks} clicks)", fontWeight = FontWeight.Bold)
                    Text(p.status, color = IndxffColors.MetallicGold)
                }
                Text("Cost: ${p.costPoints.toLong()} pts • ${p.link}", style = MaterialTheme.typography.bodySmall)
                if (p.status.equals("Pending", ignoreCase = true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onReviewPromo(p, true) }) { Text("Approve") }
                        OutlinedButton(onClick = { onReviewPromo(p, false) }) { Text("Reject & Refund") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNotificationsScreen(
    uiState: AdminCommunityUiState,
    onSendPush: (title: String, body: String, targetUid: String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var targetUid by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Send Push Notification (FCM)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = targetUid,
                    onValueChange = { targetUid = it },
                    label = { Text("Target UID (blank = Global Broadcast)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            onSendPush(title.trim(), body.trim(), targetUid.trim())
                            title = ""; body = ""; targetUid = ""
                        }
                    },
                    enabled = !uiState.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (uiState.busy) "Sending..." else "Send Push Notification") }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
