package com.airwallex.payment.domain.model;

/**
 * Party involved in a payment — both payer (source) and payee (destination).
 *
 * <p>This value object holds the minimal identification needed for routing and
 * beneficiary validation. Sensitive identifiers (account numbers, PANs) are
 * tokenised before storage.
 *
 * <p>BIAN alignment: Party Reference / Account Reference BOM attributes in the
 * Payment Instruction Service Domain.
 *
 * @param partyId         internal Airwallex party/customer identifier
 * @param displayName     human-readable name (payer or beneficiary)
 * @param walletId        Airwallex wallet identifier (null for external parties)
 * @param accountToken    tokenised bank account reference (null for internal wallets)
 * @param bankCode        BIC/SWIFT code or local bank code (null for internal)
 * @param countryCode     ISO 3166-1 alpha-2 country code
 * @param accountType     type of account (e.g. CHECKING, SAVINGS, WALLET)
 */
public record PaymentParty(
        String partyId,
        String displayName,
        String walletId,
        String accountToken,
        String bankCode,
        String countryCode,
        AccountType accountType
) {

    public boolean isInternal() {
        return walletId != null && accountToken == null;
    }

    public enum AccountType {
        WALLET, CHECKING, SAVINGS, CARD
    }
}
