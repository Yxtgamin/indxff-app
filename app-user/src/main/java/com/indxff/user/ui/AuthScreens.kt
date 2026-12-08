package com.indxff.user.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import com.indxff.user.GoogleSignIn
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import com.indxff.core.util.Phone
import com.indxff.user.GoogleNeedsLegacy
import kotlinx.coroutines.launch
import com.indxff.core.util.APP_LANGUAGES
import com.indxff.user.MainViewModel

@Composable
fun LogoHeader() {
    Image(
        painter = painterResource(com.indxff.core.R.drawable.app_logo),
        contentDescription = "INDxFF",
        modifier = Modifier.size(96.dp).clip(MaterialTheme.shapes.large),
    )
}

@Composable
fun AuthScreen(vm: MainViewModel) {
    // mode: landing (first screen) | login | register
    var mode by rememberSaveable { mutableStateOf("landing") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var referral by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var forgot by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val legacyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        scope.launch {
            val r = GoogleSignIn.finishLegacy(res.data)
            busy = false
            error = r.exceptionOrNull()?.message
        }
    }
    fun startGoogle() {
        error = null; busy = true
        scope.launch {
            val ex = GoogleSignIn.signIn(ctx).exceptionOrNull()
            if (ex is GoogleNeedsLegacy) {
                val i = GoogleSignIn.legacyIntent(ctx)
                if (i == null) {
                    busy = false
                    error = "Google login is not set up yet. Download google-services.json again after adding the SHA-1.\nGoogle login এখনো ready না। SHA-1 যোগ করে google-services.json আবার ডাউনলোড করুন।"
                } else {
                    runCatching { legacyLauncher.launch(i) }.onFailure { busy = false; error = "Google login could not open." }
                }
            } else {
                busy = false
                error = ex?.message
            }
        }
    }

    BackHandler(enabled = mode != "landing") { mode = "landing"; error = null }

    if (mode == "landing") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            LogoHeader()
            Spacer(Modifier.height(14.dp))
            Text("INDxFF", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text("Play Free Fire tournaments & earn real prizes.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(36.dp))
            // Big white Google button (official colours of the "G")
            Surface(
                modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled = !busy) { startGoogle() },
                shape = RoundedCornerShape(14.dp),
                color = Color.White, shadowElevation = 3.dp, border = BorderStroke(1.dp, Color(0xFFDADCE0)),
            ) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else {
                        Image(painterResource(com.indxff.core.R.drawable.ic_google_g), null, Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Google", color = Color(0xFF3C4043), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
                Text("  or  ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Register with email") { mode = "register"; error = null }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { mode = "login"; error = null }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
                Text("Login with email", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            ErrorText(error)
        }
        return
    }

    val register = mode == "register"
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = { mode = "landing"; error = null }) { Text("← Back") }
        }
        LogoHeader()
        Text(if (register) "Create Account" else "Welcome Back", style = MaterialTheme.typography.titleLarge)
        if (register) {
            OutlinedTextField(name, { name = it.take(30) }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) }, label = { Text("Phone number") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        if (register) OutlinedTextField(referral, { referral = it }, label = { Text("Referral code (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ErrorText(error)
        PrimaryButton(if (register) "Register" else "Login", busy = busy) {
            error = null
            if (email.isBlank() || pass.isBlank()) { error = "Please fill all fields."; return@PrimaryButton }
            if (register) {
                if (name.trim().length < 2) { error = "Please enter your name (at least 2 letters)."; return@PrimaryButton }
                val pp = Phone.problem(phone)
                if (pp.isNotEmpty()) { error = pp; return@PrimaryButton }
            }
            busy = true
            val done: (String?) -> Unit = { e -> busy = false; error = e }
            if (register) vm.register(name, email, phone, pass, referral, done) else vm.login(email, pass, done)
        }
        if (!register) TextButton(onClick = { forgot = true }) { Text("Forgot password?") }
        TextButton(onClick = { mode = if (register) "login" else "register"; error = null }) {
            Text(if (register) "Already have an account? Login" else "New here? Create an account")
        }
    }
    if (forgot) ForgotDialog(vm, email) { forgot = false }
}

@Composable
private fun ForgotDialog(vm: MainViewModel, initial: String, onClose: () -> Unit) {
    var mail by remember { mutableStateOf(initial) }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Reset password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(mail, { mail = it }, label = { Text("Email") }, singleLine = true)
                if (ok) Text("Reset link sent. Check your inbox.") else ErrorText(msg)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                msg = null
                vm.resetPassword(mail) { e -> if (e == null) ok = true else msg = e }
            }) { Text("Send link") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

@Composable
fun VerifyEmailScreen(vm: MainViewModel, email: String) {
    var msg by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        LogoHeader()
        Text("Verify your email", style = MaterialTheme.typography.titleLarge)
        Text("We sent a link to $email. Open it, then tap the button below.", textAlign = TextAlign.Center)
        msg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        PrimaryButton("I have verified") {
            vm.checkVerified { ok -> msg = if (ok) null else "Not verified yet. Please open the link in your email." }
        }
        OutlinedButton(onClick = { vm.resendVerification { e -> msg = e ?: "Verification email sent again." } },
            modifier = Modifier.fillMaxWidth()) { Text("Resend email") }
        TextButton(onClick = { vm.signOut() }) { Text("Sign out") }
    }
}

@Composable
fun LanguageScreen(vm: MainViewModel) {
    Column(Modifier.fillMaxSize().padding(24.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Choose your language", style = MaterialTheme.typography.titleLarge)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(APP_LANGUAGES) { l ->
                IndCard(Modifier.fillMaxWidth().clickable { vm.setLang(l.code) }) {
                    Text(l.nativeName, style = MaterialTheme.typography.titleMedium)
                    Text(l.englishName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IntroScreen(vm: MainViewModel, images: List<String>) {
    val pager = rememberPagerState(pageCount = { images.size })
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
            AsyncImage(images[page], null, Modifier.fillMaxSize().padding(16.dp), contentScale = ContentScale.Fit)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(8.dp)) {
            repeat(images.size) { i ->
                Box(Modifier.size(if (i == pager.currentPage) 10.dp else 7.dp).clip(CircleShape)
                    .background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
            }
        }
        val last = pager.currentPage == images.lastIndex
        PrimaryButton(if (last) "Get Started" else "Next", Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            if (last) vm.finishIntro() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
        }
    }
}

