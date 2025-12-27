# Contributing

## Branching
`feature/<ticket>-short-description`, `fix/<ticket>-short-description`.

## Commit convention
Conventional commits: `feat`, `fix`, `test`, `docs`, `build`, `ci`, `chore`,
scoped by BIAN layer, for example `feat(saga): ...`.

## Definition of done
- Unit tests cover the new behaviour; `mvn -P ci verify` is green.
- Public API changes are reflected in `docs/api/payments-api.md`.
- Significant design decisions are captured as an ADR in `docs/adr/`.
- Migrations are additive and never edited after release.
