package com.samadul.ielts

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject
import com.samadul.ielts.databinding.ActivityListeningQuestionsBinding

class ListeningQuestionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityListeningQuestionsBinding
    private var questions: List<Question> = emptyList()
    private val questionViews = mutableListOf<QuestionView>()
    private var isSubmitted = false
    private var passage: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListeningQuestionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val testTitle = intent.getStringExtra("testTitle") ?: "Listening Test"
        val questionsJson = intent.getStringExtra("questions") ?: "[]"
        passage = intent.getStringExtra("passage") ?: ""
        
        binding.textTestTitle.text = testTitle
        questions = parseQuestions(questionsJson)

        setupQuestions()

        binding.buttonSubmit.setOnClickListener {
            if (!isSubmitted) {
                submitAnswers()
            } else {
                resetQuestions()
            }
        }

        binding.buttonViewTranscript.setOnClickListener {
            showTranscriptDialog()
        }

        binding.buttonBack.setOnClickListener {
            finish()
        }
    }

    private fun parseQuestions(jsonString: String): List<Question> {
        val list = mutableListOf<Question>()
        val jsonArray = JSONArray(jsonString)
        
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val id = obj.optString("id")
            val prompt = obj.optString("prompt")
            val optionsArray = obj.optJSONArray("options")
            val options = mutableListOf<String>()
            
            if (optionsArray != null) {
                for (j in 0 until optionsArray.length()) {
                    options.add(optionsArray.getString(j))
                }
            }
            
            val answerIndex = obj.optInt("answerIndex", 0)
            list.add(Question(id, prompt, options, answerIndex))
        }
        
        return list
    }

    private fun setupQuestions() {
        binding.questionsContainer.removeAllViews()
        questionViews.clear()

        questions.forEachIndexed { index, question ->
            val view = LayoutInflater.from(this).inflate(
                R.layout.item_listening_question,
                binding.questionsContainer,
                false
            )

            val textQuestionNumber = view.findViewById<TextView>(R.id.textQuestionNumber)
            val textQuestionPrompt = view.findViewById<TextView>(R.id.textQuestionPrompt)
            val radioGroup = view.findViewById<RadioGroup>(R.id.radioGroupOptions)
            val textFeedback = view.findViewById<TextView>(R.id.textFeedback)

            textQuestionNumber.text = "Question ${index + 1}"
            textQuestionPrompt.text = question.prompt

            question.options.forEachIndexed { optionIndex, option ->
                val radioButton = RadioButton(this).apply {
                    text = option
                    id = optionIndex
                }
                radioGroup.addView(radioButton)
            }

            binding.questionsContainer.addView(view)
            questionViews.add(QuestionView(radioGroup, textFeedback, question.answerIndex))
        }
    }

    private fun submitAnswers() {
        var correctCount = 0
        val totalQuestions = questionViews.size

        questionViews.forEach { questionView ->
            val selectedId = questionView.radioGroup.checkedRadioButtonId
            val isCorrect = selectedId == questionView.correctAnswerIndex

            if (isCorrect) {
                correctCount++
                questionView.textFeedback.apply {
                    text = "✓ Correct!"
                    setTextColor(Color.parseColor("#4CAF50"))
                    visibility = TextView.VISIBLE
                }
            } else {
                questionView.textFeedback.apply {
                    text = "✗ Incorrect. Correct answer: ${questionView.correctAnswerIndex + 1}"
                    setTextColor(Color.parseColor("#F44336"))
                    visibility = TextView.VISIBLE
                }
            }

            // Disable radio buttons after submission
            for (i in 0 until questionView.radioGroup.childCount) {
                questionView.radioGroup.getChildAt(i).isEnabled = false
            }
        }

        val score = (correctCount.toFloat() / totalQuestions * 100).toInt()
        binding.textResult.apply {
            text = "Score: $correctCount / $totalQuestions ($score%)"
            setTextColor(if (score >= 70) Color.parseColor("#4CAF50") else Color.parseColor("#FF9800"))
            visibility = TextView.VISIBLE
        }

        val scoreStr = "$correctCount / $totalQuestions"
        val feedback = when {
            score >= 90 -> "Outstanding! Your listening skills are excellent."
            score >= 70 -> "Great result! You've mastered this exercise."
            score >= 50 -> "Good effort. Try to listen for specific keywords next time."
            else -> "Keep practicing. Repetition is key to improving listening."
        }
        showScoreDialog(scoreStr, feedback)

        binding.buttonSubmit.text = "Try Again"
        isSubmitted = true
        binding.buttonViewTranscript.visibility = View.VISIBLE
    }

    private fun showTranscriptDialog() {
        AlertDialog.Builder(this)
            .setTitle("Listening Transcript")
            .setMessage(passage)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showScoreDialog(score: String, feedback: String) {
        val view = layoutInflater.inflate(R.layout.dialog_score, null)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<TextView>(R.id.textDialogScoreTitle).text = "Listening Score"
        view.findViewById<TextView>(R.id.textDialogScoreValue).text = score
        view.findViewById<TextView>(R.id.textDialogScoreSub).text = "Correct Answers"
        view.findViewById<TextView>(R.id.textDialogScoreFeedback).text = feedback
        view.findViewById<Button>(R.id.buttonDialogScoreClose).setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    private fun resetQuestions() {
        isSubmitted = false
        binding.buttonSubmit.text = "Submit Answers"
        binding.textResult.visibility = TextView.GONE
        binding.buttonViewTranscript.visibility = View.GONE
        setupQuestions()
    }

    private data class QuestionView(
        val radioGroup: RadioGroup,
        val textFeedback: TextView,
        val correctAnswerIndex: Int
    )
}
