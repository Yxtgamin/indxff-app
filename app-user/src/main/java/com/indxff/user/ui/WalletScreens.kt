package com.indxff.user.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.core.data.Repos
import com.indxff.core.data.WalletResult
import com.indxff.core.model.GiftCode
import com.indxff.core.ui.theme.IndColors
import com.indxff.user.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun WalletScreen(vm: MainViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val txs by vm.transactions.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var withdraw by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IndCard(Modifier.weight(1f)) {
                    Text("Main Balance", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmtMoney(profile?.deposit ?: 0.0), style = MaterialTheme.typography.titleLarge)
                }
                IndCard(Modifier.weight(1f)) {
                    Text("Winning", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmtMoney(profile?.winning ?: 0.0), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (settings.features.withdrawEnabled) item { PrimaryButton("Withdraw") { withdraw = true } }
        item { Text("Transaction History", style = MaterialTheme.typography.titleMedium) }
        if (txs.isEmpty()) item { Text("No transactions yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(txs, key = { it.id }) { t ->
            IndCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.type, fontWeight = FontWeight.SemiBold)
                        if (t.method.isNotEmpty()) Text(t.method, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${t.date}  •  ${t.status}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        (if (t.isCredit) "+" else "-") + fmtMoney(t.amount), fontWeight = FontWeight.Bold,
                        color = if (t.isCredit) IndColors.Success else IndColors.Danger,
                    )
                }
            }
        }
    }
    if (withdraw) WithdrawDialog(vm) { withdraw = false }
}

@Composable
private fun WithdrawDialog(vm: MainViewModel, onClose: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val methods = settings.paymentMethods.filter { it.enabled }
    val txs by vm.transactions.collectAsStateWithLifecycle()
    val used = txs.count { it.type == "Withdraw" && it.status != "Rejected" }
    val minWd = if (used == 0) settings.withdrawFirstMin else settings.withdrawNextMin
    var method by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Withdraw") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Only Winning balance can be withdrawn: ${fmtMoney(profile?.winning ?: 0.0)}")
                Text(if (used == 0) "First withdrawal: minimum ${fmtMoney(minWd)}. From the next one, minimum is ${fmtMoney(settings.withdrawNextMin)}." else "Minimum withdrawal: ${fmtMoney(minWd)}")
                if (settings.withdrawRules.isNotEmpty()) Text(settings.withdrawRules, style = MaterialTheme.typography.bodyMedium)
                if (methods.isEmpty()) Text("No payment method is available right now.", color = MaterialTheme.colorScheme.error)
                methods.forEach { pm ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(method == pm.name, { method = pm.name }); Text(pm.name)
                    }
                }
                OutlinedTextField(account, { account = it }, label = { Text("Account / UPI / number") }, singleLine = true)
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                if (done) Text("Request sent. It is pending approval.", color = IndColors.Success) else ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && !done, onClick = {
                val a = amount.toDoubleOrNull() ?: 0.0
                error = when {
                    method.isEmpty() -> "Choose a payment method."
                    account.isBlank() -> "Enter your account details."
                    a <= 0 -> "Enter a valid amount."
                    a < minWd -> "Minimum withdraw is ${fmtMoney(minWd)}."
                    a > (profile?.winning ?: 0.0) -> "Not enough winning balance."
                    else -> null
                }
                if (error != null) return@TextButton
                busy = true
                scope.launch {
                    when (val r = Repos.wallet.requestWithdraw(a, method, account.trim())) {
                        is WalletResult.Ok -> { done = true; busy = false }
                        is WalletResult.Error -> { error = r.message; busy = false }
                    }
                }
            }) { Text(if (busy) "Sending..." else "Request") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

@Composable
fun GiftScreen(vm: MainViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    Column {
        TabRow(selectedTabIndex = tab) {
            listOf("Create", "Claim", "My Codes").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> GiftCreate()
            1 -> GiftClaim()
            else -> GiftList(vm)
        }
    }
}

@Composable
private fun GiftCreate() {
    var amount by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Create a gift code. The amount is taken from Main Balance first, then Winning.")
        OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        ErrorText(error)
        PrimaryButton("Create code", busy = busy) {
            val a = amount.toDoubleOrNull() ?: 0.0
            if (a <= 0) { error = "Enter a valid amount."; return@PrimaryButton }
            busy = true; error = null
            scope.launch {
                when (val r = Repos.wallet.giftCreate(a)) {
                    is WalletResult.Ok -> { code = r.value; amount = "" }
                    is WalletResult.Error -> error = r.message
                }
                busy = false
            }
        }
        code?.let { CodeActions(it) }
    }
}

@Composable
private fun CodeActions(code: String) {
    val clip = LocalClipboardManager.current
    val ctx = LocalContext.current
    IndCard(Modifier.fillMaxWidth()) {
        Text(code, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { clip.setText(AnnotatedString(code)) }) { Text("Copy") }
            OutlinedButton(onClick = {
                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Claim your INDxFF gift: $code") }
                ctx.startActivity(Intent.createChooser(i, "Share code"))
            }) { Text("Share") }
        }
    }
}

@Composable
private fun GiftClaim() {
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(code, { code = it.uppercase() }, label = { Text("GIFT-XXXX-XXXX") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (ok) Text(msg ?: "", color = IndColors.Success) else ErrorText(msg)
        PrimaryButton("Claim", busy = busy) {
            if (code.isBlank()) { msg = "Enter a code."; return@PrimaryButton }
            busy = true; msg = null
            scope.launch {
                when (val r = Repos.wallet.giftClaim(code)) {
                    is WalletResult.Ok -> { ok = true; msg = "${fmtMoney(r.value)} added to your Main Balance."; code = "" }
                    is WalletResult.Error -> { ok = false; msg = r.message }
                }
                busy = false
            }
        }
    }
}

@Composable
private fun GiftList(vm: MainViewModel) {
    val codes by vm.giftCodes.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ErrorText(error) }
        if (codes.isEmpty()) item { Text("You have not created any codes.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(codes, key = { it.code }) { g -> GiftRow(g) { scope.launch {
            val r = Repos.wallet.giftCancel(g.code)
            error = (r as? WalletResult.Error)?.message
        } } }
    }
}

@Composable
private fun GiftRow(g: GiftCode, onCancel: () -> Unit) {
    val status = when { g.claimed -> "Claimed"; g.cancelled -> "Cancelled"; else -> "Active" }
    IndCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(g.code, fontWeight = FontWeight.Bold)
                Text("${fmtMoney(g.amount)}  •  $status", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (status == "Active") TextButton(onClick = onCancel) { Text("Cancel") }
        }
        if (status == "Active") CodeActions(g.code)
    }
}
