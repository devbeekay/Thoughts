package com.beekay.thoughts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.beekay.thoughts.model.Reminder
import com.beekay.thoughts.ui.screens.AuthField
import com.beekay.thoughts.ui.screens.ReminderCard
import com.beekay.thoughts.ui.theme.ThoughtsTheme
import com.beekay.thoughts.util.decryptThought
import com.beekay.thoughts.util.encryptThought
import com.beekay.thoughts.util.linkify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class UiAndCryptoTest {
    @get:Rule val compose = createComposeRule()

    private val now = LocalDateTime.of(2026, 12, 6, 12, 0)
    private fun reminder(on: String, done: Boolean) = Reminder(
        reminderAbout = "Call mom", toBeDoneOn = on, createdOn = "01-12-2026 08:00", tag = "t", status = done
    )

    @Test fun pendingReminderCardShowsTextAndStatus() {
        compose.setContent { ThoughtsTheme { ReminderCard(reminder("07-12-2026 09:00", false), now) } }
        compose.onNodeWithText("Call mom").assertIsDisplayed()
        compose.onNodeWithText("Pending").assertIsDisplayed()
        compose.onNodeWithText("07-12-2026 09:00").assertIsDisplayed()
    }

    @Test fun missedAndDoneStatusesRender() {
        compose.setContent {
            ThoughtsTheme {
                ReminderCard(reminder("05-12-2026 09:00", false), now)
                ReminderCard(reminder("05-12-2026 09:00", true), now)
            }
        }
        compose.onNodeWithText("Missed").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test fun authFieldShowsLabelAndValidationError() {
        compose.setContent {
            var v by mutableStateOf("")
            ThoughtsTheme {
                AuthField(value = v, onValueChange = { v = it }, label = "Username", error = "Enter a valid email address")
            }
        }
        compose.onNodeWithText("Username").assertIsDisplayed()
        compose.onNodeWithText("Enter a valid email address").assertIsDisplayed()
    }

    @Test fun encryptDecryptRoundTrip() {
        val plain = "Hello, thoughts ✨ https://example.com"
        val enc = encryptThought(plain)
        assertNotEquals(plain, enc)
        assertTrue(enc.contains(":"))
        assertEquals(plain, decryptThought(enc))
    }

    @Test fun linkifyFindsUrl() {
        val text = linkify("see https://example.com now", Color.Blue)
        assertEquals(1, text.getLinkAnnotations(0, text.length).size)
    }
}
