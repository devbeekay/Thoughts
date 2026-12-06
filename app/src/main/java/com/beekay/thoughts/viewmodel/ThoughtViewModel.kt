package com.beekay.thoughts.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.beekay.thoughts.db.ThoughtDB
import com.beekay.thoughts.model.Thought
import com.beekay.thoughts.util.decryptThought
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/** Holds thoughts (already decrypted), filter state and the thought currently opened/edited. */
@OptIn(ExperimentalCoroutinesApi::class)
class ThoughtViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = ThoughtDB.getDatabase(app).thoughtDAO

    val onlyStarred = MutableStateFlow(false)
    val query = MutableStateFlow("")
    /** Thought being viewed or edited; null when creating a new one. Text is decrypted. */
    val selectedThought = MutableStateFlow<Thought?>(null)

    val thoughts: StateFlow<List<Thought>> = onlyStarred
        .flatMapLatest { if (it) dao.getStarredThoughts() else dao.getAllThoughts() }
        .map { list -> list.map { it.copy(thought = decryptThought(it.thought)) } }
        .combine(query) { list, q -> if (q.isBlank()) list else list.filter { it.thought.contains(q, ignoreCase = true) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** [thought].thought must already be encrypted. */
    fun insertThought(thought: Thought) { viewModelScope.launch { dao.insertThought(thought) } }
    fun insertThoughts(list: List<Thought>) { viewModelScope.launch { list.forEach { dao.insertThought(it) } } }

    /** Every thought, decrypted, ignoring search / starred filters (used for export). */
    suspend fun allThoughtsDecrypted(): List<Thought> =
        dao.getAllThoughts().first().map { it.copy(thought = decryptThought(it.thought)) }

    fun updateStarred(starred: Boolean, id: Long) { viewModelScope.launch { dao.updateStarred(starred, id) } }
    fun deleteThought(thought: Thought) { viewModelScope.launch { dao.deleteThought(thought) } }
}
