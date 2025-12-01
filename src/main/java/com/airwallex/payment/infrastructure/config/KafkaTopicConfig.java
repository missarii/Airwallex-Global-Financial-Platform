package com.airwallex.payment.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declares the Kafka topics owned by the payment service. Spring Kafka
 * creates missing topics on startup when a {@code KafkaAdmin} is present.
 */
@Configuration
public class KafkaTopicConfig {

    /** All payment lifecycle transitions (initiated → sent). */
    @Bean
    public NewTopic paymentLifecycleTopic() {
        return TopicBuilder.name("airwallex.payments.lifecycle")
                .partitions(6)
                .replicas(3)
                .build();
    }

    /** Emitted once a payment reaches the SETTLED terminal state. */
    @Bean
    public NewTopic paymentSettledTopic() {
        return TopicBuilder.name("airwallex.payments.settled")
                .partitions(6)
                .replicas(3)
                .build();
    }

    /** Emitted when a payment fails or is compensated by the Saga. */
    @Bean
    public NewTopic paymentFailedTopic() {
        return TopicBuilder.name("airwallex.payments.failed")
                .partitions(3)
                .replicas(3)
                .build();
    }

    /** Locked FX rate quotes — retained for dispute investigation. */
    @Bean
    public NewTopic fxRatesTopic() {
        return TopicBuilder.name("airwallex.fx.rates")
                .partitions(3)
                .replicas(3)
                .config("retention.ms", "1209600000")
                .build();
    }

    /** Rail settlement confirmations consumed by the final Saga step. */
    @Bean
    public NewTopic settlementConfirmationsTopic() {
        return TopicBuilder.name("airwallex.rails.settlement-confirmations")
                .partitions(6)
                .replicas(3)
                .build();
    }

    /** Dead-letter topic for confirmations that could not be applied. */
    @Bean
    public NewTopic settlementConfirmationsDlqTopic() {
        return TopicBuilder.name("airwallex.rails.settlement-confirmations.dlq")
                .partitions(3)
                .replicas(3)
                .build();
    }


}
