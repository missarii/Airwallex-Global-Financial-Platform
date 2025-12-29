# Changelog

All notable changes to the Airwallex BIAN Payment Microservice.
The format follows [Keep a Changelog](https://keepachangelog.com/) and the
project adheres to [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- Initial payment instruction API (`POST /api/v2/payments`).
- Payment order aggregate with a full lifecycle state machine.
- Saga orchestrator with compensation steps.
- Transactional outbox with Kafka relay.
- Flyway migrations for payment orders, reservations, ledger, outbox and DLQ.
- Rail routing engine with internal, local and SWIFT adapters.
- Double-entry ledger entries for every financial movement.

### Changed
- Money arithmetic normalises to ISO 4217 fraction digits with half-even rounding.
- Kafka producer uses idempotent writes with `acks=all`.
- Outbox relay uses `FOR UPDATE SKIP LOCKED` so multiple instances can relay safely.
- Prometheus metrics for payment, saga and outbox activity.
- Actuator health contributors for rails and outbox backlog.
- Correlation id propagation from HTTP through the saga executor.
- OpenAPI 3 contract published at `/swagger-ui.html`.

## [2.0.0] - 2025-12-29

First release of the BIAN-aligned real-time payment engine, covering payment
instruction, execution, FX, wallet reservation, settlement and compliance
service domains.
