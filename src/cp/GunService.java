package cp;

import java.util.*;
import cp.Data.*;

/** Serving the guns with a crew: a gun that has fired stays empty until sailors bring a shot and load it; racks beside the guns are kept filled from the shot locker.
 *  Jobs (all walking on the ship's nav graph, every member of the team must arrive before a step goes on):
 *    LOAD   fetch a shot (from a rack beside the gun, a pile on the floor, or else from the shot locker - far and slow), carry it to the gun, ram it home -> gun.loaded
 *    REFILL fetch shot from the locker, carry them to a rack beside a gun (or drop them on the floor for chain shot)
 *  A team is as big as the shot needs (GunCrew.haulTeam to carry it, GunCrew.serveCrew to load it). Animations are placeholders (A_GRAB, A_CARRY, A_HAUL, A_LOAD). */
public final class GunService {
  public static final class Job { double far;
    public Body.Gun gun; public int kind, n = 1, rackI = -1, src, dst, step; public double kg, t; public boolean refill, dead, floor, aim; public final ArrayList<Crew> team = new ArrayList<>();
    public boolean fromLocker;
    public double grabT() { return 0.9 + kg / 40; }
    public double actT() { return refill ? 0.8 : Crew.craneGun(gun) ? 10 + kg / 8 : 1.4 + kg / 50; }       // a shot hoisted by the crane is a slow job: sling, wind, swing, lower (about 14 s for a Mallet shell, over 40 s for a Rodman's)
    public double faceX(Crew c, Squad sq) { double[] p = sq.nav.nodes.get(step <= 1 ? src : dst); return p[0]; }
  }
  final Squad sq; public final ArrayList<Job> jobs = new ArrayList<>(); double T; public static int loads, refills, lockerLoads, aims;
  public boolean enabled = true;
  public GunService(Squad sq) { this.sq = sq; }

  boolean active() { return enabled && sq.body != null && sq.body.idz != null && World.S != null && sq.body.player && !sq.crew.isEmpty(); }

  public int lockerNode() {
    Body b = sq.body; Body.Batt bt = null; for (Body.Batt r : b.batts) if ("shot".equals(r.kind)) { bt = r; break; }
    if (bt == null) { int m = sq.magazineNode(); if (m >= 0) return m;
      int low = -1; double ly = -1e18; for (int i = 0; i < sq.nav.nodes.size(); i++) { if (!sq.nav.reach[i]) continue; double[] p = sq.nav.nodes.get(i); if (p[2] != Nav.K_STAIR && p[1] > ly) { ly = p[1]; low = i; } }   // no shot store at all: the hold, the lowest floor
      return low; }
    int best = -1; double bd = 1e18;
    for (int i = 0; i < sq.nav.nodes.size(); i++) { if (!sq.nav.reach[i]) continue; double[] p = sq.nav.nodes.get(i); if (p[2] == Nav.K_STAIR) continue;
      double dx = Math.max(Math.max(bt.x0 - p[0], 0), p[0] - bt.x1), dy = Math.max(Math.max(bt.y0 - p[1], 0), p[1] - bt.y1), dd = Math.hypot(dx, dy); if (dd < bd) { bd = dd; best = i; } }
    return bd < 120 ? best : -1;
  }
  /** the special guns have their own way of being served (animation names "rodman_ram", ...) */
  public static String keyOf(Body.Gun g) { if (g == null || g.type < 0 || g.type >= Data.CANNONS.length || Data.CANNONS[g.type] == null) return null; Data.Cannon c = Data.CANNONS[g.type]; return c.look != null ? c.look : c.name.startsWith("Basilisk") || c.name.startsWith("Queen Elizabeth") ? "basilisk" : c.name.startsWith("36-pounder") ? "heavy" : null; }
  /** the node a gun is served from: the nearest one the crew can actually walk to (the main piece of the ship), not a stray stair end or a cut-off pocket near the gun */
  public int gunNode(Body.Gun g) {
    int mc = sq.mainComp(), best = -1; double bd = 110 * 110, bs = 1e18;
    for (int i = 0; i < sq.nav.nodes.size(); i++) { if (sq.comp[i] != mc || (sq.nav.hole != null && sq.nav.hole[i])) continue; double[] p = sq.nav.nodes.get(i); double dx = p[0] - g.mx, dy = p[1] - (g.my + 10), dd = dx * dx + dy * dy; if (dd >= bd) continue; double sc = dd + (p[2] == Nav.K_STAIR ? 900 : 0); if (sc < bs) { bs = sc; best = i; } }
    return best >= 0 ? best : sq.nav.nearest(g.mx, g.my + 10, 70);
  }
  /** the rack of the right sort within reach of a gun (or -1); mustHave: only one that holds shot of this kind */
  public int rackFor(Body.Gun g, GunCrew.Home h, int kind, boolean mustHave) {
    Design dz = sq.body.idz; Loose lo = sq.loose; if (dz == null || lo == null) return -1; int best = -1; double bd = 1e18;
    for (int i = 0; i < dz.furn.size() && i < lo.nf; i++) { Design.Furn f = dz.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null || t.slots <= 0) continue;
      boolean bar = Furniture.barRack(t); if (bar != (h == GunCrew.Home.BAR_RACK) || lo.fm[i] != Loose.REST) continue;
      double d = Math.abs(f.x - g.mx) + 2 * Math.abs(f.y - g.my) * 0.5; if (Math.abs(f.x - g.mx) > 150 || Math.abs(f.y - g.my) > 60) continue;
      if (mustHave ? !(lo.rackN[i] > 0 && lo.rackKind[i] == kind) : !(lo.rackN[i] < t.slots && (lo.rackN[i] == 0 || lo.rackKind[i] == kind))) continue;
      if (d < bd) { bd = d; best = i; } }
    return best;
  }
  public int rackNode(int fi) { Design.Furn f = sq.body.idz.furn.get(fi); return sq.nav.nearest(f.x, f.y, 60); }
  boolean busyRack(int fi) { for (Job j : jobs) if (j.rackI == fi) return true; return false; }
  public int shotIdx(Body.Gun g) { World S = World.S; int sel = g.lastAmmo >= 0 ? g.lastAmmo : 0; return Combat.pickAmmo(g, sel, S.inv); }

  final HashMap<Body.Gun, Double> starve = new HashMap<>();   // how long a gun's load has waited for enough free hands
  boolean idleCrew(Crew c) { return c.canServe(); }
  /** the n sailors nearest to a node on its walkable piece, or null if there are not enough idle ones */
  public ArrayList<Crew> recruit(int node, int n) {
    ArrayList<Crew> l = new ArrayList<>(); if (node < 0) return null; double[] np = sq.nav.nodes.get(node);
    for (Crew c : sq.crew) { if (!idleCrew(c)) continue; int h = c.here(); if (h < 0 || sq.comp[h] != sq.comp[node]) continue; l.add(c); }
    if (sq.gunBest > 0) { ArrayList<Crew> all = new ArrayList<>(sq.crew); all.removeIf(c -> c.dead()); all.sort(Comparator.comparingDouble((Crew c) -> -(c.sailor != null ? c.sailor.skill() : 0))); HashSet<Crew> top = new HashSet<>(all.subList(0, Math.min(sq.gunBest, all.size()))); ArrayList<Crew> pick = new ArrayList<>(); for (Crew c : l) if (top.contains(c)) pick.add(c); if (pick.size() >= n) l = pick; }      // the captain named the best gunners: they are called first
    l.sort(Comparator.comparingDouble(c -> Math.abs(c.x - np[0]) + 2 * Math.abs(c.y - np[1])));
    return l.size() < n ? null : new ArrayList<>(l.subList(0, n));
  }
  void start(Job j, ArrayList<Crew> team) { j.team.addAll(team); j.step = 0; j.t = 0; jobs.add(j); int r = 0; for (Crew c : team) { c.startGun(j, j.src); c.gunRole = r++; } }

  public void update(double dt) {
    if (!active()) { if (!jobs.isEmpty()) for (Job j : new ArrayList<>(jobs)) abort(j); return; }
    World S = World.S; Body b = sq.body;
    for (Body.Gun g : b.cannons) { if (!g.alive) continue; if (!g.svc) { g.svc = true; g.loaded = true; } }
    // hold a gun that is empty: it cannot fire until a crew has loaded it
    for (Body.Gun g : b.cannons) if (g.svc && !g.loaded && g.cd < 0.3) g.cd = 0.3;
    for (Body.Gun g : b.cannons) if (g.alive) { if (!Crew.craneGun(g)) continue;        // the shell crane: hoisted while a crew is working a load on this gun, lowered otherwise
      Job w = null; for (Job j : jobs) if (j.gun == g && !j.aim && !j.refill && j.step == 3) w = j;
      if (w != null) g.crane = Crew.liftPhase(w.t / w.actT());            // the crane works with the loading: the crew haul the fall, the jib swings the shell over the muzzle, lowers it in, the sling is hauled out
      else if (g.crane > 0 && g.crane < 1) g.crane = Math.min(1, g.crane + 0.5 * dt); }
    for (Job j : new ArrayList<>(jobs)) stepJob(j, dt);
    T -= dt; if (T > 0) return; T = 0.4;
    aimJobs(true, true);                                                // a loaded gun with a volley waiting for it is turned first
    // loads next (only while an enemy is near enough to matter: further off the crews stand easy)
    boolean easy = World.S != null && sq.body == World.S.player && sq.checkAimT <= 0 && !Game.prepZone(World.S, sq.body);
    for (Body.Gun g : b.cannons) {
      if (easy || !g.alive || g.loaded || off(g) || hasJob(g, false)) continue; int ii = shotIdx(g); if (ii < 0 || S.inv[ii] <= 0) continue;
      Cannon ct = Data.CANNONS[g.type]; Ammo am = Data.AMMO_ITEMS[ii]; if (ct.shell == null && !Data.accepts(ct, am)) continue;
      double kg = GunCrew.shotKg(ct, am); int kind = GunCrew.kindOf(am); GunCrew.Home h = GunCrew.home(kind, kg); int gn = gunNode(g); if (gn < 0) continue;
      Job j = new Job(); j.gun = g; j.kind = kind; j.kg = kg; j.dst = gn; int need = Math.max(GunCrew.haulTeam(kg), GunCrew.serveCrew(kg));
      int ri = (h == GunCrew.Home.RACK || h == GunCrew.Home.BAR_RACK) ? rackFor(g, h, kind, true) : -1;
      if (ri >= 0) { j.rackI = ri; j.src = rackNode(ri); }
      else if (h == GunCrew.Home.FLOOR && g.pile > 0 && g.pileKind == kind) { j.floor = true; j.src = gn; }
      else { j.fromLocker = true; j.src = lockerNode(); if (j.src < 0) continue; }
      if (j.src < 0) continue; ArrayList<Crew> team = recruit(gn, need); if (team == null) { double w = starve.merge(g, 0.4, Double::sum); if (w > 8) for (int m = need - 1; team == null && m >= Math.max(1, need / 4); m--) team = recruit(gn, m); } if (team != null) starve.remove(g);       // too few free hands for a heavy shot: a smaller crew does it, slower, rather than nobody (a Rodman shot wants 8 men)
      if (team == null) continue; j.n = need; start(j, team);
    }
    aimJobs(true, false); aimJobs(false, false);                        // then loading comes before turning barrels: the free sailors aim
    // keep the racks beside the guns filled, with the sailors who have nothing to load
    int lk = lockerNode(); if (lk < 0) return;
    for (Body.Gun g : b.cannons) {
      if (!g.alive || hasJob(g, true)) continue; int ii = shotIdx(g); if (ii < 0) continue; Ammo am = Data.AMMO_ITEMS[ii]; Cannon ct = Data.CANNONS[g.type]; if (ct.shell == null && !Data.accepts(ct, am)) continue;
      double kg = GunCrew.shotKg(ct, am); int kind = GunCrew.kindOf(am); GunCrew.Home h = GunCrew.home(kind, kg); if (h == GunCrew.Home.LOCKER) continue;
      int stock = S.inv[ii] - racked(kind); if (stock <= 0) continue;
      Job j = new Job(); j.refill = true; j.gun = g; j.kind = kind; j.kg = kg; j.src = lk; int trip = kg <= 6 ? 4 : kg <= GunCrew.CARRY ? 2 : 1; j.n = Math.min(trip, stock);
      if (h == GunCrew.Home.FLOOR) { if (g.pile >= 6 || g.pile > 0 && g.pileKind != kind) continue; j.floor = true; j.dst = gunNode(g); j.n = Math.min(j.n, 6 - g.pile); }
      else { int ri = rackFor(g, h, kind, false); if (ri < 0 || busyRack(ri)) continue; j.rackI = ri; j.dst = rackNode(ri); j.n = Math.min(j.n, Furniture.of(sq.body.idz.furn.get(ri).t).slots - sq.loose.rackN[ri]); }
      if (j.dst < 0 || j.n <= 0) continue; ArrayList<Crew> team = recruit(j.dst, GunCrew.haulTeam(kg)); if (team == null) continue;
      int free = 0; for (Crew c : sq.crew) if (idleCrew(c)) free++; if (free - team.size() < 1) continue;                                  // keep at least one sailor free for the guns
      start(j, team);
    }
  }
  int racked(int kind) { int n = 0; Loose lo = sq.loose; if (lo != null) for (int i = 0; i < lo.nf; i++) if (lo.rackKind[i] == kind) n += lo.rackN[i]; for (Body.Gun g : sq.body.cannons) if (g.pileKind == kind) n += g.pile; return n; }
  boolean hasJob(Body.Gun g, boolean refill) { for (Job j : jobs) if (j.gun == g && j.refill == refill && !j.aim) return true; return false; }
  boolean hasAim(Body.Gun g) { for (Job j : jobs) if (j.gun == g && j.aim) return true; return false; }
  /** how many sailors it takes to turn this barrel by hand */
  public static int aimTeam(Body.Gun g) { Data.Cannon ct = Data.CANNONS[g.type]; String k = keyOf(g); if ("rodman".equals(k)) return 4; if ("mallet".equals(k) || ct.screw) return 3; if ("jaivana".equals(k)) return 2; if ("basilisk".equals(k)) return 3;
    Data.Ammo am = Data.AMMO_ITEMS[Math.max(0, Math.min(Data.AMMO_ITEMS.length - 1, g.lastAmmo))]; return GunCrew.serveCrew(GunCrew.shotKg(ct, Data.shotFor(ct, am))); }
  /** degrees per second a full team turns the barrel: small guns swing quickly, the heavy ones crawl */
  public static double aimRate(Body.Gun g) { Data.Cannon ct = Data.CANNONS[g.type]; Data.Ammo am = Data.AMMO_ITEMS[Math.max(0, Math.min(Data.AMMO_ITEMS.length - 1, g.lastAmmo))]; double kg = GunCrew.shotKg(ct, Data.shotFor(ct, am)); return Math.max(2.5, Math.min(60, 60 / (1 + kg / 12))); }
  boolean off(Body.Gun g) { return g.off || World.S != null && g.type >= 0 && g.type < World.S.gunOff.length && sq.body == World.S.player && World.S.gunOff[g.type]; }
  boolean needsAim(Body.Gun g) { return g.alive && !off(g) && g.svc && !Double.isNaN(g.want) && Math.abs(g.aim - g.want) > Game.AIM_TOL * 0.75 && !hasAim(g); }
  /** a Mallet or Rodman with its shot on the crane is not turned: the shot would be sheared off against the muzzle */
  boolean craneBusy(Body.Gun g) { if (!Crew.craneGun(g)) return false; for (Job j : jobs) if (j.gun == g && !j.aim && !j.refill && j.step == 3) return true; return g.crane > 0 && g.crane < 1; }
  void aimJobs(boolean loaded, boolean waiting) {
    int busy = 0; for (Job j : jobs) if (j.aim) busy += j.team.size(); int cap = Math.max(1, (int) Math.round(sq.crew.size() * sq.gunShare));      // at most half the crew is turning barrels: the rest keeps the guns loaded
    for (Body.Gun g : sq.body.cannons) { if (g.loaded != loaded || !needsAim(g) || waiting && g.queued < 0 || craneBusy(g)) continue; int gn = gunNode(g); if (gn < 0) continue; int need = aimTeam(g); if (busy >= cap) break;
      ArrayList<Crew> team = recruit(gn, need); if (team == null) { if (need > 1) team = recruit(gn, 1); if (team == null) continue; }
      busy += team.size();
      Job j = new Job(); j.aim = true; j.gun = g; j.src = gn; j.dst = gn; j.n = need; start(j, team); }
  }

  /** a crane's load hangs plumb while the ship leans and rolls: the crew take longer to line the shell up with the muzzle */
  double cranePace(Job j) { if (j.refill || j.aim || !Crew.craneGun(j.gun)) return 1; double heel = Math.abs(Math.tan(Math.toRadians(j.gun.base))), roll = Math.min(2, Math.abs(sq.loose.alphaNow) * 0.15); return 1 / (1 + 3 * heel + roll); }
  void abort(Job j) { j.dead = true; jobs.remove(j); for (Crew c : j.team) if (c.job == j) c.endGun(); }
  void stepJob(Job j, double dt) {
    for (Crew c : j.team) if (c.dead() || c.job != j || c.mode != Crew.M_GUN) { abort(j); return; }
    if (!j.gun.alive || off(j.gun) && !j.refill) { abort(j); return; }
    boolean all = true; for (Crew c : j.team) if (c.moving()) all = false;
    switch (j.step) {
      case 0: if (all) { j.step = j.aim ? 3 : 1; j.t = 0; } break;
      case 1: if (!all) break; j.t += dt; if (j.t < j.grabT()) break;
        World S = World.S; Loose lo = sq.loose;
        if (j.refill) { if (S.inv[invIdx(j)] <= 0) { abort(j); return; } }                                                // locker lends the shot
        else if (j.rackI >= 0) { if (lo.rackN[j.rackI] <= 0) { abort(j); return; } lo.rackN[j.rackI]--; if (lo.rackN[j.rackI] == 0) lo.rackKind[j.rackI] = -1; }
        else if (j.floor) { if (j.gun.pile <= 0) { abort(j); return; } j.gun.pile--; if (j.gun.pile == 0) j.gun.pileKind = -1; }
        for (Crew c : j.team) c.carryOn(j.kind); j.step = 2; j.t = 0; for (Crew c : j.team) c.goTo(j.dst); break;
      case 2: if (all) { j.step = 3; j.t = 0; } break;
      case 3: if (!all) break;
        { Body.Gun g0 = j.gun; double reach = Math.max(60, Data.CANNONS[g0.type].len * 0.9); boolean near = true; for (Crew c : j.team) if (Math.abs(c.x - g0.mx) > reach || Math.abs(c.y - g0.my) > 90) near = false;       // the work is done beside the gun: a crew that stopped short (no way through, or sent to the wrong floor) does nothing, and gives up after a while
          if (!near) { j.far += dt; if (j.far > 4) { abort(j); return; } for (Crew c : j.team) if (!c.moving()) c.goTo(j.src < 0 ? j.dst : (j.aim ? j.dst : j.dst)); break; } j.far = 0; }
        if (j.aim) {                                                                     // turn the barrel: the team's speed, the whole team's worth only when it is all there
          Body.Gun g = j.gun; double d = g.want - g.aim, r = aimRate(g) * Math.min(1.0, (double) j.team.size() / Math.max(1, j.n)) * dt; double sp = 0; for (Crew c : j.team) sp += c.endurance(); r *= sp / j.team.size(); double sk = 0; for (Crew c : j.team) sk += c.skill; g.aimSkill = sk / j.team.size();      // the crew's skill decides how well they work the angle out
          if (Double.isNaN(g.want)) { j.t += dt; if (j.t > 0.6) { aims++; jobs.remove(j); for (Crew c : j.team) c.endGun(); } break; }
          boolean flip = Math.cos(Math.toRadians(g.want)) * Math.cos(Math.toRadians(g.aim)) < 0;        // the target is on the other side: the whole gun has to be turned round, the barrel narrows to nothing and comes back the other way
          double turn = r * 0.5;                                                                          // swinging a whole carriage is much slower than raising a barrel
          if (flip) { g.phi += turn; j.t = 0; if (g.phi >= 180) { g.phi = 0; g.aim = -180 - g.aim; } break; }
          if (g.phi > 0) { g.phi = Math.max(0, g.phi - turn); j.t = 0; break; }                           // the target came back to this side: turn back
          double step = Data.CANNONS[g.type].estep;
          if (Math.abs(d) <= (step > 0 ? step * 0.5 : r) + 1e-9) { g.aim = g.want; j.t += dt; if (j.t > 0.6) { aims++; jobs.remove(j); for (Crew c : j.team) c.endGun(); } }
          else if (step > 0) { g.stepAcc += r; while (g.stepAcc >= step && Math.abs(g.want - g.aim) > step * 0.5) { g.aim += Math.signum(d) * step; g.stepAcc -= step; } j.t = 0; }      // a quoin or a ratchet: the barrel jumps a notch at a time
          else { g.aim += Math.signum(d) * r; j.t = 0; }
          break; }
        j.t += dt * cranePace(j) * (j.refill ? 1 : Math.min(1.0, (double) j.team.size() / Math.max(1, j.n))); if (j.t < j.actT()) break;
        if (j.refill) { Loose lo2 = sq.loose; if (j.floor) { j.gun.pile += j.n; j.gun.pileKind = j.kind; } else { lo2.rackN[j.rackI] += j.n; lo2.rackKind[j.rackI] = j.kind; } refills++; }
        else { j.gun.loaded = true; loads++; if (j.fromLocker) lockerLoads++; }
        jobs.remove(j); for (Crew c : j.team) c.endGun(); break;
    }
  }
  int invIdx(Job j) { World S = World.S; for (int i = 0; i < Data.AMMO_ITEMS.length; i++) if (GunCrew.kindOf(Data.AMMO_ITEMS[i]) == j.kind && S.inv[i] > 0) return i; return 0; }
}
