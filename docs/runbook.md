# Payment Service Runbook

Operational guide for the BIAN payment microservice.

## Golden signals
| Signal | Metric | Alert threshold |
| :--- | :--- | :--- |
| Payment initiation rate | `payments.initiated` | ±40% vs 7-day baseline |
| Settlement latency | `saga.settle.success` p99 | > 5s |
| Failure ratio | `payments.failed` / `payments.initiated` | > 2% |
| Outbox backlog | unprocessed rows | > 1,000 for 5 min |
| Circuit breaker state | `resilience4j_circuitbreaker_state` | open > 10 min |

## Health endpoints
- Liveness: `/actuator/health/liveness`
- Readiness: `/actuator/health/readiness`
- Outbox backlog: `/actuator/health/outboxBacklog`
- Rail availability: `/actuator/health/paymentRails`
