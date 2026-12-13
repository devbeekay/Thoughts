package com.beekay.thoughts.util

import com.beekay.thoughts.model.Reminder
import com.beekay.thoughts.model.Thought
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

val reminderFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

/** "Done", "Pending" (scheduled time still ahead) or "Missed". */
fun reminderStatus(r: Reminder, now: LocalDateTime): String =
    if (r.status) "Done"
    else if (now.isBefore(LocalDateTime.parse(r.toBeDoneOn, reminderFormat))) "Pending"
    else "Missed"

/** Swaps `dd-MM-yyyy HH:mm:ss` and `yyyy-MM-dd HH:mm:ss` (day and year parts reversed). */
fun swapDateOrder(value: String): String {
    val parts = value.split(" ")
    if (parts.size < 2) return value
    return parts[0].split("-").reversed().joinToString("-") + " " + parts[1]
}

/** Case-insensitive text filter; blank query returns everything. */
fun filterThoughts(list: List<Thought>, query: String): List<Thought> =
    if (query.isBlank()) list else list.filter { it.thought.contains(query, ignoreCase = true) }
