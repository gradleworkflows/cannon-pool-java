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
    double app = S.wind.dir * Math.min(1.2, S.wind.speed) - b.vx * SHIP_K;
    for (int i = 0; i < b.masts.size(); i++) {
      Mast k = b.masts.get(i); Flag f = k.fl; f.ensign = i == top; f.app = app;
      if (f.gone) continue;
      if (f.col == Flag.UNSET) { f.col = tgt; f.hoist = tgt >= 0 ? 1 : 0; continue; }
      if (f.col != tgt) {                       // run the old colours down, then the new ones up
        if (f.col >= 0 && f.hoist > 0) f.hoist = Math.max(0, f.hoist - dt / HOIST_T * 1.4);
        else { f.col = tgt; f.hoist = 0; f.holes.clear(); f.tear = 0; }
      } else if (f.col >= 0 && f.hoist < 1) f.hoist = Math.min(1, f.hoist + dt / HOIST_T);
    }
  }
  /** a ball goes through the cloth: a hole, and the cloth frays toward its fly the more it is hit */
  public static void strike(Mast k, double u, double v, double r) {
    Flag f = k.fl; if (f.gone || !f.shows()) return;
    f.holes.add(new double[] { u, v, r }); f.tear = Math.min(1, f.tear + 0.14 + r * 0.9); if (f.holes.size() > 12) f.holes.remove(0);
  }
  /** the flag is shot away (the halyard cut, the mast cut under it): it falls */
  public static void shootAway(Mast k) { k.fl.gone = true; }
  /** a flag put up again after it was shot away (a new halyard): the ship's crew can do this */
  public static void restore(Mast k) { Flag f = k.fl; f.gone = false; f.col = Flag.UNSET; f.tear = 0; f.holes.clear(); }
}
