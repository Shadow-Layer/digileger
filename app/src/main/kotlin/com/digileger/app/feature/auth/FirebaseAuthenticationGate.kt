package com.digileger.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.digileger.app.data.security.AuthenticationGateState
import com.digileger.app.data.security.resolveAuthenticationGate
import com.google.firebase.auth.FirebaseAuth

@Composable
fun FirebaseAuthenticationGate(
    auth: FirebaseAuth,
    onAuthenticated: @Composable (onSignInRequested: (() -> Unit)) -> Unit,
    onSignedIn: () -> Unit,
) {
    var user by remember(auth) { mutableStateOf(auth.currentUser) }
    var signedOutUserRequestedLocalMode by remember(auth) { mutableStateOf(false) }
    var signInRequestedFromLocalMode by remember(auth) { mutableStateOf(false) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    when (resolveAuthenticationGate(firebaseConfigured = true, userId = user?.uid)) {
        AuthenticationGateState.LOCAL_ONLY -> onAuthenticated {}
        AuthenticationGateState.SIGN_IN_REQUIRED -> {
            if (signedOutUserRequestedLocalMode && !signInRequestedFromLocalMode) {
                onAuthenticated { signInRequestedFromLocalMode = true }
            } else {
                FirebaseSignInScreen(
                    auth = auth,
                    onContinueLocally = {
                        signedOutUserRequestedLocalMode = true
                        signInRequestedFromLocalMode = false
                    },
                )
            }
        }
        AuthenticationGateState.AUTHENTICATED -> {
            LaunchedEffect(user?.uid) { onSignedIn() }
            onAuthenticated {}
        }
    }
}

@Composable
private fun FirebaseSignInScreen(
    auth: FirebaseAuth,
    onContinueLocally: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isCreatingAccount by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit(createAccount: Boolean) {
        val normalizedEmail = email.trim()
        if (normalizedEmail.isBlank() || password.isBlank()) {
            errorMessage = "Enter your email address and password."
            return
        }

        isCreatingAccount = createAccount
        isLoading = true
        errorMessage = null
        val task = if (createAccount) {
            auth.createUserWithEmailAndPassword(normalizedEmail, password)
        } else {
            auth.signInWithEmailAndPassword(normalizedEmail, password)
        }
        task.addOnCompleteListener { result ->
            isLoading = false
            if (!result.isSuccessful) {
                errorMessage = result.exception?.localizedMessage
                    ?: "Authentication failed. Check your connection and try again."
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (isCreatingAccount) "Create your DigiLedger account" else "Sign in to DigiLedger",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            enabled = !isLoading,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !isLoading,
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = { submit(createAccount = false) }, enabled = !isLoading) {
            Text("Sign in")
        }
        TextButton(
            onClick = {
                isCreatingAccount = true
                submit(createAccount = true)
            },
            enabled = !isLoading,
        ) {
            Text("Create account")
        }
        TextButton(onClick = onContinueLocally, enabled = !isLoading) {
            Text("Continue locally")
        }
        if (isLoading) CircularProgressIndicator()
        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
