#!/usr/bin/env bash
set -euo pipefail
dir="$PWD/build/reliability"
mkdir -p "$dir/trivy"
docker run --rm -v "$dir/runtime.cdx.json:/scan/runtime.cdx.json:ro" \
  -v "$dir/trivy:/root/.cache/trivy" \
  aquasec/trivy@sha256:bcc376de8d77cfe086a917230e818dc9f8528e3c852f7b1aff648949b6258d1c \
  sbom --no-progress --severity HIGH,CRITICAL --format json /scan/runtime.cdx.json > "$dir/trivy.json"
python3 - <<'PY'
import json
from pathlib import Path
root = Path('build/reliability')
report = json.loads((root / 'trivy.json').read_text())
if not report.get('Results'):
    raise SystemExit('No dependencies scanned')
findings = [v for r in report['Results'] for v in r.get('Vulnerabilities', [])]
print(len(json.loads((root / 'runtime.cdx.json').read_text())['components']), 'components,', len(findings), 'high/critical findings')
for v in findings:
    print(v['PkgName'], v['InstalledVersion'], v['VulnerabilityID'], v['Severity'], v.get('FixedVersion', ''))
PY
