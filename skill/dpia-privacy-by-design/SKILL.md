---
name: dpia-privacy-by-design
description: "Draft a data protection impact assessment (GDPR, Peru Law 29733) from a processing description: purpose, lawful basis, risks, measures, residual risk. Not legal advice; rules carry a verification date. Use when a data flow needs a DPIA or a privacy-by-design write-up."
metadata:
  version: "1.0.0"
---

# dpia-privacy-by-design (lite)

Not legal advice. Regulation rules last verified on 2026-12-03; re-check before each delivery. This skill never certifies conformity; a human reviews the result.

## When to use

- "I need a DPIA for this flow." / "Do I need an impact assessment?"
- "Write privacy by design for module X." / "Processing record under Law 29733."
- A `processing.yaml` file is present.

## When NOT to use

- A legal determination of lawful basis: the draft supports a privacy officer and is not legal advice.
- Finding personal data leaking into application logs: use pii-in-logs-review.
- Classifying an AI system under the EU AI Act: use eu-ai-act-classification-dossier.
- Jurisdictions other than the GDPR and Peru Law 29733: the rules file does not cover them.
- A processing activity with no written description of data, purpose and recipients: write that first; the assessment works from it.

## Agent flow

1. Ask for `processing.yaml` (purpose, data, subjects, recipients, retention, transfers).
2. Run `sh scripts/needs-dpia.sh processing.yaml`; it prints `file:line: RULE message` and the decision.
3. Fill `references/dpia-template.md` section by section.
4. Rate each risk by likelihood and impact, assign a measure and an owner, compute the residual risk.
5. Close with the notice "Not legal advice." and the verification date.

Exit codes: 0 no findings, 1 findings, 2 usage error. The script needs only POSIX sh and awk.

Out of scope: prior consultation with the authority and legal advice.
