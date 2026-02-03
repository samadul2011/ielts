package com.samadul.ielts

data class ListeningTest(
    val id: String,
    val title: String,
    val passage: String,
    val description: String,
    val questions: List<Question> = emptyList()
)

data class Question(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int
)
