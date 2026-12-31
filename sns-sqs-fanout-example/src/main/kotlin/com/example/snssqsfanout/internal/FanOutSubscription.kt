package com.example.snssqsfanout.internal

import aws.sdk.kotlin.services.sqs.SqsClient
import io.github.awskotlin.sns.SnsTemplate
import io.github.awskotlin.sns.initializeFanOut
import kotlinx.coroutines.runBlocking
import org.springframework.beans.factory.InitializingBean
import org.springframework.stereotype.Component

/**
 * Creates the topic, queue, queue policy and subscription before `@SqsListener` containers
 * resolve queue URLs. Bean initialization runs before listener lifecycle start.
 */
@Component
class FanOutSubscription(private val sns: SnsTemplate, private val sqsClient: SqsClient) : InitializingBean {
    override fun afterPropertiesSet() {
        runBlocking {
            initializeFanOut(sns, sqsClient, topic = TOPIC_NAME, queue = QUEUE_NAME)
        }
    }

    companion object {
        const val TOPIC_NAME = "fanout-notifications"
        const val QUEUE_NAME = "fanout-notifications"
    }
}
