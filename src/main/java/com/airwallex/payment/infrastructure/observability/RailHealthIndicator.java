package com.airwallex.payment.infrastructure.observability;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Reports the payment rails registered in this instance so the platform
 * dashboard can detect a misconfigured or missing adapter.
 */
@Component("paymentRails")
public class RailHealthIndicator implements HealthIndicator {

    private final List<PaymentRailPort> railAdapters;

    public RailHealthIndicator(List<PaymentRailPort> railAdapters) {
        this.railAdapters = railAdapters;
    }

    @Override
    public Health health() {
        List<String> rails = railAdapters.stream().map(PaymentRailPort::railId).toList();
        if (rails.isEmpty()) {
            return Health.down().withDetail("reason", "no rail adapters registered").build();
        }
        return Health.up()
                .withDetail("railCount", rails.size())
                .withDetail("internalRailAvailable", rails.contains("INTERNAL"))
                .withDetail("swiftRailAvailable", rails.contains("SWIFT"))
                .withDetail("rails", rails)
                .build();
    }
}
