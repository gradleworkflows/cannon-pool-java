package cp;

import java.util.*;

/** The galley at work. Every stove has two pots (hobs). The cook starts a dish (fetches the stuff from the pantry, prepares it at the table, puts it on a hob), then goes round his pots: a dish that is not watched scorches, and one that is ready and left on the fire burns.
 *  He serves what is ready (the portions go to the ship's stock, the crew eat from it), scrapes out what burnt, and starts a new dish only when the men are hungry and the stock does not cover it. An alarm, a boarding or hands wanted for the boats pull him away from the stove; the pots are left to burn.
 *  One Galley per squad (per layer): the hobs belong to the stoves of that layer; the ship's stock and hunger are kept in the main layer's galley. */
public final class Galley {
  public static final class Dish { public final String name; public final double need, win; public final int portions; public double prog, scorch, tended; public int state;   // state: 0 cooking, 1 ready, 2 burnt
    Dish(String n, double need, double win, int p) { name = n; this.need = need; this.win = win; portions = p; }
    public double progress() { return Math.min(1, prog / need); } }
  public static final class Hob { public final int furn, slot; public int node; public double fx; public Dish dish; public Crew reserved; Hob(int f, int s) { furn = f; slot = s; } }
  static final Object[][] MENU = { { "stockfish", 50.0, 26.0, 6 }, { "salt pork stew", 70.0, 30.0, 8 }, { "pease pottage", 45.0, 22.0, 8 }, { "burgoo", 40.0, 20.0, 10 }, { "fish chowder", 60.0, 26.0, 6 }, { "biscuit hash", 30.0, 16.0, 5 } };
  public static final double NEED = 1.0;                  // sailor-days of food a dish takes out of the stores
  public static double PERIOD = 240;                      // seconds an awake man goes on one portion
  public static final ArrayList<String> LOG = new ArrayList<>();
  void log(String s) { if (LOG.size() < 400) LOG.add(String.format("%6.0fs L%d %s", sq.mainSq().t, sq.layerNo, s)); }
  public static int started, served, burnt, portions;     // all ships, for the tests
  final Squad sq; public final ArrayList<Hob> hobs = new ArrayList<>(); public double demand, stock; double syncT, shortT;
  public Galley(Squad sq) { this.sq = sq; }
  Galley ship() { return sq.mainSq().galley; }

  /** the pots follow the stoves of the layer (a stove that is knocked over loses its pots) */
  void sync() {
    ArrayList<Squad.CookSpot> sp = sq.cookSpots("stove"); ArrayList<Hob> keep = new ArrayList<>();
    for (Squad.CookSpot s : sp) for (int k = 0; k < 2; k++) { Hob h = null; for (Hob o : hobs) if (o.furn == s.furn && o.slot == k) h = o; if (h == null) h = new Hob(s.furn, k); h.node = s.node; h.fx = s.fx; keep.add(h); }
    hobs.clear(); hobs.addAll(keep);
  }
  public int cooking() { int n = 0; for (Hob h : hobs) if (h.dish != null && h.dish.state == 0) n++; return n; }
  public Hob hobAt(int node, int k) { int i = 0; for (Hob h : hobs) if (h.node == node && i++ == k) return h; return null; }

  public void tick(double dt) {
    syncT -= dt; if (syncT <= 0) { syncT = 1; sync(); }
    if (sq == sq.mainSq()) { int awake = 0; for (Crew c : sq.crew) if (!c.dead() && c.mode != Crew.M_SLEEP && !c.inWater && !c.boarded) awake++; demand += awake * dt / PERIOD; double e = Math.min(stock, demand); stock -= e; demand -= e; }
    for (Hob h : hobs) { Dish d = h.dish; if (d == null || d.state == 2) continue; d.tended += dt;
      if (d.state == 0) { d.prog += dt; if (d.prog >= d.need) { d.state = 1; log(d.name + " is ready"); d.tended = Math.min(d.tended, 3); } if (d.tended > 12) d.scorch += dt / (d.win * 2); }
      else d.scorch += dt / d.win * (d.tended > 6 ? 1 : 0.3);
      if (d.scorch >= 1) { d.state = 2; burnt++; log(d.name + " BURNT"); if (World.S != null && sq.body != null && sq.body == World.S.player) World.S.say("Cook: the " + d.name + " has burnt!"); } }
  }
  /** is a new dish wanted: the men are hungry, the stock does not cover it, and not too many pots are on */
  boolean wantDish() { Galley g = ship(); if (sq.stores.has(Stores.FOOD) && sq.stores.total(Stores.FOOD) < NEED) return false; return g.demand - g.stock - pending() > 2.5 && cooking() < 2 * Math.max(1, cooksHere()); }
  double pending() { double p = 0; for (Hob h : hobs) if (h.dish != null && h.dish.state == 0) p += h.dish.portions; return p; }
  int cooksHere() { int n = 0; for (Crew c : sq.crew) if (c.mode == Crew.M_COOK && c.sq == sq && c.sailor != null && "cook".equals(c.sailor.job)) n++; return n; }

  static Squad.CookSpot at(Hob h, double secs) { Squad.CookSpot s = new Squad.CookSpot(); s.node = h.node; s.what = "stove"; s.fx = h.fx; s.secs = secs; return s; }
  /** what the cook does next: serve or scrape the pots that need it, start a dish (the pantry first), look after the pots; null: nothing to do */
  public Squad.CookSpot next(Crew c) {
    c.cookPlan = ""; c.cookHob = null; Hob best = null; double bd = 1e18;
    for (Hob h : hobs) if (h.dish != null && h.dish.state >= 1 && (h.reserved == null || h.reserved == c)) { double d = Math.abs(h.fx - c.x) - (h.dish.state == 1 ? 400 : 0); if (d < bd) { bd = d; best = h; } }
    if (best != null) { c.cookHob = best; c.cookPlan = "clear"; return at(best, 4 + rnd(c) * 2); }
    if (wantDish()) { Hob free = null; double fd = 1e18; for (Hob h : hobs) if (h.dish == null && h.reserved == null) { double d = Math.abs(h.fx - c.x); if (d < fd) { fd = d; free = h; } }
      if (free != null) { free.reserved = c; c.cookHob = free; c.cookPlan = "start"; Squad.CookSpot s = sq.stores.has(Stores.FOOD) ? sq.stores.nearest(c, Stores.FOOD, NEED, "pantry", 5 + rnd(c) * 3) : sq.pickCook(c, "pantry"); if (s == null && sq.stores.has(Stores.FOOD)) { free.reserved = null; c.cookHob = null; c.cookPlan = ""; return null; } if (s == null) s = sq.pickCook(c, "table"); if (s != null) { s.secs = 5 + rnd(c) * 3; return s; } return at(free, 5); } }
    Hob look = null; double ld = -1; for (Hob h : hobs) if (h.dish != null && h.dish.state == 0 && h.dish.tended > ld) { ld = h.dish.tended; look = h; }
    if (look != null) { c.cookHob = look; c.cookPlan = "stir"; return at(look, ld > 5 ? 4 : 2.5 + rnd(c) * 2); }
    return null;
  }
  static double rnd(Crew c) { return c.sq.rnd.nextDouble(); }
  /** a stop is finished: what it did, and where he goes next (null: he is done) */
  public Squad.CookSpot finish(Crew c) {
    Hob h = c.cookHob; String plan = c.cookPlan;
    if ("start".equals(plan) && h != null) {
      if ("pantry".equals(c.cookAt)) { if (c.cookFurn >= 0 && sq.stores.has(Stores.FOOD) && !sq.stores.take(c.cookFurn, NEED)) { h.reserved = null; c.cookPlan = ""; return next(c); }       // he takes the stuff out of the pantry / the cask
        Squad.CookSpot t = sq.pickCook(c, "table"); if (t != null) { t.secs = 6 + rnd(c) * 4; return t; } return at(h, 5); }
      if ("table".equals(c.cookAt)) return at(h, 5);
      if ("stove".equals(c.cookAt)) { Object[] m = MENU[sq.rnd.nextInt(MENU.length)]; h.dish = new Dish((String) m[0], (Double) m[1], (Double) m[2], (Integer) m[3]); h.reserved = null; started++; log("cook starts " + h.dish.name); c.cookPlan = ""; }
    } else if ("clear".equals(plan) && h != null && h.dish != null) {
      for (Hob o : hobs) if (o.node == h.node && o.dish != null && o.dish.state >= 1) { if (o.dish.state == 1) { ship().stock += o.dish.portions; served++; portions += o.dish.portions; log("served " + o.dish.name); } else log("scraped burnt " + o.dish.name); o.dish = null; }
    } else if (("stir".equals(plan)) && h != null) { for (Hob o : hobs) if (o.node == h.node && o.dish != null && o.dish.state == 0) { o.dish.tended = 0; o.dish.scorch = Math.max(0, o.dish.scorch - 0.4); } }
    return next(c);
  }
}
