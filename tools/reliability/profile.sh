#!/usr/bin/env bash
# Isolated k6 rehearsal with a verified async-profiler distribution.
set -euo pipefail
version=4.6
case "$(uname -s)-$(uname -m)" in
  Darwin-arm64|Darwin-x86_64)
    platform=macos
    digest=646540c3c852d7fa7e43bbc4f090a193b7bfaf62d0954b42e98eae09edf36113 ;;
  Linux-x86_64)
    platform=linux-x64
    digest=1e79ed54d8952889a2e74f993d22ee925e3322460d4f37a2ed95bfb88585da36 ;;
  Linux-aarch64|Linux-arm64)
    platform=linux-arm64
    digest=e9e26d2aae0d2935a0a676342c2e4612076ef15f04788c82f965d408a6659fbb ;;
  *) echo "Unsupported platform for async-profiler" >&2; exit 1 ;;
esac

dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
name="async-profiler-$version-$platform"
format=tar.gz
if [[ $platform == macos ]]; then format=zip; fi
curl --fail --silent --show-error --location --retry 3 \
  "https://github.com/async-profiler/async-profiler/releases/download/v$version/$name.$format" \
  -o "$dir/archive"
echo "$digest  $dir/archive" | shasum -a 256 -c -
if [[ $format == zip ]]; then
  unzip -q "$dir/archive" -d "$dir"
else
  tar -xzf "$dir/archive" -C "$dir"
fi
export ASPROF="$dir/$name/bin/asprof"
"${PYTHON:-python3}" -u tools/reliability/lab.py --load
