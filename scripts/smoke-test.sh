#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
IDEM_KEY="smoke-$(date +%s)"

echo "Initiating payment with idempotency key ${IDEM_KEY}"
curl -fsS -X POST "${BASE_URL}/api/v2/payments" \
  -H "Content-Type: application/json" \
  -H "X-Idempotency-Key: ${IDEM_KEY}" \
  -H "X-Customer-Id: CUST-SMOKE" \
  -d '{
        "clientReference": "SMOKE-001",
        "paymentType": "INTERNAL_WALLET",
        "sourceWalletId": "W-SMOKE-1",
        "destinationWalletId": "W-SMOKE-2",
        "amount": 12.34,
        "currency": "AUD"
      }'
echo

echo 'Replaying the same idempotency key (should return the same payment id)'
curl -fsS "${BASE_URL}/api/v2/payments/by-idempotency/${IDEM_KEY}" \
  -H "X-Customer-Id: CUST-SMOKE"
echo
