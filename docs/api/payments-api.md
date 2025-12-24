# Payments API — v2

Base path: `/api/v2/payments`

## POST /api/v2/payments
Initiates a payment instruction and returns `202 Accepted` immediately; the
saga continues asynchronously.

| Header | Required | Notes |
| :--- | :--- | :--- |
| `X-Idempotency-Key` | yes | unique per request; replays return the original payment |
| `X-Customer-Id` | yes | authenticated customer scope |
| `X-Correlation-Id` | no | echoed back and used in logs |

```json
{
  "clientReference": "INV-2025-0042",
  "paymentType": "LOCAL_RAIL",
  "sourceWalletId": "W-SOURCE-100",
  "destinationAccountToken": "acct_tok_9f2",
  "destinationBankCode": "BANKAU2S",
  "destinationCountry": "AU",
  "beneficiaryName": "ACME Pty Ltd",
  "amount": 1500.00,
  "currency": "AUD",
  "purposeCode": "10001",
  "description": "Supplier settlement"
}
```

## GET /api/v2/payments/{paymentId}
Returns the current status, amounts, selected rail and rail reference.

## GET /api/v2/payments/by-idempotency/{idempotencyKey}
Returns the original payment for a client retry — useful for recovering a
response that was lost in transit.

## Status values
`INITIATED` → `VALIDATING` → `VALIDATED` → `AUTHORISING` → `AUTHORISED` →
`EXECUTING` → `SENT` → `SETTLING` → `SETTLED`, with `FAILED`, `CANCELLED`,
`REVERSED` and `EXPIRED` as terminal outcomes.
