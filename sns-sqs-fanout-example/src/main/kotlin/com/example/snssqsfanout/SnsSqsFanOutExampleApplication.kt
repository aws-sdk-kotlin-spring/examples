package com.example.snssqsfanout

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class SnsSqsFanOutExampleApplication

fun main(args: Array<String>) {
    runApplication<SnsSqsFanOutExampleApplication>(*args)
}
