package com.beekay.thoughts.voice

import android.content.Context
import androidx.core.content.edit

/** Persistent voice preferences: whether hands-free listening is wanted and the wake phrase. */
object VoiceSettings {
    const val DEFAULT_PHRASE = "hey thoughts"
    private const val PREFS = "voice_settings"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_PHRASE = "phrase"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = prefs(context).getBoolean(KEY_ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }

    fun wakePhrase(context: Context): String =
        WakeWordMatcher.normalise(prefs(context).getString(KEY_PHRASE, null) ?: DEFAULT_PHRASE)
            .ifEmpty { DEFAULT_PHRASE }

    fun setWakePhrase(context: Context, phrase: String) =
        prefs(context).edit { putString(KEY_PHRASE, WakeWordMatcher.normalise(phrase)) }
}
