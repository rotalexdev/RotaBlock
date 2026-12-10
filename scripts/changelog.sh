#!/usr/bin/env bash
set -euo pipefail

usage() {
  echo "usage: changelog.sh <version> [base]" >&2
  echo "  reads commit subjects from stdin; prints the changelog section for <version>" >&2
  echo "  base is the previous stable version without the leading v (default 0.0.0)" >&2
}

if [ $# -lt 1 ] || [ $# -gt 2 ]; then
  usage
  exit 1
fi

version="$1"
base="${2:-0.0.0}"

breaking=()
features=()
fixes=()
other=()

while IFS= read -r subject || [ -n "$subject" ]; do
  subject="${subject#"${subject%%[![:space:]]*}"}"
  subject="${subject%"${subject##*[![:space:]]}"}"
  [ -z "$subject" ] && continue
  if [[ "$subject" =~ ^(feat|fix|perf|refactor|build|ci|docs|test|chore|revert)(\(([^()]+)\))?(!)?:[[:space:]]+(.+)$ ]]; then
    type="${BASH_REMATCH[1]}"
    scope="${BASH_REMATCH[3]:-}"
    breaking_mark="${BASH_REMATCH[4]:-}"
    rest="${BASH_REMATCH[5]}"
    if [ -n "$scope" ]; then
      entry="**$scope:** $rest"
    else
      entry="$rest"
    fi
    if [ -n "$breaking_mark" ]; then
      breaking+=("$entry")
    elif [ "$type" = "feat" ]; then
      features+=("$entry")
    elif [ "$type" = "fix" ] || [ "$type" = "perf" ]; then
      fixes+=("$entry")
    else
      other+=("$entry")
    fi
  else
    other+=("$subject")
  fi
done

today="$(date -u +%F)"

print_section() {
  local title="$1"
  shift
  if [ $# -eq 0 ]; then
    return 0
  fi
  printf '### %s\n\n' "$title"
  local entry
  for entry in "$@"; do
    printf -- '- %s\n' "$entry"
  done
  printf '\n'
}

printf '## [%s] - %s\n\n' "$version" "$today"
printf '**Full Changelog**: https://github.com/rotalexdev/RotaBlock/compare/v%s...v%s\n\n' "$base" "$version"
print_section "Breaking Changes" "${breaking[@]}"
print_section "Features" "${features[@]}"
print_section "Fixes" "${fixes[@]}"
print_section "Other" "${other[@]}"
