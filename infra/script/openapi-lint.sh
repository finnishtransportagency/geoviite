#!/usr/bin/env bash
set -euo pipefail

repo_root="$(git rev-parse --show-toplevel)"
cd "$repo_root/ui"

npx --yes @redocly/cli@2.91.0 lint --config ../redocly.yaml ../infra/build/openapi.json
npx --yes @redocly/cli@2.91.0 lint --config ../redocly.yaml ../infra/build/openapi-rata-vkm.json
