package com.example.snssqsfanout

import aws.sdk.kotlin.services.sqs.SqsClient
import aws.sdk.kotlin.services.sqs.getQueueUrl
import aws.sdk.kotlin.services.sqs.receiveMessage
import com.example.snssqsfanout.internal.AwsFanOutNotificationService
import io.github.awskotlin.core.autoconfigure.AwsKotlinAutoConfiguration
import io.github.awskotlin.sns.NotificationMessageConverter
import io.github.awskotlin.sns.NotificationType
import io.github.awskotlin.sns.SnsNotification
import io.github.awskotlin.sns.SnsTemplate
import io.github.awskotlin.sns.autoconfigure.NotificationMessageConverterAutoConfiguration
import io.github.awskotlin.sns.autoconfigure.SnsAutoConfiguration
import io.github.awskotlin.sns.initializeFanOut
import io.github.awskotlin.sqs.MessageConverter
import io.github.awskotlin.sqs.autoconfigure.SqsAutoConfiguration
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.localstack.LocalStackContainer
import org.testcontainers.utility.DockerImageName
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

@SpringBootTest(classes = [FanOutNotificationServiceTest.TestConfig::class])
@Testcontainers
@EnabledIfEnvironmentVariable(named = "LOCALSTACK_AUTH_TOKEN", matches = ".+")
class FanOutNotificationServiceTest @Autowired constructor(
    val notificationService: FanOutNotificationService,
    val snsTemplate: SnsTemplate,
    val sqsClient: SqsClient,
    val messageConverter: MessageConverter,
) {
    companion object {
        @JvmField
        @Container
        val localstack: LocalStackContainer =
            LocalStackContainer(DockerImageName.parse("localstack/localstack:4"))
                .withServices("sns", "sqs")
                .apply {
                    System.getenv("LOCALSTACK_AUTH_TOKEN")?.takeIf { it.isNotBlank() }
                        ?.let { withEnv("LOCALSTACK_AUTH_TOKEN", it) }
                }

        @JvmStatic
        @DynamicPropertySource
        fun localstackProperties(registry: DynamicPropertyRegistry) {
            registry.add("awskotlin.endpoint") { localstack.endpoint.toString() }
        }
    }

    @Configuration
    @Import(AwsFanOutNotificationService::class)
    @ImportAutoConfiguration(
        AwsKotlinAutoConfiguration::class,
        SnsAutoConfiguration::class,
        SqsAutoConfiguration::class,
        NotificationMessageConverterAutoConfiguration::class,
    )
    internal class TestConfig

    @Test
    suspend fun `initializeFanOut delivers the SNS envelope to the subscribed queue`() {
        val fanOut = newFanOut()

        notificationService.publish(fanOut.topicArn, "Hello, SNS!", subject = "greeting")

        val notification = parseNotification(receiveBody(fanOut.queueUrl))
        notification.type shouldBe NotificationType.Notification
        notification.message shouldBe "Hello, SNS!"
        notification.topicArn shouldBe fanOut.topicArn
        notification.subject shouldBe "greeting"
    }

    @Test
    suspend fun `raw message delivery bypasses the envelope`() {
        val fanOut = newFanOut(rawMessageDelivery = true)

        notificationService.publish(fanOut.topicArn, "raw-body")

        receiveBody(fanOut.queueUrl) shouldBe "raw-body"
    }

    private suspend fun newFanOut(rawMessageDelivery: Boolean = false): FanOut {
        val suffix = UUID.randomUUID().toString().substring(0, 8)
        val name = "example-fanout-$suffix"
        initializeFanOut(
            snsTemplate,
            sqsClient,
            topic = name,
            queue = name,
            rawMessageDelivery = rawMessageDelivery
        )
        val topicArn = snsTemplate.createTopic(name)
        val queueUrl = sqsClient.getQueueUrl { queueName = name }.queueUrl.shouldNotBeNull()
        return FanOut(topicArn, queueUrl)
    }

    private fun parseNotification(body: String): SnsNotification {
        val parser = messageConverter as? NotificationMessageConverter
            ?: NotificationMessageConverter(messageConverter)
        return parser.fromBody(body, SnsNotification::class.java)
    }

    /** Fan-out delivery is asynchronous, so long-poll until a message arrives. */
    private suspend fun receiveBody(queueUrl: String): String {
        var body: String? = null
        eventually(60.seconds) {
            val message = sqsClient.receiveMessage {
                this.queueUrl = queueUrl
                waitTimeSeconds = 5
                maxNumberOfMessages = 1
            }.messages?.firstOrNull()
            body = message?.body
            body.shouldNotBeNull()
        }
        return requireNotNull(body) { "body should not be null after eventually block" }
    }

    private data class FanOut(val topicArn: String, val queueUrl: String)
}
