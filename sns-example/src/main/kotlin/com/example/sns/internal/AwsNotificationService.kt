package com.example.sns.internal

import com.example.sns.NotificationService
import com.example.sns.NotificationServiceException
import io.github.awskotlin.sns.SnsTemplate
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class AwsNotificationService(private val template: SnsTemplate) : NotificationService {
    companion object {
        private val log = LoggerFactory.getLogger(NotificationService::class.java)
    }

    override suspend fun createTopic(topicName: String): String {
        log.debug("creating topic: $topicName")
        return try {
            template.createTopic(topicName)
        } catch (e: Exception) {
            log.error("error occurred when creating topic: ${e.message}")
            throw NotificationServiceException(e.message ?: "Failed to create topic: $topicName")
        }
    }

    override suspend fun publish(topicArn: String, message: String, subject: String?): String? {
        log.debug("publishing to topic: $topicArn")
        val messageSubject = subject
        val response = try {
            template.topic(topicArn).publish(message, messageSubject)
        } catch (e: Exception) {
            log.error("error occurred when publishing notification: ${e.message}")
            throw NotificationServiceException(e.message ?: "Failed to publish notification")
        }
        return response.messageId
    }
}
