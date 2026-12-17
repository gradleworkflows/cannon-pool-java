# Weapon wiki data (arms)

- `arms_data.py`: researched specs and history for 66 museum firearms (a letter in the `est` field marks an estimate: L length, B barrel, C bore, W weight).
- `gen_arms.py`: run from the repo root, `python3 tools/arms/gen_arms.py`. Reads `src_sprites/`, writes `res/art/ARM_*.png`, `res/art/arms.json`, and adds `arm_*` entries to `res/art/index.json` (run it on a clean index.json: `git checkout res/art/index.json` first).
- `src_sprites/`: the cutout sprites in use (up to 1000 px wide): the 1920 px photos from `fetch_67_hires.py` masked with the user cutouts (matched by colour). long_gun_32 is still the 950 px version, long_gun_23 is not used.
- `sheets_downscaled/`: the sheets pasted back by the user, still shrunk (914 px wide). Replace with full-size exports (about 1920 px wide) and re-slice for sharp sprites.
