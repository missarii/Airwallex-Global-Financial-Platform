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

## Errors
All failures use RFC 7807 `application/problem+json`:

| Status | Trigger |
| :--- | :--- |
| 400 | request validation failed |
| 403 | sanctions screening blocked the payment |
| 404 | payment not found for the customer |
| 409 | idempotency conflict or illegal state transition |
| 422 | insufficient funds or limit exceeded |
| 500 | unexpected error (never leaks internals) |

```json
{
  "type": "about:blank",
  "title": "Insufficient funds",
  "status": 422,
  "detail": "Insufficient funds in wallet W-100: requested USD 500.00 but only USD 120.00 available",
  "walletId": "W-100"
}
```

## Rate limits and retries
- 100 requests/second per customer, burst 200.
- Retry on `429`, `500`, `502`, `503` and `504` with exponential backoff and
  the same `X-Idempotency-Key`.
- Never generate a new idempotency key for the same logical payment.
