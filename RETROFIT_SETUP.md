# Retrofit Networking Setup - Complete Guide

## Overview
Retrofit has been successfully integrated into the IELTS app. This document explains how to use the new networking layer.

## Architecture

```
┌─────────────────┐
│   Activity      │ (UI Layer)
└────────┬────────┘
         │
         │ observes LiveData
         ▼
┌─────────────────┐
│   ViewModel     │ (Business Logic)
└────────┬────────┘
         │
         │ calls methods
         ▼
┌─────────────────┐
│   Repository    │ (Data Layer)
└────────┬────────┘
         │
         │ uses
         ▼
┌─────────────────┐
│  RetrofitClient │ (Network Layer)
└────────┬────────┘
         │
         │ makes API calls
         ▼
┌─────────────────┐
│   API Server    │
└─────────────────┘
```

## Files Created

### 1. Network Layer
- **`network/ApiService.kt`** - Retrofit API interface with endpoint definitions
- **`network/RetrofitClient.kt`** - Singleton Retrofit client with OkHttp configuration
- **`network/NetworkResult.kt`** - Sealed class for handling network states

### 2. Repository Layer
- **`repository/ReadingRepository.kt`** - Data repository with network + assets fallback

### 3. Updated Files
- **`ReadingViewModel.kt`** - Now uses Repository instead of direct networking
- **`build.gradle.kts`** - Added Retrofit dependencies
- **`gradle/libs.versions.toml`** - Added Retrofit version catalog entries

## Dependencies Added

```kotlin
// Retrofit for REST API calls
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")

// OkHttp for HTTP client
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

// Gson for JSON parsing
implementation("com.google.code.gson:gson:2.11.0")
```

## How to Use

### Method 1: Load with Network + Assets Fallback (Recommended)

```kotlin
class ReadingActivity : AppCompatActivity() {
    private val viewModel: ReadingViewModel by viewModels()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Load tests - tries network first, falls back to assets
        viewModel.loadTests(
            context = this,
            url = "https://your-api.com/reading_tests.json"
        )
        
        // Observe results
        viewModel.tests.observe(this) { tests ->
            // Update UI with tests
        }
        
        viewModel.errorMessage.observe(this) { error ->
            error?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
            }
        }
    }
}
```

### Method 2: Network Only

```kotlin
// Only fetch from network, don't use local fallback
viewModel.loadTestsFromNetwork("https://your-api.com/reading_tests.json")
```

### Method 3: Assets Only (Offline Mode)

```kotlin
// Only load from local assets
viewModel.loadTestsFromAssets(this, "reading_tests.json")
```

## API Configuration

### Change Base URL

Edit `RetrofitClient.kt`:

```kotlin
object RetrofitClient {
    private const val BASE_URL = "https://your-api-domain.com/"
    // ... rest of code
}
```

### Toggle Logging

For production, disable verbose logging:

```kotlin
private val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.NONE // Disable in production
    // level = HttpLoggingInterceptor.Level.BODY // Use in debug
}
```

### Adjust Timeouts

Edit `RetrofitClient.kt`:

```kotlin
private val okHttpClient = OkHttpClient.Builder()
    .addInterceptor(loggingInterceptor)
    .connectTimeout(30, TimeUnit.SECONDS) // Connection timeout
    .readTimeout(30, TimeUnit.SECONDS)    // Read timeout
    .writeTimeout(30, TimeUnit.SECONDS)   // Write timeout
    .build()
```

## Network State Handling

The `NetworkResult` sealed class provides three states:

```kotlin
viewModel.tests.observe(this) { result ->
    when (result) {
        is NetworkResult.Success -> {
            // Handle successful response
            val data = result.data
        }
        is NetworkResult.Error -> {
            // Handle error
            val errorMsg = result.message
        }
        is NetworkResult.Loading -> {
            // Show loading indicator
        }
    }
}
```

## Expected JSON Format

### Reading Tests JSON

```json
[
  {
    "id": "reading-001",
    "title": "Climate Change Impact",
    "passage": "Climate change is one of the most pressing issues...",
    "questions": [
      {
        "id": "q1",
        "prompt": "What is the main topic of the passage?",
        "options": [
          "Climate change",
          "Global warming",
          "Environmental issues",
          "Weather patterns"
        ],
        "answerIndex": 0
      }
    ]
  }
]
```

## Creating Repositories for Other Modules

### Listening Repository Example

```kotlin
class ListeningRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {
    suspend fun loadTests(url: String): NetworkResult<List<ListeningTest>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.loadListeningTests(url)
                if (response.isSuccessful) {
                    NetworkResult.Success(response.body() ?: emptyList())
                } else {
                    NetworkResult.Error("Error: ${response.code()}")
                }
            } catch (e: Exception) {
                NetworkResult.Error(e.localizedMessage ?: "Unknown error")
            }
        }
    }
}
```

### Update ViewModel to Use Repository

```kotlin
class ListeningViewModel(
    private val repository: ListeningRepository = ListeningRepository()
) : ViewModel() {
    
    private val _tests = MutableLiveData<List<ListeningTest>>()
    val tests: LiveData<List<ListeningTest>> = _tests
    
    fun loadTests(url: String) {
        viewModelScope.launch {
            when (val result = repository.loadTests(url)) {
                is NetworkResult.Success -> _tests.value = result.data
                is NetworkResult.Error -> // Handle error
                is NetworkResult.Loading -> // Handle loading
            }
        }
    }
}
```

## Adding New API Endpoints

### 1. Define in ApiService

```kotlin
interface ApiService {
    @GET("vocabulary/{level}.json")
    suspend fun loadVocabulary(
        @Path("level") level: String
    ): Response<List<Word>>
    
    @POST("progress")
    suspend fun saveProgress(
        @Body progress: UserProgress
    ): Response<SaveResult>
}
```

### 2. Create Repository Method

```kotlin
class VocabularyRepository {
    suspend fun loadWords(level: String): NetworkResult<List<Word>> {
        // Implementation
    }
}
```

### 3. Use in ViewModel

```kotlin
class VocabularyViewModel(
    private val repository: VocabularyRepository = VocabularyRepository()
) : ViewModel() {
    fun loadWords(level: String) {
        viewModelScope.launch {
            val result = repository.loadWords(level)
            // Handle result
        }
    }
}
```

## Error Handling Best Practices

```kotlin
viewModel.errorMessage.observe(this) { error ->
    error?.let {
        when {
            it.contains("network", ignoreCase = true) -> {
                // Network error - show retry option
                showRetryDialog()
            }
            it.contains("timeout", ignoreCase = true) -> {
                // Timeout error
                Toast.makeText(this, "Request timed out", Toast.LENGTH_LONG).show()
            }
            else -> {
                // Generic error
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
            }
        }
    }
}
```

## Testing Network Calls

### Unit Test Example

```kotlin
@Test
fun `loadTests returns success when API call succeeds`() = runTest {
    // Given
    val mockTests = listOf(ReadingTest(/* ... */))
    val mockResponse = Response.success(mockTests)
    `when`(mockApiService.loadReadingTests(any())).thenReturn(mockResponse)
    
    // When
    val result = repository.loadTestsFromNetwork("test-url")
    
    // Then
    assertTrue(result is NetworkResult.Success)
    assertEquals(mockTests, (result as NetworkResult.Success).data)
}
```

## Migration Checklist

To migrate other modules to Retrofit:

- [ ] Create model data classes (if not exists)
- [ ] Add API methods to `ApiService.kt`
- [ ] Create Repository class for the module
- [ ] Update ViewModel to use Repository
- [ ] Update Activity to observe LiveData
- [ ] Add error handling UI
- [ ] Test with actual API or mock server
- [ ] Add loading indicators
- [ ] Handle offline scenarios

## Benefits of This Setup

✅ **Separation of Concerns** - Clear layers (UI → ViewModel → Repository → Network)  
✅ **Type Safety** - Compile-time checking of API calls  
✅ **Testability** - Easy to mock and test each layer  
✅ **Error Handling** - Centralized network error management  
✅ **Automatic Fallback** - Falls back to assets if network fails  
✅ **Lifecycle Aware** - ViewModels survive configuration changes  
✅ **Logging** - Built-in request/response logging for debugging  
✅ **Timeouts** - Configurable connection and read timeouts  

## Next Steps

1. **Deploy API Server** - Host your JSON files on a server
2. **Update URLs** - Change placeholder URLs to actual endpoints
3. **Apply to Other Modules** - Create repositories for Listening, Writing, Speaking
4. **Add Caching** - Implement Room database for offline caching
5. **Add Authentication** - If needed, add API keys or OAuth tokens
6. **Optimize** - Add request caching, retry logic, etc.

## Production Checklist

Before releasing:

- [ ] Disable verbose logging (set to `NONE`)
- [ ] Use ProGuard rules for Retrofit/Gson
- [ ] Add network security configuration
- [ ] Implement certificate pinning (if needed)
- [ ] Add analytics for API failures
- [ ] Test on slow networks
- [ ] Handle offline mode gracefully
- [ ] Add retry mechanisms for failed requests

## ProGuard Rules

Add to `proguard-rules.pro`:

```proguard
# Retrofit
-keepattributes Signature
-keepattributes Exceptions
-keep class retrofit2.** { *; }

# Gson
-keep class com.google.gson.** { *; }
-keep class com.samadul.ielts.models.** { *; }

# OkHttp
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }
```

## Support

For issues or questions about Retrofit integration:
- Check Retrofit documentation: https://square.github.io/retrofit/
- Review OkHttp docs: https://square.github.io/okhttp/
- Inspect network logs in Android Studio (View → Tool Windows → Logcat)

---

**Version**: 1.0  
**Last Updated**: January 28, 2026  
**Status**: ✅ Implemented for Reading module
