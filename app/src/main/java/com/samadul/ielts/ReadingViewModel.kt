package com.samadul.ielts

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samadul.ielts.network.NetworkResult
import com.samadul.ielts.repository.ReadingRepository
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * ViewModel for Reading Module with Retrofit Integration
 * Manages UI-related data in a lifecycle-conscious way
 * Uses Repository pattern for data fetching
 * Survives configuration changes and separates business logic from UI
 */
class ReadingViewModel(
    private val repository: ReadingRepository = ReadingRepository()
) : ViewModel() {

    // LiveData for UI state
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _tests = MutableLiveData<List<ReadingTest>>()
    val tests: LiveData<List<ReadingTest>> = _tests

    private val _currentTest = MutableLiveData<ReadingTest?>()
    val currentTest: LiveData<ReadingTest?> = _currentTest

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _score = MutableLiveData<ScoreResult?>()
    val score: LiveData<ScoreResult?> = _score

    private val _timeLeftMillis = MutableLiveData<Long>()
    val timeLeftMillis: LiveData<Long> = _timeLeftMillis

    // User answers storage
    private val userAnswers = mutableMapOf<String, Int>()

    init {
        _timeLeftMillis.value = 60 * 60 * 1000L // 60 minutes
    }

    /**
     * Load reading tests using Retrofit via Repository
     * Automatically falls back to assets if network fails
     */
    fun loadTests(context: Context, url: String) {
        if (_isLoading.value == true) return

        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            val result: NetworkResult<List<ReadingTest>> = repository.loadTestsWithFallback(context, url)
            when (result) {
                is NetworkResult.Success -> {
                    val tests = result.data ?: emptyList()
                    if (tests.isNotEmpty()) {
                        _tests.value = tests
                        _currentTest.value = tests.first()
                    } else {
                        _tests.value = getSampleTests()
                        _currentTest.value = _tests.value?.first()
                        _errorMessage.value = "No tests available. Using sample data."
                    }
                }
                is NetworkResult.Error -> {
                    _tests.value = getSampleTests()
                    _currentTest.value = _tests.value?.first()
                    _errorMessage.value = result.message
                }
                is NetworkResult.Loading -> {
                    // Already handled by _isLoading
                }
            }
            _isLoading.value = false
        }
    }
    
    /**
     * Load tests from network only (no fallback)
     */
    fun loadTestsFromNetwork(url: String) {
        if (_isLoading.value == true) return

        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            val result: NetworkResult<List<ReadingTest>> = repository.loadTestsFromNetwork(url)
            when (result) {
                is NetworkResult.Success -> {
                    val tests = result.data ?: emptyList()
                    _tests.value = tests
                    if (tests.isNotEmpty()) {
                        _currentTest.value = tests.first()
                    }
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message
                }
                is NetworkResult.Loading -> {
                    // Already handled by _isLoading
                }
            }
            _isLoading.value = false
        }
    }
    
    /**
     * Load tests from assets only (offline mode)
     */
    fun loadTestsFromAssets(context: Context, fileName: String = "reading_tests.json") {
        if (_isLoading.value == true) return

        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            val result: NetworkResult<List<ReadingTest>> = repository.loadTestsFromAssets(context, fileName)
            when (result) {
                is NetworkResult.Success -> {
                    val tests = result.data ?: emptyList()
                    _tests.value = tests
                    if (tests.isNotEmpty()) {
                        _currentTest.value = tests.first()
                    }
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message
                    _tests.value = getSampleTests()
                    _currentTest.value = _tests.value?.first()
                }
                is NetworkResult.Loading -> {
                    // Already handled by _isLoading
                }
            }
            _isLoading.value = false
        }
    }

    /**
     * Select a specific test
     */
    fun selectTest(test: ReadingTest) {
        _currentTest.value = test
        userAnswers.clear()
        _score.value = null
        _timeLeftMillis.value = 60 * 60 * 1000L
    }

    /**
     * Save user's answer for a question
     */
    fun saveAnswer(questionId: String, answerIndex: Int) {
        userAnswers[questionId] = answerIndex
    }

    /**
     * Get user's answer for a question
     */
    fun getAnswer(questionId: String): Int {
        return userAnswers[questionId] ?: -1
    }

    /**
     * Submit answers and calculate score
     */
    fun submitAnswers() {
        val test = _currentTest.value ?: return
        
        var correctCount = 0
        test.questions.forEach { question ->
            val userAnswer = userAnswers[question.id] ?: -1
            if (userAnswer == question.answerIndex) {
                correctCount++
            }
        }

        val total = test.questions.size
        val percentage = if (total > 0) (correctCount.toDouble() / total) * 100 else 0.0
        val percentageStr = String.format("%.1f", percentage)
        val scoreStr = "$correctCount/$total ($percentageStr%)"

        val feedback = when {
            percentage >= 90 -> "Excellent! You have strong reading comprehension skills."
            percentage >= 70 -> "Well done! You understood most of the passage."
            percentage >= 60 -> "Good job. You captured most of the key points."
            else -> "Keep practicing. Focus on skimming and scanning for keywords."
        }

        _score.value = ScoreResult(correctCount, total, percentage, scoreStr, feedback)
    }

    /**
     * Update timer
     */
    fun updateTimer(timeLeft: Long) {
        _timeLeftMillis.value = timeLeft
    }

    /**
     * Reset the test
     */
    fun resetTest() {
        userAnswers.clear()
        _score.value = null
        _timeLeftMillis.value = 60 * 60 * 1000L
    }

    /**
     * Clear only user answers (used when switching tests)
     */
    fun clearAnswers() {
        userAnswers.clear()
        _score.value = null
    }

    // Sample data for fallback
    private fun getSampleTests(): List<ReadingTest> {
        return listOf(
            ReadingTest(
                id = "sample-1",
                title = "Sample Reading Test",
                passage = "This is a sample IELTS reading passage. Replace with actual content from JSON files or online sources.",
                questions = listOf(
                    ReadingQuestion(
                        id = "q1",
                        prompt = "What is the main purpose of this passage?",
                        options = listOf(
                            "To provide a sample test",
                            "To teach IELTS reading",
                            "To demonstrate the app",
                            "To test user knowledge"
                        ),
                        answerIndex = 0
                    )
                )
            )
        )
    }

    /**
     * Data class for score results
     */
    data class ScoreResult(
        val correct: Int,
        val total: Int,
        val percentage: Double,
        val scoreText: String,
        val feedback: String
    )
}
