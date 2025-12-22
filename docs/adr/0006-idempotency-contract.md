# ADR-0006: Idempotency via client-supplied keys

## Status
Accepted — November 2025

## Context
Clients retry on timeouts; without idempotency a retry would double-pay.

## Decision
Require the `X-Idempotency-Key` header on payment initiation. Store the key
uniquely on `payment_orders` with the request hash, and replay the stored
response when the same key and payload are seen again.

## Consequences
- A different payload with the same key returns HTTP 409.
- The lookup takes a pessimistic lock to prevent duplicate creation.
