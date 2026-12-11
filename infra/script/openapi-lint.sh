#!/usr/bin/env bash
set -euo pipefail

repo_root="$(git rev-parse --show-toplevel)"
cd "$repo_root"

npx --yes @redocly/cli@1.34.5 lint infra/build/openapi.json
