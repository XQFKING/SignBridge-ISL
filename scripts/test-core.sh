#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"; trap 'rm -rf "$out"' EXIT
src=app/src/main/java/com/signbridge/isl
javac -d "$out" "$src/SignEngine.java" "$src/AutoSignCapture.java" "$src/VideoTestPlan.java" "$src/DailyPhrases.java" "$src/RecognitionGroups.java" tests/*.java
for test in SignEngineTest AutoSignCaptureTest VideoTestPlanTest DailyPhrasesTest GuardedRecognitionTest; do java -cp "$out" "$test"; done
