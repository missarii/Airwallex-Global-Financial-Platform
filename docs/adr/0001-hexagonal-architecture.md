# ADR-0001: Hexagonal architecture for the payment core

## Status
Accepted — November 2025

## Context
The payment engine integrates with many external systems (rails, FX pricing,
compliance providers, wallets). We need to keep business invariants stable
while those integrations evolve independently.

## Decision
Structure the service as ports and adapters: the domain layer owns the
aggregates (`PaymentOrder`, `Money`, `FxQuote`) and the application layer
owns orchestration. All infrastructure concerns sit behind outbound ports.

## Consequences
- Domain logic is unit-testable without Spring or a database.
- Rail providers can be added by implementing `PaymentRailPort` only.
- Mapping between domain and persistence models is explicit.
