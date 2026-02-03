package com.samadul.ielts.network

import com.samadul.ielts.ListeningTest
import com.samadul.ielts.ReadingTest
import com.samadul.ielts.SpeakingPrompt
import com.samadul.ielts.WritingTask
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Url

/**
 * Retrofit API Service for IELTS app
 * 
 * Defines all API endpoints for fetching test data.
 * Uses coroutines (suspend functions) for async operations.
 */
interface ApiService {
    
    /**
     * Fetch listening tests from a dynamic URL
     * Example: loadListeningTests("https://api.example.com/listening_tests.json")
     */
    @GET
    suspend fun loadListeningTests(@Url url: String): Response<List<ListeningTest>>
    
    /**
     * Fetch reading tests from a dynamic URL
     * Example: loadReadingTests("https://api.example.com/reading_tests.json")
     */
    @GET
    suspend fun loadReadingTests(@Url url: String): Response<List<ReadingTest>>
    
    /**
     * Fetch writing tasks from a dynamic URL
     * Example: loadWritingTasks("https://api.example.com/writing_tasks.json")
     */
    @GET
    suspend fun loadWritingTasks(@Url url: String): Response<List<WritingTask>>
    
    /**
     * Fetch speaking prompts from a dynamic URL
     * Example: loadSpeakingPrompts("https://api.example.com/speaking_prompts.json")
     */
    @GET
    suspend fun loadSpeakingPrompts(@Url url: String): Response<List<SpeakingPrompt>>
    
    /**
     * Alternative: Fetch tests using path parameter
     * Example: loadTestsByType("listening")
     */
    @GET("tests/{type}.json")
    suspend fun loadTestsByType(@Path("type") type: String): Response<Any>
}
