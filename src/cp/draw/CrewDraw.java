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
  }
  /** the shot in a sailor's arms (placeholder disc: the game's ball pictures and the haul pole come with the tuned animations) */
  static void carried(Painter dr, double[] W, Crew c, double alpha) {
    if (!c.carry || c.carryKind < 0) return; double r = c.carryKind == 0 ? 3.2 : c.carryKind == 3 ? 5 : 4.2, lx = 9, ly = -0.55 * Nav.CREW_PX; if (c.job != null && c.job.team.size() > 1) { lx = 5; ly = -0.4 * Nav.CREW_PX; }
    double px = W[0] * lx + W[2] * ly + W[4], py = W[1] * lx + W[3] * ly + W[5]; double[][] P = new double[10][]; for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; P[i] = new double[] { px + Math.cos(a) * r, py + Math.sin(a) * r }; }
    dr.fill(P, c.carryKind == 3 ? 120 : 46, c.carryKind == 3 ? 80 : 46, c.carryKind == 3 ? 40 : 52, alpha);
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
