# builds the Mallet's mortar sprites from the user's own flat drawings (res/art/wip/user/*.png) with gunforge lighting.
# run from res/art: python3 ../../tools/mallet_build.py   -> wip/mallet_barrel_new.png, wip/mallet_carriage_new.png (+ /tmp/mallet_build_comp.png)
# the drawings share one canvas; here they are scaled by K and put on a W x H game canvas (both output layers use the same canvas, bed floor at the bottom).
import sys, numpy as np, scipy.ndimage as ndi
sys.path.insert(0, '../../tools')
from gunforge import Forge
from PIL import Image

SS = 4
W, H = 192, 216
SRC = (768, 864)                                  # the cropped source (781x879) resampled to the 4x working size
U = 'wip/user/'
WOOD = np.array(Image.open('WOODS_10.jpg').convert('RGB')).astype(float)


def load(name):
    # work at the source resolution first (thin pen lines are 1-3 px there), then resample colours, alpha and line mask separately
    im = Image.open(U + name).convert('RGBA')
    a = np.array(im)
    al0 = a[..., 3] > 127
    rgb0 = a[..., :3].astype(float)
    wood = name.startswith('carriage')
    ln = rgb0.mean(2) < (46 if wood else 17)
    ln &= al0
    ln = ndi.binary_dilation(ln, iterations=1) & al0 if wood else ln
    ln_all = ndi.binary_dilation(ln, iterations=3) & al0      # also swallow the anti-aliased fringe of every pen line
    if wood:                                        # the 'WOOD' scribbles are labels for me: drop small isolated line pieces in the two text boxes
        lab, n = ndi.label(ln)
        for i, sl in enumerate(ndi.find_objects(lab)):
            ys, xs = sl; cy = (ys.start + ys.stop) / 2; cx = (xs.start + xs.stop) / 2
            area = (lab[sl] == i + 1).sum()
            if ((100 < cx < 360 and 700 < cy < 830) or (25 < cx < 100 and 490 < cy < 575)) and area < 6000:
                ln[lab == i + 1] = False
    solid = al0 & ~ln_all
    _, (iy, ix) = ndi.distance_transform_edt(~solid, return_indices=True)
    rgb0 = rgb0[iy, ix]                             # lines (and everything outside) take the colour of the nearest region
    rgb = np.array(Image.fromarray(rgb0.astype(np.uint8)).resize(SRC, Image.LANCZOS)).astype(float)
    al = np.array(Image.fromarray(a[..., 3]).resize(SRC, Image.LANCZOS)).astype(float) / 255.0
    lnr = np.array(Image.fromarray((ln * 255).astype(np.uint8)).resize(SRC, Image.BOX)).astype(float) / 255.0 > 0.25
    return rgb, al, lnr


def build(layers, wood_names=('carriage', 'hinge')):
    f = Forge(W, H, SS)
    Wp, Hp = W * SS, H * SS
    ox, oy = 0, 0
    pad = lambda arr: np.pad(arr, ((0, Hp - arr.shape[0]), (0, Wp - arr.shape[1])) + ((0, 0),) * (arr.ndim - 2))
    return f, pad


def light_layer(names, light_cfg):
    f = Forge(W, H, SS)
    Wp, Hp = W * SS, H * SS
    # draw the parts in order (later = on top); each part is a (rgb, alpha, lines, is_wood)
    parts = []
    for nm in names:
        rgb, al, ln = load(nm + '.png')
        parts.append((nm, rgb, al > 0.5, ln, nm == 'carriage'))
    return f, parts


def inflate_layer(f, nm, rgb, mask, ln, is_wood, cap):
    h, w = mask.shape
    qk = (rgb // 10).astype(int)
    key = qk[..., 0] * 400 + qk[..., 1] * 20 + qk[..., 2]
    # base volume: the union of the part is one rounded body (a cylinder for the barrel, a slab for the bed)
    dtu = ndi.distance_transform_edt(mask) / SS
    Ru = min(dtu.max(), cap)
    base = np.sqrt(np.clip(1 - (1 - np.clip(dtu, 0, Ru) / max(Ru, 1)) ** 2, 0, 1)) * Ru
    hgt = 14.0 + base * (0.28 if is_wood else 1.0)
    # sub-regions add their own small swelling (panels, straps, collars)
    labels = np.zeros(mask.shape, int); n = 0
    for k in np.unique(key[mask]):
        lab, c = ndi.label((key == k) & mask)
        labels[lab > 0] = lab[lab > 0] + n; n += c
    lum = rgb.mean(2)
    for i in range(1, n + 1):
        m = labels == i
        if m.sum() < SS * SS * 2: continue
        dt = ndi.distance_transform_edt(m) / SS
        Rs = float(np.clip(dt.max(), 0.4, 2.2))
        prof = np.sqrt(np.clip(1 - (1 - np.clip(dt, 0, Rs) / Rs) ** 2, 0, 1)) * Rs
        raise_ = 1.4 if (not is_wood and lum[m].mean() > 58) else 0.0          # lighter iron = raised straps/collar/rings
        hgt[m] += prof[m] + raise_
    # the drawn line work becomes shallow grooves
    lb = ndi.gaussian_filter(ln.astype(float), 0.8 * SS / 2)
    hgt -= 2.2 * np.clip(lb * 2.0, 0, 1) * mask
    return hgt


def barrel_height(rgb, mask, ln):
    """a true tapered cylinder: find the barrel axis from the light ring (bottom) and the light muzzle collar (top), fit the cone's width,
    and give every pixel the height of a round surface across the axis; the ring and collar stand out because they are wider; the plate
    and the ball (everything outside the cone) become separate rounded slabs in front"""
    Hp, Wp = mask.shape
    lum = rgb.mean(2)
    light = (lum > 58) & mask
    lab, n = ndi.label(ndi.binary_opening(light, iterations=16))   # opening removes the thin straps so only the ring and the collar are left
    comps = []
    for i in range(1, n + 1):
        ys, xs = np.nonzero(lab == i)
        if len(ys) > 700: comps.append((i, len(ys), xs.mean(), ys.mean()))
    ring = max(comps, key=lambda c: c[3]); col = min(comps, key=lambda c: c[3])
    c1 = np.array([ring[2], ring[3]]); c2 = np.array([col[2], col[3]])
    u = (c2 - c1) / np.linalg.norm(c2 - c1); nn = np.array([u[1], -u[0]])
    yy, xx = np.mgrid[0:Hp, 0:Wp]
    S = ((xx - c1[0]) * u[0] + (yy - c1[1]) * u[1]) / SS          # canvas px along the axis (0 at the ring centre, + towards the muzzle)
    V = ((xx - c1[0]) * nn[0] + (yy - c1[1]) * nn[1]) / SS
    def extent(m):
        ss, vv = S[m], V[m]
        return ss.min(), ss.max()
    rs0, rs1 = extent(lab == ring[0]); cs0, cs1 = extent(lab == col[0])
    # cone width measured between the ring and the collar
    bins = np.arange(np.floor(rs1 + 3), np.floor(cs0 - 3))
    vm = []; vc = []; sb = []
    for b in bins:
        m = mask & (S >= b) & (S < b + 1)
        if m.sum() < 5: continue
        v = V[m]; vm.append((v.max() - v.min()) / 2); vc.append((v.max() + v.min()) / 2); sb.append(b + 0.5)
    pw = np.polyfit(sb, vm, 1); pc = np.polyfit(sb, vc, 1)
    hwf = lambda s: np.polyval(pw, s); vcf = lambda s: np.polyval(pc, s)
    # ring and collar are wider than the cone: measure their half width per bin
    extra = np.zeros(S.shape)
    for comp, (a0, a1) in ((ring, (rs0, rs1)), (col, (cs0, cs1))):
        for b in np.arange(np.floor(a0), np.ceil(a1)):
            m = (lab == comp[0]) & (S >= b) & (S < b + 1)
            if m.sum() < 3: continue
            v = V[m]; e = max((v.max() - v.min()) / 2 - hwf(b + .5), 0)
            extra[(S >= b) & (S < b + 1)] = e
    hw = hwf(S) + extra
    inside = mask & (S >= rs0 - 14) & (S <= cs1 + 0.5) & (np.abs(V - vcf(S)) <= hw + 1.0)
    t = np.clip((V - vcf(S)) / np.maximum(hw, 1), -1, 1)
    cyl = hw * np.sqrt(1 - t * t)
    hgt = np.zeros(mask.shape)
    hgt[inside] = 14.0 + cyl[inside] + 1.3 * (light & inside)[inside]
    # everything else (the plate and ball under the ring) is a rounded slab standing in front of the cone
    rest = mask & ~inside
    dt = ndi.distance_transform_edt(rest) / SS
    Rr = 9.0
    prof = np.sqrt(np.clip(1 - (1 - np.clip(dt, 0, Rr) / Rr) ** 2, 0, 1)) * Rr
    base = 14.0 + hwf(rs0) * 0.75
    hgt[rest] = base + prof[rest]
    # pen lines are shallow grooves
    lb = ndi.gaussian_filter(ln.astype(float), 0.8 * SS / 2)
    hgt -= 1.4 * np.clip(lb * 2.0, 0, 1) * mask
    return hgt, light


def render(names, out, is_wood_layer=False, cap=30.0):
    f, parts = light_layer(names, None)
    Hp, Wp = H * SS, W * SS
    for nm, rgb, mask, ln, isw in parts:
        full = np.zeros((Hp, Wp), bool); fr = np.zeros((Hp, Wp, 3)); fl = np.zeros((Hp, Wp), bool)
        hh, ww = mask.shape
        full[:hh, :ww] = mask; fr[:hh, :ww] = rgb; fl[:hh, :ww] = ln
        # anchor: the source bottom sits at the canvas bottom (the bed floor)
        shift = Hp - hh
        full = np.roll(full, shift, 0); fr = np.roll(fr, shift, 0); fl = np.roll(fl, shift, 0)
        if nm == 'barrel':
            hg, _lt = barrel_height(fr, full, fl)
        else:
            hg = inflate_layer(f, nm, fr, full, fl, isw, cap if not isw else 40.0)
        if isw:
            tx = f.tex('METAL_iron.png', 0.0) if False else None
            yi = (f.Y * SS * 0.45).astype(int) % 256; xi = (f.X * SS * 0.45).astype(int) % 256
            g = WOOD[yi, xi] / 128.0
            alb = np.clip(WOOD[yi, xi] / 255.0 * 0.82, 0, 1)
            f.put(full, hg + 1.0 * (g.mean(2) - 1.0), alb, rough=0.9, metal=0.0)
        else:
            c = np.clip(fr / 255.0 * 1.3 + 0.02, 0, 1)
            f.put(full, hg, c, rough=0.55, metal=0.85)
    f.shade(light=(-0.50, -0.55, 0.68), bloom_k=0.5, env_k=1.0, shadow_k=0.5, ao_k=1.0, edge_k=0.3)
    f.save(out)
    return f


if __name__ == '__main__':
    render(['barrel'], 'wip/mallet_barrel_new.png')
    render(['carriage', 'hinge'], 'wip/mallet_carriage_new.png')
    car = Image.open('wip/mallet_carriage_new.png').convert('RGBA'); bar = Image.open('wip/mallet_barrel_new.png').convert('RGBA')
    bg = Image.new('RGBA', (W, H), (70, 48, 36, 255)); bg.alpha_composite(bar); bg.alpha_composite(car)
    bg.resize((W * 3, H * 3), Image.LANCZOS).save('/tmp/mallet_build_comp.png')
    print('ok')
