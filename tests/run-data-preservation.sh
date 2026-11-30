#!/usr/bin/env zsh
set -euo pipefail
ROOT="${0:A:h:h}"
OUT="$(mktemp -d "${TMPDIR:-/tmp}/bigm-preserve-test.XXXXXX")"
trap 'rm -rf "$OUT"' EXIT
"$ROOT/jdk/Contents/Home/bin/javac" -encoding UTF-8 \
  -cp "$ROOT/target/bigm.jar:$ROOT/lib/*" -d "$OUT" \
  "$ROOT/tests/java/core/InstallEngineDataPreservationTest.java" \
  "$ROOT/tests/java/core/SelfUpdatePreservationTest.java"
"$ROOT/jdk/Contents/Home/bin/java" -cp "$OUT:$ROOT/target/bigm.jar:$ROOT/lib/*" \
  core.InstallEngineDataPreservationTest
mkdir -p "$OUT/live" "$OUT/payload"
"$ROOT/jdk/Contents/Home/bin/java" -cp "$OUT:$ROOT/target/bigm.jar:$ROOT/lib/*" \
  core.SelfUpdatePreservationTest "$OUT/live" "$OUT/payload"
for i in {1..120}; do
  [[ -f "$OUT/live/new-marker.txt" ]] && break
  sleep 0.1
done
[[ -f "$OUT/live/new-marker.txt" ]] || { print -u2 "FAIL: detached self-swap did not finish"; exit 1; }
[[ ! -e "$OUT/live/old-marker.txt" ]] || { print -u2 "FAIL: obsolete runtime survived"; exit 1; }
[[ "$(cat "$OUT/live/portable-data/profile/cookies.store")" == "login-state" ]] || { print -u2 "FAIL: login state overwritten"; exit 1; }
[[ "$(cat "$OUT/live/portable-data/profile/settings.properties")" == "user-settings" ]] || { print -u2 "FAIL: settings overwritten"; exit 1; }
[[ "$(cat "$OUT/live/Support/cookies.store")" == "support-backup" ]] || { print -u2 "FAIL: Support backup overwritten"; exit 1; }
print "Detached self-update preservation passed: user data survived the real swap"
