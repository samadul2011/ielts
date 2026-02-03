package com.samadul.ielts

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.samadul.ielts.databinding.ActivityWordListBinding
import java.util.Locale

class WordListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityWordListBinding
    private lateinit var adapter: WordListAdapter
    private var words: MutableList<String> = mutableListOf()
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWordListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = WordListAdapter(emptyList()) { _, _ ->
            updateActionButtons()
        }

        binding.recyclerWordList.layoutManager = LinearLayoutManager(this)
        binding.recyclerWordList.adapter = adapter

        setupTts()
        loadAndRenderWords()

        binding.buttonTranslate.setOnClickListener { translateSelected() }
        binding.buttonSpeak.setOnClickListener { speakSelected() }
        binding.buttonEdit.setOnClickListener { editSelected() }
        binding.buttonDelete.setOnClickListener { deleteSelected() }
        binding.buttonExport.setOnClickListener { exportWords(words) }
    }

    private fun loadWords(): List<String> {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        return prefs.getStringSet("saved", emptySet()).orEmpty().toList().sorted()
    }

    private fun loadAndRenderWords() {
        words = loadWords().toMutableList()
        adapter.submitList(words)
        updateActionButtons()
        if (words.isEmpty()) {
            Toast.makeText(this, getString(R.string.word_list_empty), Toast.LENGTH_SHORT).show()
        }
    }

    private fun persistWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        prefs.edit().putStringSet("saved", words.toSet()).apply()
    }

    private fun updateActionButtons() {
        val hasSelection = adapter.getSelectedWord() != null
        binding.buttonTranslate.isEnabled = hasSelection
        binding.buttonSpeak.isEnabled = hasSelection
        binding.buttonEdit.isEnabled = hasSelection
        binding.buttonDelete.isEnabled = hasSelection
    }

    private fun getSelectedWordOrWarn(): String? {
        val word = adapter.getSelectedWord()
        if (word == null) {
            Toast.makeText(this, getString(R.string.word_list_select_prompt), Toast.LENGTH_SHORT).show()
        }
        return word
    }

    private fun translateSelected() {
        val word = getSelectedWordOrWarn() ?: return
        showTranslationDialog(word)
    }

    private fun speakSelected() {
        val word = getSelectedWordOrWarn() ?: return
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "WORD_LIST_SPEAK")
    }

    private fun editSelected() {
        val word = getSelectedWordOrWarn() ?: return
        val input = EditText(this).apply { setText(word) }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.word_list_edit_title))
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val updated = input.text.toString().trim()
                if (updated.isNotBlank()) {
                    val index = adapter.getSelectedPosition()
                    if (index in words.indices) {
                        words[index] = updated
                        persistWords()
                        adapter.submitList(words.sorted())
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteSelected() {
        val word = getSelectedWordOrWarn() ?: return
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.word_list_delete))
            .setMessage(getString(R.string.word_list_delete_confirm))
            .setPositiveButton("Delete") { _, _ ->
                words.remove(word)
                persistWords()
                adapter.submitList(words)
                updateActionButtons()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.UK
            }
        }
    }

    private fun showTranslationDialog(word: String) {
        val view = layoutInflater.inflate(R.layout.dialog_translation, null)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        val textWord = view.findViewById<TextView>(R.id.textDialogWord)
        val buttonSpeak = view.findViewById<Button>(R.id.buttonDialogSpeak)
        val buttonSave = view.findViewById<Button>(R.id.buttonDialogSave)
        val progress = view.findViewById<ProgressBar>(R.id.progressDialogTranslate)
        val textTranslated = view.findViewById<TextView>(R.id.textDialogTranslated)
        val buttonClose = view.findViewById<Button>(R.id.buttonDialogClose)

        textWord.text = word
        buttonSpeak.setOnClickListener {
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "DIALOG_SPEAK")
        }
        buttonSave.setOnClickListener {
            Toast.makeText(this, getString(R.string.sightseeing_word_saved, word), Toast.LENGTH_SHORT).show()
        }
        buttonClose.setOnClickListener { dialog.dismiss() }

        progress.visibility = View.VISIBLE
        textTranslated.text = getString(R.string.translate_loading)
        TranslateHelper.translateEnToBn(
            text = word,
            onSuccess = { translated ->
                progress.visibility = View.GONE
                textTranslated.text = translated
            },
            onError = {
                progress.visibility = View.GONE
                textTranslated.text = getString(R.string.translate_failed)
            }
        )

        dialog.show()
    }
    private fun exportWords(words: List<String>) {
        val content = if (words.isEmpty()) {
            getString(R.string.word_list_empty)
        } else {
            words.joinToString(separator = "\n")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, content)
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.word_list_title))
        }

        startActivity(Intent.createChooser(sendIntent, getString(R.string.word_list_export)))
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
    }
}
