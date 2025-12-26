# Architecture & Design Document (BIAN Payment Microservice)

---

## 1. Architectural Philosophy

The **Airwallex BIAN Payment Microservice** is designed around **Hexagonal Architecture (Ports and Adapters)** combined with **Domain-Driven Design (DDD)** principles.

### Key Architectural Pillars:
1. **Domain Isolation**: Core business invariants (state transitions, money operations, FX validation) reside purely inside `com.airwallex.payment.domain` with zero external framework dependencies.
2. **Hexagonal Boundaries**: Inbound ports (`InitiatePaymentUseCase`, `PaymentQueryUseCase`) isolate application logic from transport protocols (REST/gRPC/Kafka Consumers). Outbound ports (`PaymentRailPort`, `FxServicePort`, `ComplianceServicePort`, `LedgerServicePort`) decouple business orchestration from infrastructure implementations.
3. **Eventual Consistency via Saga Pattern**: Multi-step payment processing across distributed boundaries is orchestrated asynchronously using an Orchestrator-based Saga pattern with strict compensation capabilities.
4. **Guaranteed Event Delivery**: Domain events generated within database transactions are persisted to an `outbox_events` table in the same transaction, eliminating dual-write risks.

---

## 2. BIAN Banking Domain Mapping

The system strictly aligns with BIAN v10.0 Service Domain definitions:

```
+-----------------------------------------------------------------------+
|                    BIAN Service Domain Boundaries                      |
+-----------------------------------------------------------------------+
| 1. Payment Instruction Service Domain                                 |
|    - Accepts client instruction, evaluates schema & idempotency.      |
|                                                                       |
| 2. Payment Order Service Domain                                       |
|    - Core Aggregate Root (PaymentOrder) enforcing lifecycle rules.    |
|                                                                       |
| 3. Payment Execution Service Domain                                   |
|    - Saga Orchestration, Rail Routing Engine (Internal -> Local -> SWIFT).|
|                                                                       |
| 4. Currency Exchange Service Domain                                  |
|    - Interbank FX rate lookup, rate locking & margin application.     |
|                                                                       |
| 5. Current Account / Wallet Service Domain                            |
|    - Balance reservation (Authorization Hold) and Double-Entry Ledger.|
|                                                                       |
| 6. Settlement Service Domain                                          |
|    - Asynchronous Outbox publishing to Kafka event streams.           |
+-----------------------------------------------------------------------+
```

---

## 3. Distributed Saga Orchestration & Resilience

### Saga Sequence Diagram

```
Client         Controller      SagaOrchestrator     Ledger / Rail / FX        Outbox / DB
  │                │                  │                     │                      │
  │── POST /pay ──►│                  │                     │                      │
  │                │── initiate() ───►│                     │                      │
  │                │                  │── persist INITIATED ──────────────────────►│
  │◄── 202 Accept ─│                  │                     │                      │
  │                │                  │                     │                      │
  │                │                  │── 1. Validate ─────►│                      │
  │                │                  │   (Compliance Check)│                      │
  │                │                  │── 2. Authorise ────►│                      │
  │                │                  │   (Reserve Balance &│ FX Quote)            │
  │                │                  │── 3. Execute ──────►│                      │
  │                │                  │   (Dispatch Rail)   │                      │
  │                │                  │                     │                      │
  │                │                  │── 4. Complete ────────────────────────────►│
  │                │                  │   (Update SETTLED & Outbox Event)          │
```

### Circuit Breakers & Fault Tolerance

All external rail adapters and remote HTTP integrations are wrapped with **Resilience4j Circuit Breakers**:
- `LocalRailAdapter` & `SwiftRailAdapter` implement sliding-window circuit breakers to prevent cascading outages during clearing network delays.
- `FxServiceAdapter` uses retry mechanics with exponential backoff for rate quote retrieval.
- `ComplianceServiceAdapter` fails closed on critical compliance timeouts while logging failure audits.

---

## 4. Data Consistency & Concurrency Control

- **Optimistic Concurrency**: The `PaymentOrder` aggregate utilizes an `@Version` integer field mapped to PostgreSQL JPA entities. Any concurrent modification triggers an `OptimisticLockingFailureException`.
- **Database Idempotency Locking**: Idempotency lookups invoke `findByIdempotencyKeyForUpdate` using `SELECT ... FOR UPDATE` locks to prevent race conditions during duplicate API submissions.

---

## 5. Deployment Topology

```
        ┌──────────────┐      ┌─────────────────────┐
Client ─►│  API Gateway │─────►│ payment-service x N │
        └──────────────┘      └───────┬─────────────┘
                                      │
              ┌───────────────────────┼───────────────────────┐
              │                       │                       │
        ┌─────▼─────┐         ┌───────▼──────┐        ┌───────▼──────┐
        │ PostgreSQL│         │    Kafka     │        │    Redis     │
        │ primary+  │         │  3 brokers   │        │ cache / rate │
        │ read rep. │         └──────────────┘        └──────────────┘
        └───────────┘
```

Instances are stateless apart from the saga executor queue; the outbox relay is
safe to run on every instance thanks to `FOR UPDATE SKIP LOCKED`.

---

## 6. Failure Modes & Compensation Matrix

| Failing step | Compensation | Payment outcome |
| :--- | :--- | :--- |
| Validate (sanctions / AML) | mark FAILED, publish `PAYMENT_FAILED` | `FAILED` |
| Authorise (reserve funds) | release reservation, cancel FX quote | `FAILED` |
| Execute (rail submission) | release reservation, recall if supported | `FAILED` |
| Settle (ledger finalisation) | no compensation — alert and reconcile | `FAILED` + manual review |

Settlement failures are the only irreversible case, which is why the settle step
is heavily idempotent and monitored.
