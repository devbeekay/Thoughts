package com.beekay.thoughts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.beekay.thoughts.voice.WakeWordService
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.MaterialTheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.beekay.thoughts.ui.screens.*
import com.beekay.thoughts.ui.theme.ThoughtsTheme
import com.beekay.thoughts.viewmodel.AuthViewModel
import com.beekay.thoughts.viewmodel.ReminderViewModel
import com.beekay.thoughts.viewmodel.ThoughtViewModel

object Routes {
    const val LOGIN = "login"
    const val SIGN_UP = "signup"
    const val THOUGHTS = "thoughts"
    const val ADD_THOUGHT = "addThought"
    const val DESCRIBE = "describe"
    const val REMINDERS = "reminders"
    const val ADD_REMINDER = "addReminder"
}

const val ACTION_VOICE_CAPTURE = "com.beekay.thoughts.ACTION_VOICE_CAPTURE"

/** AppCompatActivity (a FragmentActivity) is required by BiometricPrompt. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleVoiceIntent(intent)
        setContent {
            ThoughtsTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNav()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleVoiceIntent(intent)
    }

    /** Launcher shortcut "Voice capture": start the wake-word service if the mic permission is granted. */
    private fun handleVoiceIntent(intent: Intent?) {
        if (intent?.action != ACTION_VOICE_CAPTURE) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            WakeWordService.captureOnce(this)
        } else {
            Toast.makeText(this, "Grant microphone permission (Thoughts menu > Voice capture) first", Toast.LENGTH_LONG).show()
        }
    }
}

@androidx.compose.runtime.Composable
fun AppNav() {
    val nav = rememberNavController()
    // Activity-scoped so every destination shares the same instances.
    val auth: AuthViewModel = viewModel()
    val thoughts: ThoughtViewModel = viewModel()
    val reminders: ReminderViewModel = viewModel()

    com.beekay.thoughts.voice.ModelDownloadDialog()

    NavHost(nav, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(auth,
                onSuccess = { nav.navigate(Routes.THOUGHTS) { popUpTo(Routes.LOGIN) { inclusive = true } } },
                onSignUp = { nav.navigate(Routes.SIGN_UP) })
        }
        composable(Routes.SIGN_UP) {
            SignUpScreen(auth, onSuccess = { nav.navigate(Routes.THOUGHTS) { popUpTo(Routes.LOGIN) { inclusive = true } } })
        }
        composable(Routes.THOUGHTS) {
            ThoughtsScreen(thoughts,
                onOpen = { nav.navigate(Routes.DESCRIBE) },
                onAdd = { thoughts.selectedThought.value = null; nav.navigate(Routes.ADD_THOUGHT) },
                onEdit = { nav.navigate(Routes.ADD_THOUGHT) },
                onAddReminder = { nav.navigate(Routes.ADD_REMINDER) },
                onReminders = { nav.navigate(Routes.REMINDERS) })
        }
        composable(Routes.ADD_THOUGHT) { AddThoughtScreen(thoughts, onDone = { nav.popBackStack() }) }
        composable(Routes.DESCRIBE) { DescribeThoughtScreen(thoughts, onBack = { nav.popBackStack() }) }
        composable(Routes.REMINDERS) { RemindersScreen(reminders, onBack = { nav.popBackStack() }) }
        composable(Routes.ADD_REMINDER) { AddReminderScreen(reminders, onDone = { nav.popBackStack() }) }
    }
}
