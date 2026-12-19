package cp;

/** The flags of the ships: which colours each flies, running them up and down the halyard, the apparent wind that blows them, and what the shot does to the cloth. */
public final class Flags {
  private Flags() {}
  /** seconds to run a flag the whole height of the mast */
  public static final double HOIST_T = 2.2;
  /** the wind blows the flag with the wind less the ship's own speed (the ship's speed in the wind's units per second) */
  public static final double SHIP_K = 1 / 420.0;
  /** what the ship should fly right now: the power it shows; none once the ship is taken, the white flag when it begs for quarter */
  public static int target(World S, Body b) { if (b.captured) return Flag.NONE; return Factions.shown(S, b); }
  public static void update(World S, Body b, double dt) {
    if (b.masts.isEmpty()) return; int tgt = target(S, b), top = 0; double hmax = -1;
    for (int i = 0; i < b.masts.size(); i++) { Mast k = b.masts.get(i); if (k.alive && !Sails.isFixed(k) && !Sails.isRopeSail(k) && k.h > hmax) { hmax = k.h; top = i; } }
    double app = S.wind.dir * Math.min(1.2, S.wind.speed) - b.vx * SHIP_K; Body pl = S.player; boolean near = pl == null || b == pl || Math.hypot(b.x - pl.x, b.y - pl.y) < 3500;
    for (int i = 0; i < b.masts.size(); i++) {
      Mast k = b.masts.get(i); Flag f = k.fl; boolean was = f.ensign; f.ensign = i == top; f.app = app;
      if (f.gone) continue;
      if (f.col == Flag.UNSET) { f.col = tgt; f.hoist = tgt >= 0 ? 1 : 0; }
      else if (f.col != tgt) {                       // run the old colours down, then the new ones up
        if (f.col >= 0 && f.hoist > 0) f.hoist = Math.max(0, f.hoist - dt / HOIST_T * 1.4);
        else { f.col = tgt; f.hoist = 0; f.holes.clear(); f.tear = 0; f.sim = null; f.ver++; }
      } else if (f.col >= 0 && f.hoist < 1) f.hoist = Math.min(1, f.hoist + dt / HOIST_T);
      if (f.col < 0 || f.hoist <= 0.02 || !near) continue;
      double FH = f.ensign ? 15 : 4.2, FW = f.ensign ? FH * FlagArt0.AR : FH * FlagArt0.PAR;
      if (f.sim == null || was != f.ensign) { f.sim = new FlagSim(FW, FH, f.ensign, app >= 0 ? 1 : -1); f.ver++; }
      FlagSim sm = f.sim; double drop = (1 - f.hoist) * (k.h - 12 + FH), dd = Math.min(dt, 0.05); int n = Math.max(1, (int) Math.ceil(dd / 0.011)); int d0 = sm.dead;
      for (int q = 0; q < n; q++) sm.step(dd / n, app, drop, S.t + q * dd / n);
      f.tear = sm.deadFrac(); if (sm.dead != d0 || sm.dead > 0 && sm.ripped > 0) f.ver += sm.dead != d0 ? 1 : 0;
      if (!sm.onMast() && sm.freeT > 7) f.gone = true;
    }
  }
  /** a ball goes through the cloth: the threads it passes through are cut; what is left may rip on in the wind. */
  public static void strike(Mast k, double u, double v, double r) {
    Flag f = k.fl; if (f.gone || !f.shows()) return;
    f.holes.add(new double[] { u, v, r }); if (f.holes.size() > 12) f.holes.remove(0); f.ver++;
    if (f.sim != null) { f.sim.hit(u, v, r); f.tear = f.sim.deadFrac(); } else f.tear = Math.min(1, f.tear + 0.14 + r * 0.9);
  }
  /** the flag is shot away (the halyard cut, the mast cut under it): both toggles let go and it blows off */
  public static void shootAway(Mast k) { Flag f = k.fl; if (f.sim != null) { f.sim.blowAway(); f.ver++; } else f.gone = true; }
  /** a flag put up again after it was shot away (a new halyard): the ship's crew can do this */
  public static void restore(Mast k) { Flag f = k.fl; f.gone = false; f.col = Flag.UNSET; f.tear = 0; f.holes.clear(); f.sim = null; f.ver++; }
}
