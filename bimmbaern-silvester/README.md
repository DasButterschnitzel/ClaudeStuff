# Bimmbärn – Jahreswechsel 2026/2027

Zwei zusammengehörige Motive, je 4:5 (1080 × 1350) und 9:16 (1080 × 1920), in `out/`.

**Idee:** „Guten Rutsch“ wörtlich genommen. An Silvester sausen die Bären auf der Bimmbärn-Rutsche
Richtung 2027, an Neujahr kommen sie durch die 0 der 2027 im Bällebad an. Gleiche Rutsche, gleiche
Jahrmarkt-Leuchtschrift, gleiche Schwimmringe – einmal bei Nacht, einmal bei Sonnenaufgang.

Szenen: `src/rutsch.py` und `src/neues.py` (Blender als Python-Modul `bpy` 5.3, Cycles),
Bausteine in `src/lib.py`, Himmel in `src/plate.py`, Finish und Wappen in `src/post.py` / `src/final.py`.

## Animierte Postkarten

`out/bimmbaern_silvester_animiert_9x16.mp4` und `out/bimmbaern_neujahr_animiert_9x16.mp4`:
14,25 s, 1080 × 1920, 24 fps, H.264 + AAC, rund −14 LUFS. Bild und Schnitt liegen auf dem Takt der Musik.

- `src/alib.py` Animationsbausteine, `src/sched.py` Timing Silvester, `src/sky_r.py` Feuerwerkshimmel
- `src/anim_r.py` (Silvester) und `src/anim_n.py` (Neujahr): `anim_X.py <Skalierung> <Samples> <Bilder> <Ordner> [Threads]`
- `src/vpost.py` Leuchten und Wappen, `src/mix.py` Tonmischung, `src/blink.py` Blinzel-Texturen
- `src/clipcheck.py` prüft, ob ein Schwimmring in Rutsche, Ziffer oder Nachbarring steckt

**Nicht im Repo**, weil lizenziert (Envato, Lizenz beim Verein) und dieses Repo öffentlich ist:
Schrift „Velvety Retro“ (`work/velvety.otf`) und „Fireworks Backgrounds“ (`fw/Fireworks 1–4.jpg`),
dazu die Musik „New Year Countdown Funk Party“ (WavebeatsMusic) und „Big Band Party“ (PremiumBeat) sowie die
Effekte „Fireworks Grand Finale With Crowd“, „Slide Whistle Down“ und „Cartoon Pop Up Effects Pack“.
Zum Neu-Rendern beides neben die Skripte legen, dazu die Bären als PNG in `tex/`.
