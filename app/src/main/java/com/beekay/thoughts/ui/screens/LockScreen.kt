package com.beekay.thoughts.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.fragment.app.FragmentActivity
import com.beekay.thoughts.ui.theme.Accent
import com.beekay.thoughts.util.AppLock
import com.beekay.thoughts.util.canUseFingerprint
import com.beekay.thoughts.util.findActivity
import com.beekay.thoughts.util.promptFingerprint

/** Full-screen PIN lock. Enter mode verifies the stored PIN; setup mode asks twice and saves it. */
@Composable
fun LockScreen(setup: Boolean, onUnlocked: () -> Unit, onCancel: (() -> Unit)? = null) {
    val context = LocalContext.current
    var pin by rememberSaveable { mutableStateOf("") }
    var first by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val fingerprint = !setup && AppLock.isFingerprintEnabled(context) && canUseFingerprint(context)
    val activity = context.findActivity() as? FragmentActivity
    LaunchedEffect(fingerprint) {
        if (fingerprint && activity != null) promptFingerprint(activity, onUnlocked)
    }

    val title = when {
        !setup -> "Enter PIN"
        first == null -> "Create a PIN"
        else -> "Confirm your PIN"
    }
    val buttonText = when {
        !setup -> "Unlock"
        first == null -> "Continue"
        else -> "Save PIN"
    }

    fun submit() {
        if (!setup) {
            if (AppLock.verify(context, pin)) onUnlocked() else { error = "Wrong PIN, try again"; pin = "" }
        } else if (first == null) {
            first = pin; pin = ""; error = null
        } else if (first == pin) {
            AppLock.setPin(context, pin); onUnlocked()
        } else {
            error = "PINs did not match, start again"; first = null; pin = ""
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Default.Lock, contentDescription = null, tint = Accent, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                error ?: if (setup) "${AppLock.MIN_LENGTH}-${AppLock.MAX_LENGTH} digits" else " ",
                color = if (error != null) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.height(16.dp)) {
                repeat(maxOf(pin.length, AppLock.MIN_LENGTH)) { i ->
                    Box(
                        Modifier.size(14.dp).background(
                            if (i < pin.length) Accent else MaterialTheme.colorScheme.outlineVariant, CircleShape
                        )
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Pad(
                showFingerprint = fingerprint,
                onDigit = { if (pin.length < AppLock.MAX_LENGTH) { pin += it; error = null } },
                onBackspace = { pin = pin.dropLast(1) },
                onFingerprint = { activity?.let { promptFingerprint(it, onUnlocked) } }
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = ::submit,
                enabled = pin.length >= AppLock.MIN_LENGTH,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) { Text(buttonText) }
            if (onCancel != null) TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}

@Composable
private fun Pad(showFingerprint: Boolean, onDigit: (String) -> Unit, onBackspace: () -> Unit, onFingerprint: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { r.forEach { d -> Key(d) { onDigit(d) } } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            if (showFingerprint) {
                OutlinedIconButton(onClick = onFingerprint, modifier = Modifier.size(72.dp), border = BorderStroke(0.dp, Accent)) {
                    Icon(Icons.Default.Fingerprint, contentDescription = "Use fingerprint", tint = Accent)
                }
            } else Spacer(Modifier.size(72.dp))
            Key("0") { onDigit("0") }
            IconButton(onClick = onBackspace, modifier = Modifier.size(72.dp)) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
            }
        }
    }
}

@Composable
private fun Key(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, shape = CircleShape, modifier = Modifier.size(72.dp),
        contentPadding = PaddingValues(0.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Text(label, fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurface) }
}
