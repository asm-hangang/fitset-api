#!/usr/bin/env bash
set -euo pipefail
base=${1:?supply the base revision openapi3.yaml}
candidate=${2:-build/api-spec/openapi3.yaml}
test -s "$base"
test -s "$candidate"
[[ $base = /* ]] || base="$PWD/$base"
[[ $candidate = /* ]] || candidate="$PWD/$candidate"
docker run --rm --network none -v "$base:/spec/base.yaml:ro" -v "$candidate:/spec/head.yaml:ro" \
  tufin/oasdiff@sha256:a2c5062ecb3a4aaef70075aaacf53297908ebfb4c21f27bca3d1f1e67048acd3 \
  breaking /spec/base.yaml /spec/head.yaml --allow-external-refs=false --fail-on ERR
