package com.example.sns.internal

import io.github.awskotlin.sns.SnsNotification
import io.github.awskotlin.sns.SnsNotificationSqsMessageConverter
import io.github.awskotlin.sqs.SqsMessageConverter
import io.github.awskotlin.sqs.listener.SqsListener
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class NotificationReceiver(converter: SqsMessageConverter) {
    private val notifications = converter as? SnsNotificationSqsMessageConverter
        ?: SnsNotificationSqsMessageConverter(converter)

    companion object {
        private val log = LoggerFactory.getLogger(NotificationReceiver::class.java)
    }

    // Envelope mode delivers the SNS JSON document as the SQS body. The SQS kotlinx
    // converter has no serializer for SnsNotification, so parse with the SNS converter.
    @SqsListener(FanOutConfig.QUEUE_NAME)
    suspend fun onNotification(body: String) {
        val notification = notifications.fromBody(body, SnsNotification::class.java)
        log.debug("received notification ${notification.messageId}: ${notification.message}")
        log.debug("like an event listener, do side effect...")
    }
}
