# dpia-privacy-by-design

Draft a data protection impact assessment (GDPR, Peru Law 29733) from a processing description: purpose, lawful basis, risks, measures, residual risk.

Not legal advice. Regulation rules last verified on 2026-12-03 (re-check before each delivery). The tool never certifies conformity; a human must review every draft.

Deterministic Kotlin CLI: no network, no environment reads, it never executes the analysed code.

## Install

Requires JDK 21. Build the launcher with the Gradle wrapper (`build/install/dpia/bin/dpia`, `dpia.bat` on Windows):

```
java scripts/Gradle.java installDist
alias dpia="$PWD/build/install/dpia/bin/dpia"
```

The free skill in `skill/dpia-privacy-by-design/` works without building anything.

## Use it in an agent

The skill is the folder `skill/dpia-privacy-by-design/`. Copy it to where your agent looks for skills; for Claude Code:

```sh
git clone --depth 1 https://github.com/Trysac/sk053-dpia-privacy-by-design.git
mkdir -p ~/.claude/skills
cp -r sk053-dpia-privacy-by-design/skill/dpia-privacy-by-design ~/.claude/skills/
```

Start a new session and ask for the task ("I need a DPIA for this flow.") or call it by name: `/dpia-privacy-by-design`.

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
