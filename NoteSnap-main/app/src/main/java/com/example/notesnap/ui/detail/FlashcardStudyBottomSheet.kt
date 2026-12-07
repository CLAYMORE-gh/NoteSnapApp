package com.example.notesnap.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.example.notesnap.R
import com.example.notesnap.data.ServiceLocator
import com.example.notesnap.data.local.FlashcardEntity
import com.example.notesnap.databinding.DialogFlashcardStudyBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FlashcardStudyBottomSheet : BottomSheetDialogFragment() {

    private var _binding: DialogFlashcardStudyBinding? = null
    private val binding get() = _binding!!

    private var noteId: Long = 0L
    private val flashcards = mutableListOf<FlashcardEntity>()
    private var currentIndex = 0
    private var showingFront = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = DialogFlashcardStudyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        noteId = arguments?.getLong(ARG_NOTE_ID) ?: 0L

        observeFlashcards()

        binding.cardFlashcard.setOnClickListener {
            if (flashcards.isNotEmpty()) {
                showingFront = !showingFront
                updateCardDisplay()
            }
        }

        binding.buttonNextCard.setOnClickListener {
            if (flashcards.isNotEmpty()) {
                currentIndex = (currentIndex + 1) % flashcards.size
                showingFront = true
                updateCardDisplay()
            }
        }

        binding.buttonPrevCard.setOnClickListener {
            if (flashcards.isNotEmpty()) {
                currentIndex = if (currentIndex - 1 < 0) flashcards.size - 1 else currentIndex - 1
                showingFront = true
                updateCardDisplay()
            }
        }

        binding.buttonAddFlashcard.setOnClickListener {
            showAddFlashcardDialog()
        }
    }

    private fun observeFlashcards() {
        viewLifecycleOwner.lifecycleScope.launch {
            ServiceLocator.noteRepository.observeFlashcards(noteId).collectLatest { list ->
                flashcards.clear()
                flashcards.addAll(list)
                if (currentIndex >= flashcards.size) {
                    currentIndex = 0
                }
                updateCardDisplay()
            }
        }
    }

    private fun updateCardDisplay() {
        if (flashcards.isEmpty()) {
            binding.textFlashcardHeader.text = "No Flashcards Yet"
            binding.textFlashcardSide.text = "EMPTY"
            binding.textFlashcardContent.text = "Tap '+ Add New Flashcard' to create one."
            return
        }

        val card = flashcards[currentIndex]
        binding.textFlashcardHeader.text = "Flashcards (${currentIndex + 1} / ${flashcards.size})"
        if (showingFront) {
            binding.textFlashcardSide.text = "QUESTION (Tap to flip)"
            binding.textFlashcardContent.text = card.front
        } else {
            binding.textFlashcardSide.text = "ANSWER (Tap to flip)"
            binding.textFlashcardContent.text = card.back
        }
    }

    private fun showAddFlashcardDialog() {
        val context = requireContext()
        val layout = LayoutInflater.from(context).inflate(R.layout.dialog_add_flashcard, null)
        val editFront = layout.findViewById<EditText>(R.id.editFront)
        val editBack = layout.findViewById<EditText>(R.id.editBack)

        MaterialAlertDialogBuilder(context)
            .setTitle("Add Flashcard")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val front = editFront.text.toString().trim()
                val back = editBack.text.toString().trim()
                if (front.isNotBlank() && back.isNotBlank()) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        ServiceLocator.noteRepository.insertFlashcard(
                            FlashcardEntity(noteId = noteId, front = front, back = back)
                        )
                        Toast.makeText(context, "Flashcard added", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_NOTE_ID = "noteId"
        fun newInstance(noteId: Long) = FlashcardStudyBottomSheet().apply {
            arguments = Bundle().apply { putLong(ARG_NOTE_ID, noteId) }
        }
    }
}
