# Weapon wiki data (arms)

- `arms_data.py`: researched specs and history for 66 museum firearms (a letter in the `est` field marks an estimate: L length, B barrel, C bore, W weight).
- `gen_arms.py`: run from the repo root, `python3 tools/arms/gen_arms.py`. Reads `src_sprites/`, writes `res/art/ARM_*.png`, `res/art/arms.json`, and adds `arm_*` entries to `res/art/index.json` (run it on a clean index.json: `git checkout res/art/index.json` first).
- `src_sprites/`: the cutout sprites used now (small: the chat shrank them).
- `sheets_downscaled/`: the sheets pasted back by the user, still shrunk (914 px wide). Replace with full-size exports (about 1920 px wide) and re-slice for sharp sprites.
