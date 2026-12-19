import cv2, numpy as np
def hsv(im): return cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV).astype(np.float32)
def back(h, a): 
    h[..., 0] %= 180; return np.dstack([cv2.cvtColor(np.clip(h, 0, 255).astype(np.uint8), cv2.COLOR_HSV2BGR), a])
import json, os
def lasso(shape, polys, feather=1.0):
    """polys: list of [(x,y),...] in 0..1 fractions of the piece. Returns a soft 0..1 mask."""
    H, W = shape[:2]; m = np.zeros((H, W), np.float32)
    for p in polys: cv2.fillPoly(m, [(np.array(p) * [W, H]).astype(np.int32)], 1)
    return cv2.GaussianBlur(m, (0, 0), feather) if feather else m
def overlay(im, keep=(), only=(), scale=4):
    """Show lasso areas on the piece: red = kept untouched, green = only this is recoloured."""
    H, W = im.shape[:2]; bg = np.full((H, W, 3), (80, 70, 60), np.float32); a = im[..., 3:] / 255.
    f = im[..., :3] * a + bg * (1 - a)
    for polys, col in ((keep, (0, 0, 255)), (only, (0, 255, 0))):
        if len(polys): k = lasso(im.shape, polys, 0)[..., None] * 0.45; f = f * (1 - k) + np.array(col, np.float32) * k
    return cv2.resize(f.astype(np.uint8), None, fx=scale, fy=scale, interpolation=cv2.INTER_NEAREST)
LASSO = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'lasso.json'))) if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'lasso.json')) else {}
def recolor(im, hue, sat=1.0, val=1.0, zone=None, smin=None, vmax=None, piece=None, layer='vest', sth=None):
    if smin is None: smin = 0.32 if (piece in LASSO and layer == 'vest') else 0.0
    if vmax is None: vmax = 0.92 if layer == 'sash' else 0.66
    if sth is None: sth = 0.08 if (layer == 'sash' or piece in LASSO) else 0.28
    """Recolour coloured cloth (not the bright shirt, not metal) inside zone=(y0,y1) fractions."""
    h = hsv(im); a = im[..., 3]; H, W = a.shape
    s = h[..., 1] / 255; v = h[..., 2] / 255
    m = np.clip((s - sth) * 10, 0, 1) * np.clip((vmax - v) * 8, 0, 1) * (a > 0)
    y = np.arange(H)[:, None] / H; x = np.arange(W)[None, :] / W
    skin = np.zeros((H, W), np.float32)
    cv2.fillPoly(skin, [(np.array([(.40, 0), (.82, 0), (.82, .24), (.66, .52), (.54, .30), (.42, .14)]) * [W, H]).astype(np.int32)], 1)
    m = m * (1 - cv2.GaussianBlur(skin, (0, 0), 1.5))
    if zone:
        m = m * np.clip((y - zone[0]) * 25, 0, 1) * np.clip((zone[1] - y) * 25, 0, 1)
    L = LASSO.get(piece, {}).get(layer, {}) if piece else {}
    if L.get('keep'): m = m * (1 - lasso(im.shape, L['keep'], 0.8))
    if L.get('only'): m = m * lasso(im.shape, L['only'], 0.8)
    m = cv2.GaussianBlur(m.astype(np.float32), (0, 0), 0.8)
    r = h.copy(); r[..., 0] = hue / 2
    r[..., 1] = np.clip(np.maximum(h[..., 1] * sat, smin * 255), 0, 255)
    r[..., 2] = np.clip(h[..., 2] * val, 0, 255)
    rgb = cv2.cvtColor(np.clip(r, 0, 255).astype(np.uint8), cv2.COLOR_HSV2BGR).astype(np.float32)  # blend in RGB: no hue fringes
    out = im[..., :3].astype(np.float32) * (1 - m[..., None]) + rgb * m[..., None]
    return np.dstack([np.clip(out, 0, 255).astype(np.uint8), a])
def dye_shirt(im, tint, amt=0.5):
    h = hsv(im); a = im[..., 3]
    m = ((h[..., 1] / 255 < 0.35) & (h[..., 2] / 255 > 0.55) & (a > 0)).astype(np.float32); m = cv2.GaussianBlur(m, (0, 0), 1)[..., None] * amt
    out = im[..., :3].astype(np.float32) * (1 - m) + np.array(tint, np.float32) * m * (im[..., :3].astype(np.float32).mean(2, keepdims=True) / 200)
    return np.dstack([np.clip(out, 0, 255).astype(np.uint8), a])
def wear(im, n=14, seed=1):
    r = np.random.RandomState(seed); a = im[..., 3]; H, W = a.shape; out = im.copy(); f = out[..., :3].astype(np.float32)
    layer = np.zeros((H, W), np.float32)
    for _ in range(n):
        x, y = r.randint(8, W - 8), r.randint(10, H - 10); cv2.ellipse(layer, (x, y), (r.randint(2, 6), r.randint(1, 3)), r.randint(0, 180), 0, 360, 1, -1)
    layer = cv2.GaussianBlur(layer, (0, 0), 1.0) * (a > 0)
    f *= (1 - 0.35 * layer[..., None]); out[..., :3] = np.clip(f, 0, 255).astype(np.uint8); return out
