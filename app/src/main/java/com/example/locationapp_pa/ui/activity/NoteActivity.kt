package com.example.locationapp_pa.ui.activity


import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager

import dagger.hilt.android.AndroidEntryPoint
import androidx.activity.viewModels
import com.example.locationapp_pa.data.model.Note
import com.example.locationapp_pa.databinding.ActivityNoteBinding
import com.example.locationapp_pa.ui.adapter.NoteAdapter
import com.example.locationapp_pa.ui.viewmodel.NoteViewModel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NoteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoteBinding

    private val viewModel: NoteViewModel by viewModels()

    private lateinit var noteAdapter: NoteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityNoteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        observeViewModel()

        binding.fabAdd.setOnClickListener {
            showNoteDialog()
        }
    }

    // RECYCLER VIEW
    private fun setupRecyclerView() {

        noteAdapter = NoteAdapter(

            onClick = { note ->
                showNoteDialog(note)
            },

            onLongClick = { note ->
                showDeleteDialog(note)
            }
        )

        binding.rvNotes.apply {
            layoutManager = LinearLayoutManager(this@NoteActivity)
            adapter = noteAdapter
        }
    }

    // OBSERVE STATEFLOW
    private fun observeViewModel() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.uiState.collect { state ->

                        noteAdapter.submitList(state.notes)

                        state.error?.let {
                            Toast.makeText(
                                this@NoteActivity,
                                it,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                launch {
                    viewModel.messages.collect { message ->

                        Toast.makeText(
                            this@NoteActivity,
                            message,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    // ADD / EDIT DIALOG
    private fun showNoteDialog(note: Note? = null) {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
        }

        val etTitle = EditText(this).apply {
            hint = "Enter title"
            setSingleLine(true)
            setText(note?.title ?: "")
        }

        val etDescription = EditText(this).apply {
            hint = "Enter description"
            minLines = 3
            gravity = Gravity.TOP
            setText(note?.description ?: "")
        }

        container.addView(etTitle)
        container.addView(etDescription)

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (note == null) "Add Note" else "Edit Note")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(
                if (note == null) "Save" else "Update",
                null
            )
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val title = etTitle.text.toString().trim()
                    val description =
                        etDescription.text.toString().trim()

                    if (title.isEmpty() || description.isEmpty()) {

                        Toast.makeText(
                            this,
                            "Please fill in all fields",
                            Toast.LENGTH_SHORT
                        ).show()

                        return@setOnClickListener
                    }

                    if (note == null) {

                        viewModel.addNote(
                            title,
                            description
                        )

                    } else {

                        viewModel.updateNote(
                            note.copy(
                                title = title,
                                description = description
                            )
                        )
                    }

                    dialog.dismiss()
                }
        }

        dialog.show()
    }

    // DELETE DIALOG
    private fun showDeleteDialog(note: Note) {

        AlertDialog.Builder(this)
            .setTitle("Delete Note")
            .setMessage("Delete '${note.title}'?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->

                viewModel.deleteNote(note.id)
            }
            .show()
    }
}