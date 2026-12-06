package com.beekay.thoughts

import com.beekay.thoughts.voice.WakeWordMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordMatcherTest {
    @Test fun normalise_dropsPunctuationAndCase() =
        assertEquals("hey thoughts it's me", WakeWordMatcher.normalise("  Hey, THOUGHTS!  it's   me "))

    @Test fun matches_wholeWordsAnywhere() {
        assertTrue(WakeWordMatcher.matches("okay hey thoughts add this", "Hey Thoughts"))
        assertTrue(WakeWordMatcher.matches("hey thoughts", "hey thoughts"))
    }

    @Test fun matches_rejectsPartialWordsAndEmptyPhrase() {
        assertFalse(WakeWordMatcher.matches("hey thoughtsss", "hey thoughts"))
        assertFalse(WakeWordMatcher.matches("hey there", "hey thoughts"))
        assertFalse(WakeWordMatcher.matches("anything", " "))
    }

    @Test fun stripStopPhrase_cutsAtFirstStopPhrase() {
        assertEquals("buy milk" to true, WakeWordMatcher.stripStopPhrase("buy milk that's it and more"))
        assertEquals("call mom" to true, WakeWordMatcher.stripStopPhrase("call mom stop dictation"))
    }

    @Test fun stripStopPhrase_noStopPhrase() =
        assertEquals("just a thought" to false, WakeWordMatcher.stripStopPhrase("Just a thought"))
}
