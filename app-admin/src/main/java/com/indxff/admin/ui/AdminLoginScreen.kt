package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminAuthUiState
import com.indxff.core.ui.components.BrandLogoPlaceholder
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminLoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogoPlaceholder(title = "INDxFF", subtitle = "ADMIN")
        CircularProgressIndicator(modifier = Modifier.padding(top = 16.dp))
    }
}

@Composable
fun AdminLoginScreen(
    state: AdminAuthUiState,
    onSignIn: (String, String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogoPlaceholder(title = "INDxFF", subtitle = "ADMIN CONSOLE")
        IndxffCard(modifier = Modifier.padding(top = 20.dp), accentBorder = true) {
            Text("Admin Sign In", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Sign in with an authorized Firebase Admin account.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Admin Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            state.error?.let {
                Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall)
            }
            IndxffGradientButton(
                text = if (state.busy) "Verifying Admin..." else "Sign In",
                enabled = !state.busy,
                onClick = { onSignIn(email, password) },
            )
        }
    }
}

@Composable
fun AdminUnauthorizedScreen(
    email: String,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IndxffCard(accentBorder = true) {
            Text("Access Denied", style = MaterialTheme.typography.titleLarge, color = IndxffColors.DangerRed, fontWeight = FontWeight.Bold)
            Text(
                text = "Signed in as $email, which does not have Firebase admin claims or role='admin'.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                Text("Sign Out")
            }
        }
    }
}
