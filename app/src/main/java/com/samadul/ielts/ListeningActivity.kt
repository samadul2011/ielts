package com.samadul.ielts

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.Button
import android.widget.TextView
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import android.graphics.Color
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import com.samadul.ielts.databinding.ActivityListeningBinding

class ListeningActivity : AppCompatActivity() {
    private lateinit var binding: ActivityListeningBinding
    private lateinit var adapter: ListeningTestAdapter

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isSpeaking = false
    private var currentTest: ListeningTest? = null
    private val savedWords = linkedSetOf<String>()
    private var speechRate = 1.0f
    private var sentenceRanges: List<SentenceRange> = emptyList()

    private var timeLeftMillis: Long = 40 * 60 * 1000L // 40 minutes
    private val countdownHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val countdownRunnable = object : Runnable {
        override fun run() {
            if (timeLeftMillis > 0) {
                timeLeftMillis -= 1000
                updateTimerDisplay()
                countdownHandler.postDelayed(this, 1000)
            } else {
                onTimeUp()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityListeningBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        adapter = ListeningTestAdapter(emptyList()) { test ->
            startPlayback(test)
        }

        binding.recyclerTests.layoutManager = LinearLayoutManager(this)
        binding.recyclerTests.adapter = adapter

        updateTimerDisplay()
        countdownHandler.post(countdownRunnable)

        binding.buttonPlayPause.setOnClickListener { togglePlayPause() }
        binding.buttonStop.setOnClickListener { stopPlayback() }
        binding.buttonRetry.setOnClickListener { loadListeningTests() }
        binding.buttonSpeed08.setOnClickListener { setSpeechRate(0.8f) }
        binding.buttonSpeed10.setOnClickListener { setSpeechRate(1.0f) }
        binding.buttonSpeed12.setOnClickListener { setSpeechRate(1.2f) }
        binding.buttonOpenWordList.setOnClickListener {
            startActivity(Intent(this, WordListActivity::class.java))
        }
        binding.buttonReading.setOnClickListener {
            startActivity(Intent(this, ReadingActivity::class.java))
        }
        binding.buttonWriting.setOnClickListener {
            startActivity(Intent(this, WritingActivity::class.java))
        }
        binding.buttonSpeaking.setOnClickListener {
            startActivity(Intent(this, SpeakingActivity::class.java))
        }
        binding.buttonShowQuestions.setOnClickListener {
            showQuestions()
        }

        setupTts()
        setupSelectionActions()
        restoreSavedWords()

        loadListeningTests()
    }

    private fun setupTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = Locale.UK
                val result = tts?.setLanguage(locale)
                isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                if (!isTtsReady) {
                    Toast.makeText(this, getString(R.string.listening_tts_not_ready), Toast.LENGTH_SHORT).show()
                }
                tts?.setSpeechRate(speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val index = utteranceId?.removePrefix("SENT_")?.toIntOrNull() ?: return
                        highlightSentence(index)
                    }

                    override fun onDone(utteranceId: String?) {
                        val index = utteranceId?.removePrefix("SENT_")?.toIntOrNull() ?: return
                        if (index == sentenceRanges.lastIndex) {
                            isSpeaking = false
                            runOnUiThread {
                                updatePlayPauseLabel(isPlaying = false)
                                clearHighlight()
                            }
                        }
                    }

                    override fun onError(utteranceId: String?) {
                        runOnUiThread {
                            isSpeaking = false
                            updatePlayPauseLabel(isPlaying = false)
                        }
                    }
                })
            } else {
                isTtsReady = false
            }
        }
    }

    private fun setupSelectionActions() {
        binding.textPassage.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                menu.add(0, 1, 0, getString(R.string.listening_button_translate))
                menu.add(0, 2, 1, getString(R.string.listening_button_save_word))
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val selected = getSelectedText()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                if (selected.isBlank()) {
                    return false
                }

                when (item.itemId) {
                    1 -> {
                        showTranslationDialog(selected)
                        mode.finish()
                        return true
                    }
                    2 -> {
                        addSavedWord(selected)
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
        val start = binding.textPassage.selectionStart
        val end = binding.textPassage.selectionEnd
        if (start < 0 || end <= start) return null
        return binding.textPassage.text.substring(start, end)
    }

    private fun loadListeningTests() {
        binding.textStatus.text = getString(R.string.listening_status_loading)
        binding.progressLoading.visibility = View.VISIBLE
        binding.buttonRetry.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            val url = getString(R.string.listening_json_url)
            val result = fetchListeningTests(url)
            val resolved = if (result.isNotEmpty()) result else loadListeningTestsFromAssets()

            withContext(Dispatchers.Main) {
                binding.progressLoading.visibility = View.GONE
                binding.buttonRetry.isEnabled = true

                if (resolved.isNotEmpty()) {
                    adapter.updateData(resolved)
                    binding.textStatus.text = getString(R.string.listening_status_ready)
                } else {
                    val fallback = sampleTests()
                    adapter.updateData(fallback)
                    binding.textStatus.text = getString(R.string.listening_status_error)
                }
            }
        }
    }

    private fun fetchListeningTests(urlString: String): List<ListeningTest> {
        if (urlString.isBlank()) return emptyList()
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
        }

        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                emptyList()
            } else {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                parseListeningTests(response)
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection.disconnect()
        }
    }

    private fun loadListeningTestsFromAssets(): List<ListeningTest> {
        return try {
            val json = assets.open("listening.json").bufferedReader().use { it.readText() }
            parseListeningTests(json)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseListeningTests(jsonString: String): List<ListeningTest> {
        val root = JSONObject(jsonString)
        val testsArray = root.optJSONArray("tests") ?: return emptyList()
        val tests = mutableListOf<ListeningTest>()

        for (i in 0 until testsArray.length()) {
            val obj = testsArray.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val title = obj.optString("title")
            val passage = obj.optString("passage")
            val description = obj.optString("description")

            val questionsArray = obj.optJSONArray("questions")
            val questions = mutableListOf<Question>()
            if (questionsArray != null) {
                for (j in 0 until questionsArray.length()) {
                    val qObj = questionsArray.optJSONObject(j) ?: continue
                    val qId = qObj.optString("id")
                    val prompt = qObj.optString("prompt")
                    val optionsArray = qObj.optJSONArray("options")
                    val options = mutableListOf<String>()
                    if (optionsArray != null) {
                        for (k in 0 until optionsArray.length()) {
                            options.add(optionsArray.optString(k))
                        }
                    }
                    val answerIndex = qObj.optInt("answerIndex", -1)
                    if (qId.isNotBlank() && prompt.isNotBlank() && options.size >= 2 && answerIndex >= 0) {
                        questions.add(Question(qId, prompt, options, answerIndex))
                    }
                }
            }

            if (id.isNotBlank() && title.isNotBlank() && passage.isNotBlank()) {
                tests.add(ListeningTest(id, title, passage, description, questions))
            }
        }

        return tests
    }

    private fun sampleTests(): List<ListeningTest> {
        return listOf(
            ListeningTest(
                id = "sample-1",
                title = "Sample Listening Audio",
                passage = "This is a sample IELTS listening passage. Replace it with your own text.",
                description = "Replace with your IELTS listening audio URL."
            )
        )
    }

    private fun startPlayback(test: ListeningTest) {
        currentTest = test
        binding.textNowPlaying.text = getString(R.string.listening_now_playing) + " " + test.title
        binding.textStatus.text = getString(R.string.listening_status_loading)
        binding.textPassage.text = test.passage
        sentenceRanges = splitSentencesWithRanges(test.passage)
        if (!isTtsReady) {
            binding.textStatus.text = getString(R.string.listening_tts_not_ready)
            updatePlayPauseLabel(isPlaying = false)
            return
        }

        speakCurrentPassage()
    }

    private fun togglePlayPause() {
        if (!isTtsReady) {
            binding.textStatus.text = getString(R.string.listening_tts_not_ready)
            return
        }

        if (currentTest == null) {
            binding.textStatus.text = getString(R.string.listening_select_prompt)
            return
        }

        if (isSpeaking) {
            stopPlayback()
        } else {
            speakCurrentPassage()
        }
    }

    private fun stopPlayback() {
        tts?.stop()
        isSpeaking = false
        updatePlayPauseLabel(isPlaying = false)
        clearHighlight()
    }

    private fun updatePlayPauseLabel(isPlaying: Boolean) {
        binding.buttonPlayPause.text = if (isPlaying) {
            getString(R.string.listening_button_pause)
        } else {
            getString(R.string.listening_button_play)
        }
    }

    private fun speakCurrentPassage() {
        val passage = currentTest?.passage.orEmpty()
        if (passage.isBlank()) return
        tts?.stop()
        tts?.setSpeechRate(speechRate)
        if (sentenceRanges.isEmpty()) {
            sentenceRanges = splitSentencesWithRanges(passage)
        }
        sentenceRanges.forEachIndexed { index, range ->
            val utteranceId = "SENT_$index"
            val text = passage.substring(range.start, range.end)
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(text, mode, null, utteranceId)
        }
        isSpeaking = true
        binding.textStatus.text = getString(R.string.listening_status_ready)
        updatePlayPauseLabel(isPlaying = true)
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownHandler.removeCallbacks(countdownRunnable)
        tts?.stop()
        tts?.shutdown()
    }

    private fun setSpeechRate(rate: Float) {
        speechRate = rate
        if (isSpeaking) {
            speakCurrentPassage()
        }
    }

    private data class SentenceRange(val start: Int, val end: Int)

    private fun splitSentencesWithRanges(text: String): List<SentenceRange> {
        val ranges = mutableListOf<SentenceRange>()
        if (text.isBlank()) return ranges

        val regex = Regex("(?<=[.!?।])\\s+")
        val parts = text.split(regex)
        var cursor = 0
        for (part in parts) {
            val start = text.indexOf(part, cursor)
            if (start >= 0) {
                val end = start + part.length
                ranges.add(SentenceRange(start, end))
                cursor = end
            }
        }
        if (ranges.isEmpty()) {
            ranges.add(SentenceRange(0, text.length))
        }
        return ranges
    }

    private fun highlightSentence(index: Int) {
        if (index !in sentenceRanges.indices) return
        val range = sentenceRanges[index]
        runOnUiThread {
            val spannable = SpannableString(binding.textPassage.text)
            spannable.setSpan(
                BackgroundColorSpan(Color.YELLOW),
                range.start,
                range.end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            binding.textPassage.text = spannable
        }
    }

    private fun clearHighlight() {
        runOnUiThread {
            binding.textPassage.text = binding.textPassage.text.toString()
        }
    }

    private fun updateTimerDisplay() {
        val minutes = (timeLeftMillis / 1000) / 60
        val seconds = (timeLeftMillis / 1000) % 60
        val timeString = String.format("%02d:%02d", minutes, seconds)
        binding.textListeningTimer.text = timeString
    }

    private fun onTimeUp() {
        if (tts?.isSpeaking == true) {
            tts?.stop()
        }
        android.widget.Toast.makeText(this, "Time is up!", android.widget.Toast.LENGTH_LONG).show()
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
            Toast.makeText(this, "Word saved: $word", Toast.LENGTH_SHORT).show()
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
            renderSavedWords()
        }
    }

    private fun renderSavedWords() {
        if (savedWords.isEmpty()) {
            binding.textSavedWords.text = ""
            return
        }
        binding.textSavedWords.text = savedWords.joinToString(separator = "\n") { "• $it" }
    }

    private fun restoreSavedWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        val stored = prefs.getStringSet("saved", emptySet()).orEmpty()
        savedWords.clear()
        savedWords.addAll(stored)
        renderSavedWords()
    }

    private fun persistSavedWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        prefs.edit().putStringSet("saved", savedWords).apply()
    }

    private fun showQuestions() {
        val test = currentTest ?: run {
            Toast.makeText(this, "Please select a listening test first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (test.questions.isEmpty()) {
            Toast.makeText(this, "No questions available for this test.", Toast.LENGTH_SHORT).show()
            return
        }

        // Convert questions to JSON string
        val questionsJson = org.json.JSONArray().apply {
            test.questions.forEach { question ->
                put(org.json.JSONObject().apply {
                    put("id", question.id)
                    put("prompt", question.prompt)
                    put("options", org.json.JSONArray(question.options))
                    put("answerIndex", question.answerIndex)
                })
            }
        }.toString()

        // Launch the question activity
        val intent = Intent(this, ListeningQuestionActivity::class.java).apply {
            putExtra("testTitle", test.title)
            putExtra("questions", questionsJson)
            putExtra("passage", test.passage)
        }
        startActivity(intent)
    }
}