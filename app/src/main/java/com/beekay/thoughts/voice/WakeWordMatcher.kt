package com.beekay.thoughts.voice

/** Pure text helpers for wake-phrase matching and dictation end phrases. */
object WakeWordMatcher {
    /** Spoken phrases that end dictation; they are removed from the saved text. */
    val STOP_PHRASES = listOf("that's it", "thats it", "stop dictation")

    /** Lower-cases, drops punctuation (keeping apostrophes) and collapses whitespace. */
    fun normalise(text: String): String =
        text.lowercase()
            .replace(Regex("[^a-z0-9' ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /** True when [phrase] appears as whole words anywhere in a partial/final recognizer [result]. */
    fun matches(result: String, phrase: String): Boolean {
        val p = normalise(phrase)
        if (p.isEmpty()) return false
        return " ${normalise(result)} ".contains(" $p ")
    }

    /** Returns the text before the first stop phrase and whether one was found. */
    fun stripStopPhrase(text: String): Pair<String, Boolean> {
        val n = normalise(text)
        var cut = -1
        for (stop in STOP_PHRASES) {
            val i = " $n ".indexOf(" $stop ")
            if (i >= 0 && (cut == -1 || i < cut)) cut = i
        }
        return if (cut < 0) n to false else n.take(cut).trim() to true
    }

    /** Extracts the "text" / "partial" field from a Vosk JSON result without a JSON dependency issue. */
    fun field(json: String, key: String): String =
        try {
            org.json.JSONObject(json).optString(key, "")
        } catch (e: Exception) {
            ""
        }
}
