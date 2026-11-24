"""One sheet with every gun that has art: python3 tools/make_spritesheet.py out.png [cols] — layers art0, art, art2, art3 stacked at their pivots, all turned muzzle-left, each fitted to a cell with its name."""
import re, json, os, sys
from PIL import Image, ImageDraw, ImageFont
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, '..'); ART = os.path.join(ROOT, 'res', 'art')
idx = json.load(open(os.path.join(ART, 'index.json')))['CANNON_ART']; src = open(os.path.join(ROOT, 'src', 'cp', 'Data.java')).read()
guns = []
for m in re.finditer(r'C\((\d+),\s*"([^"]+)"', src):
    seg = src[m.end():m.end() + 1800].split('\n')[0]; arts = {k: (re.search(k + r'\s*=\s*"([^"]+)"', seg) or [None, None])[1] for k in ('art0', 'art', 'art2', 'art3')}
    em = re.search(r'c\.emin\s*=\s*([-\d.]+)', seg); ex = re.search(r'c\.emax\s*=\s*([-\d.]+)', seg)
    lo, hi = (float(em.group(1)) if em else 0.0), (float(ex.group(1)) if ex else 0.0)
    if arts['art']: guns.append((int(m.group(1)), m.group(2), arts, 0.0 if arts['art'] == 'mallet' else min(max(0.0, lo), hi) if (em or ex) else 0.0))
def compose(arts, elev=0.0):
    A = idx[arts['art']]; layers = []
    for k in ('art0', 'art', 'art2', 'art3'):
        if arts[k] and arts[k] in idx:
            e = idx[arts[k]]; ox, oy = (e['px'] - e['bx'], e['py'] - e['by']) if (k == 'art' and 'bx' in e) else (0, 0)     # the barrel sits where the carriage's trunnion is, as in GfxShip
            im = Image.open(os.path.join(ART, e['file'])).convert('RGBA'); pxx, pyy = e['px'] - ox, e['py'] - oy
            if k == 'art' and elev and e['mx'] < e['px']:                                                   # a gun fixed at an elevation (Pumhart, Dardanelles, Mons Meg) is shown at it, turned about its trunnion
                R = int(max(im.width, im.height) * 1.6); big = Image.new('RGBA', (2 * R, 2 * R), (0, 0, 0, 0)); big.alpha_composite(im, (int(R - pxx), int(R - pyy)))
                im = big.rotate(-elev, resample=Image.BICUBIC, center=(R, R)); pxx, pyy = R, R
            layers.append((im, pxx, pyy))
    x0 = min(-px for im, px, py in layers); y0 = min(-py for im, px, py in layers); x1 = max(im.width - px for im, px, py in layers); y1 = max(im.height - py for im, px, py in layers)
    W, H = int(x1 - x0) + 2, int(y1 - y0) + 2; out = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    for im, px, py in layers: out.alpha_composite(im, (int(round(-px - x0)), int(round(-py - y0))))
    if A['mx'] > A['px']: out = out.transpose(Image.FLIP_LEFT_RIGHT)                                   # a few old sprites are drawn muzzle-right
    return out.crop(out.getbbox())
def main(path, cols=4):
    CW, CH, LB, PAD = 300, 128, 22, 10; rows = (len(guns) + cols - 1) // cols
    W, H = cols * (CW + PAD) + PAD, rows * (CH + LB + PAD) + PAD + 40
    sheet = Image.new('RGB', (W, H), (30, 34, 41)); d = ImageDraw.Draw(sheet)
    try: ft = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed.ttf', 12); fh = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf', 18)
    except Exception: ft = fh = ImageFont.load_default()
    d.text((PAD + 4, 10), 'Cannon Pool - %d guns drawn so far' % len(guns), fill=(226, 214, 186), font=fh)
    for i, (n, name, arts, elev) in enumerate(guns):
        c, r = i % cols, i // cols; x = PAD + c * (CW + PAD); y = 40 + PAD + r * (CH + LB + PAD)
        d.rectangle([x, y, x + CW, y + CH + LB], fill=(46, 52, 62), outline=(70, 78, 92)); g = compose(arts, elev)
        s = min((CW - 16) / g.width, (CH - 12) / g.height); g2 = g.resize((max(1, int(g.width * s)), max(1, int(g.height * s))), Image.LANCZOS)
        sheet.paste(g2, (x + (CW - g2.width) // 2, y + (CH - g2.height) // 2), g2); d.text((x + 6, y + CH + 4), '%d  %s' % (n, name), fill=(214, 218, 226), font=ft)
    sheet.quantize(96, dither=Image.Dither.NONE).save(path, optimize=True); print(path, W, H, len(guns), os.path.getsize(path))
if __name__ == '__main__': main(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 4)
