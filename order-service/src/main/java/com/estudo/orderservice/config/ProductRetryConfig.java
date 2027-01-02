package com.estudo.orderservice.config;

import feign.FeignException;
import feign.RetryableException;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProductRetryConfig {
    private static final Logger log = LoggerFactory.getLogger(ProductRetryConfig.class);

    @Bean
    public Retry productReadRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)
                .intervalFunction(IntervalFunction.ofExponentialBackoff(300L, 2.0))
                .retryOnException(ProductRetryConfig::isRetryable)
                .build();
        Retry retry = Retry.of("productRead", config);
        retry.getEventPublisher().onRetry(event -> log.warn(
                "Product lookup retry={}, cause={}", event.getNumberOfRetryAttempts(),
                event.getLastThrowable().getClass().getSimpleName()));
        return retry;
    }

    private static boolean isRetryable(Throwable exception) {
        if (exception instanceof RetryableException ex && ex.status() < 0) {
            return true;
        }
        if (exception instanceof FeignException ex) {
            return ex.status() == 502 || ex.status() == 503 || ex.status() == 504;
        }
        return false;
    }
}
