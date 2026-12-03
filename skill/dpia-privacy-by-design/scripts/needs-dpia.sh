#!/bin/sh
# Lite pre-check for a DPIA. Not legal advice. Rules last verified on 2026-12-03.
# Usage: needs-dpia.sh processing.yaml   (exit 0 no findings, 1 findings, 2 usage error)
if [ "$#" -ne 1 ]; then
  echo "usage: needs-dpia.sh processing.yaml" >&2
  exit 2
fi
file=$1
if [ ! -f "$file" ] || [ ! -s "$file" ]; then
  echo "needs-dpia.sh: input must be a non-empty file" >&2
  exit 2
fi
awk -v file="$file" '
function trim(s) { sub(/^[ \t]+/, "", s); sub(/[ \t]+$/, "", s); return s }
function report(rule, key, msg) {
  printf "%s:%d: %s %s\n", file, ((key in seen) ? seen[key] : 1), rule, msg
  found = 1
}
/^[ \t]*#/ { next }
/^[ \t]*$/ { next }
/^[A-Za-z_]+:/ {
  cur = $0; sub(/:.*/, "", cur)
  val = $0; sub(/^[^:]*:/, "", val); val = trim(val)
  seen[cur] = NR
  if (val != "" && val != "[]") { have[cur] = 1; body[cur] = body[cur] " " tolower(val) }
  next
}
/^[ \t]*-/ { if (cur != "") { have[cur] = 1; body[cur] = body[cur] " " tolower($0) } next }
END {
  special = ((body["data"] " " body["special_categories"]) ~ /health|biometric|genetic|religio|politic|ethnic|racial|trade union|sexual|criminal/)
  auto = (body["automated_decision"] ~ /true|yes/)
  large = (body["large_scale"] ~ /true|yes/)
  minors = (body["subjects"] ~ /child|minor|vulnerable/)
  if (!have["purpose"]) report("SK053-R01", "purpose", "processing purpose is missing")
  if (!have["lawful_basis"]) report("SK053-R02", "lawful_basis", "no lawful basis stated")
  if (special && !have["safeguards"]) report("SK053-R03", "data", "special category data without a safeguard")
  if (!have["retention"]) report("SK053-R05", "retention", "retention without a period")
  if (auto && !(body["human_review"] ~ /true|yes/)) report("SK053-R06", "automated_decision", "automated decision without human review")
  need = (special || auto || large || minors)
  print "needs-dpia: " (need ? "yes" : "no")
  exit found
}
' "$file"
