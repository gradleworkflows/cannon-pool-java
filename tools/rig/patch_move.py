"""Adds the Move tool's base hooks (MV = per-piece offsets) to the bench pages (idempotent)."""
R=[("let OFF = [0, 0], WANG = 0;","let OFF = [0, 0], WANG = 0; let MV = {}; const cloneMV = m => { const r = {}; if (m) for (const k in m) r[k] = m[k].slice(); return r; };"),
("const L = [c, s, -s, c, px - c * px + s * py, py - s * px - c * py];","const L = [c, s, -s, c, px - c * px + s * py, py - s * px - c * py]; if ((BAKE || (typeof UO === 'function' && UO())) && MV[k]) { L[4] += MV[k][0]; L[5] += MV[k][1]; }"),
("OFF = p.off.slice(); WANG = p.w; SWO = p.so.slice();","OFF = p.off.slice(); WANG = p.w; SWO = p.so.slice(); MV = cloneMV(p.mv);"),
("OFF = sv.off; WANG = sv.w; SWO = sv.so;","OFF = sv.off; WANG = sv.w; SWO = sv.so; MV = cloneMV(sv.mv);"),
("off: OFF.slice(), w: WANG, so: SWO.slice() }, main = g","off: OFF.slice(), w: WANG, so: SWO.slice(), mv: cloneMV(MV) }, main = g")]
for f in ('rig_template.html','rig_bench.html'):
    s=open(f).read()
    for a,b in R:
        if b in s: continue
        assert a in s,(f,a[:40]); s=s.replace(a,b)
    open(f,'w').write(s); print(f,'ok')
