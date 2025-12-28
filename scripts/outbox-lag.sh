#!/usr/bin/env bash
set -euo pipefail

# Reports the transactional outbox backlog grouped by event type.
PSQL="docker compose exec -T postgres psql -U airwallex -d airwallex_payments -t -A"

echo 'Pending outbox events:'
eval ${PSQL} -c "\"SELECT event_type || '=' || count(*) FROM outbox_events \
  WHERE processed = false GROUP BY event_type;\""

echo 'Oldest pending event:'
eval ${PSQL} -c "\"SELECT min(created_at) FROM outbox_events WHERE processed = false;\""
