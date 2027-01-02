package com.estudo.orderservice.config;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ProductCircuitBreakerConfig {
    private static final Logger log = LoggerFactory.getLogger(ProductCircuitBreakerConfig.class);

    @Bean
    public CircuitBreaker productCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(4)
                .minimumNumberOfCalls(4)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(20))
                .permittedNumberOfCallsInHalfOpenState(2)
                .automaticTransitionFromOpenToHalfOpenEnabled(false)
                .ignoreException(exception -> exception instanceof FeignException ex
                        && ex.status() >= 400 && ex.status() < 500)
                .build();
        CircuitBreaker circuitBreaker = CircuitBreaker.of("productRead", config);
        circuitBreaker.getEventPublisher().onStateTransition(event -> log.warn(
                "Product circuit breaker transition={}", event.getStateTransition()));
        return circuitBreaker;
    }
}
