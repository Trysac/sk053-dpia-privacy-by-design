# Usage

Not legal advice. Regulation rules last verified on 2026-12-03.

## Commands

- `dpia check <processing.yaml>` decides whether a DPIA is indicated and lists findings.
- `dpia draft <processing.yaml> [--regime gdpr|pe29733|both] [--format json|md]` drafts the assessment (default regime `both`, default format `md`).
- `dpia rules` lists the rules.

`--format json|md` is accepted by every command.

## Input

A YAML subset: `key: value`, `key: [a, b]` and `- item` lists. Keys: `purpose`, `lawful_basis`, `data`, `special_categories`, `subjects`, `recipients`, `retention`, `transfers`, `transfer_mechanism`, `safeguards`, `automated_decision`, `human_review`, `large_scale`, `owner`, `measures`. A measure `risk_id: text` targets one risk (`special_category`, `automated_decision`, `large_scale`, `vulnerable_subjects`, `international_transfer`); a plain measure applies to all risks. Limits: 100000 characters, 2000 lines, 400000 bytes per file.

## JSON output

`draft` returns `needs_dpia`, `risks[]`, `measures[]`, `residual`, `rules_verified` and `notice`, plus the description fields and `findings`.

## Exit codes

0 no findings, 1 findings, 2 usage error or invalid input.
