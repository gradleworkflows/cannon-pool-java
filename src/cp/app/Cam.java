package cp.app;

import cp.*;
import static cp.Data.*;
import static cp.Geo.clamp;

/** run.js updateCamera: the view follows the player's ship; the player can zoom (wheel / E / Q) and pan (IJKL / middle drag). */
public final class Cam {
  public static final double ZMIN = 0.025, ZMAX = 2.5, LIMIT = 80000, LIMIT_Y = 12000;     // how far the view may be panned away from the ship
  public double ox, oy, z = 1, mx, my; public boolean drag;
  public double cx, cy;                         // the view centre in the world
  boolean prevRecentre;
  static double baseY(double z) { return SEA - 200 / z; }              // keeps the waterline at the same place on screen

  public Cam(double z) { this.z = z; }

  /** the opening view of a fight: zoomed so every ship fits, centred on all of them, a little left of the middle so the right-hand panels do not cover the enemy */
  public void frame(World S, Body p) {
    double lo = 1e18, hi = -1e18; for (Body b : S.bodies) { if (b.debris || b.sunk) continue; double r = Math.max(b.rad, 300); lo = Math.min(lo, b.x - r); hi = Math.max(hi, b.x + r); }
    if (hi <= lo) return; z = clamp(760 / (hi - lo), ZMIN, 1); ox = (lo + hi) / 2 - p.x - 120 + 100 / z; oy = 0;
  }
  void zoomAt(double f, double sx, double sy, Body p) {
    double z0 = z, z1 = clamp(z0 * f, ZMIN, ZMAX); if (z1 == z0) return;
    double wx = p.x + 120 + ox + (sx - 640) / z0, wy = baseY(z0) + oy + (sy - 360) / z0;
    z = z1; ox = wx - (sx - 640) / z1 - (p.x + 120); oy = wy - (sy - 360) / z1 - baseY(z1);
  }
  /** sensitivity multipliers from the settings (1 = as before) */
  public static double ZOOMK = 1, PANK = 1;
  /** returns true if the camera was recentred (the game says "Camera recentred") */
  public boolean update(double dt, Body p, InputState in, boolean uiHover) {
    if (in.wheel != 0 && !uiHover) zoomAt(Math.pow(1.0015, in.wheel * ZOOMK), in.cx, in.cy, p);
    if (in.zoomIn) zoomAt(Math.pow(1.9, dt * ZOOMK), 640, 360, p);
    if (in.zoomOut) zoomAt(1 / Math.pow(1.9, dt * ZOOMK), 640, 360, p);
    z = clamp(z, ZMIN, ZMAX);
    double sp = 700 * PANK * dt / z;
    if (in.panL) ox -= sp; if (in.panR) ox += sp; if (in.panU) oy -= sp; if (in.panD) oy += sp;
    if (in.mid && drag) { ox -= (in.cx - mx) / z; oy -= (in.cy - my) / z; }
    drag = in.mid; mx = in.cx; my = in.cy;
    boolean rec = false; if (in.recentre && !prevRecentre) { ox = 0; oy = 0; z = 1; rec = true; } prevRecentre = in.recentre;
    ox = clamp(ox, -LIMIT, LIMIT);
    double viewH = 720 / z, by = baseY(z);
    oy = clamp(oy, -LIMIT_Y, WATER_BOTTOM - 600 - viewH / 2 - by);
    cx = p.x + 120 + ox; cy = by + oy;
    return rec;
  }
  double zPre = -1;
  /** fight mode: the view eases in on the fight (the captain and the foe nearest him, framed together), and eases back to the view he had when he sheathes. Wheel zoom is held off while fighting. */
  public void fightView(double dt, boolean fighting, Body p, double fx, double fy, double span) {
    if (fighting) {
      if (zPre < 0) zPre = z; double zt = clamp(950 / (span + 110), 1.8, 4.2), k = Math.min(1, dt * 3.5);
      z += (zt - z) * k; double by = baseY(z); ox += (fx - cx) * k; oy += (fy - cy) * k; cx = p.x + 120 + ox; cy = by + oy;
    } else if (zPre > 0) {
      double k = Math.min(1, dt * 2.5); z += (zPre - z) * k; if (Math.abs(z - zPre) < 0.01 * zPre) { z = zPre; zPre = -1; }
    }
  }
  public double worldX(double sx) { return cx + (sx - 640) / z; }
  public double worldY(double sy) { return cy + (sy - 360) / z; }
}
