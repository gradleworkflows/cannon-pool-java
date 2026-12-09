package cp.yard;

import cp.*;
import cp.draw.*;
import java.util.*;

/** Draws a fort Design the way the battle shows it: the cliff and walls in their stone, rock and tile pictures, and the inside of the towers (floors, stairs, bunks, stores) with the guns. One picture pixel is one world pixel. */
public final class FortDraw {
  private FortDraw() {}
  public static void draw(Painter dr, Design d, Gfx.Tf tf, double zoom) { draw(dr, d, tf, tf, zoom); }
  /** tf may clamp the points it makes to a window (the editor canvas); texTf is the true map, for the picture matrix */
  public static void draw(Painter dr, Design d, Gfx.Tf tf, Gfx.Tf texTf, double zoom) {
    double[] tm = Gfx.texMatrix(texTf); Gfx.GROUND_SHADE = d.groundShade; try { draw1(dr, d, tf, tm, zoom); } finally { Gfx.GROUND_SHADE = null; }
  }
  static void draw1(Painter dr, Design d, Gfx.Tf tf, double[] tm, double zoom) {
    for (Design.Paint p : d.paint) if (p.z == 0) { Gfx.Look lk = new Gfx.Look(); lk.m = tm; Gfx.block(dr, p.pts, p.mat, 1, tf, 255, lk); }
    GfxInside.papers(dr, d.rooms, tf, 255);
    GfxInside.interior(dr, d.decks, d.beams, d.walls, tf, 255, new ArrayList<>(), null);
    GfxInside.stairs(dr, d.stairs, tf, 255, null); GfxInside.beds(dr, d.beds, tf, 255, null, d); GfxInside.furniture(dr, d.furn, tf, 255);
    for (cp.Block bl : d.blocks) { Gfx.Look lk = new Gfx.Look(); lk.m = tm; Gfx.block(dr, bl.pts, bl.mat, 1, tf, 255, lk); }
    for (Design.Mount m : d.mounts) { double[] gp = YardDraw.gunPose(d, m, null); GfxShip.cannon(dr, m.x, m.y + gp[3], gp[2], m.type, 0, tf, zoom, gp[0], gp[1], null); }
  }
}
