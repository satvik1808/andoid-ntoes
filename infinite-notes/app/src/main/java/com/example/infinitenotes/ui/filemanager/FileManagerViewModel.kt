package com.example.infinitenotes.ui.filemanager

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.infinitenotes.data.NoteInfo
import com.example.infinitenotes.data.NotesRepository
import com.example.infinitenotes.data.Stroke
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FileManagerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotesRepository(application)

    /** Null until the notes have been read. */
    private val _notes = MutableStateFlow<List<NoteInfo>?>(null)
    val notes: StateFlow<List<NoteInfo>?> = _notes.asStateFlow()

    init {
        viewModelScope.launch { NotesRepository.savedCount.collect { loadNotesList() } }
    }

    fun loadNotesList() {
        viewModelScope.launch { _notes.value = repository.listNotes() }
    }

    suspend fun strokesOf(note: NoteInfo): List<Stroke> = repository.loadNote(note.name)
}
