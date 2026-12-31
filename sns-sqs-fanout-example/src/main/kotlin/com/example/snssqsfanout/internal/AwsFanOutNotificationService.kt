package com.example.snssqsfanout.internal

import com.example.snssqsfanout.FanOutNotificationService
import com.example.snssqsfanout.FanOutNotificationServiceException
import io.github.awskotlin.sns.SnsTemplate
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class AwsFanOutNotificationService(private val template: SnsTemplate) : FanOutNotificationService {
    companion object {
        private val log = LoggerFactory.getLogger(FanOutNotificationService::class.java)
    }

    override suspend fun publish(topicArn: String, message: String, subject: String?): String? {
        log.debug("publishing to topic: $topicArn")
        val response = try {
            template.topic(topicArn).publish(message, subject)
        } catch (e: Exception) {
            log.error("error occurred when publishing notification: ${e.message}")
            throw FanOutNotificationServiceException(e.message ?: "Failed to publish notification")
        }
        return response.messageId
    }
}
