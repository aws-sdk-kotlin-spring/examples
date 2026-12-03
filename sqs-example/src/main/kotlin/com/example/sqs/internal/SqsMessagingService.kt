package com.example.sqs.internal

import com.example.sqs.MessagingService
import com.example.sqs.MessagingServiceException
import io.github.awskotlin.sqs.ConversionErrorPolicy
import io.github.awskotlin.sqs.SqsClientException
import io.github.awskotlin.sqs.SqsTemplate
import jakarta.annotation.PostConstruct
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import kotlin.time.Duration.Companion.seconds

@Service
class SqsMessagingService(private val template: SqsTemplate) : MessagingService {
    companion object {
        private val log = LoggerFactory.getLogger(SqsMessagingService::class.java)
        const val DEFAULT_SQS_QUEUE_NAME = "default"
    }

    @PostConstruct
    fun init() = runBlocking {
        log.debug("initializing SqsMessagingService...")
        val queueNameVal = createQueue(DEFAULT_SQS_QUEUE_NAME)
        log.debug("created queue: $queueNameVal")
    }

    override suspend fun createQueue(queueNameVal: String): String {
        return getQueue(queueNameVal) ?: run {
            log.debug("queue $queueNameVal does not exist, create one")
            val createQueueResult =
                try {
                    template.queue(queueNameVal).create()
                } catch (e: Exception) {
                    throw MessagingServiceException(e.message ?: "Failed to create queue: $queueNameVal")
                }
            log.debug("created queue url ${createQueueResult.queueUrl}")
            return createQueueResult.queueUrl
        }
    }

    override suspend fun getQueue(queueNameVal: String): String? {
        log.debug("get queue by name: $queueNameVal")
        return try {
            template.queue(queueNameVal).url()
        } catch (e: SqsClientException) {
            if (e.code == SqsClientException.Code.NOT_FOUND) null else throw e
        }
    }

    override suspend fun send(queueNameVal: String, message: Any) {
        val sendResult =
            try {
                template.queue(queueNameVal).send(message, 1.seconds)
            } catch (e: Exception) {
                throw MessagingServiceException(e.message ?: "Failed to send message")
            }
        log.debug("message ${sendResult.messageId} is sent out")
    }

    // Conversion failures are skipped (and left in the queue) rather than failing the
    // whole batch, so one bad body cannot poison a poll.
    override suspend fun <T : Any> receive(queueNameVal: String, clazz: Class<out T>): List<T> {
        @Suppress("UNCHECKED_CAST")
        return template.queue(queueNameVal)
            .receive(clazz as Class<T>)
            .onConversionError(ConversionErrorPolicy.SKIP)
            .list()
            .map { message ->
                log.debug("received message: ${message.payload}")
                message.payload
            }
    }
}
