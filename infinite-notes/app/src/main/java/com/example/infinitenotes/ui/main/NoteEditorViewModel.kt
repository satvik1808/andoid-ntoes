package com.example.infinitenotes.ui.main

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.infinitenotes.data.NotesRepository
import com.example.infinitenotes.data.SettingsRepository
import com.example.infinitenotes.data.Stroke
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NoteEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotesRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private var currentNoteName = ""
    private var changed = false
    private val history = ArrayDeque<List<Stroke>>()

    private val _strokes = MutableStateFlow<List<Stroke>>(emptyList())
    val strokes: StateFlow<List<Stroke>> = _strokes.asStateFlow()

    private val _penColor = MutableStateFlow(Color.Black)
    val penColor: StateFlow<Color> = _penColor.asStateFlow()

    private val _penWidth = MutableStateFlow(5f)
    val penWidth: StateFlow<Float> = _penWidth.asStateFlow()

    val allowFingerDrawing: StateFlow<Boolean> = settingsRepository.allowFingerDrawing

    val canUndo: Boolean get() = history.isNotEmpty()

    fun open(name: String) {
        if (currentNoteName == name) return
        save()
        currentNoteName = name
        history.clear()
        _strokes.value = emptyList()
        viewModelScope.launch {
            val loaded = repository.loadNote(name)
            // Keep anything drawn while the note was loading.
            if (currentNoteName == name) {
                _strokes.value = loaded + _strokes.value
                history.clear()
            }
        }
    }

    fun updateStrokes(newStrokes: List<Stroke>) {
        history.addLast(_strokes.value)
        if (history.size > 200) history.removeFirst()
        _strokes.value = newStrokes
        changed = true
    }

    /** Takes back the last change, clearing the page included. */
    fun undo() {
        val previous = history.removeLastOrNull() ?: _strokes.value.dropLast(1)
        if (previous == _strokes.value) return
        _strokes.value = previous
        changed = true
    }

    fun clear() {
        if (_strokes.value.isNotEmpty()) updateStrokes(emptyList())
    }

    fun setPenColor(color: Color) { _penColor.value = color }

    fun setPenWidth(width: Float) { _penWidth.value = width }

    fun setAllowFingerDrawing(allow: Boolean) = settingsRepository.setAllowFingerDrawing(allow)

    /** Saves if something changed. Called when leaving the note or the app. */
    fun save() {
        if (currentNoteName.isEmpty() || !changed) return
        changed = false
        repository.saveInBackground(currentNoteName, _strokes.value)
    }

    /** Saves and forgets the note, so opening it again reads the file. */
    fun close() {
        save()
        currentNoteName = ""
    }
}
