package com.noctuai.persistence.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.auditing.DateTimeProvider
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional.of

@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
class AuditorConfig {

    @Bean
    fun auditingDateTimeProvider() = DateTimeProvider { of(OffsetDateTime.now(ZoneOffset.UTC)) }
}
