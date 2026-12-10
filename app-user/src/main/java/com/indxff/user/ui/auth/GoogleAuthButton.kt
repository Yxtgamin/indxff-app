package com.indxff.user.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

@Composable
fun GoogleSignInButton(
    enabled: Boolean,
    onCredential: (AuthCredential) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    OutlinedButton(
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        onClick = {
            scope.launch {
                val webClientIdRes = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName,
                )
                if (webClientIdRes == 0) {
                    onError("Google Sign-In client ID not available in build resources.")
                    return@launch
                }
                runCatching {
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(context.getString(webClientIdRes))
                        .build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                    val result = CredentialManager.create(context).getCredential(context, request)
                    val tokenCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                    GoogleAuthProvider.getCredential(tokenCred.idToken, null)
                }.onSuccess { cred ->
                    onCredential(cred)
                }.onFailure { err ->
                    onError(err.localizedMessage ?: "Google Sign-In cancelled.")
                }
            }
        },
    ) {
        Text("Continue with Google", fontWeight = FontWeight.SemiBold)
    }
}
