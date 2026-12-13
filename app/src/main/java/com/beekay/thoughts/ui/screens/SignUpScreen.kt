package com.beekay.thoughts.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beekay.thoughts.ui.theme.Accent
import com.beekay.thoughts.viewmodel.AuthViewModel

@Composable
fun SignUpScreen(vm: AuthViewModel, onSuccess: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = rememberSnackbarHost()
    var name by rememberSaveable { mutableStateOf("") }
    var mail by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }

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
                AuthField(name, { name = it }, "Name")
                AuthField(mail, { mail = it }, "Username", keyboardType = KeyboardType.Email)
                AuthField(
                    pass, { pass = it }, "Password",
                    keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, password = true
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { vm.signUp(name, mail, pass) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)
                ) { Text("Sign Up") }
            }
            if (state.loading) ProgressOverlay()
        }
    }
}
