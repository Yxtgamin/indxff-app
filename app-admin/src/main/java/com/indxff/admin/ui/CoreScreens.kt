package com.indxff.admin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.admin.AdminRepo
import com.indxff.admin.AdminViewModel
import com.indxff.admin.WithdrawReq
import com.indxff.core.model.UserProfile
import com.indxff.core.ui.theme.IndColors
import kotlinx.coroutines.launch

fun money(v: Double) = "₹" + if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)

@Composable
fun AdminLoginScreen(vm: AdminViewModel, deniedNote: Boolean) {
    var pass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val lockUntil by vm.lockUntil.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lockUntil) {
        while (System.currentTimeMillis() < lockUntil) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(500) }
        now = System.currentTimeMillis()
    }
    val secondsLeft = ((lockUntil - now) / 1000).coerceAtLeast(0).toInt() + if (lockUntil > now) 1 else 0
    val locked = lockUntil > now
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("INDxFF Admin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text("Owner login", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (deniedNote) Text("This account is not an owner account.", color = MaterialTheme.colorScheme.error)
        OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation())
        ErrorText(error)
        if (locked) Text("Too many wrong tries. Try again in $secondsLeft s. / $secondsLeft সেকেন্ড অপেক্ষা করুন।", color = MaterialTheme.colorScheme.error)
        PrimaryButton("Login", busy = busy, enabled = !locked && pass.isNotEmpty()) {
            busy = true; error = null
            vm.login(pass) { e -> busy = false; error = e }
        }
    }
}

@Composable
fun ChangePasswordScreen(vm: AdminViewModel) {
    var old by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Change password")
        Text("Change the first password after your first login. Use at least 8 characters.\nপ্রথমবার লগইনের পর পাসওয়ার্ড বদলান। কমপক্ষে ৮ অক্ষর দিন।", color = MaterialTheme.colorScheme.onSurfaceVariant)
        val pw = PasswordVisualTransformation()
        OutlinedTextField(old, { old = it }, label = { Text("Old password") }, singleLine = true, visualTransformation = pw, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(new1, { new1 = it }, label = { Text("New password") }, singleLine = true, visualTransformation = pw, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(new2, { new2 = it }, label = { Text("New password again") }, singleLine = true, visualTransformation = pw, modifier = Modifier.fillMaxWidth())
        ErrorText(error)
        if (ok) Text("Password changed. / পাসওয়ার্ড বদলে গেছে।", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        PrimaryButton("Change password", busy = busy) {
            error = null; ok = false
            when {
                old.isEmpty() -> error = "Enter the old password."
                new1.length < 8 -> error = "New password must be at least 8 characters."
                new1 != new2 -> error = "The two new passwords are not the same."
                new1 == old -> error = "New password must be different from the old one."
                else -> {
                    busy = true
                    vm.changePassword(old, new1) { e -> busy = false; if (e == null) { ok = true; old = ""; new1 = ""; new2 = "" } else error = e }
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(vm: AdminViewModel) {
    val users by vm.users.collectAsStateWithLifecycle()
    val matches by vm.matchCount.collectAsStateWithLifecycle()
    val wd by vm.withdraws.collectAsStateWithLifecycle()
    val pending = wd.filter { it.status == "Pending" }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionTitle("Dashboard") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Users", users.size.toString(), Modifier.weight(1f))
                StatCard("Matches", matches.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Pending withdraw", pending.size.toString(), Modifier.weight(1f))
                StatCard("Pending amount", money(pending.sumOf { it.amount }), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Total Main Balance", money(users.sumOf { it.deposit }), Modifier.weight(1f))
                StatCard("Total Winning", money(users.sumOf { it.winning }), Modifier.weight(1f))
            }
        }
        item { StatCard("Banned users", users.count { it.banned }.toString(), Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    IndCard(modifier) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
    }
}

// ---------------------------------------------------------------- users

@Composable
fun UsersScreen(vm: AdminViewModel) {
    val users by vm.users.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<UserProfile?>(null) }
    val list = users.filter { u ->
        (q.isBlank() || listOf(u.name, u.email, u.phone, u.uid).any { it.contains(q.trim(), ignoreCase = true) }) &&
            when (filter) { 1 -> u.banned; 2 -> u.role == "owner" || u.role == "moderator"; else -> true }
    }.take(100)
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search name, email, phone or UID") }, modifier = Modifier.fillMaxWidth().padding(12.dp))
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(filter == 0, { filter = 0 }, label = { Text("All") })
            FilterChip(filter == 1, { filter = 1 }, label = { Text("Banned") })
            FilterChip(filter == 2, { filter = 2 }, label = { Text("Staff") })
        }
        Text("Showing ${list.size} of ${users.size}", Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.uid }) { u ->
                IndCard(Modifier.fillMaxWidth().clickable { open = u }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.name.ifEmpty { "No Name" }, fontWeight = FontWeight.Bold)
                            Text(u.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Main ${money(u.deposit)}  •  Winning ${money(u.winning)}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (u.role == "owner") Chip("OWNER", IndColors.Gold) else if (u.role == "moderator") Chip("MOD", IndColors.Purple)
                            if (u.banned) Chip("BANNED", IndColors.Danger)
                        }
                    }
                }
            }
        }
    }
    open?.let { sel -> UserDialog(users.firstOrNull { it.uid == sel.uid } ?: sel) { open = null } }
}

@Composable
private fun UserDialog(u: UserProfile, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    var amount by remember { mutableStateOf("") }
    var ban by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    fun act(block: suspend () -> Result<Unit>) { scope.launch { msg = block().fold({ "Done" }, { it.message }) } }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(u.name.ifEmpty { "No Name" }) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(u.email); if (u.phone.isNotEmpty()) Text(u.phone)
                Text(u.uid, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Main ${money(u.deposit)}   Winning ${money(u.winning)}", fontWeight = FontWeight.SemiBold)
                if (u.banned) Text("Banned: ${u.banReason} (${u.banDuration})", color = MaterialTheme.colorScheme.error)
                HorizontalDivider()
                Text("Manual balance (negative takes away)", fontWeight = FontWeight.Bold)
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { act { AdminRepo.adjustBalance(u.uid, "deposit", amount.toDoubleOrNull() ?: 0.0) } }) { Text("Main") }
                    OutlinedButton(onClick = { act { AdminRepo.adjustBalance(u.uid, "winning", amount.toDoubleOrNull() ?: 0.0) } }) { Text("Winning") }
                    OutlinedButton(onClick = { confirm = "clear" }) { Text("Clear all", color = MaterialTheme.colorScheme.error) }
                }
                HorizontalDivider()
                Text("Role", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("user" to "User", "moderator" to "Moderator", "owner" to "Owner").forEach { (r, label) ->
                        FilterChip(u.role == r, { if (r == "owner") confirm = "owner" else act { AdminRepo.setRole(u.uid, r) } }, label = { Text(label) })
                    }
                }
                HorizontalDivider()
                if (u.banned) OutlinedButton(onClick = { act { AdminRepo.unban(u.uid) } }) { Text("Unban") }
                else OutlinedButton(onClick = { ban = true }) { Text("Ban user", color = MaterialTheme.colorScheme.error) }
                msg?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
    confirm?.let { what ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(if (what == "clear") "Clear both balances?" else "Make this user an owner?") },
            text = { Text(if (what == "clear") "Main Balance and Winning of ${u.name} become 0." else "Owners have full admin access.") },
            confirmButton = { TextButton(onClick = { confirm = null; if (what == "clear") act { AdminRepo.clearBalances(u.uid) } else act { AdminRepo.setRole(u.uid, "owner") } }) { Text("Yes") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } })
    }
    if (ban) BanDialog(u) { ban = false }
}

@Composable
private fun BanDialog(u: UserProfile, onClose: () -> Unit) {
    var reason by remember { mutableStateOf("") }
    var evidence by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("days") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose, title = { Text("Ban ${u.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!temp, { temp = false }, label = { Text("Permanent") })
                    FilterChip(temp, { temp = true }, label = { Text("Temporary") })
                }
                if (temp) {
                    OutlinedTextField(amount, { amount = it }, label = { Text("Time") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("minutes", "hours", "days").forEach { x -> FilterChip(unit == x, { unit = x }, label = { Text(x) }) }
                    }
                }
                OutlinedTextField(reason, { reason = it }, label = { Text("Reason (shown to the player)") })
                OutlinedTextField(evidence, { evidence = it }, label = { Text("Evidence (private)") })
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch { AdminRepo.ban(u.uid, reason, evidence, temp, amount.toIntOrNull() ?: 0, unit).fold({ onClose() }, { error = it.message }) }
            }) { Text("Ban") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

// ---------------------------------------------------------------- withdraws

@Composable
fun WithdrawsScreen(vm: AdminViewModel) {
    val all by vm.withdraws.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val names = remember(users) { users.associate { it.uid to it.name } }
    var tab by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Pair<WithdrawReq, Boolean>?>(null) }
    val list = all.filter { if (tab == 0) it.status == "Pending" else it.status != "Pending" }.filter {
        q.isBlank() || it.uid.contains(q, true) || it.account.contains(q, true) || (names[it.uid] ?: "").contains(q, true)
    }.take(200)

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Pending (${all.count { it.status == "Pending" }})") })
            Tab(tab == 1, { tab = 1 }, text = { Text("History") })
        }
        if (tab == 1) OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search name, UID or account") }, modifier = Modifier.fillMaxWidth().padding(12.dp))
        msg?.let { Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
        if (list.isEmpty()) CenterBox { Text("Nothing here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.uid + it.key }) { r ->
                IndCard(Modifier.fillMaxWidth()) {
                    Row {
                        Text(names[r.uid] ?: r.uid, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(money(r.amount), fontWeight = FontWeight.ExtraBold, color = IndColors.Danger)
                    }
                    Text("${r.method}  •  ${r.account}")
                    Text("${r.date}  •  ${r.status}" + if (r.reserved) "  •  reserved" else "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (r.status == "Pending") Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { confirm = r to true }, Modifier.weight(1f)) { Text("Pay") }
                        OutlinedButton(onClick = { confirm = r to false }, Modifier.weight(1f)) { Text("Reject") }
                    }
                }
            }
        }
    }
    confirm?.let { (r, pay) ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(if (pay) "Mark as Paid?" else "Reject this request?") },
            text = { Text(if (pay) "Pay ${money(r.amount)} to ${r.account} (${r.method}) first, then confirm." else "The money goes back to the player's Winning balance.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    scope.launch { msg = (if (pay) AdminRepo.payWithdraw(r) else AdminRepo.rejectWithdraw(r)).fold({ if (pay) "Marked as paid" else "Rejected" }, { it.message }) }
                }) { Text("Yes") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } })
    }
}
