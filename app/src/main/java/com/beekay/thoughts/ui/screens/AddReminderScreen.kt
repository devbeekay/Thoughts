package com.beekay.thoughts.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.beekay.thoughts.model.Reminder
import com.beekay.thoughts.receivers.ShowNotification
import com.beekay.thoughts.viewmodel.ReminderViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit

private val storedFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderScreen(vm: ReminderViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    var remindAbout by remember { mutableStateOf("") }
    val dateState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    val timeState = rememberTimePickerState(is24Hour = false)

    fun set() {
        val text = remindAbout.trim()
        val millis = dateState.selectedDateMillis
        if (text.isEmpty()) {
            scope.launch { snackbar.showSnackbar("Please enter what to remind about") }
            return
        }
        val date = Instant.ofEpochMilli(millis ?: System.currentTimeMillis()).atZone(ZoneOffset.UTC).toLocalDate()
        val remindOn = LocalDateTime.of(date, java.time.LocalTime.of(timeState.hour, timeState.minute))
        val delay = remindOn.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() - System.currentTimeMillis()
        if (delay <= 0) {
            scope.launch { snackbar.showSnackbar("Time to remind should be in future") }
            return
        }
        val tag = UUID.randomUUID().toString()
        val request = OneTimeWorkRequestBuilder<ShowNotification>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putString("remindAbout", text).putString("tag", tag).build())
            .addTag(tag)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(tag, ExistingWorkPolicy.REPLACE, request)
        vm.insertReminder(
            Reminder(
                reminderAbout = text,
                createdOn = LocalDateTime.now().format(storedFormat),
                toBeDoneOn = remindOn.format(storedFormat),
                tag = tag,
                status = false
            )
        )
        onDone()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Add Reminder", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)
        ) {
            OutlinedTextField(
                value = remindAbout,
                onValueChange = { remindAbout = it },
                label = { Text("Remind about") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Date to remind on", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
            DatePicker(state = dateState, showModeToggle = false)
            Text("Time to remind on", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state = timeState) }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onDone) { Text("Cancel") }
                TextButton(onClick = { set() }) { Text("Set") }
            }
        }
    }
}
