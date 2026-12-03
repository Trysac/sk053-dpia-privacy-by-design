# Standalone Kotlin CLI with a small YAML-subset parser and embedded rules

Status: accepted (generated, pending human review)

## Context

The DPIA tool must be deterministic, offline and dependency-free, while the build manifest is factory-owned so no YAML library or application plugin can be added.

## Decision

Implement a restricted YAML parser (key/value, inline lists, dash lists) with size limits, a fixed rule set SK053-R01..R07 plus risk triggers embedded in Kotlin, and a public Dpia.run function with injected file reading and output sinks; a thin main function provides the real entry point.

## Consequences

No third-party dependencies and byte-identical output; full YAML features (anchors, nested maps) are unsupported and rejected as invalid input; the CLI is launched with java -cp until a human adds an application plugin.
