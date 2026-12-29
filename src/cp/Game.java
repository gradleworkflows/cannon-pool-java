package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Data.*;
import cp.Body.Blk;

/** One battle: setting it up and the per-frame update (run.js, without drawing, camera, HUD and DOM). */
public final class Game {
  private Game() {}
  static World W() { return World.S; }
  /** what the player does this frame */
  public static final class Input { public double dirIn; public boolean salvageEdge; public boolean furlEdge, anchorEdge, mouseDown, uiHover; public int ammoKey = -1; public double aimX, aimY, fireMin; public boolean noAim; /* the cursor has not been used yet: the guns keep their own direction */ }
  public static ArrayList<Design> enemyByWave = new ArrayList<>();       // index = wave (1..9), already mirrored and sea-ready
  public static Design enemyForWave(int wave) { int w = wave <= 8 ? wave : (wave % 2 == 1 ? 9 : 8); return enemyByWave.get(Math.max(1, w) - 1); }

  static double lowest(Body b) { double low = -1e9; for (Blk bl : b.blocks) for (double[] pt : bl.pts) low = Math.max(low, pt[1]); return low; }
  /** a duel: the player's ship against one enemy (mirrored, sea-ready design) */
  public static void initDuel(Design mine, int[] inv, int invCap, Design enemyMirrored, double dist) {
    World.reset(); Combat.resetCaches(); World S = W(); S.vs = true; S.vsDist = dist; S.camZ = clamp(1000 / (dist + 500), 0.025, 1); S.grace = true; S.spawnT = 0;
    Body p = Body.make(mine, 0); p.placeBody(400, SEA - 16 - lowest(p)); p.player = true; S.player = p; S.bodies.add(p);
    S.inv = Arrays.copyOf(inv, Data.AMMO_ITEMS.length); S.invCap = invCap; p.battT = 0; S.vsFoes = null; S.vsAllies = null;
    spawnEnemy(enemyMirrored);
    S.vsEnemy = S.bodies.get(S.bodies.size() - 1);
  }
  /** one place in a fleet line: the design as it sails (enemies already mirrored), its name, and whether the player sails it */
  public static final class Slot { public Design design; public String name; public boolean you, left; public Slot(Design d, String n, boolean y) { design = d; name = n; you = y; } }
  static double[] hullExt(Design d) { double x0 = 1e9, x1 = -1e9; for (Block bl : d.blocks) for (double[] pt : bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); } return new double[] { x0, x1 }; }
  public static final int VS_MAX = 5;
  /** a fleet battle (run.js fleetPlan + spawnFleet): your team on the left (front first), the enemy team on the right (front first); mid = water between the two front ships, gap = water between neighbours */
  public static void initFleet(List<Slot> a, List<Slot> b, double mid, double gap, int[] inv, int invCap) {
    World.reset(); Combat.resetCaches(); World S = W(); S.vs = true; S.vsMid = mid; S.vsGap = gap; S.grace = true; S.spawnT = 0;
    ArrayList<Object[]> plan = new ArrayList<>(); double cur = -mid / 2;
    for (Slot e : a) { double[] x = hullExt(e.design); plan.add(new Object[] { e, 0, cur - x[1], x[0], x[1] }); cur = cur - x[1] + x[0] - gap; }
    cur = mid / 2;
    for (Slot e : b) { double[] x = hullExt(e.design); plan.add(new Object[] { e, 1, cur - x[0], x[0], x[1] }); cur = cur - x[0] + x[1] + gap; }
    Object[] you = null; for (Object[] o : plan) if (((Slot) o[0]).you) you = o; if (you == null) for (Object[] o : plan) if ((Integer) o[1] == 0 && you == null) you = o;
    double sh = 400 - (Double) you[2]; for (Object[] o : plan) o[2] = (Double) o[2] + sh;
    Slot ys = (Slot) you[0];
    Body p = Body.make(ys.design, 0); p.placeBody(400, SEA - 16 - lowest(p)); p.player = true; p.label = ys.name; S.player = p; S.bodies.add(p);
    S.inv = Arrays.copyOf(inv, Data.AMMO_ITEMS.length); S.invCap = invCap; p.battT = 0; S.vsFoes = new ArrayList<>(); S.vsAllies = new ArrayList<>();
    double lo = 1e9, hi = -1e9;
    for (Object[] o : plan) {
      Slot e = (Slot) o[0]; double ox = (Double) o[2]; lo = Math.min(lo, ox + (Double) o[3]); hi = Math.max(hi, ox + (Double) o[4]);
      if (o == you) continue;
      Body k = Body.make(e.design, (Integer) o[1]); k.placeBody(ox, SEA - 22 - lowest(k)); k.ai.hold = Combat.aiHold(k); k.label = e.name;
      for (Body.Gun c : k.cannons) c.cd = 2 + Rng.random() * 3;
      if ((Integer) o[1] == 0) { k.ally = true; S.vsAllies.add(k); } else S.vsFoes.add(k);
      S.bodies.add(k);
    }
    S.vsSpan = hi - lo; S.vsEnemy = S.vsFoes.isEmpty() ? null : S.vsFoes.get(0); S.camZ = clamp(1000 / (S.vsSpan + 500), 0.025, 1);
  }
  /** a fort battle: the fort (a Design with fort = true, design y = 0 at the sea) stands on its island at x = 400; the enemy ships (mirrored, sea-ready) lie off its right side at the given distances (px from the fort's middle) */
  public static void initFort(Design fort, List<Slot> foes, double[] dist, int[] inv, int invCap) {
    World.reset(); Combat.resetCaches(); World S = W(); S.vs = true; S.grace = true; S.spawnT = 0; S.bergsInit = true;
    Body p = Body.make(fort, 0); p.placeBody(400, SEA); p.player = true; p.label = "Fort"; S.player = p; S.bodies.add(p); p.battT = 0;
    S.inv = Arrays.copyOf(inv, Data.AMMO_ITEMS.length); S.invCap = invCap; S.vsFoes = new ArrayList<>(); S.vsAllies = new ArrayList<>();
    double far = 0;
    for (int i = 0; i < foes.size(); i++) {
      Slot e = foes.get(i); Body k = Body.make(e.design, 1); double dd = dist != null && i < dist.length ? dist[i] : 1500 + 400 * i, x = e.left ? 400 - dd : 400 + dd; k.placeBody(x, SEA - 22 - lowest(k)); k.ai.hold = Combat.aiHold(k); k.label = e.name;
      for (Body.Gun c : k.cannons) c.cd = 2 + Rng.random() * 3;
      S.vsFoes.add(k); S.bodies.add(k); far = Math.max(far, Math.abs(x - 400));
    }
    S.vsSpan = far + 600; S.vsEnemy = S.vsFoes.isEmpty() ? null : S.vsFoes.get(0); S.camZ = clamp(1000 / (S.vsSpan + 500), 0.025, 1);
  }
  /** the endless mode: waves of enemies */
  /** the campaign at sea: no enemy ever spawns */
  public static boolean PEACE;
  /** true: crews choose targets and aim on their own; false: they aim at the mouse, with an error that shrinks with their skill */
  public static boolean AUTO_AIM = true;
  public static boolean AUTO_FOE = false;      // test hook: with no target picked the crews take the nearest enemy (the game leaves the choice to the captain)
  public static boolean live(Body b) { return b != null && !b.sunk && !b.debris && !b.dead && !b.captured; }
  /** the ship the gun crews work on: the one the captain picked; nobody if he has picked none */
  public static Body targetOf(World S, Body p) {
    if (p.squad != null && p.squad.target != null) { if (live(p.squad.target) && S.bodies.contains(p.squad.target)) return p.squad.target; p.squad.target = null; }
    return AUTO_FOE ? nearestFoe(S, p, p.x, p.y) : null;
  }
  public static boolean prevClick; static double noTargetT = -1e9;
  /** a click on a ship (not on a barrel) at the helm picks it as the target; the same ship again lets it go. Any ship but his own, friend or not */
  public static void pickTarget(World S, Body p, boolean down, double x, double y, boolean ui) {
    boolean edge = down && !prevClick; prevClick = down; if (!edge || ui || p.squad == null || p.squad.gunMode == 2 || Salvage.pick(S, x, y) != null) return;
    Body best = null; double bd = 1e18; for (Body b : S.bodies) { if (b == p || b.team == p.team && b.player || !live(b)) continue; double d = Math.hypot(b.x - x, b.y - y), r = (b.rad != 0 ? b.rad : 200) + 40; if (d < r && d < bd) { bd = d; best = b; } }
    if (best == null) return; if (p.squad.target == best) { p.squad.target = null; S.say("Target dropped: the guns stand easy"); return; }
    p.squad.target = best; S.say("Target chosen: the ship " + Math.round(Math.hypot(best.x - p.x, best.y - p.y)) + " off. The gun crews work on her alone");
  }
  /** battle order: the enemy's strongest gun (power x shot size) on the nearest enemy ship, or the ship itself if it has none left */
  /** where the crew of a gun lay it and fire: the battle order's mark, else the enemy the cursor is on (the cursor point itself when it is over that ship, so a gun or the waterline can be picked), else the nearest enemy; null when there is none. Never an empty sea */
  public static double[] crewTarget(World S, Body p, Input in, double[] gunPos, double[] battle) {
    if (battle != null) return battle;
    Body fc = targetOf(S, p); if (fc == null) return null;
    if (in != null && !in.noAim && Math.hypot(fc.x - in.aimX, fc.y - in.aimY) < (fc.rad != 0 ? fc.rad : 200) + 150) return new double[] { in.aimX, in.aimY };      // the mouse on the target: they aim where he points
    return new double[] { fc.x, fc.y };
  }
  public static double[] battleAim(World S, Body p) {
    Body fo = targetOf(S, p); if (fo == null) return null; Body.Gun best = null; double bs = -1;
    for (Body.Gun g : fo.cannons) if (g.alive) { Cannon ct = CANNONS[g.type]; double sc = ct.dmg * ct.cal; if (sc > bs) { bs = sc; best = g; } }
    if (best != null) { double[] q = fo.cannonPos(best); return new double[] { q[0], q[1] }; }
    return new double[] { fo.x, fo.y };
  }
  /** can this gun's shot reach the point at full power, at some elevation it can set */
  public static boolean inReach(World S, Body p, Body.Gun c, double tx, double ty) {
    Cannon ct = CANNONS[c.type]; int ai = Combat.pickAmmo(c, S.ammo, S.inv); Ammo am = Data.shotFor(ct, ai); double[] dg = Ballistics.dragFor(ct, am); double[] pv = p.cannonPos(c);
    double v = Math.min(Ballistics.VCAP, am.spd * ct.spd * VMUL * dg[1] * 1000); return Ballistics.dragSolve(dg[0], v, ct.eMin(), ct.eMax(), Math.abs(tx - pv[0]), pv[1] - ty) != null;
  }

  static final java.util.HashMap<Integer, Double> REACH = new java.util.HashMap<>();
  /** how far this gun throws its shot on the level at full power (cached per gun and shot) */
  public static double maxReach(World S, Body.Gun c) {
    Cannon ct = CANNONS[c.type]; int ai = Combat.pickAmmo(c, S.ammo, S.inv); Integer key = c.type * 1000 + ai; Double r = REACH.get(key); if (r != null) return r;
    Ammo am = Data.shotFor(ct, ai); double[] dg = Ballistics.dragFor(ct, am); double v = Math.min(Ballistics.VCAP, am.spd * ct.spd * VMUL * dg[1] * 1000), lo = 50, hi = 60000;
    for (int i = 0; i < 24; i++) { double m = (lo + hi) / 2; if (Ballistics.dragSolve(dg[0], v, ct.eMin(), ct.eMax(), m, 0) != null) lo = m; else hi = m; }
    REACH.put(key, lo); return lo;
  }
  /** the prep zone: a living enemy close enough that the crews must get the guns loaded and laid before it comes into reach (1.5 x the longest gun's reach and some more); further off the crews stand easy, the guns stay as they are */
  public static boolean prepZone(World S, Body p) {
    if (p.squad != null && p.squad.gunMode == 1) return false;      // hold: the captain keeps the guns idle whatever comes near
    if (p.squad != null && p.squad.gunMode == 2) return true;       // ready: the guns are got ready at once
    if (p.squad != null && (p.squad.battle || p.squad.checkAimT > 0)) return targetOf(S, p) != null;      // the captain's orders (battle stations, check aim) override the zone: the guns are got ready whatever the distance
    double far = 0; for (Body.Gun c : p.cannons) if (c.alive && S.gunOn(c)) far = Math.max(far, maxReach(S, c)); if (far <= 0) return false;
    Body fo = targetOf(S, p); return fo != null && Math.hypot(fo.x - p.x, fo.y - p.y) < far * 1.5 + 600;
  }
  static final double MAX_ERR = 7;       // degrees of miss for the clumsiest crew when aiming at the mouse
  /** the nearest living enemy of this ship, or null */
  public static Body nearestFoe(World S, Body p, double x, double y) { Body best = null; double bd = 1e18; for (Body b : S.bodies) { if (b.team == p.team || b.sunk || b.debris || b.dead || b.captured) continue; double d = Math.hypot(b.x - x, b.y - y); if (d < bd) { bd = d; best = b; } } return best; }
  public static void initEndless(Design mine, int[] inv, int invCap) {
    World.reset(); Combat.resetCaches(); World S = W(); S.vs = false;
    Body p = Body.make(mine, 0); p.placeBody(400, SEA - 16 - lowest(p)); p.player = true; S.player = p; S.bodies.add(p);
    S.inv = Arrays.copyOf(inv, Data.AMMO_ITEMS.length); S.invCap = invCap; p.battT = 0;
  }
  /** a harbour: just your ship floating on the real sea (no enemy, no captain on the wheel: he walks the quay) */
  public static void initPort(Design mine) {
    boolean keep = Squad.CAPTAIN; Squad.CAPTAIN = false;
    try {
      World.reset(); Combat.resetCaches(); World S = W(); S.vs = true; S.grace = true; S.camZ = 1; S.bergsInit = true;      // no icebergs in a port
      Body p = Body.make(mine, 0); p.placeBody(400, SEA - 16 - lowest(p)); p.player = true; S.player = p; S.bodies.add(p); p.battT = 0;
    } finally { Squad.CAPTAIN = keep; }
  }
  /** one frame of the harbour: waves and the ship's float, the ship held at `anchorX` (the world x of the middle of the hull) */
  public static void portStep(double dt, double anchorX) {
    World S = W(); Body p = S.player; if (p == null) return; dt = Math.min(dt, 0.05); S.t += dt; S.furlLvl = 2; S.furled = true; Input in = new Input(); update(dt, in);       // in port the sails are furled tight
    double c = Math.cos(p.ang), sn = Math.sin(p.ang); double[] m = p.worldOf(hullMid(p), 0); p.x += anchorX - m[0]; p.vx = 0;
  }
  /** design-space x of the middle of the hull */
  public static double hullMid(Body b) { double lo = 1e9, hi = -1e9; for (Blk bl : b.blocks) for (double[] pt : bl.pts) { lo = Math.min(lo, pt[0]); hi = Math.max(hi, pt[0]); } return (lo + hi) / 2; }
  /** {half length, draft below the sea, height above the sea} of the floating hull, in world px */
  public static double[] hullSize(Body b) {
    double lo = 1e9, hi = -1e9, dn = -1e9, up = 1e9;
    for (Blk bl : b.blocks) for (double[] pt : bl.pts) { double[] w = b.worldOf(pt[0], pt[1]); lo = Math.min(lo, w[0]); hi = Math.max(hi, w[0]); dn = Math.max(dn, w[1]); up = Math.min(up, w[1]); }
    return new double[] { (hi - lo) / 2, Math.max(0, dn - SEA), Math.max(0, SEA - up) };
  }
  public static void spawnEnemy(Design d) {
    World S = W(); Body p = S.player; if (Variants.ON) d = Variants.dress(d, new java.util.Random((long) (Rng.random() * 9.007199254740992E15)), -d.fwdSign()); Body e = Body.make(d, 1);
    double low = lowest(e);
    e.placeBody(S.vs ? p.x + (S.vsDist != 0 ? S.vsDist : 1600) : p.x + 1000 + 300 / Math.max(0.3, S.camZ) + Rng.random() * 250, SEA - 22 - low);
    e.ai.hold = Combat.aiHold(e);
    for (Body.Gun c : e.cannons) c.cd = 2 + Rng.random() * 3;
    S.bodies.add(e);
  }

  /** the wind: a breeze that drifts on slow cycles of its own, gusts, squalls that sweep in and die, lulls, and a turn from time to time (with the swell following late). A storm is gustier. */
  public static void wind(double dt) {
    World S = W(); Sails.Wind W = S.wind; S.windT += dt; double sev = S.weather.sev;
    if (!S.windInit) { S.windInit = true; for (int i = 0; i < S.wph.length; i++) S.wph[i] = Rng.random() * 6.28; S.windBase *= 0.8 + 0.4 * Rng.random(); if (Rng.random() < 0.5) W.dir = -W.dir; S.nextSquall = 20 + Rng.random() * 40; S.nextLull = 40 + Rng.random() * 80; S.windNext = 40 + Rng.random() * 80; }
    if (S.chartWind && S.windInit) W.speed = S.windSp;       // on the chart the wind has a compass direction: W.speed is rebuilt below from the part that blows along the heading
    double base = S.windBase * S.weather.windK() * (1 + 0.16 * Math.sin(S.t * 0.071 + S.wph[0]) + 0.11 * Math.sin(S.t * 0.137 + S.wph[1]) + 0.07 * Math.sin(S.t * 0.293 + S.wph[2]));     // slow cycles with periods of 20 s to 90 s
    // a squall: the wind rises fast, holds, then dies away slowly
    S.nextSquall -= dt; if (S.nextSquall <= 0 && S.squallLeft <= 0) { S.squallDur = 6 + Rng.random() * 10; S.squallLeft = S.squallDur; S.squallAmp = (0.35 + 0.5 * Rng.random()) * (1 + 0.25 * sev); S.nextSquall = (30 + Rng.random() * 70) / (1 + 0.3 * sev); if (S.squallAmp > 0.7) S.say("A squall is coming!"); }
    double sq = 0; if (S.squallLeft > 0) { S.squallLeft -= dt; double u = 1 - Math.max(0, S.squallLeft) / S.squallDur; sq = S.squallAmp * (u < 0.15 ? u / 0.15 : Math.pow(1 - (u - 0.15) / 0.85, 1.6)); }
    // a lull: the breeze nearly dies for a few seconds
    S.nextLull -= dt; if (S.nextLull <= 0 && S.lullLeft <= 0) { S.lullDur = 5 + Rng.random() * 9; S.lullLeft = S.lullDur; S.nextLull = (50 + Rng.random() * 110) * (1 + 0.2 * (5 - Math.min(5, sev))) / 1.5; }
    double lull = 0; if (S.lullLeft > 0) { S.lullLeft -= dt; double u = 1 - Math.max(0, S.lullLeft) / S.lullDur; lull = 0.65 * Math.sin(Math.PI * Math.min(1, Math.max(0, u))); }
    // gusts: short random pushes (in a storm they are bigger and quicker)
    S.gustT -= dt; if (S.gustT <= 0) { S.gustTo = Rng.random() < 0.2 + 0.05 * sev ? 0.9 + 0.1 * Rng.random() : Rng.random() * 0.8; S.gustT = (0.8 + Rng.random() * 3.5) / (1 + 0.15 * sev); }
    W.gust += (S.gustTo - W.gust) * Math.min(1, dt * (S.gustTo > W.gust ? 2.2 : 0.8));
    if (S.windFade) { W.speed -= dt * 0.3; if (W.speed <= 0.05) { if (S.chartWind) S.windAng += (Rng.random() < 0.5 ? -1 : 1) * (0.6 + Rng.random() * 2.5); else W.dir = -W.dir; S.windFade = false; S.windT = 0; S.windNext = 35 + Rng.random() * 90; S.say(S.chartWind ? "The wind has shifted to the " + compass(S.windAng) : "The wind has turned!"); } }
    else { if (S.windT > S.windNext) S.windFade = true; double tgt = Math.max(0.05, (base + sq * base + (0.2 + 0.08 * sev) * (W.gust - 0.5)) * (1 - lull)); W.speed += (tgt - W.speed) * Math.min(1, dt * (tgt > W.speed ? 0.9 : 0.5)); }
    if (S.chartWind) { S.windSp = W.speed; double a = Math.cos(S.windAng - S.heading); W.dir = a >= 0 ? 1 : -1; W.speed = S.windSp * Math.max(0.22, Math.abs(a)); }     // wind across the heading barely drives the ship; dead ahead it is a headwind (dir against the way the ship points)
  }
  /** the eight winds of the compass for an angle (0 east, pi/2 south: the chart has north up) */
  public static String compass(double a) { String[] n = { "east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east" }; int i = (int) Math.round((((a % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI)) / (Math.PI / 4)) % 8; return n[i]; }
  static void physicsStep(double dt) {
    World S = W();
    { double tg = S.furlLvl * 0.5, st = dt / FURL_SECONDS * S.furlRate; S.furlK = S.furlK < tg ? Math.min(tg, S.furlK + st) : Math.max(tg, S.furlK - st); }
    for (Combat.Ball b : S.balls) { b.vy += PXG * (b.splashed && b.tw >= 0 && b.y > S.surfaceY(b.x) + 8 ? 0.35 : 1) * dt; b.x += b.vx * dt; b.y += b.vy * dt; }
    for (Combat.Ball b : S.balls) if (b.rig != null && b.rig.drawer() == b) b.rig.step(dt);       // joined shots: keep the parts together
    for (Combat.Lost l : S.lost) { l.vy += PXG * dt; l.x += l.vx * dt; l.y += l.vy * dt; }
  }

  /** one frame. dt is already limited to 0.05 and S.t already advanced by the caller (main.js) */
  /** has the crew turned this barrel to where the mouse asked (guns without a crew follow the mouse at once) */
  public static boolean aimed(Body.Gun c) { return !c.svc || Double.isNaN(c.want) || c.phi == 0 && Math.abs(c.aim - c.want) <= AIM_TOL; }
  public static final double AIM_TOL = 0.8;
  static void shoot(Body p, Body.Gun c, double charge) {
    World S = W(); Cannon ct = CANNONS[c.type]; int ai = Combat.pickAmmo(c, S.ammo, S.inv); Ammo sh = Data.shotFor(ct, ai);
    Body fo = nearestFoe(S, p, p.x, p.y); double dist = fo == null ? 0 : Math.hypot(fo.x - p.x, fo.y - p.y);       // a smoothbore scatters more the farther the target: at long range many shots fall short or over (a good crew keeps it tighter)
    double spread = 2 + 1.1 * (dist / 1000) * (1.3 - 0.6 * c.aimSkill);
    if (fo != null && !Combat.bears(p, ct, c, fo.x - p.cannonPos(c)[0])) { c.cd = 0.25; if (S.noAmmoT == 0 || S.t - S.noAmmoT > 1.5) { S.noAmmoT = S.t; S.say("The " + ct.name + (Combat.tooClose(p, ct, c, fo.x - p.cannonPos(c)[0]) ? " cannot bear: the enemy is too close. Open the range, or use the short guns" : " cannot bear: the enemy is too far off the beam. Close in, or use the chase guns")); } return; }
    Combat.fire(p, c, ai, sh.spd * ct.spd * VMUL * Ballistics.dragFor(ct, sh)[1] * (300 + 700 * charge), c.aim + (Rng.random() - 0.5) * spread);
  }
  public static void update(double dt, Input in) {
    World S = W(); Body p = S.player;
    physicsStep(dt);
    if (S.msgT > 0) S.msgT -= dt;
    double simHalf = 1280 / S.camZ / 2 + 700; S.water.t = S.t; S.water.advance(dt, S.wind.dir, S.wind.speed);
    S.water.step(dt, (int) Math.floor((S.camX - simHalf) / COL_W), (int) Math.floor((S.camX + simHalf) / COL_W));
    wind(dt);
    Sails.Wind W = S.wind;

    // --- player input ---
    double thr = 0, dirIn = 0;
    if (!S.over) {
      dirIn = in.dirIn; thr = OARS_THRUST * dirIn;
      if (in.anchorEdge) AnchorPlay.press(S, p);
      Salvage.input(S, p, in.mouseDown, in.aimX, in.aimY, in.salvageEdge); pickTarget(S, p, in.mouseDown, in.aimX, in.aimY, in.uiHover);
      if (p.squad != null && p.squad.gunMode == 0 && p.squad.target == null && !AUTO_FOE && S.t - noTargetT > 40) { Body fo = nearestFoe(S, p, p.x, p.y); if (fo != null && Math.hypot(fo.x - p.x, fo.y - p.y) < 9000) { noTargetT = S.t; S.say("Ships are near and no target is chosen: at the helm, click the ship the guns must work on"); } }
      if (in.furlEdge) { S.furlLvl = (S.furlLvl + 1) % 3; S.furled = S.furlLvl > 0; S.say(S.furlLvl == 0 ? "Setting the sails" : S.furlLvl == 1 ? "Clewing up the sails (half furled)" : "Furling the sails (tight)"); }
      if (in.ammoKey >= 0 && S.ammo != in.ammoKey) { S.ammo = in.ammoKey; S.hbDirty = true; }
      boolean manual = p.squad != null && p.squad.gunMode != 0; boolean atWill = p.squad != null && !manual, check = p.squad != null && !manual && p.squad.checkAimT > 0; boolean prep = p.squad == null || check || prepZone(S, p);      // the captain is away from the helm: the crews fire at will, at the nearest enemy
      double[] bAim = p.squad != null && !manual && p.squad.battle ? battleAim(S, p) : null;      // battle order: everybody lays on the enemy's strongest gun
      for (Body.Gun c : p.cannons) {
        if (!c.alive) continue; if (in.noAim && !(AUTO_AIM || atWill || check)) continue; if (p.squad == null && p.idz != null && !p.idz.beds.isEmpty()) continue;      // the crew is not aboard yet: the guns keep the direction they were built in (they used to snap to the cursor or the enemy on the first frame)
        if (c.svc && !prep) { c.want = Double.NaN; continue; }      // no enemy near enough to need the guns: they are not laid, nobody turns a barrel
        double[] pv = p.cannonPos(c); double tx = in.aimX, ty = in.aimY; if ((AUTO_AIM || atWill || check) && c.svc) { double[] ct0 = crewTarget(S, p, in, pv, bAim); if (ct0 != null) { tx = ct0[0]; ty = ct0[1]; } }
        double a = Math.atan2(ty - pv[1], tx - pv[0]) / RAD;
        { Cannon ac = CANNONS[c.type]; double sgn = Math.cos(a * RAD) >= 0 ? 1 : -1, al = Math.max(Math.atan2(-Math.sin(a * RAD), Math.abs(Math.cos(a * RAD))), Math.atan(Math.tan(5 * RAD) / 2));     // the mouse marks the highest point of the arc: the barrel is raised so the ball peaks in the direction of the mouse
          int ai0 = Combat.pickAmmo(c, S.ammo, S.inv); Ammo am0 = Data.shotFor(ac, ai0); double[] dg0 = Ballistics.dragFor(ac, am0);
          double th = Ballistics.apexElev(al, dg0[0], am0.spd * ac.spd * VMUL * dg0[1] * 1000); a = Math.atan2(-Math.sin(th), sgn * Math.cos(th)) / RAD; }
        if (fwdOnly(CANNONS[c.type], c.band != Design.NOBAND) && (Math.cos(a * RAD) >= 0) != (c.face > 0)) a = c.face > 0 ? -89 : -91;
        double shipDeg = c.base, goal = clampAimRel(a, CANNONS[c.type], shipDeg);
        if (c.svc) { if (Math.abs(goal - c.errFor) > 2.0) { c.errFor = goal; c.err = (Rng.random() + Rng.random() + Rng.random() - 1.5) * 2 * MAX_ERR * (1 - c.aimSkill) * (AUTO_AIM ? 0.4 : 1); }      // the crew works the angle out: the worse they are, the further off it is (re-worked when the target moves)
          goal = clampAimRel(goal + c.err, CANNONS[c.type], shipDeg); }
        if (c.svc) c.want = goal; else { c.aim = goal; c.want = goal; }     // with a crew the barrel is turned by hand towards the mouse (GunService aim jobs)
      }
      boolean down = (p.squad == null || p.squad.gunMode == 2) && in.mouseDown && !(in.uiHover && !S.charging);      // with a crew aboard nobody pulls the trigger: the crews fire at will and the aim lines show where; only a ship without quarters is still fired by hand
      ArrayList<Body.Gun> armed = new ArrayList<>(); for (Body.Gun c : p.cannons) if (c.alive && S.gunOn(c)) armed.add(c);
      if (down && !armed.isEmpty()) {
        S.charging = true; ArrayList<Body.Gun> rdy = new ArrayList<>(); for (Body.Gun c : armed) if (c.cd <= 0 && (!c.svc || c.loaded)) rdy.add(c);
        S.chargeT = Combat.chargeTime(!rdy.isEmpty() ? rdy : armed); S.waitReload = rdy.isEmpty();
        if (rdy.isEmpty()) S.charge = 0;      // the bar does not run while every gun is still reloading: it starts when a gun is ready, so any strength can be picked (it used to be full by the time the gun was ready)
        else S.charge = Math.min(1, S.charge + dt * S.catchUp / S.chargeT);
      } else if (down) {
        S.charging = false; S.charge = 0; S.waitReload = false;
        boolean any = false; for (Body.Gun c : p.cannons) if (c.alive) any = true;
        if (S.offT == 0 || S.t - S.offT > 2) { S.offT = S.t; S.say(any ? "All guns are switched OFF (panel on the right)" : "No guns left"); }
      } else if (S.charging && S.charge < in.fireMin) {
        S.charging = false; S.charge = 0;                      // released before the power reached the minimum: an accidental click fires nothing and costs nothing
      } else if (S.charging) {
        S.charging = false; Ammo am = AMMO_ITEMS[S.ammo];
        Combat.fireLevel = 0.3 + 0.7 * S.charge;
        for (Body.Gun c : new ArrayList<>(p.cannons)) if (c.alive && c.cd <= 0 && (!c.svc || c.loaded) && S.gunOn(c)) { if (aimed(c)) shoot(p, c, S.charge); else { c.queued = S.charge; c.queuedT = S.t; } }     // a gun not yet turned to the mouse fires as soon as its crew has aimed it
        Combat.fireLevel = 1; S.charge = 0;
      }
      if (atWill) { double[] tg = bAim != null ? bAim : null; if (tg == null) { Body fo = targetOf(S, p); if (fo != null && Math.hypot(fo.x - p.x, fo.y - p.y) < 3000) tg = new double[] { fo.x, fo.y }; }       // loaded, cooled and aimed guns shoot on their own, each after a short reaction (quicker with a skilled crew), once the target is in their reach
        for (Body.Gun c : new ArrayList<>(p.cannons)) { if (!(c.alive && c.svc && c.loaded && c.cd <= 0 && S.gunOn(c) && aimed(c) && Rng.random() < dt * (0.6 + 1.4 * c.aimSkill))) continue; double[] gt = crewTarget(S, p, in, p.cannonPos(c), bAim); if (gt != null && inReach(S, p, c, gt[0], gt[1])) { Combat.fireLevel = 1; shoot(p, c, 1.0); } } }       // the crew fire at full power, which is the power the aim line shows when no power is being charged (they used to fire at 0.7 and fall short of the line)
      for (Body.Gun c : new ArrayList<>(p.cannons)) if (c.queued >= 0) {       // volleys waiting for their guns to be aimed
        if (!c.alive || S.t - c.queuedT > 12) { c.queued = -1; continue; } if (c.cd <= 0 && aimed(c) && S.gunOn(c)) { Combat.fireLevel = 0.3 + 0.7 * c.queued; shoot(p, c, c.queued); Combat.fireLevel = 1; c.queued = -1; }
      }
    }

    // --- batteries ---
    p.battT += dt; if (p.battT >= Combat.LEAK_EVERY) { p.battT -= Combat.LEAK_EVERY; Combat.leakTick(p); }
    Combat.updateLost(dt);

    // --- spawn enemies ---
    S.spawnT -= dt; int alive = 0; for (Body b : S.bodies) if (b.team == 1 && !b.sunk && !b.debris && !b.captured) alive++;
    if (!PEACE && !S.vs && !S.over && S.spawnT <= 0 && alive < Math.min(4, 1 + S.wave)) { spawnEnemy(enemyForWave(S.wave)); S.spawnT = Math.max(5, 12 - S.wave); }
    if (S.vs && !S.over && S.vsFoes != null) { boolean all = true; for (Body f : S.vsFoes) if (!(f.sunk || f.dead || f.captured)) all = false; if (all) Combat.endRun("won"); }
    else if (S.vs && !S.over && S.vsEnemy != null && (S.vsEnemy.sunk || S.vsEnemy.dead || S.vsEnemy.captured)) Combat.endRun("won");

    // --- completely underwater before any enemy is near = not seaworthy ---
    if (S.grace && !S.over) {
      boolean enemyShot = false; for (Combat.Ball q : S.balls) if (q.team == 1) enemyShot = true;
      boolean near = false; for (Body b : S.bodies) if (b.team == 1 && !b.debris && !b.sunk && Math.abs(b.x - p.x) < 1500) near = true;
      if (S.vs || enemyShot || near) S.grace = false;
      else if (!p.fixed && S.t > 1.0 && Combat.fullyUnder(p)) { S.underT += dt; if (S.underT > 1.2) Combat.endRun("nofloat"); }
      else S.underT = 0;
    }

    // --- bodies ---
    S.aiBudget = 1; grappleTick(S, dt); if (!S.factionsGiven) { S.factionsGiven = true; Factions.assign(S); } Factions.watch(S, p, dt);
    for (int bi = 0; bi < S.bodies.size(); bi++) {
      Body b = S.bodies.get(bi); b.age += dt; double th = b == p ? thr : 0;
      Body tg = (!b.player || b.fixed) && !b.debris && !b.sunk && !b.captured && !S.over && (b.team == 1 || b.ally || b.fixed) && !Factions.standsDown(S, b, p) ? (S.vsFoes != null ? Combat.aiTarget(b) : p) : null;     // a fort's garrison lays and fires the guns by itself
      if (tg != null) {
        double dx = tg.x - b.x; int ng = 0; for (Body.Gun c : b.cannons) if (c.alive) ng++;
        double band = ng > 2 ? Math.max(90, 0.04 * b.ai.hold) : 0, want = Math.abs(dx) - b.ai.hold; want = Math.abs(want) < band ? 0 : want - Math.signum(want) * band;
        if (b.ai.board > 0 && tg.squad != null) { double gp = Raid.gap(b, tg); want = gp > Raid.ALONG * 0.6 ? gp - Raid.ALONG * 0.3 : 0; }       // a ship that means to board closes until the rails touch
        th = clamp(want * 1.2, -Combat.THRUST, Combat.THRUST) * Math.signum(dx);
        if (S.vsFoes != null) th = Combat.aiSpace(b, th);
        if (Math.abs(dx) < 500 && b.hullFrac() < Raid.MAXHP) th = 0;                                  // a crippled ship stops running: it lets the enemy come alongside (and the boarders)
        Body.Ai A = b.ai; A.t = A.t - dt; if (A.t <= 0) { A.t = 0.5; Combat.aiBoard(b, tg); Combat.aiThink(b, tg); } if (A.board > 0) Combat.aiBoardAct(S, b, tg, dt);
        A.gap = A.gap - dt;
        b.fightT = 3;
        for (Body.Gun c : b.cannons) if (c.alive) c.cd -= dt * S.catchUp;
        double dist = Math.abs(dx);
        List<Body.AiGun> list;
        if (A.guns != null && A.n > 2) list = new ArrayList<>(A.guns); else { list = new ArrayList<>(); for (Body.Gun c : b.cannons) if (c.alive) { Body.AiGun g = new Body.AiGun(); g.c = c; g.r = Combat.aiReach(b, c) * 0.92; list.add(g); } }
        for (Body.AiGun gi : list) {
          Body.Gun c = gi.c;
          if (!c.alive || c.cd > 0 || A.gap > 0 || A.ruse) continue;       // a ship under false colours holds her fire
          if (!Combat.bears(b, CANNONS[c.type], c, tg.x - b.cannonPos(c)[0])) continue;                        // outside the gun's arc
          if (Math.abs(tg.x - b.cannonPos(c)[0]) > gi.r) continue;                    // the range is the gun's own distance to the target, not the distance between the two ship centres (a long ship holds off by its length, and its bow guns are much nearer)
          if (Double.isNaN(A.sigma)) A.sigma = 5;
          Combat.Sol sol = Combat.aiAim(b, c, tg, A.sigma);
          if (sol == null || sol.wait) continue;
          c.aim = sol.aim; Combat.fire(b, c, Combat.aiAmmo(CANNONS[c.type]), sol.v, sol.aim);
          { double rl = CANNONS[c.type].reload, f = 1 / (1 + (rl / 4) * (rl / 4)); c.cd = (1.2 + ((4.5 + Rng.random() * 2.5) - 1.2) * f) * rl; if (b.fixed) c.cd /= garrisonK(b); }   // light guns keep the AI's pause; the heavy historic guns fire at about their real loading pace
          A.sigma = Math.max(1.0, A.sigma * 0.85);
          if (A.n > 2) A.gap = 0.3 + Rng.random() * 0.3;
        }
      }
      if (b.player && !b.fixed) for (Body.Gun c : b.cannons) c.cd -= dt * S.catchUp;
      Combat.runOut(b, dt);
      if (!b.debris && !b.sunk) Inside.updateInside(b, dt);
      if (!b.debris && !b.sunk) { if (b.linkCheck) { b.linkCheck = false; Break.integrity(b); } Break.hangStep(b, dt); }
      if (!b.debris && !b.sunk) Flags.update(S, b, dt);
      if (!b.debris && !b.sunk) Rig.rigStep(b, dt, W, S.furlK > 0.5, (bb, kk) -> Combat.hitMast(bb, kk, 1e9), (bb, rp, pt) -> { S.fx(pt[0], pt[1], 0.3, 0.2, "230;210;160"); if (bb.player) S.say("A stay snapped!"); });
      if (!b.debris && !b.sunk && !b.rigDirty) for (Mast k : new ArrayList<>(b.masts)) {
        if (k.alive && Sails.isRopeSail(k) && k.sails != null) { boolean lost = false; for (Mast.SailRt sl : k.sails) if (sl.att != null) for (boolean v : sl.att) if (!v) lost = true; if (lost) { Combat.mastBreak(b, k); if (b.player) S.say("A sail lost its rope and fell!"); } }
      }
      if (!b.fixed) b.stepBodySub(dt, S::surfaceYFast, b.sunk ? 0 : th, b == p && !b.sunk && !S.over ? jobSail(Rig.sailForces(b, dirIn, W, S.furlK >= 0.999)) : null);
      if (b == p) AnchorPlay.step(S, p, dt);
      if (b.debris) { b.life -= dt; if (b.life <= 0) b.dead = true; }
      else if (b.fixed) { b.under = 0; }
      else if (!b.sunk && !S.grace && Combat.fullyUnder(b)) { b.under += dt; if (b.under > 2) Combat.sinkBody(b); }
      else if (!Combat.fullyUnder(b)) b.under = 0;
      if (b.sunk) { b.sinkT += dt; if (b.sinkT > 6 && b != p) b.dead = true; }
    }
    Flotsam.step(S, dt); Salvage.step(S, dt);
    if (p != null && p.fixed && !S.over && !p.dead) { double st = fortStrength(p); boolean guns = false; for (Body.Gun c : p.cannons) if (c.alive) guns = true; if (st < 0.12 || (!guns && S.t > 5)) Combat.endRun("fort"); }
    for (Body b : S.bodies) crewTick(b, dt);
    swimTick(dt);
    S.bodies.removeIf(b -> b.dead);
    for (int bi = 0; bi < S.bodies.size(); bi++) { Combat.updateFires(S.bodies.get(bi), dt); Lightning.update(S.bodies.get(bi), dt, S.weather.rnd); }

    // --- projectiles ---
    ArrayList<Combat.Ball> born = new ArrayList<>();
    for (Combat.Ball ball : S.balls) {
      ball.age += dt;
      if (ball.ammo.fuse > 0 && !ball.hit && !ball.splashed && ball.age >= ball.ammo.fuse) {          // airburst: a shrapnel or segment shell opens over the target, a light ball flares
        if (ball.ammo.pellets > 0) Combat.scatter(born, ball.x, ball.y, ball.vx, ball.vy, ball.ammo, ball.team, ball.dmul, ball.r, ball.k, Math.min(ball.ammo.pellets, Math.max(0, Combat.MAX_BALLS - S.balls.size() - born.size())));
        if (ball.ammo.blast != null) Combat.explode(ball.x, ball.y, ball.ammo); ball.dead = true; continue;
      } double bx = ball.x, by = ball.y, speedNow = Jx.hypot(ball.vx, ball.vy);
      if (!ball.hit) {
        double x0 = Double.isNaN(ball.px) ? bx : ball.px, y0 = Double.isNaN(ball.py) ? by : ball.py;
        int ns = (int) Math.max(1, Math.min(14, Math.ceil(Jx.hypot(bx - x0, by - y0) / Math.max(6, ball.r))));
        done:
        for (int q = 1; q <= ns; q++) {
          ball.sx = x0 + (bx - x0) * q / ns; ball.sy = y0 + (by - y0) * q / ns;
          for (int bi = 0; bi < S.bodies.size(); bi++) { Body b = S.bodies.get(bi); if (b.team == ball.team || b.debris || b.sunk) continue; if (Combat.ballHitsBody(ball, b)) break done; }
        }
        ball.sx = ball.sy = Double.NaN;
      }
      if (ball.ammo.fire != null && ball.tw <= 0 && S.flames.size() < 80) {                       // a carcass burns in flight, and goes on burning where it lies (dying down) until the sea has it
        double fz = ball.hit ? 0.5 * Math.max(0, 1 - ball.hitT / 9) : 0.55; if (fz > 0.08) S.flames.add(new double[] { bx, by, fz, dt });
      }
      ball.px = bx; ball.py = by;
      if (!ball.hit && ball.k > 0 && speedNow > 1) { double f = 1 / (1 + ball.k * speedNow * dt); ball.vx *= f; ball.vy *= f; }
      double wy = S.surfaceY(bx);
      boolean under = ball.splashed && by > wy + 8;
      if (under) {   // in water: far more drag than air (quadratic + viscous), gravity mostly cancelled by buoyancy; gone after WATER_LIFE s
        ball.tw += dt; double f = 1 / (1 + (Math.max(ball.k, 0.002) * WATER_DRAG * speedNow + WATER_VISC) * dt); ball.vx *= f; ball.vy *= f;
      }
      ball.last = Math.max(speedNow, 0);
      boolean return_skip = false;
      if (by > wy + 8 && !ball.splashed) {
        boolean solid = ball.ammo.blast == null, wild = ball.obj.startsWith("BallChain") || ball.obj.startsWith("BallBar");
        double inc = Math.toDegrees(Math.atan2(Math.abs(ball.vy), Math.max(1e-6, Math.abs(ball.vx)))), crit = clamp(5 + 9 * (speedNow / 1000), 5, 19) * (wild ? 0.6 : 1) * (ball.r > 16 ? 0.8 : 1);
        if (solid && ball.skips < 4 && ball.vy > 0 && speedNow > 650 && inc < crit) {   // a fast ball at a grazing angle skips off the surface (critical angle grows with speed)
          ball.skips++; S.seaHits.add(new double[] { bx, wy, ball.vx, ball.vy, ball.r, wild ? 1 : 0, 0 }); S.splash(bx, clamp(speedNow / 60 * 0.3, 1.5, 6), 2);
          ball.vy = -(Math.abs(ball.vy) * 0.55 + speedNow * 0.03); ball.vx *= 0.9; ball.y = wy + 7; ball.py = ball.y; return_skip = true;
        }
        if (!return_skip) {
        ball.splashed = true; boolean bomb = ball.ammo.blast != null && !ball.hit, chain = ball.obj.startsWith("BallChain") || ball.obj.startsWith("BallBar"); double sz = ball.r / 11;
        S.splash(bx, clamp((speedNow / 60) * 0.45 * Math.pow(sz, 1.3) * (bomb ? 1.6 : 1), 1.5, 10), clamp(1.5 + sz * 0.8, 2, 6));
        if (S.seaHits.size() < 64) S.seaHits.add(new double[] { bx, wy, ball.vx, ball.vy, ball.r, bomb ? 2 : chain ? 1 : 0, bomb ? ball.ammo.blast[0] : 0 });
        if (ball.ammo.blast != null && !ball.hit) { Combat.explode(bx, wy, ball.ammo); ball.dead = true; }
        }
      }
      if (ball.hit) ball.hitT += dt;       // a ball that has struck something is not removed for that: it drops off the hull, falls into the sea and is gone WATER_LIFE seconds after it went under (a knockout-style countdown)
      if (ball.tw > WATER_LIFE || (!ball.hit && ((!ball.splashed && ball.age > (S.vs ? 22 : 9)) || (ball.splashed && ball.tw == 0 && ball.age > (S.vs ? 22 : 9)))) || ball.hitT > 40 || (S.balls.size() > 700 && ball.hit && ball.hitT > 6) || Math.abs(bx - p.x) > 3000 + 1500 / S.camZ + (S.vs ? 1.6 * (S.vsSpan != 0 ? S.vsSpan : S.vsDist) : 0) + 4000) ball.dead = true;
    }
    Combat.linkedHits();
    crewBalls(dt);
    S.balls.addAll(born);
    S.balls.removeIf(b -> b.dead);

    S.sea.step(S, dt, in);
    // --- effects ---
    for (World.Fx e : S.fxList) e.t += dt;
    S.fxList.removeIf(e -> e.t >= e.life);
    Break.updateSplinters(dt); Combat.updateRopes(dt); Combat.updateDangles(dt); Combat.updateMines(dt); Combat.updateBergs(dt); Waves.update(W(), dt);
    S.camX = p.x + 120;
    if (S.over) S.overT += dt;
  }
  static final double WATER_DRAG = 60, WATER_VISC = 1.2, WATER_LIFE = 10;
  static final double RAD = Math.PI / 180, OARS_THRUST = Sails.OARS;

  /** the sailors in the water: float or (the doomed) go under; a victory saves them all */
  public static void swimTick(double dt) {
    World S = W(); if (S.over && "won".equals(S.result)) S.saved = true;
    for (java.util.Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew c = it.next(); if (!c.swim(S, dt)) it.remove(); }
    if (S.over && !S.crewDone && S.overT > 8) settleCrew();
  }
  /** cannonballs and the crew. A ball that hits the hull kills whoever stands where it lands; one flying over the deck kills those it touches; the skilled see a ball coming and step aside;
   *  a sailor floating in the water is killed by a ball that hits him with a 40% chance (rolled once per ball). */
  public static void crewBalls(double dt) {
    World S = W(); if (S.balls.isEmpty()) return;
    for (Combat.Ball ball : S.balls) {
      if (ball.dead) continue; boolean impact = ball.hit && !ball.crewDone; if (ball.hit) ball.crewDone = true; double rk = 6 + ball.r * 0.6, k = Crew.K();
      for (Body b : S.bodies) {
        if (b.squad == null || b.debris || b.team == ball.team) continue; if (Math.abs(ball.x - b.x) > 1600) continue;
        double[] l = b.localOf(ball.x, ball.y);
        java.util.ArrayList<Crew> here = new java.util.ArrayList<>(b.squad.crew); here.addAll(b.squad.guests); if (b.squad.captain != null) here.add(b.squad.captain);
        if (impact || !ball.hit) for (Crew c : here) {
          if (c.team() == ball.team) continue;                                  // no friendly fire on boarders
          if (c.dead() || c.mode == Crew.M_SLEEP && !impact || c.mode == Crew.M_WATER) continue; if (!impact && !(c.onTop || c.climbing || c.jumping)) continue;
          double[] bx = c.hitBox(); double dx = Math.abs(c.x - l[0]), dy = Math.abs(c.y - bx[2] - l[1]), grow = impact ? ball.r * 0.9 : rk - 7;   // a rectangle round the body, grown by the ball
          double ca = Math.cos(b.ang), sa = Math.sin(b.ang), lvx = ball.vx * ca + ball.vy * sa, lvy = -ball.vx * sa + ball.vy * ca, lsp = Math.hypot(lvx, lvy), kk = lsp > 1 ? Math.min(520, 0.3 * lsp) / lsp : 0;
          if (dx < bx[0] + grow && dy < bx[1] + grow * 0.6) { c.kickVx = lvx * kk; c.kickVy = lvy * kk - 110; c.ballKill(); }
          else if (impact && dx < bx[0] + grow + 30 && dy < bx[1] + grow * 0.6 + 30) c.knock(lvx * kk * 0.5, lvy * kk * 0.5 - 140);      // the blast of a near miss knocks him down
        }
        if (!ball.hit && !ball.splashed) b.squad.scanBall(b, ball);
      }
      if (!ball.hit || impact) for (Crew c : new java.util.ArrayList<>(S.flyers)) {      // boarders in the air or on the enemy hull
        if (c.dead() || c.team() == ball.team) continue; double dx = Math.abs(c.wx - ball.x), dy = Math.abs(c.wy - 0.5 * Nav.CREW_PX - ball.y), R = impact ? 7 + ball.r * 0.9 : rk;
        if (dx < R && dy < 0.5 * Nav.CREW_PX + R * 0.6) c.ballKill();
      }
      for (Crew c : S.swimmers) {
        if (c.dead() || ball.seen.contains(c)) continue; double dx = Math.abs(c.wx - ball.x), dy = Math.abs(c.wy - ball.y + 8);
        if (dx < 8 + ball.r && dy < 12 + ball.r) { ball.seen.add(c); if (c.sq.rnd.nextDouble() < 0.40) c.ballKill(); }
      }
    }
  }
  /** the end of the fight (or leaving it): the dead leave the roster, the living (including the rescued) gain experience; the doomed who had not gone under are saved */
  /** the player sends everyone who can fight over to the enemy ship that is weak and alongside; returns how many went */
  /** boarding hooks haul the two hulls together (they close at up to about 5 m/s) and hold them there for a while so the boarders can cross */
  static void grappleTick(World S, double dt) {
    Body a = S.grapA, b = S.grapB; if (a == null) return;
    S.grapFade = Math.max(0, S.grapFade - dt);
    if (b == null || a.sunk || b.sunk || a.dead || b.dead || S.over || (S.grapT -= dt) <= 0) { S.grapA = S.grapB = null; return; }
    double gap = Raid.gap(a, b);
    if (gap > Raid.GRAPPLE * 1.15) { S.grapA = S.grapB = null; S.grapFade = 1.5; S.say("The grappling hooks snap: the ships drift apart"); return; }     // drifted too far: the lines part
    Body foe = b; int hands = 0;       // the hooks are held by the ship that threw them (a); the boarded one (b) hacks at them
     if (foe.squad != null && !foe.captured) for (Crew c : foe.squad.crew) if (!c.dead() && !c.inWater) hands++;
    if (hands > 0) { S.grapCut -= dt * Math.min(1, hands / 6.0); if (S.grapCut <= 0) { S.grapA = S.grapB = null; S.grapFade = 1.5; if (a.player) S.say("The enemy cut the grappling hooks!"); return; } }       // the other crew hack at the lines: fewer hands, slower
    double dir = Math.signum(b.x - a.x == 0 ? 1 : b.x - a.x), rel = (b.vx - a.vx) * dir;      // rel < 0: closing
    if (gap > Raid.ALONG * 0.55) { double vc = clamp(gap * 0.4, 40, 140), d = vc + rel; if (d > 0) { double ma = a.M, mb = b.M, k = clamp(3 * dt, 0, 1) * d / (ma + mb); a.vx += dir * k * mb; b.vx -= dir * k * ma; } }
    else if (rel < 0) { double k = clamp(4 * dt, 0, 1) * -rel / 2; a.vx -= dir * k; b.vx += dir * k; }       // touching: take the closing speed out so they lie together
  }
  public static int raid() {
    World S = W(); Body p = S.player; if (p == null || p.squad == null || S.over) return 0; Body t = Raid.target(S, p); if (t == null) return 0;
    int n = p.squad.raid(t);
    if (Raid.gap(p, t) > Raid.ALONG * 0.9 && S.grapA == null) { S.grapA = p; S.grapB = t; S.grapT = 50; S.grapCut = 20 + Rng.random() * 20; S.grapFade = 0; S.say("GRAPPLING HOOKS AWAY: hauling the ships together"); }
    if (n > 0) S.say("BOARDERS AWAY!  " + n + " sailors go over" + (p.squad.noBill > 0 ? "   (" + p.squad.noBill + " stay: no boarding bill to climb)" : ""));
    else if (p.squad.lastRaidClimb == 1 && p.squad.noBill > 0) S.say("The enemy deck is too high: nobody has a boarding bill (equip them in the CREW screen)");
    return n;
  }
  /** the boarders fall back to the ship (the captain jumps back himself, with E at the rail) */
  public static int retreat() {
    World S = W(); Body p = S.player; if (p == null || p.squad == null || S.over) return 0; int n = p.squad.retreat(); p.squad.boardFailed = true;
    S.say(n > 0 ? "RETREAT!  " + n + " boarders fall back to the ship" : "Nobody is on the enemy deck"); return n;
  }
  /** a ship whose crew was beaten and boarded is a prize: it waits in the port to be kept, stripped or sold (SHOP > PRIZES) */
  static void takePrizes(World S) {
    ArrayList<Body> foes = new ArrayList<>(); if (S.vsFoes != null) foes.addAll(S.vsFoes); if (S.vsEnemy != null && !foes.contains(S.vsEnemy)) foes.add(S.vsEnemy);
    for (Body f : foes) { if (f == null || !f.captured || f.sunk || f.design == null || f.design.raw == null || f.team == (S.player == null ? -1 : S.player.team)) continue;
      try { for (Loot.Drop dr : Loot.take(f.design, f.label == null ? null : String.valueOf(f.label))) S.say("LOOT: " + dr.n + " x " + Smiths.BELLS[Integer.parseInt(dr.id)][0]);
        Roster.Prize z = new Roster.Prize(); z.name = f.label != null ? String.valueOf(f.label) : "Captured ship"; z.json = f.design.raw.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json); z.cost = cp.yard.Analysis.stats(f.design).cost; z.hull = Combat.hullFrac(f); z.id = System.nanoTime();
        int n = 0; for (Body.Gun c : f.cannons) if (c.alive) n++; z.gunTypes = new int[n]; n = 0; for (Body.Gun c : f.cannons) if (c.alive) z.gunTypes[n++] = c.type;
        Roster.R.prizes.add(z); Roster.R.dirty = true; S.say("PRIZE: '" + z.name + "' is yours. See it in the SHOP (PRIZES)."); } catch (RuntimeException ex) { /* a prize that cannot be priced is lost */ } }
  }
  public static void settleCrew() {
    World S = W(); if (S.crewDone) return; S.crewDone = true; S.saved = true; if ("won".equals(S.result)) takePrizes(S);
    Body p = S.player; if (p == null || p.squad == null) return;
    ArrayList<Roster.Sailor> live = new ArrayList<>(), dead = new ArrayList<>();
    for (Crew c : p.squad.everyone()) { if (c.sailor == null || c.sailor.id < 0) continue; if (c.dead()) dead.add(c.sailor); else live.add(c.sailor); }
    Roster.R.settle(live, dead, "won".equals(S.result));
  }
  /** the crew of a ship: made on first sight, sounding the alarm when an enemy ship is near, then walking, standing and fighting; shots show as puffs */
  /** how long the crew takes to furl or set all the sails */
  static final double FURL_SECONDS = 6;
  static List<double[]> jobSail(List<double[]> f) { double k = Jobs.sail(W().jobQ) * (1 - W().furlK); if (k != 1) for (double[] v : f) v[0] *= k; return f; }
  /** the jobs of the player's ship: who is at hand and able (alive, not in the water) decides the quality of every job; the surgeon heals the wounded */
  static void jobsTick(Body b, double dt) {
    World S = W(); S.jobT -= dt;
    if (S.jobT <= 0) { S.jobT = 0.4; ArrayList<Roster.Sailor> pr = new ArrayList<>(); for (Crew c : b.squad.everyone()) if (!c.dead() && !c.inWater && c.sailor != null && c.sailor.id >= 0) pr.add(c.sailor); S.jobQ = Jobs.quality(pr); }
    double h = b.squad.surgery.on() ? 0 : Jobs.heal(S.jobQ); if (h > 0) for (Crew c : b.squad.crew) if (!c.dead() && !c.inWater && c.hp < c.maxHp) c.hp = Math.min(c.maxHp, c.hp + h * dt);
  }
  /** a garrison works the guns: four hands to a gun for the full rate, fewer slow the loading down (never below a sixth) */
  /** how much of a fort's walls and towers still stands (the island's rock does not count) */
  public static double fortStrength(Body b) { double hp = 0, mx = 0; for (Blk bl : b.blocks) { if ("bedrock".equals(bl.mat) || "turf".equals(bl.mat) || "void".equals(bl.mat)) continue; mx += bl.maxHp; if (bl.alive) hp += Math.max(0, bl.hp); } return mx <= 0 ? 1 : Math.min(1, hp / mx); }
  public static double garrisonKFor(int garrison, int guns) { return Math.max(1.0 / 6, Math.min(1, garrison / (4.0 * Math.max(1, guns)))); }
  public static double garrisonK(Body b) { int ng = 0; for (Body.Gun c : b.cannons) if (c.alive) ng++; int g = b.design != null ? b.design.garrison : 0; return Math.max(1.0 / 6, Math.min(1, g / (4.0 * Math.max(1, ng)))); }
  static void crewTick(Body b, double dt) {
    World S = W();
    if (b.squad != null && b.sunk && !b.debris) { b.squad.abandon(S, dt, b); if (b.player) S.crewFrac = b.squad.hpFrac(); return; }
    if (b.debris || b.sunk || b.dead) return;
    if (b.squad == null) { if (b.idz == null || b.idz.beds.isEmpty()) return; b.squad = Squad.forBody(b); if (b.squad == null) return; }
    if (b.fixed) b.squad.showInside = true;      // a fort is always seen from inside: its rooms, stairs and garrison
    boolean foe = false; for (Body o : S.bodies) if (o != b && !o.debris && !o.sunk && o.team != b.team && Math.hypot(o.x - b.x, o.y - b.y) < 3600) { foe = true; break; }      // the crews wake when an enemy is within gun range (it used to be 1800 sideways: the guns reached further than the crew woke)
    b.squad.alarm(foe || b.squad.held); b.squad.update(dt);
    if (b.player) { jobsTick(b, dt); S.crewFrac = b.squad.hpFrac(); if (!S.over && S.crewFrac <= 0 && b.squad.everyone().size() > 0) { S.say("Your crew is dead!"); Combat.endRun("crew"); } }   // no crew left: the battle is lost at once
    if (!b.captured && !b.squad.guests.isEmpty() && b.squad.living() == 0) { for (Crew c : b.squad.guests) if (!c.dead() && !c.inWater) { b.captured = true; S.say(b.team == 1 ? "SHIP CAPTURED!" : "Our ship was taken!"); break; } }
    if (b.player && b.squad.captain != null && b.squad.captain.dead() && !S.over) { S.say("The captain is dead!"); Combat.endRun("captain"); }
    for (double[] e : b.squad.events) if (e[0] == 1) { double[] w = b.worldOf(e[1], e[2]); S.fx(w[0], w[1], 0.1, 0.35, "255;225;150"); }
  }
}
