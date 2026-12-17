#!/usr/bin/env bash
# Baut Sculta + Jolteon, modelliert die Tasse mit Sculta und rendert das Produktfoto mit Jolteon (Path Tracer + HDRI).
# Aufruf: ./render.sh [preview|final]
set -euo pipefail

MODE="${1:-preview}"
HERE="$(cd "$(dirname "$0")" && pwd)"
TOOLS="${TOOLS:-$HERE/.tools}"
mkdir -p "$TOOLS" "$HERE/out"

build() { # name repo binary
  if [ ! -x "$TOOLS/$1/target/release/$3" ]; then
    [ -d "$TOOLS/$1" ] || git clone --depth 1 "$2" "$TOOLS/$1"
    (cd "$TOOLS/$1" && cargo build --release --bin "$3")
  fi
}
build sculta https://github.com/wrong-nebula/sculta sculta
build jolteon https://github.com/wrong-nebula/jolteon jolteon
SCULTA="$TOOLS/sculta/target/release/sculta"
JOLTEON="$TOOLS/jolteon/target/release/jolteon"

cd "$HERE"

# 1) Sculta: ganze Szene (GLB + Studio-Vorschau) und jedes Teil einzeln als GLB fuer Jolteon
"$SCULTA" eval --strict --scene --out out/tasse_szene.glb --render out/sculta_vorschau.png --size 1024 tasse.sculta
for part in mug coffee print_l1 print_l2 print_l3 cube table; do
  { cat tasse.sculta; printf '\n%s = %s | move(0, 0, 0)\n' "$part" "$part"; } \
    | "$SCULTA" eval --strict --out "out/$part.glb" - > /dev/null
done

# 2) Jolteon: Path-Traced Produktfoto mit HDRI
if [ "$MODE" = "final" ]; then RESX=2400; RESY=1600; SPP=384; else RESX=900; RESY=600; SPP=64; fi
sed -e "s/RESX/$RESX/; s/RESY/$RESY/; s/SPP/$SPP/; s/ENVROT/${ENVROT:-290}/; s/KEYEV/${KEYEV:-0.8}/; s/EV,/${EV:--0.6},/" szene.jolt > out/szene_render.jolt
cp holz.surface out/ 2>/dev/null || true
sed -i 's#"out/#"#g; s#"hdri/#"../hdri/#' out/szene_render.jolt
"$JOLTEON" eval --no-strict out/szene_render.jolt --out "out/tasse_$MODE.png"
echo "fertig: out/tasse_$MODE.png"
