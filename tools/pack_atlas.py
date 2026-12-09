#!/usr/bin/env python3
"""Packs the game's small clamp-mode pictures into atlas pages (res/art/atlas/*.png + atlas.json).

  1. java: ./build.sh AtlasDump keys.tsv           (every registered picture: key, file, w, h, wrap)
  2. python3 tools/pack_atlas.py keys.tsv           (writes res/art/atlas/)

What is packed: pictures drawn with clamp-to-edge whose longer side is at most MAXSIDE. Tiled (repeat) pictures, big sheets and the baked sea creatures stay bare: an atlas cannot repeat, and a big picture gains nothing.
Pages are PAGE x PAGE (1024: 4 MB of video memory each) and are filled family by family (all frames of one animation together, e.g. chr:ch0/walk_*), so the pages a scene needs are the ones it loads and
a crowd of sailors of one kind is one draw call. Every picture gets PAD pixels of its own edge copied around it, so linear filtering at the border gives exactly what clamp-to-edge gave."""
import sys, os, re, json
from PIL import Image
PAGE, PAD, MAXSIDE = 1024, 2, 512
ART = 'res/art'; OUT = f'{ART}/atlas'

class MaxRects:
    def __init__(s, w, h): s.free = [(0, 0, w, h)]; s.used = []
    def find(s, w, h):
        best = None
        for (x, y, fw, fh) in s.free:
            if w <= fw and h <= fh:
                sc = (min(fw - w, fh - h), max(fw - w, fh - h))
                if best is None or sc < best[0]: best = (sc, x, y)
        return None if best is None else (best[1], best[2])
    def place(s, x, y, w, h):
        nf = []
        for (fx, fy, fw, fh) in s.free:
            if x >= fx + fw or x + w <= fx or y >= fy + fh or y + h <= fy: nf.append((fx, fy, fw, fh)); continue
            if x > fx: nf.append((fx, fy, x - fx, fh))
            if x + w < fx + fw: nf.append((x + w, fy, fx + fw - x - w, fh))
            if y > fy: nf.append((fx, fy, fw, y - fy))
            if y + h < fy + fh: nf.append((fx, y + h, fw, fy + fh - y - h))
        # drop free rects contained in another
        out = []
        for i, a in enumerate(nf):
            if not any(i != j and b[0] <= a[0] and b[1] <= a[1] and b[0] + b[2] >= a[0] + a[2] and b[1] + b[3] >= a[1] + a[3] and (b != a or j < i) for j, b in enumerate(nf)): out.append(a)
        s.free = out; s.used.append((x, y, w, h))
    def copy(s): c = MaxRects(0, 0); c.free = list(s.free); c.used = list(s.used); return c

def family(key):
    base = key.split('/')[-1] if '/' in key else key.split(':', 1)[-1]
    return re.sub(r'[_-]?\d+$', '', base)

def group_of(key):
    p = key.split(':', 1)[0]
    if p == 'chr': return 'chr_' + key.split(':', 1)[1].split('/')[0]          # one set of pages per character
    return p

def main():
    rows = [l.rstrip('\n').split('\t') for l in open(sys.argv[1])]
    items = {}
    for key, f, w, h, wrap in rows:
        w, h, wrap = int(w), int(h), int(wrap)
        if wrap != 0 or max(w, h) > MAXSIDE or not os.path.exists(f'{ART}/{f}'): continue
        items.setdefault(group_of(key), {}).setdefault(family(key), []).append((key, f, w, h))
    os.makedirs(OUT, exist_ok=True)
    for f in os.listdir(OUT): os.remove(f'{OUT}/{f}')
    pages = []; regions = {}; npk = 0
    for g in sorted(items):
        gp = []                                                       # the pages of this group: [page dict, MaxRects]
        def new_page():
            pg = {'name': f'{g}_{len(gp)}', 'g': g, 'items': []}; gp.append([pg, MaxRects(PAGE, PAGE)]); pages.append(pg); return gp[-1]
        for fam in items[g]:                                          # families keep the order of the registry; a whole family goes on one page when it fits (first fit over the group's pages)
            fr = sorted(items[g][fam], key=lambda r: (-r[3], -r[2], r[0])); done = False
            for pg, mr in gp:
                trial = mr.copy(); pl = []; ok = True
                for it in fr:
                    pos = trial.find(it[2] + 2 * PAD, it[3] + 2 * PAD)
                    if pos is None: ok = False; break
                    trial.place(pos[0], pos[1], it[2] + 2 * PAD, it[3] + 2 * PAD); pl.append((it, pos))
                if ok: mr.free, mr.used = trial.free, trial.used; pg['items'] += pl; done = True; break
            if done: continue
            tgt = new_page()                                          # a family that fits nowhere whole: a fresh page (and more when it is longer than a page)
            for it in fr:
                pos = tgt[1].find(it[2] + 2 * PAD, it[3] + 2 * PAD)
                if pos is None: tgt = new_page(); pos = tgt[1].find(it[2] + 2 * PAD, it[3] + 2 * PAD)
                tgt[1].place(pos[0], pos[1], it[2] + 2 * PAD, it[3] + 2 * PAD); tgt[0]['items'].append((it, pos))
    meta = []
    for pi, p in enumerate(pages):
        im = Image.new('RGBA', (PAGE, PAGE), (0, 0, 0, 0))
        for (key, f, w, h), (x, y) in p['items']:
            src = Image.open(f'{ART}/{f}').convert('RGBA')
            if src.size != (w, h): src = src.resize((w, h))
            ox, oy = x + PAD, y + PAD; im.paste(src, (ox, oy))
            for k in range(PAD):                                       # the edge, extruded: what clamp-to-edge samples beyond the picture
                im.paste(src.crop((0, 0, 1, h)).resize((1, h)), (ox - 1 - k, oy)); im.paste(src.crop((w - 1, 0, w, h)), (ox + w + k, oy))
            top = im.crop((ox - PAD, oy, ox + w + PAD, oy + 1)); bot = im.crop((ox - PAD, oy + h - 1, ox + w + PAD, oy + h))
            for k in range(PAD): im.paste(top, (ox - PAD, oy - 1 - k)); im.paste(bot, (ox - PAD, oy + h + k))
            regions[key] = [pi, ox, oy, w, h]; npk += 1
        im.save(f'{OUT}/{p["name"]}.png', optimize=True)
        meta.append({'name': p['name'], 'file': f'atlas/{p["name"]}.png', 'w': PAGE, 'h': PAGE})
    json.dump({'pad': PAD, 'pages': meta, 'regions': regions}, open(f'{OUT}/atlas.json', 'w'), separators=(',', ':'))
    tot = sum(os.path.getsize(f'{OUT}/{f}') for f in os.listdir(OUT))
    bare = sum(os.path.getsize(f'{ART}/{r[1]}') for r in rows if r[0] in regions)
    print(f'{npk} pictures in {len(pages)} pages; atlas {tot // 1024} KB on disk, the bare files {bare // 1024} KB; {sum(1 for r in rows if r[0] not in regions)} pictures stay bare')

main()
