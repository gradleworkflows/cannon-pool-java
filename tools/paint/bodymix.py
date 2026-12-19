import cv2, numpy as np
def hsv(im): return cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV).astype(np.float32)
def back(h, a): 
    h[..., 0] %= 180; return np.dstack([cv2.cvtColor(np.clip(h, 0, 255).astype(np.uint8), cv2.COLOR_HSV2BGR), a])
def recolor(im, hue, sat=1.0, val=1.0, zone=None, smin=0.0, vmax=0.66):
    """Recolour coloured cloth (not the bright shirt, not metal) inside zone=(y0,y1) fractions."""
    h = hsv(im); a = im[..., 3]; H, W = a.shape
    s = h[..., 1] / 255; v = h[..., 2] / 255
    m = np.clip((s - 0.28) * 10, 0, 1) * np.clip((vmax - v) * 8, 0, 1) * (a > 0)
    y = np.arange(H)[:, None] / H; x = np.arange(W)[None, :] / W
    skin = np.zeros((H, W), np.float32)
    cv2.fillPoly(skin, [(np.array([(.40, 0), (.82, 0), (.82, .24), (.66, .52), (.54, .30), (.42, .14)]) * [W, H]).astype(np.int32)], 1)
    m = m * (1 - cv2.GaussianBlur(skin, (0, 0), 1.5))
    if zone:
        m = m * np.clip((y - zone[0]) * 25, 0, 1) * np.clip((zone[1] - y) * 25, 0, 1)
    m = cv2.GaussianBlur(m.astype(np.float32), (0, 0), 0.8)
    h[..., 0] = h[..., 0] * (1 - m) + (hue / 2) * m
    h[..., 1] = np.clip(np.maximum(h[..., 1] * (1 + (sat - 1) * m), smin * 255 * m), 0, 255)
    h[..., 2] = np.clip(h[..., 2] * (1 + (val - 1) * m), 0, 255)
    return back(h, a)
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
