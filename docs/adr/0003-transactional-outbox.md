# ADR-0003: Transactional outbox for event publication

## Status
Accepted — November 2025

## Context
Publishing to Kafka and committing to PostgreSQL in the same unit of work
creates a dual-write problem: either the event or the state change can be lost.

## Decision
Persist domain events into `outbox_events` inside the business transaction and
relay them to Kafka asynchronously with `OutboxRelayService` using
`FOR UPDATE SKIP LOCKED`.

## Consequences
- Delivery is at-least-once; consumers must tolerate duplicates.
- Relay lag is a first-class metric (`outbox.relay.count`).
- Poisoned events are quarantined in `outbox_dead_letters`.
