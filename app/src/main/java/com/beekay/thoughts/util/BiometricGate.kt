package com.beekay.thoughts.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** True when a strong biometric (fingerprint/face) is enrolled. */
fun canUseFingerprint(context: Context) =
    BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

/** Shows a biometric-only prompt (no phone-lock fallback); [onSuccess] runs on success. */
fun promptFingerprint(activity: FragmentActivity, onSuccess: () -> Unit) {
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
    }
    BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Thoughts")
            .setNegativeButtonText("Use PIN")
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build()
    )
}

/** Unlock state for the app PIN lock; re-locks whenever the activity stops (app backgrounded). */
@Composable
fun rememberAppUnlock(): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val activity = context.findActivity() as? FragmentActivity
    var unlocked by rememberSaveable { mutableStateOf(false) }
    if (activity != null) {
        LifecycleEventEffect(Lifecycle.Event.ON_STOP, lifecycleOwner = activity) { unlocked = false }
    }
    return unlocked to { unlocked = true }
}
