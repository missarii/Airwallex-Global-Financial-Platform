package com.airwallex.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Airwallex BIAN-Aligned Real-Time Payment Microservice.
 *
 * <p>Entry point for the payment engine that powers:
 * <ul>
 *   <li>Instant internal wallet-to-wallet transfers</li>
 *   <li>Multi-currency payouts (local rails + SWIFT)</li>
 *   <li>Programmatic FX conversion with rate locking</li>
 *   <li>Bulk / batch disbursements</li>
 *   <li>Embedded finance / Platform API use cases</li>
 * </ul>
 *
 * <p>Architecture follows BIAN Service Domain principles with:
 * <ul>
 *   <li>Saga orchestration for distributed consistency</li>
 *   <li>Transactional Outbox for reliable event publishing</li>
 *   <li>Optimistic locking for strong ledger consistency</li>
 *   <li>Full audit trail and immutable event history</li>
 * </ul>
 *
 * @author J Missari – Technical Project Lead, Onsolve
 * @version 2.0
 * @since 2025-11
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableAsync
@EnableScheduling
@ConfigurationPropertiesScan("com.airwallex.payment")
public class AirwallexPaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(AirwallexPaymentApplication.class, args);
    }
}
