# Rules

Not legal advice. Regulation rules last verified on 2026-12-03. All rules are heuristics over the description; a human decides.

## SK053-R01

What: no `purpose`. Why: processing needs a specified purpose. Fix: state the purpose. Caveat: presence only, not quality.

## SK053-R02

What: no `lawful_basis`. Why: every processing needs a lawful basis or legal ground. Fix: state it. Caveat: suitability of the basis is not judged.

## SK053-R03

What: special category data (health, biometric, genetic, religion, political, ethnic, racial, trade union, sexual, criminal) without `safeguards`. Why: stricter rules apply. Fix: list safeguards. Caveat: keyword match on `data`.

## SK053-R04

What: `transfers` without `transfer_mechanism`. Why: international transfers need a mechanism. Fix: name it. Caveat: every listed country counts as a transfer.

## SK053-R05

What: no `retention`. Why: storage must be limited. Fix: state a period. Caveat: the period is not assessed.

## SK053-R06

What: `automated_decision` true without `human_review` true. Why: people can ask for human intervention. Fix: add a review step. Caveat: flags are taken at face value.

## SK053-R07

What: a triggered risk without any measure. Why: each high risk needs a treatment. Fix: add a keyed measure. Caveat: risk triggers are fixed heuristics.
