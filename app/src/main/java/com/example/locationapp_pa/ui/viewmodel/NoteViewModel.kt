package com.example.locationapp_pa.ui.viewmodel

import com.example.locationapp_pa.data.model.Note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.locationapp_pa.data.repository.NoteRepository

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
data class NoteUiState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)


@HiltViewModel
class NoteViewModel @Inject constructor(
    private val repository: NoteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteUiState())
    val uiState = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(
        extraBufferCapacity = 1
    )
    val messages = _messages.asSharedFlow()

    init {
        observeNotes()
    }

    // REALTIME OBSERVATION
    private fun observeNotes() {

        viewModelScope.launch {

            repository.getNotes()
                .catch { exception ->

                    if (exception is CancellationException) {
                        throw exception
                    }

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = exception.message ?: "Unable to load notes"
                    )
                }
                .collect { notes ->

                    _uiState.value = NoteUiState(
                        notes = notes,
                        isLoading = false,
                        error = null
                    )
                }
        }
    }

    // CREATE
    fun addNote(title: String, description: String) {

        viewModelScope.launch {
            try {

                repository.addNote(
                    Note(
                        title = title,
                        description = description
                    )
                )

                _messages.emit("Note added successfully")

            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to add note")
            }
        }
    }

    // UPDATE
    fun updateNote(note: Note) {

        viewModelScope.launch {
            try {

                repository.updateNote(note)

                _messages.emit("Note updated successfully")

            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to update note")
            }
        }
    }

    // DELETE
    fun deleteNote(noteId: String) {

        viewModelScope.launch {
            try {

                repository.deleteNote(noteId)

                _messages.emit("Note deleted successfully")

            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to delete note")
            }
        }
    }
}