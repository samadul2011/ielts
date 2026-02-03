package com.samadul.ielts

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.samadul.ielts.databinding.ActivityWritingBinding

class WritingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityWritingBinding
    private lateinit var tasksAdapter: WritingTaskAdapter
    private var currentTask: WritingTask? = null
    private var isUserInteractingWithRubric = false

    private var timeLeftMillis: Long = 60 * 60 * 1000L // 60 minutes
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (timeLeftMillis > 0) {
                timeLeftMillis -= 1000
                updateTimerDisplay()
                handler.postDelayed(this, 1000)
            } else {
                onTimeUp()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWritingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tasksAdapter = WritingTaskAdapter(emptyList()) { task ->
            showTask(task)
        }

        binding.recyclerWritingTasks.layoutManager = LinearLayoutManager(this)
        binding.recyclerWritingTasks.adapter = tasksAdapter

        binding.buttonWritingRetry.setOnClickListener { loadWritingTasks() }
        binding.buttonWritingSave.setOnClickListener { saveResponse() }

        setupRubric()

        binding.editWritingResponse.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateWordCountAndFeedback(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadWritingTasks()
    }

    private fun loadWritingTasks() {
        binding.textWritingStatus.text = getString(R.string.writing_status_loading)
        binding.progressWriting.visibility = View.VISIBLE
        binding.buttonWritingRetry.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            val url = getString(R.string.writing_json_url)
            val tasks = fetchWritingTasks(url)
            val resolved = if (tasks.isNotEmpty()) tasks else loadTasksFromAssets()

            withContext(Dispatchers.Main) {
                binding.progressWriting.visibility = View.GONE
                binding.buttonWritingRetry.isEnabled = true

                if (resolved.isNotEmpty()) {
                    tasksAdapter.updateData(resolved)
                    showTask(resolved.first())
                    binding.textWritingStatus.text = getString(R.string.writing_status_ready)
                } else {
                    val fallback = sampleTasks()
                    tasksAdapter.updateData(fallback)
                    showTask(fallback.first())
                    binding.textWritingStatus.text = getString(R.string.writing_status_error)
                }
            }
        }
    }

    private fun fetchWritingTasks(urlString: String): List<WritingTask> {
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
                parseWritingTasks(response)
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection.disconnect()
        }
    }

    private fun loadTasksFromAssets(): List<WritingTask> {
        return try {
            val json = assets.open("writing.json").bufferedReader().use { it.readText() }
            parseWritingTasks(json)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseWritingTasks(jsonString: String): List<WritingTask> {
        val root = JSONObject(jsonString)
        val tasksArray = root.optJSONArray("tasks") ?: return emptyList()
        val tasks = mutableListOf<WritingTask>()

        for (i in 0 until tasksArray.length()) {
            val obj = tasksArray.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val title = obj.optString("title")
            val prompt = obj.optString("prompt")

            if (id.isNotBlank() && title.isNotBlank() && prompt.isNotBlank()) {
                tasks.add(WritingTask(id, title, prompt))
            }
        }

        return tasks
    }

    private fun sampleTasks(): List<WritingTask> {
        return listOf(
            WritingTask(
                id = "sample-1",
                title = "Writing Task 1",
                prompt = "Some people believe that online learning is the future of education. To what extent do you agree or disagree?"
            )
        )
    }

    private fun showTask(task: WritingTask) {
        currentTask = task
        binding.textWritingPrompt.text = task.prompt
        binding.editWritingResponse.setText(loadResponse(task.id))
        updateWordCountAndFeedback(binding.editWritingResponse.text.toString())
        
        // Reset and start timer
        handler.removeCallbacks(timerRunnable)
        timeLeftMillis = 60 * 60 * 1000L
        updateTimerDisplay()
        handler.post(timerRunnable)
    }

    private fun updateTimerDisplay() {
        val minutes = (timeLeftMillis / 1000) / 60
        val seconds = (timeLeftMillis / 1000) % 60
        binding.textWritingTimer.text = "Time remaining: ${String.format("%02d:%02d", minutes, seconds)}"
    }

    private fun onTimeUp() {
        binding.editWritingResponse.isEnabled = false
        binding.buttonWritingSave.isEnabled = false
        Toast.makeText(this, "Time is up! Task submitted.", Toast.LENGTH_LONG).show()
        saveResponse()
    }

    private fun saveResponse() {
        val task = currentTask ?: return
        val response = binding.editWritingResponse.text.toString()
        val prefs = getSharedPreferences("writing_responses", MODE_PRIVATE)
        prefs.edit().putString(task.id, response).apply()
        
        val band = binding.textWritingOverall.text.toString().replace(getString(R.string.writing_overall), "").trim()
        val feedback = binding.textWritingFeedback.text.toString()
        showScoreDialog(band, feedback)
    }

    private fun showScoreDialog(score: String, feedback: String) {
        val view = layoutInflater.inflate(R.layout.dialog_score, null)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<TextView>(R.id.textDialogScoreValue).text = score
        view.findViewById<TextView>(R.id.textDialogScoreFeedback).text = feedback
        view.findViewById<Button>(R.id.buttonDialogScoreClose).setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    private fun loadResponse(taskId: String): String {
        val prefs = getSharedPreferences("writing_responses", MODE_PRIVATE)
        return prefs.getString(taskId, "").orEmpty()
    }

    private fun updateWordCountAndFeedback(text: String) {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val count = if (text.trim().isEmpty()) 0 else words.size
        binding.textWritingWordCount.text = "${getString(R.string.writing_word_count)} $count"

        binding.textWritingFeedback.text = buildOfflineFeedback(text, count)
        autoAssess(text, count)
    }

    private fun autoAssess(text: String, wordCount: Int) {
        if (isUserInteractingWithRubric || wordCount == 0) {
            if (wordCount == 0 && !isUserInteractingWithRubric) {
                binding.seekWritingTaskResponse.progress = 0
                binding.seekWritingCoherence.progress = 0
                binding.seekWritingLexical.progress = 0
                binding.seekWritingGrammar.progress = 0
                updateOverallBand()
            }
            return
        }

        // Task Response: dependent on word count (150 is task 1, 250 is task 2)
        // We use a safe middle ground/conservative estimate
        val tr = when {
            wordCount < 50 -> 1
            wordCount < 100 -> 3
            wordCount < 150 -> 4
            wordCount < 200 -> 5
            wordCount < 250 -> 6
            else -> 7
        }

        // Coherence: based on sentence count
        val sentences = text.split(Regex("(?<=[.!?।])\\s+")).filter { it.isNotBlank() }
        val cc = when {
            sentences.size <= 1 -> 1
            sentences.size < 4 -> 3
            sentences.size < 8 -> 5
            else -> 6
        }

        // Lexical Resource: unique words ratio
        val wordsOnly = text.lowercase().split(Regex("\\s+")).filter { it.length >= 3 }
        val uniqueWords = wordsOnly.toSet()
        val varietyRatio = if (wordsOnly.isNotEmpty()) uniqueWords.size.toDouble() / wordsOnly.size else 0.0
        val lr = when {
            varietyRatio < 0.4 -> 2
            varietyRatio < 0.6 -> 4
            varietyRatio < 0.8 -> 6
            else -> 7
        }

        // Grammar Range: based on length and punctuation
        val hasPunctuation = text.contains(Regex("[.!?।]"))
        val gr = if (!hasPunctuation) 2 else 6

        binding.seekWritingTaskResponse.progress = tr
        binding.seekWritingCoherence.progress = cc
        binding.seekWritingLexical.progress = lr
        binding.seekWritingGrammar.progress = gr
        
        updateOverallBand()
    }

    private fun setupRubric() {
        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) isUserInteractingWithRubric = true
                updateOverallBand()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        binding.seekWritingTaskResponse.setOnSeekBarChangeListener(listener)
        binding.seekWritingCoherence.setOnSeekBarChangeListener(listener)
        binding.seekWritingLexical.setOnSeekBarChangeListener(listener)
        binding.seekWritingGrammar.setOnSeekBarChangeListener(listener)
        updateOverallBand()
    }

    private fun updateOverallBand() {
        val band = listOf(
            binding.seekWritingTaskResponse.progress + 1,
            binding.seekWritingCoherence.progress + 1,
            binding.seekWritingLexical.progress + 1,
            binding.seekWritingGrammar.progress + 1
        ).average()
        binding.textWritingOverall.text = "${getString(R.string.writing_overall)} ${"%.1f".format(band)}"
    }

    private fun buildOfflineFeedback(text: String, wordCount: Int): String {
        if (wordCount == 0) return ""

        val suggestions = mutableListOf<String>()
        if (wordCount < 120) {
            suggestions.add("Too short. Aim for 150+ words.")
        } else if (wordCount in 120..180) {
            suggestions.add("Decent length. Try to add more detail and examples.")
        }

        val sentences = text.split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (sentences.size < 3) {
            suggestions.add("Add more sentences to improve structure and development.")
        }

        val avgSentenceLength = if (sentences.isNotEmpty()) wordCount / sentences.size else 0
        if (avgSentenceLength > 25) {
            suggestions.add("Some sentences are long. Try shorter, clearer sentences.")
        }

        val lower = text.lowercase()
        val wordsOnly = lower.split(Regex("\\s+"))
            .map { it.replace(Regex("[^a-zA-Z']"), "") }
            .filter { it.length >= 3 }

        val freq = wordsOnly.groupingBy { it }.eachCount()
        val repeated = freq.filter { it.value >= 4 }.keys.take(5)
        if (repeated.isNotEmpty()) {
            suggestions.add("Repeated words: ${repeated.joinToString(", ")}. Try synonyms.")
        }

        val hasPunctuation = text.contains(Regex("[.!?।]"))
        if (!hasPunctuation) {
            suggestions.add("Add punctuation (., ?, !) to improve readability.")
        }

        if (suggestions.isEmpty()) {
            return "${getString(R.string.writing_feedback)} ${getString(R.string.writing_feedback_ok)}"
        }

        return buildString {
            append(getString(R.string.writing_feedback))
            append("\n")
            suggestions.forEachIndexed { index, item ->
                append("${index + 1}. $item")
                if (index != suggestions.lastIndex) append("\n")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(timerRunnable)
    }
}
