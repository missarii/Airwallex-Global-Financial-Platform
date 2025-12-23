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

## Payments stuck in SENT or SETTLING
1. List candidates older than 30 minutes:

   ```sql
   SELECT id, selected_rail, rail_reference, updated_at FROM payment_orders
   WHERE status IN ('SENT','SETTLING') AND updated_at < now() - interval '30 minutes';
   ```

2. Query the rail directly using `rail_reference` (NPP end-to-end id, UETR).
3. If the rail confirms settlement, publish a confirmation event to
   `airwallex.rails.settlement-confirmations` with the payment id.
4. If the rail never received the instruction, recall where supported and fail
   the payment with a compensating reason.

## Rollback procedure
1. Roll back the deployment to the previous image tag.
2. Flyway migrations are forward-only — never edit an applied script.
3. If a migration is defective, ship a new `V{n+1}__fix_*.sql`.
4. Outbox and audit tables are append-only; never delete rows to clean up.

## Escalation
- Primary: Platform Engineering on-call
- Secondary: Payments Domain Lead
- Compliance holds: Legal & Compliance escalation path
