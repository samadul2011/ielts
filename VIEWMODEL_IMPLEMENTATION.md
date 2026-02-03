# ViewModel Implementation Example - Reading Module

## Overview

The Reading module has been refactored to follow the **MVVM (Model-View-ViewModel)** architecture pattern, demonstrating modern Android development best practices.

## Architecture Components

### 1. **ReadingViewModel** (`ReadingViewModel.kt`)

A lifecycle-aware ViewModel that manages UI-related data and business logic.

#### Key Features:
- **Survives Configuration Changes**: Data persists through screen rotations
- **Separation of Concerns**: Business logic separated from UI code
- **LiveData Integration**: Observable data for reactive UI updates
- **Coroutine Support**: Asynchronous operations in viewModelScope

#### Responsibilities:
- Loading test data from network/assets
- Managing current test selection
- Tracking user answers
- Calculating scores
- Timer management
- Error handling

#### LiveData Properties:
```kotlin
val isLoading: LiveData<Boolean>          // Loading state
val tests: LiveData<List<ReadingTest>>    // Available tests
val currentTest: LiveData<ReadingTest?>   // Currently selected test
val errorMessage: LiveData<String?>       // Error messages
val score: LiveData<ScoreResult?>         // Score results
val timeLeftMillis: LiveData<Long>        // Timer countdown
```

### 2. **ReadingActivity** (Updated)

Simplified Activity that observes ViewModel data and updates UI.

#### Changes Made:
- ✅ Removed network/data loading logic → Moved to ViewModel
- ✅ Removed test selection logic → Moved to ViewModel
- ✅ Removed score calculation → Moved to ViewModel
- ✅ Added LiveData observers
- ✅ Simplified onCreate() setup
- ✅ Better separation of concerns

#### Key Methods:
- `setupObservers()` - Observes ViewModel LiveData
- `setupAdapters()` - Initializes RecyclerView adapters
- `setupClickListeners()` - Handles button clicks

### 3. **ReadingQuestionAdapter** (Enhanced)

Updated adapter to support callbacks for answer selection.

#### Changes:
- Added `onAnswerSelected` callback parameter
- Notifies ViewModel when user selects an answer
- Maintains answer state for UI

## Benefits of MVVM Pattern

### 1. **Lifecycle Awareness**
- ViewModel survives configuration changes (rotation, language change)
- No data loss during screen rotation
- Proper cleanup of resources

### 2. **Testability**
- Business logic can be unit tested without Android framework
- ViewModel can be tested independently
- Mock dependencies easily

### 3. **Maintainability**
- Clear separation of responsibilities
- Easier to understand and modify
- Reduced coupling between components

### 4. **Reactive UI**
- UI automatically updates when data changes
- No manual state management
- Prevents memory leaks with lifecycle-aware observers

## Data Flow

```
User Action (Activity)
        ↓
ViewModel Method Call
        ↓
Business Logic (ViewModel)
        ↓
LiveData Update
        ↓
Observer Notification
        ↓
UI Update (Activity)
```

## Example Usage

### Loading Tests
```kotlin
// Activity
viewModel.loadTests(context, url)

// ViewModel handles loading and updates LiveData
// Activity observes and updates UI automatically
```

### Selecting Answers
```kotlin
// User selects answer in UI
questionsAdapter = ReadingQuestionAdapter(questions) { questionId, answerIndex ->
    viewModel.saveAnswer(questionId, answerIndex)
}
```

### Submitting Answers
```kotlin
// Activity
viewModel.submitAnswers()

// ViewModel calculates score and updates LiveData
viewModel.score.observe(this) { scoreResult ->
    // UI automatically updates when score is available
    showScoreDialog(scoreResult.scoreText, scoreResult.feedback)
}
```

## Dependencies Added

```toml
# gradle/libs.versions.toml
lifecycleViewModel = "2.8.7"

androidx-lifecycle-viewmodel-ktx = { ... }
androidx-lifecycle-livedata-ktx = { ... }
```

```kotlin
// app/build.gradle.kts
implementation(libs.androidx.lifecycle.viewmodel.ktx)
implementation(libs.androidx.lifecycle.livedata.ktx)
```

## Extending to Other Modules

This pattern can be applied to other modules (Listening, Writing, Speaking) by:

1. Creating a ViewModel class (e.g., `ListeningViewModel`)
2. Moving business logic from Activity to ViewModel
3. Exposing data via LiveData
4. Observing LiveData in Activity
5. Updating UI reactively

## Best Practices Demonstrated

✅ **Single Responsibility**: Each component has one clear purpose  
✅ **Dependency Injection Ready**: ViewModel can receive dependencies  
✅ **Error Handling**: Proper error states and user feedback  
✅ **Memory Safety**: No memory leaks with lifecycle-aware components  
✅ **Coroutines**: Asynchronous operations properly scoped  
✅ **State Management**: Centralized state in ViewModel  

## Testing Example

```kotlin
class ReadingViewModelTest {
    @Test
    fun `submitAnswers calculates correct score`() {
        // Given
        val viewModel = ReadingViewModel()
        val testData = createTestData()
        
        // When
        viewModel.saveAnswer("q1", 0) // Correct answer
        viewModel.saveAnswer("q2", 1) // Wrong answer
        viewModel.submitAnswers()
        
        // Then
        val score = viewModel.score.value
        assertEquals(1, score?.correct)
        assertEquals(2, score?.total)
        assertEquals(50.0, score?.percentage)
    }
}
```

## Next Steps

Consider implementing:
- **Repository Pattern**: Separate data sources from ViewModel
- **Dependency Injection**: Use Hilt/Dagger for better testing
- **StateFlow**: Modern alternative to LiveData
- **SavedStateHandle**: Persist state across process death
- **Use Cases**: Further separate business logic

---

**Note**: This is a demonstration of MVVM architecture. Apply the same pattern to other modules (Listening, Writing, Speaking) for consistency and maintainability.
