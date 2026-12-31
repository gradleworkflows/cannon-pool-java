package cp;

import cp.Body.Blk;
import java.util.*;

/** All the crew of one ship, in the ship's own (design) coordinates: spawned in the bunks, walking by the Nav graph, fighting by Crew's brain. */
public final class Squad {
  public final Nav nav; public final Body body; public final int team; public final ArrayList<Crew> crew = new ArrayList<>();
  public final ArrayList<double[]> events = new ArrayList<>();         // {kind (0 hit, 1 shot, 2 death, 3 blades clang), x, y, facing} in design coordinates; the game turns them into puffs and sounds
  public final ArrayList<Crew> raiders = new ArrayList<>();             // this ship's sailors who left it to board the enemy (in the air, on the hull or on the enemy deck)
  public final ArrayList<Crew> guests = new ArrayList<>();              // the enemy's sailors who stand on THIS ship's decks (in this ship's coordinates)
  public final ArrayList<Crew> out = new ArrayList<>();                 // crew that went over the side (they swim on in the world, but still belong here)
  public Squad foe;                                                    // the squad this one fights (same coordinate frame for now; boarding maps it later)
  /** the captain's standing orders for the gun crews: the share of the crew that may work guns (0.1..1), the n best-skilled sailors who get the guns first (0 = anybody), and a check-aim order (seconds left) that makes the gunners work out the enemy's bearing without the captain at the helm */
  public Body target;      /* the ship the captain picked: the gun crews prepare for it and fire at it, at nobody else (he may be fooled by false colours, so the choice is his) */ public int gunMode;      /* the captain's gun order: 0 AT TARGET (crews prepare by the prep zone and fire at will, at the target the captain picked), 1 HOLD (nobody loads, lays or fires: an ambush, a ship that thinks you a friend), 2 READY (crews load and lay on the mouse; the captain fires from the helm) */ public double gunShare = 0.5; public int gunBest; public double checkAimT; public boolean battle;      // battle: the captain has ordered the gun crews to aim at the enemy's strongest guns and fire on their own when in range
  public boolean alarm, showInside, allHands, held; /* held: the captain called all hands: they stay at their posts until he stands them down */ public double t, alarmT, rotaT; public final Random rnd;
  /** how dark it is (0 day, 1 night), set by the battle from the sky; the crew sleep only at night, in turns */
  public static double DARK = 1;
  /** seconds a sailor works before he may go to bed (at night), seconds he sleeps, and the hull health at or below which every hand works */
  public static final double MAX_LABOR = 150, SLEEP_T = 90, ALL_HANDS = 0.6;
  /** the player's captain (never in `crew`: the brain and the orders do not touch him), the node of the ship's wheel, and whether he is at the helm (the battle controls) or walking free */
  /** tests only: false keeps the captain up even when the deck is shot away */
  public static boolean FALLS = true;
  public boolean capJump;
  /** a walkable floor line (never a stair): x0 <= x1, a the node at x0, b the node at x1; endA / endB: nothing continues past that end (a ledge to hang from) */
  public static final class Seg { public final double x0, y0, x1, y1; public final int a, b; public boolean endA = true, endB = true; Seg(double x0, double y0, double x1, double y1, int a, int b) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.a = a; this.b = b; } public double yAt(double x) { return x1 == x0 ? y0 : y0 + (y1 - y0) * (x - x0) / (x1 - x0); } }
  ArrayList<Seg> segList;
  public ArrayList<Seg> segs() {
    if (segList != null) return segList; segList = new ArrayList<>();
    for (int k = 0; k < nav.nodes.size(); k++) { double[] p = nav.nodes.get(k); if (p[2] == Nav.K_STAIR) continue;
      for (Nav.Edge e : nav.adj.get(k)) { if (e.to <= k || e.stair >= 0 || stairEdge(k, e.to)) continue; double[] q = nav.nodes.get(e.to); if (q[2] == Nav.K_STAIR || Math.abs(q[0] - p[0]) < 1) continue;
        segList.add(p[0] < q[0] ? new Seg(p[0], p[1], q[0], q[1], k, e.to) : new Seg(q[0], q[1], p[0], p[1], e.to, k)); } }
    for (Seg g : segList) for (Seg h : segList) { if (g == h) continue; if (h.a == g.a && h.x1 < g.x0 - 1 || h.b == g.a && h.x0 < g.x0 - 1) g.endA = false; if (h.a == g.b && h.x1 > g.x1 + 1 || h.b == g.b && h.x0 > g.x1 + 1) g.endB = false; }
    return segList;
  }
  /** is this node the end of the line in that direction (dx > 0: nothing to the right) */
  public boolean endNode(int n, double dx) { double x = nav.nodes.get(n)[0]; for (Seg g : segs()) { if (g.a == n && g.x1 > x + 1 && dx > 0) return false; if (g.b == n && g.x0 < x - 1 && dx < 0) return false; } return true; }
  public double helmY, helmDeckL, helmDeckR, suppT;
  /** is there still hull under this point (the helm platform and the hatches vanish with the deck) */
  public boolean solidAt(double x, double y) {
    if (layers != null && layerNo != net.centre) return layers[net.centre].solidAt(x, y);
    if (body == null || body.blocks.isEmpty()) return true;
    for (Body.Blk bl : body.blocks) if (bl.alive && (Geo.pointInPoly(bl.pts, x, y + 8, 3) || Geo.pointInPoly(bl.pts, x, y - 10, 3))) return true;
    return false;
  }
  /** y of the weather deck at x (the nearest top node) */
  public double topY(double x) { if (layers != null && layerNo != net.centre) return layers[net.centre].topY(x); double bd = 1e18, y = 0; for (int n : top) { double[] p = nav.nodes.get(n); double d = Math.abs(p[0] - x); if (d < bd) { bd = d; y = p[1]; } } return y; }
  public Crew captain; public double wheelAng; public int wheelNode = -1; public boolean helm = true; public double wheelTurn, capDx, capDy; public boolean capRun; public int capAtk = -1; /** the left button is held (a flail or whip follows the mouse while it is) */ public boolean capHold; /** fight mode (a key): the arm and blade follow the mouse */ public boolean capFight, capGuard; /** where the mouse points, in the ship's own coordinates (the captain's gun follows it) */ public double capAimX, capAimY; public boolean capAimOn;
  /** who the boarders fight on this ship: the crew and the captain */
  public List<Crew> defenders() { if (captain == null || captain.dead()) return crew; ArrayList<Crew> l = new ArrayList<>(crew); l.add(captain); return l; }
  /** puts the captain on the weather deck at the wheel (the stern end of the top deck; the shipyard will set it later) */
  /** the duel ring: the other side fights the walking captain as well as the crew */
  public static boolean DUEL;
  /** fight mode: the foes near the captain are solid, nobody walks through anybody (the one who is pushed is moved a little each step, the other keeps his place) */
  void solidFoes() {
    Crew me = captain; if (me.rd != null) return;      // a man on the ground is no wall: nobody is shoved away from him
    double k = me.K(), minD = Double.parseDouble(System.getProperty("cp.gap", "26")) * k;
    for (Crew f : me.foes()) { if (f.dead() || f.rd != null || f.mode == Crew.M_SLEEP || f.mode == Crew.M_WATER || Math.abs(f.y - me.y) > 26 * k) continue; double d = f.x - me.x, ad = Math.abs(d);
      if (ad < minD) { double s = d != 0 ? Math.signum(d) : -me.face, o = minD - ad; f.x += s * o * 0.6; me.x -= s * o * 0.4; } }
  }
  public static boolean CAPTAIN = !Boolean.getBoolean("nocaptain");
  public void makeCaptain() {
    if (!CAPTAIN || top.isEmpty()) return; int facing = body != null ? body.facing : 1; double lo = 1e18, hi = -1e18; for (int n : top) { double x = nav.nodes.get(n)[0]; lo = Math.min(lo, x); hi = Math.max(hi, x); }
    double span = hi - lo, c0 = facing >= 0 ? lo : hi - 0.4 * span, pref = facing >= 0 ? lo + 0.14 * span : hi - 0.14 * span; int best = top.get(0); double bs = 1e18;
    for (int n : top) { double x = nav.nodes.get(n)[0]; if (x < c0 || x > c0 + 0.4 * span) continue; double sl = Math.abs(topY(x - 26) - topY(x + 26)) + Math.abs(x - pref) / 60; if (sl < bs) { bs = sl; best = n; } } // flattest stern spot: a wheel on a slope looks wrong
    double bx = nav.nodes.get(best)[0]; helmDeckL = topY(bx - 22); helmDeckR = topY(bx + 22); helmY = Math.min(nav.nodes.get(best)[1], Math.min(helmDeckL, helmDeckR));
    wheelNode = best; captain = new Crew(this, best); captain.face = facing >= 0 ? 1 : -1; captain.helmLock = true;
  }
  /** the captain steps with whatever the player wants (set by the battle each frame) */
  void captainStep(double dt) {
    Crew c = captain; if (c == null) return; c.update(dt);
    if (c.dead() || c.inWater) { showInside = false; return; }
    suppT -= dt; if (suppT <= 0) { suppT = 0.25; if (FALLS && body != null && c.pm == 0 && !c.supported()) { c.jumpReq = false; if (!c.tumble()) { helm = true; showInside = false; } return; } }   // the deck under him broke: he falls like any sailor
    wheelAng = wheelAng + (helm ? wheelTurn : 0) * 2.2 * dt;
    c.helmLock = helm; if (helm) { c.pn = wheelNode; c.ea = c.eb = -1; }
    c.jumpReq = !helm && capJump; capJump = false; if (capUse) { capUse = false; if (!helm) c.useLayerDoor(); }
    if (c.raid >= 2) return;       // in the air over to the other ship: the flight is stepped above
    c.aimAt(!helm && capAimOn, capAimX, capAimY); c.fightMode(!helm && capFight); c.guard(!helm && capFight && capGuard); c.push(!helm && capFight && capHold); c.mouseAt(!helm && (capHold || capFight), !helm && capAimOn, capAimX, capAimY); c.playerUpdate(dt, helm ? 0 : c.cursorDx(capDx, dt), helm ? 0 : capDy, capRun || c.cursorRun, helm ? -1 : capAtk); capAtk = -1;
    showInside = body != null && body.player && !helm && ((c.pm == 0 || c.pm == 3 || c.pm == 4) && c.covered());
  }
  public ArrayList<Integer> top = new ArrayList<>(), low = new ArrayList<>();   // reachable weather-deck nodes; reachable nodes on the lower decks

  /** the design this squad's walk network is made from: the ship's own for the main layer, the layer's for the others */
  public Design dz() { return layers == null || layerNo == net.centre ? (body != null && body.idz != null ? body.idz : nav.d) : nav.d; }
  /** the squad of the ship's main layer (this one when there are no layers) */
  public Squad mainSq() { return layers == null ? this : layers[net.centre]; }
  /** the duties that belong to a layer run for the men standing in it */
  void layerDuties(double dt) { if (layers == null) return; for (Squad q : layers) if (q != null && q != this) { q.cookDuty(dt); q.surgery.update(dt); q.layerLoose(dt); } commuteT -= dt; if (commuteT <= 0) { commuteT = 2; commute(); } }
  /** the furniture, lamps and casks of a lower layer slide and swing with the ship like those of the main layer */
  void layerLoose(double dt) { if (body == null || nav.d == null) return; if (loose == null || !loose.fits(nav.d)) loose = new Loose(nav.d); loose.step(dt, body.ang, body.w, (x, y) -> solidAt(x, y)); }
  double commuteT, nightT, choreT;
  static final String[][] CHORES = { { "bosun", "boatswain", "hold" }, { "carpenter", "carpenter", "hold" }, { "purser", "purser", "hold", "bread" }, { "cooper", "hold" }, { "sailing_master", "cartography", "captain" }, { "quartermaster", "quartermaster" }, { "mate", "TOP" }, { "gunner", "TOP" } };
  /** a man with nothing to do walks the rounds of his trade (the bosun to his store, the purser to the hold, the mate along the deck) and stays a while there */
  void chores(double dt) {
    choreT -= dt; if (choreT > 0 || alarm || foe != null) return; choreT = 1;
    for (Crew c : crew) { if (c.dead() || c.sailor == null || c.sailor.job == null || c.workLayer >= 0 || c.sq != this && layers == null) continue;
      if (c.choreN >= 0 && c.xr == null && !c.moving()) { c.choreN = -1; c.stay = 10 + rnd.nextDouble() * 20; continue; }
      c.choreCool -= 1; if (c.choreCool > 0 || c.xr != null || c.moving() || c.stay > 0 || !(c.mode == Crew.M_STAND || c.mode == Crew.M_WATCH) || c.sq != this) continue;
      String[] ty = null; for (String[] r : CHORES) if (r[0].equals(c.sailor.job)) ty = r; if (ty == null) continue;
      ArrayList<int[]> opt = new ArrayList<>();
      for (int k = 1; k < ty.length; k++) { if (ty[k].equals("TOP")) { if (!top.isEmpty()) opt.add(new int[] { layerNo, top.get(rnd.nextInt(top.size())) }); continue; }
        for (Squad q : layers == null ? new Squad[] { this } : layers) { if (q == null) continue; Design zz = q.dz(); if (zz == null) continue; for (Design.Room r : zz.rooms) if (ty[k].equals(r.type)) { ArrayList<Integer> in = q.surgery.nodesIn(r); if (!in.isEmpty()) opt.add(new int[] { q.layerNo, in.get(rnd.nextInt(in.size())) }); } } }
      c.choreCool = 25 + rnd.nextDouble() * 35; int[] rs = stores.restock(c); if (rs != null && ("cooper".equals(c.sailor.job) || "purser".equals(c.sailor.job) || rnd.nextDouble() < 0.3)) { c.startHaul(rs[0], rs[1]); continue; } if (opt.isEmpty()) continue; int[] o = opt.get(rnd.nextInt(opt.size())); if (c.sendTo(o[0], o[1])) { c.choreN = o[1]; c.choreL = o[0]; } }
  }
  /** the cook and the surgeon work where the stove / the cockpit is: that layer is their work place, and they go there when they have nothing else to do */
  void commute() {
    ArrayList<int[]> stoves = new ArrayList<>(), cocks = new ArrayList<>();       // every galley and every cockpit of the ship: {layer, node}
    for (Squad q : layers) { if (q == null) continue; for (CookSpot sp : q.cookSpots("stove")) stoves.add(new int[] { q.layerNo, sp.node });
      for (Design.Room r : q.surgery.rooms("cockpit")) { ArrayList<Integer> in = q.surgery.nodesIn(r); if (!in.isEmpty()) cocks.add(new int[] { q.layerNo, in.get(in.size() / 2) }); } }
    int ck = 0, sg = 0;
    for (Crew c : crew) { c.workLayer = -1; c.workNode = -1; if (c.sailor == null || c.dead()) continue; boolean cook = "cook".equals(c.sailor.job), doc = "surgeon".equals(c.sailor.job); if (!cook && !doc) continue;
      ArrayList<int[]> w = cook ? stoves : cocks; if (w.isEmpty()) continue; int[] pick = null; int k = cook ? ck++ : sg++;
      ArrayList<int[]> lw = new ArrayList<>(); for (int[] o : w) { boolean seen = false; for (int[] z : lw) if (z[0] == o[0]) seen = true; if (!seen) lw.add(o); }       // one work place per layer: the men are shared out over the galleys / cockpits
      pick = lw.get((k + (cook ? c.workIdx : 0)) % lw.size());
      c.workLayer = pick[0]; c.workNode = pick[1]; }
  }
  public boolean capUse;                                                          // the player pressed "use": a layer door close by takes him to the next layer
  /** the layer the player is in (the one the inside view shows) */
  public int viewNo() { return net == null ? 0 : captain != null && captain.sq != null && captain.sq.layers == layers ? captain.sq.layerNo : net.centre; }
  /** the squad (walk network) of the layer shown */
  public Squad viewSq() { int v = viewNo(); return layers != null && v >= 0 && v < layers.length && layers[v] != null ? layers[v] : this; }
  public LayerNet net; public Squad[] layers; public int layerNo;                // ships with depth layers: one light Squad per walkable layer (its Nav), crew change layers through the layer doors
  public final int[] comp;                                                      // walkable piece each node belongs to (the weather deck may be in several pieces)
  Squad(Nav nav, Body body, int team, long seed) {
    this.nav = nav; this.body = body; this.team = team; rnd = new Random(seed);
    comp = new int[nav.nodes.size()]; Arrays.fill(comp, -1); int k = 0;
    for (int i = 0; i < comp.length; i++) { if (comp[i] >= 0) continue; ArrayDeque<Integer> q = new ArrayDeque<>(); q.add(i); comp[i] = k; while (!q.isEmpty()) { int a = q.poll(); for (Nav.Edge e : nav.adj.get(a)) if (comp[e.to] < 0) { comp[e.to] = k; q.add(e.to); } } k++; }
  }

  /** the crew of a ship that has quarters; null when the design has no bunks */
  public static Squad forBody(Body b) {
    Design d = b.idz; if (d == null || d.beds.isEmpty()) return null;
    long seed = Double.doubleToLongBits(b.x) ^ d.beds.size() * 7919L;
    Squad q = b.player && !b.fixed && Roster.R != null ? of(d, b, b.team, seed, Roster.R.aboard()) : of(d, b, b.team, seed, null);
    if (q != null && b.player && !b.fixed) q.makeCaptain();   // a fort has a garrison of its own, no captain
    return q;
  }
  public static Squad of(Design d, Body b, int team, long seed) { return of(d, b, team, seed, null); }
  /** crew = the sailors who sail (the player's roster); null makes a fresh random crew, one for every bunk */
  public static Squad of(Design d, Body b, int team, long seed, List<Roster.Sailor> crew) {
    if (b != null && World.S != null && b == World.S.player && Roster.R != null) { Roster.keep = Stores.keepFactor(d); }
    final boolean given = crew != null; Nav nav = new Nav(d); Squad s = new Squad(nav, b, team, seed); int n = nav.crewCount(); s.makeLayers(d, nav); if (s.layers != null) for (Squad q : s.layers) if (q != null && q != s) n += q.nav.crewCount();
    if (crew == null) { Variants.Roll vr = d.roll != null ? d.roll : b != null && b.design != null ? b.design.roll : null; crew = Roster.randomCrew(n, s.rnd, vr != null ? vr.skillLo : 0.05, vr != null ? vr.skillHi : 0.6); } else n = Math.min(n, crew.size());
    for (int i = 0; i < nav.nodes.size(); i++) { double[] p = nav.nodes.get(i); if (!nav.reach[i]) continue; if (p[2] == Nav.K_TOP) s.top.add(i); else if (p[2] != Nav.K_STAIR) s.low.add(i); }
    int made = 0; for (int i = 0; i < n; i++) {
      int[] sl = Nav.slot(d, i); if (sl == null) continue; int bi = sl[0]; if (!nav.bedOk[bi]) continue; Crew c = new Crew(s, i, nav.bedNode[bi], d.beds.get(bi), sl[1], i < crew.size() ? crew.get(i) : null); s.crew.add(c); made++;
    }
    if (s.layers != null) for (int li = 0; li < s.layers.length; li++) { Squad q = s.layers[li]; if (q == null || q == s) continue; Nav ln = q.nav; Design ld = ln.d; int ln0 = ln.crewCount();
      for (int k = 0; k < ln0; k++) { if (given && made >= crew.size()) break; int[] sl = Nav.slot(ld, k); if (sl == null || !ln.bedOk[sl[0]]) continue; int id = 100 + made; Crew c = new Crew(s, id, ln.bedNode[sl[0]], ld.beds.get(sl[0]), sl[1], made < crew.size() ? crew.get(made) : null); c.bedLayer = li; c.sq = q; q.crew.add(c); s.crew.add(c); c.settle(ln.bedNode[sl[0]]); made++; } }
    int watch = made == 0 ? 0 : Math.max(1, (int) Math.round(made * 0.05)); ArrayList<Crew> pool = new ArrayList<>(s.crew); Collections.shuffle(pool, s.rnd);
    for (int i = 0; i < watch && i < pool.size(); i++) pool.get(i).setWatch();
    return s;
  }
  /** builds the other layers' walk networks and a light squad for each; the centre layer is this squad itself */
  /** the lower layers' squads follow the main one (alarm, enemy, time) so that men sleeping there wake and fight as the rest do */
  void syncLayers() { if (layers == null) return; for (Squad q : layers) if (q != null && q != this) { q.alarm = alarm; q.alarmT = alarmT; q.foe = foe; q.allHands = allHands; q.t = t; } }
  void makeLayers(Design d, Nav centreNav) {
    LayerNet n = LayerNet.of(d, centreNav); if (n == null) return; net = n; layers = new Squad[n.count()]; layerNo = n.centre; layers[n.centre] = this;
    for (int i = 0; i < n.count(); i++) { if (i == n.centre || n.nav[i] == null) continue; Squad q = new Squad(n.nav[i], body, team, 7L + i); q.net = n; q.layers = layers; q.layerNo = i; layers[i] = q;
      for (int k = 0; k < q.comp.length; k++) { double[] p = n.nav[i].nodes.get(k); if (!n.nav[i].reach[k]) continue; if (p[2] == Nav.K_TOP) q.top.add(k); else if (p[2] != Nav.K_STAIR) q.low.add(k); } }
  }
  /** sailors who could go on a raid now: alive, not on watch, not in the water, not already going */
  /** is there ship under a spot (the hull blocks that are still alive)? */
  public boolean solid(double x, double y) {
    if (body == null || body.blocks.isEmpty()) return true;
    for (Body.Blk bl : body.blocks) if (bl.alive && (Geo.pointInPoly(bl.pts, x, y + 8, 3) || Geo.pointInPoly(bl.pts, x, y - 10, 3))) return true;
    return false;
  }
  public int mobile() { int n = 0; for (Crew c : crew) if (!c.dead() && !c.watch && c.mode != Crew.M_WATER && c.mode != Crew.M_RAID) n++; return n; }
  /** sailors of this ship still alive, wherever they are (aboard, boarding, in the water) */
  /** health of the whole crew as a fraction of what it had at full strength: the dead count as zero (everyone of the ship, boarders away included) */
  public double hpFrac() { double h = 0, m = 0; for (Crew c : everyone()) { m += c.maxHp; h += Math.max(0, c.hp); } return m > 0 ? h / m : 1; }
  public int alive() { int n = 0; for (Crew c : everyone()) if (!c.dead()) n++; return n; }
  /** everyone who can go over to the enemy ship takes the walk to the rail; returns how many */
  public int noBill, lastRaidClimb;       // how many were left behind for want of a boarding bill (last order), and whether it was a climb
  public int raid(Body tb) { return raid(tb, 1); }
  /** `share` of the crew goes over (the gunners stay at their guns when it is less than 1) */
  public int raid(Body tb, double share) {
    noBill = 0; Squad es = tb.squad; if (es == null || body == null || es.top.isEmpty()) return 0; boolean climb = Raid.climb(body, tb); lastRaidClimb = climb ? 1 : 0; double dirS = tb.x >= body.x ? 1 : -1; int k = 0;
    double[] ref = null; int gn = -1; double bd = 1e18;
    for (Crew c : crew) {
      if (c.dead() || c.watch || c.mode == Crew.M_WATER || c.mode == Crew.M_RAID) continue; int h = c.here(); if (h < 0) continue;
      if (share < 1 && (c.mode == Crew.M_GUN || (c.id * 7 + 3) % 100 >= share * 100)) continue;
      if (climb && !Raid.hasBill(c)) { noBill++; continue; }                  // the enemy deck is higher: only sailors with a boarding bill can climb up
      int ln = -1; double best = -1e18;                                      // the rail: the walkable top-deck spot nearest the enemy, on the piece of deck this sailor can reach
      for (int n : top) { if (comp[n] != comp[h]) continue; double[] p = nav.nodes.get(n); if (!solid(p[0], p[1]) || !solid(p[0] - 12, p[1]) || !solid(p[0] + 12, p[1])) continue; double v = dirS * body.worldOf(p[0], p[1])[0]; if (v > best) { best = v; ln = n; } }
      if (ln < 0) continue;
      if (gn < 0) { double[] lp = nav.nodes.get(ln); ref = body.worldOf(lp[0], lp[1]);
        int main = es.mainComp();                                           // land where the defenders are: the biggest connected piece of their deck
        for (int n : es.top) { if (es.comp[n] != main) continue; double[] p = es.nav.nodes.get(n); if (!es.solid(p[0], p[1]) || !es.solid(p[0] - 14, p[1]) || !es.solid(p[0] + 14, p[1])) continue; double[] w = tb.worldOf(p[0], p[1]); double d = Math.hypot(w[0] - ref[0], w[1] - ref[1]); if (d < bd) { bd = d; gn = n; } } }
      double h2 = climb ? Math.max(20, Raid.deckY(body) - Raid.deckY(tb)) : 0;
      c.sendRaid(tb, ln, gn, climb, h2, k * 0.14); k++;
    }
    return k;
  }
  // ------------------------------------------------------------------ going over, and coming back
  /** the rail: the weather-deck spot (on the piece of deck `from` belongs to) nearest the other ship */
  public int railToward(Body tb, int from) {
    if (body == null || from < 0) return -1; double dirS = tb.x >= body.x ? 1 : -1, best = -1e18; int ln = -1;
    for (int n : top) { if (comp[n] != comp[from]) continue; double[] p = nav.nodes.get(n); if (!solid(p[0], p[1]) || !solid(p[0] - 12, p[1]) || !solid(p[0] + 12, p[1])) continue; double v = dirS * body.worldOf(p[0], p[1])[0]; if (v > best) { best = v; ln = n; } }
    return ln;
  }
  /** where a man jumping from the world point `ref` lands on THIS ship's deck: the node of its main deck nearest the point */
  public int landing(Body tb, double[] ref) {
    int main = mainComp(), gn = -1; double bd = 1e18;
    for (int n : top) { if (comp[n] != main) continue; double[] p = nav.nodes.get(n); if (!solid(p[0], p[1]) || !solid(p[0] - 14, p[1]) || !solid(p[0] + 14, p[1])) continue; double[] w = tb.worldOf(p[0], p[1]); double d = Math.hypot(w[0] - ref[0], w[1] - ref[1]); if (d < bd) { bd = d; gn = n; } }
    return gn;
  }
  /** is the captain close enough to the rail to jump (toward ship tb)? */
  public boolean captainAtRail(Body tb) {
    Crew c = captain; if (c == null || c.dead() || body == null || c.sq != this || !c.onTop || c.pm != 0 || c.helmLock) return false;
    int h = c.pn >= 0 ? c.pn : c.here(); int ln = railToward(tb, h); if (ln < 0) return false; double[] lp = nav.nodes.get(ln); return Math.abs(lp[0] - c.x) < 60 * c.K();
  }
  /** the captain goes over to the enemy ship (he fights there, in its frame) */
  public boolean captainRaid(Body tb) {
    Crew c = captain; if (tb == null || tb.squad == null || !captainAtRail(tb) || !Raid.alongside(body, tb)) return false;
    boolean climb = Raid.climb(body, tb); if (climb && !Raid.hasBill(c)) { World.S.say("The enemy deck is too high: you need a boarding bill in your hand"); return false; }
    int gn = tb.squad.landing(tb, body.worldOf(c.x, c.y)); if (gn < 0) return false;
    c.jumpOver(tb, gn, climb, climb ? Math.max(20, Raid.deckY(body) - Raid.deckY(tb)) : 0); World.S.say("You leap over to the enemy deck!"); return true;
  }
  /** the captain, standing on the enemy deck, goes back to his own ship */
  public boolean captainBack() {
    Crew c = captain; if (c == null || c.dead() || c.sq == this || c.sq == null || c.sq.body == null || body == null || c.raid != 0 || c.pm != 0 || !c.onTop) return false;
    Squad es = c.sq; if (!Raid.alongside(es.body, body)) return false; int h = c.pn >= 0 ? c.pn : c.here(); int ln = es.railToward(body, h); if (ln < 0 || Math.abs(es.nav.nodes.get(ln)[0] - c.x) >= 60 * c.K()) { World.S.say("Go to the rail on your own ship's side to jump back"); return false; }
    int gn = landing(es.body, es.body.worldOf(c.x, c.y)); if (gn < 0) return false; boolean climb = Raid.climb(es.body, body);
    c.jumpOver(body, gn, climb, climb ? Math.max(20, Raid.deckY(es.body) - Raid.deckY(body)) : 0); World.S.say("You jump back to your ship"); return true;
  }
  /** this ship's sailors who stand on the enemy deck now */
  public int boarders() { int n = 0; for (Crew c : raiders) if (c != captain && c.sq != this && c.raid == 0 && !c.dead()) n++; return n; }
  /** the boarders fall back: each walks to the rail and jumps home; returns how many */
  public int retreat() { int n = 0; for (Crew c : new ArrayList<>(raiders)) if (c != captain && c.sq != this && c.raid == 0 && !c.dead() && c.mode != Crew.M_WATER) { int before = c.raid; c.sendBack(); if (c.raid != before) n++; } return n; }
  public int boardMax; public boolean boardFailed; double watchT;
  /** a boarding that is going badly ends by itself: the boarders are few, or hurt and outnumbered, and fall back */
  void boardWatch(double dt) {
    watchT -= dt; if (watchT > 0) return; watchT = 0.5; int n = boarders(); if (n == 0) { boardMax = 0; boardFailed = false; return; } boardMax = Math.max(boardMax, n);
    double mine = 0, mineMax = 0; for (Crew c : raiders) if (c != captain && c.sq != this && c.raid == 0 && !c.dead()) { mine += Math.max(0, c.hp); mineMax += c.maxHp; }
    Squad es = null; for (Crew c : raiders) if (c.sq != this && c.raid == 0) { es = c.sq; break; } double theirs = 0; if (es != null) for (Crew c : es.crew) if (!c.dead() && c.mode != Crew.M_SLEEP) theirs += Math.max(0, c.hp);
    boolean failing = boardMax >= 3 && (n <= Math.max(1, 0.4 * boardMax) || mine < 0.45 * theirs && mine < 0.5 * mineMax);
    if (failing && !boardFailed) { boardFailed = true; int r = retreat(); if (body != null && body.player && r > 0) World.S.say("THE BOARDING FAILS: the boarders fall back to the ship!"); }
  }
  /** the walkable piece (of the weather deck) most of the crew belongs to */
  public int mainComp() { HashMap<Integer, Integer> m = new HashMap<>(); int best = -1, bc = 0; for (Crew c : crew) { int h = c.here(); if (h < 0) continue; int k = m.merge(comp[h], 1, Integer::sum); if (k > bc) { bc = k; best = comp[h]; } } if (best >= 0) return best; for (int n : top) { int k = m.merge(comp[n], 1, Integer::sum); if (k > bc) { bc = k; best = comp[n]; } } return best; }
  public int compOf(int node) { return node < 0 ? -1 : comp[node]; }
  public int living() { int n = 0; for (Crew c : crew) if (!c.dead()) n++; return n; }
  public int awake() { int n = 0; for (Crew c : crew) if (c.mode != Crew.M_SLEEP && !c.dead()) n++; return n; }

  /** sleep in turns: nobody sleeps by day; at night the sailors who have worked longest go to bed, never more than half the crew at once; at 60% hull health or less (or at the alarm) everybody works */
  void rota(double dt) {
    rotaT -= dt; if (rotaT > 0) return; rotaT = 0.5;
    allHands = body != null && Combat.hullFrac(body) <= ALL_HANDS; nightT = DARK >= 0.5 ? nightT + 0.5 : 0;
    if (DARK < 0.5 || allHands || alarm) { for (Crew c : crew) if (c.mode == Crew.M_RETURN && !alarm) { c.mode = c.watch ? Crew.M_WATCH : Crew.M_STAND; c.wait = 1; c.path = new int[0]; } return; }
    int asleep = 0, live = 0; for (Crew c : crew) { if (c.dead()) continue; live++; if (c.mode == Crew.M_SLEEP || c.mode == Crew.M_RETURN) asleep++; }
    if (asleep >= Math.max(1, live / 2)) return;
    Crew best = null; for (Crew c : crew) if (c != captain && !c.dead() && !c.watch && c.mode == Crew.M_STAND && c.labor >= MAX_LABOR * Math.max(0, 1 - nightT / 90) && c.bedNode >= 0 && (best == null || c.labor > best.labor)) best = c;
    if (best != null) best.goBed();
  }
  /** battle stations on (true) or off (false): the sleepers come up to the top deck one after the other, or go back to bed */
  public void alarm(boolean on) { if (on == alarm) return; alarm = on; alarmT = 0; for (Crew c : crew) c.onAlarm(on); }
  /** gives every crew member the same weapon state (until the weapons exist: the loadout decides the animation) */
  public void arm(int loadout) { for (Crew c : crew) c.armLegacy(loadout); }
  /** every crew member carries the same weapons (the second may be null; a two-hander leaves no hand for it) */
  public void arm(Weapon main, Weapon off) { for (Crew c : crew) c.arm(main, off); }

  /** a sailor left the ship */
  void out(Crew c) { if (c.home == this) pendingOut.add(c); else pendingOut.add(c); }
  final ArrayList<Crew> pendingOut = new ArrayList<>();
  /** every sailor of this ship, aboard or not */
  public List<Crew> everyone() { ArrayList<Crew> l = new ArrayList<>(crew); l.addAll(out); l.addAll(raiders); return l; }
  /** the ship is going down: everybody leaves it, one after the other */
  public static final double RISE_T = 9;                          // seconds the water takes to climb from the keel to the sea level in a ship that is going down
  double flT; double[] keel;                                // time since the sinking began; the lowest point of the hull (ship frame)
  public void abandon(World S, double dt, Body b) {
    t += dt; flT += dt; events.clear();
    if (keel == null) { keel = new double[] { 0, -1e9 }; for (Body.Blk bl : b.blocks) for (double[] p : bl.pts) if (p[1] > keel[1]) keel = new double[] { p[0], p[1] }; }
    double[] kw = b.worldOf(keel[0], keel[1]); double lvl = kw[1] + (S.surfaceY(b.x) - kw[1]) * Math.min(1, flT / RISE_T);   // the water inside: it rises from the keel, the lowest beds are touched first
    for (Crew c : new ArrayList<>(guests)) { if (c.dead() || c.inWater) continue; if (c.abT < 0) c.abT = t + 0.2 + rnd.nextDouble() * 2.3; if (t >= c.abT) c.fall(S, b, (rnd.nextDouble() - 0.5) * 40); }
    for (Crew c : crew) {
      if (c.dead() || c.inWater) continue;
      if (c.onTop || c.climbing || c.jumping) { if (c.abT < 0) c.abT = t + 0.2 + rnd.nextDouble() * 2.3; if (t >= c.abT) c.fall(S, b, (rnd.nextDouble() - 0.5) * 40); }   // on deck: they see it and jump
      else { double[] w = b.worldOf(c.x, c.y); if (w[1] >= lvl || flT > RISE_T + 2) c.fall(S, b, (rnd.nextDouble() - 0.5) * 12); }                        // inside: they come out when the water touches their bed
    }
    flush();
  }
  public void flush() { if (pendingOut.isEmpty()) return; for (Crew c : pendingOut) { if (c.home == this) { crew.remove(c); out.add(c); } else { guests.remove(c); c.home.raiders.remove(c); c.home.out.add(c); } } pendingOut.clear(); }
  // ------------------------------------------------------------------ orders: powder-keg mines
  public final ArrayList<Integer> kegQ = new ArrayList<>(); double kgT;
  /** the walkable spot next to the grand magazine (the battery of kind "magazine"; else any hold battery), or -1 */
  public int magazineNode() {
    if (body == null) return -1; Body.Batt bt = null; for (Body.Batt r : body.batts) if ("magazine".equals(r.kind)) { bt = r; break; } if (bt == null) return -1;
    int best = -1; double bd = 1e18; for (int i = 0; i < nav.nodes.size(); i++) { if (!nav.reach[i]) continue; double[] p = nav.nodes.get(i); if (p[2] == Nav.K_STAIR) continue;
      double dx = Math.max(Math.max(bt.x0 - p[0], 0), p[0] - bt.x1), dy = Math.max(Math.max(bt.y0 - p[1], 0), p[1] - bt.y1), dd = Math.hypot(dx, dy) + 0.01 * Math.abs(p[0] - (bt.x0 + bt.x1) / 2); if (dd < bd) { bd = dd; best = i; } }
    return bd < 120 ? best : -1;
  }
  /** the end of the weather deck on the side `dir` (+1 right, -1 left), or -1 */
  public int railNode(int dir) { return railNode(dir, -1); }
  /** ... on the same walkable piece as node `from` (when from >= 0): a keg must be carried there on foot */
  public int railNode(int dir, int from) {
    int best = -1; double bx = -1e18; for (int i = 0; i < nav.nodes.size(); i++) { if (!nav.reach[i]) continue; if (from >= 0 && comp[i] != comp[from]) continue; double[] p = nav.nodes.get(i); if (p[2] != Nav.K_TOP) continue; if (dir * p[0] > bx) { bx = dir * p[0]; best = i; } } return best;
  }
  /** order: a keg from the magazine goes over the side `dir` (+1 right, -1 left). Returns null when it was taken, else why not. */
  public String orderKeg(int dir) {
    if (body == null) return "No ship"; int mg = magazineNode(); if (mg < 0) return "No grand magazine to fetch a keg from"; if (railNode(dir, mg) < 0) return "No way from the magazine up to the deck on that side (stairs?)";
    if (body.player && World.S.inv[Data.KEG] - kegQ.size() - kegsCarried() < 1) return "No powder kegs left"; if (kegQ.size() >= 6) return "Enough kegs ordered";
    kegQ.add(dir); return null;
  }
  int kegsCarried() { int n = 0; for (Crew c : crew) if (c.mode == Crew.M_KEG) n++; return n; }
  void kegDuty(double dt) {
    if (kegQ.isEmpty()) return; kgT -= dt; if (kgT > 0) return; kgT = 0.5;
    int mag = magazineNode(); if (mag < 0) { kegQ.clear(); return; }
    int dir = kegQ.get(0), edge = railNode(dir, mag); if (edge < 0) { kegQ.remove(0); return; }
    double[] mp = nav.nodes.get(mag); Crew best = null; double bd = 1e18;
    for (Crew c : crew) { if (!c.canKeg()) continue; int h = c.here(); if (h < 0 || comp[h] != comp[mag]) continue; double d = Math.abs(c.x - mp[0]) + 2 * Math.abs(c.y - mp[1]); if (d < bd) { bd = d; best = c; } }
    if (best != null) { kegQ.remove(0); best.startKeg(mag, edge, dir); }
  }
  // ------------------------------------------------------------------ leak duty
  double ldT;
  /** idle sailors (the carpenter first) go to a hole under the waterline and plug it; a big leak takes two */
  void leakDuty(double dt) {
    ldT -= dt; if (ldT > 0 || body == null || body.leaks == null || body.leaks.isEmpty() || body.sunk) return; ldT = 0.6;
    int busy = 0, awake = 0; for (Crew c : crew) { if (c.mode == Crew.M_PLUG) busy++; if (!c.dead() && c.mode != Crew.M_SLEEP) awake++; }
    for (Body.Leak l : new ArrayList<>(body.leaks)) {
      double[] P = body.worldOf(l.x, l.y); if (P[1] <= World.S.surfaceY(P[0]) - 6) continue;       // only holes the sea is coming through
      int have = 0; for (Crew c : crew) if (c.plugL == l) have++; int need = (l.A > 120 ? 2 : 1) - have; if (need <= 0) continue;
      int node = nav.nearest(l.x, l.y, 60); if (node < 0 || !nav.reach[node]) continue; double[] np = nav.nodes.get(node);
      for (int n = 0; n < need && busy < Math.max(2, awake * 0.3); n++) {
        Crew best = null; double bd = 1e18;
        for (Crew c : crew) { if (c.plugL != null || !c.canPlug()) continue; int h = c.here(); if (h < 0 || comp[h] != comp[node]) continue; double d = Math.abs(c.x - np[0]) + 2 * Math.abs(c.y - np[1]) - (c.sailor != null && "carpenter".equals(c.sailor.job) ? 400 : 0); if (d < bd) { bd = d; best = c; } }
        if (best == null) break; best.startPlug(l, node); busy++;
      }
    }
  }
  // ------------------------------------------------------------------ fire duty
  double fdT;
  boolean inRoom(Blk bl) { Design d = body == null ? null : body.idz; if (d != null) for (Design.Room r : d.rooms) if (r.contains(bl.gx, bl.gy)) return true; return false; }
  /** the walkable spot closest to a burning block that is near enough to chop it (or -1) */
  int fireNode(Blk bl) {
    int best = -1; double bd = 1e18, k = Crew.K();
    for (int i = 0; i < nav.nodes.size(); i++) { if (!nav.reach[i]) continue; double[] p = nav.nodes.get(i); if (p[2] == Nav.K_STAIR || !Geo.ptNearPoly(bl.pts, p[0], p[1] - 14 * k, 30 * k)) continue; double d = Math.abs(p[0] - bl.gx) + Math.abs(p[1] - bl.gy); if (d < bd) { bd = d; best = i; } }
    return best;
  }
  /** the sailors who are not fighting go and deal with a burning place: inside a room with wet sand, otherwise by chopping the burning planks off and throwing them into the sea */
  void fireDuty(double dt) {
    fdT -= dt; if (fdT > 0 || body == null || body.fires == null || body.fires.isEmpty()) return; fdT = 0.5;
    int busy = 0, awake = 0; for (Crew c : crew) { if (c.mode == Crew.M_FIRE) busy++; if (!c.dead() && c.mode != Crew.M_SLEEP) awake++; }
    for (Body.Fire f : new ArrayList<>(body.fires)) {
      if (!f.kind.equals("block") || !Combat.fireAlive(f) || f.t >= f.life) continue; Blk bl = (Blk) f.ref;
      if (f.retryT > 0) { f.retryT -= 0.5; continue; }
      int have = 0; for (Crew c : crew) if (c.fireF == f) have++;
      int need = (f.t > 0.5 * f.life ? 2 : 3) - have; if (need <= 0) continue;
      int node = fireNode(bl); if (node < 0) { f.retryT = 10; continue; }
      double[] np = nav.nodes.get(node); boolean sand = inRoom(bl) && (!body.player || Roster.R == null || Roster.R.metalOf("sand") >= 1);
      for (int n = 0; n < need && busy < Math.max(2, awake * 0.35); n++) {
        Crew best = null; double bd = 1e18;
        for (Crew c : crew) { if (c.fireF != null || !c.canFightFire()) continue; int h = c.here(); if (h < 0 || comp[h] != comp[node]) continue; double d = Math.abs(c.x - np[0]) + 2 * Math.abs(c.y - np[1]); if (d < bd) { bd = d; best = c; } }
        if (best == null) break; best.startFire(f, node, sand); busy++;
      }
    }
  }
  // ------------------------------------------------------------------ sail duty: setting and furling the sails is done by the crew, led by the Boatswain
  public boolean sailWanted; double sdT; boolean sailSaid;
  /** the walkable spots nearest to a mast's foot, the nearest of each separate deck first (some decks cannot be walked to from others) */
  ArrayList<Integer> mastNodes(double mx, double my, double dxOff) {
    java.util.HashMap<Integer, Integer> bestOf = new java.util.HashMap<>(); java.util.HashMap<Integer, Double> bdOf = new java.util.HashMap<>();
    for (int i = 0; i < nav.nodes.size(); i++) { if (!nav.reach[i]) continue; double[] p = nav.nodes.get(i); if (p[2] == Nav.K_STAIR) continue; double d = Math.abs(p[0] - (mx + dxOff)) + 2 * Math.abs(p[1] - my); if (d > 260) continue; int cp = comp[i]; Double o = bdOf.get(cp); if (o == null || d < o) { bdOf.put(cp, d); bestOf.put(cp, i); } }
    ArrayList<Integer> cs = new ArrayList<>(bestOf.keySet()); cs.sort((x, y) -> Double.compare(bdOf.get(x), bdOf.get(y))); ArrayList<Integer> r = new ArrayList<>(); for (int cp : cs) r.add(bestOf.get(cp)); return r;
  }
  int mastNode(double mx, double my, double dxOff) { ArrayList<Integer> l = mastNodes(mx, my, dxOff); return l.isEmpty() ? -1 : l.get(0); }
  static boolean DBG_SAIL = Boolean.getBoolean("cp.dbgsail");
  void sailDuty(double dt) {
    World S = World.S; if (S == null || body == null || !body.player) { sailWanted = false; return; }
    if (body.masts.isEmpty()) { sailWanted = false; S.furlRate = 1; return; }
    boolean need = Math.abs(S.furlK - S.furlLvl * 0.5) > 1e-4;
    if (!need) { sailWanted = false; sailSaid = false; S.furlRate = 1; return; }
    sailWanted = true; if (!sailSaid) { sailSaid = true; S.say(S.furlLvl > 0 ? "Boatswain: all hands to the sails!" : "Boatswain: all hands, loose the sails!"); }
    int hauling = 0; boolean bos = false; for (Crew c : crew) if (c.mode == Crew.M_SAIL && !c.dead() && !c.moving()) { if (c.sailRole == 1) bos = true; else if (c.hauling) hauling++; }
    int nm = Math.max(1, body.masts.size()), want = Math.min(10, 2 * nm);
    S.furlRate = Math.max(0.08, Math.min(1.5, hauling / (double) want)) * (bos ? 1.15 : 1);       // few hands: it takes long; nobody free: hardly moves at all
    sdT -= dt; if (sdT > 0) return; sdT = 0.7;
    int[] have = new int[nm]; int bosAt = 0; for (Crew c : crew) if (c.mode == Crew.M_SAIL) { int k = 0; double bdx = 1e18; for (int mi = 0; mi < nm; mi++) { double dx2 = Math.abs(body.masts.get(mi).x - c.sailMastX); if (dx2 < bdx) { bdx = dx2; k = mi; } } if (c.sailRole == 1) bosAt++; else have[k]++; }
    for (int mi = 0; mi < nm; mi++) {
      Mast m = body.masts.get(mi); if (Sails.isRopeSail(m)) continue;
      for (int n = have[mi]; n < 2; n++) {
        Crew best = null; int node = -1;
        for (int nd : mastNodes(m.x, m.y, (n % 2 == 0 ? -1 : 1) * (14 + 16 * (n / 2)))) { double[] np = nav.nodes.get(nd); double bd = 1e18;
          for (Crew c : crew) { if (!c.canSail()) continue; int h = c.here(); if (h < 0 || comp[h] != comp[nd]) continue; double d = Math.abs(c.x - np[0]) + 2 * Math.abs(c.y - np[1]) + (c.sailor != null && "bosun".equals(c.sailor.job) ? 1e6 : 0) + (c.mode == Crew.M_SLEEP ? 3000 : 0); if (d < bd) { bd = d; best = c; node = nd; } }
          if (best != null) break; }
        if (best == null) { double bdd = 1e18; for (Crew c : crew) { if (!c.canSail() || c.here() < 0) continue; double d = Math.abs(c.x - m.x) + (c.mode == Crew.M_SLEEP ? 3000 : 0); if (d < bdd) { bdd = d; best = c; } }       // the ropes are belayed at the pins of whichever deck the hands can reach
          if (best != null) { int cp = comp[best.here()], nb = -1; double nd2 = 1e18; for (int i = 0; i < nav.nodes.size(); i++) { if (!nav.reach[i] || comp[i] != cp) continue; double[] p = nav.nodes.get(i); if (p[2] == Nav.K_STAIR) continue; double d = Math.abs(p[0] - m.x) + 2 * Math.abs(p[1] - m.y); if (d < nd2) { nd2 = d; nb = i; } } node = nb; if (node < 0) best = null; } }
        if (best == null) break; best.startSail(node, 0, m.x);
      }
    }
    if (bosAt == 0) { Crew bo = null; for (Crew c : crew) if (c.sailor != null && "bosun".equals(c.sailor.job) && c.canSail()) { bo = c; break; } if (bo != null && nm > 0) { Mast m = body.masts.get(0); int node = mastNode(m.x, m.y, 40); int h = bo.here(); if (node >= 0 && h >= 0 && comp[h] == comp[node]) bo.startSail(node, 1, m.x); } }
  }
  // ------------------------------------------------------------------ cook duty: the cook works the stove, then the table and the pantry of the galley
  public static final class CookSpot { public int node, furn; public String what; public double secs, fx; }
  public final Galley galley = new Galley(this); public final Stores stores = new Stores(this);
  public int cooking() { int n = 0; for (Crew c : crew) if (c.mode == Crew.M_COOK) n++; return n; }
  /** the galley pieces of one kind: {node, x} of each that stands still and has a walkable spot beside it */
  public ArrayList<CookSpot> cookSpots(String kind) {
    ArrayList<CookSpot> l = new ArrayList<>(); Design dz = dz(); if (dz == null) return l;
    for (int i = 0; i < dz.furn.size(); i++) { Design.Furn f = dz.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null || !"cook".equals(t.role)) continue;
      String k = t.id.equals("galley_stove") ? "stove" : t.id.equals("kitchen_table") ? "table" : "pantry"; if (!k.equals(kind) || loose != null && i < loose.nf && loose.fm[i] != Loose.REST) continue;
      int n = nav.nearestWithin(f.x, f.y, Nav.STEP + 2, 6); if (n < 0 || !nav.reach[n]) continue; CookSpot c = new CookSpot(); c.node = n; c.furn = i; c.what = k; c.fx = f.x; c.secs = k.equals("stove") ? 18 + rnd.nextDouble() * 14 : 8 + rnd.nextDouble() * 8; l.add(c); }
    return l;
  }
  CookSpot pickCook(Crew c, String kind) {
    int h = c.here(); if (h < 0) return null; CookSpot best = null; double bd = 1e18;
    for (CookSpot s : cookSpots(kind)) { if (comp[s.node] != comp[h]) continue; boolean taken = false; for (Crew o : crew) if (o != c && o.mode == Crew.M_COOK && o.cookNode == s.node && o.sq == this) taken = true; if (taken) continue; double[] p = nav.nodes.get(s.node); double d = Math.abs(p[0] - c.x) + 2 * Math.abs(p[1] - c.y); if (d < bd) { bd = d; best = s; } }
    return best;
  }
  /** after the stove: the table, then the pantry, then done */
  CookSpot nextCook(Crew c) { String nx = c.cookAt.equals("stove") ? "table" : c.cookAt.equals("table") ? "pantry" : null; while (nx != null) { CookSpot s = pickCook(c, nx); if (s != null) return s; nx = nx.equals("table") ? "pantry" : null; } return null; }
  double cookFace(Crew c) { for (CookSpot s : cookSpots(c.cookAt.equals("stove") ? "stove" : c.cookAt)) if (s.node == c.cookNode) return s.fx >= c.x ? 1 : -1; return c.face; }
  public String cookSpotsDbg() { return cookSpots("stove").size() + "/" + cookSpots("table").size() + "/" + cookSpots("pantry").size(); }
  double ckT;
  void cookDuty(double dt) {
    galley.tick(dt); for (Crew c : crew) c.tickCook(dt); ckT -= dt; if (ckT > 0) return; ckT = 1;
    for (Crew c : crew) { if (!c.canCook()) continue; CookSpot s = galley.next(c); if (s == null) { c.cookCool = 8; continue; } c.startCook(s); }
  }
  public Loose loose; public final GunService guns = new GunService(this); public final Surgery surgery = new Surgery(this);
  /** a chair a sailor can sit on: where it stands, the floor node beside it, and which design piece it is */
  public static final class Seat { public double x, y; public boolean flip; public int node, furn; public Furniture.Type type; }
  public Seat[] seatList; public Crew[] seatBy; Design seatDz;
  public Seat[] seats() {
    Design dz = body == null ? null : body.idz; if (dz == null) return new Seat[0];
    if (seatList == null || seatDz != dz || seatList.length > dz.furn.size()) { ArrayList<Seat> l = new ArrayList<>();
      for (int i = 0; i < dz.furn.size(); i++) { Design.Furn f = dz.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null || !t.seat) continue; int n = nav.nearestWithin(f.x, f.y, Nav.STEP + 2, 5); if (n < 0) continue;
        Seat s = new Seat(); s.x = f.x; s.y = f.y; s.flip = f.flip; s.node = n; s.furn = i; s.type = t; l.add(s); }
      seatList = l.toArray(new Seat[0]); seatBy = new Crew[seatList.length]; seatDz = dz; }
    return seatList;
  }
  /** a chair that is still where it was built (not sliding, not lost) */
  public boolean seatUsable(int i) { Seat s = seatList[i]; return loose == null || s.furn >= loose.nf || loose.fm[s.furn] == Loose.REST && Math.abs(body == null ? 0 : Math.sin(body.ang)) < 0.5; }
  boolean tableNear(Seat s) { Design dz = body.idz; for (Design.Furn f : dz.furn) { Furniture.Type t = Furniture.of(f.t); if (t != null && t.table && Math.abs(f.x - s.x) < 45 && Math.abs(f.y - s.y) < 30) return true; } return false; }
  /** how much of the fire from ax toward bx at height y is stopped by furniture standing between (0 = none) */
  public double coverBetween(double ax, double bx, double y) {
    Design dz = body == null ? null : body.idz; if (dz == null) return 0; double lo = Math.min(ax, bx), hi = Math.max(ax, bx), best = 0;
    for (int i = 0; i < dz.furn.size(); i++) { Design.Furn f = dz.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null || t.cover <= 0 || Math.abs(f.y - y) > 8) continue; double fx = f.x + (loose != null && i < loose.nf ? loose.fx[i] : 0); if (fx > lo + 4 && fx < hi - 4 && (loose == null || i >= loose.nf || loose.fm[i] == Loose.REST)) best = Math.max(best, t.cover); }
    return best;
  }
  /** what is loose inside slides, falls, swings; whatever leaves through a hole is lost to the sea */
  void looseStep(double dt) {
    if (body == null || body.idz == null) return; Design dz = body.idz; if (loose == null || !loose.fits(dz)) loose = new Loose(dz);
    loose.step(dt, body.ang, body.w, (x, y) -> solidAt(x, y));
    checkAimT = Math.max(0, checkAimT - dt);
    loose.stepGuns(body, dt, body.ang, body.w, (x, y) -> solidAt(x, y), loose.alphaNow);
    for (int i = 0; i < loose.ng && i < body.cannons.size(); i++) { Body.Gun g = body.cannons.get(i); if (!g.loose || !g.alive || Math.abs(loose.gvx[i]) < 25) continue; double kg = Interior.gunWeight(Data.CANNONS[g.type]);   // a rolling gun crushes whoever is in its way
      for (Crew c : crew) if (c.hp > 0 && Math.abs(c.x - g.mx) < 12 && Math.abs(c.y - g.my) < 22) { c.splinterHit(Math.min(60, kg * Math.abs(loose.gvx[i]) * dt * 0.01)); if (c.hp > 0) c.knock(loose.gvx[i] * 0.9, -150); }
      for (Crew c : crew) if (c.rd != null) c.rd.sweep(g.mx - 14, g.my - 30, g.mx + 14, g.my + 4, loose.gvx[i], 0); }
    for (double[] sp : loose.spills) {   // a lit lamp or candle fell and landed: the planking under it may catch
      boolean oil = sp[2] > 0.5; Body.Blk bl = null; for (double dy : new double[] { 3, 8, -2 }) { for (Body.Blk k : body.blocks) if (k.alive && Geo.pointInPoly(k.pts, sp[0], sp[1] + dy, 3)) { bl = k; break; } if (bl != null) break; }
      double[] w = body.worldOf(sp[0], sp[1]); boolean wet = World.S != null && w[1] > World.S.surfaceY(w[0]);
      if (bl != null && !wet && Rng.random() < (oil ? 0.8 : 0.55)) { Combat.ignite(body, "block", bl, oil ? new double[] { 14, 0.5, 55, 2.0 } : new double[] { 9, 0.4, 40, 1.5 }); if (body.player && World.S != null) World.S.say(oil ? "An oil lamp fell and the deck is on fire!" : "A candle fell and the planking is alight!"); }
      else if (body.player && World.S != null) World.S.say(oil ? "An oil lamp fell and went out" : "A candle fell and went out"); }
    loose.spills.clear();
    for (String m : loose.news) if (body.player && World.S != null) World.S.say(m); loose.news.clear();
    for (double[] h : loose.hits) {   // a heavy piece struck the hull hard: the planking there may break (more with size and speed)
      Body.Blk bl = null; double lx = h[0] + h[2] * 6, ly = h[1] + h[3] * 6; for (Body.Blk k : body.blocks) if (k.alive && Geo.pointInPoly(k.pts, lx, ly, 3)) { bl = k; break; }
      if (bl != null) { double[] w = body.worldOf(lx, ly), w2 = body.worldOf(lx + h[2], ly + h[3]); double dx = w2[0] - w[0], dy = w2[1] - w[1], dl = Math.hypot(dx, dy); if (dl == 0) dl = 1; double vv = 260 + Math.sqrt(h[4]) * 25;
        Break.punch(body, bl, w[0], w[1], 0, dx / dl * vv, dy / dl * vv, Math.max(20, Math.min(400, h[4] * 0.35))); } }
    for (double[] l : loose.lost) { double[] w = body.worldOf(l[0], l[1]); if (World.S != null && World.S.seaHits.size() < 64) World.S.seaHits.add(new double[] { w[0], World.S.surfaceY(w[0]), 0, 140, 5, 0, 0 }); }
  }
  /** a crew-served gun has fired: the nearest free sailor at it plays the firing step */
  public void fireCue(Body.Gun g) {
    Crew best = null; double bd = 70; for (Crew c : crew) { if (c.mode == Crew.M_GUN || c.moving() || c.hp <= 0 || c.mode == Crew.M_FIGHT || c.mode == Crew.M_SLEEP || c.mode == Crew.M_DEAD) continue; double d = Math.hypot(c.x - g.mx, c.y - g.my); if (d < bd) { bd = d; best = c; } }
    if (best != null) best.fireCue(g);
  }
  double holeT; 
  /** mark the walkable nodes that have no live hull, deck or stair under them any more */
  void refreshHoles(double dt) {
    holeT -= dt; if (holeT > 0 || body == null || body.blocks.isEmpty()) return; holeT = 0.4; int n = nav.nodes.size(); if (nav.hole == null || nav.hole.length != n) nav.hole = new boolean[n];
    for (int i = 0; i < n; i++) { double[] q = nav.nodes.get(i); if (q[2] == Nav.K_STAIR || q[2] == Nav.K_DECK) { nav.hole[i] = false; continue; } boolean held = false;
      for (Body.Blk bl : body.blocks) if (bl.alive && (Geo.pointInPoly(bl.pts, q[0], q[1] + 8, 3) || Geo.pointInPoly(bl.pts, q[0], q[1] - 10, 3))) { held = true; break; }
      if (!held) { Design z = body.idz != null ? body.idz : nav.d; for (Design.Deck e : z.decks) if (Interior.deckAt(e, q[0]) && Math.abs(Interior.dkTop(e, q[0]) - q[1]) < 6) { held = true; break; } }
      nav.hole[i] = !held; }
  }
  /** how freely a walking man may go: 0 = he waits (every lane ahead of him is taken, or the passage is too narrow), 1 = free. Men walking the same way stack across the passage in lanes; a crowd slows them, and the one behind waits rather than cram in */
  public double crowd(Crew a, double dx) {
    int lanes = nav.lanes; if (lanes <= 0) return 0; if (Math.abs(dx) < 0.3) return 1; double dir = Math.signum(dx), K = Crew.K(), sp = 4.5 * K, band = 5 * K; int ahead = 0, near = 0;
    for (Crew b : crew) { if (b == a || b.sq != this || !b.moving() || Math.abs(a.y - b.y) > band) continue; double gap = (b.x - a.x) * dir; if (gap < -sp || gap > sp) continue; near++;
      boolean same = b.path[Math.min(b.pi, b.path.length - 1)] >= 0 && (nav.nodes.get(b.path[Math.min(b.pi, b.path.length - 1)])[0] - b.x) * dir > 0; boolean lowB = System.identityHashCode(b) < System.identityHashCode(a); if (same ? (gap > 0.01 || Math.abs(gap) <= 0.01 && lowB) : (gap > 0 && lowB)) ahead++; }      // oncoming men take lanes too: where it is too narrow for both, one of the two (always the same one) steps aside and waits
    if (ahead >= lanes) return 0; return near == 0 ? 1 : Math.max(0.4, 1 - 0.3 * near / lanes);
  }
  public void update(double dt) {
    refreshHoles(dt);
    looseStep(dt); t += dt; alarmT += dt; rota(dt); events.clear(); fireDuty(dt); sailDuty(dt); leakDuty(dt); kegDuty(dt); guns.update(dt); cookDuty(dt); ShipBell.duty(this, dt); surgery.update(dt); layerDuties(dt); chores(dt);
    syncLayers(); captainStep(dt); boardWatch(dt); for (Crew c : new ArrayList<>(crew)) c.update(dt); for (Crew c : new ArrayList<>(guests)) if (c != c.home.captain) c.update(dt); for (Crew c : new ArrayList<>(raiders)) if ((c.raid >= 2 || c.sq == this) && c != captain) c.update(dt); flush();
    if (capFight && captain != null && !helm && !captain.dead()) solidFoes();
    for (Crew c : crew) c.slide(dt);
    ragStep(dt); { ArrayList<Crew> lay = new ArrayList<>(crew); lay.addAll(guests); if (captain != null && !lay.contains(captain)) lay.add(captain); for (Crew c : lay) if (c.rd != null && c.mode != Crew.M_DEAD) { c.x = c.rd.px(); c.y = c.rd.lowest() - 2; } }      // after the bodies have pushed each other, every lying man is where his body is
    // standing sailors do not stack on one spot: a gentle push apart (kept on the walkable graph)
    int n = crew.size(); for (int i = 0; i < n; i++) {
      Crew a = crew.get(i); if (!a.still()) continue;
      for (int j = i + 1; j < n; j++) { Crew b = crew.get(j); if (!b.still() || Math.abs(a.y - b.y) > 5 * Crew.K()) continue; double dx = b.x - a.x, sp = 4.5 * Crew.K(); if (Math.abs(dx) > sp) continue;
        double push = (sp - Math.abs(dx)) * 0.5 * Math.min(1, dt * 12), sg = dx >= 0 ? 1 : -1; if (Math.abs(dx) < 0.01) sg = (i & 1) == 0 ? 1 : -1;
        a.nudge(-sg * push); b.nudge(sg * push); }
    }
  }
  RagGround ragG; double ragAng = 0; /** a duel ring has no ship: the ragdolls stand on a flat floor at this y (NaN: none) */ public double duelFloor = Double.NaN, duelX0 = -1e9, duelX1 = 1e9; FlatGround flatG;
  /** every ragdoll of the ship moves one step: gravity is down in the world, so in the ship's own coordinates it leans with the ship */
  void ragStep(double dt) {
    if (body == null && !Double.isNaN(duelFloor)) {
      ArrayList<Crew> a2 = new ArrayList<>(crew); a2.addAll(guests); if (captain != null && !a2.contains(captain)) a2.add(captain); if (flatG == null || flatG.floor != duelFloor) flatG = new FlatGround(duelFloor, duelX0, duelX1); double[] g2 = { 0, Data.PXG };
      for (Crew c : a2) if (c.rd != null) c.ragStep(dt, g2, flatG); ArrayList<Ragdoll> lv = new ArrayList<>(); for (Crew c : a2) if (c.rd != null) lv.add(c.rd); if (lv.size() > 1) Ragdoll.collide(lv); return; }
    if (body == null || body.idz == null) return; ArrayList<Crew> all = new ArrayList<>(crew); all.addAll(guests); if (captain != null && !all.contains(captain)) all.add(captain);
    ArrayList<Ragdoll> rds = null; for (Crew c : all) if (c.rd != null) { if (rds == null) rds = new ArrayList<>(); rds.add(c.rd); } if (rds == null) return;
    if (ragG == null) ragG = new RagGround(this); double c0 = Math.cos(body.ang), s0 = Math.sin(body.ang); double[] g = { Data.PXG * s0, Data.PXG * c0 };
    if (Math.abs(body.ang - ragAng) > 0.05) { ragAng = body.ang; for (Ragdoll r : rds) r.wake(); }       // the deck tilts: whatever lay still slides
    for (Crew c : all) if (c.rd != null) c.ragStep(dt, g, ragG);
    ArrayList<Ragdoll> live = new ArrayList<>(); for (Crew c : all) if (c.rd != null) live.add(c.rd); if (live.size() > 1) Ragdoll.collide(live);
  }
  /** a ball is flying toward this ship: the skilled sailors on deck who can see where it will pass step the other way (a ball is noticed once) */
  void scanBall(Body b, Combat.Ball ball) {
    double k = Crew.K(); double[][] P = new double[15][]; for (int i = 0; i < 15; i++) { double tt = 0.1 * (i + 1); P[i] = b.localOf(ball.x + ball.vx * tt, ball.y + ball.vy * tt + 0.5 * Data.PXG * tt * tt); }
    for (Crew c : crew) {
      if (c.dead() || c.mode == Crew.M_SLEEP || c.mode == Crew.M_WATER || c.dodgeT > 0 || ball.seen.contains(c)) continue; double sk = c.sailor != null ? c.sailor.skill() : 0.2; if (sk < 0.08) continue;
      double R = 6 + ball.r * 0.6 + 24 * k; int hit = -1;
      for (int i = 0; i < P.length; i++) if (Math.abs(P[i][0] - c.x) < R && Math.abs(P[i][1] - (c.y - 0.5 * Nav.CREW_PX)) < R + 0.5 * Nav.CREW_PX) { hit = i; break; }
      if (hit < 0) continue; double warn = 0.1 * (hit + 1);
      if (warn > 0.45 + 0.9 * sk) continue;                                 // not near enough to be seen yet: look again next frame
      ball.seen.add(c); if (warn < 0.2) continue;                           // too late
      if (rnd.nextDouble() < Math.min(0.92, sk * 1.1)) c.dodge(c.x >= P[hit][0] ? 1 : -1, ball);
    }
  }
  /** the edge is a ladder (a stair of the ladder style): climbed hand over hand, slowly */
  public boolean ladderEdge(int a, int b) { if (a < 0 || b < 0 || nav.d == null) return false; for (Nav.Edge e : nav.adj.get(a)) if (e.to == b) return e.stair >= 0 && e.stair < nav.d.stairs.size() && nav.d.stairs.get(e.stair).kind == 7; return false; }
  public boolean stairEdge(int a, int b) { if (a < 0 || b < 0) return false; for (Nav.Edge e : nav.adj.get(a)) if (e.to == b) return e.stair >= 0; return false; }
  int pickTop(Crew me) {
    int h = me.here(); if (top.isEmpty() || h < 0) return -1; int best = -1; double bd = -1;
    for (int k = 0; k < 14; k++) {                                       // the spot farthest from the others out of a few random ones (they spread along the deck)
      int n = top.get(rnd.nextInt(top.size())); if (comp[n] != comp[h]) continue; double[] p = nav.nodes.get(n), q; double m = 1e9;
      for (Crew c : crew) if (c != me && c.dest >= 0 && !c.dead()) { q = nav.nodes.get(c.dest); m = Math.min(m, Math.abs(q[0] - p[0])); }
      if (m > bd) { bd = m; best = n; }
    }
    return best;
  }
  int pickLow(Crew me) {
    int h = me.here(); if (low.isEmpty() || h < 0) return -1;
    for (int k = 0; k < 14; k++) { int n = low.get(rnd.nextInt(low.size())); if (comp[n] == comp[h]) return n; }
    return -1;
  }
}
