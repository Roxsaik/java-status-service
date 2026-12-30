"""Make empty or partial SCA results fail the build."""
import json
from pathlib import Path

bom = json.loads(Path("target/bom.json").read_text())
report = json.loads(Path("target/trivy.json").read_text())
expected = {(c["name"], c["version"]) for c in bom.get("components", [])
            if c.get("purl", "").startswith("pkg:maven/")}
packages = [p for r in report.get("Results", []) for p in r.get("Packages", [])]
scanned = {(p["Name"].split(":")[-1], p["Version"]) for p in packages}
if not expected or not scanned:
    raise SystemExit("Empty SBOM or empty Trivy package list")
if expected - scanned:
    raise SystemExit(f"Trivy did not cover: {sorted(expected - scanned)}")
for name, version in sorted(expected):
    print(f"SCA verified: {name} {version}")
print(f"SCA coverage: {len(expected)} of {len(expected)} Maven components")
