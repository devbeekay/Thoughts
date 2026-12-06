package com.beekay.thoughts.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beekay.thoughts.ui.theme.Accent
import com.beekay.thoughts.viewmodel.AuthViewModel

@Composable
fun LoginScreen(vm: AuthViewModel, onSuccess: () -> Unit, onSignUp: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = rememberSnackbarHost()
    var mail by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.tryAutoLogin() }
    LaunchedEffect(state.success) {
        if (state.success) {
            vm.consumeSuccess()
            onSuccess()
        }
    }
    ErrorSnackbarEffect(state.error, snackbar, vm::consumeError)

    Scaffold(snackbarHost = { AccentSnackbarHost(snackbar) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthLogo()
                Spacer(Modifier.height(24.dp))
                AuthField(
                    mail, { mail = it }, "Username",
                    error = state.emailError, keyboardType = KeyboardType.Email
                )
                AuthField(
                    pass, { pass = it }, "Password",
                    error = state.passwordError, keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done, password = true
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { vm.login(mail, pass) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)
                ) { Text("Login") }
                Spacer(Modifier.height(16.dp))
                Text(
                    "No account yet? Create one",
                    Modifier.fillMaxWidth().clickable(onClick = onSignUp).padding(8.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 16.sp
                )
            }
            if (state.loading) ProgressOverlay()
        }
    }
}
