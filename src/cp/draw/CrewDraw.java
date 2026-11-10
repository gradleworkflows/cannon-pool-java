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
      CrewRig.draw(dr, W, c.rig.cur, lk);
    }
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
