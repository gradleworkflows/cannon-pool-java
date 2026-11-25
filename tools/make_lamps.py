#!/usr/bin/env python3
"""Sprites for the oil lamp (standing) and the ship's hanging lamp; registers them as furniture (Furn_oil_lamp, Furn_hanging_lamp)."""
import json, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SS = 4
def layer(w, h): return Image.new('RGBA', (w * SS, h * SS), (0, 0, 0, 0))
def noise(rng, w, h, cx, cy):
    g = rng.random((cy, cx)); ys = np.arange(h) * cy / h; xs = np.arange(w) * cx / w
    y0 = ys.astype(int); x0 = xs.astype(int); t = lambda v: v * v * (3 - 2 * v); fy = t(ys - y0)[:, None]; fx = t(xs - x0)[None, :]
    y1 = (y0 + 1) % cy; x1 = (x0 + 1) % cx
    return (g[y0][:, x0] * (1 - fx) + g[y0][:, x1] * fx) * (1 - fy) + (g[y1][:, x0] * (1 - fx) + g[y1][:, x1] * fx) * fy
RNG = np.random.default_rng(5)
def brass_ramp(v):
    """0..1 -> brass colour: dark umber, deep bronze, brass, bright gold, pale highlight"""
    stops = [(0.0, (46, 28, 12)), (0.25, (104, 68, 24)), (0.5, (176, 128, 46)), (0.75, (226, 182, 84)), (1.0, (255, 240, 190))]
    out = np.zeros(v.shape + (3,))
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        m = (v >= a) & (v <= b); t = ((v - a) / (b - a))[..., None]; out = np.where(m[..., None], np.array(ca) + (np.array(cb) - np.array(ca)) * t, out)
    return out
def brass_tex(w, h):
    """brushed, lathe-turned brass: fine rings along the piece, a little tarnish and pitting"""
    rows = noise(RNG, 4, h, 1, max(8, h // 3)); fine = RNG.random((h, 1)) * 0.5 + 0.5 * noise(RNG, w, h, 8, max(8, h // 2))
    tarn = noise(RNG, w, h, 5, 5) * 0.6 + noise(RNG, w, h, 14, 14) * 0.4; pit = (RNG.random((h, w)) < 0.004) * 0.5
    return np.clip(0.55 + 0.25 * (fine - 0.5) + 0.2 * (rows[:, :1] - 0.5) - 0.16 * (tarn - 0.5) - pit, 0, 1)
def metal(mask, light, dark, vertical=False):
    """fill a mask with textured brass shaded as a cylinder: bright band left of centre, a rim light, dark on the right edge"""
    w, h = mask.size; xs = np.linspace(0, 1, w)[None, :]
    k = 0.42 + 0.75 * np.exp(-((xs - 0.3) / 0.14) ** 2) + 0.18 * np.exp(-((xs - 0.8) / 0.05) ** 2) - 0.5 * np.clip((xs - 0.72) / 0.28, 0, 1) ** 1.5
    tx = brass_tex(w, h); v = np.clip((tx - 0.5) * 0.9 + np.broadcast_to(k, (h, w)) * 0.8, 0, 1)
    im = Image.fromarray(np.clip(brass_ramp(v), 0, 255).astype(np.uint8), 'RGB').convert('RGBA'); im.putalpha(mask); return im
def part(base, shape_fn, light, dark, bbox):
    m = Image.new('L', base.size, 0); shape_fn(ImageDraw.Draw(m)); x0, y0, x1, y1 = [int(v * SS) for v in bbox]
    cut = m.crop((x0, y0, x1, y1)); fill = metal(cut, light, dark); base.alpha_composite(fill, (x0, y0))
BR_L, BR_D = (246, 214, 120), (120, 82, 30)
def glass(base, poly, tint, alpha, hl=True):
    ov = Image.new('RGBA', base.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov); d.polygon([(x * SS, y * SS) for x, y in poly], fill=tint + (alpha,))
    base.alpha_composite(ov)
def flame(base, cx, cy, h, w):
    ov = Image.new('RGBA', base.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
    def drop(scale, col):
        pts = [(cx, cy - h * scale), (cx + w * 0.55 * scale, cy - h * 0.35 * scale), (cx + w * 0.5 * scale, cy), (cx, cy + h * 0.12 * scale), (cx - w * 0.5 * scale, cy), (cx - w * 0.55 * scale, cy - h * 0.35 * scale)]
        d.polygon([(x * SS, y * SS) for x, y in pts], fill=col)
    drop(1.0, (255, 150, 40, 255)); drop(0.78, (255, 205, 80, 255)); drop(0.5, (255, 244, 200, 255))
    base.alpha_composite(ov.filter(ImageFilter.GaussianBlur(SS * 0.5)))
def finish(base, W, H, name):
    im = base.resize((W, H), Image.LANCZOS); im.save(os.path.join(R, 'res/art/OBJ_furn_%s.png' % name)); im.save(os.path.join(R, 'res/furniture/%s.png' % name)); return im
def oil_lamp():
    W, H = 140, 220; b = layer(W, H)
    part(b, lambda d: d.rounded_rectangle([x * SS for x in (30, 196, 110, 218)], radius=8 * SS, fill=255), BR_L, BR_D, (30, 196, 110, 218))      # foot
    part(b, lambda d: d.rectangle([x * SS for x in (62, 160, 78, 198)], fill=255), BR_L, BR_D, (62, 160, 78, 198))                                # stem
    part(b, lambda d: d.ellipse([x * SS for x in (56, 172, 84, 188)], fill=255), BR_L, BR_D, (56, 172, 84, 188))                                  # knop
    glass(b, [(70 + 44 * np.cos(t), 140 + 32 * np.sin(t)) for t in np.linspace(0, 2 * np.pi, 40)], (236, 190, 90), 215)                            # amber oil reservoir
    glass(b, [(70 + 44 * np.cos(t), 134 + 26 * np.sin(t)) for t in np.linspace(np.pi, 2 * np.pi, 20)], (255, 244, 210), 90)
    part(b, lambda d: d.rectangle([x * SS for x in (48, 104, 92, 116)], fill=255), BR_L, BR_D, (48, 104, 92, 116))                                # collar
    part(b, lambda d: d.rectangle([x * SS for x in (56, 94, 84, 106)], fill=255), BR_L, BR_D, (56, 94, 84, 106))                                  # burner
    chim = [(56, 98), (50, 74), (46, 54), (52, 34), (58, 18), (82, 18), (88, 34), (94, 54), (90, 74), (84, 98)]
    flame(b, 70, 92, 62, 26)
    glass(b, chim, (214, 228, 240), 70)                                                                                                            # glass chimney
    ov = Image.new('RGBA', b.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov); d.line([(58 * SS, 30 * SS), (54 * SS, 60 * SS), (58 * SS, 90 * SS)], fill=(255, 255, 255, 120), width=2 * SS); b.alpha_composite(ov)
    return finish(b, W, H, 'oil_lamp')
def hanging_lamp():
    W, H = 120, 220; b = layer(W, H); ov = Image.new('RGBA', b.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
    d.ellipse([x * SS for x in (50, 2, 70, 22)], outline=(70, 66, 62, 255), width=3 * SS)                                                          # ring
    for y in range(20, 50, 8): d.ellipse([x * SS for x in (55, y, 65, y + 10)], outline=(80, 76, 72, 255), width=2 * SS)                            # chain links
    b.alpha_composite(ov)
    part(b, lambda d: d.polygon([(x * SS, y * SS) for x, y in ((60, 50), (86, 70), (34, 70))], fill=255), BR_L, BR_D, (34, 50, 86, 70))            # cap
    body = [(38, 70), (82, 70), (92, 160), (28, 160)]
    flame(b, 60, 150, 70, 30)
    glass(b, body, (226, 236, 244), 60)
    ov = Image.new('RGBA', b.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
    for x0, x1 in ((38, 28), (82, 92)): d.line([(x0 * SS, 70 * SS), (x1 * SS, 160 * SS)], fill=(200, 160, 70, 255), width=3 * SS)                  # brass uprights
    d.line([(60 * SS, 70 * SS), (60 * SS, 160 * SS)], fill=(200, 160, 70, 160), width=2 * SS)
    b.alpha_composite(ov)
    part(b, lambda d: d.polygon([(x * SS, y * SS) for x, y in ((24, 160), (96, 160), (84, 190), (36, 190))], fill=255), BR_L, BR_D, (24, 160, 96, 190))   # cup
    part(b, lambda d: d.polygon([(x * SS, y * SS) for x, y in ((50, 190), (70, 190), (60, 216))], fill=255), BR_L, BR_D, (50, 190, 70, 216))         # finial
    return finish(b, W, H, 'hanging_lamp')
def candle():
    W, H = 96, 240; b = layer(W, H)
    part(b, lambda d: d.rounded_rectangle([x * SS for x in (14, 218, 82, 238)], radius=7 * SS, fill=255), BR_L, BR_D, (14, 218, 82, 238))
    part(b, lambda d: d.polygon([(x * SS, y * SS) for x, y in ((38, 160), (58, 160), (62, 218), (34, 218))], fill=255), BR_L, BR_D, (34, 160, 62, 218))
    part(b, lambda d: d.ellipse([x * SS for x in (32, 184, 64, 202)], fill=255), BR_L, BR_D, (32, 184, 64, 202))
    part(b, lambda d: d.polygon([(x * SS, y * SS) for x, y in ((24, 142), (72, 142), (60, 162), (36, 162))], fill=255), BR_L, BR_D, (24, 142, 72, 162))
    wax = np.linspace(0, 1, 28 * SS)[None, :]; wk = 0.78 + 0.22 * np.exp(-((wax - 0.3) / 0.2) ** 2) - 0.25 * np.clip((wax - 0.75) / 0.25, 0, 1)
    wc = (np.broadcast_to(np.array([246, 236, 206])[None, None, :], (86 * SS, 28 * SS, 3)) * wk[..., None]); wim = Image.fromarray(np.clip(wc, 0, 255).astype(np.uint8), 'RGB').convert('RGBA')
    wm = Image.new('L', wim.size, 0); ImageDraw.Draw(wm).rounded_rectangle([0, 0, 28 * SS - 1, 86 * SS + 40], radius=5 * SS, fill=255); wim.putalpha(wm); b.alpha_composite(wim, (34 * SS, 58 * SS))
    ov = Image.new('RGBA', b.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov); d.polygon([(x * SS, y * SS) for x, y in ((38, 58), (58, 58), (62, 70), (34, 70))], fill=(255, 250, 230, 255)); d.line([(48 * SS, 58 * SS), (48 * SS, 46 * SS)], fill=(30, 22, 18, 255), width=2 * SS); b.alpha_composite(ov)
    flame(b, 48, 40, 40, 16)
    return finish(b, W, H, 'candle')
candle(); oil_lamp(); hanging_lamp()
fj = json.load(open(os.path.join(R, 'res/furniture/furniture.json')))
fj['items']['oil_lamp'] = {"file": "oil_lamp.png", "src_w": 140, "src_h": 220, "w": 11.0, "h": 17.3, "anchor": "bottom"}
fj['items']['hanging_lamp'] = {"file": "hanging_lamp.png", "src_w": 120, "src_h": 220, "w": 12.0, "h": 22.0, "anchor": "top"}
json.dump(fj, open(os.path.join(R, 'res/furniture/furniture.json'), 'w'), indent=1)
p = os.path.join(R, 'res/art/index.json'); ix = json.load(open(p))
ix['OBJ_ART']['Furn_oil_lamp'] = {"w": 140, "h": 220, "ox": 70.0, "oy": 220.0, "file": "OBJ_furn_oil_lamp.png"}
ix['OBJ_ART']['Furn_hanging_lamp'] = {"w": 120, "h": 220, "ox": 60.0, "oy": 0.0, "file": "OBJ_furn_hanging_lamp.png"}
json.dump(ix, open(p, 'w'), indent=1)
