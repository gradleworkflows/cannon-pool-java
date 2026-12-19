"""The Legend of Qdar Coast: red hair, a long braided beard with silver rings set with obsidian, one milky blind eye."""
import cv2, numpy as np
from headmix import *
from beard import *
from crew import fade_bottom
RED = [(18, 30, 98), (26, 46, 140), (34, 64, 172), (42, 82, 196), (54, 102, 212), (16, 26, 74), (30, 54, 156), (24, 40, 120)]
RED_BGR = (34, 62, 172)
def crop_bottom(im, pad=3):
    ys = np.nonzero(im[..., 3] > 8)[0]; return im[:ys.max() + 1 + pad]
def blind_eye(im, cx, cy, rx=4.0, ry=2.5, scar_pts=None):
    """a milky, clouded eye and a pale scar through it, painted at 4x"""
    S4 = 4; big = cv2.resize(im, None, fx=S4, fy=S4, interpolation=cv2.INTER_CUBIC); rgb = big[..., :3].astype(np.float32)
    m = np.zeros(big.shape[:2], np.float32); cv2.ellipse(m, (int(cx * S4), int(cy * S4)), (int(rx * S4), int(ry * S4)), -8, 0, 360, 1, -1, cv2.LINE_AA); m = cv2.GaussianBlur(m, (0, 0), 1.2)
    yy, xx = np.mgrid[0:big.shape[0], 0:big.shape[1]].astype(np.float32); d = np.clip(1 - (((xx - cx * S4) / (rx * S4)) ** 2 + ((yy - cy * S4) / (ry * S4)) ** 2), 0, 1)
    milk = np.array([186, 196, 192], np.float32) * (0.78 + 0.3 * d[..., None]) + 0   # cloudy white-blue, lit in the middle
    rgb = rgb * (1 - m[..., None] * 0.92) + milk * m[..., None] * 0.92
    pup = np.zeros(big.shape[:2], np.float32); cv2.circle(pup, (int((cx + .6) * S4), int(cy * S4)), int(1.0 * S4), 1, -1, cv2.LINE_AA); pup = cv2.GaussianBlur(pup, (0, 0), 1.6) * 0.35
    rgb = rgb * (1 - pup[..., None]) + np.array([95, 100, 98], np.float32) * pup[..., None]
    lid = np.zeros(big.shape[:2], np.float32); cv2.ellipse(lid, (int(cx * S4), int((cy - ry * 0.95) * S4)), (int(rx * 1.1 * S4), int(ry * 0.6 * S4)), -8, 180, 360, 1, 1, cv2.LINE_AA)
    lid = cv2.GaussianBlur(lid, (0, 0), 1.3) * 0.7; rgb = rgb * (1 - lid[..., None]) + np.array([40, 52, 80], np.float32) * lid[..., None]        # the upper lid's shadow
    if scar_pts:
        sc = np.zeros(big.shape[:2], np.float32); pts = np.array([(int(x * S4), int(y * S4)) for x, y in scar_pts], np.int32).reshape(-1, 1, 2)
        cv2.polylines(sc, [pts], False, 1, int(1.0 * S4), cv2.LINE_AA); sc = cv2.GaussianBlur(sc, (0, 0), 1.1)
        edge = cv2.GaussianBlur(sc, (0, 0), 3.0) - sc * 0.6
        rgb = rgb * (1 - np.clip(edge, 0, 1)[..., None] * 0.35) + np.array([120, 120, 190], np.float32) * np.clip(edge, 0, 1)[..., None] * 0.0      # a faint shadow around the ridge
        rgb = rgb * (1 - sc[..., None] * 0.85) + np.array([150, 150, 205], np.float32) * sc[..., None] * 0.8                                         # the pale ridge
    out = np.dstack([np.clip(rgb, 0, 255).astype(np.uint8), big[..., 3]]); return cv2.resize(out, (im.shape[1], im.shape[0]), interpolation=cv2.INTER_AREA)
def freckles(im, hid, n=90, seed=3, region=((52, 22), (76, 50))):
    r = np.random.RandomState(seed); out = im[..., :3].astype(np.float32); sm = skin_mask(im, hid)
    layer = np.zeros(im.shape[:2], np.float32)
    for _ in range(n):
        x, y = r.randint(region[0][0], region[1][0]), r.randint(region[0][1], region[1][1]); layer[y, x] = r.uniform(.25, .6)
    layer = cv2.GaussianBlur(layer, (0, 0), 0.55) * 3.2 * sm
    out = out * (1 - layer[..., None] * .5) + np.array([60, 105, 160], np.float32) * layer[..., None] * .5; return np.dstack([np.clip(out, 0, 255).astype(np.uint8), im[..., 3]])
def legend_head():
    h = load('ch0'); h = fade_bottom(h, 10)
    h = tone(h, 'ch0', 16, 10); h = freckles(h, 'ch0'); h = hair_color(h, 'ch0', RED_BGR, 0.98)
    h = blind_eye(h, 67.5, 31.0, scar_pts=[(61, 19), (63.8, 25.5), (65.6, 31), (68.6, 37.5), (71.4, 44.5)])
    # long red hair from the back of the skull, over the shoulders
    h, _ = long_beard(h, [(31, 16), (28, 28), (29, 40), (35, 48)], 34, L=34, taper=.35, lean=-.22, belly=.1, pal=RED, seed=11, wave=1.6, ramp=9, clumps=6, canvas_L=40); h = crop_bottom(h)
    # the beard: sideburns, cheek, jaw
    h, _ = long_beard(h, [(44, 36), (50, 42), (58, 48), (67, 51), (76, 51)], 62, L=26, taper=.3, lean=.16, belly=.22, pal=RED, seed=12, wave=1.4, ramp=7, clumps=8, canvas_L=40); h = crop_bottom(h)
    # moustache over the lip
    h, _ = long_beard(h, [(67, 44.5), (76, 45.5)], 72, L=4.2, taper=.25, lean=.35, belly=0, pal=RED, seed=13, n=60, ramp=2, clumps=3, thick=(1.0, 1.6), canvas_L=8); h = crop_bottom(h)
    # the loose beard gathers into three plaits
    def extra(lay, al, P, rng):
        for x, ln, w, rg, sw, ln_ in [(52.5, 52, 4.8, [.2, .52, .84], 1.2, .0), (61, 66, 5.2, [.12, .4, .68, .95], -1.0, .04), (69.5, 46, 4.6, [.3, .65, .97], 1.0, .08)]:
            plait(lay, al, P, rng, x, 83, ln, w, RED, rg, sway=sw, lean=ln_, style='obsidian')
    h, _ = long_beard(h, [(44, 58), (52, 62), (62, 63), (72, 58)], 61, L=24, taper=.45, lean=.08, belly=.1, pal=RED, seed=14, wave=1.4, ramp=8, clumps=7, canvas_L=90, extra=extra); h = crop_bottom(h)
    return h
if __name__ == '__main__':
    h = legend_head(); cv2.imwrite('/tmp/paint/heads/b2_legend.png', h); print(h.shape)
    bg = np.full(h.shape[:2] + (3,), (92, 80, 70), np.uint8); a = h[..., 3:] / 255.; f = (h[..., :3] * a + bg * (1 - a)).astype(np.uint8)
    cv2.imwrite('/tmp/paint/legend_head.png', cv2.resize(f, None, fx=6, fy=6, interpolation=cv2.INTER_CUBIC))
