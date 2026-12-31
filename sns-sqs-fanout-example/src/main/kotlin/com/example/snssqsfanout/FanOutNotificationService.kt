package com.example.snssqsfanout

interface FanOutNotificationService {
    suspend fun publish(topicArn: String, message: String, subject: String? = null): String?
}

data class FanOutNotificationServiceException(val error: String) : RuntimeException(error)
