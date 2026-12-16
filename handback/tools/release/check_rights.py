#!/usr/bin/env python3
"""Exit 0 only if every Artlist asset in rights.json exists in the masters folder with the recorded checksum."""
import hashlib, json, sys
from pathlib import Path
rights, masters = json.loads(Path(sys.argv[1]).read_text()), Path(sys.argv[2])
ok = True
for a in rights["assets"]:
    f = masters / ("music.wav" if a["kind"] == "music" else "sfx.wav")
    if not f.exists():
        print(f"missing {f}"); ok = False; continue
    h = hashlib.sha256(f.read_bytes()).hexdigest()
    if h != a["sha256"]:
        print(f"checksum mismatch {f}"); ok = False
    else:
        print(f"ok {a['kind']}: {a['title']} ({h[:12]})")
sys.exit(0 if ok else 1)
