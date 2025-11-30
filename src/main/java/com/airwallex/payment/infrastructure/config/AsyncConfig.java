package com.airwallex.payment.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Asynchronous execution configuration.
 *
 * <p>Defines the {@code sagaExecutor} referenced by
 * {@code PaymentApplicationService#triggerSagaAsync(UUID)} so the payment API
 * can return {@code 202 Accepted} before orchestration starts.
 */
@Configuration
public class AsyncConfig {

    /**
     * Executor dedicated to Saga orchestration. A bounded queue with a
     * CallerRunsPolicy gives back-pressure instead of silently dropping
     * payment orchestration tasks.
     */
    @Bean(name = "sagaExecutor")
    public Executor sagaExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(8);
        executor.setMaxPoolSize(32);
        executor.setQueueCapacity(500);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("saga-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    // -- additional executor configuration is appended here --
}
