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

## Outbox backlog or DLQ growth
1. Inspect the backlog:

   ```sql
   SELECT event_type, count(*) FROM outbox_events
   WHERE processed = false GROUP BY event_type ORDER BY 2 DESC;
   ```

2. Check relay logs for `Outbox event exceeded max attempts`.
3. If Kafka is unreachable, verify broker health and consumer lag.
4. Replay quarantined rows from `outbox_dead_letters` after the incident:

   ```sql
   UPDATE outbox_dead_letters SET replayed_at = now()
   WHERE event_type = 'PAYMENT_SETTLED' AND replayed_at IS NULL;
   ```

5. Backfill by re-inserting the payload into `outbox_events`.
