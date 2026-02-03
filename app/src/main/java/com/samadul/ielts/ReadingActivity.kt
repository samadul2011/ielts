package com.samadul.ielts

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.ProgressBar
import android.widget.Toast
import android.speech.tts.TextToSpeech
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import com.samadul.ielts.databinding.ActivityReadingBinding
import kotlin.random.Random

class ReadingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReadingBinding
    private lateinit var testsAdapter: ReadingTestAdapter
    private lateinit var questionsAdapter: ReadingQuestionAdapter
    private var currentPageIndex = 0
    private val pageSize = 2
    private var allQuestions: List<ReadingQuestion> = emptyList()
    
    // ViewModel to manage data and business logic
    private val viewModel: ReadingViewModel by viewModels()
    
    private var tts: TextToSpeech? = null
    private val savedWords = linkedSetOf<String>()

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            val timeLeft = viewModel.timeLeftMillis.value ?: 0
            if (timeLeft > 0) {
                viewModel.updateTimer(timeLeft - 1000)
                handler.postDelayed(this, 1000)
            } else {
                onTimeUp()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReadingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupAdapters()
        setupClickListeners()
        setupObservers()
        setupTts()
        setupSelectionActions()
        restoreSavedWords()

        // Load tests from assets to ensure all local questions are shown
        viewModel.loadTestsFromAssets(this, "reading_tests.json")
    }

    private fun setupAdapters() {
        testsAdapter = ReadingTestAdapter(emptyList()) { test ->
            viewModel.selectTest(test)
        }

        questionsAdapter = ReadingQuestionAdapter(emptyList()) { questionId, answerIndex ->
            viewModel.saveAnswer(questionId, answerIndex)
        }

        binding.recyclerReadingTests.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.recyclerReadingTests.adapter = testsAdapter

        // FIX: Use custom WrapContentLinearLayoutManager to show all questions inside ScrollView
        binding.recyclerReadingQuestions.layoutManager = WrapContentLinearLayoutManager(this)
        binding.recyclerReadingQuestions.adapter = questionsAdapter
        binding.recyclerReadingQuestions.isNestedScrollingEnabled = false
    }

    private fun setupClickListeners() {
        binding.buttonReadingSubmit.setOnClickListener { 
            viewModel.submitAnswers()
        }
        
        binding.buttonReadingRetry.setOnClickListener { 
            viewModel.loadTestsFromAssets(this, "reading_tests.json")
        }

        binding.buttonReadingNext.setOnClickListener {
            val totalPages = getTotalPages()
            if (currentPageIndex < totalPages - 1) {
                currentPageIndex++
                renderPage()
            }
        }

        binding.buttonReadingPrev.setOnClickListener {
            if (currentPageIndex > 0) {
                currentPageIndex--
                renderPage()
            }
        }
    }

    private fun setupObservers() {
        // Observe loading state
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressReading.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.buttonReadingRetry.isEnabled = !isLoading
        }

        // Observe tests list
        viewModel.tests.observe(this) { tests ->
            testsAdapter.updateData(tests)
        }

        // Observe current test
        viewModel.currentTest.observe(this) { test ->
            test?.let {
                binding.textReadingPassage.text = it.passage
                binding.recyclerReadingQuestions.recycledViewPool.clear()
                questionsAdapter = ReadingQuestionAdapter(emptyList()) { questionId, answerIndex ->
                    viewModel.saveAnswer(questionId, answerIndex)
                }
                binding.recyclerReadingQuestions.adapter = questionsAdapter
                allQuestions = it.questions
                currentPageIndex = 0
                renderPage()
                binding.textReadingScore.text = ""
                
                // Reset and start timer
                handler.removeCallbacks(timerRunnable)
                handler.post(timerRunnable)
            }
        }

        // Observe error messages
        viewModel.errorMessage.observe(this) { error ->
            error?.let {
                binding.textReadingStatus.text = it
            }
        }

        // Observe timer
        viewModel.timeLeftMillis.observe(this) { timeLeft ->
            val minutes = (timeLeft / 1000) / 60
            val seconds = (timeLeft / 1000) % 60
            binding.textReadingTimer.text = "Time remaining: ${String.format("%02d:%02d", minutes, seconds)}"
        }

        // Observe score
        viewModel.score.observe(this) { scoreResult ->
            scoreResult?.let {
                binding.textReadingScore.text = "${getString(R.string.reading_score)} ${it.scoreText}"
                showScoreDialog(it.scoreText, it.feedback) {
                    loadRandomNextTest()
                }
            }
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
        binding.textReadingPassage.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                menu.add(0, 1, 0, getString(R.string.listening_button_translate))
                menu.add(0, 2, 1, getString(R.string.listening_button_save_word))
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val selected = binding.textReadingPassage.text.substring(binding.textReadingPassage.selectionStart, binding.textReadingPassage.selectionEnd)
                    .trim().lowercase(Locale.getDefault())

                if (selected.isBlank()) return false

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
        }
    }

    private fun persistSavedWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        prefs.edit().putStringSet("saved", savedWords).apply()
    }

    private fun restoreSavedWords() {
        val prefs = getSharedPreferences("listening_words", MODE_PRIVATE)
        val set = prefs.getStringSet("saved", emptySet())
        if (set != null) {
            savedWords.addAll(set)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(timerRunnable)
        tts?.stop()
        tts?.shutdown()
    }

    private fun onTimeUp() {
        binding.buttonReadingSubmit.isEnabled = false
        Toast.makeText(this, "Time is up! Answers submitted.", Toast.LENGTH_LONG).show()
        viewModel.submitAnswers()
    }

    private fun showScoreDialog(score: String, feedback: String, onDismiss: (() -> Unit)? = null) {
        val view = layoutInflater.inflate(R.layout.dialog_score, null)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<TextView>(R.id.textDialogScoreTitle).text = "Correct Answers"
        view.findViewById<TextView>(R.id.textDialogScoreValue).text = score
        view.findViewById<TextView>(R.id.textDialogScoreSub).text = "Result Summary"
        view.findViewById<TextView>(R.id.textDialogScoreFeedback).text = feedback
        view.findViewById<Button>(R.id.buttonDialogScoreClose).setOnClickListener { dialog.dismiss() }

        dialog.setOnDismissListener { onDismiss?.invoke() }

        dialog.show()
    }

    private fun loadRandomNextTest() {
        val tests = viewModel.tests.value.orEmpty()
        val currentId = viewModel.currentTest.value?.id
        val candidates = tests.filter { it.id != currentId }

        val nextTest = when {
            candidates.isNotEmpty() -> candidates[Random.nextInt(candidates.size)]
            tests.isNotEmpty() -> tests[Random.nextInt(tests.size)]
            else -> null
        }

        nextTest?.let {
            viewModel.clearAnswers()
            viewModel.selectTest(it)
        }
    }

    private fun renderPage() {
        if (allQuestions.isEmpty()) {
            questionsAdapter.updateData(emptyList())
            binding.buttonReadingNext.isEnabled = false
            binding.buttonReadingPrev.visibility = View.GONE
            return
        }

        val start = currentPageIndex * pageSize
        val end = minOf(start + pageSize, allQuestions.size)
        val pageItems = if (start < allQuestions.size) allQuestions.subList(start, end).toList() else emptyList()
        val preselected = pageItems.associate { question -> question.id to viewModel.getAnswer(question.id) }
            .filterValues { it >= 0 }

        questionsAdapter.updateData(pageItems, preselected, start)
        binding.recyclerReadingQuestions.adapter = questionsAdapter
        binding.recyclerReadingQuestions.scrollToPosition(0)

        binding.recyclerReadingQuestions.post {
            binding.recyclerReadingQuestions.requestLayout()
            binding.scrollReadingContent.smoothScrollTo(0, binding.recyclerReadingQuestions.top)
        }

        val totalPages = getTotalPages()
        binding.buttonReadingNext.isEnabled = currentPageIndex < totalPages - 1
        binding.buttonReadingPrev.visibility = if (currentPageIndex > 0) View.VISIBLE else View.GONE
        binding.buttonReadingPrev.isEnabled = currentPageIndex > 0
    }

    private fun getTotalPages(): Int {
        return if (allQuestions.isEmpty()) 0 else ((allQuestions.size - 1) / pageSize) + 1
    }
}
