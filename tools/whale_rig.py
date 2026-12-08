"""Cut-out puppet for a whale sprite, the same idea as the crew (CrewRig): the picture is cut into parts hung on joints, a pose is a list of joint angles.
The whale faces right. Parts = N vertical slices of the body chained from the head (fixed) to the tail; each slice turns about its head-side spine joint,
carried by the slices in front of it, so a travelling wave of small angles gives the swim and the flukes beat hardest.
usage: whale_rig.py sheet.png outdir   (sheet = the six hand-made variations)
writes whale<k>.json (parts, joints, pose recipe), whale<k>_swim.gif and whale_swim.jpg (contact sheet)"""
import sys, json, math, numpy as np
from PIL import Image
from scipy import ndimage as nd
N, OV = 16, 3
def variants(sheet):
    im = Image.open(sheet).convert('RGBA'); a = np.array(im)[..., 3] > 20; l, n = nd.label(a); out = []
    for i, s in enumerate(nd.find_objects(l)):
        if (l[s] == i + 1).sum() > 5000: out.append((s[1].start, s[0].start, s[1].stop, s[0].stop))
    out.sort(key=lambda b: (round(b[1] / 200), b[0])); return im, out
def rig_of(spr):
    a = np.array(spr)[..., 3] > 20; H, W = a.shape; xs = np.linspace(0, W, N + 1).astype(int); mid = np.zeros(W)
    for x in range(W):
        c = np.where(a[:, x])[0]; mid[x] = (c.min() + c.max()) / 2 if len(c) else H / 2
    mid = np.convolve(np.pad(mid, 8, mode='edge'), np.ones(17) / 17, 'valid')
    parts = []
    for i in range(N):                                   # 0 = tail end ... N-1 = head
        x0 = max(0, xs[i] - (OV if i else 0)); x1 = min(W, xs[i + 1] + (OV if i < N - 1 else 0))
        parts.append(dict(name=f's{i}', x0=int(x0), x1=int(x1), jx=float(xs[i + 1]), jy=float(mid[min(W - 1, xs[i + 1] - 1)])))
    return parts, (W, H)
def pose(t, A=0.07, wave=1.1):
    """angle of each joint (rad) at stroke phase t in 0..1; i = N-1 (head) does not turn"""
    out = []
    for i in range(N):
        s = 1 - i / (N - 1)                              # 0 at the head, 1 at the tail
        env = 0.10 + 0.90 * s ** 1.5
        out.append(0.0 if i == N - 1 else A * env * math.sin(2 * math.pi * (t - wave * s)) * (1.7 if i < 2 else 1.0))
    return out
def mat(a, jx, jy):                                      # rotate by a about (jx, jy): x' = R(x - j) + j
    c, s = math.cos(a), math.sin(a); return np.array([[c, -s, jx - c * jx + s * jy], [s, c, jy - s * jx - c * jy], [0, 0, 1]])
def frame(spr, parts, ang, pad=40):
    W, H = spr.size; out = Image.new('RGBA', (W + 2 * pad, H + 2 * pad), (0, 0, 0, 0)); M = np.eye(3); src = np.array(spr)
    for i in range(N - 1, -1, -1):
        p = parts[i]; M = M @ mat(ang[i], p['jx'], p['jy']) if i < N - 1 else M
        sl = np.zeros_like(src); sl[:, p['x0']:p['x1']] = src[:, p['x0']:p['x1']]
        T = np.array([[1, 0, pad], [0, 1, pad], [0, 0, 1]]) @ M; Iv = np.linalg.inv(T)
        out.alpha_composite(Image.fromarray(sl).transform(out.size, Image.AFFINE, (Iv[0, 0], Iv[0, 1], Iv[0, 2], Iv[1, 0], Iv[1, 1], Iv[1, 2]), Image.BICUBIC))
    return out
if __name__ == '__main__':
    sheet, od = sys.argv[1], sys.argv[2]; im, bb = variants(sheet); F = 12; sh = []
    for k, b in enumerate(bb):
        spr = im.crop(b); parts, (W, H) = rig_of(spr)
        json.dump(dict(size=[W, H], slices=N, overlap=OV, parts=parts, pose=dict(amp=0.07, wave=1.1, flukeBoost=1.7)), open(f'{od}/whale{k}.json', 'w'))
        fr = [frame(spr, parts, pose(f / F)) for f in range(F)]
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (150, 190, 215, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
        g[0].save(f'{od}/whale{k}_swim.gif', save_all=True, append_images=g[1:], duration=80, loop=0); sh.append(fr)
        print(k, W, H, flush=True)
    # contact sheet: variant 3 (middle right), 6 frames
    k = 3; fr = sh[k]; w, h = fr[0].size; s = Image.new('RGB', (w * 2 // 2, h * 3 // 2 * 1), (150, 190, 215))
    cs = Image.new('RGB', (w // 2 * 2, h // 2 * 3), (150, 190, 215))
    for j in range(6):
        t = fr[j * 2].resize((w // 2, h // 2), Image.LANCZOS); cs.paste(t, ((j % 2) * (w // 2), (j // 2) * (h // 2)), t)
    cs.save(f'{od}/whale_swim.jpg', quality=82)
