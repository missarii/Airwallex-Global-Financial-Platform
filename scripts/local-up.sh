#!/usr/bin/env bash
set -euo pipefail

# Boots the local payment stack and waits for readiness.
docker compose up -d postgres kafka redis

echo 'Waiting for PostgreSQL...'
until docker compose exec -T postgres pg_isready -U airwallex >/dev/null 2>&1; do
  sleep 1
done

echo 'Stack ready. Run: mvn spring-boot:run -Dspring-boot.run.profiles=dev'
