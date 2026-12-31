package cp.draw;

import cp.*;

/** Draws a squad in the ship's design coordinates (through the ship's own transform at sea). Only the crew that can be seen are drawn. */
public final class CrewDraw {
  private CrewDraw() {}
  /** design coordinates -> painter space for a ship (identity when the squad has no ship) */
  public static double[] frame(Body b) {
    if (b == null) return new double[] { 1, 0, 0, 1, 0, 0 };
    double c = Math.cos(b.ang), s = Math.sin(b.ang);
    return new double[] { c, s, -s, c, b.x - b.cx * c + b.cy * s, b.y - b.cx * s - b.cy * c };
  }
  /** a closed fist (a rounded knuckled shape, shaded) at each point the fighter's other hand should be */
  static final double[][] FIST_BACK = { { -1.0, -0.2 }, { -0.7, -0.8 }, { 0.2, -0.92 }, { 0.9, -0.72 }, { 1.12, -0.2 }, { 1.06, 0.42 }, { 0.7, 0.84 }, { -0.1, 0.88 }, { -0.82, 0.52 } };
  static final double[][][] FIST_FINGERS = { { { 0.15, -0.62 }, { 1.0, -0.6 }, { 1.05, -0.38 }, { 0.15, -0.4 } }, { { 0.15, -0.2 }, { 1.08, -0.18 }, { 1.1, 0.04 }, { 0.15, 0.02 } }, { { 0.15, 0.22 }, { 1.06, 0.24 }, { 1.04, 0.46 }, { 0.15, 0.44 } } };
  static final double[][] FIST_THUMB = { { -0.2, 0.2 }, { 0.5, 0.12 }, { 0.98, 0.36 }, { 0.92, 0.7 }, { 0.3, 0.8 }, { -0.25, 0.62 } };
  static final double[][] FIST_KNUCKLES = { { 0.1, -0.86 }, { 0.85, -0.68 }, { 1.0, -0.5 }, { 0.15, -0.66 } };
  /** a closed fist (side view: back of the hand, three curled finger rows, the thumb across them) at each point the fighter's other hand should be */
  static void fists(Painter dr, double[] W, Crew c, double alpha) {
    double[][] fs = c.fists(); if (fs.length == 0) return; int[] sk = CaptainSprite.skinOf(c); double r = 0.06 * Nav.CREW_PX;
    for (double[] f : fs) {
      fistPoly(dr, W, f, r * 1.1, FIST_BACK, sk, 0.6, alpha);       // the darker rim all round
      fistPoly(dr, W, f, r, FIST_BACK, sk, 1.0, alpha);              // back of the hand
      for (double[][] fg : FIST_FINGERS) fistPoly(dr, W, f, r, fg, sk, 0.8, alpha);   // curled finger rows, a little in shadow
      fistPoly(dr, W, f, r, FIST_THUMB, sk, 1.08, alpha);            // the thumb lies across, lit
      fistPoly(dr, W, f, r, FIST_KNUCKLES, sk, 1.2, alpha * 0.9);     // the knuckles catch the light
    }
  }
  static void fistPoly(Painter dr, double[] W, double[] f, double r, double[][] pts, int[] sk, double k, double alpha) {
    double[][] q = new double[pts.length][]; for (int i = 0; i < pts.length; i++) q[i] = CrewRig.ap(W, f[0] + pts[i][0] * r, f[1] + pts[i][1] * r);
    dr.fill(q, Math.min(255, sk[0] * k), Math.min(255, sk[1] * k), Math.min(255, sk[2] * k), alpha);
  }
  public static void drawSquad(Painter dr, Squad sq, double alpha) {
    if (sq == null || sq.crew.isEmpty() && sq.guests.isEmpty() && sq.captain == null) return; CrewRig.load(); double[] F = frame(sq.body); java.util.ArrayList<Crew> all = new java.util.ArrayList<>(sq.crew); all.addAll(sq.guests); if (sq.captain != null && sq.captain.sq == sq && sq.captain.raid < 2) all.add(sq.captain);
    if (sq.showInside && sq.layers != null) { int vn = sq.viewNo(); all.removeIf(c -> c.layerNo() != vn); }
    { all.sort(java.util.Comparator.comparingInt(c -> c.pierceT > 0 ? -1 : c.isCap() ? 1 << 20 : c.fig)); }      // sailors of one kind are drawn together (their pictures share atlas pages, so they become one draw call); the captain stays on top
    for (int pass = 0; pass < 2; pass++) for (Crew c : all) {
      if ((c.dead() ? 0 : 1) != pass || !c.rig.init) continue;
      { long nw = System.nanoTime(); double dtf = c.fadeT == 0 ? 0.016 : Math.min(0.1, (nw - c.fadeT) * 1e-9); if (pass == 0 || c.fadeT != nw) { c.fadeT = nw; c.fadeA = Math.max(0, Math.min(1, c.fadeA + (c.visible() ? 1 : -1) * dtf * 2.2)); } if (c.dead() && c.visible()) c.fadeA = 1; }
      double hd = sq.showInside ? -1 : c.hatchDepth(), hf = 1; if (hd >= 0 && hd < Crew.HATCH_SHOW) { c.fadeA = 1; hf = 1 - Math.max(0, hd - 4) / (Crew.HATCH_SHOW - 4); }   // down a hatch: seen to the chest, then gone below the deck
      if (c.fadeA < 0.02) continue;
      if (c.rd != null) { Ragdoll rg = c.rd; double[] Wr = CrewRig.mul(F, CrewRig.mul(CrewRig.T(rg.px(), rg.py()), CrewRig.S(rg.face, 1))); CrewRig.Look lr = new CrewRig.Look(); lr.fig = c.fig; lr.main = c.main; lr.off = c.off; lr.alpha = alpha * c.fadeA * hf; if (c.team() == 1) { lr.tr = 255; lr.tg = 232; lr.tb = 232; } RagSprite.draw(dr, F, rg, rg.rig, lr); { double[][] rp = new double[CrewRig.NP][]; for (int i = 0; i < rp.length; i++) rp[i] = new double[] { (rg.x[i] - rg.px()) * rg.face, rg.y[i] - rg.py() }; Wounds.draw(dr, Wr, c, rp, lr.alpha); } continue; }
      double[] W = CrewRig.mul(F, CrewRig.mul(CrewRig.T(c.x + c.stX + c.leanShiftX(), c.y), CrewRig.S(c.face, 1)));
      if (c.act == CrewAnim.A_CRAWLR) { double th = Math.atan(Math.tan(c.tilt)); W = CrewRig.mul(F, CrewRig.mul(CrewRig.T(c.x + c.stX + c.leanShiftX(), c.y - Crew.HAND_UP), CrewRig.mul(CrewRig.R(th), CrewRig.mul(CrewRig.T(0, Crew.HAND_UP), CrewRig.S(c.face, 1))))); }   // on a ratline the body lies along the rope, turning about the hands
      if (c.act == CrewAnim.A_CRAWL) W = CrewRig.mul(F, CrewRig.mul(CrewRig.T(c.x + c.stX + c.leanShiftX(), c.y), CrewRig.mul(CrewRig.R(Math.atan(c.slope())), CrewRig.S(c.face, 1))));   // lying on a sloping deck: the whole body turns with it
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = c.fig; lk.main = c.act == CrewAnim.A_CRAWL || c.act == CrewAnim.A_CRAWLR ? null : c.wield(); lk.flip = c.grip == 2; lk.off = c.off; lk.chainKey = c; lk.flash = c.flash; lk.alpha = alpha * c.fadeA * hf;
      if (c.team() == 1) { lk.tr = 255; lk.tg = 232; lk.tb = 232; }
      props(c, lk);
      if (c.swordLiveNow()) lk.wangDeg = c.aimDesired()[2];
      c.pupDrew = false; if ((c.isCap() ? CaptainSprite.draw(dr, W, c, lk) : CaptainSprite.drawCrew(dr, W, c, lk))) { carried(dr, W, c, alpha, lk.handOut); if (!c.pupDrew) fists(dr, W, c, lk.alpha); continue; }     
      carried(dr, W, c, alpha);
    }
    curtain(dr, sq, F, alpha); pots(dr, sq, F, alpha);
  }
  /** over every stove in use a small gauge for each pot: how far the dish has cooked (amber), a green tick when it is ready, red as it scorches, grey when it has burnt */
  static void pots(Painter dr, Squad sq, double[] F, double alpha) {
    Squad v = sq.viewSq(); if (v.galley.hobs.isEmpty()) return;
    for (Galley.Hob h : v.galley.hobs) { Galley.Dish d = h.dish; if (d == null || h.node < 0 || h.node >= v.nav.nodes.size()) continue; double y = v.nav.nodes.get(h.node)[1] - 50, x = h.fx + (h.slot == 0 ? -10 : 10) - 7;
      bar(dr, F, x, y, 14, 3.4, 30, 24, 20, alpha);
      if (d.state == 2) bar(dr, F, x, y, 14, 3.4, 90, 90, 92, alpha);
      else { double p = d.progress(); if (d.state == 1) bar(dr, F, x, y, 14, 3.4, 110, 200, 90, alpha); else bar(dr, F, x, y, 14 * p, 3.4, 230, 160, 60, alpha); if (d.scorch > 0.02) bar(dr, F, x, y + 3.6, 14 * Math.min(1, d.scorch), 2, 220, 60, 40, alpha); } }
  }
  static void bar(Painter dr, double[] F, double x, double y, double w, double h, double r, double g, double b, double alpha) {
    double[][] P = { { x, y }, { x + w, y }, { x + w, y + h }, { x, y + h } }; double[][] Q = new double[4][]; for (int i = 0; i < 4; i++) Q[i] = new double[] { F[0] * P[i][0] + F[2] * P[i][1] + F[4], F[1] * P[i][0] + F[3] * P[i][1] + F[5] }; dr.fill(Q, r, g, b, alpha);
  }
  /** the theatre curtain over the cockpit while the surgeon works (your sprite sheet, cut in a valance and six folds that slide across the room) */
  /** what a sailor holds for the step of the gun service he is playing: the tool is drawn in his fist in place of a sword */
  static void props(Crew c, CrewRig.Look lk) {
    int a = c.sAct(); if (!(a >= CrewAnim.A_WORM && a <= CrewAnim.A_AIM) && a != CrewAnim.A_FIRE && a != CrewAnim.A_CRANK && a != CrewAnim.A_CHOP && a != CrewAnim.A_COOK && a != CrewAnim.A_SHOVEL && a != CrewAnim.A_PULL && a != CrewAnim.A_SLING && !(a == CrewAnim.A_RELOAD && (c.mode == Crew.M_PLUG || c.mode == Crew.M_FIRE))) return;
    String k = c.gunKey, p = null; double m = 1; double big = "basilisk".equals(k) ? 1.35 : "rodman".equals(k) || "mallet".equals(k) ? 1.5 : 1;
    switch (a) {
      case CrewAnim.A_RAM: case CrewAnim.A_WAD: p = "rammer"; m = 2.4 * big; break;
      case CrewAnim.A_SWAB: p = "sponge"; m = 2.4 * big; break;
      case CrewAnim.A_WORM: p = "worm"; m = 2.2 * big; break;
      case CrewAnim.A_POWDER: p = "ladle"; m = 2.2 * big; break;
      case CrewAnim.A_PRICK: p = "pricker"; m = 0.5; break;
      case CrewAnim.A_FIRE: p = "linstock"; m = "basilisk".equals(k) || "jaivana".equals(k) ? 2.0 : 1.4; break;
      case CrewAnim.A_CRANK: p = "crank"; m = 0.5; break;
      case CrewAnim.A_CHOP: p = "knife"; m = 0.42; break;
      case CrewAnim.A_COOK: p = "ladle"; m = 1.0; break;
      case CrewAnim.A_SHOVEL: p = "shovel"; m = 1.1; break;
      case CrewAnim.A_PRIME: p = "powder_horn"; m = 0.3; break;
      case CrewAnim.A_PULL: p = "rope"; m = 0.7; break;
      case CrewAnim.A_SLING: p = "sling_hook"; m = 1.0; break;
      case CrewAnim.A_RELOAD: p = c.mode == Crew.M_PLUG ? "mallet" : "shovel"; m = c.mode == Crew.M_PLUG ? 0.5 : 1.1; break;
      case CrewAnim.A_AIM: { int r = Math.min(c.gunRole, 2);
        if ("rodman".equals(k)) { if (r == 0) { p = "ratchet_bar"; m = 2.0; } else { p = "crank"; m = 0.5; } }
        else if ("mallet".equals(k) || c.screwGun) { if (r == 1) { p = "mallet"; m = 0.5; } else { p = "crank"; m = 0.5; } }
        else if ("jaivana".equals(k)) { p = null; }
        else if (r == 0) { p = "handspike"; m = 1.6; } else if (r == 2) { p = "quadrant"; m = 0.4; }
        break; }
      default: break;
    }
    if (p != null) { lk.prop = p; lk.propLen = m; }
  }
  static void curtain(Painter dr, Squad sq, double[] F, double alpha) {
    sq = sq.viewSq(); double u = sq.surgery.curtain; if (u < 0.01) return; Design.Room r = sq.surgery.cockRoom != null ? sq.surgery.cockRoom : sq.surgery.room("cockpit"); if (r == null) return; double Wr = r.x1 - r.x0, Hr = r.y1 - r.y0;
    if (AnimCfg.curtain().video) { double bx0 = 1e18, bx1 = -1e18, by0 = 1e18, by1 = -1e18; for (Design.Room q : sq.dz().rooms) { bx0 = Math.min(bx0, q.x0); bx1 = Math.max(bx1, q.x1); by0 = Math.min(by0, q.y0); by1 = Math.max(by1, q.y1); } video(dr, F, r, u, sq.surgery.opening, alpha, bx1 - bx0, by1 - by0); return; }
    for (AnimCfg.Piece p : AnimCfg.curtain().pieces) { Art.Obj o = Art.OBJ.get("Curtain_" + p.img); if (o == null) continue; double a = (p.aOpen + (p.aClosed - p.aOpen) * u) * alpha; if (a <= 0.5) continue;
      double[] q = new double[4]; for (int i = 0; i < 4; i++) q[i] = p.open[i] + (p.closed[i] - p.open[i]) * u;
      piece(dr, F, "Curtain_" + p.img, o, r.x0 + q[0] * Wr, r.y0 + q[1] * Hr, q[2] * Wr, q[3] * Hr, a, p.flip); }
  }
  /** the filmed curtain: one frame picked by how far the curtain has moved. The picture is scaled up evenly (never stretched) so that its whole height spans the room's diagonal (a long thin room still shows the curtain with its own proportions, just bigger), at most as big as the whole building (all rooms together), never smaller than the room; it is centred on the room, and drawn only inside the room's borders. */
  static void video(Painter dr, double[] F, Design.Room r, double u, boolean opening, double alpha, double bw, double bh) {
    double Wr = r.x1 - r.x0, Hr = r.y1 - r.y0; if (Wr <= 0 || Hr <= 0) return;
    double cover = Math.max(Wr / Art.VC_W, Hr / Art.VC_H), rad = Math.hypot(Wr, Hr), s = Math.max(cover, Math.min(rad / Art.VC_H, Math.min(bw / Art.VC_W, bh / Art.VC_H))), cx = (r.x0 + r.x1) / 2, cy = (r.y0 + r.y1) / 2;
    int k = (int) Math.round((opening ? 1 - u : u) * (Art.VC_N - 1)); k = Math.max(0, Math.min(Art.VC_N - 1, k));
    double[][] P = new double[r.pts.length][];   // the room's own outline (any shape): the picture is cut to it
    for (int i = 0; i < P.length; i++) P[i] = new double[] { F[0] * r.pts[i][0] + F[2] * r.pts[i][1] + F[4], F[1] * r.pts[i][0] + F[3] * r.pts[i][1] + F[5] };
    double ox = cx - Art.VC_W * s / 2, oy = cy - Art.VC_H * s / 2;   // where picture pixel (0,0) sits in the ship's frame
    double[] m = { F[0] * s, F[1] * s, F[2] * s, F[3] * s, F[0] * ox + F[2] * oy + F[4], F[1] * ox + F[3] * oy + F[5] };
    dr.tex(P, "vc:" + (opening ? "o" : "s") + k, 255, 255, 255, alpha, m);
  }
  static void piece(Painter dr, double[] F, String key, Art.Obj o, double x, double y, double w, double h, double alpha, boolean flip) {
    double[][] P = new double[4][]; double[][] cr = { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } };
    for (int k = 0; k < 4; k++) { double lx = x + cr[k][0] * w, ly = y + cr[k][1] * h; P[k] = new double[] { F[0] * lx + F[2] * ly + F[4], F[1] * lx + F[3] * ly + F[5] }; }
    double sx = (flip ? -1 : 1) * w / o.w, sy = h / o.h; double[] m = { F[0] * sx, F[1] * sx, F[2] * sy, F[3] * sy, flip ? P[1][0] : P[0][0], flip ? P[1][1] : P[0][1] }; dr.tex(P, "obj:" + key, 255, 255, 255, alpha, m);
  }
  /** the shot in a sailor's arms (placeholder disc: the game's ball pictures and the haul pole come with the tuned animations) */
  static void carried(Painter dr, double[] W, Crew c, double alpha) { carried(dr, W, c, alpha, null); }
  static void carried(Painter dr, double[] W, Crew c, double alpha, double[] hand) {
    if (!c.carry || c.carryKind < 0) return;
    if (c.carryKind == 100) { crate(dr, W, alpha); return; } double r = c.carryKind == 0 ? 3.2 : c.carryKind == 3 ? 5 : 4.2, lx = 9, ly = -0.55 * Nav.CREW_PX; if (c.job != null && c.job.team.size() > 1) { lx = 5; ly = -0.4 * Nav.CREW_PX; }
    if (hand != null && c.carryKind != 100) { lx = hand[0] + 1.5; ly = hand[1] + 1.5; } double px = W[0] * lx + W[2] * ly + W[4], py = W[1] * lx + W[3] * ly + W[5]; double[][] P = new double[10][]; for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; P[i] = new double[] { px + Math.cos(a) * r, py + Math.sin(a) * r }; }
    dr.fill(P, c.carryKind == 3 ? 120 : 30, c.carryKind == 3 ? 80 : 30, c.carryKind == 3 ? 40 : 36, alpha);
    if (c.carryKind != 3) { double[][] Q = new double[8][]; for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; Q[i] = new double[] { px - 0.25 * r + Math.cos(a) * 0.62 * r, py - 0.3 * r + Math.sin(a) * 0.62 * r }; } dr.fill(Q, 78, 80, 90, alpha); }   // a round shot: dark iron with a lit side
  }
  /** the aid crate (placeholder: a plain wooden box with a red cross, to be replaced by your picture) */
  static void crate(Painter dr, double[] W, double alpha) {
    double[][] B = { { 3, -0.62 * Nav.CREW_PX }, { 15, -0.62 * Nav.CREW_PX }, { 15, -0.62 * Nav.CREW_PX + 8 }, { 3, -0.62 * Nav.CREW_PX + 8 } }; double[][] P = new double[4][]; for (int i = 0; i < 4; i++) P[i] = new double[] { W[0] * B[i][0] + W[2] * B[i][1] + W[4], W[1] * B[i][0] + W[3] * B[i][1] + W[5] };
    dr.fill(P, 140, 98, 54, alpha); double cx = 9, cy = -0.62 * Nav.CREW_PX + 4; double[][] h = { { cx - 3, cy - 0.7 }, { cx + 3, cy - 0.7 }, { cx + 3, cy + 0.7 }, { cx - 3, cy + 0.7 } }, v = { { cx - 0.7, cy - 3 }, { cx + 0.7, cy - 3 }, { cx + 0.7, cy + 3 }, { cx - 0.7, cy + 3 } };
    for (double[][] q : new double[][][] { h, v }) { double[][] Q = new double[4][]; for (int i = 0; i < 4; i++) Q[i] = new double[] { W[0] * q[i][0] + W[2] * q[i][1] + W[4], W[1] * q[i][0] + W[3] * q[i][1] + W[5] }; dr.fill(Q, 190, 40, 40, alpha); }
  }
  /** boarders in the air or on the enemy hull: drawn upright in the world, weapons in hand */
  public static void drawFlyers(Painter dr, java.util.List<Crew> list, double alpha) {
    if (list.isEmpty()) return; CrewRig.load();
    for (Crew c : list) {
      if (!c.rig.init) continue; double[] W = CrewRig.mul(CrewRig.T(c.wx, c.wy), CrewRig.S(c.face, 1));
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = c.fig; lk.main = c.wield(); lk.flip = c.grip == 2; lk.off = c.off; lk.alpha = alpha; if (c.team() == 1) { lk.tg = 232; lk.tb = 232; }
      CaptainSprite.drawCrew(dr, W, c, lk);
    }
  }
  /** sailors in the water: only head and chest above the waves (the water in front covers the rest), no weapons */
  public static void drawSwimmers(Painter dr, java.util.List<Crew> list, double alpha) {
    if (list.isEmpty()) return; CrewRig.load();
    for (Crew c : list) {
      if (!c.rig.init) continue; double[] W = CrewRig.mul(CrewRig.T(c.wx, c.wy + 0.78 * Nav.CREW_PX + c.depth), CrewRig.S(c.face, 1));
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = c.fig; lk.alpha = alpha * (c.dead() ? Math.max(0.2, 1 - c.depth / 40) : 1); if (c.team() == 1) { lk.tg = 232; lk.tb = 232; }
      CaptainSprite.drawSwimmer(dr, W, lk, c);
    }
  }
}
