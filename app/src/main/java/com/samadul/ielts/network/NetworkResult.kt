package com.samadul.ielts.network

/**
 * Sealed class to represent different states of network calls
 * 
 * Usage:
 * when (result) {
 *     is NetworkResult.Success -> // Handle success
 *     is NetworkResult.Error -> // Handle error
 *     is NetworkResult.Loading -> // Show loading
 * }
 */
sealed class NetworkResult<T>(
    val data: T? = null,
    val message: String? = null
) {
    /**
     * Successful network call with data
     */
    class Success<T>(data: T) : NetworkResult<T>(data)
    
    /**
     * Failed network call with error message
     */
    class Error<T>(message: String, data: T? = null) : NetworkResult<T>(data, message)
    
    /**
     * Loading state - network call in progress
     */
    class Loading<T> : NetworkResult<T>()
}
