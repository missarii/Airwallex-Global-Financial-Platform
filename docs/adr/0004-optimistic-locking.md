# ADR-0004: Optimistic locking on the payment aggregate

## Status
Accepted — November 2025

## Context
Concurrent settlement confirmations and client cancellations can target the
same payment order.

## Decision
Use a JPA `@Version` column on `payment_orders` and pessimistic locks only for
the idempotency lookup and saga state transitions.

## Consequences
- Concurrent writers get an `OptimisticLockingFailureException` and retry.
- Hot rows are protected without holding database locks during rail calls.
