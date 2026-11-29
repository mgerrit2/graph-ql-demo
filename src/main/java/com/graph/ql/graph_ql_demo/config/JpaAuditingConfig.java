package com.graph.ql.graph_ql_demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;


/**
 * @EnableJpaAuditing(dateTimeProviderRef = "offsetDateTimeProvider"):
 * Turns on Spring Data JPA's auditing support and tells the auditing
 * subsystem to fetch timestamps from the bean named offsetDateTimeProvider
 * rather than using the default provider (which emits LocalDateTime and caused the conversion error with OffsetDateTime).
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "offsetDateTimeProvider")
public class JpaAuditingConfig {

    @Bean
    public DateTimeProvider offsetDateTimeProvider() {
        return () -> Optional.of(OffsetDateTime.now(ZoneOffset.UTC));
    }
}