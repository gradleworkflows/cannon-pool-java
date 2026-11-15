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
  public static void drawSquad(Painter dr, Squad sq, double alpha) {
    if (sq == null || sq.crew.isEmpty() && sq.guests.isEmpty() && sq.captain == null) return; CrewRig.load(); double[] F = frame(sq.body); java.util.ArrayList<Crew> all = new java.util.ArrayList<>(sq.crew); all.addAll(sq.guests); if (sq.captain != null) all.add(sq.captain);
    for (int pass = 0; pass < 2; pass++) for (Crew c : all) {
      if ((c.dead() ? 0 : 1) != pass || !c.visible() || !c.rig.init) continue;
      double[] W = CrewRig.mul(F, CrewRig.mul(CrewRig.T(c.x, c.y), CrewRig.S(c.face, 1)));
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = c.fig; lk.main = c.main; lk.off = c.off; lk.flash = c.flash; lk.alpha = alpha;
      if (c.team() == 1) { lk.tr = 255; lk.tg = 232; lk.tb = 232; }
      if (c == sq.captain ? CaptainSprite.draw(dr, W, c, lk) : CaptainSprite.drawCrew(dr, W, c, lk)) continue;
      CrewRig.draw(dr, W, c.rig.cur, lk); carried(dr, W, c, alpha);
    }
    curtain(dr, sq, F, alpha);
  }
  /** the theatre curtain over the cockpit while the surgeon works (your sprite sheet, cut in a valance and six folds that slide across the room) */
  static void curtain(Painter dr, Squad sq, double[] F, double alpha) {
    double u = sq.surgery.curtain; if (u < 0.01) return; Design.Room r = sq.surgery.room("cockpit"); if (r == null) return;
    String[] K = { "Curtain_l0", "Curtain_l1", "Curtain_l2", "Curtain_r0", "Curtain_r1", "Curtain_r2" }; double Wr = r.x1 - r.x0, Hr = r.y1 - r.y0; AnimCfg.Curtain cf = AnimCfg.curtain(); double hv = Hr * cf.valanceH, top = r.y0 + hv * cf.foldTop, sh = r.y1 - top, wo = Wr * cf.openW, wc = Wr / 6 * cf.closedW;
    int[] order = { 2, 3, 1, 4, 0, 5 }; double mid = (r.x0 + r.x1) / 2;                                     // the two folds at the middle go behind the others: their lower ends lean away and would leave a hole
    for (int i : order) { Art.Obj o = Art.OBJ.get(K[i]); if (o == null) continue;
      double wcl = i == 2 || i == 3 ? wc * cf.midW : wc, openX = i < 3 ? r.x0 + i * wo : r.x1 - (6 - i) * wo, closedX = i == 2 ? mid - wcl * 0.85 : i == 3 ? mid - wcl * 0.15 : r.x0 + (Wr - wc) * i / 5.0, w = wo + (wcl - wo) * u, x = openX + (closedX - openX) * u;
      piece(dr, F, K[i], o, x, top, w, sh, alpha); }
    if (u > 0.3) { double k = Math.min(1, (u - 0.3) / 0.5) * alpha, w = Wr / 6 * cf.extraW; Art.Obj a1 = Art.OBJ.get("Curtain_l1"), b1 = Art.OBJ.get("Curtain_r1");   // closed: two whole folds meet in the middle
      if (a1 != null) piece(dr, F, "Curtain_l1", a1, mid - w * 0.97, top, w, sh, k); if (b1 != null) piece(dr, F, "Curtain_r1", b1, mid - w * 0.03, top, w, sh, k); }
    Art.Obj t = Art.OBJ.get("Curtain_top"); if (t != null) piece(dr, F, "Curtain_top", t, r.x0, r.y0, Wr, hv, alpha);
  }
  static void piece(Painter dr, double[] F, String key, Art.Obj o, double x, double y, double w, double h, double alpha) {
    double[][] P = new double[4][]; double[][] cr = { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } };
    for (int k = 0; k < 4; k++) { double lx = x + cr[k][0] * w, ly = y + cr[k][1] * h; P[k] = new double[] { F[0] * lx + F[2] * ly + F[4], F[1] * lx + F[3] * ly + F[5] }; }
    double sx = w / o.w, sy = h / o.h; double[] m = { F[0] * sx, F[1] * sx, F[2] * sy, F[3] * sy, P[0][0], P[0][1] }; dr.tex(P, "obj:" + key, 255, 255, 255, alpha, m);
  }
  /** the shot in a sailor's arms (placeholder disc: the game's ball pictures and the haul pole come with the tuned animations) */
  static void carried(Painter dr, double[] W, Crew c, double alpha) {
    if (!c.carry || c.carryKind < 0) return;
    if (c.carryKind == 100) { crate(dr, W, alpha); return; } double r = c.carryKind == 0 ? 3.2 : c.carryKind == 3 ? 5 : 4.2, lx = 9, ly = -0.55 * Nav.CREW_PX; if (c.job != null && c.job.team.size() > 1) { lx = 5; ly = -0.4 * Nav.CREW_PX; }
    double px = W[0] * lx + W[2] * ly + W[4], py = W[1] * lx + W[3] * ly + W[5]; double[][] P = new double[10][]; for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; P[i] = new double[] { px + Math.cos(a) * r, py + Math.sin(a) * r }; }
    dr.fill(P, c.carryKind == 3 ? 120 : 46, c.carryKind == 3 ? 80 : 46, c.carryKind == 3 ? 40 : 52, alpha);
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
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = c.fig; lk.main = c.main; lk.off = c.off; lk.alpha = alpha; if (c.team() == 1) { lk.tg = 232; lk.tb = 232; }
      if (CaptainSprite.drawCrew(dr, W, c, lk)) continue;
      CrewRig.draw(dr, W, c.rig.cur, lk);
    }
  }
  /** sailors in the water: only head and chest above the waves (the water in front covers the rest), no weapons */
  public static void drawSwimmers(Painter dr, java.util.List<Crew> list, double alpha) {
    if (list.isEmpty()) return; CrewRig.load();
    for (Crew c : list) {
      if (!c.rig.init) continue; double[] W = CrewRig.mul(CrewRig.T(c.wx, c.wy + 0.78 * Nav.CREW_PX + c.depth), CrewRig.S(c.face, 1));
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = c.fig; lk.alpha = alpha * (c.dead() ? Math.max(0.2, 1 - c.depth / 40) : 1); if (c.team() == 1) { lk.tg = 232; lk.tb = 232; }
      CrewRig.draw(dr, W, c.rig.cur, lk);
    }
  }
}
