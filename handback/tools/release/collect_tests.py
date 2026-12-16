#!/usr/bin/env python3
"""Summarise JUnit XML results of the last Gradle test runs (JVM/Robolectric; never device results)."""
import glob, json, xml.etree.ElementTree as ET
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
out = {"kind": "JVM unit + Robolectric (not on-device)", "suites": []}
for f in sorted(glob.glob(str(ROOT / "*/build/test-results/*/TEST-*.xml"))):
    s = ET.parse(f).getroot()
    out["suites"].append({"suite": s.get("name"), "tests": int(s.get("tests")), "failures": int(s.get("failures")),
                          "errors": int(s.get("errors")), "skipped": int(s.get("skipped")), "time_s": float(s.get("time"))})
out["total"] = {k: sum(x[k] for x in out["suites"]) for k in ("tests", "failures", "errors", "skipped")}
print(json.dumps(out, indent=2))
