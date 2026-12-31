package com.example.snssqsfanout.internal

import io.github.awskotlin.sns.NotificationMessageConverter
import io.github.awskotlin.sns.SnsNotification
import io.github.awskotlin.sqs.MessageConverter
import io.github.awskotlin.sqs.listener.SqsListener
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class FanOutNotificationReceiver(converter: MessageConverter) {
    private val notifications = converter as? NotificationMessageConverter
        ?: NotificationMessageConverter(converter)

    companion object {
        private val log = LoggerFactory.getLogger(FanOutNotificationReceiver::class.java)
    }

    // Envelope mode delivers the SNS JSON document as the SQS body. The SQS kotlinx
    // converter has no serializer for SnsNotification, so parse with the SNS converter.
    @SqsListener(FanOutSubscription.QUEUE_NAME)
    suspend fun onNotification(body: String) {
        val notification = notifications.fromBody(body, SnsNotification::class.java)
        log.debug("received notification ${notification.messageId}: ${notification.message}")
        log.debug("like an event listener, do side effect...")
    }
}
