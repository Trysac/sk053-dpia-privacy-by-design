# Project record

## Objective

Draft a data protection impact assessment (GDPR, Peru Law 29733) from a processing description: purpose, lawful basis, risks, measures, residual risk

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 678177 / 311510 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.9263 |

## Factory run sk053 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5106 | 128000 | 0 | 7259 | 0.6455 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5106 | 91503 | 0 | 7259 | 0.4630 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 6 | 1029 | 9621 | 46676 | 0.0390 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 6 | 699 | 9018 | 46294 | 0.0342 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 6 | 1298 | 10455 | 47430 | 0.0439 |
| 2026-12-03 | fix-4 | claude-sonnet-5-5 | no | 6 | 1475 | 10641 | 47408 | 0.0461 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5255 | 62164 | 0 | 7259 | 0.3164 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | yes | 14 | 10066 | 30551 | 145442 | 0.1187 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | yes | 12 | 1859 | 22361 | 70859 | 0.0576 |
| 2026-12-03 | audit | claude-sonnet-5-5 | yes | 8 | 1408 | 24798 | 47614 | 0.0590 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | yes | 16 | 1616 | 23712 | 122817 | 0.0617 |
| 2026-12-03 | threat-model | claude-sonnet-5-5 | yes | 14 | 597 | 16270 | 36533 | 0.0374 |
| 2026-12-03 | docs | claude-haiku-5-5 | yes | 29772 | 9796 | 0 | 0 | 0.0039 |

Total: $1.9263. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
