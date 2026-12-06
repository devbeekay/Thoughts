package com.beekay.thoughts

import android.os.Bundle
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

/** AppCompatActivity (a FragmentActivity) is required by BiometricPrompt. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ThoughtsTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNav()
                }
            }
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
