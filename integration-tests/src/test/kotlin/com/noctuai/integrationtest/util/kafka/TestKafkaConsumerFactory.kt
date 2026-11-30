package com.noctuai.integrationtest.util.kafka

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonTypeRef
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.integrationtest.setup.TestSetup
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.standalone.service.config.KAFKA_OBJECT_MAPPER
import com.noctuai.standalone.service.event.kafka.model.KafkaAlarmingEventDTO
import org.apache.kafka.clients.consumer.Consumer
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.core.ConsumerFactory
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.stereotype.Component
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

@Component
class TestKafkaConsumerFactory(
    originalConsumerFactory: ConsumerFactory<String, Any>,
    @Qualifier(KAFKA_OBJECT_MAPPER) val objectMapper: ObjectMapper,
    private val kafkaProducerTopics: KafkaProducerTopics
) : TestSetup {
    private val consumers = mutableListOf<TestKafkaConsumer>()
    private val testKafkaProperties =
        originalConsumerFactory.configurationProperties + (ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest")
    private val testKafkaFactory = DefaultKafkaConsumerFactory<String, String>(testKafkaProperties)

    override fun afterEach() {
        consumers.forEach { it.clear() }
    }

    fun <T : Any> createVPAConsumer(subscribedTopic: String, payloadTypeRef: TypeReference<KafkaPayload<T>>) =
        VPAKafkaConsumer(
            originalConsumer = testKafkaFactory.createConsumer(UUID.randomUUID().toString(), ""),
            subscribedTopic = subscribedTopic,
            typeRef = payloadTypeRef,
            objectMapper = objectMapper
        ).also { consumers += it }

    fun <T : KafkaAlarmingEventDTO> createAlarmingEventConsumer(payloadTypeRef: TypeReference<T>) = KafkaConsumer(
        originalConsumer = testKafkaFactory.createConsumer(UUID.randomUUID().toString(), ""),
        subscribedTopic = kafkaProducerTopics.alarmingEvent,
        typeRef = payloadTypeRef,
        objectMapper = objectMapper
    ).also { consumers += it }
}

inline fun <reified T : Any> TestKafkaConsumerFactory.createVPAConsumer(subscribedTopic: String) =
    createVPAConsumer(subscribedTopic, jacksonTypeRef<KafkaPayload<T>>())

inline fun <reified T : KafkaAlarmingEventDTO> TestKafkaConsumerFactory.createAlarmingEventConsumer() =
    createAlarmingEventConsumer(jacksonTypeRef<T>())

interface TestKafkaConsumer {
    fun clear()
}

class VPAKafkaConsumer<T : Any>(
    private val originalConsumer: Consumer<String, String>,
    private val typeRef: TypeReference<KafkaPayload<T>>,
    private val objectMapper: ObjectMapper,
    subscribedTopic: String
) : TestKafkaConsumer {

    init {
        originalConsumer.subscribe(listOf(subscribedTopic))
    }

    private val records = mutableListOf<T>()

    fun getUpdatedRecords(pollDuration: Duration = 2.seconds): List<T> {
        originalConsumer.poll(pollDuration.toJavaDuration())
            .map { objectMapper.readValue(it.value(), typeRef).message.payload }
            .also { newRecords -> records += newRecords }
        return records.toList()
    }

    override fun clear() {
        records.clear()
    }
}

class KafkaConsumer<T : Any>(
    private val originalConsumer: Consumer<String, String>,
    private val typeRef: TypeReference<T>,
    private val objectMapper: ObjectMapper,
    subscribedTopic: String
) : TestKafkaConsumer {

    init {
        originalConsumer.subscribe(listOf(subscribedTopic))
    }

    private val records = mutableListOf<T>()

    fun getUpdatedRecords(pollDuration: Duration = 2.seconds): List<T> {
        originalConsumer.poll(pollDuration.toJavaDuration())
            .map { objectMapper.readValue(it.value(), typeRef) }
            .also { newRecords -> records += newRecords }
        return records.toList()
    }

    override fun clear() {
        records.clear()
    }
}
