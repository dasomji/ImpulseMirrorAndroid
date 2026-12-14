#!/usr/bin/env bash
# Repository checks (docs/agents/verify.md). Usage: scripts/check.sh fast|full|refs
# Prints one PASS/FAIL line; the full output goes to .check-logs/<check>.log (git-ignored).
set -uo pipefail

mode="${1:-}"
root="$(cd "$(dirname "$0")/.." && pwd)"
logdir="$root/.check-logs"
mkdir -p "$logdir"
log="$logdir/$mode.log"

case "$mode" in
  fast) tasks=(spotlessCheck testDebugUnitTest) ;;
  full) tasks=(spotlessCheck lintDebug testDebugUnitTest assembleDebug assembleRelease) ;;
  refs) tasks=() ;;
  *) echo "usage: scripts/check.sh fast|full|refs" >&2; exit 2 ;;
esac

# The pre-commit hook passes CHECK_DIR: an export of the staged index, so unstaged edits cannot mask staged content.
workdir="${CHECK_DIR:-$root}"
start=$(date +%s)
{
  echo "check:$mode in $workdir at $(date -u +%FT%TZ)"
  (cd "$workdir" && python3 scripts/check_refs.py) &&
  if [ ${#tasks[@]} -gt 0 ]; then
    (cd "$workdir" && ./gradlew --console=plain "${tasks[@]}")
  fi &&
  if [ "$mode" = full ]; then
    # Reflections never leave the device: no merged manifest may request network access.
    if grep -l 'android.permission.INTERNET' "$workdir"/app/build/intermediates/merged_manifests/*/*/AndroidManifest.xml 2>/dev/null; then
      echo "A merged manifest requests android.permission.INTERNET"; false
    else
      echo "No merged manifest requests INTERNET"
    fi
  fi
} >"$log" 2>&1
status=$?
secs=$(( $(date +%s) - start ))
if [ $status -eq 0 ]; then
  echo "PASS: check:$mode (${secs}s) log: ${log#"$root"/}"
else
  echo "FAIL: check:$mode (${secs}s) log: ${log#"$root"/}"
  if [ -n "${CI:-}" ]; then cat "$log"; else tail -n 40 "$log"; fi
fi
exit $status
