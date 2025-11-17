package com.airwallex.payment.domain.exception;

import com.airwallex.payment.domain.model.Money;

/**
 * Thrown when a wallet has insufficient available balance for a payment reservation.
 */
public class InsufficientFundsException extends RuntimeException {

    private final String walletId;
    private final Money  requested;
    private final Money  available;

    public InsufficientFundsException(String walletId, Money requested, Money available) {
        super(String.format(
                "Insufficient funds in wallet %s: requested %s but only %s available",
                walletId, requested, available));
        this.walletId  = walletId;
        this.requested = requested;
        this.available = available;
    }

    public String getWalletId()  { return walletId; }
    public Money  getRequested() { return requested; }
    public Money  getAvailable() { return available; }
}
