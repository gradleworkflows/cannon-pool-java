#!/usr/bin/env python3
"""Swaps the port/island ground, wall, cobble, plank and ice textures (res/art/ports/tex_*.png) for the user's real CC0 maps (res/textures), keeping each file's size and alpha.
Run with python3 -I tools/retex_ports.py ; the originals are in git history."""
import os, numpy as np
from PIL import Image
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); T = os.path.join(R, 'res/textures'); P = os.path.join(R, 'res/art/ports')
M = {'S_ground_sand': ('ground/sand_patchy_1', 600), 'S_ground_dirt': ('ground/dry_dirt_gravel_1', 600), 'S_ground_rocky': ('ground/cracked_rock_1', 700), 'S_ground_stone': ('stone/rough_gravel_stone_1', 600),
     'S_ground_grass': ('ground/grass_dense_1', 500), 'S_pebbles': ('ground/muddy_gravel_1', 0.5), 'S_cobble_dark': ('ground/blue_cobble_1', 1.0), 'S_cobble_round_stones': ('ground/mossy_soil_stones_1', 0.8),
     'S_stone_wall_beige': ('stone/medieval_blocks_1', 1.0), 'S_stone_wall_dark_mossy': ('stone/mossy_weathered_stone_1', 1.0), 'S_stone_wall_mossy_light': ('stone/rubble_wall_1', 1.0), 'S_stone_blocks_grey': ('stone/plain_grey_stone_1', 0.8),
     'S_planks_a': ('wood_other/rough_planks_1', 1.0), 'S_planks_b': ('wood_other/light_planks_slanted_1', 1.0), 'S_iron_wrought': ('metal/iron_1', 0.6),
     'L_wood_planks_dark': ('wood_other/grey_planks_1', 1.0), 'L_stone_wall_rough': ('stone/rubble_wall_1', 1.0),
     'N_planks_dark_a': ('wood/weathered_2', 1.0), 'N_planks_dark_nails': ('wood_other/grey_riveted_planks_1', 1.0), 'N_planks_grey': ('wood_other/grey_planks_1', 1.0), 'N_planks_vertical': ('wood_other/light_planks_slanted_1', 1.0, True),
     'N_cobble_grey': ('ground/blue_cobble_1', 1.0), 'N_cobble_alley': ('ground/mossy_soil_stones_1', 0.8), 'N_cobble_small': ('stone/rough_gravel_stone_1', 0.7), 'N_rubble_wall': ('stone/rubble_wall_1', 1.0),
     'N_stone_rough_grey': ('stone/plain_grey_stone_1', 0.8), 'N_sand_b': ('ground/sand_1', 0.7), 'N_pavers_mossy': ('stone/mossy_weathered_stone_1', 0.9), 'ice_a': ('ice/blue_ice_1', 1.0), 'ice_b': ('ice/ice_cracked_1', 1.0)}
def src(path):
    for e in ('.jpg', '.png'):
        if os.path.exists(os.path.join(T, path + e)): return Image.open(os.path.join(T, path + e)).convert('RGB')
    raise SystemExit('missing ' + path)
for name, spec in M.items():
    f = os.path.join(P, 'tex_%s.png' % name); o = Image.open(f); W, H = o.size; im = src(spec[0]); rot = len(spec) > 2
    if rot: im = im.rotate(90, expand=True)
    z = spec[1]
    if z > 5:                                                      # a ground strip: a mirrored 2x2 tile of a piece of the map at ~z px, so it repeats in both directions
        m = np.asarray(im.resize((z, z), Image.LANCZOS)); reps = -(-W // z); full = np.concatenate([m] * reps, 1)[:H if H <= z else z, :W]    # the maps repeat by themselves along x
        if full.shape[0] < H: full = np.concatenate([full] * (-(-H // full.shape[0])), 0)[:H]
        full = full.astype(float); wy = (np.sin(np.pi * np.arange(H) / H) ** 2)[:, None, None]; full = full * wy + np.roll(full, H // 2, 0) * (1 - wy)      # and join top to bottom
        out = Image.fromarray(np.clip(full, 0, 255).astype(np.uint8))
    else:                                                          # a tile or wall: a crop of the map (fraction z of its size) at the file's aspect, scaled to the file's size
        s = im.size[0]; cw = int(s * z); ch = int(cw * H / W)
        if ch > s: ch = s; cw = int(ch * W / H)
        out = im.crop(((s - cw) // 2, (im.size[1] - ch) // 2, (s - cw) // 2 + cw, (im.size[1] - ch) // 2 + ch)).resize((W, H), Image.LANCZOS)
    if z > 5:                                                      # keep the ground strips close to the colour the shader was tuned for
        oa = np.asarray(o.convert('RGB'), float).reshape(-1, 3).mean(0); na = np.asarray(out, float).reshape(-1, 3).mean(0)
        out = Image.fromarray(np.clip(np.asarray(out, float) * ((oa / np.maximum(na, 1)) ** 0.7), 0, 255).astype(np.uint8))
    if o.mode == 'RGBA': out = out.convert('RGBA'); out.putalpha(o.getchannel('A'))
    out.save(f, optimize=True); print(name, (W, H))
