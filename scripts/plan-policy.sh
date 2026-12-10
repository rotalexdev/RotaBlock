#!/usr/bin/env bash
set -uo pipefail

root="${1:-.}"
plan_file="$root/PLAN.md"
agents_file="$root/AGENTS.md"
settings_file="$root/settings.gradle.kts"

errors=()

strip_fences_file() {
  awk '
    /^```/ { infence = !infence; print ""; next }
    infence { print ""; next }
    { print }
  ' "$1"
}


clean_identifier() {
  local value="$1"
  value="$(printf '%s' "$value" | sed -E 's/^[|[:space:]`]+//; s/[|[:space:]`]+$//; s/^[*]+//; s/[*]+$//')"
  printf '%s' "$value"
}

strip_doubled_pipe() {
  local line="$1"
  local after_first="${line#*|}"
  printf '%s' "${after_first#*|}"
}

check_identifiers() {
  local stripped_file
  stripped_file="$(mktemp)"
  strip_fences_file "$plan_file" > "$stripped_file"

  local -A defined=()
  local number=0
  local line identifier
  while IFS= read -r line || [ -n "$line" ]; do
    number=$((number + 1))
    if [[ "$line" =~ ^\|[[:space:]]*\`?\*{0,2}(P|DEP|I|R|D|Q|M)-[0-9]+ ]]; then
      local match="${BASH_REMATCH[0]}"
      identifier="$(clean_identifier "$match")"
      if [[ -n "${defined[$identifier]:-}" ]]; then
        errors+=("PLAN.md:$number: $identifier is defined twice")
      else
        defined["$identifier"]=1
      fi
    fi
  done < "$plan_file"

  number=0
  while IFS= read -r line || [ -n "$line" ]; do
    number=$((number + 1))
    if [[ "$line" =~ ^\|[[:space:]]*\`?\*{0,2}(P|DEP|I|R|D|Q|M)-[0-9]+ ]]; then
      line="$(strip_doubled_pipe "$line")"
    fi
    local stripped="$line"
    while [[ "$stripped" =~ (^|[^A-Za-z0-9])(P|DEP|I|R|D|Q|M)-[0-9]+([^0-9]|$) ]]; do
      local ref="${BASH_REMATCH[2]}-${BASH_REMATCH[0]##*-}"
      ref="${ref%[^0-9]}"
      if [[ -z "${defined[$ref]:-}" ]]; then
        errors+=("PLAN.md:$number: $ref has no definition")
      fi
      stripped="${stripped#*"$ref"}"
    done
  done < "$stripped_file"
  rm -f "$stripped_file"
}

check_sections() {
  local stripped_file
  stripped_file="$(mktemp)"
  strip_fences_file "$plan_file" > "$stripped_file"

  local -A headings=()
  local heading
  while IFS= read -r heading; do
    headings["$heading"]=1
  done < <(grep -Eo '^#{2,4}[[:space:]]+[0-9]+(\.[0-9]+)*' "$plan_file" | grep -Eo '[0-9]+(\.[0-9]+)*' || true)

  local number=0
  local line
  while IFS= read -r line || [ -n "$line" ]; do
    number=$((number + 1))
    local stripped="$line"
    while [[ "$stripped" =~ §[[:space:]]*([0-9]+(\.[0-9]+)*) ]]; do
      local ref="${BASH_REMATCH[1]}"
      if [[ -z "${headings[$ref]:-}" ]]; then
        errors+=("PLAN.md:$number: section $ref has no heading")
      fi
      stripped="${stripped#*"$ref"}"
    done
  done < "$stripped_file"
  rm -f "$stripped_file"
}

section_text() {
  local heading="$1"
  awk -v heading="$heading" '
    $0 ~ "^###[[:space:]]+" heading "[[:space:]]" { capture = 1 }
    capture && $0 ~ /^##[[:space:]][0-9]/ { capture = 0 }
    capture { print }
  ' "$plan_file"
}

production_sources() {
  local listed
  listed="$(git -C "$root" ls-files '*.kt' 2>/dev/null || true)"
  if [ -n "$listed" ]; then
    printf '%s\n' "$listed" | grep -E '/src/[A-Za-z0-9]+Main/kotlin/' || true
  else
    find "$root" -path '*/src/*Main/kotlin/*' -name '*.kt' -print 2>/dev/null | sed "s#^$root/##" || true
  fi
}

check_types() {
  local text
  text="$(section_text "6.1")"
  local names
  names="$(printf '%s\n' "$text" | grep -Eo '`[A-Z][a-z][A-Za-z0-9]*`' | tr -d '`' | sort -u || true)"
  local name
  while IFS= read -r name; do
    [ -z "$name" ] && continue
    case "$name" in
      Comparable|String) continue ;;
    esac
    local found=1
    local src
    while IFS= read -r src; do
      [ -z "$src" ] && continue
      if grep -Eq "\\b(class|interface|object|typealias)[[:space:]]+$name\\b" "$root/$src" 2>/dev/null; then
        found=0
        break
      fi
      if grep -q "enum class" "$root/$src" 2>/dev/null && grep -Eq "^[[:space:]]*$name[[:space:]]*[,;(]?[[:space:]]*$" "$root/$src" 2>/dev/null; then
        found=0
        break
      fi
    done < <(production_sources)
    if [ "$found" -ne 0 ]; then
      errors+=("PLAN.md:6: $name has no declaration in a production source set")
    fi
  done <<< "$names"
}

modules_in() {
  printf '%s\n' "$1" | grep -Eo ':[A-Za-z*:-]+' | grep -E '^:[A-Za-z][A-Za-z0-9-]*(:[A-Za-z][A-Za-z0-9-]*)*$' | sort -u || true
}

module_graph() {
  awk '
    /^###[[:space:]]+5\.3[[:space:]]/ { capture = 1; next }
    capture && /^```/ {
      if (!seen) { seen = 1; infence = 1; next }
      exit
    }
    capture && infence { print }
  ' "$plan_file"
}

agents_modules() {
  awk '
    /^[[:space:]]*Modules:/ { capture = 1 }
    capture && NF == 0 { exit }
    capture { print }
  ' "$agents_file" | grep -Eo '`[^`]+`' | tr -d '`' | grep -E '^:[A-Za-z][A-Za-z0-9-]*(:[A-Za-z][A-Za-z0-9-]*)*$' | sort -u || true
}

settings_modules() {
  grep -Eo 'include\([^)]*\)' "$settings_file" | grep -Eo '"(:[A-Za-z0-9:-]+)"' | tr -d '"' | sort -u || true
}

check_modules() {
  local graph_text planned documented built
  graph_text="$(module_graph)"
  planned="$(modules_in "$graph_text")"
  documented="$(agents_modules)"
  built="$(settings_modules)"

  local module
  while IFS= read -r module; do
    [ -z "$module" ] && continue
    printf '%s\n' "$documented" | grep -qxF "$module" || errors+=("AGENTS.md: $module is missing from the module list")
  done <<< "$planned"
  while IFS= read -r module; do
    [ -z "$module" ] && continue
    printf '%s\n' "$planned" | grep -qxF "$module" || errors+=("AGENTS.md: $module is not a module of section 5.3")
  done <<< "$documented"
  while IFS= read -r module; do
    [ -z "$module" ] && continue
    printf '%s\n' "$planned" | grep -qxF "$module" || errors+=("PLAN.md:5.3: $module is missing from the module graph")
  done <<< "$built"
  while IFS= read -r module; do
    [ -z "$module" ] && continue
    printf '%s\n' "$built" | grep -qxF "$module" || errors+=("PLAN.md:5.3: $module is not included by the build")
  done <<< "$planned"
}

check_identifiers
check_sections
check_types
check_modules

if [ "${#errors[@]}" -gt 0 ]; then
  for error in "${errors[@]}"; do
    printf '::error::%s\n' "$error"
  done
  printf '%s documentation reference(s) do not resolve\n' "${#errors[@]}"
  exit 1
fi

printf 'PLAN.md references resolve\n'
