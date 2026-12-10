package com.indxff.user.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.indxff.user.ui.auth.AuthScreen
import com.indxff.user.ui.auth.DeviceBlockedGateScreen
import com.indxff.user.ui.auth.ForcedUpdateGateScreen
import com.indxff.user.ui.auth.IntroSlidesScreen
import com.indxff.user.ui.auth.LanguageSelectorScreen
import com.indxff.user.ui.auth.MaintenanceGateScreen
import com.indxff.user.ui.auth.RemovedAccountGateScreen
import com.indxff.user.ui.auth.SplashLoadingScreen
import com.indxff.user.ui.auth.SuspendedGateScreen
import com.indxff.user.ui.auth.VerifyEmailScreen
import com.indxff.user.vm.ActiveGate
import com.indxff.user.vm.AppGateViewModel
import com.indxff.user.vm.ChatAndGroupViewModel
import com.indxff.user.vm.CommunityAndStoreViewModel
import com.indxff.user.vm.DailyTasksViewModel
import com.indxff.user.vm.HomeAndMatchViewModel
import com.indxff.user.vm.WalletViewModel

@Composable
fun UserNavGraph(
    gateVm: AppGateViewModel,
    deepLinkRoute: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    homeVm: HomeAndMatchViewModel = viewModel(),
    walletVm: WalletViewModel = viewModel(),
    chatVm: ChatAndGroupViewModel = viewModel(),
    communityVm: CommunityAndStoreViewModel = viewModel(),
    dailyVm: DailyTasksViewModel = viewModel(),
) {
    val gateState by gateVm.state.collectAsStateWithLifecycle()
    val homeState by homeVm.state.collectAsStateWithLifecycle()
    val walletState by walletVm.state.collectAsStateWithLifecycle()
    val chatState by chatVm.state.collectAsStateWithLifecycle()
    val communityState by communityVm.state.collectAsStateWithLifecycle()
    val dailyState by dailyVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(gateState.profile) {
        val prof = gateState.profile
        if (prof != null) {
            walletVm.syncBalance(prof.mainVirtualPoints, prof.winning)
        }
    }

    if (gateState.needsInitialProfileSetup && gateState.firebaseUser != null) {
        var phoneInput by rememberSaveable { mutableStateOf("") }
        var refInput by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Complete Player Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your phone number to activate your INDxFF player account.")
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Phone Number (10 digits)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { refInput = it },
                        label = { Text("Referral Code (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = { gateVm.completeFederatedProfile(phoneInput, refInput) }) {
                    Text("Save Profile")
                }
            },
        )
    }

    when (gateState.gate) {
        ActiveGate.LOADING -> SplashLoadingScreen()
        ActiveGate.MAINTENANCE -> MaintenanceGateScreen(gateState.settings.maintenance.message)
        ActiveGate.UPDATE_REQUIRED -> ForcedUpdateGateScreen(
            remoteVersion = gateState.settings.appVersion,
            notice = gateState.settings.updateNotice,
            downloadUrl = gateState.settings.updateLink,
        )
        ActiveGate.INTRO -> IntroSlidesScreen(
            imageUrls = gateState.introImages,
            onFinish = gateVm::completeIntro,
        )
        ActiveGate.LANGUAGE -> LanguageSelectorScreen(
            selectedCode = gateState.languageCode,
            onSelect = gateVm::selectLanguage,
        )
        ActiveGate.AUTH -> AuthScreen(
            state = gateState,
            onLogin = gateVm::loginWithEmail,
            onRegister = gateVm::registerWithEmail,
            onGoogleCredential = gateVm::signInWithGoogleCredential,
            onForgotPassword = gateVm::sendPasswordReset,
            onToggleTheme = gateVm::toggleDarkTheme,
            onClearError = gateVm::clearNotices,
        )
        ActiveGate.VERIFY_EMAIL -> VerifyEmailScreen(
            email = gateState.firebaseUser?.email.orEmpty(),
            cooldownSec = gateState.resendCooldownSec,
            busy = gateState.busy,
            error = gateState.error,
            message = gateState.message,
            onResend = gateVm::resendVerificationEmail,
            onRefreshCheck = gateVm::refreshEmailVerification,
            onSignOut = gateVm::signOut,
        )
        ActiveGate.DEVICE_BLOCKED -> DeviceBlockedGateScreen(
            maskedEmail = gateState.deviceBlockedEmail,
            onSignOut = gateVm::signOut,
        )
        ActiveGate.SUSPENDED -> SuspendedGateScreen(
            banInfo = gateState.banInfo,
            onSignOut = gateVm::signOut,
        )
        ActiveGate.REMOVED -> RemovedAccountGateScreen(onSignOut = gateVm::signOut)
        ActiveGate.READY -> UserMainShell(
            gateState = gateState,
            homeState = homeState,
            walletState = walletState,
            chatState = chatState,
            communityState = communityState,
            dailyState = dailyState,
            deepLinkRoute = deepLinkRoute,
            onConsumeDeepLink = onConsumeDeepLink,
            gateVm = gateVm,
            homeVm = homeVm,
            walletVm = walletVm,
            chatVm = chatVm,
            communityVm = communityVm,
            dailyVm = dailyVm,
        )
    }
}
