package com.beekay.thoughts.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beekay.thoughts.model.Reminder
import com.beekay.thoughts.ui.theme.DoneGreen
import com.beekay.thoughts.ui.theme.MissedRed
import com.beekay.thoughts.viewmodel.ReminderViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val reminderFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

private fun statusOf(r: Reminder, now: LocalDateTime): String =
    if (r.status) "Done"
    else if (now.isBefore(LocalDateTime.parse(r.toBeDoneOn, reminderFormat))) "Pending"
    else "Missed"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(vm: ReminderViewModel, onBack: () -> Unit) {
    val reminders by vm.reminders.collectAsState()
    val now = LocalDateTime.now()
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Reminders", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(reminders, key = { it.id }) { r ->
                val status = statusOf(r, now)
                val container = when (status) {
                    "Done" -> DoneGreen
                    "Missed" -> MissedRed
                    else -> MaterialTheme.colorScheme.surface
                }
                val content = if (status == "Pending") MaterialTheme.colorScheme.onSurface else Color.White
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(r.reminderAbout, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(status, fontSize = 15.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(r.toBeDoneOn, fontSize = 15.sp)
                            Text(r.createdOn, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
