#!/usr/bin/env bash
set -uo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
script="$here/release-version.sh"
failures=0

fail() {
  printf 'FAIL: %s\n' "$1"
  failures=$((failures + 1))
}

assert_eq() {
  local label="$1" expected="$2" actual="$3"
  if [ "$expected" != "$actual" ]; then
    fail "$label: expected [$expected] got [$actual]"
  fi
}

run_version() {
  local base="$1" channel="${2:-stable}" day="${3:-}" format="${4:-json}" input="${5:-}"
  local args=(--base "$base" --channel "$channel" --format "$format")
  [ -n "$day" ] && args+=(--date "$day")
  printf '%s' "$input" | bash "$script" "${args[@]}" 2>/tmp/rb-err.txt
}

out="$(run_version 0.1.0 stable '' json 'docs: add the images
')"
assert_eq "stable patch" '{"channel": "stable", "version": "0.1.1", "version_code": 1001}' "$out"

out="$(run_version 0.1.0 stable '' json 'feat: add a mode
')"
assert_eq "stable minor" '{"channel": "stable", "version": "0.2.0", "version_code": 2000}' "$out"

out="$(run_version 1.2.3 stable '' json 'feat!: replace the store
')"
assert_eq "stable major" '{"channel": "stable", "version": "2.0.0", "version_code": 2000000}' "$out"

out="$(run_version v0.1.0 nightly 20261209 actions 'docs: add the images
')"
assert_eq "nightly actions" 'version=0.1.1-nightly
version_code=20261209
channel=nightly' "$out"

run_version 0.1 '' json '' >/dev/null 2>&1
code=$?
[ "$code" -eq 1 ] || fail "invalid base exits 1, got $code"
grep -q "invalid base version" /tmp/rb-err.txt || fail "invalid base message"

run_version 0.1.0 nightly '' json '' >/dev/null 2>&1
code=$?
[ "$code" -eq 1 ] || fail "nightly without date exits 1, got $code"

run_version 0.1.0 nightly 20261332 json '' >/dev/null 2>&1
code=$?
[ "$code" -eq 1 ] || fail "invalid date exits 1, got $code"

run_version 0.1.1000 stable '' json '' >/dev/null 2>&1
code=$?
[ "$code" -eq 1 ] || fail "out of range exits 1, got $code"

for kind in feat fix perf refactor build ci docs test chore revert; do
  out="$(run_version 0.1.0 stable '' json "$kind!: change the surface
")"
  case "$out" in
    *'"version": "1.0.0"'*) ;;
    *) fail "breaking $kind bumps major: $out" ;;
  esac
done

out="$(run_version 0.1.0 stable '' json 'Update the readme
')"
assert_eq "unrecognized subject patches" '{"channel": "stable", "version": "0.1.1", "version_code": 1001}' "$out"

if [ "$failures" -gt 0 ]; then
  printf '%s failure(s)\n' "$failures"
  exit 1
fi
printf 'release-version tests pass\n'
