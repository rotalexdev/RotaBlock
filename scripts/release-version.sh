#!/usr/bin/env bash
set -euo pipefail

base=""
channel="stable"
date=""
format="json"

while [ $# -gt 0 ]; do
  case "$1" in
    --base)
      if [ $# -lt 2 ]; then
        echo "error: --base requires a value" >&2
        exit 1
      fi
      base="$2"
      shift 2
      ;;
    --channel)
      if [ $# -lt 2 ]; then
        echo "error: --channel requires a value" >&2
        exit 1
      fi
      channel="$2"
      shift 2
      ;;
    --date)
      if [ $# -lt 2 ]; then
        echo "error: --date requires a value" >&2
        exit 1
      fi
      date="$2"
      shift 2
      ;;
    --format)
      if [ $# -lt 2 ]; then
        echo "error: --format requires a value" >&2
        exit 1
      fi
      format="$2"
      shift 2
      ;;
    *)
      echo "error: unknown argument: $1" >&2
      exit 1
      ;;
  esac
done

if [ -z "$base" ]; then
  echo "error: --base is required" >&2
  exit 1
fi

case "$channel" in
  stable|nightly) ;;
  *)
    echo "error: invalid channel: $channel" >&2
    exit 1
    ;;
esac

case "$format" in
  json|actions) ;;
  *)
    echo "error: invalid format: $format" >&2
    exit 1
    ;;
esac

version_text="${base#v}"
if [[ ! "$version_text" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "error: invalid base version: $base" >&2
  exit 1
fi

IFS='.' read -r major minor patch <<< "$version_text"

level=0
while IFS= read -r subject || [ -n "$subject" ]; do
  subject="${subject#"${subject%%[![:space:]]*}"}"
  subject="${subject%"${subject##*[![:space:]]}"}"
  [ -z "$subject" ] && continue
  if [[ "$subject" =~ ^(feat|fix|perf|refactor|build|ci|docs|test|chore|revert)(\([^()]+\))?(!)?:[[:space:]]+.+$ ]]; then
    if [ -n "${BASH_REMATCH[3]:-}" ]; then
      level=2
    elif [ "${BASH_REMATCH[1]}" = "feat" ] && [ "$level" -lt 1 ]; then
      level=1
    fi
  fi
done

if [ "$level" -eq 2 ]; then
  major=$((major + 1))
  minor=0
  patch=0
elif [ "$level" -eq 1 ]; then
  minor=$((minor + 1))
  patch=0
else
  patch=$((patch + 1))
fi

name="$major.$minor.$patch"

if [ "$channel" = "nightly" ]; then
  if [ -z "$date" ]; then
    echo "error: a nightly needs a date" >&2
    exit 1
  fi
  if [[ ! "$date" =~ ^[0-9]{8}$ ]]; then
    echo "error: invalid date: $date" >&2
    exit 1
  fi
  year="${date:0:4}"
  month="${date:4:2}"
  day="${date:6:2}"
  if ! date -u -d "$year-$month-$day" +%Y%m%d >/dev/null 2>&1; then
    echo "error: invalid date: $date" >&2
    exit 1
  fi
  name="$name-nightly"
  version_code="$date"
else
  if [ "$minor" -gt 999 ] || [ "$patch" -gt 999 ]; then
    echo "error: the version code scheme supports minor and patch up to 999" >&2
    exit 1
  fi
  version_code=$((major * 1000000 + minor * 1000 + patch))
fi

version_code="${version_code##+(0)}"
if [ -z "$version_code" ]; then
  version_code=0
fi

if [ "$format" = "actions" ]; then
  printf 'version=%s\n' "$name"
  printf 'version_code=%s\n' "$version_code"
  printf 'channel=%s\n' "$channel"
else
  printf '{"channel": "%s", "version": "%s", "version_code": %s}\n' "$channel" "$name" "$version_code"
fi
