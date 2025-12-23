# Release Notes

Notable changes shipped with the Airwallex BIAN payment platform.

## Unreleased
- Payment instruction API returns 202 Accepted with the payment id
- Idempotency replay returns the original payment for the same key
- Idempotency conflict with a different payload returns HTTP 409
- Payment order aggregate enforces the lifecycle state machine
- Illegal state transitions are rejected with HTTP 409
- Sanctions screening failures are reported as HTTP 403 problems
- AML velocity checks run before funds are reserved
- Wallet reservations prevent double spending during execution
- Reservations are released by saga compensation on failure
- Reservations are settled and converted to ledger debits
- FX quotes are locked before execution to avoid slippage
- Expired FX quotes cannot be locked and fail fast
- Platform fees are calculated as a configurable percentage
- Fixed rail fees are configurable per environment
- Rail routing prefers the internal rail for wallet transfers
- Local rails are preferred over SWIFT where corridors allow
- SWIFT submissions generate ISO 20022 gpi UETR references
- Unsupported rail corridors fail fast instead of retrying
- Circuit breakers protect local rail submissions
- Circuit breakers protect SWIFT submissions
- Compliance screening runs behind a circuit breaker with a fallback
- Retries use exponential backoff for local rail submissions
- Domain events are written to the outbox in the business transaction
- Outbox events are relayed to Kafka with at-least-once delivery
- Outbox events exceeding the retry threshold are quarantined in the DLQ
- Settlement confirmations are consumed from Kafka to finish the saga
- Unprocessable settlement confirmations are forwarded to a DLQ topic
- Settlement finalisation is idempotent and audited
- Payment settlement publishes PAYMENT_SETTLED with rail reference
- Payment failures publish PAYMENT_FAILED with the previous status
- Reversals are supported only from the settled state
- Cancellations are allowed before execution reaches the rail
- Bulk and card payout payment types are modelled in the domain
- Payment references are human readable and collision resistant
- Currency pairs validate both legs against ISO 4217
- Currency pairs support BASE/QUOTE parsing for FX APIs
- Correlation ids are generated when the caller does not supply one
- Oversized correlation ids are truncated before being logged
- Correlation ids are propagated onto saga worker threads
- Saga worker pool sizing is configurable per environment
- Actuator health exposes the registered rails
- Actuator health exposes the outbox backlog
- Prometheus metrics cover payment, saga and outbox activity
- Distributed tracing samples a configurable fraction of requests
- Structured logs include the correlation id on every line
