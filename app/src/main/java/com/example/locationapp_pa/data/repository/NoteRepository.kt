package com.example.locationapp_pa.data.repository

import com.example.locationapp_pa.data.model.Note
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    private val notesCollection = firestore.collection("notes")

    // REALTIME READ
    fun getNotes(): Flow<List<Note>> = callbackFlow {

        val listener = notesCollection
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val notes = snapshot?.documents?.map { document ->

                    Note(
                        id = document.id,
                        title = document.getString("title") ?: "",
                        description = document.getString("description") ?: ""
                    )

                } ?: emptyList()

                trySend(notes)
            }

        awaitClose {
            listener.remove()
        }
    }

    // CREATE
    suspend fun addNote(note: Note) {

        val data = hashMapOf(
            "title" to note.title,
            "description" to note.description
        )

        notesCollection.add(data).await()
    }

    // UPDATE
    suspend fun updateNote(note: Note) {

        val data = mapOf(
            "title" to note.title,
            "description" to note.description
        )

        notesCollection
            .document(note.id)
            .update(data)
            .await()
    }

    // DELETE
    suspend fun deleteNote(noteId: String) {

        notesCollection
            .document(noteId)
            .delete()
            .await()
    }
}