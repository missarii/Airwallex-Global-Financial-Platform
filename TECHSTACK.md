# Technology Stack Specification

---

## 1. Core Languages & Runtime

- **Java 21 LTS**: Modern language features utilized across codebase:
  - **Records**: Concise immutable value objects (`Money`, `PaymentParty`, `FxQuote`).
  - **Pattern Matching & Sealed Classes**: Type-safe domain event handling and payment type discrimination.
  - **Virtual Threads (Project Loom Ready)**: Configured for high-throughput non-blocking concurrency on IO-bound network calls.

---

## 2. Spring Framework Core Stack

- **Spring Boot 3.3.0**: Foundation framework using Spring Framework 6.
- **Spring Data JPA & Hibernate 6.x**: Object-relational mapping, custom repositories, optimistic locking.
- **Spring Kafka**: High-performance messaging framework for event consumption and outbox relay.
- **Spring Validation**: Jakarta Bean Validation (`@Valid`, `@NotNull`, `@NotBlank`) for API payloads.

---

## 3. Resilience, Security & Observability

- **Resilience4j 2.2.0**: Fault-tolerance library providing:
  - Circuit Breakers
  - Retries with Exponential Backoff
  - Rate Limiters & Bulkheads
- **Micrometer & Prometheus**: Operational metrics tracking:
  - `payments.initiated`
  - `payments.settled`
  - `payments.failed`
  - `outbox.relay.count`
- **Springdoc OpenAPI 3.0**: Automated OpenAPI documentation generator.

---

## 4. Persistence & Database Migration

- **PostgreSQL 16**: Primary relational database store.
- **Flyway Database Migration (v10.13.0)**: Schema version control scripts (`V1__create_payment_tables.sql`).
- **Redisson / Redis**: Short-lived distributed caching and rate-limiting storage.

---

## 5. Build, Test & DevOps

- **Apache Maven 3.9+**: Build automation & dependency manager.
- **JUnit 5 & AssertJ**: Unit & state machine verification.
- **Testcontainers**: Containerized integration testing with real PostgreSQL & Kafka instances.

---

## 6. Testing Strategy

| Level | Scope | Tooling |
| :--- | :--- | :--- |
| Domain unit tests | aggregates, value objects, state machine | JUnit 5 |
| Application tests | routing, fees, saga orchestration | JUnit 5 + Mockito |
| API tests | controller contract and validation | MockMvc standalone |
| Integration tests (tagged `integration`) | DB, Kafka, Testcontainers | Failsafe (`*IT.java`) |

`mvn -P ci verify` runs the unit tests plus the tagged integration suite.

---

## 7. Build & Release

- Java 21, Maven 3.9+, reproducible builds via `project.build.outputTimestamp`.
- Layered jar extraction keeps container layers cacheable.
- The `prod` profile turns on strict compiler warnings for release builds.
