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
            template.createTopic(topicName).send()
        } catch (e: Exception) {
            log.error("error occurred when creating topic: ${e.message}")
            throw NotificationServiceException(e.message ?: "Failed to create topic: $topicName")
        }
    }

    override suspend fun publish(topicArn: String, message: String, subject: String?): String? {
        log.debug("publishing to topic: $topicArn")
        val messageSubject = subject
        val response = try {
            val spec = template.topic(topicArn).publish(message)
            messageSubject?.let { spec.subject(it) }
            spec.send()
        } catch (e: Exception) {
            log.error("error occurred when publishing notification: ${e.message}")
            throw NotificationServiceException(e.message ?: "Failed to publish notification")
        }
        return response.messageId
    }

    override suspend fun subscribeQueue(topicArn: String, queueArn: String, rawMessageDelivery: Boolean): String? {
        log.debug("subscribing queue $queueArn to topic $topicArn (rawMessageDelivery=$rawMessageDelivery)")
        return try {
            template.topic(topicArn).subscribe("sqs", queueArn)
                .rawMessageDelivery(rawMessageDelivery)
                .send()
        } catch (e: Exception) {
            log.error("error occurred when subscribing queue: ${e.message}")
            throw NotificationServiceException(e.message ?: "Failed to subscribe queue: $queueArn")
        }
    }
}
