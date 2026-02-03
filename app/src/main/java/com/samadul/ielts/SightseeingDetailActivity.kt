package com.samadul.ielts

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ProgressBar
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.samadul.ielts.databinding.ActivitySightseeingDetailBinding
import java.util.Locale

class SightseeingDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySightseeingDetailBinding
    private var tts: TextToSpeech? = null
    private val savedWords = linkedSetOf<String>()
    private lateinit var listType: SightseeingListType
    private var place: SightseeingPlace? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySightseeingDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        listType = intent.getStringExtra(SightseeingListActivity.EXTRA_LIST_TYPE)?.let {
            SightseeingListType.valueOf(it)
        } ?: SightseeingListType.BANGLADESH

        val placeId = intent.getStringExtra(SightseeingListActivity.EXTRA_PLACE_ID)
        place = placeId?.let { SightseeingRepository.getPlaceById(listType, it, this) }

        if (place == null) {
            Toast.makeText(this, getString(R.string.sightseeing_missing_place), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.textDetailTitle.text = place?.name
        binding.textDetailCountry.text = place?.country
        binding.textDetailDescription.text = place?.description
        loadImageFromUrl(place?.imageUrl ?: "")

        setupTts()
        setupSelectionActions()
        restoreSavedWords()

        binding.buttonSpeak.setOnClickListener {
            val text = place?.description.orEmpty()
            if (text.isNotBlank()) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "SIGHT_DESC")
            }
        }

        binding.buttonTranslate.setOnClickListener {
            val selected = getSelectedText()
            if (selected.isNullOrBlank()) {
                Toast.makeText(this, getString(R.string.sightseeing_select_text_first), Toast.LENGTH_SHORT).show()
            } else {
                showTranslationDialog(selected)
            }
        }

        binding.buttonAddWord.setOnClickListener {
            val selected = getSelectedText()
            if (selected.isNullOrBlank()) {
                Toast.makeText(this, getString(R.string.sightseeing_select_text_first), Toast.LENGTH_SHORT).show()
            } else {
                addSavedWord(selected)
                Toast.makeText(this, getString(R.string.sightseeing_word_saved, selected), Toast.LENGTH_SHORT).show()
            }
        }

        binding.buttonOpenWordList.setOnClickListener {
            startActivity(Intent(this, WordListActivity::class.java))
        }
    }

    private fun setupTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.UK
            }
        }
    }

    private fun setupSelectionActions() {
        binding.textDetailDescription.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                menu.add(0, 1, 0, getString(R.string.listening_button_translate))
                menu.add(0, 2, 1, getString(R.string.listening_button_save_word))
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val selected = getSelectedText().orEmpty().trim().lowercase(Locale.getDefault())
                if (selected.isBlank()) return false

                when (item.itemId) {
                    1 -> {
                        showTranslationDialog(selected)
                        mode.finish()
                        return true
                    }
                    2 -> {
                        addSavedWord(selected)
                        Toast.makeText(this@SightseeingDetailActivity, getString(R.string.sightseeing_word_saved, selected), Toast.LENGTH_SHORT).show()
                        mode.finish()
                        return true
                    }
                }
                return false
            }

            override fun onDestroyActionMode(mode: ActionMode) {}
        }
    }

    private fun getSelectedText(): String? {
        val start = binding.textDetailDescription.selectionStart
        val end = binding.textDetailDescription.selectionEnd
        if (start < 0 || end <= start) return null
        return binding.textDetailDescription.text.substring(start, end).trim()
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
            addSavedWord(word)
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

    private fun addSavedWord(word: String) {
        if (savedWords.add(word)) {
            persistSavedWords()
        }
    }

    private fun persistSavedWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        prefs.edit().putStringSet("saved", savedWords).apply()
    }

    private fun restoreSavedWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        val set = prefs.getStringSet("saved", emptySet()).orEmpty()
        savedWords.addAll(set)
    }

    private fun loadImageFromUrl(url: String) {
        if (url.isBlank()) {
            binding.imageDetail.setImageResource(R.drawable.sight_placeholder)
            return
        }
        
        // Load image using Glide
        Glide.with(this)
            .load(url)
            .placeholder(R.drawable.sight_placeholder)
            .error(R.drawable.sight_placeholder)
            .centerCrop()
            .into(binding.imageDetail)
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
    }
}
