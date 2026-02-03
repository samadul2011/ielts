package com.samadul.ielts.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.samadul.ielts.ReadingTest
import com.samadul.ielts.network.ApiService
import com.samadul.ielts.network.NetworkResult
import com.samadul.ielts.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Repository for Reading module data
 * 
 * Handles data fetching from both network and local assets.
 * Provides a clean separation between data sources and ViewModels.
 */
class ReadingRepository(private val apiService: ApiService = RetrofitClient.apiService) {
    
    /**
     * Load reading tests from network API
     * 
     * @param url The URL to fetch tests from
     * @return NetworkResult containing list of tests or error
     */
    suspend fun loadTestsFromNetwork(url: String): NetworkResult<List<ReadingTest>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.loadReadingTests(url)
                
                if (response.isSuccessful) {
                    val tests = response.body()
                    if (tests != null) {
                        NetworkResult.Success(tests)
                    } else {
                        NetworkResult.Error("No data received from server")
                    }
                } else {
                    NetworkResult.Error("Error: ${response.code()} - ${response.message()}")
                }
            } catch (e: Exception) {
                NetworkResult.Error("Network error: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }
    
    /**
     * Load reading tests from local assets (fallback method)
     * 
     * @param context Android context to access assets
     * @param fileName Name of the JSON file in assets folder
     * @return NetworkResult containing list of tests or error
     */
    suspend fun loadTestsFromAssets(context: Context, fileName: String): NetworkResult<List<ReadingTest>> {
        return withContext(Dispatchers.IO) {
            try {
                val jsonString = StringBuilder()
                val inputStream = context.assets.open(fileName)
                val reader = BufferedReader(InputStreamReader(inputStream))
                var line: String?
                
                while (reader.readLine().also { line = it } != null) {
                    jsonString.append(line)
                }
                reader.close()
                
                val gson = Gson()
                val testListType = object : TypeToken<List<ReadingTest>>() {}.type
                val tests: List<ReadingTest> = gson.fromJson(jsonString.toString(), testListType)
                
                NetworkResult.Success(tests)
            } catch (e: Exception) {
                NetworkResult.Error("Failed to load from assets: ${e.localizedMessage}")
            }
        }
    }
    
    /**
     * Load tests with automatic fallback
     * Tries network first, falls back to assets if network fails
     * 
     * @param context Android context
     * @param url Network URL
     * @param fallbackAsset Local asset file name
     */
    suspend fun loadTestsWithFallback(
        context: Context,
        url: String,
        fallbackAsset: String = "reading_tests.json"
    ): NetworkResult<List<ReadingTest>> {
        // Try network first
        val networkResult = loadTestsFromNetwork(url)
        
        // If network fails, try assets
        return if (networkResult is NetworkResult.Error) {
            loadTestsFromAssets(context, fallbackAsset)
        } else {
            networkResult
        }
    }
}
