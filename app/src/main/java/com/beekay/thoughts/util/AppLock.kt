package com.beekay.thoughts.util

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** App PIN lock. The PIN is stored only as a salted PBKDF2 hash. No lockouts by design. */
object AppLock {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 8
    private const val PREFS = "app_lock"
    private const val ITERATIONS = 120_000

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isPinSet(context: Context) = prefs(context).contains("hash")

    fun isValidPin(pin: String) = pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it.isDigit() }

    fun setPin(context: Context, pin: String) {
        require(isValidPin(pin)) { "PIN must be $MIN_LENGTH-$MAX_LENGTH digits" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(context).edit {
            putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            putString("hash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
        }
    }

    fun verify(context: Context, pin: String): Boolean {
        val p = prefs(context)
        val salt = p.getString("salt", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val stored = p.getString("hash", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        return MessageDigest.isEqual(stored, hash(pin, salt))
    }

    fun isFingerprintEnabled(context: Context) = prefs(context).getBoolean("fingerprint", false)
    fun setFingerprintEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit { putBoolean("fingerprint", enabled) }

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)).encoded
}
