# ADR-0002: Orchestrated Saga for payment execution

## Status
Accepted — November 2025

## Context
A payment touches the wallet, FX, compliance and rail services. Distributed
transactions (XA) are not supported by all participants and would not scale.

## Decision
Use an orchestrator-based Saga implemented in `PaymentSagaOrchestrator` with
explicit compensation steps for every forward step.

## Consequences
- Failures are compensated in reverse order; settlement is never compensated.
- The saga state is observable through domain events and the audit trail.
- Retries must be idempotent at every step.
