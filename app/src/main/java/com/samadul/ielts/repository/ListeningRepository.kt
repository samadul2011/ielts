package com.samadul.ielts.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.samadul.ielts.ListeningTest
import com.samadul.ielts.network.ApiService
import com.samadul.ielts.network.NetworkResult
import com.samadul.ielts.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Repository for Listening module data
 * Follow this pattern for Writing and Speaking modules
 */
class ListeningRepository(private val apiService: ApiService = RetrofitClient.apiService) {
    
    /**
     * Load listening tests from network API
     */
    suspend fun loadTestsFromNetwork(url: String): NetworkResult<List<ListeningTest>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.loadListeningTests(url)
                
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
     * Load listening tests from local assets
     */
    suspend fun loadTestsFromAssets(context: Context, fileName: String): NetworkResult<List<ListeningTest>> {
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
                val testListType = object : TypeToken<List<ListeningTest>>() {}.type
                val tests: List<ListeningTest> = gson.fromJson(jsonString.toString(), testListType)
                
                NetworkResult.Success(tests)
            } catch (e: Exception) {
                NetworkResult.Error("Failed to load from assets: ${e.localizedMessage}")
            }
        }
    }
    
    /**
     * Load tests with automatic fallback
     */
    suspend fun loadTestsWithFallback(
        context: Context,
        url: String,
        fallbackAsset: String = "listening_tests.json"
    ): NetworkResult<List<ListeningTest>> {
        val networkResult = loadTestsFromNetwork(url)
        
        return if (networkResult is NetworkResult.Error) {
            loadTestsFromAssets(context, fallbackAsset)
        } else {
            networkResult
        }
    }
}
