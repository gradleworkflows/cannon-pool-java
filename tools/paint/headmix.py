"""headmix.py - new faces from the existing painted heads: warp the shape, change skin tone, hair and cloth colour, add grey, scars and dirt, keeping the painted detail.
usage: python3 headmix.py  ->  /tmp/paint/heads/*.png and /tmp/paint/heads_variants.png"""
import numpy as np, cv2, os
from gritty import fbm
ART = '/home/claude/cannon-pool-java/res/art/'
def load(i): return cv2.imread(ART + ('captain/p_head.png' if i == 'cap' else 'chars/%s/p_head.png' % i), cv2.IMREAD_UNCHANGED)
# regions in head pixels (rough polygons; the colour tests inside them do the fine work)
HAIR = {
 'cap': [(10,10),(20,2),(40,0),(58,6),(62,18),(50,20),(40,25),(26,32),(16,45),(6,60),(0,52)],
 'ch0': [(22,12),(30,2),(50,0),(62,8),(60,22),(48,30),(40,28),(30,36),(24,30)],
 'ch3': [(22,14),(32,2),(52,0),(68,6),(72,18),(56,21),(44,27),(34,34),(28,46),(14,60),(10,52),(14,40)],
 'ch7': [(24,14),(34,3),(56,2),(72,10),(74,22),(60,24),(46,28),(38,36),(30,50),(18,62),(12,52),(18,40)],
 'ch2': [(10,40),(20,34),(30,40),(36,60),(22,72),(8,62)], 'ch5': [(8,40),(18,34),(30,40),(38,66),(20,74),(4,60)],
 'ch4': [], 'ch6': [],
}
BEARD = {'cap': [(26,36),(44,40),(58,42),(64,52),(60,62),(44,62),(32,52)], 'ch5': [(36,40),(54,42),(66,46),(70,56),(62,66),(46,64),(38,54)], 'ch0': [(40,38),(54,40),(64,44),(70,50),(68,58),(56,58),(46,52)]}
def poly_mask(shape, P, blur=1.2):
    m = np.zeros(shape[:2], np.uint8)
    if P: cv2.fillPoly(m, [np.array(P, np.int32)], 255)
    return cv2.GaussianBlur(m.astype(np.float32) / 255, (0, 0), blur)
def hsv(im): return cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV_FULL).astype(np.float32)
def cloth_mask(im):
    """saturated blue / green / violet cloth (the bandanas): not skin or hair hues"""
    h = hsv(im); hue = h[..., 0] * 360 / 255; s = h[..., 1] / 255
    return np.clip((s - 0.07) * 8, 0, 1) * ((hue > 70) & (hue < 300)).astype(np.float32)
def recolor_cloth(im, hue_to, sat=1.0, val=1.0, sat_min=0.0):
    m = cloth_mask(im); h = hsv(im); h[..., 0] = np.where(m > 0.05, hue_to * 255 / 360, h[..., 0]); h[..., 1] = np.clip(np.maximum(h[..., 1] * (1 + (sat - 1) * m), sat_min * 255 * m), 0, 255); h[..., 2] = np.clip(h[..., 2] * (1 + (val - 1) * m), 0, 255)
    out = cv2.cvtColor(h.astype(np.uint8), cv2.COLOR_HSV2BGR_FULL); return np.dstack([out, im[..., 3]])
def lab_shift(im, mask, dL=0, da=0, db=0, gL=1.0):
    lab = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32); m = mask[..., None]
    lab = lab + m * np.array([dL, da, db], np.float32); lab[..., 0] = np.where(mask > 0, 128 + (lab[..., 0] - 128) * (1 + (gL - 1) * mask) + 0 * mask, lab[..., 0]) if gL != 1.0 else lab[..., 0]
    out = cv2.cvtColor(np.clip(lab, 0, 255).astype(np.uint8), cv2.COLOR_LAB2BGR); return np.dstack([out, im[..., 3]])
def skin_mask(im, hid):
    alpha = im[..., 3].astype(np.float32) / 255; cl = cloth_mask(im); hair = poly_mask(im.shape, HAIR.get(hid, []), 1.5)
    return np.clip(alpha * (1 - cl) * (1 - hair), 0, 1)
def tone(im, hid, dL=0, warm=0, gL=1.0): return lab_shift(im, skin_mask(im, hid), dL, 0.5 * warm, warm, gL)
def hair_color(im, hid, target_bgr, strength=1.0, key=None):
    """recolour hair / beard: the luminance structure stays, the colour goes to the target"""
    P = (HAIR.get(hid, []) if key is None else key); m = poly_mask(im.shape, P, 1.5) * (1 - cloth_mask(im)) * (im[..., 3] / 255.0) * strength
    lab = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32); tgt = cv2.cvtColor(np.uint8([[target_bgr]]), cv2.COLOR_BGR2LAB).astype(np.float32)[0, 0]
    L = lab[..., 0]; mean = (L * m).sum() / max(1e-6, m.sum()); lab[..., 0] = L + m * ((tgt[0] - mean) * 0.8 + 0)  # shift brightness toward the target
    lab[..., 1] = lab[..., 1] * (1 - m) + tgt[1] * m; lab[..., 2] = lab[..., 2] * (1 - m) + tgt[2] * m
    out = cv2.cvtColor(np.clip(lab, 0, 255).astype(np.uint8), cv2.COLOR_LAB2BGR); return np.dstack([out, im[..., 3]])
def grey(im, poly, amount=0.8, lift=40):
    m = poly_mask(im.shape, poly, 1.5) * (im[..., 3] / 255.0) * amount; lab = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32)
    lab[..., 1] = lab[..., 1] * (1 - m) + 128 * m; lab[..., 2] = lab[..., 2] * (1 - m) + 128 * m; lab[..., 0] = np.clip(lab[..., 0] + m * lift, 0, 255)
    out = cv2.cvtColor(lab.astype(np.uint8), cv2.COLOR_LAB2BGR); return np.dstack([out, im[..., 3]])
def warp(im, bumps):
    """bumps = [(x, y, radius, dx, dy)]: the picture around (x, y) is pushed by (dx, dy), smoothly; the outline moves with it"""
    h, w = im.shape[:2]; pad = 6; big = cv2.copyMakeBorder(im, pad, pad, pad, pad, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); H, W = big.shape[:2]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32); mx, my = xx.copy(), yy.copy()
    for (x, y, r, dx, dy) in bumps:
        wgt = np.exp(-(((xx - x - pad) ** 2 + (yy - y - pad) ** 2) / (2 * (r / 1.6) ** 2))); mx -= dx * wgt; my -= dy * wgt
    out = cv2.remap(big, mx, my, cv2.INTER_CUBIC, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0)); return out[pad:pad + h, pad:pad + w] if True else out
def scar(im, pts, strength=0.6, seed=0):
    m = np.zeros(im.shape[:2], np.float32); cv2.polylines(m, [np.round(np.array(pts, np.float32) * 4).astype(np.int32)], False, 1.0, 4, cv2.LINE_AA) if False else None
    big = np.zeros((im.shape[0] * 4, im.shape[1] * 4), np.float32); cv2.polylines(big, [np.round(np.array(pts, np.float32) * 4).astype(np.int32)], False, 1.0, 4, cv2.LINE_AA); m = cv2.resize(big, (im.shape[1], im.shape[0]), interpolation=cv2.INTER_AREA)
    m = np.clip(m * 1.6, 0, 1) * strength * (im[..., 3] / 255.0); b = im[..., :3].astype(np.float32); pink = np.array([120, 110, 190], np.float32)   # BGR: a pale pink-red line
    out = b * (1 - m[..., None] * 0.8) + pink * m[..., None] * 0.8; shadow = cv2.GaussianBlur(m, (0, 0), 1.0) * 0.5; out *= (1 - shadow[..., None] * 0.5)
    return np.dstack([np.clip(out, 0, 255).astype(np.uint8), im[..., 3]])
def dirt(im, amount=0.3, seed=0):
    n = fbm(im.shape[0], im.shape[1], 6, 4, seed); n2 = fbm(im.shape[0], im.shape[1], 1.6, 2, seed + 3); m = np.clip((n - 0.5) * 3, 0, 1) * (im[..., 3] / 255.0) * amount
    b = im[..., :3].astype(np.float32) * (1 - m[..., None] * np.array([0.35, 0.28, 0.2], np.float32)); b *= (1 + (n2[..., None] - 0.5) * amount * 0.4)
    return np.dstack([np.clip(b, 0, 255).astype(np.uint8), im[..., 3]])
def rim_fix(im):
    return im
