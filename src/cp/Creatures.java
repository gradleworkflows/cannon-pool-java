package cp;

import java.util.*;
import static cp.Data.*;
import static cp.Geo.clamp;

/** The living sea: fish that school and bolt from ships, sharks that hunt swimmers and low ships, whales that rise to blow and breach, and in Leviathan's Rest the Leviathan and the Colossus.
 *  Logic only (the picture is cp.draw.CreatureDraw). Every animal is a cp.Beast skeleton (a spine that follows the head) plus a small state machine. World units are px, y down; 1 m = M px.
 *  Own random numbers (RNG), so the battle's own stream (and its replay digest) is never disturbed by what swims by. */
public final class Creatures {
  public static boolean ON = !Boolean.getBoolean("cp.nocreatures");
  public static final double M = 24.6, G = Data.PXG;
  public static final int FISH = 0, SHARK = 1, WHALE = 2, LEVI = 3, COLOSSUS = 4;
  /** true: the Leviathan and the Colossus swim in any sea (tests), not only over the pit */
  public static boolean EVERYWHERE;

  /** one species: data only. len px; cruise px/s; depth band px under the surface; floor = chart depth range (m) it lives over; cold: -1 warm water only, 1 cold only; surf = how often it cruises right under the surface */
  public static final class Sp {
    public String id, art; public int cls; public double len, cruise, d0, d1, floorMin, floorMax, surf, girth, bite, sense, school; public int cold; public int[] rgb; public boolean leap, pit; public double hp = 1;
    Sp(String id, int cls, double len, double cruise, double d0, double d1, double fmin, double fmax, int cold, double surf, double girth, int[] rgb) { this.id = id; art = id; this.cls = cls; this.len = len; this.cruise = cruise; this.d0 = d0; this.d1 = d1; floorMin = fmin; floorMax = fmax; this.cold = cold; this.surf = surf; this.girth = girth; this.rgb = rgb; }
    Sp bite(double b, double sense) { this.bite = b; this.sense = sense; return this; }
    Sp school(double n) { school = n; return this; }
    Sp leap() { leap = true; return this; }
    Sp hp(double h) { hp = h; return this; }
    Sp pit() { pit = true; return this; }
  }
  public static final ArrayList<Sp> SP = new ArrayList<>();
  static int[] c(int r, int g, int b) { return new int[] { r, g, b }; }
  /** real lengths (m) and cruising speeds (m/s): clownfish 0.11 m, great white 5 m, sperm whale 11-18 m, humpback 13-16 m; the sea monsters are as long as the shipyard's biggest ship is not (ships here are 55-66 m) */
  static Sp sp(String id, int cls, double lenM, double ms, double d0, double d1, double fmin, double fmax, int cold, double surf, double girth, int[] rgb) { return new Sp(id, cls, lenM * M, ms * M, d0, d1, fmin, fmax, cold, surf, girth, rgb); }
  static {
    SP.add(sp("clown", FISH, 0.11, 0.3, 5, 260, 2, 40, -1, 0.1, 0.22, c(235, 120, 40)).school(9).hp(0.3));
    SP.add(sp("butterfly", FISH, 0.18, 0.4, 5, 300, 2, 60, -1, 0.1, 0.24, c(235, 215, 90)).school(6).hp(0.3));
    SP.add(sp("angel", FISH, 0.28, 0.4, 10, 350, 3, 80, -1, 0.05, 0.3, c(90, 140, 205)).school(4).hp(0.4));
    SP.add(sp("lion", FISH, 0.33, 0.2, 10, 400, 3, 120, -1, 0.03, 0.28, c(170, 80, 60)).school(2).hp(0.4));
    SP.add(sp("grouper", FISH, 1.8, 0.5, 60, 900, 8, 400, 0, 0.05, 0.2, c(120, 110, 80)).school(3).hp(0.8));
    SP.add(sp("tuna", FISH, 2.2, 2.5, 15, 1100, 40, 1e9, 0, 0.18, 0.17, c(70, 95, 125)).school(10).leap().hp(0.8));
    SP.add(sp("shark0", SHARK, 5.0, 1.2, 40, 900, 25, 1e9, 0, 0.25, 0.1, c(110, 125, 140)).bite(70, 900).hp(5));        // great white
    SP.add(sp("shark1", SHARK, 3.2, 2.0, 30, 1200, 90, 1e9, 0, 0.2, 0.1, c(70, 95, 130)).bite(45, 800).leap().hp(3));  // mako: fast, leaps
    SP.add(sp("shark2", SHARK, 3.0, 1.2, 8, 500, 3, 150, 0, 0.5, 0.12, c(125, 130, 135)).bite(55, 700).hp(3.5));      // bull, coastal
    SP.add(sp("shark3", SHARK, 3.8, 0.6, 2600, 9500, 500, 1e9, 0, 0.0, 0.09, c(190, 140, 150)).bite(40, 500).hp(3));   // goblin, deep
    SP.add(sp("shark4", SHARK, 4.2, 1.0, 10, 800, 8, 900, -1, 0.4, 0.1, c(120, 115, 100)).bite(65, 850).hp(4.5));      // tiger
    double[] sperm = { 11, 12, 13, 14, 16, 18 }; for (int i = 0; i < 6; i++) SP.add(sp("whale" + i, WHALE, sperm[i], 1.2, 250, 3200, 60, 1e9, 0, 0.3, 0.12, c(80, 95, 115)).hp(14 + i));      // sperm whales
    double[] hump = { 13, 14, 14.5, 15, 16 }; for (int i = 0; i < 5; i++) SP.add(sp("humpback" + i, WHALE, hump[i], 1.5, 150, 2000, 40, 1e9, 0, 0.3, 0.12, c(60, 75, 95)).leap().hp(14 + i));
    double[] bel = { 4, 4.3, 4.6, 5, 5.5 }; for (int i = 0; i < 5; i++) SP.add(sp("beluga" + i, WHALE, bel[i], 1.3, 10, 500, 10, 1e9, 1, 0.45, 0.13, c(225, 228, 230)).hp(4));
    double[] nar = { 4, 4.2, 4.5, 4.8, 5 }; for (int i = 0; i < 5; i++) SP.add(sp("narwhal" + i, WHALE, nar[i], 1.2, 20, 800, 30, 1e9, 1, 0.3, 0.1, c(150, 150, 155)).hp(4));
    SP.add(sp("leviathan_a", LEVI, 150, 3, 2500, 10500, 3000, 1e9, 0, 0.0, 0.06, c(60, 85, 80)).bite(900, 4500).pit().hp(80));
    SP.add(sp("leviathan_b", LEVI, 130, 3, 2500, 10500, 3000, 1e9, 0, 0.0, 0.06, c(75, 70, 60)).bite(900, 4500).pit().hp(70));
    SP.add(sp("colossus", COLOSSUS, 1000, 4, 5000, 11000, 3000, 1e9, 0, 0.0, 0.07, c(55, 70, 85)).bite(1e9, 9000).pit().hp(Double.POSITIVE_INFINITY));       // 1000 m: the open mouth is ~290 m wide, 1.26x the widest thing the shipyard allows (5600 px = 228 m)
  }
  public static Sp find(String id) { for (Sp s : SP) if (s.id.equals(id)) return s; return null; }

  // ------------------------------------------------------------------ state
  public static final int ST_CRUISE = 0, ST_STALK = 1, ST_CIRCLE = 2, ST_ATTACK = 3, ST_FEED = 4, ST_FLEE = 5, ST_LUNGE = 6, ST_SURFACE = 7, ST_BLOW = 8, ST_BREACH = 9, ST_DIVE = 10, ST_RISE = 11, ST_LURK = 12, ST_AMBUSH = 13, ST_RETREAT = 14;
  public static final class School { public double x, y, tx, ty, scare, fx, fy, pickT, depth; public int n; }
  public static final class Animal {
    public Sp sp; public Beast b; public int id, st; public School school; public double ox, oy, seed;
    public double tx, ty, spd, stT, cd, blowT, hp = 1, vx, vy, mouth = -1, steer, blood, fedT, splashT, foamT, turnWant, wantD, repickT;
    public boolean air, leaping, scripted, dead, corpse, ambushDone, up0; public double E, waveT, cT, hurtT; public Object target; public double[] spineY; public boolean[] above;
    public double pitch, rise;                       // the colossus' scripted pose
    public double age, fade = 0; public int ph;
    /** which layer it is drawn on: true = in front of the ships; false = in the sea behind them. The big ones, anything in the air and anything that is attacking are always in front */
    public boolean front() {
      if (sp.cls >= LEVI || air || corpse || leaping) return true; if (st == ST_ATTACK || st == ST_LUNGE || st == ST_FEED || st == ST_BREACH || st == ST_SURFACE) return true;
      int pct = sp.cls == FISH ? 3 : 6; return ((int) (seed * 7) % 10 + 10) % 10 < pct;
    }
  }
  /** something that fell into the sea: a cat, a rat, a crate. It splashes, paddles for the nearest hull (or sinks) and the sharks can have it */
  public static final class Faller { public String kind; public double x, y, vx, vy, size, t, depth; public boolean swims, in, saved, gone; }
  public static final class Blood { public double x, y, t, k; }

  public double cinematic;                 // 0..1: the Colossus is on its way up: the camera pulls back
  public final ArrayList<Animal> animals = new ArrayList<>(); public final ArrayList<Faller> fallers = new ArrayList<>(); public final ArrayList<Blood> bloods = new ArrayList<>();
  public final Random RNG = new Random(424242); int nextId; double spawnT, t, shipT; public double idleT; boolean first = true;
  public int stats[] = new int[8];               // bites, lunges, scares, breaches, blows, ambushes, splashes, foam
  final IdentityHashMap<Body, double[]> hull = new IdentityHashMap<>(); double hullT;
  double r(double a, double b) { return a + (b - a) * RNG.nextDouble(); }

  // ------------------------------------------------------------------ the sea around the player
  /** the biome of this sea: chart depth under the ship (m), cold water, Leviathan's Rest */
  boolean allowed(World S, Sp s) {
    if (s.pit && !(EVERYWHERE || S.pit)) return false; double f = S.floorM; if (f < s.floorMin || f > s.floorMax) return false;
    double wk = S.weather != null ? S.weather.waterK() : 0; if (s.cold < 0 && wk > 0.5) return false; if (s.cold > 0 && wk < 0.45) return false; return true;
  }
  int count(int cls) { int n = 0; for (Animal a : animals) if (a.sp.cls == cls && !a.dead) n++; return n; }
  int target(World S, int cls) {
    switch (cls) { case FISH: return S.floorM < 700 ? 24 : 12; case SHARK: return S.floorM < 25 ? 1 : S.floorM > 3000 ? 2 : 3; case WHALE: return S.floorM < 40 ? 0 : 2; case LEVI: return S.pit || EVERYWHERE ? 1 : 0; default: return 0; }
  }
  public Animal spawn(World S, Sp sp, double x, double y) {
    Animal a = new Animal(); a.sp = sp; a.id = nextId++; a.seed = RNG.nextDouble() * 100; a.b = make(sp); double dir = RNG.nextBoolean() ? 1 : -1; a.b.place(x, y, dir); a.spd = sp.cruise; a.tx = x + dir * 300; a.ty = y; a.fade = 0;
    a.spineY = new double[a.b.px.length]; a.above = new boolean[a.b.px.length]; a.hp = 1; a.repickT = 0; animals.add(a); return a;
  }
  static Beast make(Sp s) {
    Beast b;
    switch (s.cls) {
      case FISH: b = Beast.fish(s.len / 60); break;
      case SHARK: b = Beast.base(s.id, Beast.FISH, 10, s.len, new double[] { 0.05, 0.5, 0.9, 1.0, 0.8, 0.5, 0.28, 0.15 }); b.freq = 1.3; b.amp = 0.1; b.waveLen = 0.85;
        Beast.Fin t = Beast.fin(9, 1, s.len * 0.2, s.len * 0.26, 0, 0, 0); t.tail = true; b.fins.add(t); b.fins.add(Beast.fin(3, 1, s.len * 0.17, s.len * 0.06, 0.25, 0, 0.9)); b.fins.add(Beast.fin(4, -1, s.len * 0.12, s.len * 0.05, 0.2, 0.5, -0.7)); b = b.finish(); break;
      case WHALE: b = Beast.whale(s.len / 420, s.id.startsWith("humpback") ? 2.2 : 1.2); break;
      default: b = Beast.serpent(s.len / 700); b.freq = 0.35; b.amp = s.cls == COLOSSUS ? 0.07 : 0.1; b.waveLen = 1.4;
    }
    b.turnRate = s.cls == FISH ? 3.2 : s.cls == SHARK ? 1.8 : s.cls == WHALE ? 0.5 : s.cls == LEVI ? 0.45 : 0.25; return b;
  }
  /** keep the sea populated: fill it at the start, then top up out of sight */
  void populate(World S) {
    Body p = S.player; if (p == null) return;
    animals.removeIf(a -> a.dead || (Math.abs(a.b.x - p.x) > 4200 && a.target == null && a.st != ST_AMBUSH));
    for (int cls = FISH; cls <= LEVI; cls++) {
      int want = target(S, cls), have = count(cls); if (cls == FISH) have = schoolsCount() * 3; int tries = 0;
      while (have < want && tries++ < 6) {
        ArrayList<Sp> opts = new ArrayList<>(); for (Sp s : SP) if (s.cls == cls && allowed(S, s)) opts.add(s); if (opts.isEmpty()) break;
        Sp sp = opts.get(RNG.nextInt(opts.size())); double side = RNG.nextBoolean() ? 1 : -1, dist = first ? r(300, 2600) : r(1900, 3000), x = p.x + side * dist;
        double floorPx = Math.max(40, S.floorM * M * 0.9), d1 = Math.min(sp.d1, floorPx), d0 = Math.min(sp.d0, d1 * 0.5), y = S.surfaceY(x) + (RNG.nextDouble() < sp.surf ? r(6, 24) : r(d0, d1));
        if (sp.cls == FISH) { School sc = new School(); sc.x = x; sc.y = y; sc.depth = y - S.surfaceY(x); int n = (int) Math.max(1, sp.school * r(0.7, 1.3)); for (int i = 0; i < n; i++) { Animal a = spawn(S, sp, x + r(-40, 40), y + r(-30, 30)); a.school = sc; a.ox = r(-60, 60); a.oy = r(-40, 40); sc.n++; } have += 3; }
        else { Animal a = spawn(S, sp, x, y); have++; if (cls == SHARK && S.swimmers.size() > 0 && RNG.nextBoolean()) a.stT = 0; }
      }
    }
    first = false;
  }
  int schoolsCount() { HashSet<School> h = new HashSet<>(); for (Animal a : animals) if (a.school != null) h.add(a.school); return h.size(); }

  // ------------------------------------------------------------------ one step
  public void step(World S, double dt, Game.Input in) {
    if (!ON || S.player == null) return; dt = Math.min(dt, 0.05); t += dt;
    spawnT -= dt; if (spawnT <= 0) { spawnT = 1.5; populate(S); }
    hullT -= dt; if (hullT <= 0) { hullT = 2; hull.keySet().retainAll(new HashSet<>(S.bodies)); for (Body b : S.bodies) if (!b.debris && !b.sunk) hull.put(b, Game.hullSize(b)); }
    for (int i = bloods.size() - 1; i >= 0; i--) { Blood b = bloods.get(i); b.t += dt; if (b.t > 40) bloods.remove(i); }
    colossusTimer(S, dt, in); boolean cin = false; for (Animal a : animals) if (a.sp.cls == COLOSSUS && !a.dead && a.st == ST_AMBUSH) cin = true; cinematic += ((cin ? 1 : 0) - cinematic) * Math.min(1, dt * 1.5);
    // the noise and the hull overhead that scare the small fish
    for (School sc : schools()) schoolThink(S, sc, dt);
    hitBalls(S);
    for (int i = 0; i < animals.size(); i++) { Animal a = animals.get(i); if (a.dead) continue; if (a.corpse) { corpse(S, a, dt); continue; } a.age += dt; a.fade = Math.min(1, a.fade + dt * 0.5);
      switch (a.sp.cls) { case FISH: fish(S, a, dt); break; case SHARK: shark(S, a, dt); break; case WHALE: whale(S, a, dt); break; case LEVI: leviathan(S, a, dt); break; default: colossus(S, a, dt); }
      surface(S, a, dt); }
    for (int i = fallers.size() - 1; i >= 0; i--) if (!fall(S, fallers.get(i), dt)) fallers.remove(i);
  }
  // ------------------------------------------------------------------ cannonballs against animals
  final IdentityHashMap<Combat.Ball, double[]> prev = new IdentityHashMap<>(); public int hits;
  static double segDist(double px, double py, double ax, double ay, double bx, double by) { double dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy, t = l2 < 1e-9 ? 0 : clamp(((px - ax) * dx + (py - ay) * dy) / l2, 0, 1); return Math.hypot(px - (ax + dx * t), py - (ay + dy * t)); }
  /** does a body of the animal lie within r of (x, y)? the spine is a chain of capsules as wide as the animal */
  boolean touches(Animal a, double x, double y, double r) {
    Beast b = a.b; if (Math.hypot(x - b.x, y - b.y) > a.sp.len * 1.1 + r) return false;
    for (int i = 0; i + 1 < b.px.length; i++) { double w = Math.max(1, Math.max(halfW(a, i), halfW(a, i + 1))); if (segDist(x, y, b.px[i], b.py[i], b.px[i + 1], b.py[i + 1]) < w + r) return true; }
    return false;
  }
  /** a ball that passes through an animal hurts it (an explosive one twice as much) and loses most of its speed; the Colossus cannot be hurt, the ball just bounces off. Damage scales with the ball's size and speed */
  void hitBalls(World S) {
    prev.keySet().retainAll(new HashSet<>(S.balls));
    for (Combat.Ball c : S.balls) {
      if (c.dead) continue; double[] p = prev.get(c); double px = p != null ? p[0] : c.x, py = p != null ? p[1] : c.y; prev.put(c, new double[] { c.x, c.y });
      double spd = Math.hypot(c.vx, c.vy); if (spd < 60) continue;
      for (Animal a : animals) {
        if (a.dead || a.corpse || a.fade < 0.3 || c.seen.contains(a)) continue; boolean hit = false;
        for (int k = 0; k <= 2 && !hit; k++) hit = touches(a, px + (c.x - px) * k / 2, py + (c.y - py) * k / 2, Math.min(c.r, 20) * 0.5);
        if (!hit) continue; c.seen.add(a); hits++;
        double dmg = clamp(Math.pow(c.r / 11, 2) * (spd / 700), 0.2, 6) * (c.ammo != null && c.ammo.blast != null ? 2 : 1);
        if (a.sp.cls == COLOSSUS) { c.vx *= -0.2; c.vy *= -0.2; if (S.puffs.size() < 24) S.puffs.add(new double[] { c.x, c.y, 0.5 }); continue; }
        c.vx *= 0.35; c.vy *= 0.35; a.hp -= dmg / a.sp.hp; a.hurtT = 3; bleed(S, c.x, c.y, clamp(dmg * 0.4, 0.2, 2));
        if (a.hp <= 0) { a.corpse = true; a.cT = 0; a.scripted = false; a.air = false; a.mouth = -1; stats[7]++; continue; }
        switch (a.sp.cls) { case FISH: if (a.school != null) a.school.scare = 4; a.st = ST_FLEE; a.stT = 3; break; case SHARK: a.st = ST_FLEE; a.stT = 6; a.target = null; break; case WHALE: a.st = ST_DIVE; a.stT = 9; a.leaping = false; break; default: if (a.st != ST_AMBUSH) { a.st = ST_RETREAT; a.stT = 12; a.target = null; } }
      }
    }
  }
  /** a dead animal: belly up, the fish and whales float to the surface, the sharks sink; it fades away */
  void corpse(World S, Animal a, double dt) {
    Beast b = a.b; a.cT += dt; double sy = S.surfaceY(b.x), hw = Math.max(2, halfW(a, 3)); a.fade = clamp(1 - (a.cT - 30) / 10, 0, 1); if (a.cT > 40) { a.dead = true; return; }
    boolean floats = a.sp.cls == FISH || a.sp.cls == WHALE; double ty = floats ? sy + hw * 0.4 : b.y + 40; b.y += clamp(ty - b.y, -40, 40) * dt * 0.8; b.x += Math.sin(S.t * 0.7 + a.seed) * 3 * dt; b.speed = 0;
    b.heading += (-b.heading + (b.facing < 0 ? Math.PI : 0)) * Math.min(1, dt * 1.5); b.step(dt); if (a.cT < 6 && RNG.nextDouble() < dt * 2) bleed(S, b.x, b.y, 0.5);
  }
  ArrayList<School> schools() { LinkedHashSet<School> h = new LinkedHashSet<>(); for (Animal a : animals) if (a.school != null && !a.dead) h.add(a.school); return new ArrayList<>(h); }

  // ------------------------------------------------------------------ the common motion: swim underwater, fly through the air, splash at every crossing of the surface
  void move(World S, Animal a, double dt) {
    Beast b = a.b; double sy = S.surfaceY(b.x), hw = halfW(a, 3);
    if (a.scripted) { b.step(dt); return; }
    if (!a.air && b.y < sy - 2 && (a.leaping || a.sp.cls == LEVI || a.sp.cls == COLOSSUS || b.speed > 90 && Math.sin(b.heading) < -0.3)) { a.air = true; a.vx = Math.cos(b.heading) * Math.max(b.speed, 1); a.vy = Math.sin(b.heading) * Math.max(b.speed, 1); }
    if (a.air) {
      a.vy += g(a) * dt; b.x += a.vx * dt; b.y += a.vy * dt; b.heading = Math.atan2(a.vy, a.vx); b.facing = a.vx >= 0 ? 1 : -1; b.speed = Math.hypot(a.vx, a.vy); b.step(dt);
      double sy2 = S.surfaceY(b.x); if (b.y > sy2 && a.vy > 0) { a.air = false; a.leaping = false; b.speed = Math.hypot(a.vx, a.vy) * 0.6; }
      return;
    }
    b.swim(dt, a.tx, a.ty, a.spd);
    if (!a.leaping) { double lim = sy + hw; if (b.y < lim) { b.y = lim; if (Math.sin(b.heading) < 0) b.heading *= 0.9; } }     // it cannot leave the water unless it means to
  }
  /** gravity: the big ones hang in the air longer (their scale is not the ship's) */
  double g(Animal a) { switch (a.sp.cls) { case FISH: return G * 0.6; case SHARK: return G * 0.5; case WHALE: return G * 0.3; default: return G * 0.15; } }
  double halfW(Animal a, int i) { return a.b.wid[Math.min(i, a.b.wid.length - 1)] * a.sp.girth * a.sp.len; }
  /** the splash where any part of the body goes through the surface, foam where it ploughs along it, the blow of a whale */
  void surface(World S, Animal a, double dt) {
    Beast b = a.b; a.splashT -= dt; a.foamT -= dt; a.waveT -= dt; boolean headUp = false; double E = 0;
    for (int i = 0; i < b.px.length; i++) {
      double sy = S.surfaceY(b.px[i]), y = b.py[i]; boolean up = y < sy; double vy = Math.abs(y - a.spineY[i]) / Math.max(1e-3, dt);
      if (a.age > 0.3 && up != a.above[i] && vy > 70 && a.splashT <= 0) {
        double hw = Math.max(0.5, halfW(a, i)), segL = a.sp.len / Math.max(1, b.px.length - 1), vxx = a.air ? a.vx : b.speed * Math.cos(b.heading);
        E += Splash.piece(S, b.px[i], sy, vxx, vy * (up ? -1 : 1), hw, segL, !up); stats[6]++; a.splashT = a.sp.cls == FISH ? 0.2 : a.sp.cls >= LEVI ? 0.03 : 0.12;
      }
      a.above[i] = up; a.spineY[i] = y; if (i < 3 && up) headUp = true;
    }
    a.E = a.E * Math.exp(-dt * 1.2) + E;                                                        // everything that crossed the surface lately builds the wave; only a huge body makes a tsunami
    double am = Splash.amp(a.E); if (am >= 5 && a.waveT <= 0 && E == 0) { Splash.wave(S, b.x, am, a.sp.cls == COLOSSUS); a.waveT = 3; a.E = 0; }
    // foam: the animal is at the surface and moving
    double hd = b.y - S.surfaceY(b.x), hw = Math.max(2, halfW(a, 3));
    if (a.foamT <= 0 && !a.air && hd < hw * 2.2 && b.speed > 14 && a.sp.cls != FISH) {
      a.foamT = 0.16 + 0.1 * RNG.nextDouble(); double sy = S.surfaceY(b.x); if (S.foams.size() < 48) S.foams.add(new double[] { b.x - b.facing * hw, sy, clamp(hw / 14, 0.3, 6), -b.facing * b.speed }); stats[7]++;
      S.splash(b.x, -clamp(b.speed * 0.01, 0.2, 2.5), 2);                                      // the bow wave
      int k = b.px.length - 1; S.splash(b.px[k], clamp(b.speed * 0.012, 0.2, 2.5), 3);        // the stern settles
    }
    if (a.air && a.sp.cls != FISH && a.foamT <= 0) { a.foamT = 0.3; }
  }
  void blow(World S, Animal a, double h) { Beast b = a.b; double sy = S.surfaceY(b.x); if (S.spouts.size() < 16) S.spouts.add(new double[] { b.px[Math.min(2, b.px.length - 1)], sy, h }); stats[4]++; }

  // ------------------------------------------------------------------ fish: school, wander at their depth, bolt from ships, guns and sharks
  void schoolThink(World S, School sc, double dt) {
    sc.pickT -= dt; sc.scare = Math.max(0, sc.scare - dt);
    Animal lead = null; for (Animal a : animals) if (a.school == sc && !a.dead) { lead = a; break; } if (lead == null) return; Sp sp = lead.sp;
    double cx = 0, cy = 0; int n = 0; for (Animal a : animals) if (a.school == sc && !a.dead) { cx += a.b.x; cy += a.b.y; n++; } sc.x = cx / n; sc.y = cy / n; sc.n = n;
    double sy = S.surfaceY(sc.x), floorPx = Math.max(40, S.floorM * M * 0.9);
    // threats
    double tx = 0, ty = 0, best = 0;
    for (Map.Entry<Body, double[]> e : hull.entrySet()) { Body b = e.getKey(); if (b.debris || b.sunk) continue; double[] h = e.getValue(); double mv = Math.abs(b.vx) + Math.abs(b.vy) * 0.5;
      double dx = sc.x - b.x, dy = sc.y - b.y, reach = h[0] + 150 + mv * 1.2; if (mv < 8) reach = h[0] * 0.35 + 80;
      if (Math.abs(dx) < reach && dy > -200 && dy < h[1] + 450 + mv) { double k = 1 - Math.abs(dx) / reach; if (k > best) { best = k; tx = dx; ty = Math.max(0, dy); } } }
    for (double[] m : S.muzzles) { double dx = sc.x - m[0], dy = sc.y - m[1]; if (Math.hypot(dx, dy) < 900) { best = Math.max(best, 0.6); tx = dx; ty = dy; } }
    for (double[] h : S.seaHits) { double dx = sc.x - h[0], dy = sc.y - h[1]; if (Math.hypot(dx, dy) < 600) { best = 1; tx = dx; ty = dy; } }
    for (Animal o : animals) if (o.sp.cls == SHARK && !o.dead) { double dx = sc.x - o.b.x, dy = sc.y - o.b.y, d = Math.hypot(dx, dy); if (d < 320 + (o.st >= ST_STALK && o.st <= ST_ATTACK ? 200 : 0)) { best = Math.max(best, 0.9); tx = dx; ty = dy; } }
    if (best > 0.15 && sc.scare < 0.6) { sc.scare = 2.2 + 2 * best; double d = Math.hypot(tx, ty); if (d < 1) { tx = 1; d = 1; } sc.fx = tx / d; sc.fy = Math.abs(ty / d) * 0.6 + 0.5 + 0.4 * best; stats[2]++;
      if (sp.leap && sc.y - sy < 120 && RNG.nextDouble() < 0.5) for (Animal a : animals) if (a.school == sc && RNG.nextDouble() < 0.35) { a.leaping = true; a.stT = 1.2; } }       // tuna leap clear of the water
    if (sc.scare > 0) { sc.tx = sc.x + sc.fx * 700; sc.ty = Math.min(sy + Math.min(floorPx, sp.d1 * 1.2), sc.y + sc.fy * 500); }
    else if (sc.pickT <= 0) { sc.pickT = r(6, 14); double fl = Math.min(sp.d1, floorPx), want = RNG.nextDouble() < sp.surf ? r(8, 30) : r(Math.min(sp.d0, fl * 0.5), fl); sc.depth = want; double dir = RNG.nextBoolean() ? 1 : -1; sc.tx = sc.x + dir * r(250, 700); sc.ty = S.surfaceY(sc.tx) + want; }
    if (Math.abs(sc.x - S.player.x) > 3600) sc.pickT = 0;
  }
  void fish(World S, Animal a, double dt) {
    School sc = a.school; Beast b = a.b; if (sc == null) return;
    boolean fleeing = sc.scare > 0; a.stT -= dt;
    double ex = sc.tx + a.ox, ey = sc.ty + a.oy; if (!fleeing) { double dc = Math.hypot(sc.x + a.ox - b.x, sc.y + a.oy - b.y); ex = sc.tx + a.ox * 1.0; ey = sc.ty + a.oy; if (dc > 90) { ex = sc.x + a.ox; ey = sc.y + a.oy; } }
    if (a.leaping) { if (a.stT <= 0 && !a.air) a.leaping = false; else { a.tx = b.x + sc.fx * 300; a.ty = S.surfaceY(b.x) - 200; a.spd = a.sp.cruise * 6; } }
    else { a.tx = ex; a.ty = ey; a.spd = a.sp.cruise * (fleeing ? 3.2 : 0.9 + 0.2 * Math.sin(t * 0.7 + a.seed)); }
    move(S, a, dt);
  }

  // ------------------------------------------------------------------ sharks
  /** where on a ship a crew member stands in the world: his feet */
  static double[] feet(Body b, Crew c) { return b.worldOf(c.x, c.y); }
  public static boolean LOW_OVERRIDE;
  boolean lowShip(Body b) { if (LOW_OVERRIDE) return true; double[] h = hull.get(b); return h != null && h[2] < 95; }
  void bleed(World S, double x, double y, double k) { Blood bl = new Blood(); bl.x = x; bl.y = y; bl.k = k; bloods.add(bl); if (S.puffs.size() < 24) S.puffs.add(new double[] { x, y, clamp(k, 0.4, 3), 0 }); }
  void shark(World S, Animal a, double dt) {
    Beast b = a.b; Sp sp = a.sp; a.cd -= dt; a.stT -= dt; double sy = S.surfaceY(b.x);
    // a shark hurt by a cannonball's splash, or driven off, swims away and down
    for (double[] h : S.seaHits) if (Math.hypot(h[0] - b.x, h[1] - b.y) < 140 && a.st != ST_FLEE && RNG.nextDouble() < 0.5) { a.st = ST_FLEE; a.stT = 4; a.target = null; }
    switch (a.st) {
      case ST_CRUISE: {
        a.repickT -= dt; if (a.repickT <= 0) { a.repickT = r(10, 30); double fl = Math.min(sp.d1, Math.max(40, S.floorM * M * 0.9)); a.wantD = RNG.nextDouble() < sp.surf ? r(6, 22) : r(Math.min(sp.d0, fl * 0.5), fl); double dir = RNG.nextBoolean() ? 1 : -1; a.tx = b.x + dir * r(400, 1100); }
        a.ty = S.surfaceY(a.tx) + a.wantD; a.spd = sp.cruise;
        if (a.cd <= 0) { a.cd = 0.5 + 0.3 * RNG.nextDouble(); Object tg = pick(S, a); if (tg != null) { a.target = tg; a.st = ST_STALK; a.stT = 8; if (tg instanceof Salvage.Op && !((Salvage.Op) tg).warned) { ((Salvage.Op) tg).warned = true; S.say("A shark is circling the boat! (B recalls it)"); } } }
        break; }
      case ST_STALK: case ST_CIRCLE: case ST_ATTACK: {
        double[] p = where(S, a.target); if (p == null) { a.st = ST_CRUISE; a.target = null; break; }
        double dx = p[0] - b.x, dy = p[1] - b.y, d = Math.hypot(dx, dy);
        if (p[3] == 1) {                                                           // the target is a ship's crew on a deck within the shark's reach of the surface: circle, then lunge
          if (a.st == ST_STALK) { a.tx = p[0]; a.ty = Math.max(p[1] + 30, sy + 12); a.spd = sp.cruise * 1.6; if (d < sp.len * 3) { a.st = ST_CIRCLE; a.stT = r(2.5, 5); } }
          else { double ang = t * 0.9 + a.seed; a.tx = p[0] + Math.cos(ang) * sp.len * 1.6; a.ty = sy + sp.len * 0.55; a.spd = sp.cruise * 1.8; if (a.stT <= 0 && Math.abs(b.y - (sy + sp.len * 0.55)) < sp.len * 0.5) lunge(S, a, p); }
          if (a.st == ST_CIRCLE && a.stT < -9) { a.st = ST_CRUISE; a.target = null; a.cd = 6; }
          break; }
        if (a.st == ST_STALK) { a.tx = p[0]; a.ty = p[1]; a.spd = sp.cruise * 1.3; if (d < sp.len * 4) { a.st = ST_CIRCLE; a.stT = r(2, 4); } }
        else if (a.st == ST_CIRCLE) { double ang = Math.atan2(b.y - p[1], b.x - p[0]) + 0.9; double rr = sp.len * 2.2; a.tx = p[0] + Math.cos(ang) * rr; a.ty = Math.max(sy + 8, p[1] + Math.sin(ang) * rr * 0.4); a.spd = sp.cruise * 2; if (a.stT <= 0) { a.st = ST_ATTACK; a.stT = 6; } }
        else { a.tx = p[0]; a.ty = p[1]; a.spd = sp.cruise * 4.2; a.mouth = Math.min(1, d / (sp.len * 1.2)) < 1 ? 0.3 : -0.5;
          if (d < sp.len * 0.45) { biteTarget(S, a, p); } else if (a.stT <= 0) { a.st = ST_CRUISE; a.target = null; a.cd = 4; } }
        break; }
      case ST_FEED: { a.spd = sp.cruise * 0.7; a.mouth = Math.sin(t * 14) * 0.5; if (a.stT <= 0) { a.st = ST_CRUISE; a.mouth = -1; a.cd = 3; } a.tx = b.x + b.facing * 100; a.ty = b.y + 10; break; }
      case ST_FLEE: { a.tx = b.x + b.facing * 600; a.ty = Math.min(sy + sp.d1, b.y + 400); a.spd = sp.cruise * 3.5; if (a.stT <= 0) { a.st = ST_CRUISE; a.cd = 6; } break; }
      case ST_LUNGE: { if (!a.air && a.stT <= 0) { a.st = ST_FLEE; a.stT = 3; a.leaping = false; a.target = null; } else if (a.air) { double[] p = where(S, a.target); if (p != null && p[3] == 1 && a.ambushDone == false && Math.hypot(p[0] - b.x, p[1] - b.y) < sp.len * 0.6) grab(S, a); } break; }
      default: a.st = ST_CRUISE;
    }
    a.mouth += ((a.st == ST_ATTACK || a.st == ST_LUNGE ? 0.2 : a.st == ST_FEED ? a.mouth : -1) - a.mouth) * Math.min(1, dt * 6);
    move(S, a, dt);
  }
  /** what a shark goes for: {x, y, kind, onDeck, ...} is built by where(); here the choice: swimmers first (the wounded and the dead from far off), then the crew of a low ship, then a faller */
  Object pick(World S, Animal a) {
    Beast b = a.b; Sp sp = a.sp; Object best = null; double bd = 1e18;
    if (!S.saved) for (Crew c : S.swimmers) { if (c.gone) continue; double d = Math.hypot(c.wx - b.x, c.wy - b.y), sense = sp.sense * (c.hp < c.maxHp ? 1.8 : 1) * (c.dead() ? 1.2 : 1) * (1 + bloodNear(c.wx, c.wy)); if (d < sense && d < bd) { bd = d; best = c; } }
    if (!S.saved && sp.cls == SHARK) for (Salvage.Op o : S.salv) if (o.exposed(S)) { double d = Math.hypot(o.x - b.x, o.y - b.y), sense = sp.sense * 0.7 * (1 + bloodNear(o.x, o.y)); if (d < sense && d < bd) { bd = d; best = o; } }
    for (Faller f : fallers) if (!f.gone && f.in) { double d = Math.hypot(f.x - b.x, f.y - b.y); if (d < sp.sense * 0.8 && d < bd) { bd = d; best = f; } }
    if (best == null && sp.cls == SHARK) for (Map.Entry<Body, double[]> e : hull.entrySet()) { Body bo = e.getKey(); if (bo.debris || bo.sunk || bo.squad == null || !lowShip(bo)) continue; if (Math.abs(bo.x - b.x) > sp.sense * 1.1) continue;
      double sy = S.surfaceY(bo.x); for (Crew c : bo.squad.crew) { if (c.dead() || c.inWater) continue; double[] f = feet(bo, c); if (f[1] > sy - sp.len * 0.9) { double d = Math.hypot(f[0] - b.x, f[1] - b.y); if (d < bd) { bd = d; best = c; } } } }
    return best;
  }
  double bloodNear(double x, double y) { double k = 0; for (Blood bl : bloods) { double d = Math.hypot(bl.x - x, bl.y - y); if (d < 500) k += bl.k * (1 - d / 500) * (1 - bl.t / 40); } return Math.min(1.5, k); }
  /** {x, y, vx, onDeck(1/0)} of a shark's target, or null when it is gone */
  double[] where(World S, Object o) {
    if (o instanceof Crew) { Crew c = (Crew) o; if (c.gone) return null; if (c.inWater) { if (c.depth > 30) return null; return new double[] { c.wx, c.wy, 0, 0 }; }
      if (c.dead() || c.home == null || c.home.body == null || c.home.body.sunk && false) return null; Body bo = c.home.body; double[] f = feet(bo, c); if (!lowShip(bo) && f[1] < S.surfaceY(f[0]) - 150) return null; return new double[] { f[0], f[1], bo.vx, 1 }; }
    if (o instanceof Salvage.Op) { Salvage.Op op = (Salvage.Op) o; if (!op.exposed(S)) return null; return new double[] { op.x, op.y - 8, 0, 0 }; }
    if (o instanceof Faller) { Faller f = (Faller) o; if (f.gone) return null; return new double[] { f.x, f.y, f.vx, 0 }; }
    return null;
  }
  void biteTarget(World S, Animal a, double[] p) {
    Sp sp = a.sp; Object o = a.target; stats[0]++;
    if (o instanceof Crew) { Crew c = (Crew) o; c.hurt(sp.bite * (0.8 + 0.4 * RNG.nextDouble()), null); bleed(S, c.wx, c.wy, 1.2); if (c.dead() && c.inWater) { c.sinkT = Math.max(c.sinkT, 1.5); } }
    else if (o instanceof Salvage.Op) { Salvage.Op op = (Salvage.Op) o; double hd = a.b.heading, mx = a.b.x + Math.cos(hd) * sp.len * 0.42, my = a.b.y + Math.sin(hd) * sp.len * 0.42; if (Salvage.bitten(S, op, sp.bite * (0.8 + 0.4 * RNG.nextDouble()), mx, my, sp.len * 0.09) > 0) bleed(S, op.x, S.surfaceY(op.x) + 3, 1.2); }
    else if (o instanceof Faller) { Faller f = (Faller) o; f.gone = true; bleed(S, f.x, f.y, 0.8); }
    if (S.seaHits.size() < 64) S.seaHits.add(new double[] { p[0], S.surfaceY(p[0]), 40, 120, 5, 0, 0 });
    if (S.foams.size() < 48) S.foams.add(new double[] { p[0], S.surfaceY(p[0]), 1.6, a.b.speed });
    a.st = ST_FEED; a.stT = r(1.2, 2.2); a.mouth = 0.4; a.target = null; a.fedT = t;
  }
  /** a leap from the water at a sailor on a low deck */
  void lunge(World S, Animal a, double[] p) {
    Beast b = a.b; double T = clamp(0.35 + 0.0012 * Math.hypot(p[0] - b.x, p[1] - b.y), 0.4, 0.9);
    a.vx = (p[0] - b.x) / T; a.vy = (p[1] - b.y - 0.5 * g(a) * T * T) / T; double sp = Math.hypot(a.vx, a.vy), cap = a.sp.cruise * 9; if (sp > cap) { a.vx *= cap / sp; a.vy *= cap / sp; }
    a.st = ST_LUNGE; a.stT = 3; a.air = true; a.leaping = true; b.heading = Math.atan2(a.vy, a.vx); b.speed = Math.hypot(a.vx, a.vy); stats[1]++; a.ambushDone = false;
  }
  void grab(World S, Animal a) {
    Crew c = (Crew) a.target; Sp sp = a.sp; a.ambushDone = true; double[] f = c.home != null && c.home.body != null ? feet(c.home.body, c) : new double[] { a.b.x, a.b.y };
    c.hurt(sp.bite, null); bleed(S, f[0], f[1], 1.4); stats[0]++; if (!c.dead() && c.home != null && c.home.body != null && RNG.nextDouble() < 0.6) c.fall(S, c.home.body, 0);       // the survivor is dragged in
    a.mouth = 0.5; a.target = null;
  }

  // ------------------------------------------------------------------ whales
  void whale(World S, Animal a, double dt) {
    Beast b = a.b; Sp sp = a.sp; a.stT -= dt; double sy = S.surfaceY(b.x), floorPx = Math.max(60, S.floorM * M * 0.9);
    // keep clear of ships
    double ax = 0, ay = 0; for (Map.Entry<Body, double[]> e : hull.entrySet()) { Body bo = e.getKey(); if (bo.debris || bo.sunk) continue; double dx = b.x - bo.x, h = e.getValue()[0] + sp.len * 0.8; if (Math.abs(dx) < h * 1.6 && b.y < bo.y + e.getValue()[1] + 200) { ax += Math.signum(dx) * (1 - Math.abs(dx) / (h * 1.6)); ay += 1; } }
    switch (a.st) {
      case ST_CRUISE: { a.repickT -= dt; if (a.repickT <= 0) { a.repickT = r(14, 30); double fl = Math.min(sp.d1, floorPx); a.wantD = r(Math.min(sp.d0, fl * 0.5), fl); double dir = RNG.nextBoolean() ? 1 : -1; a.tx = b.x + dir * r(600, 1600); }
        a.ty = S.surfaceY(a.tx) + a.wantD; a.spd = sp.cruise; if (a.blowT <= 0) a.blowT = r(28, 80); a.blowT -= dt; if (a.blowT <= 0) { a.st = ST_RISE; a.stT = 40; } break; }
      case ST_RISE: { a.tx = b.x + b.facing * 400; a.ty = sy + halfW(a, 4) * 0.7; a.spd = sp.cruise * 2.4; if (Math.abs(b.y - a.ty) < 40 + 1.6 * halfW(a, 4)) { a.st = ST_BLOW; a.stT = r(4, 7); a.blowT = 0; a.cd = 0; } else if (a.stT <= 0) a.st = ST_CRUISE; break; }
      case ST_BLOW: { a.tx = b.x + b.facing * 400; a.ty = sy + halfW(a, 4) * 0.6; a.spd = sp.cruise * 0.5; a.cd -= dt; if (a.cd <= 0) { a.cd = r(1.6, 2.6); blow(S, a, sp.len * 0.45); }
        if (a.stT <= 0) { if (sp.leap && RNG.nextDouble() < 0.4 && S.floorM > 80) { a.st = ST_BREACH; a.stT = 9; a.ph = 0; a.leaping = false; } else { a.st = ST_DIVE; a.stT = 8; } } break; }
      case ST_BREACH: { double dir = b.facing, vL = 380 * sp.len / 450;
        if (a.ph == 0) { a.tx = b.x + dir * 500; a.ty = sy + sp.len * 1.3; a.spd = sp.cruise * 2.2; if (b.y > sy + sp.len * 1.1 || a.stT < 3) { a.ph = 1; b.speed = Math.max(b.speed, 60); } }                      // dive for a run-up
        else if (a.ph == 1) { a.tx = b.x + dir * sp.len * 0.7; a.ty = sy - sp.len * 3; a.spd = vL; b.speed = Math.max(b.speed, vL * 0.9); a.leaping = true; if (a.air) { a.ph = 2; stats[3]++; } }          // swim steeply up and out
        else if (!a.air && a.stT < 5.3) { a.leaping = false; a.ph = 0; a.st = ST_DIVE; a.stT = 6; }
        if (a.stT <= 0 && !a.air) { a.st = ST_DIVE; a.stT = 6; a.leaping = false; a.ph = 0; } break; }
      case ST_DIVE: { a.tx = b.x + b.facing * 300; double fl = Math.min(sp.d1, floorPx); a.ty = sy + Math.min(fl, Math.max(sp.d0, 900)); a.spd = sp.cruise * 1.4; if (a.stT <= 0) { a.st = ST_CRUISE; a.blowT = r(30, 80); a.repickT = 0; } break; }
      default: a.st = ST_CRUISE;
    }
    if (ax != 0) { a.tx = b.x + Math.signum(ax) * 600; a.ty = Math.max(a.ty, sy + 300 + sp.len * 0.4); a.spd = Math.max(a.spd, sp.cruise * 1.2); }
    a.mouth += (-1 - a.mouth) * Math.min(1, dt * 3); move(S, a, dt);
  }

  // ------------------------------------------------------------------ the Leviathan: lives deep, watches the ships, comes up under one, bites
  void leviathan(World S, Animal a, double dt) {
    Beast b = a.b; Sp sp = a.sp; a.stT -= dt; double sy = S.surfaceY(b.x);
    Body tg = nearestShip(S, b.x, b.y);
    switch (a.st) {
      case ST_CRUISE: case ST_LURK: { a.st = ST_LURK; a.repickT -= dt; if (a.repickT <= 0) { a.repickT = r(10, 25); a.wantD = r(Math.max(sp.d0, 3500), Math.min(sp.d1, 9500)); double dir = RNG.nextBoolean() ? 1 : -1; a.tx = (tg != null ? tg.x : b.x) + dir * r(500, 2200); }
        a.ty = sy + a.wantD; a.spd = sp.cruise; a.steer = clamp((a.ty - b.y) * 0.0004, -0.5, 0.5);
        if (tg != null && S.t > 20 && a.cd <= 0 && Math.abs(tg.x - b.x) < sp.sense) { a.cd = 0; if (RNG.nextDouble() < dt / 35) { a.st = ST_RISE; a.stT = 25; a.target = tg; a.mouth = -0.2; } } a.cd -= dt; break; }
      case ST_RISE: { Body t2 = (Body) a.target; if (t2 == null || t2.sunk || t2.debris) { a.st = ST_RETREAT; a.stT = 10; break; } double dx = t2.x - b.x, dy = t2.y - b.y; a.tx = t2.x; a.ty = t2.y + 120; a.spd = sp.cruise * 2.6; a.mouth += (0.9 - a.mouth) * Math.min(1, dt * 1.2); a.steer = clamp(-(dy) * 0.0003, -0.5, 0.5);
        if (Math.hypot(dx, dy) < sp.len * 0.28 || a.stT <= 0) { a.st = ST_AMBUSH; a.stT = 0.18; } break; }
      case ST_AMBUSH: { Body t2 = (Body) a.target; a.mouth = -1; if (t2 != null && !t2.sunk && !t2.debris) { chomp(S, a, t2); } a.st = ST_RETREAT; a.stT = 12; a.target = null; a.cd = 40; break; }
      case ST_RETREAT: { a.tx = b.x + b.facing * 600; a.ty = sy + 9000; a.spd = sp.cruise * 1.2; a.mouth += (-1 - a.mouth) * Math.min(1, dt * 3); if (a.stT <= 0) { a.st = ST_LURK; a.repickT = 0; } break; }
      default: a.st = ST_LURK;
    }
    if (a.st != ST_RISE && a.st != ST_AMBUSH) a.mouth += (-1 - a.mouth) * Math.min(1, dt * 2);
    move(S, a, dt);
  }
  Body nearestShip(World S, double x, double y) { Body best = null; double bd = 1e18; for (Body b : S.bodies) { if (b.debris || b.sunk || b.dead) continue; double d = Math.hypot(b.x - x, b.y - y); if (d < bd) { bd = d; best = b; } } return best; }
  /** the leviathan's bite: planks and sailors inside the mouth are gone */
  void chomp(World S, Animal a, Body tgt) {
    Beast b = a.b; double R = a.sp.len * 0.07; stats[5]++; double[] tip = { b.x + Math.cos(b.heading) * R, b.y + Math.sin(b.heading) * R };
    for (Body.Blk bl : new ArrayList<>(tgt.blocks)) { if (!bl.alive) continue; double[] w = tgt.worldPts(bl)[0]; if (Math.hypot(w[0] - tip[0], w[1] - tip[1]) < R * 1.2) Combat.hitBlock(tgt, bl, a.sp.bite, w); }
    if (tgt.squad != null) for (Crew c : new ArrayList<>(tgt.squad.crew)) if (!c.dead() && !c.inWater) { double[] f = feet(tgt, c); if (Math.hypot(f[0] - tip[0], f[1] - tip[1]) < R * 1.3) c.ballKill(); }
    Splash.piece(S, tip[0], S.surfaceY(tip[0]), 0, 900, a.sp.len * a.sp.girth, a.sp.len * 0.08, true);
  }

  // ------------------------------------------------------------------ the Colossus: waits for a ship that has not been steered for three minutes, rises under it, swallows it whole, spits the splinters out
  public static final double IDLE_SEC = 180;
  /** per phase: name, seconds, mouth0, mouth1, steer0, steer1, head rise 0, 1 (body widths over the keel), pitch 0, 1 (rad, +pi/2 = straight up), ease. The same numbers as colossus.json "ambush" */
  static final Object[][] PH = {
    { "lurk", 2.0, -0.80, -0.70, 0.05, 0.05, -1.3, -0.9, 1.50, 1.50, 0 }, { "rise", 2.0, -0.70, 1.00, 0.05, 0.08, -0.9, 0.9, 1.50, 1.50, 0 }, { "engulf", 0.7, 1.00, 1.00, 0.08, 0.08, 0.9, 1.1, 1.50, 1.50, 0 },
    { "snap", 0.15, 1.00, -1.00, 0.08, 0.08, 1.1, 1.1, 1.50, 1.48, 2 }, { "hang", 0.9, -1.00, -1.00, 0.08, 0.20, 1.1, 1.1, 1.48, 1.30, 0 }, { "sink", 6.0, -1.00, -1.00, 0.20, 0.55, 1.1, -2.8, 1.30, -1.25, 0 } };
  /** the Colossus is vast, so everything it does takes longer than the table says */
  public static final double TS = 1.5;
  public static double ambushLength() { double s = 0; for (Object[] p : PH) s += (Double) p[1]; return s * TS; }
  static double ease(double u, int e) { u = clamp(u, 0, 1); return e == 1 ? u * u : e == 2 ? 1 - (1 - u) * (1 - u) : u * u * (3 - 2 * u); }
  /** {phase index, mouth, steer, rise, pitch} at time t into the ambush, or null when it is over */
  static double[] pose(double t) { for (int i = 0; i < PH.length; i++) { double d = (Double) PH[i][1]; if (t < d) { double k = ease(t / d, (Integer) PH[i][10]); double[] o = new double[5]; o[0] = i; for (int j = 0; j < 4; j++) o[1 + j] = (Double) PH[i][2 + 2 * j] + ((Double) PH[i][3 + 2 * j] - (Double) PH[i][2 + 2 * j]) * k; return o; } t -= d; } return null; }
  void colossusTimer(World S, double dt, Game.Input in) {
    if (!(EVERYWHERE || S.pit) || S.over) { idleT = 0; return; }
    if (in != null && in.dirIn != 0) idleT = 0; else idleT += dt;
    if (idleT >= IDLE_SEC && !has(COLOSSUS) && S.player != null && !S.player.sunk) { idleT = 0; Sp sp = find("colossus"); Body p = S.player; Animal a = spawn(S, sp, p.x + (RNG.nextBoolean() ? 700 : -700), S.surfaceY(p.x) + 8900); a.st = ST_LURK; a.target = p; a.b.heading = -Math.PI / 2; a.fade = 1; a.age = 0; a.b.turnRate = 0.7; S.say("Something enormous is rising from the deep..."); }
  }
  boolean has(int cls) { for (Animal a : animals) if (a.sp.cls == cls && !a.dead) return true; return false; }
  void colossus(World S, Animal a, double dt) {
    Beast b = a.b; Sp sp = a.sp; Body tg = (Body) a.target; a.stT -= dt; double sy = S.surfaceY(b.x);
    if (a.st != ST_AMBUSH && a.st != ST_RETREAT && (tg == null || tg.sunk || tg.debris || tg.dead)) { a.st = ST_RETREAT; a.stT = 14; }
    switch (a.st) {
      case ST_LURK: { a.tx = tg.x + tg.vx * 2.5; a.ty = sy + 8800; double dx = a.tx - b.x; a.spd = clamp(Math.abs(dx) * 0.6 + Math.abs(tg.vx) * 1.2, sp.cruise, 330); a.steer = 0; a.mouth = -0.8;
        if (Math.abs(tg.x - b.x) < 220 || a.age > 90) { double[] h = hull.get(tg); double keel = SEA + (h != null ? h[1] : 0); a.st = ST_AMBUSH; a.scripted = true; a.ambushDone = false; a.repickT = 0; a.oy = keel; a.ox = Math.max(0, b.y - keel); a.hp = Math.max(3, Math.min(9, a.ox / 1000)); } break; }
      case ST_AMBUSH: { a.repickT += dt; double bw = sp.len * 0.14, T0 = a.hp, t2 = a.repickT - T0, rise, mouth, steer, pit; int ph;
        if (t2 < 0) { double u = ease(a.repickT / T0, 0); rise = (-a.ox / bw) * (1 - u) + (-1.3) * u; mouth = -0.8; steer = 0.02; pit = 1.5; ph = 0; }       // up out of the dark, straight at the keel
        else { double[] p = pose(t2 / TS); if (p == null) { a.scripted = false; a.st = ST_RETREAT; a.stT = 20; b.heading = -1.2; b.speed = 40; a.target = null; break; } ph = (int) p[0] + 1; mouth = p[1]; steer = p[2]; rise = p[3]; pit = p[4]; }
        if (ph < 4 && tg != null && !tg.dead) { double[] h = hull.get(tg); a.tx = tg.x; a.oy = SEA + (h != null ? h[1] : 0); }
        b.x += (a.tx - b.x) * Math.min(1, dt * 3); if (a.repickT < 0.05) b.x = b.x; b.y = a.oy - rise * bw; b.heading = -pit; b.facing = 1; b.speed = 0; a.mouth = mouth; a.steer = steer; a.pitch = pit; a.rise = rise;
        if (ph >= 4 && !a.ambushDone && tg != null) { a.ambushDone = true; swallow(S, a, tg); }
        break; }
      case ST_RETREAT: { a.tx = b.x + 800; a.ty = sy + 10500; a.spd = sp.cruise * 2; a.mouth = -1; if (a.stT <= 0 || b.y > sy + 9500) a.dead = true; break; }
      default: a.st = ST_LURK;
    }
    move(S, a, dt);
  }
  /** the whole ship goes: every sailor aboard, every plank. The shattered bits come back out of the mouth when the jaws shut */
  void swallow(World S, Animal a, Body tgt) {
    Beast b = a.b; stats[5]++; double tx = tgt.x, ty = tgt.y; double mx = b.x, my = b.y;
    if (tgt.squad != null) for (Crew c : new ArrayList<>(tgt.squad.everyone())) if (!c.dead() && !c.inWater) c.ballKill();
    // the jaws crush the ship where it lies: every block becomes a loose piece of its own shape; about 40 % stay in the mouth (they drift, then tumble out as it closes and sinks), the rest are thrown out and up, some far into the sky
    ArrayList<Object[]> bits = new ArrayList<>(); for (Body.Blk bl : tgt.blocks) { if (!bl.alive) continue; double[][] P = tgt.worldPts(bl); double[] g = Geo.polyCentroid(P); bits.add(new Object[] { P, g, Math.sqrt(Math.abs(bl.area)) }); }
    tgt.sunk = true; tgt.dead = true; if (tgt.player && !S.over) Combat.endRun("sunk"); tgt.blocks.clear();
    int step = Math.max(1, bits.size() / 150), made = 0;
    for (int i = 0; i < bits.size() && S.spl.size() < Break.SPL_MAX - 10; i += step) {
      Object[] bt = bits.get(i); double[][] P = (double[][]) bt[0]; double[] g = (double[]) bt[1]; World.Splinter q = new World.Splinter();
      q.poly = new double[P.length][]; for (int k = 0; k < P.length; k++) q.poly[k] = new double[] { P[k][0] - g[0], P[k][1] - g[1] };
      q.x = g[0]; q.y = g[1]; q.rot = 0; q.t = 0; q.hit = true; q.drag = 0; q.col = new double[] { 120, 85, 50 }; q.edge = new double[] { 190, 160, 110 };
      boolean fly = RNG.nextDouble() < 0.6; double dx = g[0] - mx, an, big = fly ? (RNG.nextDouble() < 0.15 ? 4.5 : 2.5) : 1.5; for (double[] pt : q.poly) { pt[0] *= big; pt[1] *= big; }       // each piece stands for a clump of timber
      if (fly) { an = -Math.PI / 2 + clamp(dx / 900, -1, 1) * 0.9 + r(-0.7, 0.7); double v = RNG.nextDouble() < 0.3 ? r(2200, 3300) : r(900, 2200); q.vx = Math.cos(an) * v; q.vy = Math.sin(an) * v; q.w = r(-12, 12); q.life = 16; }
      else { q.vx = r(-160, 160); q.vy = r(-120, 40); q.w = r(-2, 2); q.life = 16; }
      S.spl.add(q); made++; }
    Splash.piece(S, mx, S.surfaceY(mx), 0, 1400, a.sp.len * a.sp.girth, a.sp.len * 0.1, true); Splash.wave(S, mx, 240, true); S.say("The Colossus' jaws shut: the ship is gone.");
  }

  // ------------------------------------------------------------------ things that fall into the sea
  /** a land animal, a crate or anything else drops from (x, y): it splashes, paddles toward the nearest hull if it can swim, and sinks if it cannot */
  public void drop(String kind, double x, double y, double vx, double vy, double size, boolean swims) { Faller f = new Faller(); f.kind = kind; f.x = x; f.y = y; f.vx = vx; f.vy = vy; f.size = size; f.swims = swims; fallers.add(f); }
  boolean fall(World S, Faller f, double dt) {
    double sy = S.surfaceY(f.x); f.t += dt;
    if (!f.in) { f.vy += G * dt; f.x += f.vx * dt; f.y += f.vy * dt; if (f.y >= S.surfaceY(f.x) && f.vy > 0) { f.in = true; Splash.piece(S, f.x, S.surfaceY(f.x), f.vx, f.vy, Math.max(1, f.size * 0.5), f.size, true); stats[6]++; f.t = 0; f.vx *= 0.2; }
      return f.t < 30; }
    if (f.gone) return false;
    if (f.swims && f.t < 40) { Body nb = nearestShip(S, f.x, f.y); f.y = sy + Math.sin(S.t * 3 + f.x) * 1.2; if (nb != null) { double[] h = hull.get(nb); double dx = nb.x - f.x; if (h != null && Math.abs(dx) < h[0] * 0.9) { f.saved = true; return false; } f.x += Math.signum(dx) * Math.min(Math.abs(dx), 26 * dt); } if (RNG.nextDouble() < dt * 2.5 && S.foams.size() < 48) S.foams.add(new double[] { f.x, sy, 0.3, 20 }); }
    else { f.depth += 18 * dt; f.y = sy + f.depth; if (f.depth > 400) return false; }
    return true;
  }
}
