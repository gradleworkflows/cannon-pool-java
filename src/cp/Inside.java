package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Data.*;

/** inside.js: the interior at sea (recoil, falling guns, broken decks and beams, leaks and flooding). */
public final class Inside {
  private Inside() {}
  public static final int LEAK_MAX = 24, VOID_MAX = 160; public static final double PLANK_PX = 12, LEAK_K = 1.0e-6;
  public static void init(Body b, Design design) {
    b.voids = new ArrayList<>(); b.leaks = new ArrayList<>(); b.water = 0; b.wAcc = 0; b.leakT = 0; b.wetLeaks = 0;
    double A = 0, yLo = 1e9, yHi = -1e9, sx = 0;
    for (Body.Blk bl : b.blocks) { A += bl.area; sx += bl.gx * bl.area; for (double[] p : bl.pts) { yLo = Math.min(yLo, p[1]); yHi = Math.max(yHi, p[1]); } }
    b.wx = A > 0 ? sx / A : 0; b.wy = yLo + 0.72 * (yHi - yLo);
    b.wres = Math.max(0.06 * A * A2M * RHO, A * A2M * RHO - b.M);
    b.sil = design.blocks; b.outline = new ArrayList<>(); for (Struct.Edge e : Struct.hullEdges(design.blocks)) b.outline.add(new double[][] { e.p, e.q });
    if (!design.mounts.isEmpty() || !design.decks.isEmpty() || !design.beams.isEmpty() || !design.walls.isEmpty() || !design.beds.isEmpty() || !design.stairs.isEmpty()) { b.idz = design.runCopy(); b.intDirty = true; }
  }

  static World W() { return World.S; }
  public static double outlineDist(Body b, double x, double y) { double d = 1e9; for (double[][] e : b.outline) { double r = distSeg(x, y, e[0], e[1])[0]; if (r < d) d = r; } return d; }

  public static void checkGuns(Body b) { b.ckPos = 0; b.ckOn = true; checkSome(b, 1e9); }
  /** the support of the guns, a few at a time (about 3 ms a frame) so a ship with hundreds of guns does not stall when something breaks */
  public static void checkSome(Body b, double ms) {
    Design z = b.idz; if (z == null) { b.ckOn = false; return; } long t0 = System.nanoTime();
    while (b.ckOn && b.ckPos < b.cannons.size()) { int i = b.ckPos++; Body.Gun cn = b.cannons.get(i); if (cn.alive) { Struct.Support s = Struct.gunSupport(z, i); if (s.kind.equals("none") || s.staticRatio > 1) cannonFall(b, cn, "unsupported"); } if ((System.nanoTime() - t0) / 1e6 > ms) return; }
    b.ckOn = false;
  }
  /** wood tires with every hard shot; solid iron barely does (it springs back), so a thick iron frame outlasts a wooden one many times over */
  static double wearRate(int w) { return Timbers.structOf(w).iron ? IRON_WEAR : 1; }
  static double wearCap(int w) { return Timbers.structOf(w).iron ? 0.4 : 0.85; }
  static final double IRON_WEAR = 0.12;
  static void wearPart(Design z, Struct.Weak w, double amt) {
    if (w == null) return;
    if (w.k.equals("beam") && w.i < z.beams.size()) { Design.Beam B = z.beams.get(w.i); B.wear = Math.min(wearCap(B.w), B.wear + amt * wearRate(B.w)); }
    else if (w.k.equals("deck") && w.i < z.decks.size()) { Design.Deck D = z.decks.get(w.i); D.wear = Math.min(wearCap(D.w), D.wear + amt * wearRate(D.w)); }
  }
  static double[] at(Body b, Struct.Model M, int n) { return b.worldOf(M.nodes.get(n).x, M.nodes.get(n).y); }
  /** the weakest part of the structure gives way; false when what gave way is the hull itself under the gun */
  public static boolean breakPart(Body b, Struct.Eval sEv, Struct.Model M) {
    Design z = b.idz; Struct.Weak w = sEv.weak; if (w == null) return false;
    if (w.k.equals("beam") && w.i >= 0 && w.i < z.beams.size()) {
      Struct.Mem m = w.mem >= 0 && w.mem < M.mem.size() ? M.mem.get(w.mem) : null; Design.Beam B = z.beams.get(w.i); double[] p = m != null ? at(b, M, m.n0) : b.worldOf(B.a[0], B.a[1]);
      z.beams.remove(w.i); W().fx(p[0], p[1], 0.6, 0.25, "210;170;110"); if (b.player) W().say("A beam under the guns snapped!"); return true;
    }
    if (w.k.equals("deck") && w.i >= 0 && w.i < z.decks.size()) {
      Struct.Mem m = w.mem >= 0 && w.mem < M.mem.size() ? M.mem.get(w.mem) : null; Design.Deck D = z.decks.get(w.i); if (m == null) return false;
      double xa = Math.min(M.nodes.get(m.n0).x, M.nodes.get(m.n1).x) - 3, xb = Math.max(M.nodes.get(m.n0).x, M.nodes.get(m.n1).x) + 3; double[] p = at(b, M, m.n0);
      ArrayList<Design.Deck> nd = new ArrayList<>();
      if (xa - D.x0 >= 8) { Design.Deck d = D.copy(); d.x1 = xa; d.full = false; nd.add(d); }
      if (D.x1 - xb >= 8) { Design.Deck d = D.copy(); d.x0 = xb; d.full = false; nd.add(d); }
      z.decks.remove(w.i); z.decks.addAll(w.i, nd); W().fx(p[0], p[1], 0.7, 0.25, "210;170;110"); if (b.player) W().say("A deck cracked under the recoil!"); return true;
    }
    if ((w.k.equals("floor") || w.k.equals("wall")) && w.i >= 0) {
      boolean ch = false; Struct.Node nx = M.nodes.get(w.i); double[] p = at(b, M, w.i);
      for (Struct.Mem m : M.mem) if ((m.n0 == w.i || m.n1 == w.i) && m.k.equals("beam")) { if (m.src >= 0 && m.src < z.beams.size()) { z.beams.get(m.src).dead = true; ch = true; } }
      z.beams.removeIf(B -> B.dead);
      for (Struct.Mem m : M.mem) if ((m.n0 == w.i || m.n1 == w.i) && m.k.equals("deck")) { if (m.src >= 0 && m.src < z.decks.size()) { Design.Deck D = z.decks.get(m.src); if (Math.abs(D.x0 - nx.x) < Math.abs(D.x1 - nx.x)) D.x0 += 14; else D.x1 -= 14; D.full = false; ch = true; } }
      z.decks.removeIf(D -> D.x1 - D.x0 < 8);
      if (ch) { W().fx(p[0], p[1], 0.7, 0.25, "210;170;110"); if (b.player) W().say("The hull gave way under a support!"); }
      return ch;
    }
    return false;
  }
  public static void recoilCheck(Body b, Body.Gun cn) {
    Design z = b.idz; if (z == null) return; int i = b.cannons.indexOf(cn); if (i < 0 || !cn.alive) return;
    { Struct.Model M0 = Struct.structOfDesign(z);      // a gun that the support check already found comfortable needs no solving at every shot (hundreds of guns fired together stalled the game)
      if (M0.sup == null || i >= M0.sup.length || M0.sup[i] == null) { if (!b.ckOn) { b.ckOn = true; b.ckPos = 0; } return; }
      if (M0.sup[i].ratio <= 0.75 && !M0.sup[i].kind.equals("none")) return; }
    for (int it = 0; it < 6; it++) {
      Struct.Shot s = Struct.gunShot(z, i, cn.aim); if (s.kind.equals("none")) break;
      if (s.ratio <= 1) {
        if (s.ratio > 0.8) { wearPart(z, s.weak, (s.ratio - 0.8) * 0.12); if (b.player && s.ratio > 0.92 && (b.groanT == 0 || W().t - b.groanT > 6)) { b.groanT = W().t; W().say("The supports groan under the recoil of the " + CANNONS[cn.type].name.toLowerCase() + "!"); } }
        if (it > 0) b.intDirty = true; return;
      }
      Struct.Eval ev = new Struct.Eval(); ev.weak = s.weak;
      if (!breakPart(b, ev, s.M)) break; b.intDirty = true;
    }
    cannonFall(b, cn, "recoil");
  }
  public static void cannonFall(Body b, Body.Gun cn, String why) {
    if (!cn.alive) return;
    Cannon t = CANNONS[cn.type]; Design z = b.idz; double W0 = Interior.gunWeight(t), x = cn.mx, y0 = cn.my;
    cn.alive = false; b.dirty = true; double[] base = b.worldOf(x, y0); W().fx(base[0], base[1], 0.9, 0.3, "255;200;120");
    ArrayList<Integer> idx = new ArrayList<>();
    if (z != null) { for (int i = 0; i < z.decks.size(); i++) if (Interior.deckAt(z.decks.get(i), x) && Interior.dkTop(z.decks.get(i), x) > y0 - 5) idx.add(i); final Design zz = z; idx.sort((a, c) -> Double.compare(Interior.dkTop(zz.decks.get(a), x), Interior.dkTop(zz.decks.get(c), x))); }
    double[] caps = new double[idx.size()]; for (int k = 0; k < idx.size(); k++) caps[k] = Struct.structProbeCap(z, x, Interior.dkC(z.decks.get(idx.get(k)), x), 1);
    double hw0 = Math.max(9, t.wid * 0.9 + Math.sqrt(W0) * 0.3), mult = 1, fall = 0, lastY = y0, hw = hw0; ArrayList<double[]> cuts = new ArrayList<>(); boolean stopped = false;
    if (z != null && cn.band == Design.NOBAND) { for (double[][] sh : Break.raggedShapes(base[0], base[1], hw0 * 0.9, hw0 * 0.7, Math.PI / 2, 4)) { ArrayList<double[][]> one = new ArrayList<>(); one.add(sh); Break.carveHull(b, one, 0); } }
    for (int k = 0; k < idx.size(); k++) {
      if (stopped) break; int i = idx.get(k); Design.Deck D = z.decks.get(i); fall += Math.max(0, Interior.dkTop(D, x) - lastY);
      double imp = W0 * (1 + fall / 25) * mult;
      if (imp > caps[k]) {
        double wide = hw0 * clamp(Math.sqrt(imp / Math.max(1, caps[k])), 1, 2.2); cuts.add(new double[] { i, x - wide, x + wide }); hw = Math.max(hw, wide);
        double[] p = b.worldOf(x, Interior.dkTop(D, x)); W().fx(p[0], p[1], 0.6, 0.25, "200;160;100"); mult *= 0.72; fall = 0; lastY = Interior.dkTop(D, x) + Interior.dkT(D, x);
      } else { stopped = true; double[] p = b.worldOf(x, Interior.dkTop(D, x)); W().fx(p[0], p[1], 0.4, 0.2, "200;160;100"); }
    }
    if (z != null && !cuts.isEmpty()) {
      ArrayList<Design.Deck> nd = new ArrayList<>();
      for (int i = 0; i < z.decks.size(); i++) {
        Design.Deck D = z.decks.get(i); double[] c = null; for (double[] q : cuts) if ((int) q[0] == i) { c = q; break; }
        if (c == null) { nd.add(D); continue; }
        if (c[1] - D.x0 >= 8) { Design.Deck d = D.copy(); d.x1 = Math.min(D.x1, c[1]); d.full = false; nd.add(d); }
        if (D.x1 - c[2] >= 8) { Design.Deck d = D.copy(); d.x0 = Math.max(D.x0, c[2]); d.full = false; nd.add(d); }
      }
      z.decks.clear(); z.decks.addAll(nd);
    }
    double[] bottom = null;
    if (!stopped && z != null) {
      double[] col = Interior.hullColumn(z, x);
      if (col != null) {
        double plank = PLANK_PX * b.thick, by = col[1]; double[] p = b.worldOf(x, by - Math.min(plank * 1.1, 22)); double imp = W0 * (1 + fall / 25) * mult; bottom = p;
        ArrayList<Body.Blk> al = new ArrayList<>(); for (Body.Blk k : b.blocks) if (k.alive) al.add(k);
        Body.Blk bl = Body.hostBlock(al, x, by - 3); if (bl == null) for (Body.Blk k : b.blocks) if (k.alive && pointInPolyAny(k.pts, x, by - 3)) { bl = k; break; }
        if (bl != null) Break.punch(b, bl, p[0], p[1], clamp(5 + Math.sqrt(W0) * 0.5, 8, 34), 0, 520, clamp(imp * 0.35, 30, 520));
        if (b.player) W().say("The " + t.name.toLowerCase() + " crashed through the ship's bottom!");
      }
    } else if (b.player) W().say(!cuts.isEmpty() ? "The " + t.name.toLowerCase() + " broke through " + cuts.size() + (cuts.size() > 1 ? " decks!" : " deck!") : "The " + t.name.toLowerCase() + " fell from its mounting!");
    if (z != null) { double reach = hw + 4; z.beams.removeIf(B -> { double[] tp = Interior.beamTop(B); return Math.abs(tp[0] - x) < reach && Interior.beamBot(B)[1] > y0 && Math.abs(B.b[0] - x) < reach; }); }
    double[] dbg = bottom != null ? bottom : base; double w = t.wid / 2;
    Combat.DebPiece dp = new Combat.DebPiece(); dp.pts = new double[][] { { dbg[0] - 6, dbg[1] - w }, { dbg[0] + t.len * 0.8, dbg[1] - w + 1 }, { dbg[0] + t.len * 0.8, dbg[1] + w - 1 }, { dbg[0] - 6, dbg[1] + w } }; dp.mat = "metal";
    ArrayList<Combat.DebPiece> dl = new ArrayList<>(); dl.add(dp); Combat.spawnDebris(b, dl, dbg, 14, 0.3);
    if (z != null) b.intDirty = true;
  }

  public static void cutInterior(Body b, List<double[][]> Cs) {
    Design z = b.idz; if (z == null || (z.decks.isEmpty() && z.beams.isEmpty() && z.walls.isEmpty())) return;
    java.util.function.BiPredicate<Double, Double> inC = (x, y) -> { for (double[][] C : Cs) if (pointInPolyAny(C, x, y)) return true; return false; };
    boolean ch = false; ArrayList<Design.Deck> nd = new ArrayList<>();
    for (Design.Deck D : z.decks) {
      ArrayList<double[]> runs = new ArrayList<>(); double[] cur = null;
      for (double x = D.x0; x <= D.x1 + 2.9; x += 3) { double xx = Math.min(x, D.x1); boolean cut = inC.test(xx, Interior.dkC(D, xx)) || inC.test(xx, Interior.dkTop(D, xx) + 1); if (!cut) { if (cur == null) { cur = new double[] { xx, xx }; runs.add(cur); } else cur[1] = xx; } else cur = null; }
      if (runs.size() == 1 && runs.get(0)[0] <= D.x0 + 0.1 && runs.get(0)[1] >= D.x1 - 0.1) { nd.add(D); continue; }
      ch = true; for (double[] r : runs) if (r[1] - r[0] >= 8) { Design.Deck d = D.copy(); d.x0 = r[0]; d.x1 = r[1]; d.full = false; nd.add(d); }
    }
    ArrayList<Design.Beam> nb = new ArrayList<>();
    for (Design.Beam B : z.beams) {
      int n = (int) Math.max(3, Math.ceil(Interior.beamLen(B) / 4)); boolean hit = false;
      for (int i = 0; i <= n; i++) if (inC.test(B.a[0] + (B.b[0] - B.a[0]) * i / n, B.a[1] + (B.b[1] - B.a[1]) * i / n)) { hit = true; break; }
      if (hit) ch = true; else nb.add(B);
    }
    ArrayList<Design.Wall> nw = new ArrayList<>();
    for (Design.Wall W : z.walls) {
      int n = (int) Math.max(3, Math.ceil(W.len() / 4)); boolean hit = false;
      for (int i = 0; i <= n; i++) if (inC.test(W.a[0] + (W.b[0] - W.a[0]) * i / n, W.a[1] + (W.b[1] - W.a[1]) * i / n)) { hit = true; break; }
      if (hit) ch = true; else nw.add(W);
    }
    ArrayList<Design.Stair> ns = new ArrayList<>();
    for (Design.Stair S : z.stairs) {                       // wooden stairs break at a touch; iron ones only when the cut takes most of them
      int n = (int) Math.max(4, Math.ceil(S.len() / 4)), in = 0; for (int i = 0; i <= n; i++) if (inC.test(S.x0 + (S.x1 - S.x0) * i / n, S.y0 + (S.y1 - S.y0) * i / n)) in++;
      boolean iron = Timbers.structOf(S.w).iron; if (iron ? in > n / 2 : in > 0) ch = true; else ns.add(S);
    }
    if (ch) { z.stairs.clear(); z.stairs.addAll(ns); z.walls.clear(); z.walls.addAll(nw); z.decks.clear(); z.decks.addAll(nd); z.beams.clear(); z.beams.addAll(nb); b.intDirty = true;
      // beds and furniture stand on a floor: when the deck under them is gone, or a hole opens at them, they are gone too (they never hang in the air)
      for (java.util.Iterator<Design.Bed> it = z.beds.iterator(); it.hasNext(); ) { Design.Bed bd = it.next(); if (inC.test(bd.x, bd.y - bd.h() / 2) || inC.test(bd.x, bd.y + 2) || Double.isNaN(Nav.surfaceNear(z, bd.x, bd.y, 4))) it.remove(); }
      for (java.util.Iterator<Design.Furn> it = z.furn.iterator(); it.hasNext(); ) { Design.Furn f = it.next(); if (inC.test(f.x, f.y - 8) || inC.test(f.x, f.y + 2) || Double.isNaN(Nav.surfaceNear(z, f.x, f.y, 6))) it.remove(); }
      for (java.util.Iterator<Design.HDoor> it = z.hdoors.iterator(); it.hasNext(); ) { Design.HDoor k = it.next(); if (inC.test(k.x - k.face * 4, k.y - Design.HDoor.H / 2)) it.remove(); }
    }
  }

  public static final double WRES_REF = 45;
  public static void addLeak(Body b, double wx, double wy, double r) {
    double[] L = b.localOf(wx, wy); double A = Math.PI * r * r;
    for (Body.Leak l : b.leaks) if (Jx.hypot(l.x - L[0], l.y - L[1]) < Math.max(l.r, r) * 0.9) { l.A = Math.min(3500, l.A + A * 0.6); l.r = Math.sqrt(l.A / Math.PI); return; }
    if (b.leaks.size() >= LEAK_MAX) return;
    Body.Leak l = new Body.Leak(); l.x = L[0]; l.y = L[1]; l.A = A; l.r = r; b.leaks.add(l);
  }
  public static void leakFromCut(Body b, double[][] C) {
    if (b.outline == null || b.outline.isEmpty() || C.length < 3) return;
    double A = Math.abs(polyArea(C)); if (A < 90) return; double T = PLANK_PX * b.thick, depth = 0, nd = 1e9; double[] near = null;
    for (double[] v : C) { double d = outlineDist(b, v[0], v[1]); if (d < nd) { nd = d; near = v; } if (d > depth) { boolean in = false; for (Block bl : b.sil) if (pointInPolyAny(bl.pts, v[0], v[1])) { in = true; break; } if (in) depth = d; } }
    if (depth < T || near == null) return;
    double[] w = b.worldOf(near[0], near[1]); addLeak(b, w[0], w[1], clamp(Math.sqrt(A / Math.PI) * 0.75, 3, 26));
  }
  public static void updateInside(Body b, double dt) {
    if (b.intDirty) { b.intDirty = false; b.ckPos = 0; b.ckOn = true; }
    if (b.ckOn) checkSome(b, 3);
    if (b.leaks == null || b.leaks.isEmpty()) return;
    b.leakT += dt;
    if (b.player && !b.sunk) { double pl = Jobs.plug(W().jobQ) * 0.5 * dt; if (pl > 0) for (Body.Leak l : b.leaks) { l.A *= 1 - pl; l.r = Math.sqrt(l.A / Math.PI); } b.leaks.removeIf(l -> l.A < 6); }   // the carpenter plugs the leaks
    else if (!b.player && !b.sunk && !b.debris && b.squad != null) { int n = 0, tot = 0; for (Crew c : b.squad.everyone()) { tot++; if (!c.dead() && !c.inWater) n++; }       // an enemy ship's hands patch holes too: slower than a master carpenter, and only as long as it has men left
      double pl = tot == 0 ? 0 : 0.004 * Math.min(1, n / 6.0) * (double) n / tot * dt; if (pl > 0) { for (Body.Leak l : b.leaks) { l.A *= 1 - pl; l.r = Math.sqrt(l.A / Math.PI); } b.leaks.removeIf(l -> l.A < 6); } }
    if (b.leakT > 1.5) { b.leakT = 0; b.leaks.removeIf(l -> { for (Body.Blk bl : b.blocks) if (bl.alive && ptNearPoly(bl.pts, l.x, l.y, 40)) return false; return true; }); }
    double inflow = 0; int wet = 0; double c0 = b.wres * Math.min(1, WRES_REF / Math.max(1, b.wres));
    Compart C = b.leaks.isEmpty() ? b.comp : Compart.of(b);
    double[] room = null; if (C != null && !b.leaks.isEmpty()) { room = new double[C.n]; C.refresh -= dt; if (C.refresh <= 0) { C.refresh = 0.5; C.sea(b); } }
    for (Body.Leak l : b.leaks) {
      double[] P = b.worldOf(l.x, l.y); double d = P[1] - W().surfaceY(P[0]); if (d <= 0) continue;
      wet++; double q = LEAK_K * 314 * Math.pow(l.A / 314, 0.8) * Math.sqrt(d + 6) * (b.player ? Jobs.inflow(W().jobQ) : 1); inflow += q;
      if (room != null) { int r = C.roomAt(l.x, l.y); if (r >= 0) room[r] += c0 * q * dt; }
      if (Rng.random() < dt * 2) W().fx(P[0], P[1], 0.15, 0.12, "190;225;245");
    }
    b.wetLeaks = wet;
    if (inflow > 0) {
      double dw = 0;
      if (room != null) { for (int r = 0; r < C.n; r++) { double add = Math.max(0, Math.min(room[r], C.capEff[r] - C.w[r])); C.w[r] += add; dw += add; } b.water = Math.min(b.wres * 1.25, C.total()); }   // each room takes water only up to the sea outside it
      else { dw = c0 * inflow * dt; b.water = Math.min(b.wres * 1.25, b.water + dw); }
      if (C != null) C.flow(dt);
      b.wAcc += dw;
      if (b.wAcc > 0.004 * b.wres) { b.wAcc = 0; b.dirty = true; }
      if (!b.sunk && !b.debris && b.water > b.wres * 1.1) Combat.sinkBody(b);
    }
  }
  public static List<Body.ExpPart> silParts(Body b) { if (b.silParts == null) b.silParts = Body.expand(b.sil != null ? b.sil : new ArrayList<Block>()); return b.silParts; }
  public static void silDrop(Body b, List<Body.Blk> blocks) {
    if (b.sil == null) return;
    List<Body.ExpPart> parts = silParts(b);
    for (Body.Blk bl : blocks) {
      double[][] C = bl.pts; ArrayList<Body.ExpPart> nx = new ArrayList<>();
      for (Body.ExpPart pt : parts) {
        if (satGap(pt.pts, C) >= -0.5) { nx.add(pt); continue; }
        ArrayList<Cut.Piece> in = new ArrayList<>(); in.add(new Cut.Piece(pt.pts, pt.inner, null));
        for (Cut.Piece q : Cut.carvePolys(in, C, 6)) { Body.ExpPart e = new Body.ExpPart(); e.pts = q.pts; e.inner = q.inner; e.mat = pt.mat; e.wood = pt.wood; e.tex = pt.tex; e.cl = pt.cl; e.src = pt.src; e.tint = pt.tint; nx.add(e); }
      }
      parts = nx;
    }
    b.silParts = parts; b.silVer++; b.innerCache = null;
    if (b.idz != null) { ArrayList<double[][]> cs = new ArrayList<>(); for (Body.Blk bl : blocks) cs.add(bl.pts); cutInterior(b, cs); }
  }
}
