// ======== ANIMATOR PRO: a timeline dock with a curve editor, limb dragging on the figure, auto-key, undo/redo,
// flowing in-betweens, sword-path trails, slow motion and a "play exactly what gets baked" preview.
// Appended to the bench page (inject_pro.py); it only wraps the animator functions above, it never changes the file format
// (a per-key "ease" is the one optional extra, and the baker simply ignores keys it does not know).
(function () {
  const PRO = { follow: true, loop: true, speed: 1, baked: false, trail: true, sel: null, clip: null, ver: 0, yr: null, vis: { head: 1, torso: 1, armN: 1, armF: 1, thighN: 1, thighF: 1, bootN: 1, bootF: 1, handN: 1, handF: 1, bx: 0, by: 0, sw: 0 }, hot: null };
  const COLS = { head: '#f2c14e', torso: '#ff7b7b', armN: '#4fd1c5', armF: '#2b8f87', thighN: '#8ab4ff', bootN: '#b78cff', thighF: '#4f6fb5', bootF: '#7e5bb5', handN: '#f4a98a', handF: '#b97a60', bx: '#9be37a', by: '#d6e37a', sw: '#ffffff' };
  const CHS = PK.map(k => ({ id: k, name: NAMES[k], col: COLS[k], get: K => K.a[k], set: (K, v) => { K.a[k] = v; } })).concat([
    { id: 'bx', name: 'Body fwd', col: COLS.bx, get: K => K.off[0], set: (K, v) => { K.off[0] = v; } },
    { id: 'by', name: 'Body down', col: COLS.by, get: K => K.off[1], set: (K, v) => { K.off[1] = v; } },
    { id: 'sw', name: 'Sword', col: COLS.sw, get: K => K.w, set: (K, v) => { K.w = v; } }]);
  // older libraries have no wrist angles: straight
  const fixLib = () => LIB.forEach(A => A.keys.forEach(k => PK.forEach(p => { if (!isFinite(k.a[p])) k.a[p] = 0; })));
  fixLib();
  const c01 = v => Math.max(0, Math.min(1, v)), r1 = v => Math.round(v * 10) / 10;

  // ---------- in-betweens. 'flow' runs a smooth curve THROUGH the keys (no stop at every key); a key at a peak stays a peak.
  // ---------- baked frames: evenly spaced by default; a segment can ask for its own number of frames (quick snaps need more)
  const nearIdx = (ts, t) => { let b = 0; ts.forEach((q, i) => { if (Math.abs(q - t) < Math.abs(ts[b] - t)) b = i; }); return b; };
  function segFrames(A, i) { return A.keys[i].f || Math.max(1, Math.round((A.keys[i + 1].t - A.keys[i].t) * (Math.max(2, A.n) - 1))); }
  function frameTimes(A) {
    const K = A.keys, N = Math.max(2, A.n), ts = []; if (!K.some(k => k.f)) { for (let i = 0; i < N; i++) ts.push(i / (N - 1)); return ts; }
    for (let i = 0; i < K.length - 1; i++) { const m = segFrames(A, i); for (let q = 0; q < m; q++) ts.push(K[i].t + (K[i + 1].t - K[i].t) * q / m); } ts.push(1); return ts;
  }
  const easeU = (m, u) => m === 'linear' ? u : m === 'out' ? 1 - Math.pow(1 - u, 3) : m === 'in' ? u * u * u : m === 'hold' ? 0 : u * u * (3 - 2 * u);
  function tang(K, i, get) {
    if (i <= 0 || i >= K.length - 1) return 0; const h0 = K[i].t - K[i - 1].t, h1 = K[i + 1].t - K[i].t; if (h0 <= 0 || h1 <= 0) return 0;
    const d0 = (get(K[i]) - get(K[i - 1])) / h0, d1 = (get(K[i + 1]) - get(K[i])) / h1; if (d0 * d1 <= 0) return 0;
    const w1 = 2 * h1 + h0, w2 = h1 + 2 * h0; return (w1 + w2) / (w1 / d0 + w2 / d1);
  }
  function herm(K, i, t, get) {
    const a = K[i], b = K[i + 1], h = b.t - a.t, s = h > 0 ? c01((t - a.t) / h) : 1, s2 = s * s, s3 = s2 * s, ya = get(a), yb = get(b), ma = tang(K, i, get) * h, mb = tang(K, i + 1, get) * h;
    return (2 * s3 - 3 * s2 + 1) * ya + (s3 - 2 * s2 + s) * ma + (-2 * s3 + 3 * s2) * yb + (s3 - s2) * mb;
  }
  const so0 = Q => (Q.so || [0, 0])[0], so1 = Q => (Q.so || [0, 0])[1];
  function evalNew(A, t) {
    const K = A.keys; let i = 0; while (i + 2 < K.length && t > K[i + 1].t) i++; const a = K[i], b = K[Math.min(i + 1, K.length - 1)], m = a.e || A.ease || 'smooth';
    if (m === 'flow' && b !== a) { const r = { a: {}, off: [0, 0], w: 0, so: [0, 0] }; PK.forEach(k => r.a[k] = herm(K, i, t, Q => Q.a[k])); r.off = [herm(K, i, t, Q => Q.off[0]), herm(K, i, t, Q => Q.off[1])]; r.w = herm(K, i, t, Q => Q.w); r.so = [herm(K, i, t, so0), herm(K, i, t, so1)]; return r; }
    const u = easeU(m, b.t > a.t ? c01((t - a.t) / (b.t - a.t)) : 1), L = (x, y) => x + (y - x) * u, sa = a.so || [0, 0], sb = b.so || [0, 0];
    const r = { a: {}, off: [L(a.off[0], b.off[0]), L(a.off[1], b.off[1])], w: L(a.w, b.w), so: [L(sa[0], sb[0]), L(sa[1], sb[1])] }; PK.forEach(k => r.a[k] = L(a.a[k], b.a[k])); return r;
  }
  evalAnim = function (A, t) {
    if (BAKE && PRO.bt) t = PRO.bt[Math.max(0, Math.min(PRO.bt.length - 1, Math.round(t * (PRO.bt.length - 1))))];   // the baker asks for frame f of n: give it that frame's time
    else if (!BAKE && ED.playing && PRO.baked && A === curA()) { const ts = frameTimes(A); t = ts[nearIdx(ts, t)]; }   // play only the poses that get baked
    return evalNew(A, t);
  };
  if (![].some.call($('aEase').options, o => o.value === 'flow')) $('aEase').insertBefore(new Option('flow (smooth through the keys)', 'flow'), $('aEase').firstChild);
  const newBtn = $('aNew').onclick; $('aNew').onclick = () => { newBtn(); const A = curA(); if (A) { A.ease = 'flow'; $('aEase').value = 'flow'; save(); } };
  // per-key easing travels in the export as keys[].ease
  const _exp = exportLib; exportLib = function () { const o = JSON.parse(_exp()); LIB.forEach((A, i) => A.keys.forEach((k, j) => { if (k.e) o.animations[i].keys[j].ease = k.e; if (k.f) o.animations[i].keys[j].framesToNext = k.f; })); return JSON.stringify(o, null, 1); };
  const _imp = importLib; importLib = function (txt) { _imp(txt); const o = JSON.parse(txt); o.animations.forEach((A, i) => A.keys.forEach((k, j) => { if (LIB[i] && k.ease) LIB[i].keys[j].e = k.ease; if (LIB[i] && k.framesToNext) LIB[i].keys[j].f = k.framesToNext; })); window.importLib = importLib; fixLib(); selectAnim(Math.min(ED.cur, LIB.length - 1)); histFlushSoon(); };
  window.importLib = importLib; window.exportLib = exportLib;

  // the baker: frames at the times above, each frame reports its time (the game picks the frame nearest to the attack's progress)
  const _ba = window.bakeAnim; window.bakeAnim = (idx, bs) => { const A = LIB[idx], ts = frameTimes(A), n0 = A.n; PRO.bt = ts; A.n = ts.length; try { const r = _ba(idx, bs); r.forEach((f, i) => f.t = Math.round(ts[i] * 10000) / 10000); return r; } finally { A.n = n0; PRO.bt = null; } };

  // ---------- undo / redo (every edit is one step; a drag counts once)
  const H = { st: [], i: -1, timer: 0, busy: false };
  function histPush() { H.timer = 0; const s = JSON.stringify(LIB); if (H.i >= 0 && H.st[H.i].lib === s) return; H.st.length = H.i + 1; H.st.push({ lib: s, cur: ED.cur, selK: ED.selK, t: ED.t }); if (H.st.length > 150) H.st.shift(); H.i = H.st.length - 1; }
  function histFlush() { if (H.timer) { clearTimeout(H.timer); histPush(); } }
  function histFlushSoon() { clearTimeout(H.timer); H.timer = setTimeout(histPush, 350); }
  const _save = save; save = function () { _save(); PRO.ver++; if (!H.busy) histFlushSoon(); };
  function restore(s) {   // undo changes the animations, never which one you are looking at
    H.busy = true; const cur = ED.cur, sk = ED.selK; LIB = JSON.parse(s.lib); fillSel(); const c = Math.max(0, Math.min(cur, LIB.length - 1)); if (LIB.length) { selectAnim(c); if (sk >= 0 && sk < LIB[c].keys.length) selectKey(sk); }
    _save(); PRO.ver++; H.busy = false;
  }
  const undo = () => { histFlush(); if (H.i > 0) { H.i--; restore(H.st[H.i]); } }, redo = () => { histFlush(); if (H.i < H.st.length - 1) { H.i++; restore(H.st[H.i]); } };

  // ---------- the dock
  const css = document.createElement('style');
  css.textContent = '#pro{position:sticky;bottom:0;z-index:20;background:var(--panel);border:1px solid var(--line);display:flex;flex-direction:column;gap:6px;padding:8px 10px;box-shadow:0 -6px 18px rgba(0,0,0,.35)}' +
    '#pro .row{display:flex;flex-wrap:wrap;gap:6px;align-items:center}#pro select{background:var(--bg);color:var(--fg);border:1px solid var(--line);font:12px var(--mono);padding:4px}' +
    '#pro .ro{color:var(--fg);font-variant-numeric:tabular-nums;min-width:26ch}#pro .sp{flex:1}#proC{width:100%;height:170px;display:block;background:#161c21;border:1px solid var(--line);touch-action:none}' +
    '#proH{color:var(--muted);font-size:11px;line-height:1.4}#pro .ch{border-left:4px solid var(--c)}#pro.min #proC,#pro.min .r2,#pro.min #proH,#pro.min #proS{display:none}canvas#cv{width:min(100%,calc((100vh - var(--dockh,330px) - 64px)*1.4474))}h1{font-size:18px!important}.sub{display:none}body{padding-block:8px!important}#pro.help #proH{display:block}#proH{display:none}#proS{color:var(--muted);font-size:11px}';
  document.head.appendChild(css);
  const dock = document.createElement('div'); dock.id = 'pro';
  dock.innerHTML = '<div class="row"><button id="pPlay">Play</button><button id="pLoop" aria-pressed="true" title="Loop the preview (L)">Loop</button><button id="pBaked" aria-pressed="false" title="Play only the frames that get baked (B)">Baked frames</button>' +
    '<button id="pTrail" aria-pressed="true" title="Draw the path of the sword tip and hand (T)">Path</button><button id="pOnion" aria-pressed="false" title="Ghosts of the keys (O)">Ghosts</button><button id="pFol" aria-pressed="true" title="Dragging the near wrist on the figure turns the sword with it">Sword follows wrist</button>' +
    '<span class="hint">Speed</span><button data-sp="0.1">0.1x</button><button data-sp="0.25">0.25x</button><button data-sp="0.5">0.5x</button><button data-sp="1" aria-pressed="true">1x</button><span class="ro" id="pRo"></span><span class="sp"></span>' +
    '<button id="pUndo" title="Ctrl+Z">Undo</button><button id="pRedo" title="Ctrl+Y">Redo</button><button id="pSave">Save file</button><button id="pLoad">Load file</button><button id="pHelp">Help</button><button id="pMin">Hide</button><input type="file" id="pFile" accept=".json,application/json" style="display:none"></div>' +
    '<canvas id="proC"></canvas>' +
    '<div class="row r2"><button id="pAdd" title="K">+ Key here</button><button id="pDel" title="Delete">Delete key</button><button id="pCopy" title="Ctrl+C">Copy key</button><button id="pPaste" title="Ctrl+V">Paste key</button><button id="pSwap">Swap near/far</button><button id="pClose" title="Make the last key equal the first, so it loops">Last = first</button><button id="pOpen">First = last</button>' +
    '<span class="hint">Easing to next key</span><select id="pEase"><option value="">(animation default)</option><option value="flow">flow</option><option value="smooth">smooth</option><option value="linear">linear</option><option value="out">fast then slow</option><option value="in">slow then fast</option><option value="hold">hold (step)</option></select>' +
    '<span class="hint">Frames to next key</span><input type="number" id="pFr" min="1" max="60" style="width:56px" title="How many baked frames between this key and the next. More frames = smoother fast snaps."><button id="pFrA" title="Back to automatic">auto</button><select id="pStance"><option value="">Set this key to...</option><option value="guard">guard stance</option><option value="idle">idle stance</option></select></div>' +
    '<div class="row r2" id="pChs"></div>' +
    '<div id="proS">Drag limbs on the figure (Alt+drag = body) &middot; drag dots on the curves &middot; drag the orange END pin to change the length &middot; drag diamonds to retime &middot; double-click the timeline to add a key &middot; Space plays &middot; Help lists everything</div><div id="proH">Timeline (in seconds): drag the orange END pin to make the animation longer or shorter (the keys before it keep their time; Shift = finer steps), click or drag to scrub, drag a diamond to retime a key, double-click to add a key. Curves: Shift-click a channel name to see only that one; drag a dot up or down (Shift = steps of 5). On the figure: drag any limb to turn it (Ctrl = 5 degree steps), Alt+drag moves the body. Editing between keys makes a key automatically. Keys: Space play, K key, Del delete, Left/Right step a frame, Shift+Left/Right jump a key, Ctrl+Z/Y undo/redo, Ctrl+C/V copy/paste key.</div>';
  document.querySelector('.wrap').appendChild(dock);
  const C = $('proC'), cx = C.getContext('2d'); let CW = 300, CH = 200, dpr = 1;
  const chs = $('pChs'); CHS.forEach(ch => { const b = document.createElement('button'); b.className = 'ch'; b.style.setProperty('--c', ch.col); b.textContent = ch.name; b.setAttribute('aria-pressed', !!PRO.vis[ch.id]); b.onclick = e => { if (e.shiftKey) CHS.forEach(c2 => PRO.vis[c2.id] = c2.id === ch.id ? 1 : 0); else PRO.vis[ch.id] = PRO.vis[ch.id] ? 0 : 1; chs.querySelectorAll('button').forEach((x, j) => x.setAttribute('aria-pressed', !!PRO.vis[CHS[j].id])); PRO.yr = null; SMP = null; }; chs.appendChild(b); });
  const tgl = (id, key, after) => { const b = $(id); b.onclick = () => { PRO[key] = !PRO[key]; b.setAttribute('aria-pressed', PRO[key]); if (after) after(); }; };
  tgl('pLoop', 'loop'); tgl('pFol', 'follow'); tgl('pBaked', 'baked'); tgl('pTrail', 'trail'); $('pOnion').onclick = () => { $('shOn').click(); };
  dock.querySelectorAll('[data-sp]').forEach(b => b.onclick = () => { PRO.speed = +b.dataset.sp; dock.querySelectorAll('[data-sp]').forEach(x => x.setAttribute('aria-pressed', x === b)); });
  $('pHelp').onclick = () => dock.classList.toggle('help'); $('pPlay').onclick = () => $('aPlay').click(); $('pUndo').onclick = undo; $('pRedo').onclick = redo; $('pMin').onclick = () => { dock.classList.toggle('min'); $('pMin').textContent = dock.classList.contains('min') ? 'Show' : 'Hide'; };
  $('pAdd').onclick = () => { const A = curA(); if (A) $('kAdd').click(); }; $('pDel').onclick = () => $('kDel').click();
  $('pSave').onclick = () => { const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([exportLib()], { type: 'application/json' })); a.download = 'anims.json'; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 3000); };
  $('pLoad').onclick = () => $('pFile').click(); $('pFile').onchange = e => { const f = e.target.files[0]; if (!f) return; const r = new FileReader(); r.onload = () => { try { importLib(r.result); $('pLoad').textContent = 'Loaded'; } catch (x) { $('pLoad').textContent = 'Not valid'; } setTimeout(() => $('pLoad').textContent = 'Load file', 1500); }; r.readAsText(f); e.target.value = ''; };
  // timeline loop control (wraps the animator tick: no loop = stop at the end; speed = slow motion)
  const _at = animTick; animTick = function (dt) { const A = curA(); if (A && ED.playing) { const sp = +$('spd').value * PRO.speed; if (!PRO.loop && ED.t + dt * sp / A.dur >= 1) { ED.playing = false; ED.t = 1; $('aPlay').textContent = 'Play'; } else dt *= PRO.speed; } _at(dt); };

  // ---------- key operations
  const clonePose = k => ({ a: Object.assign({}, k.a), off: k.off.slice(), w: k.w, so: (k.so || [0, 0]).slice(), mv: cloneMV(k.mv) });
  function ensureKey() {   // the key being edited: the selected one, one at the playhead, or a new one made here
    const A = curA(); if (!A) return -1; if (ED.selK >= 0) return ED.selK; const t = c01(ED.t), n = nearestKey(t); if (Math.abs(A.keys[n].t - t) < 0.02 || t < 0.02 || t > 0.98) return n;
    const p = evalNew(A, t); A.keys.push({ t, a: Object.assign({}, p.a), off: p.off.slice(), w: p.w, so: p.so.slice(), mv: cloneMV(p.mv) }); A.keys.sort((x, y) => x.t - y.t); save(); return A.keys.findIndex(k => k.t === t);
  }
  /* a slider edit with the playhead between two keys used to write the WHOLE pose into the nearest key (overwriting that key's other joints with the blend shown at the playhead), so the head you had set seemed to jump back as soon as you touched another joint. It now makes a key at the playhead, like dragging on the figure does. */
  edTouch = function () { if (!ED.on || !ED.armed) return; if (ED.selK < 0) { const i = ensureKey(); if (i < 0) return; ED.selK = i; } ED.playing = false; capKey(); strip(); };
  $('pCopy').onclick = () => { const A = curA(), i = ED.selK; if (A && i >= 0) { PRO.clip = clonePose(A.keys[i]); $('pCopy').textContent = 'Copied'; setTimeout(() => $('pCopy').textContent = 'Copy key', 900); } };
  $('pPaste').onclick = () => { const A = curA(); if (!A || !PRO.clip) return; const i = ensureKey(); if (i < 0) return; Object.assign(A.keys[i], clonePose(PRO.clip)); save(); selectKey(i); };
  $('pSwap').onclick = () => { const A = curA(), i = ED.selK; if (!A || i < 0) return; const a = A.keys[i].a; [['armN', 'armF'], ['thighN', 'thighF'], ['bootN', 'bootF']].forEach(([p, q]) => { const t = a[p]; a[p] = a[q]; a[q] = t; }); save(); selectKey(i); };
  $('pClose').onclick = () => { const A = curA(); if (!A) return; const L = A.keys.length - 1, t = A.keys[L].t; Object.assign(A.keys[L], clonePose(A.keys[0])); A.keys[L].t = t; save(); selectKey(L); };
  $('pOpen').onclick = () => { const A = curA(); if (!A) return; const L = A.keys.length - 1, t = A.keys[0].t; Object.assign(A.keys[0], clonePose(A.keys[L])); A.keys[0].t = t; save(); selectKey(0); };
  $('pEase').onchange = e => { const A = curA(), i = ED.selK; if (!A || i < 0 || i >= A.keys.length - 1) return; if (e.target.value) A.keys[i].e = e.target.value; else delete A.keys[i].e; save(); };
  $('pFr').onchange = e => { const A = curA(), i = ED.selK; if (!A || i < 0 || i >= A.keys.length - 1) return; const v = Math.max(1, Math.min(60, Math.round(+e.target.value || 0))); if (v === Math.max(1, Math.round((A.keys[i + 1].t - A.keys[i].t) * (Math.max(2, A.n) - 1)))) delete A.keys[i].f; else A.keys[i].f = v; save(); };
  $('pFrA').onclick = () => { const A = curA(), i = ED.selK; if (A && i >= 0 && i < A.keys.length - 1) { delete A.keys[i].f; save(); } };
  $('pStance').onchange = e => {
    const A = curA(), nm = e.target.value; e.target.value = ''; if (!A || !nm) return; const a = (A.two ? ACT2 : ACT)[nm]; if (!a) return; const i = ensureKey(); if (i < 0) return; selectKey(i);
    setRow(a[2](0)); SWO = [0, 0]; if (A.two) twoHand(); capKey(); strip(); selectKey(i);
  };

  // ---------- the timeline canvas: ruler, key diamonds, curves
  const X0 = 12, KY = 30, GT = 50; let SMP = null, SMS = '';
  // the timeline is in seconds: a fixed scale with room to the right of the end pin, so the pin can be dragged out (the scale only changes when you let go)
  const spanOf = A => PRO.spanFix || Math.max(1, Math.ceil(A.dur * 1.4 / 0.5) * 0.5);
  const tx = t => { const A = curA(); return X0 + t * A.dur / spanOf(A) * (CW - 2 * X0); }, xt = x => { const A = curA(); return c01((x - X0) / (CW - 2 * X0) * spanOf(A) / A.dur); };
  const visCh = () => CHS.filter(ch => PRO.vis[ch.id] && !(ch.id === 'armF' && curA() && curA().two));
  function samples(A) { const sig = ED.cur + '|' + PRO.ver; if (SMP && SMS === sig) return SMP; SMS = sig; SMP = []; for (let i = 0; i <= 120; i++) SMP.push(evalNew(A, i / 120)); return SMP; }
  function yRange(A) {
    if (PRO.yr) return PRO.yr; let lo = 1e9, hi = -1e9; const S = samples(A); visCh().forEach(ch => { S.forEach(p => { const v = ch.get(p); lo = Math.min(lo, v); hi = Math.max(hi, v); }); A.keys.forEach(k => { const v = ch.get(k); lo = Math.min(lo, v); hi = Math.max(hi, v); }); });
    if (lo > hi) { lo = -30; hi = 30; } if (hi - lo < 40) { const m = (hi + lo) / 2; lo = m - 20; hi = m + 20; } const pd = (hi - lo) * 0.1; return [lo - pd, hi + pd];
  }
  const gy = (v, yr) => { const t = GT + 4, b = CH - 8; return b - (v - yr[0]) / (yr[1] - yr[0]) * (b - t); }, vy = (y, yr) => { const t = GT + 4, b = CH - 8; return yr[0] + (b - y) / (b - t) * (yr[1] - yr[0]); };
  function curT(A) { return ED.selK >= 0 && A.keys[ED.selK] ? A.keys[ED.selK].t : c01(ED.t); }
  function drawTL() {
    dpr = window.devicePixelRatio || 1; CW = C.clientWidth; CH = C.clientHeight; if (C.width !== Math.round(CW * dpr) || C.height !== Math.round(CH * dpr)) { C.width = Math.round(CW * dpr); C.height = Math.round(CH * dpr); }
    cx.setTransform(dpr, 0, 0, dpr, 0, 0); cx.fillStyle = '#161c21'; cx.fillRect(0, 0, CW, CH); cx.font = '10px IBM Plex Mono, monospace'; cx.textBaseline = 'middle';
    const A = curA(); if (!A) { cx.fillStyle = '#8b99a3'; cx.fillText('Pick or create an animation to see its timeline.', 14, CH / 2); return; }
    const FT = frameTimes(A);
    cx.fillStyle = '#1d252b'; cx.fillRect(0, 22, CW, 16);   // key row
    FT.forEach(q => { cx.fillStyle = '#4a5c68'; cx.fillRect(Math.round(tx(q)), 12, 1, 6); });
    const span = spanOf(A), pw = CW - 2 * X0, stepS = [0.05, 0.1, 0.25, 0.5, 1].find(q => q / span * pw >= 48) || 1;
    cx.fillStyle = 'rgba(0,0,0,.38)'; cx.fillRect(tx(1), 22, CW, CH); cx.fillStyle = '#8b99a3'; cx.textAlign = 'center';
    for (let q = 0; q <= span + 1e-6; q += stepS) { const x = X0 + q / span * pw; cx.fillRect(Math.round(x), 8, 1, 10); cx.fillText(+q.toFixed(2) + 's', x, 4); } cx.textAlign = 'left';
    const yr = yRange(A); const ysp = yr[1] - yr[0], stp = [5, 10, 20, 30, 45, 90, 180].find(s => ysp / s <= 6) || 180;
    cx.lineWidth = 1; for (let v = Math.ceil(yr[0] / stp) * stp; v <= yr[1]; v += stp) { const y = Math.round(gy(v, yr)) + .5; cx.strokeStyle = v === 0 ? '#3d4d58' : '#222c33'; cx.beginPath(); cx.moveTo(X0, y); cx.lineTo(CW - X0, y); cx.stroke(); cx.fillStyle = '#5d6c76'; cx.fillText(v, 2, y - 5); }
    const S = samples(A), vc = visCh(), hot = PRO.hot;
    vc.forEach(ch => { cx.strokeStyle = ch.col; cx.lineWidth = hot && hot.ch === ch.id ? 2.6 : 1.4; cx.globalAlpha = hot && hot.ch !== ch.id ? .55 : 1; cx.beginPath(); S.forEach((p, i) => { const x = tx(i / 120), y = gy(ch.get(p), yr); i ? cx.lineTo(x, y) : cx.moveTo(x, y); }); cx.stroke(); cx.globalAlpha = 1; });
    vc.forEach(ch => A.keys.forEach((k, i) => { const x = tx(k.t), y = gy(ch.get(k), yr); cx.fillStyle = ch.col; cx.strokeStyle = i === ED.selK ? '#fff' : '#0c1114'; cx.lineWidth = i === ED.selK ? 2 : 1; cx.beginPath(); cx.arc(x, y, i === ED.selK ? 4.5 : 3.4, 0, 7); cx.fill(); cx.stroke(); }));
    A.keys.forEach((k, i) => { const x = tx(k.t), y = KY, s = i === ED.selK ? 7.5 : 6, end = i === 0 || i === A.keys.length - 1; cx.fillStyle = i === ED.selK ? '#fff' : end ? '#7a8b96' : '#d9a441'; cx.strokeStyle = '#0c1114'; cx.lineWidth = 1; cx.beginPath(); cx.moveTo(x, y - s); cx.lineTo(x + s, y); cx.lineTo(x, y + s); cx.lineTo(x - s, y); cx.closePath(); cx.fill(); cx.stroke();
      if (k.e && i < A.keys.length - 1) { cx.fillStyle = '#4fd1c5'; cx.fillRect(x - 3, y + s + 1, 6, 2); } });
    const t = curT(A), x = Math.round(tx(t)) + .5; cx.strokeStyle = '#4fd1c5'; cx.lineWidth = 1; cx.beginPath(); cx.moveTo(x, 20); cx.lineTo(x, CH); cx.stroke(); cx.fillStyle = '#4fd1c5'; cx.beginPath(); cx.moveTo(x - 5, 18); cx.lineTo(x + 5, 18); cx.lineTo(x, 25); cx.fill();
    const xe = Math.round(tx(1)) + .5; cx.strokeStyle = '#d9a441'; cx.lineWidth = 2; cx.beginPath(); cx.moveTo(xe, 22); cx.lineTo(xe, CH); cx.stroke();
    cx.fillStyle = '#d9a441'; cx.beginPath(); cx.moveTo(xe - 9, 20); cx.lineTo(xe + 9, 20); cx.lineTo(xe + 9, 40); cx.lineTo(xe, 47); cx.lineTo(xe - 9, 40); cx.closePath(); cx.fill(); cx.fillStyle = '#1a1405'; cx.textAlign = 'center'; cx.fillText('END', xe, 31); cx.textAlign = 'left';
    cx.fillStyle = '#d9a441'; cx.fillText(A.dur.toFixed(2) + ' s, ' + FT.length + ' frames', Math.min(xe + 14, CW - 120), 56);
  }
  function hit(x, y) {
    const A = curA(); if (!A) return null; let best = null, bd = 99;
    if (y < GT - 2) { A.keys.forEach((k, i) => { const d = Math.hypot(tx(k.t) - x, (i === A.keys.length - 1 ? 34 : KY) - y) * (i === A.keys.length - 1 ? 0.6 : 1); if (d < 11 && d < bd) { bd = d; best = { type: 'key', i }; } }); return best; }
    const yr = yRange(A); visCh().forEach(ch => A.keys.forEach((k, i) => { const d = Math.hypot(tx(k.t) - x, gy(ch.get(k), yr) - y); if (d < 9 && d < bd) { bd = d; best = { type: 'dot', i, ch: ch.id }; } })); return best;
  }
  function scrub(x, snapKeys) {
    const A = curA(); if (!A) return; let t = xt(x);
    if (snapKeys) { const i = A.keys.findIndex(k => Math.abs(tx(k.t) - x) < 5); if (i >= 0) { selectKey(i); return; } }
    if (PRO.baked) { const ts = frameTimes(A); t = ts[nearIdx(ts, t)]; }
    ED.armed = true; ED.playing = false; ED.selK = -1; ED.t = t; $('aPlay').textContent = 'Play'; setMode('anim'); strip();
  }
  let TD = null;
  C.addEventListener('pointerdown', e => {
    const A = curA(); if (!A) return; const r = C.getBoundingClientRect(), x = e.clientX - r.left, y = e.clientY - r.top, h = hit(x, y); C.setPointerCapture(e.pointerId); e.preventDefault(); histFlush();
    if (h && h.type === 'key') { ED.playing = false; $('aPlay').textContent = 'Play'; selectKey(h.i); TD = { kind: h.i === A.keys.length - 1 ? 'end' : h.i > 0 ? 'ktime' : 'none', i: h.i, dur0: A.dur, n0: A.n, t0: A.keys.map(k => k.t) }; if (TD.kind === 'end') PRO.spanFix = spanOf(A); }
    else if (h && h.type === 'dot') { ED.playing = false; $('aPlay').textContent = 'Play'; selectKey(h.i); PRO.yr = yRange(A).slice(); PRO.hot = { ch: h.ch }; TD = { kind: 'val', i: h.i, ch: CHS.find(c => c.id === h.ch) }; }
    else { TD = { kind: 'scrub' }; scrub(x, true); }
  });
  C.addEventListener('pointermove', e => {
    const A = curA(); if (!A) return; const r = C.getBoundingClientRect(), x = e.clientX - r.left, y = e.clientY - r.top;
    if (!TD) { const h = hit(x, y); C.style.cursor = h ? (h.type === 'key' ? 'ew-resize' : 'ns-resize') : 'col-resize'; return; }
    if (TD.kind === 'scrub') scrub(x, true);
    else if (TD.kind === 'end') {   // the end pin: the animation gets longer or shorter, the keys before it keep their time in seconds
      const L = A.keys.length - 1, inner = L > 1 ? TD.t0[L - 1] * TD.dur0 : 0; let d = (x - X0) / (CW - 2 * X0) * PRO.spanFix; d = Math.max(0.2, inner + 0.05, Math.min(3, PRO.spanFix, d)); d = e.shiftKey ? Math.round(d * 100) / 100 : Math.round(d * 30) / 30; d = Math.max(0.2, inner + 0.05, d);
      A.dur = d; A.n = Math.max(6, Math.min(60, Math.round(TD.n0 * d / TD.dur0))); A.keys.forEach((k, i) => { if (i > 0 && i < L) k.t = Math.round(TD.t0[i] * TD.dur0 / d * 10000) / 10000; }); $('aDur').value = A.dur; $('aN').value = A.n; save(); strip();
    }
    else if (TD.kind === 'ktime') { const K = A.keys, k = K[TD.i], t = Math.max(K[TD.i - 1].t + 0.01, Math.min(K[TD.i + 1].t - 0.01, xt(x))); k.t = Math.round(t * 1000) / 1000; ED.t = k.t; save(); strip(); }
    else if (TD.kind === 'val') { const K = A.keys[TD.i]; let v = vy(y, PRO.yr); v = e.shiftKey ? Math.round(v / 5) * 5 : r1(v); TD.ch.set(K, v); applyPose(K); if (A.two) { twoHand(); capKey(); } syncCtl(); save(); }
  });
  const endTD = () => { TD = null; PRO.spanFix = null; PRO.yr = null; PRO.hot = null; }; C.addEventListener('pointerup', endTD); C.addEventListener('pointercancel', endTD);
  C.addEventListener('dblclick', e => { const A = curA(); if (!A) return; const r = C.getBoundingClientRect(), x = e.clientX - r.left; if (hit(x, e.clientY - r.top)) return; ED.t = xt(x); $('kAdd').click(); });

  // ---------- the figure: drag any limb to turn it, Alt+drag moves the body; editing between keys makes a key
  const figA = e => { const [x, y] = fig(e); return [x - OFF[0], y - OFF[1]]; };
  const pivotWorld = (W, k) => { const m = W[k], pv = PC[k].pv; return [m[0] * pv[0] + m[2] * pv[1] + m[4], m[1] * pv[0] + m[3] * pv[1] + m[5]]; };
  function pickPiece(x, y) {
    const W = world(); let best = null, bd = 11 / VIEW.z; PK.forEach(k => { const p = pivotWorld(W, k), d = Math.hypot(p[0] - x, p[1] - y); if (d < bd) { bd = d; best = k; } }); if (best) return best;
    for (let i = ORDER.length - 1; i >= 0; i--) { const k = ORDER[i], m = W[k], det = m[0] * m[3] - m[1] * m[2]; if (!det) continue; const dx = x - m[4], dy = y - m[5]; const lx = (m[3] * dx - m[2] * dy) / det, ly = (-m[1] * dx + m[0] * dy) / det, r = 6 / VIEW.z; if (alphaAt(k, lx, ly) > 40 || [[r, 0], [-r, 0], [0, r], [0, -r], [r, r], [-r, -r], [r, -r], [-r, r]].some(o => alphaAt(k, lx + o[0], ly + o[1]) > 40)) return k; }   // a little slack: thin limbs are hard to hit
    return null;
  }
  const live = () => ED.on && ED.armed && (mode === 'hold' || mode === 'anim');
  let LD = null;
  cv.addEventListener('pointerdown', e => {
    if (e.button !== 0 || e.shiftKey || (typeof swDrag !== 'undefined' && swDrag) || !live()) return; const A = curA(), [x, y] = figA(e), k = e.altKey ? 'body' : pickPiece(x, y);
    if (!k) { PRO.sel = null; return; } PRO.sel = k; if (A.two && k === 'armF') return;   // the far arm of a two-hander is solved onto the second grip
    ED.playing = false; $('aPlay').textContent = 'Play'; histFlush(); const i = ensureKey(); if (i < 0) return; if (ED.selK !== i) selectKey(i); else setMode('hold');
    if (k === 'body') { const [rx, ry] = fig(e); LD = { body: true, rx, ry, ox: OFF[0], oy: OFF[1] }; } else if (PRO.tool === 'move' || e.ctrlKey && e.altKey) { LD = { k, mv: true, x, y, m0: (MV[k] || [0, 0]).slice() }; } else { const p = pivotWorld(world(), k); LD = { k, px: p[0], py: p[1], a: Math.atan2(y - p[1], x - p[0]), v: ANG[k] }; }
    cv.setPointerCapture(e.pointerId); e.preventDefault();
  });
  cv.addEventListener('pointermove', e => {
    if (!LD) { if (live() && !e.shiftKey) { const [x, y] = figA(e); cv.style.cursor = e.altKey ? 'move' : pickPiece(x, y) ? 'grab' : ''; } return; }
    const A = curA(); if (LD.body) { const [rx, ry] = fig(e); OFF[0] = LD.ox + (rx - LD.rx); OFF[1] = LD.oy + (ry - LD.ry); }
    else if (LD.mv) { const [x, y] = figA(e); let dx = x - LD.x, dy = y - LD.y; const par = PC[LD.k].par; if (par) { const m = world()[par], det = m[0] * m[3] - m[1] * m[2] || 1; [dx, dy] = [(m[3] * dx - m[2] * dy) / det, (-m[1] * dx + m[0] * dy) / det]; } if (e.ctrlKey) { dx = Math.round(dx); dy = Math.round(dy); } MV[LD.k] = [LD.m0[0] + dx, LD.m0[1] + dy]; }
    else { const [x, y] = figA(e), a = Math.atan2(y - LD.py, x - LD.px); let d = a - LD.a; while (d > Math.PI) d -= 2 * Math.PI; while (d < -Math.PI) d += 2 * Math.PI; LD.a = a; LD.v += d * 180 / Math.PI; const before = ANG[LD.k]; setAng(LD.k, e.ctrlKey ? Math.round(LD.v / 5) * 5 : LD.v); if (LD.k === 'handN' && PRO.follow) WANG += ANG[LD.k] - before; }
    setMode('hold'); if (A.two) twoHand(); capKey(); strip();
  });
  const endLD = () => { LD = null; }; cv.addEventListener('pointerup', endLD); cv.addEventListener('pointercancel', endLD);

  // ---------- on the figure: joint handles, the turning ring, and the path of the hand and sword tip with a marker per key
  let TR = null;
  function trail() {
    const A = curA(); const sig = ED.cur + '|' + PRO.ver + '|' + ED.len; const now = performance.now(); if (TR && TR.sig === sig) return TR; if (TR && now - TR.at < 140) return TR;   // throttled while dragging
    const sv = { a: {}, lag: {}, off: OFF.slice(), w: WANG, so: SWO.slice(), two: TWOH, mv: cloneMV(MV) }; PK.forEach(k => { sv.a[k] = ANG[k]; sv.lag[k] = LAG[k]; });
    const at = t => { applyPose(evalNew(A, t)); TWOH = A.two; PK.forEach(k => LAG[k] = ANG[k]); if (A.two) twoHand(); const Hd = handPos(), a = WANG * Math.PI / 180, gx = Hd[0] + SWO[0] + OFF[0], gy2 = Hd[1] + SWO[1] + OFF[1]; return [gx, gy2, gx + Math.sin(a) * ED.len, gy2 + Math.cos(a) * ED.len]; };
    const pts = [], marks = []; for (let i = 0; i <= 36; i++) pts.push(at(i / 36)); A.keys.forEach(k => marks.push(at(k.t)));
    PK.forEach(k => { setAng(k, sv.a[k]); LAG[k] = sv.lag[k]; }); OFF = sv.off; WANG = sv.w; SWO = sv.so; TWOH = sv.two; MV = cloneMV(sv.mv);
    return TR = { sig, at: now, pts, marks };
  }
  function overlay(ox, oy, z, mir) {
    const A = curA(); if (!A) return; g.save(); g.setTransform(1, 0, 0, 1, 0, 0); if (mir) { g.translate(cv.width, 0); g.scale(-1, 1); }
    if (PRO.trail) {
      const T = trail(), px = v => VIEW.ox + v * z, py = v => VIEW.oy + v * z;
      [[0, '#4fd1c5', 1.4, .5], [2, '#d9a441', 2, .85]].forEach(([o, col, lw, al]) => { g.strokeStyle = col; g.globalAlpha = al; g.lineWidth = lw; g.beginPath(); T.pts.forEach((p, i) => { const x = px(p[o]), y = py(p[o + 1]); i ? g.lineTo(x, y) : g.moveTo(x, y); }); g.stroke(); });
      g.globalAlpha = 1; T.marks.forEach((p, i) => { const x = px(p[2]), y = py(p[3]), s = i === ED.selK ? 6 : 4.5; g.fillStyle = i === ED.selK ? '#fff' : '#d9a441'; g.strokeStyle = '#0c1114'; g.lineWidth = 1; g.beginPath(); g.moveTo(x, y - s); g.lineTo(x + s, y); g.lineTo(x, y + s); g.lineTo(x - s, y); g.closePath(); g.fill(); g.stroke(); });
    }
    const W = world(); PK.forEach(k => { if (A.two && k === 'armF') return; const p = pivotWorld(W, k), x = ox + p[0] * z, y = oy + p[1] * z, on = k === PRO.sel; g.fillStyle = on ? '#fff' : 'rgba(79,209,197,.75)'; g.strokeStyle = '#0c3b37'; g.lineWidth = 1; g.beginPath(); g.arc(x, y, on ? 5.5 : 3.5, 0, 7); g.fill(); g.stroke();
      if (on) { g.strokeStyle = 'rgba(255,255,255,.55)'; g.setLineDash([4, 4]); g.beginPath(); g.arc(x, y, 26, 0, 7); g.stroke(); g.setLineDash([]); } });
    g.restore();
  }
  const _ds = drawSword; drawSword = function (ox, oy, z, mir) { try { overlay(ox, oy, z, mir); } catch (e) { /* an overlay problem must never stop the figure */ } _ds(ox, oy, z, mir); };

  // ---------- keyboard
  addEventListener('keydown', e => {
    const tg = e.target, tag = tg && tg.tagName, k0 = e.key.toLowerCase(), isUndo = (e.ctrlKey || e.metaKey) && (k0 === 'z' || k0 === 'y');
    const typing = tag === 'TEXTAREA' || (tag === 'INPUT' && tg.type === 'text');   // text boxes keep their own undo; number boxes and dropdowns hand Ctrl+Z to the animator
    if (typing || ((tag === 'SELECT' || (tag === 'INPUT' && tg.type !== 'range' && tg.type !== 'checkbox')) && !isUndo)) return;
    if (!ED.on || mode === 'edit' || (!isUndo && !(mode === 'hold' || mode === 'anim'))) return; if (isUndo && tg && tg.blur && tag !== 'BODY') tg.blur();
    const A = curA(); if (!A) return; const k = e.key.toLowerCase(), mod = e.ctrlKey || e.metaKey; let used = true;
    if (mod && k === 'z') (e.shiftKey ? redo : undo)(); else if (mod && k === 'y') redo(); else if (mod && k === 'c') $('pCopy').click(); else if (mod && k === 'v') $('pPaste').click();
    else if (mod) used = false; else if (k === ' ') $('aPlay').click(); else if (k === 'k') $('pAdd').click(); else if (k === 'delete' || k === 'backspace') $('kDel').click();
    else if (k === 'l') $('pLoop').click(); else if (k === 'b') $('pBaked').click(); else if (k === 't') $('pTrail').click(); else if (k === 'o') $('pOnion').click(); else if (k === 'escape') PRO.sel = null;
    else if (k === 'home') scrubT(0); else if (k === 'end') scrubT(1);
    else if (k === 'arrowleft' || k === 'arrowright') { const dir = k === 'arrowleft' ? -1 : 1, t = curT(A); if (e.shiftKey) { const ks = A.keys, i = dir > 0 ? ks.findIndex(q => q.t > t + 1e-4) : ks.map(q => q.t).reduce((b, q, j) => q < t - 1e-4 ? j : b, -1); if (i >= 0 && i < ks.length) selectKey(i); } else { const ts = frameTimes(A), i = nearIdx(ts, t); scrubT(ts[Math.max(0, Math.min(ts.length - 1, i + dir))]); } }
    else used = false; if (used) e.preventDefault();
  });
  function scrubT(t) { const A = curA(); ED.armed = true; ED.playing = false; ED.selK = -1; ED.t = t; $('aPlay').textContent = 'Play'; setMode('anim'); strip(); const i = A.keys.findIndex(k => Math.abs(k.t - t) < 1e-3); if (i >= 0) selectKey(i); }
  document.addEventListener('pointerup', () => { const a = document.activeElement; if (a && a.tagName === 'INPUT' && a.type === 'range') a.blur(); });

  // ---------- keep the dock in step
  let lastSel = -2, lastAnim = -2;
  function ui() {
    const A = curA(); $('pPlay').textContent = ED.playing ? 'Pause' : 'Play';
    if (A) { const ts = frameTimes(A), t = curT(A), f = nearIdx(ts, t); $('pRo').textContent = 'frame ' + (f + 1) + '/' + ts.length + '  ' + (t * A.dur).toFixed(2) + ' of ' + A.dur.toFixed(2) + ' s'; }
    else $('pRo').textContent = '';
    if (ED.selK !== lastSel || ED.cur !== lastAnim) { lastSel = ED.selK; lastAnim = ED.cur; const ok = A && ED.selK >= 0 && ED.selK < A.keys.length - 1; $('pEase').disabled = !ok; $('pEase').value = ok ? (A.keys[ED.selK].e || '') : ''; }
    { const ok = A && ED.selK >= 0 && ED.selK < A.keys.length - 1; $('pFr').disabled = $('pFrA').disabled = !ok; if (document.activeElement !== $('pFr')) $('pFr').value = ok ? segFrames(A, ED.selK) : ''; $('pFrA').style.opacity = ok && A.keys[ED.selK].f ? 1 : .45; }
    $('pUndo').disabled = H.i <= 0 && !H.timer; $('pRedo').disabled = H.i >= H.st.length - 1; $('pPaste').disabled = !PRO.clip; $('pOnion').setAttribute('aria-pressed', $('shOn').checked);
    document.documentElement.style.setProperty('--dockh', dock.offsetHeight + 'px'); drawTL(); requestAnimationFrame(ui);
  }
  // ---------- export: one animation, all of them as a zip (json + every baked frame), in the Animator card
  const CRC = (() => { const t = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
  const crc32 = u => { let c = 0xFFFFFFFF; for (let i = 0; i < u.length; i++) c = CRC[(c ^ u[i]) & 255] ^ (c >>> 8); return (c ^ 0xFFFFFFFF) >>> 0; };
  function makeZip(files) {   // stored (the PNGs are already compressed), utf-8 names
    const enc = new TextEncoder(), parts = [], cd = []; let off = 0;
    files.forEach(f => {
      const n = enc.encode(f.name), crc = crc32(f.data), sz = f.data.length, lh = new DataView(new ArrayBuffer(30));
      lh.setUint32(0, 0x04034b50, true); lh.setUint16(4, 20, true); lh.setUint16(6, 0x0800, true); lh.setUint16(10, 0, true); lh.setUint16(12, 0x21, true); lh.setUint32(14, crc, true); lh.setUint32(18, sz, true); lh.setUint32(22, sz, true); lh.setUint16(26, n.length, true);
      parts.push(new Uint8Array(lh.buffer), n, f.data);
      const ch = new DataView(new ArrayBuffer(46)); ch.setUint32(0, 0x02014b50, true); ch.setUint16(4, 20, true); ch.setUint16(6, 20, true); ch.setUint16(8, 0x0800, true); ch.setUint16(14, 0x21, true); ch.setUint32(16, crc, true); ch.setUint32(20, sz, true); ch.setUint32(24, sz, true); ch.setUint16(28, n.length, true); ch.setUint32(42, off, true);
      cd.push(new Uint8Array(ch.buffer), n); off += 30 + n.length + sz;
    });
    const cdLen = cd.reduce((a, u) => a + u.length, 0), end = new DataView(new ArrayBuffer(22)); end.setUint32(0, 0x06054b50, true); end.setUint16(8, files.length, true); end.setUint16(10, files.length, true); end.setUint32(12, cdLen, true); end.setUint32(16, off, true);
    return new Blob([...parts, ...cd, new Uint8Array(end.buffer)], { type: 'application/zip' });
  }
  const safe = n => (n || 'animation').replace(/[^A-Za-z0-9]+/g, '_').replace(/^_+|_+$/g, '') || 'animation';
  const exportOne = i => { const all = LIB; LIB = [all[i]]; try { return exportLib(); } finally { LIB = all; } };
  const saveBlob = (blob, name) => { const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = name; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 4000); };
  const u8 = txt => new TextEncoder().encode(txt), fromDataUrl = d => Uint8Array.from(atob(d.split(',')[1]), c => c.charCodeAt(0));
  async function zipAll(withFrames, bs, progress) {
    const files = [{ name: 'anims.json', data: u8(exportLib()) }], names = {};
    LIB.forEach((A, i) => { let nm = safe(A.name); while (names[nm]) nm += '_'; names[nm] = i; files.push({ name: 'animations/' + nm + '.json', data: u8(exportOne(i)) }); });
    if (withFrames) for (const nm of Object.keys(names)) {
      const i = names[nm]; if (progress) progress('Baking ' + (Object.keys(names).indexOf(nm) + 1) + '/' + LIB.length + ' ...'); await new Promise(r => setTimeout(r, 15));
      const fr = window.bakeAnim(i, bs); fr.forEach((f, k) => files.push({ name: 'frames/' + nm + '/' + nm + '_' + String(k).padStart(2, '0') + '.png', data: fromDataUrl(f.png) }));
      files.push({ name: 'frames/' + nm + '/meta.json', data: u8(JSON.stringify(fr.map(f => ({ hx: f.hx, hy: f.hy, wang: f.wang, t: f.t })))) });
    }
    return makeZip(files);
  }
  const exRow = document.createElement('div'); exRow.className = 'chips';
  exRow.innerHTML = '<button id="xSel" title="Only the animation chosen above, as a .json file">Export selected</button><button id="xZip" title="Every animation: anims.json, one .json per animation and (optionally) all baked frames, in one .zip">Download all as .zip</button>' +
    '<label style="display:inline-flex;gap:4px;align-items:center"><input type="checkbox" id="xFr" checked> with baked frames</label><label style="display:inline-flex;gap:4px;align-items:center">scale <select id="xBs"><option value="1">1 (captain)</option><option value="0.5">0.5 (crew)</option></select></label>';
  $('aExp').parentNode.after(exRow);
  $('xSel').onclick = () => { const A = curA(); if (!A) return; const txt = exportOne(ED.cur); $('aJson').value = txt; saveBlob(new Blob([txt], { type: 'application/json' }), safe(A.name) + '.json'); };
  $('xZip').onclick = async () => { const b = $('xZip'); if (b.disabled) return; b.disabled = true; try { saveBlob(await zipAll($('xFr').checked, +$('xBs').value, t => b.textContent = t), 'animations.zip'); b.textContent = 'Saved animations.zip'; } catch (e) { b.textContent = 'Failed: ' + e.message; } setTimeout(() => { b.textContent = 'Download all as .zip'; b.disabled = false; }, 2500); };
  window.proZip = zipAll;

  $('aDur').max = 3; $('aN').max = 60;
  $('aDur').onchange = e => { const A = curA(); if (A) { A.dur = Math.max(0.2, Math.min(3, +e.target.value || 0.6)); $('aDur').value = A.dur; save(); } };
  $('aN').onchange = e => { const A = curA(); if (A) { A.n = Math.max(6, Math.min(60, Math.round(+e.target.value || 16))); $('aN').value = A.n; save(); } };
  const _st = strip; strip = function () { _st(); const A = curA(); if (!A) return; [].forEach.call($('kStrip').children, (b, i) => { const k = A.keys[i]; if (k) b.textContent = (i === 0 ? 'start ' : i === A.keys.length - 1 ? 'end ' : '') + (k.t * A.dur).toFixed(2) + 's'; }); };
  strip();
  histPush(); requestAnimationFrame(ui);

  // ---------- joint layout edits survive switching character (they were lost: each switch reloaded the character's original layout)
  { const LAY_KEY = 'cp_rig_layouts_v1'; let curChar = 'cap'; const chObj = id => id === 'cap' ? DEFCHAR : CHARS[id], ids = () => ['cap'].concat(Object.keys(CHARS));
    const grab = c => { Object.keys(PC).forEach(k => { if (c.layout[k]) { c.layout[k].pos = PC[k].pos.slice(); c.layout[k].pv = PC[k].pv.slice(); } }); c.hand = HAND.slice(); };
    const dump = () => { const o = {}; ids().forEach(id => { const c = chObj(id); if (!c) return; o[id] = { layout: Object.fromEntries(Object.keys(c.layout).map(k => [k, { pos: c.layout[k].pos, pv: c.layout[k].pv }])), hand: c.hand }; }); return o; };
    const persist = () => { try { localStorage.setItem(LAY_KEY, JSON.stringify(dump())); } catch (e) { /* export still works */ } };
    const stash = () => { const c = chObj(curChar); if (c) { grab(c); persist(); } };
    try { const o = JSON.parse(localStorage.getItem(LAY_KEY) || 'null'); if (o) ids().forEach(id => { const c = chObj(id), v = o[id]; if (!c || !v) return; Object.keys(v.layout).forEach(k => { if (c.layout[k]) { c.layout[k].pos = v.layout[k].pos.slice(); c.layout[k].pv = v.layout[k].pv.slice(); } }); if (v.hand) c.hand = v.hand.slice(); }); } catch (e) { /* ignore */ }
    const _lc = window.loadChar; window.loadChar = (id, then) => { stash(); curChar = id; _lc(id, then); };
    _lc('cap');    // apply any saved layout of the captain
    setInterval(() => { if (typeof mode !== 'undefined' && mode === 'edit') stash(); }, 1500); window.addEventListener('beforeunload', stash);
    const cs = $('chSel'); if (cs) { const b = document.createElement('button'); b.id = 'pLayExp'; b.textContent = 'Export layouts'; b.title = 'Download the joint layouts (head, arm, leg positions) of every character as layouts.json'; b.style.marginLeft = '6px'; cs.insertAdjacentElement('afterend', b); b.onclick = () => { stash(); const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([JSON.stringify(dump())], { type: 'application/json' })); a.download = 'layouts.json'; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 3000); }; }
  }

  // ---------- never stay stuck in a drag: if the button is no longer down (released outside the window, over the dock, on another tab) the drag ends; Esc cancels any drag and returns to Edit joints
  { const stop = () => { LD = null; swDrag = null; drag = null; };
    cv.addEventListener('pointermove', e => { if (!(e.buttons & 1)) stop(); }, true); addEventListener('blur', stop);
    addEventListener('keydown', e => { if (e.key === 'Escape' && !/INPUT|TEXTAREA|SELECT/.test(document.activeElement.tagName)) { stop(); setMode('edit'); } }); }
  window.PRO = PRO; window.proPick = pickPiece; window.proUndo = undo; window.proRedo = redo; window.evalNew = evalNew;
// ---- Move tool (Blockbench style): in Hold / animation modes a piece can be MOVED as well as turned. The offsets are stored per key (key.mv = {piece:[dx,dy]}), blended between keys, and baked.
{
  PRO.tool = 'rot';
  snapPose = function () { const a = {}; PK.forEach(k => a[k] = ANG[k]); return { a, off: OFF.slice(), w: WANG, so: SWO.slice(), mv: cloneMV(MV) }; };
  applyPose = function (p) { PK.forEach(k => setAng(k, p.a[k])); OFF = p.off.slice(); WANG = p.w; SWO = p.so.slice(); MV = cloneMV(p.mv); };
  const capBase = capKey;
  capKey = function () { capBase(); const A = curA(); if (!A || ED.selK < 0) return; const K = A.keys[ED.selK], mv = cloneMV(MV); if (Object.keys(mv).length) K.mv = mv; else delete K.mv; save(); };
  const evBase = evalNew;
  evalNew = function (A, t) {
    const r = evBase(A, t), K = A.keys; let i = 0; while (i + 2 < K.length && t > K[i + 1].t) i++; const a = K[i], b = K[Math.min(i + 1, K.length - 1)];
    const ma = a.mv || {}, mb = b.mv || {}; r.mv = {}; const ks = new Set(Object.keys(ma).concat(Object.keys(mb)));
    if (ks.size) { const m = a.e || A.ease || 'smooth', u = easeU(m === 'flow' ? 'smooth' : m, b.t > a.t ? c01((t - a.t) / (b.t - a.t)) : 1); ks.forEach(k => { const p = ma[k] || [0, 0], q = mb[k] || [0, 0]; r.mv[k] = [p[0] + (q[0] - p[0]) * u, p[1] + (q[1] - p[1]) * u]; }); }
    return r;
  };
  const row = $('pLoop').parentNode, tb = document.createElement('button'), rb = document.createElement('button');
  tb.id = 'pTool'; tb.title = 'Rotate turns a piece, Move slides it (M). Ctrl+Alt+drag moves while in Rotate.'; rb.id = 'pMvR'; rb.textContent = 'Reset moves'; rb.title = 'Put every piece of this key back in place';
  const upd = () => { tb.textContent = 'Tool: ' + (PRO.tool === 'move' ? 'Move' : 'Rotate'); tb.setAttribute('aria-pressed', PRO.tool === 'move'); };
  tb.onclick = () => { PRO.tool = PRO.tool === 'move' ? 'rot' : 'move'; upd(); };
  rb.onclick = () => { if (!ED.on || !ED.armed) return; histFlush(); MV = {}; edTouch(); };
  upd(); row.insertBefore(tb, row.firstChild); row.insertBefore(rb, tb.nextSibling);
  addEventListener('keydown', e => { if ((e.key === 'm' || e.key === 'M') && !e.ctrlKey && !e.metaKey && !e.altKey && !/TEXTAREA|INPUT|SELECT/.test(document.activeElement.tagName) && ED.on && (mode === 'hold' || mode === 'anim')) { tb.click(); e.preventDefault(); } });
}
})();
