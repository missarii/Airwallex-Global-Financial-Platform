# Security Policy

## Supported versions
Only the latest 2.x line receives security fixes.

## Reporting a vulnerability
Email `security@airwallex.local` with a description, reproduction steps and an
impact assessment. Do **not** open a public GitHub issue for security reports.

## Handling of payment data
- Account numbers are tokenised before persistence (`dest_account_token`).
- PANs never enter this service.
- JWTs are validated against the configured issuer; secrets come from the
  platform secret manager and are never committed.

## Response targets
| Severity | Acknowledge | Mitigate |
| :--- | :--- | :--- |
| Critical | 4 hours | 24 hours |
| High | 1 business day | 5 business days |
