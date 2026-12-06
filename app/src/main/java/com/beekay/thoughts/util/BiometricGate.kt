package com.beekay.thoughts.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

/**
 * Returns true once the user has authenticated. The gate re-locks when the app goes to the
 * background (activity ON_STOP) and prompts again on the next resume. Cancelling or failing the
 * prompt finishes the activity. If the device has no screen lock / biometrics the gate stays open.
 */
@Composable
fun rememberBiometricUnlock(): Boolean {
    val context = LocalContext.current
    val activity = context.findActivity() as? FragmentActivity ?: return true
    var unlocked by rememberSaveable { mutableStateOf(false) }
    var prompting by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP, lifecycleOwner = activity) {
        unlocked = false
        prompting = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, lifecycleOwner = activity) {
        if (unlocked || prompting) return@LifecycleEventEffect
        val authenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        if (BiometricManager.from(activity).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            unlocked = true
            return@LifecycleEventEffect
        }
        prompting = true
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                prompting = false
                activity.finish()
            }

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                prompting = false
                unlocked = true
            }
        }
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Show Thoughts")
                .setAllowedAuthenticators(authenticators)
                .build()
        )
    }
    return unlocked
}
