package com.samadul.ielts

data class ReadingTest(
    val id: String,
    val title: String,
    val passage: String,
    val questions: List<ReadingQuestion>
)

data class ReadingQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int
)
