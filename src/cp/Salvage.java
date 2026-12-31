package cp;

import java.util.*;

/** Salvage: the captain sends a boat for a floating barrel or crate. A crew walks to the crane and gets in the boat, the crane swings out and lowers it, they row to the piece, take it in, row back
 *  to the ship's side, and the crane hoists the boat with its load; the crew climb out and the loot goes to the stores. The piece must be within what the crane can lift and the boat can carry;
 *  one piece to a boat. Sharks and other beasts can attack the boat (Creatures); crew who fall in the sea are picked up by the same boats. */
public final class Salvage {
  private Salvage() {}
  public static final int BOARD = 0, UNFOLD = 1, LOWER = 2, OUT = 3, LOAD = 4, BACK = 5, HOIST = 6, FOLD = 7, DONE = 8;
  public static final class Op {
    public Design.Gear boat, crane; public int bi, ci, dir, state = BOARD; public double x, y, ang, t, u, drop, rowPh, bob; public final List<Crew> crew = new ArrayList<>(), walking = new ArrayList<>(); public Flotsam target; public boolean cargo, recall, warned, rescue, adrift; public Crew pick; public final List<Crew> pass = new ArrayList<>();
    /** on the water (or hanging so low that a shark can reach it) with somebody in it */
    public boolean exposed(World S) { return !crew.isEmpty() && state >= LOWER && state <= HOIST && y > S.surfaceY(x) - 7; }
    public double speed; public String name = "";
  }
  static boolean prevMouse; static int prevSw;

  // ------------------------------------------------------------------------------------------------ queries
  public static Op opOfBoat(World S, int bi) { for (Op o : S.salv) if (o.bi == bi && o.state != DONE) return o; return null; }
  /** how far the crane's boom is swung out (0 folded .. 1 out): the crane unfolds for the operation and folds again */
  public static double unfold(World S, int ci) { double u = 0; for (Op o : S.salv) if (o.ci == ci && o.state != DONE) u = Math.max(u, o.u); return u; }
  public static boolean boatOut(World S, int bi) { Op o = opOfBoat(S, bi); return o != null && o.state >= UNFOLD && o.state < DONE; }
  /** the boat's seats */
  static int seats(Design.Gear b) { return (int) (double) (Double) Smiths.SEA[b.type][6]; }
  static double load(Design.Gear b) { return (Double) Smiths.SEA[b.type][5]; }
  static double lift(Design.Gear c) { return (Double) Smiths.SEA[c.type][5]; }

  // ------------------------------------------------------------------------------------------------ the captain's orders
  /** click: pick the floating piece nearest the cursor (within a few body-lengths); returns it or null */
  public static Flotsam pick(World S, double x, double y) { Flotsam best = null; double bd = 24; for (Flotsam f : S.flotsam) { if (!f.floating || f.claimed) continue; double d = Math.hypot(f.x - x, f.y - y); if (d < bd) { bd = d; best = f; } } return best; }
  /** the input of a frame: a click selects, the salvage key sends the boat (or, with nothing selected and a boat out, calls it home) */
  public static void input(World S, Body p, boolean mouse, double ax, double ay, boolean key) {
    boolean click = mouse && !prevMouse; prevMouse = mouse;
    if (p != null && p.design != null) { int n = rescuable(S, p).size(); if (n > prevSw && !p.sunk && !p.design.boats.isEmpty() && !p.design.cranes.isEmpty()) S.say("Man overboard! Press the salvage key to send the boat."); prevSw = n; }
    if (click) { Flotsam f = pick(S, ax, ay); if (f != null) { S.salvSel = f; S.say(describe(f, p)); } }
    if (!key) return;
    Flotsam f = S.salvSel != null && S.flotsam.contains(S.salvSel) && !S.salvSel.claimed ? S.salvSel : pick(S, ax, ay);
    if (f == null) { boolean any = false; for (Op o : S.salv) if (o.state >= OUT && o.state <= BACK && !o.recall && !o.adrift) { o.recall = true; any = true; o.pick = null; if (o.state == OUT || o.state == LOAD) o.state = BACK; }
      if (any) { S.say("Recalling the boat."); return; }
      if (!rescuable(S, p).isEmpty()) { S.say(order(S, p, null)); return; }
      S.say("Click a floating barrel or crate, then press the salvage key (nobody is in the water)."); return; }
    String m = order(S, p, f); S.say(m); if (m.startsWith("The boat goes")) S.salvSel = null;
  }
  public static String describe(Flotsam f, Body p) {
    double w = f.weight(); String s = (f.crate ? "A crate" : "A barrel") + ": about " + Math.round(w) + " kg."; if (p == null || p.design == null) return s;
    double c = 0, b = 0; for (Design.Gear g : p.design.cranes) c = Math.max(c, lift(g)); for (Design.Gear g : p.design.boats) b = Math.max(b, load(g));
    if (c <= 0) return s + " The ship has no crane."; if (b <= 0) return s + " The ship has no boat."; return s + (w > c ? " Too heavy for the crane (it lifts " + Math.round(c) + " kg)." : w > b ? " Too heavy for the boat (it carries " + Math.round(b) + " kg)." : " Press the salvage key to send a boat.");
  }
  /** send a boat for a piece: checks the gear, the weight, the crew and the sea; returns what to tell the captain */
  public static String order(World S, Body p, Flotsam f) {
    if (p == null || p.design == null || p.squad == null || p.sunk) return "No ship."; Design d = p.idz != null ? p.idz : p.design;
    if (d.cranes.isEmpty()) return "This ship has no crane: stand one on a deck in the shipyard (Boats & cranes)."; if (d.boats.isEmpty()) return "This ship carries no boat.";
    if (f != null && (p.squad.alarm || p.squad.foe != null)) return "Not while the ship is fighting.";
    if (f == null && rescuable(S, p).isEmpty()) return "Nobody is in the water.";
    if (Math.hypot(p.vx, p.vy) > (f == null ? 40 : 16)) return "The ship is moving too fast to put a boat over: slow her (furl, or let go the anchor).";
    double w = f == null ? 0 : f.weight(); Design.Gear bb = null, cc = null; int bi = -1, ci = -1; String why = "No boat is free.";
    for (int i = 0; i < d.boats.size(); i++) { Design.Gear b = d.boats.get(i); if (opOfBoat(S, i) != null) continue;
      if (w > load(b)) { why = "Too heavy for the boat: about " + Math.round(w) + " kg, a " + Smiths.SEA[b.type][0].toString().toLowerCase() + " carries " + Math.round(load(b)) + " kg."; continue; }
      for (int j = 0; j < d.cranes.size(); j++) { Design.Gear c = d.cranes.get(j); if (Math.abs(c.x - b.x) > (Double) Smiths.SEA[c.type][4] || Math.abs(c.y - b.y) > 6) continue; if (w > lift(c)) { why = "Too heavy for the crane: about " + Math.round(w) + " kg, the " + Smiths.SEA[c.type][0].toString().toLowerCase() + " lifts " + Math.round(lift(c)) + " kg. Fit a stronger crane."; continue; }
        if (opCrane(S, j)) { why = "The crane is busy."; continue; } bb = b; cc = c; bi = i; ci = j; break; }
      if (bb != null) break; }
    if (bb == null) return why;
    int need = seats(bb); double[] st = cp.draw.SeaGearDraw.tip(cc, 1, 0); int node = p.squad.nav.nearestWithin(cc.x, cc.y, 40, 8); if (node < 0) return "Nobody can reach the crane (no deck to walk on there).";
    List<Crew> pool = new ArrayList<>(); for (Crew c : p.squad.crew) if (c.canRow()) { int h = c.here(); if (h >= 0 && p.squad.comp[h] == p.squad.comp[node]) pool.add(c); }
    if (pool.size() < Math.max(2, need)) for (Crew c : p.squad.crew) if (c.kitchen() && c.sq == p.squad && !pool.contains(c)) { int h = c.here(); if (h >= 0 && p.squad.comp[h] == p.squad.comp[node]) pool.add(c); }      // nobody else is idle: the cook leaves his pots
    final Design.Gear fc = cc; pool.sort(Comparator.comparingDouble(c -> Math.abs(c.x - fc.x) + 2 * Math.abs(c.y - fc.y))); if (pool.size() < 2) return "There are not enough idle hands to man a boat (two at least).";
    Op o = new Op(); o.boat = bb; o.crane = cc; o.bi = bi; o.ci = ci; o.target = f; if (f != null) f.claimed = true; o.rescue = f == null; o.dir = cp.draw.SeaGearDraw.dir(d, cc); o.name = f == null ? "rescue" : f.crate ? "crate" : "barrel";
    for (int i = 0; i < Math.min(need, pool.size()); i++) { Crew c = pool.get(i); if (c.kitchen()) { c.dropGalley(); } c.startBoat(node, o); o.walking.add(c); }
    S.salv.add(o); if (f == null) return "The boat goes to pick up the men in the water: " + o.walking.size() + " hands (" + Smiths.SEA[cc.type][0].toString().toLowerCase() + (cc.type == 2 ? ", slow to launch" : cc.type == 0 ? ", quick to launch" : "") + ")."; return "The boat goes: " + o.walking.size() + " hands for " + (f.crate ? "a crate" : "a barrel") + " (about " + Math.round(w) + " kg).";
  }
  static boolean opCrane(World S, int ci) { for (Op o : S.salv) if (o.ci == ci && o.state != DONE) return true; return false; }

  // ------------------------------------------------------------------------------------------------ the operation
  static double[] tipWorld(Body p, Op o) { double[] t = cp.draw.SeaGearDraw.tip(o.crane, o.dir, o.u); return p.worldOf(t[0], t[1]); }
  public static void step(World S, double dt) {
    if (S.salv.isEmpty()) return; Body p = S.player;
    for (Iterator<Op> it = S.salv.iterator(); it.hasNext(); ) { Op o = it.next(); if (o.state == DONE) { it.remove(); continue; } if (o.adrift) { drift(S, o, dt); continue; } if (p == null || p.sunk || p.dead) { if (!abandon(S, o)) it.remove(); continue; } step(S, p, o, dt); if (o.state == DONE) it.remove(); }
  }
  /** the ship is lost: the boat stays on the sea with whoever is in it (it just floats) */
  static boolean abandon(World S, Op o) {
    if (o.target != null && !o.cargo) o.target.claimed = false;
    if (o.state >= LOWER && o.state <= HOIST && !o.crew.isEmpty()) { o.adrift = true; o.rescue = true; o.pick = null; o.state = OUT; o.recall = false; o.drop = 1; S.say("The ship is lost: the boat is on its own and picks up what men it can."); return true; }     // the ship is gone: the boat floats free and takes up the men
    for (Crew c : o.walking) c.endBoat(); o.walking.clear(); o.state = DONE; return false;
  }
  /** the swimmers of the ship that a boat could pick up: alive, afloat, not yet going under */
  public static List<Crew> rescuable(World S, Body p) { List<Crew> r = new ArrayList<>(); if (p == null || p.squad == null) return r; for (Crew c : S.swimmers) if (c.sq == p.squad && !c.dead() && !c.gone && c.rolled && !c.rising && !(c.doom && c.sinkT > 1)) { boolean taken = false; for (Op o : S.salv) if (o.pick == c) taken = true; if (!taken) r.add(c); } return r; }
  static Crew nearestSwimmer(World S, Squad sq, double x, double maxD) { Crew b = null; double bd = maxD; for (Crew c : S.swimmers) if (c.sq == sq && !c.dead() && !c.gone && c.rolled && !c.rising && !(c.doom && c.sinkT > 1)) { boolean taken = false; for (Op o : S.salv) if (o.pick == c) taken = true; double d = Math.abs(c.wx - x); if (!taken && d < bd) { bd = d; b = c; } } return b; }
  /** a swimmer swims towards a boat that has come for the men (a few strokes a second, from as far as he can hear it) */
  public static double pull(World S, Crew c) { for (Op o : S.salv) if (o.rescue && (o.state == OUT || o.state == LOAD) && o.crew.size() > 0 && Math.abs(o.x - c.wx) < 150 && o.crew.get(0).sq == c.sq) return Math.signum(o.x - c.wx) * Math.min(9, Math.abs(o.x - c.wx) * 4); return 0; }
  /** a boat with no ship: it rows to the nearest man in the water and takes him in, and when there is none it floats there */
  static void drift(World S, Op o, double dt) {
    o.t += dt; o.bob += dt; o.rowPh += dt * 5; for (Iterator<Crew> it = o.crew.iterator(); it.hasNext(); ) { Crew c = it.next(); if (c.dead()) { it.remove(); o.pass.remove(c); } } if (o.crew.isEmpty()) { o.state = DONE; S.salv.remove(o); return; } Squad sq = o.crew.get(0).sq;
    if (o.state == LOAD) { Crew k = o.pick; if (k == null || !S.swimmers.contains(k) || k.dead()) { o.pick = null; o.state = OUT; } else { o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); k.wx += (o.x - k.wx) * Math.min(1, 3 * dt); if (o.t > 1.6) takeIn(S, o, k); } }
    else { if (o.pick == null || !S.swimmers.contains(o.pick) || o.pick.dead() || o.crew.size() >= 2 * seats(o.boat)) o.pick = o.crew.size() >= 2 * seats(o.boat) ? null : nearestSwimmer(S, sq, o.x, 1e9);
      double v = o.pick == null ? 0 : rowSpeed(S, o), gx = o.pick == null ? o.x : o.pick.wx, dx = gx - o.x; o.x += Math.signum(dx) * Math.min(Math.abs(dx), v * dt); o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); o.ang += ((S.surfaceY(o.x + 8) - S.surfaceY(o.x - 8)) / 16 - o.ang) * Math.min(1, 4 * dt);
      if (o.pick != null && Math.abs(dx) < 8) { o.state = LOAD; o.t = 0; } else o.state = OUT; }
    for (Crew c : o.crew) seat(S, o, c);
  }
  /** a man in the water is hauled into the boat */
  static void takeIn(World S, Op o, Crew k) { S.swimmers.remove(k); k.intoBoat(o); o.crew.add(k); o.pass.add(k); o.pick = null; o.state = OUT; o.t = 0; S.say((k.sailor != null && k.sailor.name != null && !k.sailor.name.isEmpty() ? k.sailor.name : "A sailor") + " is hauled aboard the boat."); }
  static void step(World S, Body p, Op o, double dt) {
    o.t += dt; o.bob += dt; o.rowPh += dt * 5;
    if (o.state == BOARD) {                                                                                   // the hands walk to the crane and get in
      for (Iterator<Crew> it = o.walking.iterator(); it.hasNext(); ) { Crew c = it.next(); if (c.dead() || c.mode != Crew.M_COOK || !"boat".equals(c.cookAt)) { it.remove(); continue; } if (c.boarded) { it.remove(); o.crew.add(c); } }
      if (o.walking.isEmpty() && o.crew.size() < 2 || o.t > 40) { cancel(S, p, o); return; }
      if (o.walking.isEmpty()) { o.state = UNFOLD; o.t = 0; S.say("The crane swings out."); } return;
    }
    double[] tw = tipWorld(p, o); double surf = S.surfaceY(tw[0]);
    for (Iterator<Crew> it = o.crew.iterator(); it.hasNext(); ) { Crew c = it.next(); if (c.dead()) { it.remove(); o.pass.remove(c); } }
    if (o.crew.isEmpty() && o.state != FOLD) { cancel(S, p, o); return; }
    switch (o.state) {
      case UNFOLD: o.u = Math.min(1, o.u + dt / (2.2 * rig(o))); swing(p, o); if (o.u >= 1) { o.state = LOWER; o.t = 0; o.drop = 0; } break;
      case LOWER: o.drop = Math.min(1, o.drop + dt / (3.0 * rig(o))); o.x = tw[0]; { double y0 = tw[1] + 6, y1 = surf - 1; o.y = y0 + (y1 - y0) * o.drop; } o.ang *= 0.9; if (o.drop >= 1) { o.state = OUT; o.t = 0; o.speed = rowSpeed(S, o); S.splash(o.x, 3, 2); S.say("Boat in the water: rowing out."); } break;
      case OUT: case BACK: if (o.rescue) {
        boolean full = o.crew.size() >= 2 * seats(o.boat);
        if (o.state == OUT && !o.recall && !full) { if (o.pick == null || !S.swimmers.contains(o.pick) || o.pick.dead()) o.pick = nearestSwimmer(S, p.squad, o.x, 1e9); if (o.pick == null) o.state = BACK; }
        else if (o.state == OUT) o.state = BACK;
        if (o.state == OUT) { double dx = o.pick.wx - o.x; o.x += Math.signum(dx) * Math.min(Math.abs(dx), rowSpeed(S, o) * dt); o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); o.ang += ((S.surfaceY(o.x + 8) - S.surfaceY(o.x - 8)) / 16 - o.ang) * Math.min(1, 4 * dt); if (Math.abs(dx) < 8) { o.state = LOAD; o.t = 0; } break; }
        { double dx = tw[0] - o.x; o.x += Math.signum(dx) * Math.min(Math.abs(dx), rowSpeed(S, o) * dt); o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); o.ang += ((S.surfaceY(o.x + 8) - S.surfaceY(o.x - 8)) / 16 - o.ang) * Math.min(1, 4 * dt); if (Math.abs(dx) < 3) { o.state = HOIST; o.t = 0; o.drop = 1; S.say("At the ship's side: the crane takes the strain."); } break; }
      } else {
        boolean back = o.state == BACK; double gx = back ? tw[0] : o.target.x; if (!back && (o.target == null || !S.flotsam.contains(o.target))) { o.state = BACK; break; }
        double dx = gx - o.x, v = rowSpeed(S, o), st = Math.min(Math.abs(dx), v * dt); o.x += Math.signum(dx) * st; o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); o.ang += ((S.surfaceY(o.x + 8) - S.surfaceY(o.x - 8)) / 16 - o.ang) * Math.min(1, 4 * dt);
        if (Math.abs(dx) < (back ? 3 : 9)) { if (back) { o.state = HOIST; o.t = 0; o.drop = 1; S.say("At the ship's side: the crane takes the strain."); } else { o.state = LOAD; o.t = 0; } } } break;
      case LOAD: if (o.rescue) { Crew k = o.pick; if (k == null || !S.swimmers.contains(k) || k.dead()) { o.pick = null; o.state = OUT; break; } o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); k.wx += (o.x - k.wx) * Math.min(1, 3 * dt); if (o.t > 1.6) takeIn(S, o, k); break; } { Flotsam f = o.target; if (f == null || !S.flotsam.contains(f)) { o.state = BACK; break; } o.y = S.surfaceY(o.x) - 1 + 1.4 * Math.sin(o.bob * 1.9); f.x += (o.x - f.x) * Math.min(1, 3 * dt); if (o.t > 3.2) { S.flotsam.remove(f); o.cargo = true; o.state = BACK; S.say("Hauled in: rowing back."); } break; }
      case HOIST: o.drop = Math.max(0, o.drop - dt / (3.4 * rig(o))); o.x = tw[0]; { double y0 = tw[1] + 6, y1 = surf - 1; o.y = y0 + (y1 - y0) * o.drop; } if (o.drop <= 0) { land(S, p, o); o.state = FOLD; o.t = 0; } break;
      case FOLD: o.u = Math.max(0, o.u - dt / (2.2 * rig(o))); swing(p, o); if (o.u <= 0) o.state = DONE; break;
      default: }
    for (Crew c : o.crew) seat(S, o, c);
  }
  /** the boat rides from its chocks on the deck to the boom's head (and back): it lifts, and swings out across the ship's side (towards the viewer), by the boom's own unfolding */
  static double swing(Body p, Op o) {
    double L = (Double) Smiths.SEA[o.boat.type][4], k = o.u * o.u * (3 - 2 * o.u); double[] a = p.worldOf(o.boat.x, o.boat.y - L * 0.11), t = tipWorld(p, o);
    o.x = a[0] + (t[0] - a[0]) * k; o.y = a[1] + (t[1] + 6 - a[1]) * k - 5 * Math.sin(Math.PI * k) * 0; o.ang = p.ang * (1 - 0.7 * k); return k;
  }
  /** how far the boat is swung out across the ship's side, 0 on its chocks .. 1 hanging outboard */
  static double out(Op o) { return o.state == UNFOLD || o.state == FOLD ? o.u * o.u * (3 - 2 * o.u) : 1; }
  static final java.util.Random BR = new java.util.Random(11);
  /** how much of a man the mouth takes: 0 (not at all) .. 1 (all of him inside). The mouth is a circle of radius `gape` at (mx, my); the man is a body of radius MAN round his middle. A wide mouth takes more of him at the same reach. */
  static final double MAN = 8;
  public static double inMouth(Crew c, double mx, double my, double gape) { double d = Math.hypot(c.wx - mx, c.wy - 4 - my), cov = Math.max(0, Math.min(1, 1 - d / (gape + MAN))); return cov * Math.min(1, 0.45 + gape / (2 * MAN)); }
  /** a shark's jaws close with the mouth at (mx, my): everyone in the boat is taken by as much of him as lies inside it. A graze is a nip, half in is a savaging (that may throw him overboard), nearly all in is a man taken whole. Returns how many were caught (0: it only snapped at the planks). */
  public static int bitten(World S, Op o, double power, double mx, double my, double gape) {
    int hit = 0; List<Crew> order = new ArrayList<>(o.crew); final double fx = mx, fy = my, fg = gape; order.sort(Comparator.comparingDouble(c -> -inMouth(c, fx, fy, fg)));
    for (Crew c : order) { double cov = inMouth(c, mx, my, gape); if (cov < 0.08 || hit >= 2) break; cov = Math.min(1, cov + (BR.nextDouble() - 0.5) * 0.1); hit++;
      String who = c.sailor != null && c.sailor.name != null && !c.sailor.name.isEmpty() ? c.sailor.name : "A rower"; boolean dead, over = false;
      if (cov >= 0.75) { c.bitten(9999); dead = true; S.say("SHARK! " + who + " is taken whole and dragged out of the boat."); }
      else { dead = c.bitten(power * (0.2 + 1.6 * cov)); over = !dead && cov > 0.35 && BR.nextDouble() < 0.5;
        S.say(dead ? "SHARK! " + who + " is savaged and killed." : over ? "SHARK! " + who + " is savaged and thrown into the water." : cov < 0.25 ? "SHARK! " + who + " is bitten on the arm." : "SHARK! " + who + " is badly savaged."); }
      if (dead || over) { o.crew.remove(c); c.wx = o.x; c.wy = o.y; c.intoWater(S); } }
    if (hit == 0) S.say("The shark's jaws snap shut on the planks."); else if (o.crew.isEmpty()) S.say("The boat is lost with all hands.");
    return hit;
  }
  /** how well the crew still pull: the wounded are slower */
  public static double fit(Op o) { if (o.crew.isEmpty()) return 1; double s = 0; for (Crew c : o.crew) s += Math.max(0, Math.min(1, c.hp / Math.max(1, c.maxHp))); return 0.5 + 0.5 * s / o.crew.size(); }
  /** how long the gear takes to get a boat over the side, against the ship's crane: a light davit keeps its boat swung out and ready, a heavy derrick needs the tackles rigged and the hands on the falls */
  static double rig(Op o) { return o.crane.type == 0 ? 0.55 : o.crane.type == 2 ? 3.0 : 1.0; }
  /** the boat's own pull: the light jolly boat is quick, the heavy longboat slow though it has more oars */
  static double pace(Op o) { return o.boat.type == 3 ? 1.2 : o.boat.type == 5 ? 0.85 : 1.0; }
  public static double rowSpeed(World S, Op o) { double sev = S.weather != null ? S.weather.sev : 0; double f = Math.pow(Math.min(1.0, Math.max(1, o.crew.size() - o.pass.size()) / (double) Math.max(1, seats(o.boat))), 0.7), cargo = o.cargo && o.target != null ? 1 - 0.3 * Math.min(1, o.target.weight() / load(o.boat)) : 1; return 26 * pace(o) * f * cargo * fit(o) / (1 + 0.08 * sev); }
  /** put a rower in his seat on the boat (world position, face along the way) */
  static void seat(World S, Op o, Crew c) {
    int k = o.crew.indexOf(c), n = o.crew.size(); double L = (Double) Smiths.SEA[o.boat.type][4], off = n == 1 ? 0 : -L * 0.28 + L * 0.56 * k / (n - 1); double co = Math.cos(o.ang), si = Math.sin(o.ang);
    c.wx = o.x + off * co; c.wy = o.y + off * si - 0.78 * Nav.CREW_PX * 0.55 - 1; c.depth = 0; c.face = o.state == OUT || o.state == LOAD ? (o.target != null && o.target.x < o.x ? -1 : 1) : (tipWorldX(o) < o.x ? -1 : 1); c.inWater = false;
    boolean rowing = (o.state == OUT || o.state == BACK) && o.state != DONE && !o.pass.contains(c) && !(o.adrift && o.pick == null); c.act = rowing ? cp.draw.CrewAnim.A_PULL : cp.draw.CrewAnim.A_IDLE; c.u = rowing ? 0.5 + 0.5 * Math.sin(o.rowPh + k * 0.4) : 0; c.pose(1 / 60.0);
  }
  static double tipWorldX(Op o) { return o.x; }
  /** the boat is up: the crew step out on the deck, the piece's contents go to the stores */
  static void land(World S, Body p, Op o) {
    Design d = p.idz != null ? p.idz : p.design; int node = p.squad.nav.nearestWithin(o.crane.x, o.crane.y, 40, 8);
    int saved = o.pass.size(); List<Integer> spots = spots(p, o, node, o.crew.size()); int si = 0; for (Crew c : o.crew) c.rejoin(spots.get(si++ % spots.size()));
    o.crew.clear(); o.pass.clear(); if (saved > 0) ShipBell.request(p.squad, ShipBell.arrive()); if (saved > 0) S.say("RESCUED: " + saved + (saved == 1 ? " man is" : " men are") + " back aboard.");
    if (o.cargo && o.target != null) { S.lootGot.addAll(o.target.drops); StringBuilder sb = new StringBuilder("SALVAGE: " + (o.target.crate ? "a crate: " : "a barrel: ")); for (int i = 0; i < o.target.drops.size(); i++) sb.append(i > 0 ? ", " : "").append(Flotsam.describe(o.target.drops.get(i))); S.say(sb.toString()); }
  }
  /** one line for the HUD: what the boat is doing (null when no boat is out) */
  public static String status(World S, Body p) {
    for (Op o : S.salv) { if (o.state >= DONE) continue; String[] w = { "boarding", "boom swinging", "lowering", "rowing out", o.rescue ? "hauling a man" : "loading", "rowing back", "hoisting", "stowing" };
      return "BOAT  " + w[o.state] + " (" + o.crew.size() + ")" + (o.adrift ? " adrift" : "") + (o.recall ? " recalled" : ""); }
    return null;
  }
  /** where the men step out: the stand nodes round the crane on its own deck, nearest first, so a full boat does not crowd one spot (and shove men over the edge) */
  static List<Integer> spots(Body p, Op o, int node, int n) {
    List<Integer> r = new ArrayList<>(); r.add(node); List<double[]> nd = p.squad.nav.nodes; if (node < 0 || node >= nd.size()) return r; double[] c0 = nd.get(node); List<Integer> all = new ArrayList<>();
    for (int i = 0; i < nd.size(); i++) { double[] q = nd.get(i); if (i != node && q[2] == Nav.K_DECK && Math.abs(q[1] - c0[1]) < 4 && Math.abs(q[0] - c0[0]) < 40 && p.squad.comp[i] == p.squad.comp[node]) all.add(i); }
    all.sort(Comparator.comparingDouble(i -> Math.abs(nd.get(i)[0] - c0[0]))); for (int i = 0; i < all.size() && r.size() < n; i++) r.add(all.get(i)); return r;
  }
  /** the operation is called off (nobody left, or the boat could not be manned): the claim on the piece is let go and the hands go back to work */
  static void cancel(World S, Body p, Op o) {
    if (o.target != null) o.target.claimed = false; for (Crew c : o.walking) c.endBoat(); o.walking.clear();
    if (o.state >= LOWER && o.state < FOLD && !o.crew.isEmpty()) { o.state = BACK; o.target = null; return; }
    int node = p.squad.nav.nearestWithin(o.crane.x, o.crane.y, 40, 8); for (Crew c : o.crew) c.rejoin(node); o.crew.clear(); o.state = o.u > 0 ? FOLD : DONE;
  }

  // ------------------------------------------------------------------------------------------------ the picture
  /** the boats on the water with their crews and cargo, and the ropes from the crane */
  public static void draw(cp.draw.Painter dr, World S) {
    Body p = S.player; if (p == null) return; List<Crew> rowers = new ArrayList<>();
    for (Op o : S.salv) { if (o.state < UNFOLD || o.state >= DONE) continue; double zs = 1 + 0.12 * out(o);
      double c = Math.cos(o.ang), s = Math.sin(o.ang); double L = (Double) Smiths.SEA[o.boat.type][4];
      cp.draw.Gfx.Tf tf = (x, y) -> new double[] { o.x + zs * (x * c - y * s), o.y + zs * (x * s + y * c) };
      if (o.state >= UNFOLD && o.state != OUT && o.state != LOAD && o.state != BACK) { double[] tw = tipWorld(p, o); double[] a = { -L * 0.32, -L * 0.18 }, b = { L * 0.32, -L * 0.18 }; for (double[] e : new double[][] { a, b }) { double[] q = tf.at(e[0], e[1]); cp.draw.SeaGearDraw.line(dr, (x, y) -> new double[] { x, y }, tw[0], tw[1], q[0], q[1], 0.7, 230); } }
      cp.draw.SeaGearDraw.boat(dr, tf, L, 255, 1, (o.state == OUT || o.state == BACK) ? o.rowPh : -1, o.crew.size());
      if (o.cargo && o.target != null) { Flotsam f = o.target; double sx = f.x, sy = f.y, sa = f.ang; f.x = o.x + 0 * c; f.y = o.y - L * 0.18; f.ang = o.ang; cp.draw.FlotsamDraw.draw(dr, java.util.Collections.singletonList(f)); f.x = sx; f.y = sy; f.ang = sa; }
      rowers.addAll(o.crew); }
    if (!rowers.isEmpty()) cp.draw.CrewDraw.drawSwimmers(dr, rowers, 255);
    { Body tg = S.player != null && S.player.squad != null ? S.player.squad.target : null; if (tg != null && Game.live(tg)) { double r = (tg.rad != 0 ? tg.rad : 200) + 30, c = 0.3 * r, a = 0.6 + 0.4 * Math.sin(S.t * 5); double[][] cs = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
        for (double[] k : cs) { double cx = tg.x + k[0] * r, cy = tg.y + k[1] * r; dr.fill(new double[][] { { cx, cy }, { cx - k[0] * c, cy }, { cx - k[0] * c, cy - k[1] * 3 }, { cx, cy - k[1] * 3 } }, 230, 60, 50, 170 + 80 * a); dr.fill(new double[][] { { cx, cy }, { cx, cy - k[1] * c }, { cx - k[0] * 3, cy - k[1] * c }, { cx - k[0] * 3, cy } }, 230, 60, 50, 170 + 80 * a); } } }
    if (S.salvSel != null && S.flotsam.contains(S.salvSel)) { Flotsam f = S.salvSel; double a = 0.5 + 0.5 * Math.sin(S.t * 6); dr.fill(new double[][] { { f.x - 11, f.y - 13 }, { f.x + 11, f.y - 13 }, { f.x + 11, f.y - 11.6 }, { f.x - 11, f.y - 11.6 } }, 255, 214, 90, 160 + 80 * a); }
  }
}
