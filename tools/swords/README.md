# Sword sprite pipeline (photos -> game)
1. `swords_v8.py` (user's PC) downloads CC0/PD photos from Wikimedia Commons into `cc0_swords/`.
2. `intake.py` filters (size, duplicates, flat), keeps b&w.
3. `sheet.py` makes 4 numbered sheets; the user removes the backgrounds and returns them.
   (plates with several swords on a flat background: `autocut.py` cuts them automatically, holes stay open)
4. `split.py` cuts the sheets into `cut/Sxxx.png`.
5. `normalize.py` stands them upright and measures length / guard position.
6. `colorize.py` colours b&w swords by part (blade steel, guard/pommel brass/gilt/iron, grip leather).
Then: `swords.json` (stats, family, grips, year, sources) -> atlas -> weapons.json, wiki pages, smith/shop entries.

## Order the user chose (restore first)
`intake.py` -> `restore_sheets.py` (autocut + upright + colour + numbered sheets on a flat green key) -> user removes the green
-> `split.py` (cut/Sxxx.png, already coloured and upright) -> `normalize.py` (measure only; do NOT run colorize.py again).
Photos autocut cannot handle (busy background) are listed in `manual.txt`.
