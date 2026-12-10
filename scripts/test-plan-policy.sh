#!/usr/bin/env bash
set -uo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
script="$here/plan-policy.sh"
failures=0
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

fail() {
  printf 'FAIL: %s\n' "$1"
  failures=$((failures + 1))
}

write_repo() {
  local dir="$1" plan="$2" agents="$3" settings="$4"
  mkdir -p "$dir"
  printf '%s' "$plan" > "$dir/PLAN.md"
  printf '%s' "$agents" > "$dir/AGENTS.md"
  printf '%s' "$settings" > "$dir/settings.gradle.kts"
}

run_policy() {
  bash "$script" "$1" 2>&1
}

header='## 1. Purpose

### 1.1 Detail

'
graph='## 5. Modules

### 5.3 Module graph

```
:core:language
:tests:*
```

'

# Clean repository succeeds.
clean="$tmp/clean"
write_repo "$clean" "${graph}${header}| \`P-1\` | **Rule.** | Text. |
" 'Modules: `:core:language`.
' 'include(":core:language")
'
out="$(run_policy "$clean")"; code=$?
[ "$code" -eq 0 ] || fail "clean repo exits 0, got $code: $out"
case "$out" in *"PLAN.md references resolve"*) ;; *) fail "clean repo message: $out" ;; esac

# Undefined reference fails with the same message shape.
broken="$tmp/broken"
write_repo "$broken" "${graph}${header}Breaks \`P-2\`.
" 'Modules: `:core:language`.
' 'include(":core:language")
'
out="$(run_policy "$broken")"; code=$?
[ "$code" -eq 1 ] || fail "broken repo exits 1, got $code"
case "$out" in *"P-2 has no definition"*) ;; *) fail "broken repo message: $out" ;; esac

# Duplicate definition fails.
dup="$tmp/dup"
write_repo "$dup" "${graph}${header}| \`P-1\` | **One.** | Text. |
| \`P-1\` | **Two.** | Text. |
" 'Modules: `:core:language`.
' 'include(":core:language")
'
out="$(run_policy "$dup")"; code=$?
[ "$code" -eq 1 ] || fail "duplicate exits 1, got $code"
case "$out" in *"P-1 is defined twice"*) ;; *) fail "duplicate message: $out" ;; esac

# Missing section fails.
missing="$tmp/missing"
write_repo "$missing" "${graph}${header}See §9.9.
" 'Modules: `:core:language`.
' 'include(":core:language")
'
out="$(run_policy "$missing")"; code=$?
[ "$code" -eq 1 ] || fail "missing section exits 1, got $code"
case "$out" in *"section 9.9 has no heading"*) ;; *) fail "missing section message: $out" ;; esac

# Missing type declaration fails; present declaration passes.
notype="$tmp/notype"
write_repo "$notype" "${graph}${header}## 6. Model

### 6.1 Document and text

\`Document\` owns text.
## 7. Next
" 'Modules: `:core:language`.
' 'include(":core:language")
'
out="$(run_policy "$notype")"; code=$?
[ "$code" -eq 1 ] || fail "missing type exits 1, got $code"
case "$out" in *"Document has no declaration"*) ;; *) fail "missing type message: $out" ;; esac

mkdir -p "$notype/core/language/src/commonMain/kotlin"
printf 'class Document\n' > "$notype/core/language/src/commonMain/kotlin/Document.kt"
out="$(run_policy "$notype")"; code=$?
[ "$code" -eq 0 ] || fail "declared type exits 0, got $code: $out"

if [ "$failures" -gt 0 ]; then
  printf '%s failure(s)\n' "$failures"
  exit 1
fi
printf 'plan-policy tests pass\n'
