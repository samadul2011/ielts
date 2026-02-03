package com.samadul.ielts

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import com.samadul.ielts.databinding.ActivitySpeakingBinding

class SpeakingActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySpeakingBinding
    private lateinit var adapter: SpeakingPromptAdapter
    private var currentPrompt: SpeakingPrompt? = null
    private var isUserInteractingWithRubric = false

    companion object {
        private const val REQUEST_RECORD_AUDIO_PERMISSION = 200
    }

    private var timeLeftMillis: Long = 14 * 60 * 1000L // 14 minutes
    private val countdownHandler = Handler(Looper.getMainLooper())
    private val countdownRunnable = object : Runnable {
        override fun run() {
            if (timeLeftMillis > 0) {
                timeLeftMillis -= 1000
                updateTestTimerDisplay()
                countdownHandler.postDelayed(this, 1000)
            } else {
                onTimeUp()
            }
        }
    }

    private var recorder: MediaRecorder? = null
    private var isRecording = false
    private var startTimeMillis: Long = 0
    private val handler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            val elapsed = System.currentTimeMillis() - startTimeMillis
            binding.textSpeakingTimer.text = formatMillis(elapsed)
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySpeakingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = SpeakingPromptAdapter(emptyList()) { prompt ->
            showPrompt(prompt)
        }

        binding.recyclerSpeakingPrompts.layoutManager = LinearLayoutManager(this)
        binding.recyclerSpeakingPrompts.adapter = adapter

        updateTestTimerDisplay()
        countdownHandler.post(countdownRunnable)

        binding.buttonSpeakingRetry.setOnClickListener { loadSpeakingPrompts() }
        binding.buttonSpeakingRecord.setOnClickListener { startRecording() }
        binding.buttonSpeakingStop.setOnClickListener { stopRecording() }

        setupRubric()

        loadSpeakingPrompts()
    }

    private fun loadSpeakingPrompts() {
        binding.textSpeakingStatus.text = getString(R.string.speaking_status_loading)
        binding.progressSpeaking.visibility = View.VISIBLE
        binding.buttonSpeakingRetry.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            val url = getString(R.string.speaking_json_url)
            val prompts = fetchSpeakingPrompts(url)
            val resolved = if (prompts.isNotEmpty()) prompts else loadPromptsFromAssets()

            withContext(Dispatchers.Main) {
                binding.progressSpeaking.visibility = View.GONE
                binding.buttonSpeakingRetry.isEnabled = true

                if (resolved.isNotEmpty()) {
                    adapter.updateData(resolved)
                    showPrompt(resolved.first())
                    binding.textSpeakingStatus.text = getString(R.string.speaking_status_ready)
                } else {
                    val fallback = samplePrompts()
                    adapter.updateData(fallback)
                    showPrompt(fallback.first())
                    binding.textSpeakingStatus.text = getString(R.string.speaking_status_error)
                }
            }
        }
    }

    private fun fetchSpeakingPrompts(urlString: String): List<SpeakingPrompt> {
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
                parseSpeakingPrompts(response)
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection.disconnect()
        }
    }

    private fun loadPromptsFromAssets(): List<SpeakingPrompt> {
        return try {
            val json = assets.open("speaking.json").bufferedReader().use { it.readText() }
            parseSpeakingPrompts(json)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseSpeakingPrompts(jsonString: String): List<SpeakingPrompt> {
        val root = JSONObject(jsonString)
        val promptsArray = root.optJSONArray("prompts") ?: return emptyList()
        val prompts = mutableListOf<SpeakingPrompt>()

        for (i in 0 until promptsArray.length()) {
            val obj = promptsArray.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val title = obj.optString("title")
            val prompt = obj.optString("prompt")

            if (id.isNotBlank() && title.isNotBlank() && prompt.isNotBlank()) {
                prompts.add(SpeakingPrompt(id, title, prompt))
            }
        }

        return prompts
    }

    private fun samplePrompts(): List<SpeakingPrompt> {
        return listOf(
            SpeakingPrompt(
                id = "s1",
                title = "Part 1: Introduction",
                prompt = "Tell me about your hometown. What do you like most about it?"
            )
        )
    }

    private fun showPrompt(prompt: SpeakingPrompt) {
        currentPrompt = prompt
        binding.textSpeakingPrompt.text = prompt.prompt
        binding.textSpeakingTimer.text = "00:00"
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
        binding.seekSpeakingFluency.setOnSeekBarChangeListener(listener)
        binding.seekSpeakingLexical.setOnSeekBarChangeListener(listener)
        binding.seekSpeakingGrammar.setOnSeekBarChangeListener(listener)
        binding.seekSpeakingPronunciation.setOnSeekBarChangeListener(listener)
        updateOverallBand()
    }

    private fun updateOverallBand() {
        val band = listOf(
            binding.seekSpeakingFluency.progress + 1,
            binding.seekSpeakingLexical.progress + 1,
            binding.seekSpeakingGrammar.progress + 1,
            binding.seekSpeakingPronunciation.progress + 1
        ).average()
        binding.textSpeakingOverall.text = "${getString(R.string.speaking_overall)} ${"%.1f".format(band)}"
    }

    private fun startRecording() {
        if (isRecording) return
        if (!hasMicPermission()) {
            requestMicPermission()
            return
        }

        val outputFile = createOutputFile()
        if (outputFile == null) {
            Toast.makeText(this, getString(R.string.speaking_status_error), Toast.LENGTH_SHORT).show()
            return
        }

        recorder = @Suppress("DEPRECATION")
        MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(outputFile.absolutePath)
            prepare()
            start()
        }

        isRecording = true
        startTimeMillis = System.currentTimeMillis()
        handler.post(timerRunnable)
    }

    private fun stopRecording() {
        if (!isRecording) return
        val durationSeconds = (System.currentTimeMillis() - startTimeMillis) / 1000
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            recorder?.release()
            recorder = null
        }
        isRecording = false
        handler.removeCallbacks(timerRunnable)
        
        autoAssessSpeaking(durationSeconds)
        val score = binding.textSpeakingOverall.text.toString().replace(getString(R.string.speaking_overall), "").trim()
        val feedback = when {
            durationSeconds < 30 -> "Try to speak for longer. Aim for at least 1-2 minutes for part 2."
            durationSeconds < 60 -> "Good start. Expand your ideas with more details."
            else -> "Excellent duration! Your fluency and development are being assessed."
        }
        showScoreDialog(score, feedback)
    }

    private fun showScoreDialog(score: String, feedback: String) {
        val view = layoutInflater.inflate(R.layout.dialog_score, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<TextView>(R.id.textDialogScoreValue).text = score
        view.findViewById<TextView>(R.id.textDialogScoreFeedback).text = feedback
        view.findViewById<Button>(R.id.buttonDialogScoreClose).setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    private fun autoAssessSpeaking(seconds: Long) {
        if (isUserInteractingWithRubric || seconds == 0L) return

        // Heuristic based on fluency/duration
        val fluency = when {
            seconds < 10 -> 1
            seconds < 30 -> 3
            seconds < 60 -> 5
            seconds < 120 -> 6
            else -> 7
        }

        // Lexical/Grammar/Pronunciation - conservative estimates for offline
        val lexical = if (seconds > 60) 5 else 4
        val grammar = if (seconds > 30) 5 else 3
        val pronunciation = 5 // Neutral base

        binding.seekSpeakingFluency.progress = fluency
        binding.seekSpeakingLexical.progress = lexical
        binding.seekSpeakingGrammar.progress = grammar
        binding.seekSpeakingPronunciation.progress = pronunciation
        updateOverallBand()
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestMicPermission() {
        when {
            shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) -> {
                // Show an explanation to the user
                AlertDialog.Builder(this)
                    .setTitle("Microphone Permission Required")
                    .setMessage("This app needs microphone access to record your speaking responses for IELTS practice. Your recordings are stored locally on your device.")
                    .setPositiveButton("Grant Permission") { _, _ ->
                        ActivityCompat.requestPermissions(
                            this,
                            arrayOf(Manifest.permission.RECORD_AUDIO),
                            REQUEST_RECORD_AUDIO_PERMISSION
                        )
                    }
                    .setNegativeButton("Cancel") { dialog, _ ->
                        dialog.dismiss()
                        Toast.makeText(this, getString(R.string.speaking_permission_required), Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
            else -> {
                // First time asking, just request
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.RECORD_AUDIO),
                    REQUEST_RECORD_AUDIO_PERMISSION
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, proceed with recording
                Toast.makeText(this, "Permission granted. You can now record.", Toast.LENGTH_SHORT).show()
                startRecording()
            } else {
                // Permission denied
                if (!shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
                    // User selected "Don't ask again"
                    AlertDialog.Builder(this)
                        .setTitle("Permission Required")
                        .setMessage("Microphone permission is required to record your speaking responses. Please enable it in app settings.")
                        .setPositiveButton("Open Settings") { _, _ ->
                            openAppSettings()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                } else {
                    Toast.makeText(this, getString(R.string.speaking_permission_required), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun openAppSettings() {
        val intent = android.content.Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", packageName, null)
        )
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun createOutputFile(): File? {
        val dir = getExternalFilesDir("speaking") ?: return null
        if (!dir.exists()) dir.mkdirs()
        val safeTitle = (currentPrompt?.id ?: "prompt").lowercase(Locale.getDefault())
        val filename = "${safeTitle}_${System.currentTimeMillis()}.m4a"
        return File(dir, filename)
    }

    private fun formatMillis(ms: Long): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    private fun updateTestTimerDisplay() {
        val minutes = (timeLeftMillis / 1000) / 60
        val seconds = (timeLeftMillis / 1000) % 60
        binding.textSpeakingTestTimer.text = String.format("%02d:%02d", minutes, seconds)
    }

    private fun onTimeUp() {
        if (isRecording) {
            stopRecording()
        }
        Toast.makeText(this, "Test time is up!", Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownHandler.removeCallbacks(countdownRunnable)
        handler.removeCallbacks(timerRunnable)
        if (isRecording) {
            stopRecording()
        }
    }
}
