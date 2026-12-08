package com.indxff.user.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.core.util.Phone
import com.indxff.user.ImageUtils
import com.indxff.user.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Edit Profile: photo (gallery, square crop, 256 px JPEG), name, phone. Email is read-only. Rules copied from the web app. */
@Composable
fun EditProfileScreen(vm: MainViewModel, onDone: () -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val auth by vm.auth.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(profile?.uid) { mutableStateOf(profile?.name ?: "") }
    var phone by remember(profile?.uid) { mutableStateOf(Phone.norm(profile?.phone)) }
    // changePhoto = false: keep the old photo. photo = null with changePhoto = true: remove it.
    var changePhoto by remember { mutableStateOf(false) }
    var newPhoto by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val url = withContext(Dispatchers.IO) { runCatching { ImageUtils.squareAvatar(ctx, uri) }.getOrNull() }
            if (url == null) error = "This file is not a valid image. / এটা সঠিক ছবি না।"
            else { newPhoto = url; changePhoto = true; error = null }
        }
    }

    val shownPhoto = if (changePhoto) (newPhoto ?: "") else (profile?.photo ?: "")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Edit Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Box(Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(3.dp).clip(CircleShape)) { Avatar(shownPhoto, 96) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { picker.launch("image/*") }) {
                Icon(Icons.Filled.Image, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Choose Photo")
            }
            OutlinedButton(onClick = { changePhoto = true; newPhoto = null }) { Text("Remove") }
        }
        OutlinedTextField(name, { name = it.take(30) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            phone, { phone = it.filter { c -> c.isDigit() }.take(15) }, label = { Text("Phone Number") }, singleLine = true,
            prefix = { Text("+91 ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            (profile?.email ?: "").ifEmpty { auth.email }, {}, label = { Text("Email (cannot be changed)") },
            singleLine = true, readOnly = true, enabled = false, modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error)
        if (saved) Text("Profile updated!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        PrimaryButton("Save", busy = busy) {
            error = null; saved = false
            val clean = name.replace(Regex("\\s+"), " ").trim()
            if (clean.length < 2) { error = "Please enter your name (at least 2 letters)."; return@PrimaryButton }
            val pp = Phone.problem(phone)
            if (pp.isNotEmpty()) { error = pp; return@PrimaryButton }
            busy = true
            vm.saveProfile(clean, phone, newPhoto, changePhoto) { e ->
                busy = false
                if (e == null) { saved = true; changePhoto = false; newPhoto = null; onDone() } else error = e
            }
        }
        TextButton(onClick = onDone) { Text("Cancel") }
    }
}

/** Google users have no phone: ask once (same rules as the register form). */
@Composable
fun CompleteProfileScreen(vm: MainViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    var name by remember(profile?.uid) { mutableStateOf(profile?.name ?: "") }
    var phone by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        LogoHeader()
        Text("Complete your profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text("Please add your mobile number once. We need it for prizes and support.\nআপনার মোবাইল নম্বর একবার দিন।",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(name, { name = it.take(30) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            phone, { phone = it.filter { c -> c.isDigit() }.take(15) }, label = { Text("Phone Number") }, singleLine = true,
            prefix = { Text("+91 ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error)
        PrimaryButton("Continue", busy = busy) {
            error = null
            val clean = name.replace(Regex("\\s+"), " ").trim()
            if (clean.length < 2) { error = "Please enter your name (at least 2 letters)."; return@PrimaryButton }
            val pp = Phone.problem(phone)
            if (pp.isNotEmpty()) { error = pp; return@PrimaryButton }
            busy = true
            vm.saveProfile(clean, phone, null, false) { e -> busy = false; error = e }
        }
        TextButton(onClick = { vm.signOut() }) { Text("Logout") }
    }
}
