package cp.draw;

import cp.*;
import java.util.*;

/** the cutaway side view of a ship (like a naval architect's plan): the hull see-through, the decks, rooms, furniture and stairs inside it, and the masts stepping down through the decks to the keel */
public final class GfxCut {
  private GfxCut() { }
  /** how solid the hull is drawn over the inside (0..255) */
  public static final double HULL_A = 70;
  /** lowest point of the hull under x (the keel line), or NaN when the hull is not there */
  public static double keelAt(Design d, double x) {
    double lo = Double.NaN;
    for (Block b : d.blocks) { if (b.pts == null || b.pts.length < 3) continue;
      for (Geo.Part p : Geo.convexPartsNC(Geo.copy(b.pts))) { double[] s = Geo.vSpan(p.pts, x); if (s != null && (Double.isNaN(lo) || s[1] > lo)) lo = s[1]; } }
    return lo;
  }
  /** the decks, beams, walls, rooms, furniture, beds and stairs of the ship, inside the hull */
  public static void inside(Painter dr, Design d, Gfx.Tf tf) {
    for (Block b : d.blocks) { if (b.pts == null || b.pts.length < 3) continue;         // the far side of the hull, seen from inside: pale planking the rooms stand against
      Data.Mat mt = Data.MATS.get(b.mat); int tx = b.tex != Integer.MIN_VALUE ? b.tex : mt != null && mt.tex != Integer.MIN_VALUE ? mt.tex : -1; double[] base = tx >= 0 ? Gfx.woodAvg(tx, b.tint) : mt != null ? mt.col : new double[] { 120, 90, 60 }; double[] col = { Math.min(255, base[0] * 0.62 + 78), Math.min(255, base[1] * 0.62 + 66), Math.min(255, base[2] * 0.62 + 52) };
      Gfx.poly(dr, b.pts, col, 255, tf); }
    GfxInside.papers(dr, d.rooms, tf, 255);
    GfxInside.interior(dr, d.decks, d.beams, d.walls, tf, 255, new ArrayList<>(), null);
    GfxInside.furniture(dr, d.furn, tf, 255); GfxInside.beds(dr, d.beds, tf, 255, null, d); GfxInside.stairs(dr, d.stairs, tf, 255, null); GfxInside.hullDoors(dr, d.hdoors, tf, 255);
    masts(dr, d, tf);
  }
  /** each mast goes on down from its deck to the keel: the foot stands in a step on the keelson, and at every deck it passes there is a collar (the partners) that holds it */
  public static void masts(Painter dr, Design d, Gfx.Tf tf) {
    for (Mast m : d.masts) {
      if (!m.alive || Sails.isRopeSail(m) || m.hin > 0 || m.rig.equals("jib")) continue;
      double keel = keelAt(d, m.x); if (Double.isNaN(keel) || keel <= m.y + 6) continue;
      double w = m.pw != 0 ? m.pw : 7, yb = keel - Math.max(5, w * 0.55);
      double[][] pole = { { m.x - w / 2, m.y }, { m.x + w / 2, m.y }, { m.x + w / 2, yb }, { m.x - w / 2, yb } };
      double[] POLE = m.wood != Integer.MIN_VALUE ? rgbMul(Timbers.timberOf(m.wood).col, 0.72) : Gfx.POLE;
      if (!GfxCloth.sparFill(dr, pole, "mast", POLE, tf, m.x, m.y, 1, 0, 255)) Gfx.poly(dr, pole, POLE, 255, tf);
      Gfx.line(dr, m.x - w / 2, m.y, m.x - w / 2, yb, 1.1, rgbMul(POLE, 0.55), 255, tf); Gfx.line(dr, m.x + w / 2, m.y, m.x + w / 2, yb, 1.1, rgbMul(POLE, 0.55), 255, tf);
      double[] dark = rgbMul(Gfx.POLE, 0.55);
      for (Design.Deck k : d.decks) { if (k.y <= m.y + 2 || k.y >= yb || m.x < k.x0 || m.x > k.x1) continue; double th = Math.max(5, k.t) * 1.5;       // the partners: a framed collar where the mast crosses a deck
        Gfx.poly(dr, new double[][] { { m.x - w * 0.95, k.y - th / 2 }, { m.x + w * 0.95, k.y - th / 2 }, { m.x + w * 0.95, k.y + th / 2 }, { m.x - w * 0.95, k.y + th / 2 } }, dark, 255, tf);
        Gfx.line(dr, m.x - w * 0.95, k.y - th / 2, m.x + w * 0.95, k.y - th / 2, 1, rgbMul(dark, 1.6), 255, tf); }
      Gfx.poly(dr, new double[][] { { m.x - w * 1.3, yb - w * 0.2 }, { m.x + w * 1.3, yb - w * 0.2 }, { m.x + w * 1.6, keel }, { m.x - w * 1.6, keel } }, dark, 255, tf);       // the step on the keelson
      Gfx.line(dr, m.x - w * 1.3, yb - w * 0.2, m.x + w * 1.3, yb - w * 0.2, 1.2, rgbMul(dark, 1.7), 255, tf);
    }
  }
  static double[] rgbMul(double[] c, double k) { return new double[] { Math.min(255, c[0] * k), Math.min(255, c[1] * k), Math.min(255, c[2] * k) }; }
}
