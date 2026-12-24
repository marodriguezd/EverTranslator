#!/usr/bin/env bash
# The Gauntlet — the single verification command for this repository.
# The same command runs in CI on every pull request (.github/workflows/ci.yml).
# Order is normative (see AGENTS.md):
#   1. Format        ktlint, baseline for pre-existing violations
#   2. Analysis      Android lint, warnings as errors, baseline for legacy
#   3. Unit tests    the whole suite
#   4. Guardrails    the repo-invariant tests, run on their own for visibility
# GRADLE can point at a wrapper (e.g. a local gradle distribution script);
# it defaults to the project wrapper, as in CI.
set -euo pipefail
cd "$(dirname "$0")"

GRADLE="${GRADLE:-./gradlew}"

# Timestamped phase log (fleet standard, 24 Dec 2026): no long process is
# a black box. Each phase marks its start and end with a wall-clock
# timestamp, to the console and to $GAUNTLET_LOG (default: gauntlet.log in
# the worktree); CI uploads that file as an artifact on every run, pass or
# fail. A run is alive while its log keeps moving and stalled when the last
# mark stops. Visibility only: the four checks, their order and the verdict
# are exactly as before.
GAUNTLET_LOG="${GAUNTLET_LOG:-$PWD/gauntlet.log}"
: > "$GAUNTLET_LOG"
log_line() { echo "[$(date '+%Y-%m-%d %H:%M:%S %Z')] $*" | tee -a "$GAUNTLET_LOG"; }
trap 'rc=$?; if [ "$rc" -ne 0 ]; then log_line "GAUNTLET FAILED (exit $rc)"; fi' EXIT

log_line "gauntlet start"

echo "== Gauntlet 1/4: format (ktlintCheck) =="
log_line "phase 1/4 format: start"
$GRADLE :main:ktlintCheck
log_line "phase 1/4 format: end"

echo "== Gauntlet 2/4: analysis (lintDevDebug, warnings as errors) =="
log_line "phase 2/4 analysis: start"
$GRADLE :main:lintDevDebug
log_line "phase 2/4 analysis: end"

echo "== Gauntlet 3/4: unit tests (testDevDebugUnitTest) =="
log_line "phase 3/4 unit tests: start"
$GRADLE :main:testDevDebugUnitTest
log_line "phase 3/4 unit tests: end"

echo "== Gauntlet 4/4: guardrails (GuardrailsTest) =="
log_line "phase 4/4 guardrails: start"
$GRADLE :main:testDevDebugUnitTest --tests "com.marodriguezd.evertranslator.guardrails.GuardrailsTest"
log_line "phase 4/4 guardrails: end"

log_line "gauntlet end"
echo "GAUNTLET OK"
