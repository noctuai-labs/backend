package com.noctuai.standalone.service.config

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.noctuai.loadbalancer.config.AnalyticsSettingsDTODeserializationModule
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.producer.ProducerConfig
import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory
import org.springframework.kafka.core.ConsumerFactory
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.core.DefaultKafkaProducerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.core.ProducerFactory
import org.springframework.kafka.support.converter.RecordMessageConverter
import org.springframework.kafka.support.converter.StringJsonMessageConverter
import org.springframework.kafka.support.serializer.JsonSerializer

const val KAFKA_OBJECT_MAPPER = "kafkaObjectMapper"

@Configuration
class KafkaConfiguration(
    private val kafkaProperties: KafkaProperties
) {

    @Bean
    @Qualifier(KAFKA_OBJECT_MAPPER)
    fun kafkaObjectMapper() = jacksonObjectMapper().apply {
        registerModules(JavaTimeModule(), AnalyticsSettingsDTODeserializationModule())
        enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
        disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }

    @Bean
    fun messageConverter(
        @Qualifier(KAFKA_OBJECT_MAPPER) objectMapper: ObjectMapper
    ): RecordMessageConverter = StringJsonMessageConverter(objectMapper)

    @Bean
    fun consumerFactory(): ConsumerFactory<String, Any> {
        val config = mapOf(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to kafkaProperties.bootstrapServers,
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG to StringDeserializer::class.java,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG to StringDeserializer::class.java,
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to kafkaProperties.consumer.autoOffsetReset.configValue,
            ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG to true,
            ConsumerConfig.GROUP_ID_CONFIG to kafkaProperties.consumer.groupId
        )
        return DefaultKafkaConsumerFactory(config)
    }

    @Bean
    fun kafkaListenerContainerFactory(
        messageConverter: RecordMessageConverter,
        consumerFactory: ConsumerFactory<String, Any>
    ): ConcurrentKafkaListenerContainerFactory<String, Any> {
        return ConcurrentKafkaListenerContainerFactory<String, Any>().apply {
            this.consumerFactory = consumerFactory
            this.setRecordMessageConverter(messageConverter)
        }
    }

    @Bean
    fun kafkaProducerFactory(@Qualifier(KAFKA_OBJECT_MAPPER) objectMapper: ObjectMapper): ProducerFactory<String, Any> {
        val config = mapOf(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG to kafkaProperties.bootstrapServers)
        return DefaultKafkaProducerFactory(config, StringSerializer(), JsonSerializer(objectMapper))
    }

    @Bean
    fun kafkaTemplate(
        producerFactory: ProducerFactory<String, Any>,
        messageConverter: RecordMessageConverter
    ): KafkaTemplate<String, Any> = KafkaTemplate(producerFactory).apply { this.messageConverter = messageConverter }
}
