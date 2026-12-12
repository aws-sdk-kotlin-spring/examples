package com.example.sns.internal

import io.github.awskotlin.sns.SnsNotification
import io.github.awskotlin.sqs.listener.SqsListener
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class NotificationReceiver {
    companion object {
        private val log = LoggerFactory.getLogger(NotificationReceiver::class.java)
    }

    // Without raw message delivery the converter turns the SNS JSON envelope into SnsNotification.
    @SqsListener(FanOutConfig.QUEUE_NAME)
    suspend fun onNotification(notification: SnsNotification) {
        log.debug("received notification ${notification.messageId}: ${notification.message}")
        log.debug("like an event listener, do side effect...")
    }
}
