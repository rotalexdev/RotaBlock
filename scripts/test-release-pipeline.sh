#!/usr/bin/env bash
set -uo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
root="$(cd "$here/.." && pwd)"
workflow="$root/.github/workflows/release.yml"
pr_policy="$root/.github/workflows/pr-policy.yml"
android_file="$root/androidApp/build.gradle.kts"
desktop_file="$root/desktopApp/build.gradle.kts"
plan_file="$root/PLAN.md"
script="$here/release-version.sh"
failures=0

fail() {
  printf 'FAIL: %s\n' "$1"
  failures=$((failures + 1))
}

assert_contains() {
  local file="$1" needle="$2" label="$3"
  if ! grep -Fq -- "$needle" "$file"; then
    fail "$label: missing [$needle] in $file"
  fi
}

assert_count() {
  local file="$1" needle="$2" expected="$3" label="$4"
  local actual
  actual="$(grep -Fo -- "$needle" "$file" | wc -l)"
  actual="${actual//[[:space:]]/}"
  if [ "$actual" != "$expected" ]; then
    fail "$label: expected $expected occurrence(s) of [$needle], got $actual"
  fi
}

assert_contains "$workflow" 'branches: [main]' "stable trigger"
assert_contains "$workflow" 'channel=stable' "stable channel"
assert_contains "$workflow" 'schedule:' "schedule trigger"
assert_contains "$workflow" 'workflow_dispatch:' "dispatch trigger"
assert_contains "$workflow" "needs.version.outputs.channel == 'stable'" "stable only by manual dispatch"
assert_contains "$workflow" 'contents: read' "read-only token"
assert_contains "$workflow" 'permissions:
      contents: write' "publish token"
assert_count "$workflow" 'ref: ${{ needs.version.outputs.target }}' 3 "derived checkout target"
assert_contains "$workflow" '"$start" = "$end"' "duplicate tree guard"
assert_contains "$workflow" 'already released' "duplicate tree message"
assert_contains "$workflow" "grep -Ex 'v[0-9]+\.[0-9]+\.[0-9]+'" "stable tags exclude nightlies"
assert_contains "$workflow" "awk 'NR == 1' || true" "tag lookup does not exit early"
assert_contains "$script" 'name="$name-nightly"' "nightly name has no date"
assert_contains "$workflow" 'gh release list --limit 100' "nightly replaces previous"
assert_contains "$workflow" 'endswith("-nightly")' "nightly replacement filter"
assert_contains "$workflow" 'gh release delete "$old_tag" --yes --cleanup-tag' "old nightly deleted"
assert_contains "$workflow" 'gh release delete "$TAG" --yes --cleanup-tag' "current nightly deleted"
assert_contains "$workflow" '--prerelease' "prerelease channel"
assert_contains "$workflow" '--latest' "latest channel"

assert_contains "$workflow" '-ProtablockVersion="$VERSION"' "apk version"
assert_contains "$workflow" 'cp "$apk" "dist/rotablock-debug.apk"' "apk has no version in its name"
assert_contains "$workflow" '-ProtablockVersionCode="$VERSION_CODE"' "apk version code property"
assert_contains "$workflow" 'versionCode='"'"'$VERSION_CODE'"'"'' "apk versionCode"
assert_contains "$workflow" 'versionName='"'"'$VERSION'"'"'' "apk versionName"
assert_contains "$android_file" 'getOrElse("1").toInt()' "android default code"
assert_contains "$android_file" 'getOrElse("0.1.0")' "android default version"
assert_contains "$desktop_file" 'packageName = "RotaBlock"' "desktop package name"

for kind in feat fix perf refactor build ci docs test chore revert; do
  out="$(printf '%s!: change the surface\n' "$kind" | bash "$script" --base 0.1.0)"
  case "$out" in
    *'"version": "1.0.0"'*) ;;
    *) fail "breaking $kind bumps major: $out" ;;
  esac
done

printf 'docs: add the images\n' | bash "$script" --base 0.1.0 --channel nightly --date 20261209 >/tmp/rp-out.txt 2>&1
code=$?
[ "$code" -eq 0 ] || fail "nightly derive exits 0, got $code"
grep -Fq '"version": "0.1.1-nightly"' /tmp/rp-out.txt || fail "nightly version in output: $(cat /tmp/rp-out.txt)"
grep -Fq '"version_code": 20261209' /tmp/rp-out.txt || fail "nightly code in output: $(cat /tmp/rp-out.txt)"
if grep -E '^version=' /tmp/rp-out.txt | grep -Fq '20261209'; then
  fail "nightly version name must not carry the date"
fi

printf 'fix: keep the focus\n' | bash "$script" --base 0.1000.0 >/dev/null 2>&1
code=$?
[ "$code" -eq 1 ] || fail "minor over 999 exits 1, got $code"

assert_contains "$pr_policy" 'Only release branches may target main.' "release branch gate"
assert_contains "$pr_policy" '^release/[a-z0-9._-]+$' "release branch pattern"
assert_contains "$pr_policy" "pattern='^(feat|fix|ci|docs|refactor|test|chore|perf|build|revert)/[a-z0-9._-]+$'" "work branch pattern"
assert_contains "$workflow" 'git fetch origin dev' "stable reads dev"
assert_contains "$workflow" "end=\$(git log --format='%H %T' origin/dev" "stable tree lookup"
assert_contains "$plan_file" '| `D-31` |' "snapshot decision recorded"
assert_contains "$plan_file" 'release branch' "snapshot release recorded"
assert_contains "$plan_file" '### 13.10 Releases' "release process recorded"
assert_contains "$plan_file" '| `D-30` |' "release decision recorded"
assert_contains "$plan_file" 'previous nightly' "nightly process recorded"
assert_contains "$workflow" 'cron:' "daily schedule"
assert_contains "$workflow" "default: nightly" "dispatch defaults to nightly"
assert_contains "$workflow" "mode:" "dispatch mode input"
assert_contains "$workflow" "CHANNEL" "publish uses the derived channel"
assert_contains "$workflow" 'gh release view nightly' "legacy nightly tag is removed"
assert_contains "$workflow" 'gh release delete nightly --yes --cleanup-tag' "legacy nightly cleanup"
assert_contains "$workflow" '--notes-file /tmp/changelog-section/changelog-section.md' "stable notes come from the changelog"
assert_contains "$workflow" 'CHANGELOG_TOKEN' "changelog commit uses the dedicated token"
assert_contains "$workflow" 'docs: changelog section for' "changelog commit subject"
assert_contains "$workflow" 'is missing published version' "changelog guardrail"
assert_contains "$workflow" 'rotablock-$PLATFORM-$arch_lower.zip' "desktop artifacts carry no version"

assert_contains "$pr_policy" 'bash scripts/run-script-tests.sh' "plan policy job runs script tests"

if [ "$failures" -gt 0 ]; then
  printf '%s failure(s)\n' "$failures"
  exit 1
fi
printf 'release pipeline tests pass\n'
