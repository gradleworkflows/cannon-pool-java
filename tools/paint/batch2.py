import cv2, numpy as np, os
from headmix import *
from beard import *
from crew import fade_bottom
RAG = {'cap': [(12, 10), (22, 2), (40, 0), (58, 6), (62, 18), (50, 20), (40, 25), (28, 29), (18, 32), (6, 40), (2, 34), (8, 22)]}
HAIRSIDE = {'cap': [(12, 34), (28, 36), (30, 58), (18, 64), (8, 54)]}
ROOT = {'cap': ([(38, 50), (46, 55), (56, 57), (62, 54)], 51), 'ch5': ([(40, 54), (48, 60), (58, 62), (66, 57)], 54)}
BLOND = (105, 158, 192)
def rag_color(im, poly, hue, sat, val):
    m = poly_mask(im.shape, poly, 1.2) * (im[..., 3] / 255.0)
    h = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV_FULL).astype(np.float32); v0 = h[..., 2]
    t = h.copy(); t[..., 0] = hue * 255 / 360; t[..., 1] = np.clip(sat * 255, 0, 255); t[..., 2] = np.clip(v0 * val * 1.35, 0, 255)   # keep the folds, new colour
    rgb = cv2.cvtColor(t.astype(np.uint8), cv2.COLOR_HSV2BGR_FULL).astype(np.float32)
    out = im[..., :3] * (1 - m[..., None]) + rgb * m[..., None]; return np.dstack([np.clip(out, 0, 255).astype(np.uint8), im[..., 3]])
CH5_HAIR = [(14, 24), (58, 24), (58, 78), (14, 78)]
CH5_BEARD = [(48, 40), (66, 38), (82, 42), (84, 50), (80, 66), (64, 68), (52, 60), (46, 50)]
def hair2(im, poly, target, strength=0.95, lthr=128, lsoft=28):
    """like hair_color but only on the dark pixels inside the polygon (hair, stubble), not the skin around them"""
    lab = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32); L = lab[..., 0]
    m = poly_mask(im.shape, poly, 1.2) * (1 - cloth_mask(im)) * (im[..., 3] / 255.0) * strength * np.clip((lthr - L) / lsoft, 0, 1)
    tgt = cv2.cvtColor(np.uint8([[target]]), cv2.COLOR_BGR2LAB).astype(np.float32)[0, 0]; mean = (L * m).sum() / max(1e-6, m.sum())
    lab[..., 0] = L + m * ((tgt[0] - mean) * 0.8); lab[..., 1] = lab[..., 1] * (1 - m) + tgt[1] * m; lab[..., 2] = lab[..., 2] * (1 - m) + tgt[2] * m
    return np.dstack([cv2.cvtColor(np.clip(lab, 0, 255).astype(np.uint8), cv2.COLOR_LAB2BGR), im[..., 3]])
def smooth_skin(im, amount, hid='cap'):
    if amount <= 0: return im
    sm = cv2.bilateralFilter(im[..., :3], 5, 28, 3); m = skin_mask(im, hid) * (1 - poly_mask(im.shape, BEARD[hid], 1.5)) * amount
    out = im[..., :3] * (1 - m[..., None]) + sm * m[..., None]; return np.dstack([out.astype(np.uint8), im[..., 3]])
def make(base, name, rag, beard=None, hair=BLOND, grey_all=False, braid=None, tone_a=(10, 2), seed=1, pal_target=None, warp_b=None, young=0.0, **kw):
    h = load(base); h = fade_bottom(h, 10)
    if warp_b: h = warp(h, warp_b)
    h = smooth_skin(h, young)
    if base == 'cap':
        h = rag_color(h, RAG['cap'], *rag); h = hair_color(h, 'cap', hair, 0.95, HAIRSIDE['cap']); h = hair_color(h, 'cap', hair, 0.95, BEARD['cap'])
    else:
        h = recolor_cloth(h, rag[0], rag[1], rag[2], 0.5); h = hair2(h, CH5_HAIR, hair, 0.95, 62, 24); h = hair2(h, CH5_BEARD, hair, 0.95, 98, 26)
    h = tone(h, base, *tone_a)
    if beard:
        root, cx = ROOT[base]; pal = sample_pal(h, (CH5_BEARD if base == 'ch5' else BEARD[base]), 12, seed, smax=beard.pop('smax', None)); extra = beard.pop('extra', None)
        if extra: extra = extra(pal)
        h, _ = long_beard(h, root, cx, pal=pal, seed=seed, extra=extra, **beard)
    os.makedirs('/tmp/paint/heads', exist_ok=True); cv2.imwrite('/tmp/paint/heads/%s.png' % name, h); return h
def plaits_fn(specs):
    def mk(pal):
        def extra(lay, al, P, rng):
            for sp in specs: plait(lay, al, P, rng, pal=pal, **sp)
        return extra
    return mk
if __name__ == '__main__':
    HEADS = []
    # old man: grey, very long, two plaits with gold rings
    h = load('cap'); h = fade_bottom(h, 10); h = tone(h, 'cap', -2, 0)
    pal = sample_pal(h, BEARD['cap'], 12, 2, smax=0.25)
    def old_extra(lay, al, P, rng):
        plait(lay, al, P, rng, 49.5, 86, 50, 6.4, pal, [0.03, 0.34, 0.66, 0.97], sway=1.0, lean=0.08); plait(lay, al, P, rng, 57.5, 84, 38, 5.6, pal, [0.04, 0.48, 0.93], sway=-0.8, lean=0.1)
    out, _ = long_beard(h, ROOT['cap'][0], 52, L=40, taper=0.55, lean=0.05, pal=pal, seed=5, wave=1.5, canvas_L=62, extra=old_extra); cv2.imwrite('/tmp/paint/heads/b2_old.png', out)
    B = {}
    PL, DB, GO, AS = (150, 190, 215), (105, 158, 192), (100, 152, 180), (108, 150, 182)
    B['b2_medium'] = make('cap', 'b2_medium', (5, .75, .55), dict(L=14, taper=.5, lean=.1), seed=2, hair=DB, tone_a=(10, 6), warp_b=[(66, 40, 8, 3, 1.5), (62, 34, 7, 1.5, -1)], young=.6)
    B['b2_long'] = make('cap', 'b2_long', (45, .12, 1.0), dict(L=32, taper=.62, lean=.12, wave=2.2, belly=.28), seed=3, hair=PL, tone_a=(16, 3), warp_b=[(58, 29, 8, 2, -1.5), (50, 44, 10, -2.5, 0)], young=.3)
    B['b2_fork'] = make('cap', 'b2_fork', (190, .6, .8), dict(L=34, taper=.45, fork=7, lean=.05), seed=4, hair=GO, tone_a=(6, 8), warp_b=[(48, 54, 10, -2, 1), (62, 58, 8, 1, 2)], young=.5)
    B['b2_vlong'] = make('cap', 'b2_vlong', (0, 0, .12), dict(L=64, taper=.62, lean=.3, wave=3.2, belly=.32, clumps=9), seed=5, hair=AS, tone_a=(-6, 4), warp_b=[(66, 41, 7, -2.5, -1), (50, 44, 9, 2.5, 0)], young=.6)
    B['b2_point'] = make('cap', 'b2_point', (28, .6, .5), dict(L=22, taper=.8, lean=.12), seed=6, hair=DB, tone_a=(12, 2), warp_b=[(66, 40, 8, 3.5, 2), (62, 60, 8, -2.5, 0)], young=.2)
    B['b2_short'] = make('cap', 'b2_short', (130, .6, .45), None, seed=7, hair=GO, tone_a=(4, 10), warp_b=[(66, 41, 6, -1.5, 0)], young=.9)
    B['b2_braid'] = make('cap', 'b2_braid', (215, .7, .7), dict(L=22, taper=.5, canvas_L=70, extra=plaits_fn([dict(x=53, y=66, length=34, w=5.2, rings=[.08, .5, .95], sway=.7, lean=.06)])), seed=8, hair=PL, tone_a=(8, 4), warp_b=[(58, 29, 8, 1.5, -1.5), (62, 60, 8, 1, 2.5)], young=.4)
    B['b2_fork2'] = make('cap', 'b2_fork2', (22, .9, .85), dict(L=24, taper=.5, fork=5), seed=9, hair=GO, tone_a=(14, 8), warp_b=[(66, 36, 5, 1, 0), (64, 41, 6, 2, 1.5)], young=.5)
    B['b2_vlong2'] = make('cap', 'b2_vlong2', (0, 0, .35), dict(L=52, taper=.6, lean=.28, wave=2.8, belly=.3, clumps=9), seed=10, hair=DB, tone_a=(2, 5), warp_b=[(56, 16, 9, 0, -2), (50, 46, 10, -2.5, 0)], young=.4)
    names = ['b2_old', 'b2_medium', 'b2_long', 'b2_fork', 'b2_vlong', 'b2_point', 'b2_short', 'b2_braid', 'b2_fork2', 'b2_vlong2']
    tiles = []
    for n in names:
        im = cv2.imread('/tmp/paint/heads/%s.png' % n, -1); bg = np.full((200, 120, 3), (92, 80, 70), np.uint8); a = im[..., 3:] / 255.; hh, ww = im.shape[:2]
        bg[:hh, :ww] = (im[..., :3] * a + bg[:hh, :ww] * (1 - a)).astype(np.uint8); cv2.putText(bg, n[3:], (2, 194), 0, 0.4, (255, 255, 255), 1); tiles.append(cv2.resize(bg, None, fx=2.5, fy=2.5, interpolation=cv2.INTER_CUBIC))
    cv2.imwrite('/tmp/paint/heads2.png', np.vstack([np.hstack(tiles[:5]), np.hstack(tiles[5:])]))
