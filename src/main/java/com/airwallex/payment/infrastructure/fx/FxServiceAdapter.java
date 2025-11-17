package com.airwallex.payment.infrastructure.fx;

import com.airwallex.payment.application.port.outbound.FxServicePort;
import com.airwallex.payment.domain.model.FxQuote;
import com.airwallex.payment.domain.model.Money;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FX Service adapter implementation.
 *
 * <p>In production this would call Airwallex's internal FX pricing engine
 * which aggregates liquidity from multiple providers. For this implementation
 * we simulate realistic mid-market rates and apply a configurable margin.
 *
 * <p>Stores locked quotes in-memory (production: Redis with TTL for rate lock storage).
 *
 * <p>BIAN alignment: Currency Exchange Service Domain.
 */
@Component
public class FxServiceAdapter implements FxServicePort {

    private static final Logger log = LoggerFactory.getLogger(FxServiceAdapter.class);

    /** FX margin applied on top of interbank rate (0.5% = 0.005). */
    private static final BigDecimal FX_MARGIN = new BigDecimal("0.005");

    /** Rate lock TTL — 30 seconds. */
    private static final long RATE_LOCK_TTL_SECONDS = 30;

    /** Simulated mid-market rates (vs USD). In production: fetched from liquidity providers. */
    private static final Map<String, BigDecimal> MID_MARKET_VS_USD = Map.ofEntries(
            Map.entry("USD", BigDecimal.ONE),
            Map.entry("AUD", new BigDecimal("1.5234")),
            Map.entry("EUR", new BigDecimal("0.9102")),
            Map.entry("GBP", new BigDecimal("0.7843")),
            Map.entry("SGD", new BigDecimal("1.3412")),
            Map.entry("HKD", new BigDecimal("7.8201")),
            Map.entry("JPY", new BigDecimal("154.32")),
            Map.entry("CNY", new BigDecimal("7.2401")),
            Map.entry("INR", new BigDecimal("83.45")),
            Map.entry("CAD", new BigDecimal("1.3632")),
            Map.entry("NZD", new BigDecimal("1.6301"))
    );

    /** In-memory quote store (production: Redis with TTL). */
    private final Map<UUID, FxQuote> quoteStore = new ConcurrentHashMap<>();

    /** Execution tracking (quote executions). */
    private final Map<UUID, Money> executedConversions = new ConcurrentHashMap<>();

    @Override
    @CircuitBreaker(name = "fxService", fallbackMethod = "getQuoteFallback")
    public FxQuote getQuote(Money sourceAmount, String targetCurrency) {
        log.info("FX quote requested: {} → {}", sourceAmount, targetCurrency);

        BigDecimal interbankRate = calculateInterbankRate(
                sourceAmount.currencyCode(), targetCurrency);
        BigDecimal clientRate   = applyMargin(interbankRate, sourceAmount.currencyCode(), targetCurrency);
        Money targetAmount      = sourceAmount.convert(targetCurrency, clientRate);

        FxQuote quote = new FxQuote(
                UUID.randomUUID(),
                sourceAmount.currencyCode(),
                targetCurrency,
                interbankRate,
                clientRate,
                FX_MARGIN,
                sourceAmount,
                targetAmount,
                Instant.now().plus(RATE_LOCK_TTL_SECONDS, ChronoUnit.SECONDS),
                null   // not locked yet
        );

        quoteStore.put(quote.quoteId(), quote);
        log.info("FX quote created quoteId={} rate={} {} → {}",
                quote.quoteId(), clientRate, sourceAmount, targetAmount);
        return quote;
    }

    @Override
    public FxQuote lockQuote(UUID quoteId) {
        FxQuote existing = quoteStore.get(quoteId);
        if (existing == null) {
            throw new IllegalArgumentException("FX quote not found: " + quoteId);
        }
        FxQuote locked = existing.lock();
        quoteStore.put(quoteId, locked);
        log.info("FX rate locked quoteId={} expires={}", quoteId, locked.expiresAt());
        return locked;
    }

    @Override
    public Money executeConversion(UUID quoteId) {
        FxQuote quote = quoteStore.get(quoteId);
        if (quote == null) {
            throw new IllegalArgumentException("FX quote not found for execution: " + quoteId);
        }
        if (!quote.isValid()) {
            throw new IllegalStateException("FX quote is not valid (expired or unlocked): " + quoteId);
        }
        executedConversions.put(quoteId, quote.targetAmount());
        quoteStore.remove(quoteId); // consumed
        log.info("FX conversion executed quoteId={} result={}", quoteId, quote.targetAmount());
        return quote.targetAmount();
    }

    @Override
    public void cancelQuote(UUID quoteId) {
        quoteStore.remove(quoteId);
        log.info("FX quote cancelled quoteId={}", quoteId);
    }

    @Override
    public Optional<FxQuote> findQuote(UUID quoteId) {
        return Optional.ofNullable(quoteStore.get(quoteId));
    }

    /** Circuit breaker fallback. */
    public FxQuote getQuoteFallback(Money sourceAmount, String targetCurrency, Exception ex) {
        log.error("FX service circuit open — cannot get quote {} → {}",
                sourceAmount, targetCurrency, ex);
        throw new RuntimeException("FX service temporarily unavailable", ex);
    }

    // ─── Rate calculation helpers ──────────────────────────────────────────────

    /**
     * Calculates the interbank cross rate between two currencies via USD triangulation.
     */
    private BigDecimal calculateInterbankRate(String source, String target) {
        BigDecimal sourceVsUsd = MID_MARKET_VS_USD.getOrDefault(source, BigDecimal.ONE);
        BigDecimal targetVsUsd = MID_MARKET_VS_USD.getOrDefault(target, BigDecimal.ONE);
        // rate = (1 / sourceVsUsd) * targetVsUsd = targetVsUsd / sourceVsUsd
        return targetVsUsd.divide(sourceVsUsd, 10, RoundingMode.HALF_EVEN);
    }

    /**
     * Applies the Airwallex FX margin to the interbank rate.
     * For source→target: client pays slightly worse than interbank.
     */
    private BigDecimal applyMargin(BigDecimal interbankRate, String source, String target) {
        // Client rate = interbank * (1 - margin) — client gets slightly less target currency
        return interbankRate.multiply(BigDecimal.ONE.subtract(FX_MARGIN))
                            .setScale(10, RoundingMode.HALF_EVEN);
    }
}
