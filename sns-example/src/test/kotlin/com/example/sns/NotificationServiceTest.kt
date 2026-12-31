package com.example.sns

import com.example.sns.internal.AwsNotificationService
import io.github.awskotlin.core.autoconfigure.AwsKotlinAutoConfiguration
import io.github.awskotlin.sns.autoconfigure.SnsAutoConfiguration
import io.kotest.matchers.nulls.shouldNotBeNull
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

@SpringBootTest(classes = [NotificationServiceTest.TestConfig::class])
@Testcontainers
@EnabledIfEnvironmentVariable(named = "LOCALSTACK_AUTH_TOKEN", matches = ".+")
class NotificationServiceTest @Autowired constructor(val notificationService: NotificationService) {
    companion object {
        @JvmField
        @Container
        val localstack: LocalStackContainer =
            LocalStackContainer(DockerImageName.parse("localstack/localstack:4"))
                .withServices("sns")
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
    @Import(AwsNotificationService::class)
    @ImportAutoConfiguration(
        AwsKotlinAutoConfiguration::class,
        SnsAutoConfiguration::class,
    )
    internal class TestConfig

    @Test
    suspend fun `create topic and publish returns a message id`() {
        val topicArn = notificationService.createTopic("example-sns-${UUID.randomUUID().toString().substring(0, 8)}")

        notificationService.publish(topicArn, "Hello, SNS!", subject = "greeting").shouldNotBeNull()
    }
}
