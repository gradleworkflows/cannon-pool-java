"""Height-field relief painter for the gun sprites: draw masks, add them as relief, light them from the upper left and get an RGBA sprite.
Lighting is done at 2x on a smoothed height field, with a cavity darkening (ambient occlusion), a cast shadow from raised edges and a soft specular, then averaged down, so fine engraving keeps its edges without jagged stairs."""
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, zoom
rng = np.random.default_rng(1586)
def blur(a, r): return gaussian_filter(np.asarray(a, np.float32), r)
def noise(h, w, sc, amp=1.0):
    n = rng.random((h // sc + 2, w // sc + 2)).astype(np.float32)
    return np.asarray(Image.fromarray(n, 'F').resize((w, h), Image.BICUBIC)) * amp
def mask_of(draw_fn, w, h):
    im = Image.new('F', (w, h), 0); d = ImageDraw.Draw(im); draw_fn(d); return np.asarray(im)
def lit(H, base, alpha, spec=0.14, amb=0.42, k=1.0, ao=0.05, shadow=0.10):
    h, w = H.shape; H2 = zoom(H, 2, order=3); A2 = np.clip(zoom(alpha, 2, order=1), 0, 1); B2 = zoom(base, (2, 2, 1), order=1)
    gy, gx = np.gradient(H2)
    nx, ny, nz = -gx * k * 2, -gy * k * 2, np.ones_like(H2); l = np.sqrt(nx * nx + ny * ny + nz * nz); nx /= l; ny /= l; nz /= l
    L = np.array([-0.5, -0.62, 0.62]); L /= np.linalg.norm(L)
    d = np.clip(nx * L[0] + ny * L[1] + nz * L[2], 0, 1)
    hv = L + np.array([0, 0, 1.0]); hv /= np.linalg.norm(hv); sp = np.clip(nx * hv[0] + ny * hv[1] + nz * hv[2], 0, 1) ** 24 * spec
    cav = np.clip((gaussian_filter(H2, 8) - H2) * ao, 0, 0.5)                               # hollows are darker
    cast = np.clip((np.roll(np.roll(H2, 4, 0), 4, 1) - H2 - 3) * shadow, 0, 0.45)           # a raised edge to the upper left throws a shadow
    I = (amb + (1 - amb) * 1.15 * d)[..., None] * (1 - cav - cast)[..., None]
    rgb = np.clip(B2 * I + 255 * sp[..., None], 0, 255)
    out = np.dstack([rgb, A2 * 255]).reshape(h, 2, w, 2, 4).mean(axis=(1, 3))
    out[..., :3] = np.where(out[..., 3:4] > 0, np.dstack([ (rgb * A2[..., None]).reshape(h, 2, w, 2, 3).sum(axis=(1, 3)) / np.maximum(A2.reshape(h, 2, w, 2).sum(axis=(1, 3)), 1e-3)[..., None] ]), 0)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
