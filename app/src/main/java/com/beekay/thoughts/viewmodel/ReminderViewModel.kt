package com.beekay.thoughts.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.beekay.thoughts.db.ThoughtDB
import com.beekay.thoughts.model.Reminder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReminderViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = ThoughtDB.getDatabase(app).reminderDAO

    val reminders: StateFlow<List<Reminder>> = dao.getAllReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun insertReminder(reminder: Reminder) { viewModelScope.launch { dao.insertReminder(reminder) } }
    fun deleteReminder(reminder: Reminder) { viewModelScope.launch { dao.deleteReminder(reminder) } }
}
