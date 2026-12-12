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

echo "== Gauntlet 1/4: format (ktlintCheck) =="
$GRADLE :main:ktlintCheck

echo "== Gauntlet 2/4: analysis (lintDevDebug, warnings as errors) =="
$GRADLE :main:lintDevDebug

echo "== Gauntlet 3/4: unit tests (testDevDebugUnitTest) =="
$GRADLE :main:testDevDebugUnitTest

echo "== Gauntlet 4/4: guardrails (GuardrailsTest) =="
$GRADLE :main:testDevDebugUnitTest --tests "com.marodriguezd.evertranslator.guardrails.GuardrailsTest"

echo "GAUNTLET OK"
