# ADR-0005: Money represented as BigDecimal with currency scale

## Status
Accepted — November 2025

## Context
Minor-unit integers per currency complicate multi-currency arithmetic and FX.

## Decision
Represent amounts as `BigDecimal` normalised to the currency's ISO 4217
default fraction digits, rounding half-even. Persist as `NUMERIC(21,6)` and
convert to minor units only at the rail boundary.

## Consequences
- Rounding rules are applied in exactly one place.
- Zero-decimal currencies (JPY) are handled without special cases.
