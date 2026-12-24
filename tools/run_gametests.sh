#!/usr/bin/env bash
# Runs the GameTest server and fails unless the explicit "All N required tests passed" line appears.
# (runGameTestServer exits 0 even when the server fails to start, so the Gradle result alone is not trustworthy.)
set -u
cd "$(dirname "$0")/.."
# Gradle itself needs Java 25 here (Loom); the mod is still built for Java 17.
: "${JAVA_HOME:=$HOME/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2}"; export JAVA_HOME
# Usage: run_gametests.sh [log file] [extra Gradle arguments]
# TASK=prodGameTest runs the finished jar on a real Fabric server instead; add -PwithMods for the optional mods.
LOG="${1:-run-gametest/gametest-output.log}"; shift || true
mkdir -p run-gametest
# Fresh world every run: mobs saved from earlier runs (a wandering witch) made AI target tests flaky.
rm -rf run-gametest/world
./gradlew ${TASK:-runGameTestServer} "$@" --console=plain > "$LOG" 2>&1
grep -E "tests are now running|failed!|required tests|    - |Failed to start" "$LOG" | grep -v DEBUG
if grep -qE "All [0-9]+ required tests passed" "$LOG"; then echo "GAMETESTS: PASS"; exit 0; fi
# This Minecraft version writes the reasons only to the report.
REPORT=run-gametest/gametest-report.xml; [ "${TASK:-}" = prodGameTest ] && REPORT=$(ls -t run-prod/gametest*/gametest-report.xml | head -1)
grep -oE '<failure[^>]*>' "$REPORT"
echo "GAMETESTS: FAIL (see $LOG)"; exit 1
