// ================= SHIP GALLERY: save ships under a name, look at them, load them back =================
const GAL = { open: false, root: null, msg: "" }, MAX_GALLERY = 30;
function galleryList() { const sh = shared(); if (!Array.isArray(sh.gallery)) sh.gallery = []; return sh.gallery; }
// a small picture of a design (2D canvas): hull blocks, rigging, sails, windows, cannons
function drawThumb(cv, d) {
  const cx = typeof cv.getContext === "function" ? cv.getContext("2d") : null; if (!cx) return;
  const W = cv.width, H = cv.height;
  let x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9;
  const grow = (x, y) => { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; };
  for (const bl of d.blocks) for (const p of bl.pts) grow(p[0], p[1]);
  for (const pb of d.paint || []) for (const p of pb.pts) grow(p[0], p[1]);
  const shapes = (d.masts || []).map((m) => ({ m, sh: mastShape(Object.assign({}, m, { pulls: null, slackS: null }), 1, 0, null, false) }));
  for (const o of shapes) { const tp = mastTip(o.m, 1); grow(o.m.x, o.m.y); grow(tp[0], tp[1]); for (const s of o.sh.sails) for (const p of s) grow(p[0], p[1]); }
  if (!isFinite(x0)) return;
  const sc = Math.min((W - 12) / Math.max(20, x1 - x0), (H - 12) / Math.max(20, y1 - y0)), ox = (W - (x1 - x0) * sc) / 2 - x0 * sc, oy = (H - (y1 - y0) * sc) / 2 - y0 * sc;
  const T = (p) => [ox + p[0] * sc, oy + p[1] * sc], rgbs = (c) => "rgb(" + c[0] + "," + c[1] + "," + c[2] + ")";
  cx.fillStyle = "#16324d"; cx.fillRect(0, 0, W, H);
  const poly = (P, fill, stroke) => { cx.beginPath(); P.forEach((p, i) => { const q = T(p); if (i) cx.lineTo(q[0], q[1]); else cx.moveTo(q[0], q[1]); }); cx.closePath(); if (fill) { cx.fillStyle = fill; cx.fill(); } if (stroke) { cx.strokeStyle = stroke; cx.lineWidth = 1; cx.stroke(); } };
  const line = (a, b, col, w) => { const p = T(a), q = T(b); cx.beginPath(); cx.moveTo(p[0], p[1]); cx.lineTo(q[0], q[1]); cx.strokeStyle = col; cx.lineWidth = w; cx.stroke(); };
  const pcol = (p) => rgbs(p.tint || (p.tex >= 0 && woodRec(p.tex) ? woodRec(p.tex).avg : (MATS[p.mat || "oak"] || MATS.oak).col));
  for (const p of d.paint || []) if (p.z === 0) poly(p.pts, pcol(p), null);
  for (const bl of d.blocks) poly(bl.pts, rgbs(bl.tint || (MATS[bl.mat] ? MATS[bl.mat].col : [140, 100, 60])), "rgba(0,0,0,0.55)");
  for (const p of d.paint || []) if (p.z !== 0) poly(p.pts, pcol(p), "rgba(0,0,0,0.4)");
  for (const w of d.windows || []) poly(windowPoly(w, 0), "#e8c868", null);
  for (const r of railsBuild(d)) { for (let i = 0; i + 1 < r.pillars.length; i++) { const p = r.pillars[i], q = r.pillars[i + 1]; if (q.j === p.j + 1) line([p.x, p.y - r.h], [q.x, q.y - r.h], r.col, 1); } for (const p of r.pillars) if (p.end) line([p.x, p.y], [p.x, p.y - p.h], r.col, 1.2); }
  for (const o of shapes) {
    if (!isRopeSail(o.m)) line([o.m.x, o.m.y], mastTip(o.m, 1), "#5a3c22", Math.max(1.2, (o.m.pw || 7) * sc));
    for (const s of o.sh.sails) poly(s, "#eee6d0", "#b8ac8a");
    for (const y of o.sh.yards) line([y[0], y[1]], [y[2], y[3]], "#54381f", Math.max(1, y[4] * sc * 0.8));
  }
  for (const r of d.ropes || []) line(r.a, r.b, "rgba(210,180,120,0.8)", 0.6);
  for (const m of d.mounts || []) { const q = T([m.x, m.y]); cx.fillStyle = "#222"; cx.beginPath(); cx.arc(q[0], q[1], Math.max(1.5, 3.5 * sc), 0, 6.3); cx.fill(); }
}
// Turns the text of an imported file into ships. Accepts: an exported gallery {ships}, the save file {gallery, design}, a plain
// list of ships, a ship {name, design}, or a bare design {blocks, mounts}. Returns {add: [...], bad: n, why: "..."}.
function ships_from_text(txt, fname) {
  let o; try { o = JSON.parse(String(txt).replace(/^\uFEFF/, "")); } catch (e) { return { add: [], bad: 0, why: "not JSON (" + e.message + ")" }; }
  let L = [];
  if (Array.isArray(o)) L = o; else if (o && Array.isArray(o.ships)) L = o.ships; else if (o && Array.isArray(o.gallery)) L = o.gallery;
  else if (o && o.design && o.blocks === undefined) L = [o]; else if (o && Array.isArray(o.blocks)) L = [{ name: (fname || "Imported").replace(/\.[^.]*$/, ""), design: o }];
  if (o && o.design && o.blocks === undefined && Array.isArray(o.gallery)) L = o.gallery.concat([{ name: "Current ship (import)", design: o.design }]);   // the save file: its ships plus the ship being edited
  const add = []; let bad = 0, why = "";
  for (const g of L) {
    const d = g && (g.design || (Array.isArray(g.blocks) ? g : null)), name = (g && typeof g.name === "string" && g.name.trim()) ? g.name.trim().slice(0, 24) : "Imported " + (add.length + 1);
    if (d && validDesign(d)) add.push({ name, design: cloneDesign(d), saved: (g && g.saved) || Date.now() }); else { bad++; if (!why) why = !d ? "an entry has no ship data" : "a ship does not pass the checks (" + (designProblemsSafe(d) || "invalid data") + ")"; }
  }
  if (!L.length) why = "no ships found in it";
  return { add, bad, why };
}
function designProblemsSafe(d) { try { const p = designProblems(d); return Array.isArray(p) ? p.join("; ") : String(p || ""); } catch (e) { return ""; } }
function closeGallery() { if (GAL.root) GAL.root.remove(); GAL.root = null; GAL.open = false; }
// opts.onLoad(design): called with a copy of the ship to use; opts.onClose(): optional
function openGallery(opts) {
  closeGallery(); GAL.open = true; GAL.msg = "";
  const root = mkEl("div", "position:fixed;left:0;top:0;width:100%;height:100%;background:rgba(5,12,22,0.9);z-index:10000;pointer-events:auto;overflow-y:auto;color:#fff;font:13px/1.4 monospace", null, document.body);
  root.id = "cp-gallery"; GAL.root = root;
  const head = mkEl("div", "display:flex;flex-wrap:wrap;align-items:center;gap:8px;padding:14px 18px;border-bottom:1px solid #3f6e99", null, root);
  mkEl("div", "font:bold 22px monospace;color:#ffd27a;margin-right:14px", "SHIP GALLERY", head);
  const nameIn = mkEl("input", "width:190px;padding:6px;font:13px monospace;background:#0d2238;color:#fff;border:1px solid #7fb4e6;border-radius:4px", null, head);
  nameIn.placeholder = "ship name"; nameIn.maxLength = 24; nameIn.value = "";
  for (const ev of ["keydown", "keyup", "keypress"]) nameIn.addEventListener(ev, (e) => { if (e && e.stopPropagation) e.stopPropagation(); });
  const HB = ";display:inline-block;width:auto;margin:0;padding:6px 12px;text-align:center";
  const msg = mkEl("div", "padding:6px 18px;min-height:18px;color:#ffd27a", "", root);
  const grid = mkEl("div", "display:flex;flex-wrap:wrap;gap:14px;padding:12px 18px 30px", null, root);
  const say2 = (t) => { GAL.msg = t; msg.textContent = t; };
  const cleanName = () => (nameIn.value || "").replace(/\s+/g, " ").trim().slice(0, 24);
  const stamp = () => Date.now();
  const savedWhere = () => (diskPath() ? "  (also in ~/" + SAVE_FILE + ")" : "");
  mkBtn(head, "Save current ship", () => {
    const list = galleryList(), cur = opts.getCurrent && opts.getCurrent(); if (!cur) return say2("No ship to save here");
    if (!validDesign(cur)) return say2("This ship has a problem and cannot be saved");
    if (list.length >= MAX_GALLERY) return say2("Gallery is full (" + MAX_GALLERY + " ships): delete one first");
    let nm = cleanName(); if (!nm) { let n = list.length + 1; while (list.some((g) => g.name === "Ship " + n)) n++; nm = "Ship " + n; }
    if (list.some((g) => g.name.toLowerCase() === nm.toLowerCase())) return say2("A ship called '" + nm + "' exists: pick another name or use Overwrite on it");
    list.push({ name: nm, design: cloneDesign(cur), saved: stamp() }); const kept = saveShared(); nameIn.value = ""; say2(kept ? "Saved '" + nm + "'" + savedWhere() : "'" + nm + "' is in the gallery for now, but the browser would NOT store it: use Export to keep a file"); render();
  }, HB + ";background:#2f7a4c");
  if (opts.onNew) {
    let sure = false, bNew = null;
    bNew = mkBtn(head, "New ship", () => {
      const cur = opts.getCurrent && opts.getCurrent(), saved = cur && galleryList().some((g) => JSON.stringify(g.design) === JSON.stringify(cur));
      if (cur && !saved && !sure) { sure = true; bNew.textContent = "Not saved! Click again"; return; }
      closeGallery(); opts.onNew(cloneDesign(blankDesign()));
    }, HB + ";background:#7a5a2f");
  }
  mkBtn(head, "Export (file)", () => {
    try {
      const blob = new Blob([JSON.stringify({ cannonPoolGallery: 1, ships: galleryList() })], { type: "application/json" }), url = URL.createObjectURL(blob), a = document.createElement("a");
      a.href = url; a.download = "cannon_pool_ships.json"; document.body.appendChild(a); a.click(); a.remove(); setTimeout(() => URL.revokeObjectURL(url), 2000); say2("Exported " + galleryList().length + " ships to cannon_pool_ships.json");
    } catch (e) { say2("Could not create the file here"); }
  }, HB);
  mkBtn(head, "Import (file)", () => {
    try {
      const inp = document.createElement("input"); inp.type = "file"; inp.accept = ".json,application/json";
      inp.addEventListener("change", () => {
        const f = inp.files && inp.files[0]; if (!f) return;
        const rd = new FileReader();
        rd.onload = () => {
          let res;
          try { res = ships_from_text(rd.result, f.name); } catch (e) { return say2("Could not read that file: " + e.message); }
          if (!res.add.length) return say2("Nothing imported: " + (res.why || "no valid ships"));
          try {
            const before = galleryList().length, merged = mergeGalleries(galleryList(), res.add);
            shared().gallery = merged; saveShared();
            say2("Imported " + (merged.length - before) + " new ship(s), " + merged.length + " in the gallery" + (res.bad ? "; skipped " + res.bad + " (" + res.why + ")" : ""));
          } catch (e) { say2("Imported, but could not store: " + e.message); }
          try { render(); } catch (e) { say2("Imported (the list could not be redrawn: " + e.message + ")"); }
        };
        rd.readAsText(f);
      });
      inp.click();
    } catch (e) { say2("Import is not available here"); }
  }, HB);
  mkBtn(head, "Close", () => { closeGallery(); if (opts.onClose) opts.onClose(); }, HB);
  const render = () => {
    Array.from(grid.children).forEach((c) => c.remove());   // children is an HTMLCollection in a real browser: no slice/forEach
    const list = galleryList();
    if (!list.length) mkEl("div", "color:#9cc7ee", "No saved ships yet. Type a name and press 'Save current ship'.", grid);
    list.forEach((g, i) => {
      const card = mkEl("div", "width:232px;padding:8px;background:rgba(20,44,70,0.9);border:1px solid #5d93c4;border-radius:6px", null, grid);
      mkEl("div", "font:bold 14px monospace;color:#ffd27a;overflow:hidden;white-space:nowrap", g.name, card);
      const cv = mkEl("canvas", "display:block;margin:6px 0;border-radius:4px;width:216px;height:120px", null, card); cv.width = 216; cv.height = 120;
      try { drawThumb(cv, g.design); } catch (e) { /* no preview */ }
      const st = designStats(g.design), nm = (g.design.masts || []).filter((k) => !isSpecial(k)).length, ns = (g.design.masts || []).filter(isSpecial).length;
      mkEl("div", "font-size:11px;color:#cfe6fb", g.design.blocks.length + " blocks, " + g.design.mounts.length + " guns, " + nm + " masts" + (ns ? " + " + ns + " special" : "") + ", " + (g.design.ropes || []).length + " ropes\ncost " + Math.round(st.cost) + (g.design.windows && g.design.windows.length ? ", " + g.design.windows.length + " windows" : ""), card).style.whiteSpace = "pre";
      const row = mkEl("div", "display:flex;flex-wrap:wrap;gap:4px;margin-top:6px", null, card);
      const SB = ";display:inline-block;width:auto;margin:0;padding:4px 8px;font-size:12px;text-align:center";
      mkBtn(row, "Load", () => { const cp = cloneDesign(g.design); closeGallery(); opts.onLoad(cp); }, SB + ";background:#2f7a4c");
      let ow = false, del = false;
      const bOw = mkBtn(row, "Overwrite", () => {
        const cur = opts.getCurrent && opts.getCurrent(); if (!cur || !validDesign(cur)) return say2("Nothing valid to save here");
        if (!ow) { ow = true; bOw.textContent = "Sure? click again"; return; }
        g.design = cloneDesign(cur); g.saved = stamp(); saveShared(); say2("'" + g.name + "' replaced by the current ship"); render();
      }, SB);
      mkBtn(row, "Rename", () => {
        const nm = cleanName(); if (!nm) return say2("Type the new name in the box at the top first");
        if (galleryList().some((o, j) => j !== i && o.name.toLowerCase() === nm.toLowerCase())) return say2("That name is taken");
        g.name = nm; saveShared(); nameIn.value = ""; say2("Renamed to '" + nm + "'"); render();
      }, SB);
      const bDel = mkBtn(row, "Delete", () => {
        if (!del) { del = true; bDel.textContent = "Sure? click again"; return; }
        galleryList().splice(i, 1); saveShared(); say2("Deleted '" + g.name + "'"); render();
      }, SB + ";background:#8a3a2f");
    });
  };
  render();
}

// ---- SHIP vs SHIP: build two teams. Your team (left, you control one ship, the others are allies run by the AI) and the enemy team (right). Each team is a line of ships; the ship nearest the middle is the FRONT one.
const VS_MAX = 5;
function closeVersus() { if (GAL.vs) GAL.vs.remove(); GAL.vs = null; }
function openVersus() {
  closeVersus();
  const root = mkEl("div", "position:fixed;left:0;top:0;width:100%;height:100%;background:rgba(5,12,22,0.93);z-index:10000;pointer-events:auto;overflow-y:auto;color:#fff;font:13px/1.4 monospace", null, document.body);
  root.id = "cp-versus"; GAL.vs = root;
  const ships = [{ name: "Current ship", design: SH.design }].concat(galleryList());
  const cfg = game.__cpVsCfg, okIdx = (v) => Array.isArray(v) && v.length > 0 && v.length <= VS_MAX && v.every((q) => q && q.s >= 0 && q.s < ships.length);
  // a = your team, front first; b = the enemy team, front first; each entry { s: ship index, you }
  const T = cfg && okIdx(cfg.a) && okIdx(cfg.b) ? { a: cfg.a.map((q) => ({ s: q.s, you: !!q.you })), b: cfg.b.map((q) => ({ s: q.s, you: false })) } : { a: [{ s: 0, you: true }], b: [{ s: 0, you: false }] };
  if (!T.a.some((q) => q.you)) T.a[0].you = true;
  const head = mkEl("div", "display:flex;flex-wrap:wrap;align-items:center;gap:10px;padding:14px 18px;border-bottom:1px solid #3f6e99", null, root);
  mkEl("div", "font:bold 22px monospace;color:#ffd27a;margin-right:14px", "SHIP vs SHIP", head);
  const msg = mkEl("div", "padding:6px 18px;min-height:18px;color:#ffd27a", "Build the two teams: add ships below. The ship marked YOU is the one you sail; the rest of your team are allies run by the computer.", root);
  const HB = ";display:inline-block;width:auto;margin:0;padding:6px 14px;text-align:center";
  const save = () => { game.__cpVsCfg = { a: T.a.map((q) => ({ s: q.s, you: q.you })), b: T.b.map((q) => ({ s: q.s })) }; };
  mkBtn(head, "PLAY", () => {
    const all = T.a.concat(T.b);
    for (const q of all) { const d = ships[q.s].design; if (!validDesign(d)) { msg.textContent = "'" + ships[q.s].name + "' has a problem and cannot sail"; return; } if (!d.blocks.length) { msg.textContent = "A ship needs a hull"; return; } }
    const mk = (q) => ({ design: cloneDesign(ensureInterior(cloneDesign(ships[q.s].design))), name: ships[q.s].name, you: !!q.you });
    const fa = T.a.map(mk), fb = T.b.map(mk), you = fa.find((q) => q.you) || fa[0];
    save();
    game.__cpVs = { on: true, mine: you.design, enemy: fb[0].design, mineName: you.name, enemyName: fb[0].name, dist: Math.max(300, +dMid.value || 1200), fleet: { a: fa, b: fb }, mid: Math.max(100, +dMid.value || 1200), gap: Math.max(0, +dGap.value || 0) };
    closeVersus(); gotoScene("Main");
  }, HB + ";background:#a8601a;border-color:#ffd27a;font-weight:bold");
  mkBtn(head, "Back", () => { save(); closeVersus(); }, HB);
  const meters = (v) => v + " px  (" + (v >= 12000 ? (v / 12 / 1000).toFixed(2) + " km" : Math.round(v / 12) + " m") + ")";
  const slider = (label, min, max, step, val, key) => {
    const w = mkEl("div", "display:flex;align-items:center;gap:8px;margin-left:16px;color:#cfe6fb", null, head);
    mkEl("span", "", label, w);
    const el = mkEl("input", "width:170px", null, w); el.type = "range"; el.min = String(min); el.max = String(max); el.step = String(step); el.value = String(val);
    const lab = mkEl("span", "min-width:130px;color:#ffd27a", "", w), sh = () => { lab.textContent = meters(+el.value); game[key] = +el.value; };
    el.addEventListener("input", sh); el.addEventListener("change", sh); sh();
    return el;
  };
  const dMid = slider("Between the teams:", 100, 18000, 100, game.__cpVsMid || game.__cpVsDist || 1200, "__cpVsMid");
  const dGap = slider("Between ships of a team:", 0, 3000, 50, game.__cpVsGap === undefined ? 150 : game.__cpVsGap, "__cpVsGap");
  const lineBox = mkEl("div", "padding:10px 18px 0", null, root);
  const pickBox = mkEl("div", "padding:6px 18px 30px", null, root);
  const small = ";display:inline-block;width:auto;margin:0 2px 0 0;padding:2px 7px;font-size:12px;text-align:center";
  const card = (parent, s, on, col, flip) => {
    const c = mkEl("div", "width:150px;padding:6px;background:" + (on ? "rgba(40,90,60,0.95)" : "rgba(20,44,70,0.9)") + ";border:2px solid " + (on ? col : "#5d93c4") + ";border-radius:6px", null, parent);
    mkEl("div", "font:bold 12px monospace;color:#ffd27a;overflow:hidden;white-space:nowrap", s.name, c);
    const cv = mkEl("canvas", "display:block;margin:4px 0;border-radius:4px;width:136px;height:76px", null, c); cv.width = 136; cv.height = 76; if (flip) cv.style.transform = "scaleX(-1)";          // the enemy team faces left
    try { drawThumb(cv, s.design); } catch (e) { /* no preview */ }
    mkEl("div", "font-size:10px;color:#cfe6fb;margin-bottom:3px", (s.design.mounts || []).length + " guns, " + (s.design.masts || []).length + " masts", c);
    return c;
  };
  const move = (arr, i, d) => { const j = i + d; if (j < 0 || j >= arr.length) return; const t = arr[i]; arr[i] = arr[j]; arr[j] = t; };
  const render = () => {
    Array.from(lineBox.children).forEach((c) => c.remove()); Array.from(pickBox.children).forEach((c) => c.remove());
    mkEl("div", "color:#9cc7ee;margin-bottom:6px", "THE BATTLE LINE as it will start. The ship next to the middle gap is the FRONT of its team. Use the arrows to change who is in front.", lineBox);
    const row = mkEl("div", "display:flex;align-items:stretch;gap:10px;overflow-x:auto;padding-bottom:8px", null, lineBox);
    const side = (arr, key, title, col, rev) => {                // rev: your team is drawn rear -> front (left to right), the enemy front -> rear
      const g = mkEl("div", "padding:6px 8px;border:1px dashed " + col + ";border-radius:8px", null, row);
      mkEl("div", "font:bold 14px monospace;color:" + col + ";margin-bottom:6px", title + "  (" + arr.length + "/" + VS_MAX + ")", g);
      const inner = mkEl("div", "display:flex;gap:8px", null, g);
      const idx = arr.map((_, i) => i); if (rev) idx.reverse();
      idx.forEach((i, pos) => {
        const q = arr[i], c = card(inner, ships[q.s], key === "a" && q.you, col, key === "b");
        mkEl("div", "font-size:10px;color:" + col, i === 0 ? "FRONT" : i === arr.length - 1 ? "REAR" : "", c);
        const bt = mkEl("div", "display:flex;flex-wrap:wrap;gap:2px", null, c);
        mkBtn(bt, "◀", () => { move(arr, i, rev ? 1 : -1); render(); }, small);
        mkBtn(bt, "▶", () => { move(arr, i, rev ? -1 : 1); render(); }, small);
        if (key === "a") mkBtn(bt, q.you ? "YOU" : "make me", () => { arr.forEach((o) => { o.you = false; }); q.you = true; render(); }, small + (q.you ? ";background:#2f7a4c" : ""));
        mkBtn(bt, "✕", () => {
          if (arr.length <= 1) { msg.textContent = "Each team needs at least one ship"; return; }
          arr.splice(i, 1); if (key === "a" && !arr.some((o) => o.you)) arr[0].you = true; render();
        }, small + ";background:#8a3a2f");
      });
    };
    side(T.a, "a", "YOUR TEAM", "#7fe0a0", true);
    mkEl("div", "align-self:center;color:#ffd27a;font:bold 18px monospace;padding:0 6px", "◀ middle ▶", row);
    side(T.b, "b", "ENEMY TEAM", "#ff9a8a", false);
    mkEl("div", "font:bold 15px monospace;color:#ffd27a;margin:10px 0 6px", "ADD A SHIP", pickBox);
    const wrap = mkEl("div", "display:flex;flex-wrap:wrap;gap:10px", null, pickBox);
    ships.forEach((s, i) => {
      const c = card(wrap, s, false, "#5d93c4"), bt = mkEl("div", "display:flex;gap:4px", null, c);
      mkBtn(bt, "+ my team", () => { if (T.a.length >= VS_MAX) { msg.textContent = "A team can have at most " + VS_MAX + " ships"; return; } T.a.push({ s: i, you: false }); render(); }, small + ";background:#2f7a4c");
      mkBtn(bt, "+ enemy", () => { if (T.b.length >= VS_MAX) { msg.textContent = "A team can have at most " + VS_MAX + " ships"; return; } T.b.push({ s: i, you: false }); render(); }, small + ";background:#8a3a2f");
    });
  };
  render();
}
