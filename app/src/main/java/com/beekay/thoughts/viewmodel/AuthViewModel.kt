package com.beekay.thoughts.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.beekay.thoughts.db.ThoughtDB
import com.beekay.thoughts.model.User
import com.beekay.thoughts.ui.auth.FirebaseSignUpUtil
import com.beekay.thoughts.util.FirebaseLoginUtil
import com.beekay.thoughts.util.UserStatusListener
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    /** Snackbar message, cleared via [AuthViewModel.consumeError]. */
    val error: String? = null,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    /** True once login/sign-up succeeded; cleared via [AuthViewModel.consumeSuccess]. */
    val success: Boolean = false,
)

class AuthViewModel(app: Application) : AndroidViewModel(app) {

    private val userDao = ThoughtDB.getDatabase(app).userDAO
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()
    private var autoLoginTried = false

    private val listener = object : UserStatusListener {
        override fun onSuccess(user: User) {
            viewModelScope.launch {
                userDao.insertUser(user)
                _state.update { it.copy(loading = false, success = true) }
            }
        }

        override fun onError(message: String) {
            _state.update { it.copy(loading = false, error = message) }
        }
    }

    private val loginUtil by lazy { FirebaseLoginUtil(listener) }

    /** Reuses a saved Firebase session if the user is also cached locally. */
    fun tryAutoLogin() {
        if (autoLoginTried) return
        autoLoginTried = true
        val current = FirebaseAuth.getInstance().currentUser ?: return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val local = userDao.getUserByUid(current.uid)
            _state.update {
                if (local != null) it.copy(loading = false, success = true) else it.copy(loading = false)
            }
        }
    }

    fun login(mail: String, pass: String) {
        val emailError = if (!isValidMail(mail)) "Enter a valid email address" else null
        val passwordError = if (pass.isBlank() || pass.length < 6) "Password should be of minimum 6 characters" else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError, error = "Validation Failed") }
            return
        }
        _state.update { it.copy(loading = true, emailError = null, passwordError = null) }
        loginUtil.login(mail, pass)
    }

    fun signUp(name: String, mail: String, pass: String) {
        val message = when {
            name.isEmpty() -> "Name cannot be empty"
            !isValidMail(mail) -> "Mail should not be empty and be of abc@xyz.def"
            pass.isBlank() || pass.trim().length < 6 -> "Password should be of 6 characters"
            else -> null
        }
        if (message != null) {
            _state.update { it.copy(error = message) }
            return
        }
        _state.update { it.copy(loading = true) }
        FirebaseSignUpUtil(listener).signUp(name, mail, pass)
    }

    fun consumeError() = _state.update { it.copy(error = null) }
    fun consumeSuccess() = _state.update { it.copy(success = false) }

    private fun isValidMail(mail: String) = mail.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(mail).matches()
}
