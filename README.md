# dpia-privacy-by-design

Draft a data protection impact assessment (GDPR, Peru Law 29733) from a processing description: purpose, lawful basis, risks, measures, residual risk.

Not legal advice. Regulation rules last verified on 2026-12-03 (re-check before each delivery). The tool never certifies conformity; a human must review every draft.

Deterministic Kotlin CLI: no network, no environment reads, it never executes the analysed code.

## Install

Requires JDK 21. Compile with the Gradle launcher, then run the entry point with the Kotlin stdlib on the classpath:

```
java scripts/Gradle.java classes
alias dpia='java -cp build/classes/kotlin/main:/path/to/kotlin-stdlib.jar io.github.trysac.dpia_privacy_by_design.MainKt'
```

The free skill in `skill/dpia-privacy-by-design/` works without building anything.

## Usage

Commands: `dpia check <processing.yaml>`, `dpia draft <processing.yaml> [--regime gdpr|pe29733|both] [--format json|md]`, `dpia rules`.

`processing.yaml`:

```
purpose: Send order confirmation emails
lawful_basis: contract
data:
  - email address
retention: 12 months
```

```
$ dpia check processing.yaml
# DPIA check

> Not legal advice. Regulation rules last verified on 2026-12-03.

DPIA required: no

## Findings

No findings.
```

Rules SK053-R01 to SK053-R07 are described in `docs/rules.md`; flags in `docs/usage.md`.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | no findings |
| 1 | findings |
| 2 | usage error or invalid input |
