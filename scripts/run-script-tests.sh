#!/usr/bin/env bash
set -uo pipefail

here="$(cd "$(dirname "$0")" && pwd)"

bash "$here/test-plan-policy.sh" || exit 1
bash "$here/test-release-version.sh" || exit 1
bash "$here/test-release-pipeline.sh" || exit 1
