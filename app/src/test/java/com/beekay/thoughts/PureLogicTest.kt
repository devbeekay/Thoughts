package com.beekay.thoughts

import com.beekay.thoughts.model.Reminder
import com.beekay.thoughts.model.Thought
import com.beekay.thoughts.util.filterThoughts
import com.beekay.thoughts.util.reminderFormat
import com.beekay.thoughts.util.reminderStatus
import com.beekay.thoughts.util.swapDateOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.LocalDateTime

class PureLogicTest {
    private val now = LocalDateTime.of(2026, 12, 6, 12, 0)

    private fun reminder(on: String, done: Boolean = false) = Reminder(
        reminderAbout = "x", toBeDoneOn = on, createdOn = "01-12-2026 08:00", tag = "t", status = done
    )

    private fun thought(text: String) =
        Thought(thought = text, createdOn = "01-12-2026 08:00:00", imgSource = null)

    @Test fun futureReminderIsPending() = assertEquals("Pending", reminderStatus(reminder("07-12-2026 09:00"), now))
    @Test fun pastReminderIsMissed() = assertEquals("Missed", reminderStatus(reminder("05-12-2026 09:00"), now))
    @Test fun doneFlagWinsOverTime() = assertEquals("Done", reminderStatus(reminder("05-12-2026 09:00", true), now))
    @Test fun reminderAtExactNowIsMissed() = assertEquals("Missed", reminderStatus(reminder("06-12-2026 12:00"), now))

    @Test fun reminderFormatRoundTrips() {
        val text = now.format(reminderFormat)
        assertEquals("06-12-2026 12:00", text)
        assertEquals(now, LocalDateTime.parse(text, reminderFormat))
    }

    @Test fun swapDateOrderReverses() {
        assertEquals("2020-03-15 10:20:30", swapDateOrder("15-03-2020 10:20:30"))
        assertEquals("15-03-2020 10:20:30", swapDateOrder("2020-03-15 10:20:30"))
    }

    @Test fun swapDateOrderLeavesMalformedInput() = assertEquals("garbage", swapDateOrder("garbage"))

    @Test fun filterIsCaseInsensitive() {
        val list = listOf(thought("Buy Milk"), thought("call mom"))
        assertEquals(listOf("Buy Milk"), filterThoughts(list, "milk").map { it.thought })
    }

    @Test fun blankQueryReturnsAll() {
        val list = listOf(thought("a"), thought("b"))
        assertSame(list, filterThoughts(list, "  "))
    }

    @Test fun noMatchReturnsEmpty() = assertEquals(0, filterThoughts(listOf(thought("a")), "zzz").size)
}
