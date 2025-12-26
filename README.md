# Airwallex BIAN-Aligned Real-Time Payment Microservice

**Backend Core Engine for Airwallex Global Financial Platform**  
*In Collaboration with Onsolve (Version 2.0.0)*

---

## 1. Executive Overview

This microservice provides a high-throughput, low-latency, real-time payment execution engine designed around **BIAN (Banking Industry Architecture Network)** standards. It acts as the core backend engine powering:

- **Instant Internal Wallet-to-Wallet Transfers** (sub-second settlement within the Airwallex network).
- **Multi-Currency Payouts** with intelligent rail routing (Local Instant Clearing like NPP/FPS/SEPA/RTP preferred over SWIFT).
- **Programmatic FX Conversion** with rate locking and margin application.
- **Transactional Outbox & Event Sourcing Backbone** for high-reliability event propagation.
- **Distributed Saga Orchestration** for atomic multi-step transactions with automatic compensation logic.

---

## 2. Technology Stack

- **JDK / Runtime**: Java 21 LTS
- **Framework**: Spring Boot 3.3.0 (Spring Framework 6)
- **Database / Persistence**: PostgreSQL 16+, Hibernate 6.x, Flyway Migration Engine
- **Messaging / Outbox**: Apache Kafka, Spring Kafka, Transactional Outbox Pattern
- **Resilience & Metrics**: Resilience4j 2.2.0 (Circuit Breakers, Retries), Micrometer Prometheus, OpenTelemetry
- **API Documentation**: Springdoc OpenAPI 3 (Swagger UI at `/swagger-ui.html`)
- **Build System**: Apache Maven 3.9+

---

## 3. Architecture & BIAN Mapping

```
                                  ┌─────────────────────────────┐
                                  │   REST / Webhook Inbound    │
                                  └──────────────┬──────────────┘
                                                 │
                                  ┌──────────────▼──────────────┐
                                  │ Payment Application Service │
                                  └──────────────┬──────────────┘
                                                 │
                                  ┌──────────────▼──────────────┐
                                  │   Saga Process Coordinator  │
                                  └──────┬──────────────┬───────┘
                                         │              │
                   ┌─────────────────────┴──┐        ┌──┴──────────────────────┐
                   │  Compliance & FX Ports │        │ Wallet / Ledger Domain  │
                   └────────────────────────┘        └─────────────────────────┘
                                         │              │
                                  ┌──────▼──────────────▼───────┐
                                  │    Payment Rail Adapters    │
                                  │ (Internal | Local | SWIFT) │
                                  └─────────────────────────────┘
```

### BIAN Service Domain Mapping

| BIAN Service Domain | Implementation Component | Role |
| :--- | :--- | :--- |
| **Payment Instruction** | `PaymentController`, `InitiatePaymentUseCase` | Validates API contracts, checks idempotency, captures intent. |
| **Payment Order** | `PaymentOrder` (Domain Aggregate Root) | Owns the payment lifecycle state machine & invariants. |
| **Payment Execution** | `PaymentSagaOrchestrator`, `PaymentRoutingService` | Manages distributed transaction steps and multi-rail selection. |
| **Currency Exchange** | `FxServiceAdapter`, `FxServicePort` | Queries interbank rates, locks quotes, applies FX margins. |
| **Current Account / Wallet** | `LedgerServicePort` | Handles real-time balance reservations and double-entry postings. |
| **Settlement** | `OutboxDomainEventPublisher`, `OutboxRelayService` | Publishes settlement confirmation events reliably via Kafka. |

---

## 4. Payment Lifecycle State Machine

```
              ┌───────────┐
              │ INITIATED │
              └─────┬─────┘
                    │
              ┌─────▼──────┐
              │ VALIDATING ├──────────► FAILED (Sanctions / Risk)
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │ VALIDATED  │
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │ AUTHORISING├──────────► FAILED (Insufficient Balance)
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │ AUTHORISED │
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │ EXECUTING  ├──────────► CANCELLED / REVERSED (Compensated)
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │    SENT    │
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │ SETTLING   │
              └─────┬──────┘
                    │
              ┌─────▼──────┐
              │  SETTLED   │
              └────────────┘
```

---

## 5. Getting Started & Verification

### Prerequisites
- JDK 21 installed and configured on system path.
- Maven 3.8+ installed.

### Build and Test
To build the project package and run unit tests:

```bash
mvn clean package
```

### Running Locally
To launch the microservice locally:

```bash
mvn spring-boot:run
```

---

## 6. Project Structure

```
src/main/java/com/airwallex/payment/
├── application/           # Application layer (Saga orchestrator, ports, use-cases)
│   ├── payment/           # Payment Application Services
│   ├── port/              # Inbound & Outbound Ports (Hexagonal)
│   └── saga/              # Distributed Saga Coordinator & Routing Engine
├── domain/                # Domain layer (Aggregates, Value Objects, Events, Invariants)
│   ├── event/             # Domain Events
│   ├── exception/         # Domain Exceptions
│   └── model/             # PaymentOrder, Money, PaymentParty, FxQuote
├── infrastructure/        # Infrastructure Adapters (Database, Kafka, FX, Rails)
│   ├── compliance/        # Sanctions & AML Adapters
│   ├── fx/                # FX Service Adapter
│   ├── kafka/             # Outbox Publisher & Kafka Relay
│   ├── persistence/       # JPA Entities, Repositories, Mappers
│   └── rail/              # Internal, Local Rail, and SWIFT Adapters
└── presentation/          # Rest APIs & Controllers
    └── rest/              # PaymentController & DTOs
```

---

## 7. Docker & Local Stack

Spin up PostgreSQL, Kafka (KRaft), Redis and the service itself:

```bash
docker compose up --build
```

The API is then available at `http://localhost:8080` with Swagger UI at
`http://localhost:8080/swagger-ui.html`.

| Service | Port | Purpose |
| :--- | :--- | :--- |
| payment-service | 8080 | REST API + saga orchestration |
| postgres | 5432 | payment orders, ledger, outbox |
| kafka | 9092 | domain event streaming |
| redis | 6379 | idempotency and rate limiting |

---

## 8. Configuration Reference

Every property has a sensible default; the important ones are:

| Property | Default | Purpose |
| :--- | :--- | :--- |
| `airwallex.outbox.batch-size` | 50 | outbox rows per relay cycle |
| `airwallex.outbox.max-attempts` | 5 | DLQ threshold |
| `airwallex.fees.platform-percent` | 0.005 | platform fee fraction |
| `airwallex.saga.core-pool-size` | 8 | saga worker threads |
| `resilience4j.circuitbreaker.instances.*` | see `application.yml` | rail and compliance breakers |

---

## 9. Observability

- Metrics: `/actuator/prometheus` (`payments.initiated`, `saga.*`, `outbox.*`).
- Health: liveness, readiness, `paymentRails` and `outboxBacklog` contributors.
- Tracing: OpenTelemetry OTLP exporter, sampling via `TRACING_SAMPLE_RATE`.
- Logs: every request carries `X-Correlation-Id`, propagated onto saga worker
  threads and into all outbound calls.

---

## 10. Contributing

See `CONTRIBUTING.md` for branch, commit and test conventions, `SECURITY.md`
for vulnerability reporting, and `docs/runbook.md` for operations.

Maintainer: J Missari — Technical Project Lead, Onsolve.
