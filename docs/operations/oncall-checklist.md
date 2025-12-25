# On-call checklist

## Before your first shift
- [ ] Read the runbook and the API contract.
- [ ] Confirm access to Grafana, Kafka UI and the production read replica.
- [ ] Run `scripts/local-up.sh` and complete a full payment locally.
- [ ] Walk through a simulated outbox backlog using the runbook.

## During an incident
- [ ] Declare severity and open an incident channel.
- [ ] Capture the correlation id of an affected payment.
- [ ] Check circuit breaker state and rail health before blaming the service.
- [ ] Freeze deployments until the incident is mitigated.
- [ ] Record every manual SQL action in the incident timeline.

## After the incident
- [ ] Verify no payments remain in a non-terminal state.
- [ ] Replay quarantined outbox events.
- [ ] File a postmortem within two business days.
