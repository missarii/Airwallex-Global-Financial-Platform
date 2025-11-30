package com.airwallex.payment.infrastructure.config;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.TaskDecorator;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.Map;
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
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("saga-");
        executor.setTaskDecorator(mdcTaskDecorator());
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    /**
     * Copies the MDC (correlation id) from the submitting thread onto the
     * worker thread so Saga log lines stay traceable end-to-end.
     */
    @Bean
    public TaskDecorator mdcTaskDecorator() {
        return runnable -> {
            Map<String, String> submitted = MDC.getCopyOfContextMap();
            return () -> {
                Map<String, String> previous = MDC.getCopyOfContextMap();
                if (submitted != null) {
                    MDC.setContextMap(submitted);
                }
                try {
                    runnable.run();
                } finally {
                    if (previous == null) {
                        MDC.clear();
                    } else {
                        MDC.setContextMap(previous);
                    }
                }
            };
        };
    }

    /** Saga worker pool sizing — tuned per environment. */
    @Value("${airwallex.saga.core-pool-size:8}")
    private int corePoolSize;

    @Value("${airwallex.saga.max-pool-size:32}")
    private int maxPoolSize;

    @Value("${airwallex.saga.queue-capacity:500}")
    private int queueCapacity;


}
