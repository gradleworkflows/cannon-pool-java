package cp;

import cp.draw.CrewRig; import cp.draw.CrewAnim;
import java.util.*;

/** One sailor. Position = feet, in the ship's design coordinates. A small brain: sleep in the bunk; at the alarm walk (stairs included) to the top deck and stand about;
 *  the few on watch wander the lower decks; with an enemy squad near, pick a target, close in to the range the weapon suits and fight; flee when badly hurt.
 *  The weapon state (bare hands, sword, sword and pistol, pistol only) picks the attacks and the animation. */
public final class Crew {
  public static final int M_SLEEP = 0, M_MUSTER = 1, M_STAND = 2, M_WATCH = 3, M_FIGHT = 4, M_FLEE = 5, M_RETURN = 6, M_DEAD = 7, M_WATER = 8, M_RAID = 9, M_FIRE = 10, M_KEG = 11, M_PLAYER = 12, M_SEAT = 13, M_SIT = 14, M_GUN = 15, M_COOK = 16, M_CARE = 17, M_PLUG = 18, M_SAIL = 19;
  public static final double WALK = 34, RUN = 62, STAIR = 24;
  /** all the distances below were tuned for a 27 px sailor: K scales them to the sailor's real height */
  public static double K() { return Nav.CREW_PX / 27.0; }
  public Squad sq; public final Squad home; public final int id, fig; public Roster.Sailor sailor; public Weapon main, off; public CrewAnim.Style style = CrewAnim.style(null, null); public double labor, rest; public int mode = M_SLEEP, act = CrewAnim.A_IDLE;
  public Object pup; /** the fencing body's skeleton as last drawn (figure space), where its origin was, and when: a ragdoll starts from it */ public double[][] pupPts; public double pupOx, pupOy; public long pupT; /** balance of a fencer: 1 steady .. 0 he goes down */ public double bal = 1; public int falls; public double stX, x, y, face = 1, hp = 100, maxHp = 100, phase, actT, u, flash, deadT;
  public final CrewAnim.State rig = new CrewAnim.State(); public final double[] J = new double[CrewAnim.N];
  public boolean onTop, climbing, jumping;
  /** stamina 0..1 (hard labour tires; rest brings it back); the burning place this sailor is dealing with */
  public double stam = 1; public Body.Fire fireF; boolean fireSand; int fireNode = -1; double sandT; boolean sandPaid;
  // overboard: world position in the water, the one roll made at the splash (doomed ones sink after a second), how deep
  public double wx, wy, wvy, sinkT, depth, dodgeT, supT, abT = -1; public boolean inWater, rolled, doom, gone, rising, doomUp; /** seconds in the water since the splash; the strength-failing countdown (he is going under when it ends) */ public double swimT, fade; /** tests: scales the minute's drowning chance */ public static double DROWN_SCALE = 1; public Combat.Ball dodgeBall; double dodgeAge; public HashSet<Object> seenBy = null;
  final int bedNode; final double bedX, bedY; final int tier;
  // brain
  public int[] path = new int[0]; public int pi; public int dest = -1; double wait, repath, wakeAt, think, coolT, blockT, hitT, reloadT, skill, courage; boolean loaded = true, runs, watch, hitDone; public Crew tgt; public CrewAnim.Atk atk;
  public Crew(Squad sq, int id, int bedNode, Design.Bed bed, int tier, Roster.Sailor sailor) {
    this.sq = sq; this.home = sq; this.sailor = sailor; this.id = id; this.bedNode = bedNode; this.bedX = bed.x; this.bedY = bed.y; this.tier = tier; x = bed.x; y = bed.y; face = bed.flip ? -1 : 1;
    Random r = sq.rnd; fig = sailor != null ? sailor.fig : r.nextInt(40); skill = 0.45 + 0.55 * (sailor != null ? sailor.skill() : r.nextDouble());
    if (sailor != null) arm(sailor.mainW(), sailor.offW()); courage = 0.25 + 0.75 * r.nextDouble(); wakeAt = r.nextDouble() * 3; if (sailor != null && sailor.id >= 0) { maxHp = 100 * sailor.vigor(); hp = maxHp; }   // the hungry are weaker
  }
  /** the captain: the one sailor the player walks. He has no bunk; he stands on the walkable graph at `node` and is moved by playerUpdate. */
  public Crew(Squad sq, int node) {
    this.sq = sq; this.home = sq; this.sailor = null; this.id = 900; this.bedNode = node; double[] p = sq.nav.nodes.get(node); this.bedX = p[0]; this.bedY = p[1]; this.tier = 0; x = p[0]; y = p[1]; face = 1;
    fig = CAPTAIN_FIG; skill = 0.9; courage = 1; mode = M_PLAYER; pn = node; maxHp = 100; hp = 100; Weapon sw = Weapon.get("arming"); if (sw != null) arm(sw, null); idle();
  }
  public static int CAPTAIN_FIG = 3;
  // ------------------------------------------------------------------ the captain (player controlled)
  public int pn = -1, ea = -1, eb = -1; public double es; public boolean helmLock; double pAtkCool;
  /** the captain's way of moving: 0 on the walking map, 1 on a ratline, 2 on the outside of the hull (with the boarding bill), 3 jumping or falling */
  public int pm; public boolean jumpReq; public Body.RopeRt lad; public double ladS;
  public static final double FALL_SAFE = 70, FALL_DMG = 0.8; public static double DROP_DECK = 0.6;   // DROP_DECK: the chance that a sailor whose floor broke lands on the deck below (when there is one) instead of going through to the sea
  public String lastFall = "";
  /** tests: stand him on a node */
  public void settleForTest(int node) { settle(node); }
  /** what the captain's painted poses need (CaptainSprite) */
  public double getT, hitAge = 9, blockAge = 9, hitPrev, blockPrev; public double sHitAge() { return hitAge; } public double sBlockAge() { return blockAge; } public int sAct() { return getT > 0 ? CrewAnim.A_GETUP : act; } public double sU() { return getT > 0 ? 1 - getT : u; } public double sPhase() { return phase; } public double sVy() { return vy; } public int sPm() { return pm; } public boolean sRun() { return runs; }
  public String sAtk() { return atk == null || atk.name == null ? "" : atk.name; }
  public void settle(int node) { double[] p = sq.nav.nodes.get(node); pn = node; x = p[0]; y = p[1]; ea = eb = -1; pm = 0; climbing = false; jumping = false; lad = null; act = CrewAnim.A_IDLE; }
  // ---------------------------------------------------------------- jumping, ledges and ratlines (the captain; the crew can use the same later)
  public static final double JUMP_V = 310, HAND_UP = 46, BODY_H = 43;
  /** the physical body: set when the sailor is dead on a ship, or knocked down; then the ragdoll moves him and draws him */
  public Ragdoll rd; public double rdT, rdSlow; public boolean rdAlive; public double kickVx, kickVy;
  public double tilt; public Body.RopeRt lastRat; public double ratIgn; public double vx, vy, peakY, noGrabT, lx, ly, hangUp; public int lside; Squad.Seg lseg; public boolean crouch;
  /** what he carries in his hands, kg (the weapons) */
  public double carryKg() { double m = 0; if (main != null) m += Tissue.massKg(main); if (off != null && off != main) m += Tissue.massKg(off); return m; }
  /** how much the weapons hold him back (0..0.4): a heavy two-hander held ready is hard to leap or climb with; a strong man minds it less */
  public double carryF() { boolean two = main != null && main.hands == 2; return Math.min(0.4, (0.05 * carryKg() + (two && fOn ? 0.08 : 0)) / Math.sqrt(str())); }
  /** the take-off speed of a jump (px/s): his own leg, less what he carries */
  public double jumpV() { return JUMP_V * (1 - carryF()) * Math.min(1.1, Math.pow(str(), 0.08)); }
  /** leave the floor: a jump (v0 > 0) or a step off an edge (v0 = 0) */
  void takeoff(double dx, boolean run, double v0) {
    ea = eb = -1; pm = 3; vy = -v0; vx = dx * (run ? RUN : WALK) * K() * 1.1; peakY = y; jumping = true; climbing = false; atk = null; act = CrewAnim.A_JUMP; actT = 0; u = 0; noGrabT = 0.12; lad = null; if (dx != 0) face = dx > 0 ? 1 : -1; if (v0 == 0) x += dx * 5;   // stepped off an end: clear of the floor line he left
  }
  /** the end of this floor line is a hull door in that direction */
  boolean doorAhead(int n, double dx) { double[] q = sq.nav.nodes.get(n); if (!sq.endNode(n, dx)) return false; for (Design.HDoor k : sq.nav.d.hdoors) if (k.face == (dx > 0 ? 1 : -1) && Math.abs(k.y - q[1]) < 6 && Math.abs(k.x - q[0]) < 34) return true; return false; }
  /** is the point open air or ship's inside (not inside the planking of the hull): he cannot fly through the hull's sides */
  boolean openAt(double px, double py) {
    Design d = sq.nav.d; if (d.doorOpen(px, py)) return true; for (Block bl : d.blocks) if (Geo.pointInPolyAny(bl.pts, px, py)) return true;
    double[] t = Interior.topAt(d, px); if (t != null) return py < t[0] - 2;
    double bd = 1e18, ty = 0; for (int n : sq.top) { double[] q = sq.nav.nodes.get(n); double dd = Math.abs(q[0] - px); if (dd < bd) { bd = dd; ty = q[1]; } } return py < ty - 2;
  }
  /** inside the outline of the hull (any block) */
  public boolean inHull(double px, double py) { for (Block bl : sq.nav.d.blocks) if (Geo.pointInPolyAny(bl.pts, px, py)) return true; return false; }
  /** a way through the hull's wall at this point: a hull door, or a stretch of the wall left open (castle openings) */
  public boolean wallGap(double px, double py) {
    Design d = sq.nav.d; if (d.doorOpen(px, py)) return true;
    if (sq.body != null && sq.body.voids != null) for (double[][] v : sq.body.voids) if (Geo.pointInPolyAny(v, px, py)) return true;      // the planking was shot away here: a breach is a way through
    for (double[] s : Openings.segs(d.blocks)) { double dx = s[2] - s[0], dy = s[3] - s[1], l2 = dx * dx + dy * dy, t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - s[0]) * dx + (py - s[1]) * dy) / l2)); if (Math.hypot(px - s[0] - dx * t, py - s[1] - dy * t) < 14) return true; }
    return false;
  }
  /** the air: gravity, steering, the decks (solid from below, landed on from above), the hull's sides, ledges and ratlines to grab with the hands, the sea */
  void airStep(double dt, double dx, double dy, boolean run) {
    double want = dx * (run ? RUN : WALK) * K() * 1.1; vx += (want - vx) * Math.min(1, 7 * dt); vy = Math.min(900, vy + Data.PXG * dt); noGrabT -= dt; if (dx != 0) face = dx > 0 ? 1 : -1;
    double nx = x + vx * dt, ny = y + vy * dt; if (!openAt(nx, y - 22)) { nx = x; vx = 0; }
    else if (inHull(x, y - 22) != inHull(nx, y - 22) && !wallGap(nx, y - 22)) { nx = x; vx = 0; }
    else if (nx != x && inHull(x, y - 22) != inHull(nx + Math.signum(nx - x) * 6, y - 22) && !wallGap(nx + Math.signum(nx - x) * 6, y - 22)) { nx = x; vx = 0; }       // a hand's breadth from a wall he stops: he never slides down the very line of the planking into the corner where a wall meets a floor       // the planking of the hull is a wall: in or out only through a door or an opening, from above only by the deck's openings (stairs)
    if (vy > 0 && y > sq.topY(nx) + 8 && !inHull(nx, y - 22) && inHull(nx, ny - 22) && !wallGap(nx, ny - 22)) {       // dropping onto the hull's planking from outside (the sloped bow, the side above the water): it is a wall, not a way in; he slides off it outwards
      double out = 0; for (int k = 1; k <= 10 && out == 0; k++) for (int sg = -1; sg <= 1; sg += 2) if (!inHull(nx + sg * k * 4, ny - 22)) { out = sg; break; }
      nx = x + (out == 0 ? 0 : out * Math.max(2, 120 * dt)); ny = y; vy = Math.min(vy, 60); vx = out * 40;
    }
    if (vy < 0) for (Squad.Seg g : sq.segs()) if (nx >= g.x0 && nx <= g.x1) { double sy = g.yAt(nx); if (y - BODY_H >= sy - 1 && ny - BODY_H < sy) { ny = sy + BODY_H + 0.5; vy = 0; break; } }
    Squad.Seg hit = null; double hy = 1e18;
    if (vy > 0) for (Squad.Seg g : sq.segs()) if (nx >= g.x0 - 3 && nx <= g.x1 + 3) { double sy = g.yAt(Math.max(g.x0, Math.min(g.x1, nx))); if (y <= sy + 4 && ny >= sy && sy < hy) { hy = sy; hit = g; } }
    x = nx; y = ny; peakY = Math.min(peakY, y); actT += dt; u = Math.min(1, actT * 2.2); act = CrewAnim.A_JUMP; onTop = !covered();
    if (hit != null) {
      double h = hy - peakY; y = hy; x = Math.max(hit.x0, Math.min(hit.x1, x)); ea = hit.a; eb = hit.b; es = hit.x1 == hit.x0 ? 0 : (x - hit.x0) / (hit.x1 - hit.x0); pn = es < 0.5 ? hit.a : hit.b; pm = 0; jumping = false; vx = vy = 0; act = CrewAnim.A_IDLE; lastFall = ""; if (carryF() > 0.05 && h > 8) { double lf = Math.min(1, h / 60), cf = carryF(); bal = Math.max(0, bal - 1.2 * cf * lf); recoverT = Math.max(recoverT, 0.5 * cf * lf + 0.05); }      /* landing with a heavy weapon in hand: off balance, the arm slow to come back */
      if (h > FALL_SAFE) { double dmg = Math.min(maxHp + 1, (h - FALL_SAFE) * FALL_DMG); hp -= dmg; lastFall = "Fell " + (int) h + " px: -" + (int) dmg + " hp"; World.S.say(lastFall); if (hp <= 0) { hp = 0; die(); return; } hitT = 0.6; act = CrewAnim.A_HIT; }
      pose(dt); return;
    }
    if (noGrabT <= 0 && vy > -260 && ((ratIgn -= dt) < 0 || true) && (tryLedge() || tryRatHands())) { pose(dt); return; }
    if (y > waterLocalY() + 14) { pm = 0; jumping = false; World.S.say("You fall into the sea!"); fall(World.S, sq.body, 0); return; }
    pose(dt);
  }
  /** the hands (a box above the head, in front): a ledge is the free end of a deck, taken from outside it facing it */
  boolean tryLedge() {
    double hx = x + face * 10, hy = y - HAND_UP;
    for (Squad.Seg g : sq.segs()) for (int e = 0; e < 2; e++) {
      boolean left = e == 0; if (left ? !g.endA : !g.endB) continue; double px = left ? g.x0 : g.x1, py = left ? g.y0 : g.y1; int side = left ? 1 : -1;
      if (face != side || (x - px) * side > 3 || Math.abs(px - hx) > 12 || Math.abs(py - hy) > 9) continue;
      if (py > sq.topY(px) + 8 && inHull(px + side * 6, py - 10) && !wallGap(px - side * 2, py - 10)) continue;        // the end of a deck inside the hull is behind the wall: nothing to grab from outside
      lseg = g; lside = side; lx = px; ly = py; pm = 4; hangUp = 0; jumping = false; vx = vy = 0; x = px - side * 8; y = py + 40; act = CrewAnim.A_CLIMB; return true;
    }
    return false;
  }
  /** a ratline within the hands' reach (hands only: the feet never grab): returns the rope and the climb point */
  boolean tryRatHands() { return grabRat(x + face * 8, y - HAND_UP, 11, 9, true); }
  boolean grabRat(double hx, double hy, double hw, double hh, boolean air) {
    Body b = sq.body; if (b == null) return false; Body.RopeRt bestR = null; double bs = 1e18, bt = 0;
    for (Body.RopeRt r : b.ropes) {
      if (!r.alive || !"rat".equals(r.t) || (r == lastRat && ratIgn > 0) || (r.ea != null && !r.ea.h && !b.masts.get(r.ea.mi).alive) || (r.eb != null && !r.eb.h && !b.masts.get(r.eb.mi).alive)) continue;
      double[][] e = Rig.ropeLocalPts(b, r); double[] lo = e[0][1] >= e[1][1] ? e[0] : e[1], hi = lo == e[0] ? e[1] : e[0]; double vx0 = hi[0] - lo[0], vy0 = hi[1] - lo[1], L2 = vx0 * vx0 + vy0 * vy0; if (L2 < 1) continue;
      double t = Math.max(0, Math.min(1, ((hx - lo[0]) * vx0 + (hy - lo[1]) * vy0) / L2)), qx = lo[0] + vx0 * t, qy = lo[1] + vy0 * t;
      if (Math.abs(qx - hx) > hw || Math.abs(qy - hy) > hh) continue; double d = Math.hypot(qx - hx, qy - hy); if (d < bs) { bs = d; bestR = r; bt = t; }
    }
    if (bestR == null) return false; { double[][] e2 = Rig.ropeLocalPts(b, bestR); double[] lo2 = e2[0][1] >= e2[1][1] ? e2[0] : e2[1], hi2 = lo2 == e2[0] ? e2[1] : e2[0]; double cx = lo2[0] + (hi2[0] - lo2[0]) * bt, cy = lo2[1] + (hi2[1] - lo2[1]) * bt + 20; if (!openAt(cx, cy - 22)) return false; }
    lad = bestR; ladS = bt; { double[][] e3 = Rig.ropeLocalPts(b, bestR); ladD = bt * Math.hypot(e3[0][0] - e3[1][0], e3[0][1] - e3[1][1]); } pm = 1; ea = eb = -1; climbing = true; jumping = false; vx = vy = 0; atk = null; return true;
  }
  /** on foot: W with a ratline in the hands' reach; with S held (crouching, hands reaching down and out) a low or flat one */
  boolean tryLadder(boolean low) { return low ? grabRat(x + face * 14, y - 12, 26, 14, false) : grabRat(x + face * 8, y - HAND_UP, 12, 10, false); }
  void ladderStep(double dt, double dx, double dy, boolean run) {
    Body b = sq.body; Body.RopeRt r = lad;
    if (r == null || !r.alive || (r.ea != null && !r.ea.h && !b.masts.get(r.ea.mi).alive) || (r.eb != null && !r.eb.h && !b.masts.get(r.eb.mi).alive)) { letGo(0, 0); return; }
    double[][] e = Rig.ropeLocalPts(b, r); double[] lo = e[0][1] >= e[1][1] ? e[0] : e[1], hi = lo == e[0] ? e[1] : e[0]; double len = Math.max(8, Math.hypot(hi[0] - lo[0], hi[1] - lo[1]));
    if (jumpReq) { jumpReq = false; if (dy > 0) letGo(0, 0); else letGo(dx != 0 ? dx * (run ? RUN : WALK) * K() * 1.5 : face * 40, jumpV() * 0.8); return; }
    double sx0 = x, sy0 = y, ls0 = ladS;
    double rx = hi[0] - lo[0], ry = hi[1] - lo[1]; boolean monkey = Math.abs(ry) < Math.abs(rx);   // a near-flat ratline: swing along it hand over hand
    if (monkey) { if (dy > 0) { letGo(0, 0); return; } ladS += dx * Math.signum(rx) * 34 * K() * dt * (1 - 0.5 * carryF()) / len; if (dx != 0) face = dx > 0 ? 1 : -1; ladS = Math.max(0, Math.min(1, ladS)); x = lo[0] + rx * ladS; y = lo[1] + ry * ladS + HAND_UP - 4; if (!openAt(x, y - 22)) { ladS = ls0; x = sx0; y = sy0; } act = CrewAnim.A_CRAWLR; tilt = Math.atan2(ry, rx); runs = dx != 0; if (dx != 0) phase += dt * 6; u = 0.5; pose(dt); return; }
    double R = 15 * K(), mv = -dy * 30 * K() * dt * (1 - 0.5 * carryF());   // one rung = one cycle: the hands reach (body still), then he pulls up the rung
    if (dy != 0 || ladD < 0) { ladD += mv; } ladD = Math.max(-1, Math.min(len + R, ladD)); ladS = Math.max(0, Math.min(1, ladD0(len, R)));
    if (ladS <= 0) { ladS = 0; if (dy > 0) { int n = outerNode(lo[0], lo[1], 26); if (n >= 0) { settle(n); pose(dt); return; } } }   // the foot of a ratline: onto the deck or the ground outside, never through the planking to a place inside the hull
    if (ladS > 1) ladS = 1;
    double off = 40 * Math.min(1, ladS * len / 30); x = lo[0] + (hi[0] - lo[0]) * ladS; y = lo[1] + (hi[1] - lo[1]) * ladS + off;
    if (!openAt(x, y - 22)) { ladS = ls0; x = sx0; y = sy0; }   // the hull is solid: the rope cannot take him through the planking act = CrewAnim.A_CLIMB; if (dy != 0) phase = ladD / R * 2 * Math.PI; u = 0.5; pose(dt);
  }
  double ladD;
  /** the nearest walking place to a point that is not behind the hull's planking (a place inside the hull is reached only by a stair, a ladder, a door or an opening, never by stepping off a rope) */
  int outerNode(double px, double py, double r) {
    int best = -1; double bd = r * r; Nav nav = sq.nav;
    for (int n = 0; n < nav.nodes.size(); n++) { double[] q = nav.nodes.get(n); double d = (q[0] - px) * (q[0] - px) + (q[1] - py) * (q[1] - py); if (d >= bd) continue;
      if (q[1] > sq.topY(q[0]) + 8 && inHull(q[0], q[1] - 22) && !wallGap(q[0], q[1] - 22)) continue;     // inside the hull, no way through here
      bd = d; best = n; }
    return best;
  }
  /** the rope distance shown: whole rungs, the last one taken by a quick pull in the second half of each cycle */
  double ladD0(double len, double R) { double n = Math.floor(ladD / R), f = ladD / R - n, e = f < 0.5 ? 0 : (f - 0.5) * 2; e = e * e * (3 - 2 * e); return Math.max(0, (n + e) * R) / len; }
  /** let go: into the air with this speed (a push off the ladder, or just falling) */
  void letGo(double pvx, double pvy) { lastRat = lad; ratIgn = 0.7; lad = null; climbing = false; pm = 3; jumping = true; vx = pvx; vy = -pvy; peakY = y; noGrabT = 0.3; actT = 0; act = CrewAnim.A_JUMP; }
  /** hanging by the hands from the end of a deck: up (W / jump) hauls him onto it, down lets go */
  void hangStep(double dt, double dx, double dy) {
    act = hangUp <= 0 ? CrewAnim.A_HANG : CrewAnim.A_CLIMB; runs = false; face = lside;
    if (hangUp <= 0) {
      if (jumpReq || dy < 0) { jumpReq = false; hangUp = 0.001; } else if (dy > 0) { pm = 3; jumping = true; vx = 0; vy = 0; peakY = y; noGrabT = 0.35; return; } else { x = lx - lside * 8; y = ly + 40; pose(dt); return; }
    }
    hangUp += dt / 0.9; double t1 = Math.min(1, hangUp / 0.65), t2 = Math.max(0, Math.min(1, (hangUp - 0.65) / 0.35)); phase += dt * 5;
    x = lx - lside * 8 + lside * 16 * t2; y = ly + 40 - 40 * t1; u = 0.5;
    if (hangUp >= 1) { int n = lside > 0 ? lseg.a : lseg.b; settle(n); }
    pose(dt);
  }
  /** over the rail and down the outside of the hull with the boarding bill (S + jump on the weather deck) */
  boolean tryWall() {
    if (!onTop || sq.body == null) return false; pm = 2; ea = eb = -1; y += 3; climbing = true; atk = null; act = CrewAnim.A_CLIMB; return true;
  }
  double waterLocalY() { Body b = sq.body; if (b == null) return 1e9; double[] w = b.worldOf(x, y); return y + (Data.SEA - w[1]) / Math.max(0.3, Math.cos(b.ang)); }
  void wallStep(double dt, double dx, double dy) {
    Body b = sq.body; if (b == null) { pm = 0; return; }
    if (jumpReq) { jumpReq = false; pm = 0; climbing = false; World.S.say("You let go"); fall(World.S, b, 0); return; }
    double lo = 1e18, hi = -1e18; for (int n : sq.top) { double nx = sq.nav.nodes.get(n)[0]; lo = Math.min(lo, nx); hi = Math.max(hi, nx); }
    x = Math.max(lo, Math.min(hi, x + dx * 40 * K() * dt)); double deck = sq.topY(x); y += dy * 26 * K() * dt;
    if (dx != 0) face = dx > 0 ? 1 : -1;
    if (y <= deck + 3.5 && dy < 0) { int n = -1; double bd = 1e18; for (int k : sq.top) { double d = Math.abs(sq.nav.nodes.get(k)[0] - x); if (d < bd) { bd = d; n = k; } } if (n >= 0) { settle(n); pose(dt); return; } }
    if (y < deck + 3) y = deck + 3;
    if (y >= waterLocalY() - 4 && dy > 0) { pm = 0; climbing = false; World.S.say("You drop into the sea"); fall(World.S, b, 0); return; }
    act = CrewAnim.A_CLIMB; if (dx != 0 || dy != 0) phase += dt * 5; u = 0.5; pose(dt);
  }
  /** the walkable node under the captain (or the nearer end of the edge he is on) */
  public int captainNode() { return ea >= 0 ? (es < 0.5 ? ea : eb) : pn; }
  /** one step of the captain: dx = -1 / 0 / 1 along the deck, dy = -1 up / 1 down (stairs and ladders), run, and an attack asked for this frame (-1 none, 0 slash, 1 overhead, 2 thrust) */
  // ------------------------------------------------------------------ a flail or chain whip in the captain's hand: the arm follows the mouse while the left button is held, the chain does the rest
  public String[] mixN; public double[] mixW; boolean fHold, fOn, flailLive, flInit; double fMx, fMy, flTh, flR, flW, flRv, flThT, flRT, fSelfCool; final java.util.IdentityHashMap<Crew, Double> fCool = new java.util.IdentityHashMap<>();
  public void mouseAt(boolean hold, boolean on, double lx, double ly) { fHold = hold; fOn = on; fMx = lx; fMy = ly; }
  public boolean flailWeapon() { return main != null && main.chainLen > 0; }
  // ---- the crew learn the flail: no canned swing, they move an imaginary mouse (wind up behind, then smash through the foe) and the same arm and chain physics does the rest
  int fPh; double fT, fRest; boolean fLow;
  /** how far the ball can reach from the shoulder, in px */
  double flailReach() { double[] dm = CrewRig.dims(fig); double L = dm[2] + dm[3], ch = main.chainLen; if (main.chains != null) for (Weapon.ChainSpec c : main.chains) ch = Math.max(ch, c.len); return L * 0.9 + ch * Nav.CREW_PX / 1.8; }
  /** true when the flail has the fight this tick (the arm is driven, no swing is started) */
  public boolean flailLiveNow() { return flailLive; }
  boolean flailBrain(double dt, double ad, boolean sameDeck) {
    double k = K(), P = Nav.CREW_PX, sy = y - 0.70 * P, R = flailReach(); double sk = Math.max(0.3, Math.min(1, skill));
    if (fPh == 0) { fRest -= dt; if (fRest > 0 || !sameDeck || ad > R * 0.95 || coolT > 0) { flailLive = false; return false; } fPh = 1; fT = 0; fLow = sq.rnd.nextDouble() < 0.4; flInit = false; }
    fT += dt; flailLive = true; fOn = true; fHold = true; double fx = tgt != null ? tgt.x : x + face * R, fy = tgt != null ? tgt.y - 14 * k : y - 14 * k;
    if (fPh == 1) { double tx = -0.75 * R, ty = fLow ? -0.1 * R : -0.9 * R; fMx = x + face * tx; fMy = sy + ty; if (fT > 0.50 - 0.2 * sk) { fPh = 2; fT = 0; } }              // wind up: behind, high (an overhead smash) or low (a sweep)
    else if (fPh == 2) { double aim = fLow ? fy - 6 * k : fy; fMx = x + face * Math.max(0.6 * R, Math.abs(fx - x) + 4 * k); fMy = aim; if (fT > 0.38) { fPh = 3; fT = 0; } }  // smash through the foe
    else { fMx = x + face * 0.4 * R; fMy = sy + 0.5 * R; if (fT > 0.25) { fPh = 0; fRest = 0.15 + (1 - sk) * 0.7 + sq.rnd.nextDouble() * 0.3; flailLive = false; } }       // let it settle and swing again
    act = CrewAnim.A_GUARD; return true;
  }
  // ------------------------------------------------------------------ fight mode (a key): the arm and blade follow the mouse; the cursor is held inside what the hand can reach, and beyond the arm's own reach the body leans and crouches into a lunge
  /** fight stamina 0..1: fast blows, the lunge and the guard drain it; a tired fighter's arm is slower and his lunge shorter */ public double fStam = 1;
  public static int[] SW_ZONE = new int[4]; public static int SW_HITS, SW_BLOCKED, SW_THREAT, SW_GUARD, SW_STRIKES; public boolean fightOn; boolean swordLive, swInit; double swTh, swA, swAv, swWr, swWv, strokeX0, strokeY0; public double strokeLen; boolean strokeOn; public double lungeT, swR, swLean, blowPower, recoverT, armHurt, legHurt; public int bindWon, lastBind, parries; public Crew bindWith; public double bindOff, bindDev; public double bindT, bindTh0, bindS, bindP, bindLev, riposteT, wardT; public String lastZone = ""; static final double LETHAL = 1.4; double swTipX, swTipY, swTipVx, swTipVy, swHx, swHy, swBx, swBy; final java.util.IdentityHashMap<Crew, Double> swCool = new java.util.IdentityHashMap<>();
  /** the arm cannot hang straight down or stand straight up: past those two limits the wrist carries the blade on, up to its own limit. Angles: 0 down, 90 forward, 180 up (the blade angle is the arm's plus the wrist's) */
  static final double ARM_LO = Math.toRadians(25), ARM_HI = Math.toRadians(155), WRIST = Math.toRadians(65);
  /** a cursor angle brought into the window round the arm's middle (so "behind the head" is 200 degrees and not -160) */
  static double normTh(double th) { double mid = (ARM_LO + ARM_HI) / 2, d = th - mid; while (d > Math.PI) d -= 2 * Math.PI; while (d < -Math.PI) d += 2 * Math.PI; return mid + d; }
  /** { arm angle, wrist angle } for a cursor angle: inside the arm's range the wrist is straight; past a limit the wrist turns the blade on */
  static double[] armWrist(double th) { double q = normTh(th), a = Math.max(ARM_LO, Math.min(ARM_HI, q)); return new double[] { a, Math.max(-WRIST, Math.min(WRIST, q - a)) }; }
  public double swTipVxPub() { return swTipVx; } public double swTipVyPub() { return swTipVy; }
  public void fightMode(boolean on) { fightOn = on; if (!on) grip = 0; }
  // ---- the grip (a key): 0 normal, 1 half-sword (rear hand on the hilt, front hand on the blade; hold the left button to PUSH with the weapon as a bar), 2 reversed (both hands on the blade, the hilt end leads: Mordschlag and the pommel strike)
  public int grip; Weapon wMain, wCache; int wGrip = -1; boolean pushWant, pushOn;
  public boolean gripable() { return main != null && ("sabre".equals(main.family) || "rapier".equals(main.family) || "twohand".equals(main.family)); }
  public void cycleGrip() { grip = gripable() ? (grip + 1) % 3 : 0; }
  public void push(boolean on) { pushWant = on; }
  public String gripName() { return grip == 1 ? "half-sword" : grip == 2 ? "reversed" : "normal"; }
  /** the weapon as it is held now (the picture and the hand points of the chosen grip) */
  public Weapon wield() {
    if (main == null || !gripable()) { grip = 0; return main; } if (grip == 0) return main;
    if (wMain != main || wGrip != grip) { wMain = main; wGrip = grip; wCache = grip == 1 ? Weapon.halfSword(main) : Weapon.reversed(main); }
    return wCache;
  }
  /** how far the blade's business end reaches from the hand (px): the point end, or in the reversed grip the hilt end */
  double leadLen() { Weapon w = wield(); return grip == 2 ? w.lenPx() * w.gripA : w.lenPx() * (1 - Math.max(0, w.gripA)); }
  /** the guard (a button): the off hand comes up toward the nearest foe, and blows from the front are turned by it while it is up */
  boolean guardWant; public double guardT, gTh = 2.2;
  public void guard(boolean on) { guardWant = on; }
  boolean oneHanded() { Weapon w = wield(); return w != null && w.hands < 2; }
  /** how much of a blow from `by` the guard lets through (1 = all): a dagger turns most of it, a buckler or shield nearly all, a bare hand little */
  double guardPass(Crew by) {
    if (guardT < 0.6 || by == null || by.dead() || !swordLive || !oneHanded()) return 1;
    if ((by.x - x) * face < -6) return 1;                                                   // from behind: the guard does not cover
    String n = off == null ? "" : (off.id + " " + off.name + " " + off.family).toLowerCase();
    return off == null ? 0.7 : n.contains("shield") || n.contains("buckler") || n.contains("targe") || n.contains("rondache") ? 0.1 : 0.3;
  }
  void guardArm(double dt) {
    if (off == null) guardWant = false;      // a bare hand against steel is no guard: it needs a dagger, buckler or shield
    double d = Math.max(-1, Math.min(1, (guardWant ? 1 : -1) * dt / 0.18)); guardT = Math.max(0, Math.min(1, guardT + d)); if (guardT <= 0 || !oneHanded()) return;
    double P = Nav.CREW_PX, dm[] = CrewRig.dims(fig), L = armL(), sy = y - 0.70 * P, th = 2.2; Crew near = null; double bd = 70 * K();
    for (Crew f : foes()) { if (f.dead() || f.mode == M_SLEEP) continue; double dd = Math.abs(f.x - x); if (dd < bd && Math.abs(f.y - y) < 30 * K()) { bd = dd; near = f; } }
    if (near != null) { double tx = (near.x - x) * face, ty = (near.y - 0.55 * P) - sy; th = Math.atan2(Math.max(tx, 3), ty); }
    gTh = th; double[] ik = CrewRig.ik(new double[] { 0, 0 }, new double[] { Math.sin(th) * 0.8 * L, Math.cos(th) * 0.8 * L }, dm[2], dm[3]);
    J[4] += (ik[0] - J[4]) * guardT; J[5] += (ik[1] - J[5]) * guardT;
  }
  public boolean pupLive; public boolean swordLiveNow() { return swordLive; } /** should the jointed fencing body be drawn: while fencing, and also while stunned by a blow or blocking (the baked poses of those would pop at the change) */ public boolean pupNow() { return pupLive || swordLive; }
  /** closed fists to draw over the painted body (the painted free hand is open): the guard hand, and the second hand on the blade in the half-sword and reversed grips. Each is { forward px, y px relative to the feet }. */
  /** the closed hand over the guard hand and the second hand in half-sword and reversed grips; no arm is drawn yet, only the fist */
  /** the cursor leads (the captain in fight mode): the cursor is not held inside the arm's reach any more, the arm points the blade at it as far as it goes, and the captain's feet carry him to it: he walks (runs, when it is far) until the cursor is within the blade's reach, and a quick flick toward it is a lunge that closes some of the gap at once */
  public static boolean CURSOR_LEAD = !Boolean.getBoolean("cp.oldcursor"); public double lgBudget, pMx, flickV, flickT, flickCd; public double rearmT; public boolean lungeUsed, cWalk; /** > 0 while his blade is in a man he has stabbed: he is drawn behind the man, so the blade is hidden in the body and shows again where it comes out */ public double pierceT; public int cDir; public double cWalkCd; /** the cursor speed that is a flick, in body heights per second (a normal mouse movement stays well under it) */ public static final double FLICK_V = 16;
  /** walk area: the cursor counts as 'walking' while it is within this many body heights beyond the blade's reach */ public static final double WALK_AREA = 1.3; public boolean lungeGo, cursorRun;
  /** the walk the cursor asks for (when no key is held): +1 / -1 toward it while it is out of reach, else 0 */
  public double cursorDx(double dx, double dt) {
    if (!swordLive || dead() || rd != null) { lungeUsed = false; lungeT = 0; }      // out of the fight (stunned, down): the lunge is fresh again
    lungeGo = false; cursorRun = false; double Pq = Nav.CREW_PX; { double cvx = dt > 0 ? (fMx - pMx) * (face >= 0 ? 1 : -1) / dt / Pq : 0; if (Math.abs(fMx - pMx) > 5 * Pq) cvx = 0; pMx = fMx; flickV += (cvx - flickV) * Math.min(1, dt * 20); flickCd -= dt; flickT -= dt; }
    if (!CURSOR_LEAD || dx != 0 || mode != M_PLAYER || !swordLive || main == null || flailWeapon() || !fOn || bindWith != null || pushOn) return dx;
    double P = Nav.CREW_PX, sy = y - 0.70 * P, tx = fMx - x, ty = fMy - sy, r = Math.hypot(tx, ty), reach = reachBand(swInit ? swA : 0)[1] + tipLen(); double beyond = r - reach;
    if (lungeUsed && lungeT <= 0 && flickT <= 0) { if (beyond < WALK_AREA * P && flickV < FLICK_V * 0.4) { rearmT += dt; if (rearmT > 0.4) { lungeUsed = false; rearmT = 0; } } else rearmT = 0; } else rearmT = 0;      // a lunge comes back only after the cursor has rested in the walk area a moment: a hand shaking back and forth does not fire it again and again      // spent until the cursor is back in the walk area (a wide band around the blade's reach)
    if (flickV > FLICK_V && flickCd <= 0 && lungeT <= 0 && !lungeUsed) { flickT = 0.3; flickCd = 0.9; lgBudget = 0.55 * P; lungeUsed = true; }      // a quick flick of the cursor toward a foe out of reach: a lunge
    if (flickT > 0) lungeT = 0.5; else if (lungeT <= 0) lgBudget = 0.55 * P;
    int dir = tx > 0 ? 1 : -1; cWalkCd -= dt;
    if (flickT > 0) { cWalk = true; cDir = dir; }
    else if (cWalk) { if (beyond < 0.06 * P || Math.abs(tx) < 4 || (dir != cDir && Math.abs(tx) < 0.5 * P)) { cWalk = false; cWalkCd = 0.15; } else if (dir != cDir) cDir = dir; }      // hysteresis: a shaky hand must not start and stop him every frame (the feet rattle); he turns about only for a cursor clearly behind him
    else if (beyond > 0.3 * P && Math.abs(tx) >= 4 && cWalkCd <= 0) { cWalk = true; cDir = dir; }
    if (!cWalk) return 0; if (ea < 0 && pn >= 0 && (doorAhead(pn, dir) || (sq.nav.nodes.get(pn)[2] == Nav.K_TOP && sq.endNode(pn, dir)))) return 0;      // the cursor out over the sea does not walk him off the deck
    lungeGo = lungeT > 0 && lgBudget > 0; cursorRun = beyond > 1.4 * P; return dir;
  }
  public static boolean SHOW_FISTS = true; public boolean pupDrew;
  /** wounds (no blood), each fixed to a bone of the body: {kind 0 cut / 1 stab / 2 bruise, bone, t along the bone 0..1, offset across it (px), angle of a cut relative to the bone, size 0..1} */
  public final java.util.concurrent.CopyOnWriteArrayList<double[]> wounds = new java.util.concurrent.CopyOnWriteArrayList<>();      // (the drawing may run beside the game's own step)
  /** the last drawn skeleton is whole and fresh enough to build on */ boolean pupOk() { if (pupPts == null || pupPts.length < 11) return false; for (double[] p : pupPts) if (p == null || p.length < 2 || Double.isNaN(p[0] + p[1]) || Double.isInfinite(p[0] + p[1])) return false; return true; } public int pupFc = 1;
  /** the body's bones as capsules in world space {ax, ay, bx, by, radius}, from the skeleton the jointed body was last drawn with (null when it was not drawn lately: the old box is used then). Order: head, torso, near upper arm, near forearm, far upper arm, far forearm, near thigh, near shin, far thigh, far shin */
  public double[][] bodyBones() {
    if (rd != null) {      // a man on the ground (knocked down, getting up): the blade meets the bones of the lying body, wherever the ragdoll has put them
      if (mode == M_DEAD || rd.x.length < 11) return null; double s0 = Nav.CREW_PX / 43.0; int[][] B0 = cp.draw.Wounds.BONE; double[] R0 = cp.draw.Wounds.RAD; double[][] o0 = new double[B0.length][];
      for (int i = 0; i < B0.length; i++) { int a0 = B0[i][0], b0 = B0[i][1]; double ax0 = rd.x[a0], ay0 = rd.y[a0], bx0 = rd.x[b0], by0 = rd.y[b0]; if (Double.isNaN(ax0 + ay0 + bx0 + by0)) return null; o0[i] = new double[] { ax0, ay0, bx0, by0, R0[i] * s0 }; }
      return o0; }
    if (!pupOk() || !(Math.abs(pupOx) < 1e7) || System.nanoTime() - pupT > 300_000_000L || Math.abs(pupOx - (x + stX + leanShiftX())) > 12 || Math.abs(pupOy - y) > 12 || rd != null) return null;
    double s = Nav.CREW_PX / 43.0, fs = pupFc; double[][] p = pupPts; int[][] B = cp.draw.Wounds.BONE; double[] R = cp.draw.Wounds.RAD; double[][] o = new double[B.length][];
    for (int i = 0; i < B.length; i++) o[i] = new double[] { pupOx + fs * p[B[i][0]][0], pupOy + p[B[i][0]][1], pupOx + fs * p[B[i][1]][0], pupOy + p[B[i][1]][1], R[i] * s };
    return o; }
  void woundAt(int kd, int bone, double[][] bb, double hx, double hy, double vx, double vy, double sev) {
    double fs = face >= 0 ? 1 : -1, P = Nav.CREW_PX;
    if (bb == null || bone < 0) { double h = (y - hy) / P; wound(kd, 1, Math.max(0, Math.min(1, 1 - (h - 0.35) / 0.4)), 0, vx, vy, sev); return; }
    double ax = bb[bone][0], ay = bb[bone][1], bx = bb[bone][2], by = bb[bone][3], ex = fs * (hx - ax), ey = hy - ay, fx = fs * (bx - ax), fy = by - ay, L = Math.hypot(fx, fy);
    double t = L < 1e-6 ? 0 : Math.max(0, Math.min(1, (ex * fx + ey * fy) / (L * L))), perp = L < 1e-6 ? 0 : (-fy * ex + fx * ey) / L, r = bb[bone][4];
    wound(kd, bone, t, Math.max(-0.6 * r, Math.min(0.6 * r, perp)), vx, vy, sev); }
  void wound(int kind, int bone, double t, double perp, double vx, double vy, double sev) {
    double[][] bb = bodyBones(); double a = 0; double fcx = face >= 0 ? 1 : -1;
    if (bb != null && bone >= 0) { double bx = bb[bone][2] - bb[bone][0], by = bb[bone][3] - bb[bone][1]; a = Math.atan2(vy, vx * fcx) - Math.atan2(by * 1, bx * fcx); }
    for (double[] w : wounds) if ((int) w[1] == bone && Math.abs(w[2] - t) < 0.15 && Math.abs(w[3] - perp) < 1.5) { w[5] = Math.min(1, w[5] + 0.25); return; }
    if (wounds.size() >= 14) wounds.remove(0); wounds.add(new double[] { kind, bone, Math.max(0, Math.min(1, t)), perp, a, Math.max(0.2, Math.min(1, sev)) }); }
  public double[][] fists() {
    if (!SHOW_FISTS || !swordLive || dead()) return new double[0][]; double P = Nav.CREW_PX, L = armL(); java.util.ArrayList<double[]> l = new java.util.ArrayList<>();
    if (guardT > 0.3 && oneHanded()) l.add(new double[] { Math.sin(gTh) * 0.8 * L * guardT + 0.10 * swLean * P, -0.70 * P + Math.cos(gTh) * 0.8 * L * guardT + 0.10 * swLean * P });
    Weapon w = wield(); if ((grip == 1 || grip == 2) && w != null && w.hands == 2 && w.gripB > 0) { double[] d = aimDesired(); double a = swTh + (grip == 2 ? Math.PI : 0), o = (w.gripB - w.gripA) * w.lenPx(); l.add(new double[] { d[0] + Math.sin(a) * o, d[1] + Math.cos(a) * o }); }
    return l.toArray(new double[0][]);
  }
  /** the painted body is drawn a little forward in a lunge */
  public double leanShiftX() { return swordLive ? face * swLean * 0.20 * Nav.CREW_PX : 0; }
  /** where the hand wants to be relative to the painted body's feet (forward px, up is negative), and the blade's angle in degrees (0 down, 90 forward, 180 up): the painted frame nearest to this is shown */
  public double[] aimDesired() { double P = Nav.CREW_PX; return new double[] { Math.sin(swA) * swR + 0.10 * swLean * P, -0.70 * P + Math.cos(swA) * swR + 0.10 * swLean * P, Math.toDegrees(swTh) + (grip == 2 ? 180 : 0) }; }
  /** the fight-mode setting: how fast the arm follows the mouse (1 = middle of the slider) */ public static double FIGHT_SENS = 1;
  static final double LEAN_FWD = 0.30;                                                       // how far (in body heights) the body can push forward in a lunge
  /** the reach of the hand from the shoulder (px) */
  public double armL() { double[] dm = CrewRig.dims(fig); return (dm[2] + dm[3]) * 0.98; }
  /** the hand distances (px from the shoulder) at which BOTH hands of a two-hander can stay on their grips while the blade points along th; one-handers just have their arm's reach */
  public double[] reachBand(double th) {
    double L = armL(), lo = 0.3 * L, hi = L;
    Weapon wm = wield(); if (wm != null && wm.hands == 2 && wm.gripB > 0) {
      double t = grip == 2 ? 0 : Math.max(0, Math.min(1, (Math.sin(th) + 0.35) / 0.7)); t = t * t * (3 - 2 * t);                           // the same blend the rig uses to swap the hands along the haft
      double gA = wm.gripA + (wm.gripB - wm.gripA) * t, gB = wm.gripB + (wm.gripA - wm.gripB) * t, D = (gB - gA) * wm.lenPx() * (grip == 2 ? -1 : 1);   // where the other hand sits along the blade line, from the front hand
      lo = Math.max(lo, -D - L); hi = Math.min(hi, -D + L);                                                                 // the rear hand must stay within the arm's reach of the shoulder
      if (lo > hi) lo = hi = Math.max(0, Math.min(L, -D));
    }
    return new double[] { lo, hi };
  }
  /** the mouse spot held inside the area the captain's hand can get to: a circle round the shoulder, bigger forward by the lunge. Returns { x, y, 1 if it was moved } in the ship's own coordinates */
  /** how far the blade's tip stands beyond the hand along the blade (for the captain the mouse is the tip of the sword, not the hand) */
  /** the captain's hand for a mouse (= blade tip) at (tx, ty) from the shoulder (x forward, y down): the blade lies along the arm turned on by the wrist, so the hand is a blade's length back from the tip along that line */
  double[] handFor(double tx, double ty, double ex) {
    double bl = tipLen(), n = Math.hypot(tx, ty), thT = Math.atan2(tx, ty), q = normTh(thT), a = Math.max(ARM_LO, Math.min(ARM_HI, q)), R, w; double[] bd = reachBand(a), lim = { bd[0], bd[1] + ex };
    if (Math.abs(q - a) < 1e-9) { R = Math.max(lim[0], Math.min(lim[1], n - bl)); w = 0; }                                  // the arm points at the spot: the blade lies along it
    else { double ux = Math.sin(a), uy = Math.cos(a), tu = tx * ux + ty * uy, disc = tu * tu - n * n + bl * bl; R = Math.max(lim[0], Math.min(lim[1], disc >= 0 ? tu + Math.sqrt(disc) : tu));       // the arm is at its limit: the wrist turns the blade on to the spot
      double bx = tx - R * ux, by = ty - R * uy; w = Math.max(-WRIST, Math.min(WRIST, normTh(Math.atan2(bx, by)) - a)); }
    double hx = R * Math.sin(a), hy = R * Math.cos(a);
    return new double[] { hx, hy, a, w, R, hx + bl * Math.sin(a + w), hy + bl * Math.cos(a + w) };                          // [4] the hand's reach, [5..6] where the tip really ends up
  }
  /** a flail's hand, as the fencing body wants it: forward px / up px from the feet, and the handle's angle (degrees, 0 down, 90 forward) */
  public double[] flailAim() { double P = Nav.CREW_PX; return new double[] { Math.sin(flTh) * flR, -0.70 * P + Math.cos(flTh) * flR, Math.toDegrees(flTh) }; }
  public double tipLen() { return main == null ? 0 : main.lenPx() * (1 - Math.max(0, main.gripA)); }
  public double[] fightClamp(double lx, double ly) {
    if (flailWeapon()) return new double[] { lx, ly, 0 };
    double P = Nav.CREW_PX, L = armL(), sy = y - 0.70 * P, tx = lx - x, ty = ly - sy, r = Math.hypot(tx, ty); if (r < 1e-6) return new double[] { lx, ly, 0 };
    double f = mode == M_PLAYER ? (lx >= x ? 1 : -1) : face, th = Math.atan2(tx * f, ty), q = normTh(th), qc = Math.max(ARM_LO - WRIST, Math.min(ARM_HI + WRIST, q)); boolean turned = qc != q;
    if (turned) { th = qc; tx = f * r * Math.sin(qc); ty = r * Math.cos(qc); }                       // behind the back the hand cannot go, wrist or no wrist
    if (mode == M_PLAYER) {                                                                                                // the mouse is the tip: where the hand can get the tip is where it stays (the cursor is warped there)
      double fw = Math.max(0, tx * f / r); double[] hh = handFor(tx * f, ty, LEAN_FWD * P * fw); double dx = hh[5] - tx * f, dy = hh[6] - ty;
      if (!turned && dx * dx + dy * dy < 0.25) return new double[] { lx, ly, 0 };
      return new double[] { x + hh[5] * f, sy + hh[6], 1 };
    }
    double fw = Math.max(0, tx * f / r); double[] bd = reachBand(armWrist(th)[0]); double lim = bd[1] + LEAN_FWD * P * fw, low = bd[0];
    if (!turned && r <= lim && r >= low) return new double[] { lx, ly, 0 };
    double rr = r > lim ? lim : r < low ? low : r; return new double[] { x + tx / r * rr, sy + ty / r * rr, 1 };
  }
  /** how handy the weapon is (its speed stat: a dagger 1.5, a two-hander 0.65): the lighter, the quicker the arm can start, stop and turn */
  double handiness() { Weapon w = wield(); return w == null ? 1 : Math.max(0.55, Math.min(1.6, w.speed * Math.min(1.25, Math.pow(str(), 0.25)))); }
  double faceT, groundCd;
  /** the player's captain faces the cursor, but a shaky or fast hand across his body must not spin him about every frame: he turns when the cursor is clearly behind him for a moment */
  void playerFace(double dt) { int want = fMx >= x ? 1 : -1; if (want == face) { faceT = 0; return; } faceT += dt; double dist = Math.abs(fMx - x), busy = (strokeOn || flickT > 0 || Math.abs(swAv) > 6 || recoverT > 0) ? 0.40 : 0.09; if ((dist > 0.3 * Nav.CREW_PX && faceT > busy) || faceT > 0.6 || (dist > 1.5 * Nav.CREW_PX && faceT > 0.2)) { face = want; faceT = 0; } }
  void swordArm(double dt) {
    double P = Nav.CREW_PX, dm[] = CrewRig.dims(fig), l1 = dm[2], l2 = dm[3], L = armL(); if (mode == M_PLAYER) playerFace(dt);
    double tx = (fMx - x) * face, ty = fMy - (y - 0.70 * P), r0 = Math.hypot(tx, ty), r = r0, th = Math.atan2(tx, ty); double[] aw; if (mode == M_PLAYER) { double[] hh = handFor(tx, ty, LEAN_FWD * P * Math.max(0, tx / Math.max(1e-6, r0))); r = hh[4]; aw = new double[] { hh[2], hh[3] }; } else aw = armWrist(th);      // the captain's mouse is the tip of the sword: the hand is a blade's length short of it
    aw[0] = Math.max(-SH_BACK, Math.min(SH_FWD, aw[0])); aw[1] = Math.max(-WR_MAX, Math.min(WR_MAX, aw[1]));      // the arm cannot be driven round a full circle (a ball bearing): it stops at its limits, the cursor can go on
    if (bindWith != null) { if (bindWith.dead() || !bindWith.swordLive || bindWith.bindWith != this || !swordLive || !swInit) bindEnd(); else { double dev = aw[0] - bindTh0; bindDev = dev; bindP = Math.min(1, Math.abs(dev) / 0.5); if (Math.abs(dev) > 0.8) bindBreak(); else { aw[0] = bindTh0 + bindOff + Math.max(-0.10, Math.min(0.10, dev)); aw[1] = 0; } } }      // in the bind the blades are locked: the hand may press but the blade stays on the other
    double[] bd = reachBand(swInit ? swA : aw[0]); double lean = Math.max(0, Math.min(1, (r - bd[1]) / (LEAN_FWD * P * Math.max(0.2, tx / Math.max(1e-6, r0)))));         // 0..1: how far the body is pushed into the lunge
    if (!swInit) { swA = aw[0]; swWr = aw[1]; swAv = swWv = 0; swR = Math.max(bd[0], Math.min(bd[1], r)); swLean = 0; strokeLen = 0; swInit = true; }
    bal = Math.min(1, bal + dt * (0.30 + 0.15 * fStam));
    boolean curLead = CURSOR_LEAD && mode == M_PLAYER && fOn;      // the player's lunge is only the fast flick of the cursor (cursorDx): slow hand movement never lunges
    boolean lungeWant = !curLead && ((strokeOn && strokeLen > 0.45) || Math.abs(swAv) > 9.0 || recoverT > 0.2 || pushOn);
    if (lungeWant && !lungeUsed && lungeT <= 0) { lungeT = 0.5; lungeUsed = true; if (Boolean.getBoolean("cp.dbglunge")) System.err.println("LUNGE " + strokeOn + " " + swAv + " " + recoverT + " " + pushOn); } else lungeT = Math.max(0, lungeT - dt);
    if (!curLead && lungeUsed && lungeT <= 0 && flickT <= 0 && swLean < 0.08 && recoverT <= 0) lungeUsed = false;      // a lunge is ONE thing, like the jab of a spear: it is spent, and comes back only when the blade has gone back into reach (the cursor drawn back / the body settled)
    lean *= lungeT > 0 ? 1 : (curLead ? 0.12 : 0.45);      // walking toward a far cursor is upright (a small forward lean), only the lunge and its aftermath crouch      // a lunge is a movement, not a stance: the body goes in with the blow and settles back to guard when the hand is still (a held cursor far ahead no longer holds a lunge while walking)
    if (curLead && lungeUsed && lungeT <= 0) lean = Math.max(lean, 0.28);      // after the lunge: on his feet again, a bit lower and quicker, until the cursor is back in the walk area
    lean *= (0.5 + 0.5 * fStam) * (1 - 0.7 * legHurt); swLean += Math.max(-2.5 * dt, Math.min(4 * dt, lean - swLean));                                                    // the body goes in faster than it recovers
    double fs = (mode == M_PLAYER ? FIGHT_SENS : 0.7 + 0.5 * skill) * (0.5 + 0.5 * fStam) * (1 - 0.6 * armHurt), hv = handiness();
    // the arm has weight: it follows the cursor by speeding up and slowing down, so a blow has to be started and a reversal costs time (a heavy weapon more so)
    Technique tq = Technique.of(wield()); double dAbs = Math.abs(aw[0] - swA), bu = Math.max(0, Math.min(1, (dAbs - tq.burstLo) / Math.max(0.05, tq.burstHi - tq.burstLo))); bu = bu * bu * (3 - 2 * bu);      // the technique: a decisive start is released at once, a quiet move stays slow
    double rec = recoverT > 0 ? 0.3 : 1, d = aw[0] - swA, vmax = 15 * fs * tq.vmax * (recoverT > 0 ? 0.6 : 1), acc = ARM_ACC * fs * hv * rec * tq.acc * (1 + (recoverT > 0 ? 0 : tq.burst * bu)), vd = Math.max(-vmax, Math.min(vmax, d * 20)); swAv += Math.max(-acc * dt, Math.min(acc * dt, vd - swAv)); swA += swAv * dt; if (swA > SH_FWD) { swA = SH_FWD; swAv = Math.min(swAv, 0) * 0.3; } else if (swA < -SH_BACK) { swA = -SH_BACK; swAv = Math.max(swAv, 0) * 0.3; }
    // the wrist is light and quick, and turns the blade on past the arm's own limits
    double dw = aw[1] - swWr, vw = Math.max(-26 * fs, Math.min(26 * fs, dw * 30)); swWv += Math.max(-WRIST_ACC * tq.wrist * dt, Math.min(WRIST_ACC * tq.wrist * dt, vw - swWv)); swWr += swWv * dt; if (swWr > WR_MAX) { swWr = WR_MAX; swWv = Math.min(swWv, 0) * 0.3; } else if (swWr < -WR_MAX) { swWr = -WR_MAX; swWv = Math.max(swWv, 0) * 0.3; } swTh = swA + swWr;
    { double bl0 = leadLen(), sx1 = x + face * swLean * LEAN_FWD * P, sy1 = y - 0.70 * P + swLean * 0.10 * P, hx1 = sx1 + face * Math.sin(swA) * swR, hy1 = sy1 + Math.cos(swA) * swR, gy = y - 1;      // the floor: the blade cannot go into it. The tip rests on it and the wrist turns the blade along it
      double cmax = (gy - hy1) / Math.max(1, bl0);       // cos(blade angle from straight down) may be no more than this
      if (cmax < 1 && Math.cos(swTh) > cmax) { double ca = Math.max(-1, cmax), sgn = Math.sin(swTh) >= 0 ? 1 : -1, nth = sgn * Math.acos(ca); double pen = (Math.cos(swTh) - cmax) * bl0, sp = Math.hypot(swTipVx, swTipVy) / P;
        double nw = nth - swA; if (nw > WR_MAX) nw = WR_MAX; if (nw < -WR_MAX) nw = -WR_MAX; swWr = nw; swTh = swA + swWr;
        if (groundCd <= 0 && sp > 2.5 && pen > 1.5) { groundCd = 0.25; swAv *= 0.4; swWv *= 0.3; fStam = Math.max(0, fStam - 0.03); recoverT = Math.max(recoverT, 0.08 + 0.05 * Math.min(2, sp / 4)); sq.events.add(new double[] { 3, hx1 + face * Math.sin(swTh) * bl0, gy, face }); try { cp.audio.Sfx.play("clash", 0.25, 0, 0.6 + 0.2 * sq.rnd.nextDouble()); } catch (Throwable e) { /* no sound device */ } } } }
    groundCd = Math.max(0, groundCd - dt);
    double rt = Math.max(bd[0], Math.min(bd[1], r)); swR += Math.max(-6 * fs * tq.lunge * L * dt, Math.min(6 * fs * tq.lunge * L * dt, rt - swR));
    double[] ik = CrewRig.ik(new double[] { 0, 0 }, new double[] { Math.sin(swA) * swR, Math.cos(swA) * swR }, l1, l2); J[6] = ik[0]; J[7] = ik[1]; J[12] = swTh - (ik[0] + ik[1]);     // the blade lies along the arm, turned on by the wrist
    J[0] += swLean * 0.15; J[1] += swLean * 0.10; J[2] += swLean * 0.45;                                                                // the body pushes forward and sinks
  }
  /** the shoulder and the wrist have limits: the arm goes up and forward almost overhead, but back only to about level with the shoulder; the wrist turns the blade a little less than a half turn from the arm */
  public static final double SH_FWD = 2.9, SH_BACK = 1.7, WR_MAX = 1.55;
  static final double ARM_ACC = 150, WRIST_ACC = 600, STROKE_FULL = 0.30, STROKE_CUT = 0.6, STROKE_MIN = 0.12;   // stroke lengths in body heights
  /** a stroke is over: if it was a real one the arm is slow for a moment (longer for a long stroke and when tired) */
  boolean strokeThrust; void endStroke() { if (strokeLen >= 0.8 * STROKE_FULL) recoverT = Math.max(recoverT, (0.12 + 0.28 * Math.min(1, strokeLen / 1.0) + 0.2 * (1 - fStam) + (strokeThrust ? 0.12 : 0)) * Technique.of(wield()).recover); }       // a thrust that is spent leaves the arm out in front: slower to come back than a cut
  /** blows by the blade: its tip speed (in body heights per second) gives the harm; a thrust (along the blade) counts a little more; running adds the body's own speed */
  /** the blade as a segment {hand x, y, tip x, y} in the ship's own space, when a sword is in the hand and live */
  public double[] bladeSeg() {
    if (!swordLive || main == null || rd != null || mode == M_DEAD) return null; double P = Nav.CREW_PX, sx = x + face * swLean * LEAN_FWD * P, sy = y - 0.70 * P + swLean * 0.10 * P, hx = sx + face * Math.sin(swA) * swR, hy = sy + Math.cos(swA) * swR, bl = leadLen();
    double tx = hx + face * Math.sin(swTh) * bl, ty = hy + Math.cos(swTh) * bl, gy = y - 1; if (ty > gy && hy < gy) { double k = (gy - hy) / (ty - hy); tx = hx + (tx - hx) * k; ty = gy; }      // the floor stops the blade
    return new double[] { hx, hy, tx, ty };
  }
  static double segDist(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy) {
    double d1x = bx - ax, d1y = by - ay, d2x = dx - cx, d2y = dy - cy, den = d1x * d2y - d1y * d2x;
    if (Math.abs(den) > 1e-9) { double t = ((cx - ax) * d2y - (cy - ay) * d2x) / den, u = ((cx - ax) * d1y - (cy - ay) * d1x) / den; if (t >= 0 && t <= 1 && u >= 0 && u <= 1) return 0; }
    return Math.min(Math.min(ptSeg(ax, ay, cx, cy, dx, dy), ptSeg(bx, by, cx, cy, dx, dy)), Math.min(ptSeg(cx, cy, ax, ay, bx, by), ptSeg(dx, dy, ax, ay, bx, by)));
  }
  static double ptSeg(double px, double py, double ax, double ay, double bx, double by) { double vx = bx - ax, vy = by - ay, l2 = vx * vx + vy * vy, t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - ax) * vx + (py - ay) * vy) / l2)); return Math.hypot(px - ax - vx * t, py - ay - vy * t); }
  public static int SW_CLANGS, SW_PARRY, SW_BIND, SW_BEATEN, SW_SLIDE, SW_BINDEND;
  /** two live blades cross. What follows depends on how they meet: nearly parallel blades slide (the blow goes on); otherwise the strong part of a blade (near the hilt) against the weak part of the other,
   *  the angle, the timing, a held ward, a guard hand, tiredness and the weight of the blow decide: a clean parry (the blow is stopped, the parrier may riposte), a bind (the blades lock and the fighters press),
   *  or the parry is beaten (the blow goes on, weaker, and the parrier is thrown off line). Returns 0 stopped, 1 slides on, 2 beaten. */
  /** which way my blow turns his blade: along the way my tip is moving, across his blade (+1 forward round the shoulder, -1 back) */
  double tangentSign(Crew f) { double tx = f.face * Math.cos(f.swA), ty = -Math.sin(f.swA), d = swTipVx * tx + swTipVy * ty; return d >= 0 ? 1 : -1; }
  /** how much stronger I am than he (for knocking blades aside) */
  double ratioStr(Crew f) { return Math.max(0.6, Math.min(1.8, Math.pow(str() / f.str(), 0.5))); }
  /** a blow that lands is felt: the whole fight holds still for a moment (seconds left of it) */
  public static double hitStop;
  int clang(Crew f, double px, double py) {
    double[] sb = bladeSeg(), fb = f.bladeSeg(); if (sb == null || fb == null) return 1;
    double ax = sb[2] - sb[0], ay = sb[3] - sb[1], bx = fb[2] - fb[0], by = fb[3] - fb[1], al = Math.max(1, Math.hypot(ax, ay)), bl = Math.max(1, Math.hypot(bx, by));
    double cross = Math.abs(ax * by - ay * bx) / (al * bl); if (cross < 0.25) { SW_SLIDE++; return 1; }
    double levA = 1 - Math.min(1, Math.hypot(px - sb[0], py - sb[1]) / al), levD = 1 - Math.min(1, Math.hypot(px - fb[0], py - fb[1]) / bl), P = Nav.CREW_PX;
    double sp = Math.hypot(swTipVx, swTipVy) / P, fu = Math.hypot(f.swTipVx, f.swTipVy) / P; Technique ta = Technique.of(wield()), td = Technique.of(f.wield());
    double sa = ta.power * (0.3 + 0.7 * blowPower) * Math.min(1, sp / 5) * (0.5 + 0.5 * fStam) * (0.6 + 0.4 * levA) * (1 - 0.5 * armHurt) * (riposteT > 0 ? 1.15 : 1);
    double sd = 1.45 * td.power * (Technique.headOnly(f.wield()) ? 0.8 : 1) * (0.35 + 0.65 * levD) * (0.4 + 0.6 * f.fStam) * (f.recoverT > 0 ? 0.45 : 1) * (f.wardT > 0.25 ? 1.3 : 1) * (f.guardT > 0.5 ? 1.2 : 1) * (0.55 + 0.45 * cross) * (1 + 0.4 * Math.min(1, fu / 3)) * (1 - 0.5 * f.armHurt);
    double r = sd / (sa + 0.05); SW_CLANGS++; fStam = Math.max(0, fStam - 0.05); f.fStam = Math.max(0, f.fStam - 0.03); sq.events.add(new double[] { 3, px, py, face });
    try { cp.audio.Sfx.play("clash", 0.7, 0, 0.9 + 0.3 * sq.rnd.nextDouble()); } catch (Throwable e) { /* no sound device */ }
    if (r > 1.25) {                                                                                      // a clean parry: the blow is stopped, the parrier is free to answer
      swCool.put(f, 0.45); f.swCool.put(this, 0.1); strokeOn = false; strokeLen = 0; recoverT = Math.max(recoverT, 0.4 * ta.recover); swTipVx *= -0.3; swTipVy *= -0.3; f.swTipVx *= 0.3; f.swTipVy *= 0.3;
      f.riposteT = 0.9; f.parries++; SW_PARRY++; swAv *= -0.5; f.swAv += tangentSign(f) * 2 * ratioStr(f);      // his blade rebounds off mine, mine is turned aside a little
 knock(-face * 26, -4); lastBind = -1; return 0;
    }
    if (r > 0.7) { SW_BIND++; bindStart(f); bindLev = levA; f.bindLev = levD; knock(-face * 12, -2); f.knock(-f.face * 12, -2); return 0; }   // neither is clearly stronger: the blades lock
    SW_BEATEN++; double kn = tangentSign(f) * ratioStr(f) * Math.min(1.6, 0.7 + 0.5 / Math.max(0.3, r)); f.swAv += kn * 7; f.swWv += kn * 12; f.recoverT = Math.max(f.recoverT, 0.45 * Math.min(1.5, ratioStr(f))); Crew.hitStop = Math.max(Crew.hitStop, 0.04);      // beaten: his blade is knocked aside
    f.fStam = Math.max(0, f.fStam - 0.05); f.bal -= 0.10; f.x -= f.face * 3; f.swCool.put(this, 0.15); lastBind = 1; bindWon++; return 2;   // the parry is beaten
  }
  /** a slow blade laid on his blade is no blow, but it is contact: the blades lock (a bind) and each can press the other aside, the stronger part of the blade and the harder press winning */
  void engage() {
    double[] sb = bladeSeg(); if (sb == null) return;
    for (Crew f : foes()) { if (f.dead() || !f.swordLive || f.main == null || f.gun != null || f.bindWith != null || swCool.containsKey(f) || f.swCool.containsKey(this)) continue;
      double[] fb = f.bladeSeg(); if (fb == null || segDist(sb[0], sb[1], sb[2], sb[3], fb[0], fb[1], fb[2], fb[3]) >= 3.2) continue;
      double ax = sb[2] - sb[0], ay = sb[3] - sb[1], bx = fb[2] - fb[0], by = fb[3] - fb[1], al = Math.max(1, Math.hypot(ax, ay)), bl = Math.max(1, Math.hypot(bx, by)); if (Math.abs(ax * by - ay * bx) / (al * bl) < 0.25) continue;
      double px = (sb[0] + sb[2] + fb[0] + fb[2]) / 4, py = (sb[1] + sb[3] + fb[1] + fb[3]) / 4; double la = 1 - Math.min(1, Math.hypot(px - sb[0], py - sb[1]) / al), ld = 1 - Math.min(1, Math.hypot(px - fb[0], py - fb[1]) / bl);
      bindStart(f); bindLev = la; f.bindLev = ld; sq.events.add(new double[] { 3, px, py, face }); return; }
  }
  void bindStart(Crew f) { bindWith = f; f.bindWith = this; bindT = f.bindT = 0; bindS = 0; bindOff = f.bindOff = 0; bindDev = f.bindDev = 0; bindTh0 = swA; f.bindTh0 = f.swA; bindP = f.bindP = 0; swCool.put(f, 0.2); f.swCool.put(this, 0.2); }
  void bindEnd() { Crew f = bindWith; bindWith = null; bindP = 0; if (f != null && f.bindWith == this) { f.bindWith = null; f.bindP = 0; } }
  /** he lets go of the bind (or is thrown out of it): a moment out of line */
  void bindBreak() { Crew f = bindWith; bindEnd(); recoverT = Math.max(recoverT, 0.35); if (f != null) { swCool.put(f, 0.3); f.swCool.put(this, 0.15); } }
  /** the fighter with the lower id steps the bind: each presses with his hand (how far the mouse is from the locked blade) and his strong part, tiring; the one who presses harder bears the other's blade aside and wins the line */
  public double bindAdv() { return bindWith == null ? 0 : (id <= bindWith.id ? bindS : -bindWith.bindS); }
  void bindStep(double dt) {
    Crew f = bindWith; if (f == null || id > f.id) return; bindT += dt; f.bindT = bindT; swCool.put(f, 0.2); f.swCool.put(this, 0.2);
    double pm = bindP * (0.4 + 0.6 * bindLev) * (0.4 + 0.6 * fStam) * Technique.of(wield()).power, pf = f.bindP * (0.4 + 0.6 * f.bindLev) * (0.4 + 0.6 * f.fStam) * Technique.of(f.wield()).power;
    double N = pm * Math.signum(bindDev) + pf * Math.signum(f.bindDev); bindOff = Math.max(-0.45, Math.min(0.45, bindOff + N * dt * 1.2)); f.bindOff = bindOff;      // the pressure shows: both blades are borne up or down together by whoever presses harder
    bindS += (pm - pf) * dt * 2.2; fStam = Math.max(0, fStam - 0.10 * bindP * dt); f.fStam = Math.max(0, f.fStam - 0.10 * f.bindP * dt);
    if (Math.abs(bindS) > 1 || bindT > 1.6) { SW_BINDEND++;
      Crew w = bindS > 0.15 ? this : bindS < -0.15 ? f : null, l = w == this ? f : w == f ? this : null; bindEnd();
      if (w != null) { w.riposteT = 0.9; w.recoverT = 0; w.swCool.remove(l); l.recoverT = Math.max(l.recoverT, 0.6); l.swTipVx = l.swTipVy = 0; l.knock(-l.face * 30, -6); l.swCool.put(w, 0.15); w.bindWon++; lastBind = w == this ? 1 : -1; }
      else { recoverT = Math.max(recoverT, 0.2); f.recoverT = Math.max(f.recoverT, 0.2); knock(-face * 24, -4); f.knock(-f.face * 24, -4); swCool.put(f, 0.3); f.swCool.put(this, 0.3); }
    }
  }
  void swordHits(double dt) {
    for (java.util.Iterator<java.util.Map.Entry<Crew, Double>> it = swCool.entrySet().iterator(); it.hasNext(); ) { java.util.Map.Entry<Crew, Double> e = it.next(); double v = e.getValue() - dt; if (v <= 0 || e.getKey().dead()) it.remove(); else e.setValue(v); }
    if (bindWith != null && (!swordLive || main == null || dead())) bindEnd();
    if (!swordLive || main == null || dead() || dt <= 0) { wardT = 0; if (!swordLive) { swInit = false; swTipX = swTipY = 0; pushOn = false; blowPower = 0; strokeLen = 0; fStam = Math.min(1, fStam + 0.15 * dt); } return; }
    double P = Nav.CREW_PX, sx = x + face * swLean * LEAN_FWD * P, sy = y - 0.70 * P + swLean * 0.10 * P, hx = sx + face * Math.sin(swA) * swR, hy = sy + Math.cos(swA) * swR;
    double bl = leadLen(), dx = face * Math.sin(swTh), dy = Math.cos(swTh), tx = hx + dx * bl, ty = hy + dy * bl; { double gy0 = y - 1; if (ty > gy0 && hy < gy0) { double k = (gy0 - hy) / (ty - hy); tx = hx + (tx - hx) * k; ty = gy0; } }
    double rtx = tx - x, vx0 = (rtx - swTipX) / dt, vy0 = (ty - swTipY) / dt; boolean first = swTipX == 0 && swTipY == 0; swTipX = rtx; swTipY = ty;       // the tip's own movement: the body's walking and knocks are not blows (the body's speed is added below) if (first || Math.hypot(vx0, vy0) > 60 * P) return;   // (a jump after a turn or teleport is no blow)
    swTipVx += (vx0 - swTipVx) * Math.min(1, dt * 30); swTipVy += (vy0 - swTipVy) * Math.min(1, dt * 30);
    pushOn = pushWant && grip == 1 && fStam > 0.05;
    double uu = Math.hypot(swTipVx, swTipVy) / P; wardT = (uu < 0.6 && recoverT <= 0 && bindWith == null) ? Math.min(1, wardT + dt) : 0; riposteT = Math.max(0, riposteT - dt); if (bindWith != null) bindStep(dt);      // a blade held still is a ward: it parries better and the arm rests
    // a stroke is how far the tip gets from where the stroke began; turning back (or stopping) ends it. A blow needs a long enough stroke to build its power, and every committed stroke leaves the arm slow to come back (the recovery), so waving the mouse about does no harm and costs you
    if (uu > 0.8) { if (!strokeOn) { strokeOn = true; strokeX0 = rtx; strokeY0 = ty; strokeLen = 0; } double ch = Math.hypot(rtx - strokeX0, ty - strokeY0) / P; if (ch >= strokeLen) strokeLen = ch; else if (ch < 0.65 * strokeLen) { endStroke(); strokeOn = true; strokeX0 = rtx; strokeY0 = ty; strokeLen = 0; } }
    else if (strokeOn) { endStroke(); strokeOn = false; strokeLen = 0; }
    if (flickT > 0) { strokeThrust = true; strokeOn = true; strokeLen = Math.max(strokeLen, STROKE_FULL * Technique.of(wield()).stroke * 1.05); }      // the flick is the blow: the lunge carries the tip in
    recoverT = Math.max(0, recoverT - dt); pierceT = Math.max(0, pierceT - dt);
    double axu = Math.abs(swTipVx * dx + swTipVy * dy) / P, need = (axu > 0.7 * uu ? STROKE_FULL : STROKE_CUT) * Technique.of(wield()).stroke; strokeThrust = need == STROKE_FULL; double rise = Math.min(1, strokeLen / need), pw = rise * rise * (3 - 2 * rise); blowPower = pw;
    double drain = (wardT > 0.3 ? -0.03 : 0) + (Math.min(0.30, 0.0065 * uu * uu) + 0.03 * swLean + (guardT > 0.5 ? 0.03 : 0) + (pushOn ? 0.10 : 0)) * (mode == M_PLAYER ? 1.0 : 1.3 - 0.5 * skill) * (Technique.headOnly(wield()) ? 1.3 : 1) / Math.pow(str(), 0.4);      // a head-heavy weapon tires the arm; a strong man tires slower
    fStam = Math.max(0, Math.min(1, fStam + (drain > 0.045 ? -drain : 0.10 - drain * 2) * dt));
    double u = Math.hypot(swTipVx, swTipVy) / P, ax = Math.abs(swTipVx * dx + swTipVy * dy) / P, body = Math.abs(vx) / P; double sp = u + 0.5 * body; if ((sp < 1.6 || pw < 0.3) && bindWith == null && !pushOn) engage(); if (sp < 1.6 && !pushOn) return; if (!pushOn && pw < 0.3) return;       // a tap or a tremble is no blow
    double sc = Math.min(1.0, (sp - 1.6) / 5.0) * (ax > 0.7 * u ? 1.15 : 1.0), force = Technique.of(wield()).power * (ax > 0.7 * u ? Technique.of(wield()).thrustPow : Technique.of(wield()).cutPow) * (1 - 0.5 * armHurt) * (0.3 + 0.7 * pw) * (riposteT > 0 ? 1.2 : 1) * (0.12 + 0.88 * Math.min(1, fStam / 0.45)) * Math.pow(str(), 0.7);      // a spent arm hits like a slap; the riposte comes with the other's blade out of line
    for (Crew f : foes()) { if (f.dead() || f.mode == M_SLEEP || swCool.containsKey(f)) continue; double[] hb = f.hitBox(); boolean hit = false;
      if (f.swordLive && f.main != null && f.gun == null) { double[] fb = f.bladeSeg(); if (fb != null && segDist(hx, hy, tx, ty, fb[0], fb[1], fb[2], fb[3]) < 3.2) { int cr = clang(f, (hx + tx + fb[0] + fb[2]) / 4, (hy + ty + fb[1] + fb[3]) / 4); if (cr == 0) continue; if (cr == 2) force *= 0.6; } }   // the blades meet: they ring and the blows are stopped
      double hpy = 0, hpx = 0, hf = Technique.headOnly(wield()) ? 0.66 : 0, ox0 = hx + (tx - hx) * hf, oy0 = hy + (ty - hy) * hf; for (int i = 0; i <= 6 && !hit; i++) { double px = ox0 + (tx - ox0) * i / 6, py = oy0 + (ty - oy0) * i / 6; hit = Math.abs(px - f.x) <= hb[0] && Math.abs(py - (f.y - hb[2])) <= hb[1]; hpx = px; hpy = py; }
      double[][] bb = f.bodyBones(); int bone = -1;       // with the jointed body drawn, the blow meets its real bones (capsules), not one box
      if (bb != null && !pushOn) { hit = false; double bestD = 1.0; for (int i = 0; i < bb.length; i++) { double dd = segDist(ox0, oy0, tx, ty, bb[i][0], bb[i][1], bb[i][2], bb[i][3]) - bb[i][4]; if (dd < bestD) { bestD = dd; bone = i; } }
        if (bone >= 0) { hit = true; double mx = (bb[bone][0] + bb[bone][2]) / 2, my = (bb[bone][1] + bb[bone][3]) / 2, bd = 1e9; for (int i = 0; i <= 12; i++) { double px = ox0 + (tx - ox0) * i / 12, py = oy0 + (ty - oy0) * i / 12, d2 = Math.hypot(px - mx, py - my); if (d2 < bd) { bd = d2; hpx = px; hpy = py; } } } }
      if (hit && pushOn) { swCool.put(f, 0.12); f.knock(face * 70, -15); f.hitT = Math.max(f.hitT, 0.25); continue; }                 // the shove: no cut, the foe is driven back and off balance
      if (hit) { Weapon wm = wield(); double zh = (f.y - hpy) / (2 * hb[2]), zm; String zn;       // height of the hit on his body, 0 feet .. 1 crown
        boolean onHand = f.swordLive && Math.hypot(hpx - f.swHx, hpy - f.swHy) < 0.14 * P;
        if (onHand) { zm = 0.55; zn = "hand"; f.armHurt = Math.min(0.8, f.armHurt + 0.25 * force); } else if (bone >= 2 && bone <= 5) { zm = 0.7; zn = "arm"; f.armHurt = Math.min(0.8, f.armHurt + (bone <= 3 ? 0.2 : 0.05) * force); } else if (bone >= 6) { zm = 0.65; zn = "leg"; f.legHurt = Math.min(0.8, f.legHurt + 0.3 * force); } else if (bone == 1) { zm = 1.0; zn = "body"; } else if (bone == 0) { zm = 1.8; zn = "head"; f.hitT = Math.max(f.hitT, 0.6); } else if (zh > 0.84) { zm = 1.8; zn = "head"; f.hitT = Math.max(f.hitT, 0.6); } else if (zh > 0.42) { zm = 1.0; zn = "body"; if (zh > 0.6 && Math.abs(hpx - f.x) > 0.5 * hb[0]) f.armHurt = Math.min(0.8, f.armHurt + 0.12 * force); } else { zm = 0.65; zn = "leg"; f.legHurt = Math.min(0.8, f.legHurt + 0.3 * force); }
        Tissue.Hit th; { String fam = wm.family; int kd = fam.equals("blunt") || grip == 2 ? 2 : strokeThrust && (fam.equals("rapier") || fam.equals("dagger") || fam.equals("polearm") || fam.equals("twohand") || fam.equals("sabre")) ? 1 : 0; th = null; if (bb != null && bone >= 0 && kd != 2) { double pxm = P / 1.65, vv = Math.hypot(swTipVx, swTipVy) / pxm * Math.pow(str(), 0.35), q = 0.5 + 0.5 * Math.min(1, force); double[] cb = bb[bone]; double ux = cb[2] - cb[0], uy = cb[3] - cb[1], ul2 = Math.max(1e-6, ux * ux + uy * uy), ct = Math.max(0, Math.min(1, ((hpx - cb[0]) * ux + (hpy - cb[1]) * uy) / ul2)), off = Math.hypot(hpx - (cb[0] + ux * ct), hpy - (cb[1] + uy * ct));
          th = Tissue.blow(wm, kd == 1, vv, swTipVx, swTipVy, bone, cb[0], cb[1], cb[2], cb[3], ct, off, cb[4], q); if (Boolean.getBoolean("cp.dbgtissue")) System.err.println("TISSUE " + wm.family + (kd == 1 ? " thrust" : " cut") + " bone " + bone + " v " + String.format("%.1f", vv) + " m/s E " + String.format("%.0f", th.energyJ) + " J depth " + String.format("%.1f", th.depthCm) + "/" + String.format("%.1f", th.thickCm) + " cm pen " + String.format("%.2f", th.pen) + (th.through ? " THROUGH" : "") + (th.boneStop ? " BONE" : "") + (th.bounced ? " BOUNCE" : "") + (th.ribs > 0 ? " ribs" + th.ribs : "") + (th.glance ? " GLANCE" : "") + (th.fracture ? " FRACTURE" : "") + (th.spine ? " SPINE" : "") + " type" + th.boneType + " dmgF " + String.format("%.2f", th.dmgF)); }
        f.woundAt(kd, bone, bb, hpx, hpy, swTipVx, swTipVy, th != null ? 0.2 + 0.8 * th.pen : 0.3 + 0.7 * Math.min(1, force)); if (th != null) { if (th.fracture) { if (bone == 1) { f.fStam = Math.max(0, f.fStam - 0.25); f.bal = Math.max(0, f.bal - 0.2); } else if (bone >= 2 && bone <= 5) f.armHurt = Math.min(0.8, f.armHurt + 0.4); else if (bone >= 6) { f.legHurt = Math.min(0.8, f.legHurt + 0.4); f.bal = Math.max(0, f.bal - 0.4); } else if (bone == 0) f.hitT = Math.max(f.hitT, 0.9); } if (th.spine) { f.bal = 0; f.legHurt = 0.8; } if (th.glance) recoverT = Math.max(recoverT, 0.12); }
        if (th != null && kd == 1 && !th.bounced) { pierceT = 0.2 + 0.6 * th.pen; recoverT = Math.max(recoverT, th.stuck); } else if (kd == 1 && bb != null) pierceT = 0.3; }      /* a stab: the blade goes in as far as its energy takes it, is drawn behind the man it pierces, and has to be freed again */  lastZone = zn; SW_ZONE[zn.equals("head") ? 0 : zn.equals("body") ? 1 : zn.equals("leg") ? 2 : 3]++; riposteT = 0; double dmg = (wm.dmin + (wm.dmax - wm.dmin) * sc) * force * zm * (f.rd != null ? 1.3 : 1.0) * (th != null ? th.dmgF : 1.0) * LETHAL * (0.9 + 0.2 * sq.rnd.nextDouble()); swCool.put(f, 0.45); if (grip == 2) f.hitT = Math.max(f.hitT, 0.5); /* the hilt end stuns */ if (sailor != null) sailor.xp += Roster.XP_HIT; labor(0.15); SW_HITS++; Crew.hitStop = Math.max(Crew.hitStop, Math.min(0.09, 0.02 + 0.05 * Math.min(1, force) + (f.hp <= 0 ? 0.03 : 0))); f.hurt(dmg, this); { double kx = (swTipVx * 0.12) * (th != null ? th.knockF : 1), ky = (swTipVy * 0.12 - 30) * (th != null ? th.knockF : 1), km = Math.hypot(kx, ky), kmax = 430 * (wm.family.equals("blunt") ? 1.15 : 1) * Math.pow(str(), 0.5) / Math.pow(f.str(), 0.6); if (km > kmax) { kx *= kmax / km; ky *= kmax / km; } f.knock(kx, ky); }      /* a man is thrown a few body lengths at most, however fast the hand swings (the cursor has no speed limit) */ } }
  }
  // ---- the crew fence: no canned swing and no dice. They move an imaginary mouse (measure, wind up, thrust or cut, recover) and the same arm, lunge, guard and blade-speed rules do the rest
  int fsPh; double fsErrX, fsErrY, fsGuard, fsT, fsRest, fsThreat, fsDur; boolean fsThrust;
  /** for tests and the HUD: the fencer's stage (0 on guard, 1 winding up, 2 the blow, 3 recovering) and how long he will rest before the next blow */ public int fenceStage() { return fsPh; } public double fenceRest() { return fsRest; }
  /** fear 0..1: what he sees (a great blade swung fast, close by), his wounds and his nerve; blows landed steady him, blows taken shake him. A frightened fencer shakes, reacts late, keeps out of reach, strikes only at a sure opening, and at the end yields */
  public double fear; public boolean yielded;
  /** how frightening a fighter is to look at: a long two-hand blade is terrible, more so swung fast and close */
  public double menace(double gap) {
    Weapon w = main; if (w == null || dead()) return 0; double P = Nav.CREW_PX, sp = Math.min(1, Math.hypot(swTipVx, swTipVy) / (5 * P));
    double size = Math.max(0, Math.min(1, (w.lenM - 0.9) / 1.2)) * 0.6 + (w.hands == 2 ? 0.15 : 0) + 0.25 * sp;
    double near = Math.max(0.5, Math.min(1.2, 1.4 - gap / (3 * P))); return Math.min(1, size * near * (0.75 + 0.25 * (hp / maxHp)));
  }
  void fearUpdate(double dt, double gap, double R, double P) {
    if (yielded) return; double nerve = Math.max(0, Math.min(1, cour())), want = tgt.menace(gap) * (1.1 - 0.8 * nerve) + (1 - hp / maxHp) * 0.45 * (1.1 - 0.5 * nerve) + 0.3 * armHurt + 0.2 * legHurt;
    fear += Math.max(-0.25 * dt, Math.min(0.5 * dt, want - fear)); fear = Math.max(0, Math.min(1, fear));
    if (fear > 0.93 && hp < 0.6 * maxHp) { yielded = true; fear = 1; }
  }
  boolean fenceable() { return main != null && gun == null && !style.gunOnly && !flailWeapon() && mode != M_PLAYER && !"pistol".equals(main.family); }
  /** how far the blade tip can get from the shoulder, in px */
  public double fenceReach() { return armL() + main.lenPx() * (1 - Math.max(0, main.gripA)); }
  void fenceBrain(double dt, double ad, boolean sameDeck) {
    swordLive = false; guardWant = false; if (!fenceable() || !sameDeck || tgt == null || tgt.dead()) { fsPh = 0; return; }
    double k = K(), P = Nav.CREW_PX, R = fenceReach(), L = armL(), sk = Math.max(0.3, Math.min(1, skill)); double[] hb = tgt.hitBox(); double gap = ad - hb[0], tx0 = tgt.x, ty0 = tgt.y - hb[2]; if (tgt.rd != null && tgt.mode != M_DEAD) { double[][] tb = tgt.bodyBones(); double bd = 1e9; if (tb != null) for (double[] b : tb) for (int e = 0; e < 4; e += 2) { double dd = Math.abs(b[e] - x); if (dd < bd) { bd = dd; tx0 = b[e]; ty0 = b[e + 1]; } } gap = Math.max(0, Math.abs(tx0 - x) - 4); }      /* a lying man: the target is the nearest part of him */
    fearUpdate(dt, gap, R, P);
    if (yielded) { fsPh = 0; return; }
    if (gap > R + LEAN_FWD * P + 12 * k) { fsPh = 0; return; }                                   // out of reach: just walk in
    swordLive = true; fOn = true; fHold = false; fsT += dt; fsRest -= dt;
    if (bindWith != null) {                                                                        // locked blade to blade: press with the hand; a skilled fencer who is losing lets go in time
      double adv = bindAdv(), pr = (0.35 + 0.55 * sk) * (1 - 0.5 * fear), a0 = bindTh0 + (adv < -0.55 && sk > 0.55 ? 0.9 : pr * 0.5), rr = 0.6 * L, sy0 = y - 0.70 * P;
      fMx = x + face * Math.sin(a0) * rr; fMy = sy0 + Math.cos(a0) * rr; fsPh = 0; fsGuard = 0; return;
    }
    double sy = y - 0.70 * P, cy = ty0, ux = tx0 - x, uy = cy - sy, un = Math.max(1, Math.hypot(ux, uy));
    boolean threat = tgt.swordLive && (tgt.fsPh == 1 || tgt.fsPh == 2 || Math.hypot(tgt.swTipVx, tgt.swTipVy) > 2.0 * P) && gap < R + 16 * k;                 // his blade is coming
    if (threat) SW_THREAT++; fsThreat = threat ? fsThreat + dt : 0; double react = (0.34 - 0.24 * sk) * (0.6 + 0.8 * ((id * 37 % 10) / 10.0)) * (1 + fear);
    boolean opening = tgt.guardT < 0.3; boolean hold = !opening && sk > 0.55 && sq.rnd.nextDouble() < sk;         // a skilled fencer waits for the guard to drop
    if (fsPh == 0) {
      fMx = x + ux / un * 0.6 * L; fMy = sy + uy / un * 0.6 * L;                                  // on guard: the point toward him
      fsGuard -= dt; if (fsThreat > react && fsGuard <= 0 && oneHanded() && sq.rnd.nextDouble() < 0.5 + 0.5 * sk) fsGuard = 0.35; guardWant = fsGuard > 0; if (guardWant) SW_GUARD++;
      if (threat && fsThreat > react && sk > 0.4 && tgt.swordLive) { double[] tb = tgt.bladeSeg(); if (tb != null) { fMx = tb[0] + 0.65 * (tb[2] - tb[0]); fMy = tb[1] + 0.65 * (tb[3] - tb[1]); } }      // a parry: meet his blade with the strong part of mine, on his weak part
      boolean nerveFails = fear > 0.5 && !(tgt.fsPh == 3 || tgt.recoverT > 0.1 || tgt.fStam < 0.15) && sq.rnd.nextDouble() < fear;      // he dare not strike unless the foe is open
      if (nerveFails) guardWant = oneHanded();
      boolean rip = riposteT > 0.2 && sk > 0.45; if ((fsRest <= 0 || rip) && !guardWant && (!hold || rip) && (!nerveFails || rip) && fStam > 0.15 && gap <= R + 0.2 * P * k) { fsErrX = (sq.rnd.nextDouble() - 0.5) * 0.6 * P * (1 - sk); fsErrY = (sq.rnd.nextDouble() - 0.5) * 0.6 * P * (1 - sk); Technique tqa = Technique.of(wield()); fsThrust = tqa.thrustPow < 0.2 ? false : tqa.cutPow < 0.2 ? true : (gap > 0.6 * R || sq.rnd.nextDouble() < 0.5); SW_STRIKES++; fsPh = 1; fsT = 0; fsDur = 0.16 + 0.22 * (1 - sk); }
    } else if (fsPh == 1) {                                                                       // wind up: the thrust draws the hand back, the cut rises behind the head
      if (fsThrust) { fMx = x + ux / un * 0.3 * L; fMy = sy + uy / un * 0.3 * L; } else { fMx = x - face * 0.3 * L; fMy = sy - 0.95 * L; }
      if (fsT > fsDur) { fsPh = 2; fsT = 0; fsDur = fsThrust ? 0.24 : 0.30; }
    } else if (fsPh == 2) {                                                                       // the blow
      if (fsThrust) { fMx = x + ux / un * (un + 6 * k) + fsErrX; fMy = sy + uy / un * (un + 6 * k) + fsErrY; }
      else { double f = Math.min(1, fsT / fsDur); fMx = tx0 + face * 4 * k + fsErrX; fMy = (cy - 0.5 * P) + (0.8 * P) * f; }
      if (fsT > fsDur) { fsPh = 3; fsT = 0; }
    } else {                                                                                      // recover
      fMx = x + ux / un * 0.5 * L; fMy = sy + uy / un * 0.5 * L; guardWant = oneHanded() && sq.rnd.nextDouble() < 0.02 + 0.02 * sk;
      if (fsT > 0.18 + 0.4 * (1 - sk)) { fsPh = 0; fsRest = 0.1 + 0.5 * (1 - sk) + sq.rnd.nextDouble() * 0.35; }
    }
    double tr = 0.10 * P * (1 - sk * (1 - 0.8 * fear)) * (1.5 - fStam) * (1 + 1.5 * fear), ph = sq.t * 8 + id * 1.9; fMx += Math.sin(ph) * tr; fMy += Math.cos(ph * 0.83) * tr;      // the hand of a green fencer shakes, more when he is tired
  }
  /** the arm to the mouse (a two-bone reach from the shoulder), with a top turning speed so a flick whips and does not teleport */
  void flailArm(double dt) {
    double P = Nav.CREW_PX, dm[] = CrewRig.dims(fig), l1 = dm[2], l2 = dm[3], L = l1 + l2; if (mode == M_PLAYER) playerFace(dt);
    double tx = (fMx - x) * face, ty = fMy - (y - 0.70 * P), th = Math.atan2(tx, ty), r = Math.hypot(tx, ty);
    double rr0 = Math.max(0.35 * L, Math.min(0.98 * L, r));
    if (!flInit) { flTh = flThT = th; flR = flRT = rr0; flW = flRv = 0; flInit = true; }
    double dd = th - flThT; while (dd > Math.PI) dd -= 2 * Math.PI; while (dd < -Math.PI) dd += 2 * Math.PI; double lp = 1 - Math.exp(-dt / 0.045); flThT += dd * lp; flRT += (rr0 - flRT) * lp;       // the mouse is smoothed first: a shaky hand or a jumping target does not shake the arm
    double d = flThT - flTh; while (d > Math.PI) d -= 2 * Math.PI; while (d < -Math.PI) d += 2 * Math.PI;
    double w0 = 12, acc = w0 * w0 * d - 2 * w0 * flW; flW += Math.max(-260, Math.min(260, acc)) * dt; flW = Math.max(-17, Math.min(17, flW)); flTh += flW * dt;       // a critically damped spring: the arm eases into the aim and out of it, no snap and no overshoot
    double accR = 14 * 14 * (flRT - flR) - 2 * 14 * flRv; flRv += accR * dt; flRv = Math.max(-3 * L, Math.min(3 * L, flRv)); flR = Math.max(0.35 * L, Math.min(0.98 * L, flR + flRv * dt));
    double[] ik = CrewRig.ik(new double[] { 0, 0 }, new double[] { Math.sin(flTh) * flR, Math.cos(flTh) * flR }, l1, l2); J[6] = ik[0]; J[7] = ik[1]; J[12] = 0;
  }
  /** blows by the ball (or the whip's tip): the harm grows with the square of its speed and with what it weighs; a fast ball can come back on its own master */
  void flailHits(double dt) {
    for (java.util.Iterator<java.util.Map.Entry<Crew, Double>> it = fCool.entrySet().iterator(); it.hasNext(); ) { java.util.Map.Entry<Crew, Double> e = it.next(); double v = e.getValue() - dt; if (v <= 0 || e.getKey().dead()) it.remove(); else e.setValue(v); }
    fSelfCool = Math.max(0, fSelfCool - dt); if (!flailWeapon() || dead()) return;
    int n = main.chains != null ? main.chains.size() : main.chain2 ? 2 : 1; java.util.List<cp.draw.Chain.State> bl = cp.draw.Chain.balls(this, main.id, n); if (bl.isEmpty()) return;
    for (cp.draw.Chain.State b : bl) {
      if (b.spd < 3.0) continue; double bx = x + stX + face * b.cx, by = y + b.cy, vx = face * b.cvx, vy = b.cvy, sc = Math.min(1.6, (b.spd / 9) * (b.spd / 9) * (0.5 + 0.1 * b.mass));
      for (Crew f : foes()) { if (f.dead() || f.mode == M_SLEEP || fCool.containsKey(f)) continue; double[] hb = f.hitBox();
        if (Math.abs(bx - f.x) <= hb[0] + b.rad && Math.abs(by - (f.y - hb[2])) <= hb[1] + b.rad) {
          double dmg = main.dmax * sc * (0.8 + 0.2 * sq.rnd.nextDouble()); fCool.put(f, 0.4); if (sailor != null) sailor.xp += Roster.XP_HIT; f.hurt(dmg, this); f.knock(vx * 0.35, vy * 0.35 - 40); } }
      if (b.spd > 8 && fSelfCool <= 0) { double[] hb = hitBox(); if (Math.abs(bx - x) <= hb[0] && Math.abs(by - (y - hb[2])) <= hb[1]) { fSelfCool = 1.2; hurt(main.dmax * sc * 0.4, null); } }     // the ball comes back on him
    }
  }
  public void playerUpdate(double dt, double dx, double dy, boolean run, int attack) {
    flailLive = flailWeapon() && fHold && fOn && atk == null && pm == 0 && !dead() && blockT <= 0 && hitT <= 0 && !helmLock; if (!flailLive) flInit = false;
    swordLive = fightOn && fOn && !flailWeapon() && main != null && atk == null && pm == 0 && !jumping && !climbing && !dead() && rd == null && getT <= 0.9 && blockT <= 0 && hitT <= 0 && !helmLock; pupLive = swordLive || flailLive || (fightOn && main != null && atk == null && !climbing && !dead() && !helmLock && rd == null); if (!swordLive) { swInit = false; swTipX = swTipY = 0; }
    try { playerUpdate1(dt, dx, dy, run, flailLive || swordLive ? -1 : attack); } finally { flailHits(dt); swordHits(dt); }
  }
  void playerUpdate1(double dt, double dx, double dy, boolean run, int attack) {
    double px = x, py = y, pvx = vx, pvy = vy, pes = es, pls = ladS, pld = ladD; int pea = ea, peb = eb, ppn = pn, ppm = pm; boolean pcl = climbing, pjm = jumping; Body.RopeRt pl = lad;
    boolean wasIn = behindHull(px, py);
    playerUpdate0(dt, dx, dy, run, attack);
    if (!wasIn && behindHull(x, y) && !wallGap(x, y - 22) && !wallGap(px, py - 22) && !(ea >= 0 && (sq.stairEdge(ea, eb) || sq.stairEdge(eb, ea) || sq.ladderEdge(ea, eb) || sq.ladderEdge(eb, ea)))) {
      boolean fell = ppm == 3 || pjm;
      x = px; y = py; vx = Math.min(0, pvx); vy = Math.min(pvy, 0); es = pes; ea = pea; eb = peb; pn = ppn; pm = ppm; climbing = pcl; jumping = pjm; lad = pl; ladS = pls; ladD = pld; if (fell) { int n = outerNode(px, py, 90); if (n >= 0) { jumping = false; pm = 0; climbing = false; vx = vy = 0; settle(n); } }      // the planking is a wall: the captain gets inside only by a stair, a ladder, a door or an opening, never any other way
    }
  }
  /** behind the planking of the hull: below the weather deck and inside the outline */
  boolean behindHull(double px, double py) { return sq.body != null && inHull(px, py - 22); }   // his head inside the outline: the outline is the planking, on top and on the sides alike (a well deck far below the highest point is open air, not inside)
  void playerUpdate0(double dt, double dx, double dy, boolean run, int attack) {
    Nav nav = sq.nav; onTop = checkTop(); pAtkCool = Math.max(0, pAtkCool - dt);
    if (atk != null) {                                                        // a swing in progress: he stands and finishes it
      attacking(dt); if (atk == null) { pAtkCool = 0.12; act = CrewAnim.A_GUARD; } pose(dt); return;
    }
    if (blockT > 0) { act = CrewAnim.A_BLOCK; pose(dt); return; }
    if (hitT > 0) { act = CrewAnim.A_HIT; pose(dt); return; }
    if (helmLock) { x = nav.nodes.get(pn)[0]; y = Math.min(nav.nodes.get(pn)[1], sq.helmY); act = CrewAnim.A_IDLE; ea = eb = -1; pm = 0; jumpReq = false; pose(dt); return; }
    if (gun != null && !loaded && reloadT > 0 && pm == 0 && ea < 0) { act = CrewAnim.A_RELOAD; pose(dt); return; }                 // the captain loads his gun: he stands and does it
    if (pm == 3) { jumpReq = false; airStep(dt, dx, dy, run); return; }
    if (pm == 1) { ladderStep(dt, dx, dy, run); return; }
    if (pm == 2) { wallStep(dt, dx, dy); return; }
    if (pm == 4) { hangStep(dt, dx, dy); return; }
    crouch = dy > 0 && !stairNear() && (ea < 0 || !(sq.stairEdge(ea, eb) || sq.stairEdge(eb, ea) || sq.ladderEdge(ea, eb) || sq.ladderEdge(eb, ea)));
    if (jumpReq) { jumpReq = false; boolean onStairEdge = ea >= 0 && (sq.stairEdge(ea, eb) || sq.stairEdge(eb, ea));
      if (dy > 0) { if (tryLadder(true)) { ladderStep(dt, 0, 0, run); return; } if (onTop && ea < 0 && tryWall()) { wallStep(dt, 0, 0); return; } }
      if (!onStairEdge) { takeoff(dx, run, jumpV()); airStep(dt, dx, dy, run); return; } }
    if (dy < 0 && ea < 0 && !stairNear() && tryLadder(false)) { ladderStep(dt, 0, dy, run); return; }
    if (attack >= 0 && pAtkCool <= 0 && playerGun()) { if (atk != null) { attacking(dt); pose(dt); return; } if (reloadT > 0) { act = CrewAnim.A_RELOAD; pose(dt); return; } }
    else if (attack >= 0 && pAtkCool <= 0 && main == null) { startSwing(attack); if (atk != null) { attacking(dt); pose(dt); return; } }
    double v = (run ? RUN : WALK) * K() * slopeF(dx) * snowF() * (getT > 0 ? 1 - 0.75 * Math.min(1, getT / 1.6) : 1); if (swordLive) v *= 0.85; if (lungeUsed && lungeT <= 0 && mode == M_PLAYER && CURSOR_LEAD) v *= 1.2; if (lungeGo) { double vb = v * 3.2; lgBudget -= (vb - v) * dt; v = vb; } boolean moved = false, onStair = false;      // fencing footwork: he moves in steps, pushing off with each, not in a steady glide

    final double px0 = x, py0 = y;
    if (ea >= 0 && dx == 0 && dy != 0 && !(sq.stairEdge(ea, eb) || sq.stairEdge(eb, ea))) { pn = es < 0.5 ? ea : eb; double[] sn = nav.nodes.get(pn); x = sn[0]; y = sn[1]; ea = eb = -1; }   // W / S while standing on a deck: settle on the nearest node, so a hatch within reach can be taken
    if (ea < 0) {                                                             // standing on a node: pick the edge that best follows the wish
      if (pn < 0) pn = nav.nearest(x, y, 60); if (pn < 0) { pose(dt); return; }
      int best = -1, from = pn; double bs = 0.3;
      if (dx != 0 || dy != 0) {
        double[] cand = null;                                                  // the nodes he may step from: where he stands, and (for W / S) any node within a hatch's reach
        java.util.ArrayList<Integer> src0 = new java.util.ArrayList<>(); src0.add(pn);
        if (dy != 0) { double[] a0 = nav.nodes.get(pn); for (int k = 0; k < nav.nodes.size(); k++) { double[] q = nav.nodes.get(k); if (k != pn && Math.abs(q[0] - a0[0]) < 12 && Math.abs(q[1] - a0[1]) < 10 && !joined(pn, k) && q[2] != Nav.K_STAIR) src0.add(k); } }      // the steps of the stair he is on are not another hatch to go through (he used to jump back up them at the stair's end)
        for (int node : src0) { double[] a = nav.nodes.get(node);
          for (Nav.Edge e0 : nav.adj.get(node)) {
            double[] q0 = nav.nodes.get(e0.to); boolean zero = Math.hypot(q0[0] - a[0], q0[1] - a[1]) < 0.6;           // a stair's end sits on the floor node: look through that join to the stair's own steps
            for (Nav.Edge e : zero ? nav.adj.get(e0.to) : java.util.Collections.singletonList(e0)) {
              int sc0 = zero ? e0.to : node; if (e.to == node || e.to == sc0) continue; double[] sp = nav.nodes.get(sc0), q = nav.nodes.get(e.to); double vx = q[0] - sp[0], vy = q[1] - sp[1], l = Math.hypot(vx, vy); if (l < 1e-6) continue;
              double sc = dx * vx / l + dy * vy / l * 0.7; if (node != pn) sc -= 0.05; if (sc > bs) { bs = sc; best = e.to; from = sc0; }
            }
          }
        }
      }
      if (best >= 0 && nav.hole != null && best < nav.hole.length && nav.hole[best]) { best = -1; path = new int[0]; }   // the deck ahead is shot away: he stops at the edge
      if (best >= 0) { ea = from; eb = best; es = 0; pn = from; }
      else if (dx != 0 && pn >= 0 && doorAhead(pn, dx)) { takeoff(dx, run, 0); airStep(dt, dx, dy, run); return; }   // out through a hull door
      else if (dx != 0 && pn >= 0 && nav.nodes.get(pn)[2] == Nav.K_TOP && sq.endNode(pn, dx)) {   // walking off the end of the weather deck: unless a wall of the hull is right there, then he just stands
        if (wallAhead(dx)) { x = nav.nodes.get(pn)[0]; y = nav.nodes.get(pn)[1]; face = dx > 0 ? 1 : -1; act = CrewAnim.A_IDLE; runs = false; pose(dt); return; }
        takeoff(dx, run, 0); airStep(dt, dx, dy, run); return; }
    }
    if (ea >= 0) {
      double[] a = nav.nodes.get(ea), q = nav.nodes.get(eb); double vx = q[0] - a[0], vy = q[1] - a[1], l = Math.max(1e-6, Math.hypot(vx, vy)), m = dx * vx / l + dy * vy / l * 0.7;
      double dir = m > 0.2 ? 1 : m < -0.2 ? -1 : 0; onStair = sq.stairEdge(ea, eb) || sq.stairEdge(eb, ea);
      es += dir * v * dt / l; moved = dir != 0;
      if (es >= 1) { es = 0; pn = eb; ea = eb = -1; x = q[0]; y = q[1]; if (nav.nodes.get(pn)[2] != Nav.K_STAIR) onStair = false; }       // stepped off the stair onto the floor: the walking pose, not another stair step
      else if (es <= 0) { es = 0; pn = ea; ea = eb = -1; x = a[0]; y = a[1]; if (nav.nodes.get(pn)[2] != Nav.K_STAIR) onStair = false; }
      else { x = a[0] + vx * es; y = a[1] + vy * es; }
    } else { double[] a = nav.nodes.get(pn); x = a[0]; y = a[1]; }
    if (dx != 0) face = dx > 0 ? 1 : -1;
    if (moved && Math.hypot(x - px0, y - py0) < 0.02) moved = false;           // pushing against an end or a corner: he stands, he does not walk on the spot
    if (moved) { phase += v * dt / (13.0 * K()) * Math.PI; act = onStair && sq.ladderEdge(ea >= 0 ? ea : pn, ea >= 0 ? eb : pn) ? CrewAnim.A_CLIMB : onStair ? CrewAnim.A_STAIR : crouch ? CrewAnim.A_CRAWL : run ? CrewAnim.A_RUN : CrewAnim.A_WALK; runs = run; } else { act = CrewAnim.A_IDLE; runs = false; }
    pose(dt);
  }
  /** the body as a box for hits: {half width, half height, height of the centre above the feet} in design px; a crouching, sitting or kneeling sailor is a lower box, a standing one as tall as he is drawn */
  public double[] hitBox() { double p = Nav.CREW_PX; if (rd != null && mode != M_DEAD) return new double[] { 0.45 * p, 0.22 * p, 0.10 * p };      /* lying down: long and low, and the foe stabs at the ground, not at the air where he stood */ boolean low = crouch || act == CrewAnim.A_SIT; return low ? new double[] { 0.19 * p, 0.34 * p, 0.34 * p } : new double[] { 0.17 * p, 0.5 * p, 0.5 * p }; }
  /** the slope (design y per x, y down) of the stair / floor edge he is standing on or walking along; 0 on a node or a ladder. The sprite bends its legs onto it (CaptainSprite). */
  public double slope() {
    if (ea < 0 || eb < 0 || sq == null) return 0; double[] a = sq.nav.nodes.get(ea), q = sq.nav.nodes.get(eb), vx = { q[0] - a[0] };
    if (Math.abs(vx[0]) < 3) return 0; return Math.max(-Nav.MAX_SLOPE, Math.min(Nav.MAX_SLOPE, (q[1] - a[1]) / vx[0]));
  }
  /** a wall of the hull right in front of him at the height of his body: nothing to step into */
  boolean wallAhead(double dx) {
    double nx = x + Math.signum(dx) * 9, hy = y - 22; if (!openAt(nx, hy)) return true;
    return inHull(x, hy) != inHull(nx, hy) && !wallGap(nx, hy) || inHull(x, hy) != inHull(x + Math.signum(dx) * 15, hy) && !wallGap(x + Math.signum(dx) * 15, hy);
  }
  boolean stairNear() { Nav nav = sq.nav; for (int k = 0; k < nav.nodes.size(); k++) { double[] q = nav.nodes.get(k); if (Math.abs(q[0] - x) < 12 && Math.abs(q[1] - y) < 10) for (Nav.Edge e : nav.adj.get(k)) if (sq.stairEdge(k, e.to) || sq.stairEdge(e.to, k)) return true; } return false; }
  /** a sword attack: 0 slash, 1 overhead cut, 2 thrust, 3 backhand, 4 rising cut, 5 pommel strike (the weapon's own attacks; a weapon that lacks one uses the nearest it has) */
  void startSwing(int variant) {
    CrewAnim.Atk[] A = style.atk; ArrayList<CrewAnim.Atk> mel = new ArrayList<>(); for (CrewAnim.Atk a : A) if (a.kind == 0) mel.add(a); if (mel.isEmpty()) return;
    CrewAnim.Atk pick = null; String want = new String[] { "slash", "overhead", "thrust", "backhand", "rising", "pommel", "finisher" }[Math.max(0, Math.min(6, variant))];
    for (CrewAnim.Atk a : mel) if (a.name != null && a.name.contains(want)) pick = a; if (pick == null) pick = mel.get(variant % mel.size());
    atk = pick; actT = 0; u = 0; hitDone = false; act = CrewAnim.A_ATTACK; tgt = null; double best = pick.maxR * 1.15 + 8 * K();
    for (Crew c : foes()) { if (c.dead() || c.mode == M_SLEEP || c.mode == M_WATER) continue; double dxx = c.x - x; if (dxx * face < -4 * K() || Math.abs(c.y - y) > 22 * K()) continue; double d = Math.abs(dxx); if (d < best) { best = d; tgt = c; } }
    lethalSwap();
  }
  /** what the sailor carries: a weapon in the working hand and one in the other (a two-hander takes both hands) */
  public void arm(Weapon m, Weapon o) { if (m != null && m.hands == 2) o = null; main = m; off = o; style = CrewAnim.style(m, o); loaded = true; issueGun(); }
  // ------------------------------------------------------------------ the real firearm (see Firearms): its stats drive reload, range, aim, misfire and the pouch
  /** the gun he carries (null: the old fixed pistol), the load in it, the rounds left in his pouch, the shots left in the gun */
  public Firearms.Gun gun; public Firearms.Load fload; public int pouch, left;
  static boolean hasPistol(Weapon w) { return w != null && w.family.equals("pistol"); }
  /** the player's side: the captain, or a sailor of the roster */
  boolean playerSide() { return mode == M_PLAYER || sailor != null && sailor.id >= 0; }
  /** rounds he can still load: a sailor's pouch; the captain takes his straight from the ship's stores */
  public int roundsLeft() { return mode == M_PLAYER && fload != null && Roster.R != null ? Roster.R.rounds.getOrDefault(fload.id, 0) : pouch; }
  public boolean gunLoaded() { return loaded; } public boolean gunReloading() { return reloadT > 0 && !loaded; }
  /** the gun in his hands: a catalogue gun he was handed from the stock (its own id), else (a generic pistol) a pistol or revolver of the year, the same one every time (from his number),
   *  the guns the captain bought first. Quest guns are never issued. The load is the best the gun takes: a sailor of the player's takes it from the ship's rounds, an enemy has his own. */
  void issueGun() {
    if (gun != null && sailor != null && sailor.id >= 0 && fload != null && Roster.R != null) { Roster.R.rounds.merge(fload.id, pouch, Integer::sum); sailor.rounds = 0; }   // handing back what he carried before the change
    gun = null; fload = null; pouch = 0; left = 0; if (!Variants.ON) return;
    int year = Firearms.year(Roster.R.day), n = sailor != null ? sailor.id : fig; Firearms.Gun g = null;
    if (main != null && main.gunId != null) g = Firearms.get(main.gunId); else if (off != null && off.gunId != null) g = Firearms.get(off.gunId);
    if (g == null && (hasPistol(main) || hasPistol(off))) {
      ArrayList<Firearms.Gun> pool = new ArrayList<>(); for (Firearms.Gun q : Firearms.all()) if ((q.cls.equals("pistol") || q.cls.equals("revolver")) && q.from <= year && !q.quest()) pool.add(q);
      if (playerSide()) { List<Firearms.Gun> mine = Firearms.ownedGuns(); mine.removeIf(q -> !(q.cls.equals("pistol") || q.cls.equals("revolver"))); if (!mine.isEmpty()) { pool.clear(); pool.addAll(mine); } }
      if (!pool.isEmpty()) g = pool.get(Math.floorMod(n * 7919 + 13, pool.size()));
    }
    if (g == null) return; gun = g; fload = chooseLoad(g, year); if (fload == null) { gun = null; return; }
    int want = 6 + (int) (6 * skill) + (g.cls.equals("pistol") || g.cls.equals("revolver") ? 0 : 6);
    if (mode == M_PLAYER && Roster.R != null) pouch = roundsLeft();      // the captain has no pouch: he loads from the stores
    else if (sailor != null && sailor.id >= 0 && Roster.R != null) {        // the player's men carry the ship's rounds
      if (sailor.rload != null && !sailor.rload.equals(fload.id) && sailor.rounds > 0) { Roster.R.rounds.merge(sailor.rload, sailor.rounds, Integer::sum); sailor.rounds = 0; }
      sailor.rload = fload.id; int take = Math.min(want - sailor.rounds, Roster.R.rounds.getOrDefault(fload.id, 0)); if (take > 0) { Roster.R.rounds.merge(fload.id, -take, Integer::sum); sailor.rounds += take; } pouch = sailor.rounds;
    } else pouch = want;
    left = Math.max(1, g.shots);
  }
  /** the load he prefers for this gun: what suits its class, and for the player's men one the ship has rounds of */
  Firearms.Load chooseLoad(Firearms.Gun g, int year) {
    String[] pref = g.cls.equals("rifle") ? new String[] { "minie", "patched", "cartridge", "ball" } : g.cls.equals("blunderbuss") || g.cls.equals("fowling") ? new String[] { "scatter", "cartridge", "ball" } : new String[] { "minie", "cartridge", "ball" };
    Firearms.Load first = null; for (String id : pref) { Firearms.Load l = Firearms.load(id); if (l == null || !Firearms.fits(g, l, year)) continue; if (first == null) first = l; if (!playerSide() || Roster.R == null || Roster.R.rounds.getOrDefault(id, 0) + (sailor != null && id.equals(sailor.rload) ? sailor.rounds : 0) > 0) return l; }
    return first;
  }
  Firearms.Shot shotNow() { return Firearms.shot(gun, fload); }
  /** the reach of the gun in the fight's units: 130 for the old pistol's 29 m */
  public double gunReach() { return gun == null ? 130 : shotNow().range * 4.5; }
  /** the chance to hit: the gun's accuracy and his skill, falling with the range; cover in the way is taken off by the caller */
  public double hitChance(double ad) { return gun == null ? 1 : Math.min(0.95, (0.35 + 0.065 * gun.acc) * skill * Math.max(0.12, 1 - ad / (gunReach() * 1.6))); }
  public double reloadTime() { return gun == null ? 2.4 : shotNow().reloadS * (1.4 - 0.6 * skill); }
  /** a mate stands between him and the target on this deck: he does not fire */
  public boolean mateInLine() {
    if (tgt == null) return false; double k = K(), lo = Math.min(x, tgt.x), hi = Math.max(x, tgt.x);
    for (Crew o : sq.crew) { if (o == this || o == tgt || o.dead() || o.mode == M_SLEEP || o.mode == M_WATER) continue; if (Math.abs(o.y - y) < 22 * k && o.x > lo + 6 * k && o.x < hi - 6 * k) return true; }
    return false;
  }
  public void armLegacy(int lo) { CrewAnim.Style s = CrewAnim.legacy(lo); arm(s.main, s.off); }
  public int team() { return home.team; }
  public boolean dead() { return mode == M_DEAD; }
  /** already awake and standing on the top deck at a node (a defending crew in a rehearsal, or after boarding) */
  public void stationTop(int node) { double[] p = sq.nav.nodes.get(node); x = p[0]; y = p[1]; mode = M_STAND; dest = node; wait = sq.rnd.nextDouble() * 3; path = new int[0]; idle(); }
  public void setWatch() { watch = true; mode = M_WATCH; wait = sq.rnd.nextDouble() * 3; }
  /** in the game the interior is not seen: a sailor shows on the weather deck, climbing or in the air */
  /** how much of him is seen: eases in and out, so a sailor who goes down a staircase fades into the hull instead of vanishing at the top */
  public double fadeA = 0; public long fadeT = 0;
  /** on a stair that comes up to the top deck: how far the feet are below the deck line (px), else -1. The head shows above the deck for the first stretch of a stair, so the sailor walks down into the hatch (and comes up out of it) instead of fading in and out */
  public double hatchDepth() {
    if (sq == null || sq.body == null || dead()) return -1; double top = sq.topY(x);
    Design z = sq.body.idz != null ? sq.body.idz : sq.nav.d;
    for (Design.Stair st : z.stairs) { double lo = Math.min(st.x0, st.x1), hi = Math.max(st.x0, st.x1); if (hi - lo < 1 || x < lo - 3 || x > hi + 3) continue;
      double sy = st.y0 + (st.y1 - st.y0) * (x - st.x0) / (st.x1 - st.x0 == 0 ? 1 : st.x1 - st.x0); if (Math.abs(sy - y) > 10) continue;
      if (Math.min(st.y0, st.y1) > top + 8) continue;      // not a stair that reaches the weather deck
      double d = y - top; return d < -6 ? -1 : Math.max(0, d); }
    return -1;
  }
  public static final double HATCH_SHOW = 46;
  public boolean visible() { return mode == M_PLAYER || mode == M_DEAD && home.captain == this || mode != M_SLEEP && (inWater || sq.showInside || sq.layers != null && sq.layers[sq.net.centre] != null && sq.layers[sq.net.centre].showInside || onTop || climbing || jumping || hatchDepth() >= 0 && hatchDepth() < HATCH_SHOW); }

  void onAlarm(boolean on) {
    if (dead() || mode == M_RAID || away()) return;
    if (on) { wakeAt = (sq.rnd.nextDouble() * 2.5 + tier * 0.15) * (mine() ? Jobs.wake(World.S.jobQ) : 1); if (mode == M_SLEEP && !watch) wait = 0; }
  }
  public void goBed() { mode = M_RETURN; if (!sendTo(bedLayer < 0 ? layerNo() : bedLayer, bedNode)) goTo(bedNode); }

  // ------------------------------------------------------------------ the way
  public int here() { return sq.nav.nearest(x, y, 40); }
  void goTo(int node) { dest = node; pi = 1; int a = here(); path = a < 0 || node < 0 ? new int[0] : sq.nav.path(a, node); if (path.length < 2) path = new int[0]; }
  // ------------------------------------------------------------------ layers: a walk through the layer doors to another layer of the ship
  public int[][] xr; int xi;                                                 // the route {layer, node} steps while on the way to another layer, and where on it we are
  public int bedLayer = -1, workLayer = -1, workNode = -1;      // where his job is done (the layer with the stove / the cockpit), -1: anywhere in the main layer
  double qd = 1, lastDt = 1 / 30.0; public int choreN = -1, choreL = -1; public double choreCool = 5;
  public Surgery cs;                                                 // the surgery he is taking part in (it may be in another layer)
                                           // the layer his bunk is in (-1: the one he starts in)
  public int layerNo() { return sq == null ? 0 : sq.layerNo; }
  /** go to `node` of layer `ly` (through the layer doors if that is another layer); false when there is no way */
  public boolean sendTo(int ly, int node) {
    xr = null; if (sq.net == null || ly == sq.layerNo) { goTo(node); return true; }
    int a = here(); if (a < 0) return false; int[][] r = sq.net.route(sq.layerNo, a, ly, node); if (r == null) return false; xr = r; xi = 0; legTo(); return true;
  }
  /** a man in a lower layer who is up and about goes to the main layer (his jobs are all there); on the way through the doors nothing else steers him. true = this frame was spent walking */
  boolean layerWalk(double dt) {
    if (sq.layers == null) return false; lastDt = dt;
    boolean idleMode = mode == M_STAND || mode == M_WATCH || mode == M_MUSTER;
    if (xr == null && idleMode && !moving() && workLayer >= 0 && workNode >= 0 && sq.layerNo != workLayer && stay <= 0 && !sq.alarm && sq.foe == null) sendTo(workLayer, workNode);
    else if (xr == null && sq.layerNo != sq.net.centre && idleMode && workLayer < 0 && !moving()) {
      int best = -1, bl = Integer.MAX_VALUE; int here = here(); if (here >= 0) for (LayerNet.Link L : sq.net.links) { int node = L.la == sq.net.centre ? L.a : L.lb == sq.net.centre ? L.b : -1; if (node < 0) continue; int[][] r = sq.net.route(sq.layerNo, here, sq.net.centre, node); if (r != null && r.length < bl) { bl = r.length; best = node; } }
      if (best >= 0) sendTo(sq.net.centre, best); }
    if (xr == null) return false;
    if (!follow(dt, mode != M_SLEEP)) idle(); pose(dt); return xr != null || moving();
  }
  /** is a layer door within reach (the "use" key takes him through)? */
  public boolean nearLayerDoor() {
    if (sq.net == null || moving()) return false; for (LayerNet.Link L : sq.net.links) { int nd = L.la == sq.layerNo ? L.a : L.lb == sq.layerNo ? L.b : -1; if (nd < 0) continue; double[] p = sq.nav.nodes.get(nd); if (Math.hypot(p[0] - x, p[1] - y) < 22 * K()) return true; } return false;
  }
  /** the player's "use": a layer door within reach takes him through to the other layer */
  public void useLayerDoor() {
    if (sq.net == null || moving() || pm != 0) return; int ly = sq.layerNo; LayerNet.Link best = null; boolean fwd = true; double bd = 22 * K();
    for (LayerNet.Link L : sq.net.links) { if (L.la == ly) { double[] p = sq.nav.nodes.get(L.a); double d = Math.hypot(p[0] - x, p[1] - y); if (d < bd) { bd = d; best = L; fwd = true; } } else if (L.lb == ly) { double[] p = sq.nav.nodes.get(L.b); double d = Math.hypot(p[0] - x, p[1] - y); if (d < bd) { bd = d; best = L; fwd = false; } } }
    if (best == null) return; xr = fwd ? new int[][] { { best.la, best.a }, { best.lb, best.b } } : new int[][] { { best.lb, best.b }, { best.la, best.a } }; xi = 0; if (!crossNext()) xr = null; else xr = null; moveOff();
  }
  void moveOff() { path = new int[0]; pi = 0; dest = -1; }
  /** walks to the end of the part of the route in this layer */
  void legTo() { int j = xi; while (j + 1 < xr.length && xr[j + 1][0] == xr[xi][0]) j++; goTo(xr[j][1]); if (j == xr.length - 1) { /* last leg */ } }
  /** at the end of a leg: through the door into the next layer if the door lets a man by, else wait. false while waiting */
  boolean crossNext() {
    int j = xi; while (j + 1 < xr.length && xr[j + 1][0] == xr[xi][0]) j++;
    if (j == xr.length - 1) { xr = null; return true; }
    LayerNet.Link L = sq.net.linkBetween(xr[j][0], xr[j][1], xr[j + 1][0], xr[j + 1][1]);
    if (L != null) { double tn = sq.layers[sq.net.centre].t; L.q.removeIf(c -> c.dead() || c.xr == null);
      if (!L.q.contains(this)) { L.q.add(this); qd = x >= sq.nav.nodes.get(xr[j][1])[0] ? 1 : -1; }
      if (L.q.get(0) != this || tn < L.next) { double tx = sq.nav.nodes.get(xr[j][1])[0] + qd * 9 * L.q.indexOf(this); x += (tx - x) * Math.min(1, 6 * lastDt); return false; }     // he waits his turn, the men behind him line up
      L.q.remove(this); L.next = tn + 0.9 / Math.max(1, L.lanes); }
    Squad to = sq.layers[xr[j + 1][0]]; if (to == null) { xr = null; return true; }
    if (sq != home) sq.crew.remove(this); sq = to; if (to != home && !to.crew.contains(this)) to.crew.add(this);
    double[] p = to.nav.nodes.get(xr[j + 1][1]); x = p[0]; y = p[1]; ea = eb = -1; pn = xr[j + 1][1]; xi = j + 1; legTo(); return true;
  }
  public boolean moving() { return path.length > 0 && pi < path.length; }
  /** walks along the path; false when it is finished */
  public boolean follow(double dt, boolean fast) {
    if (!moving() && xr != null) { if (!crossNext()) { act = CrewAnim.A_IDLE; runs = false; return true; } }
    if (!moving()) return false;
    double[] q = sq.nav.nodes.get(path[pi]); double dx = q[0] - x, dy = q[1] - y, d = Math.hypot(dx, dy);
    boolean st = sq.stairEdge(path[pi - 1], path[pi]), lad = st && sq.ladderEdge(path[pi - 1], path[pi]); double v = (lad ? STAIR * 0.55 : st ? STAIR : fast ? RUN : WALK) * K() * snowF() * (lad ? 1 : slopeF(dx));
    if (Math.abs(dx) > 0.3 && !lad) face = dx > 0 ? 1 : -1;
    if (!st && mode != M_PLAYER) { double cf = sq.crowd(this, dx); if (cf <= 0) { act = CrewAnim.A_IDLE; runs = false; return true; } v *= cf; }      // crowded passage: the man behind waits, a thick crowd walks slower
    double s = v * dt; if (d <= s) { x = q[0]; y = q[1]; pi++; } else { x += dx / d * s; y += dy / d * s; }
    phase += (Math.hypot(dx, dy) < 1e-6 ? 0 : Math.min(d, s)) / (13.0 * K()) * Math.PI;
    act = lad ? CrewAnim.A_CLIMB : st ? CrewAnim.A_STAIR : fast ? CrewAnim.A_RUN : CrewAnim.A_WALK; runs = fast; return true;
  }
  boolean still() { return !dead() && mode != M_SLEEP && mode != M_RAID && !moving() && (act == CrewAnim.A_IDLE || act == CrewAnim.A_GUARD || act == CrewAnim.A_RELOAD) && atk == null; }
  /** gravity along the hull's floor: sin of the hull's tilt (+ pulls toward +x). Walking uphill is slow work, downhill is quick, and a steep slope gives the feet no grip */
  double tilt() { return sq == null || sq.body == null ? 0 : Math.sin(sq.body.ang); }
  double slopeF(double dir) { double s = tilt() * Math.signum(dir); return s >= 0 ? 1 + 0.5 * s : Math.max(0.12, 1 + 1.4 * s); }
  /** a crew standing on a steep floor slides down it */
  void slide(double dt) { double s = tilt(); if (Math.abs(s) > 0.55 && !dead() && mode != M_SLEEP && mode != M_SIT && mode != M_WATER && pm == 0 && !climbing && !jumping) nudge(Math.signum(s) * (Math.abs(s) - 0.5) * 70 * K() * dt); }
  void nudge(double dx) { double nx = x + dx; int n = sq.nav.nearest(nx, y, 6); if (n >= 0 && Math.abs(sq.nav.nodes.get(n)[1] - y) < 5) { double[] p = sq.nav.nodes.get(n); x = nx; y = p[1]; } }
  void idle() { act = CrewAnim.A_IDLE; }

  // ------------------------------------------------------------------ the brain
  /** how chilled he is, 0..1: in the open in bitter air, and far faster in the sea, it climbs; below deck it eases. Past 0.35 he tires; past 0.75 the cold hurts him; in the water it is the cold that drowns him */
  public double chill;
  /** snow lying on the deck slows a man on top of it */
  double snowF() { World S = World.S; return onTop && S != null && S.weather != null ? 1 - 0.35 * S.weather.snow : 1; }
  public void coldStep(double dt) {
    World S = World.S; Weather w = S.weather; if (dead() || w == null) return; double k = w.coldK(), pre = chill, mine = sailor != null ? 1 + sailor.coldFrac() : 1;
    boolean out = onTop || climbing;
    if (k > 0.08 && out) chill += dt * 0.0016 * k * mine * (1 + 0.6 * w.snowK() * Math.min(1, w.rain()) + 0.5 * (w.windK() - 1));
    else chill = Math.max(0, chill - dt * (out ? 0.0005 : 0.004));
    chill = Math.min(1, chill);
    if (chill > 0.35) stam = Math.min(stam, 1 - 0.6 * (chill - 0.35) / 0.65);
    if (chill > 0.75) { hp -= dt * (chill - 0.75) * 24; if (hp <= 0) { sq.events.add(new double[] { 0, x, y - 14 * K(), face }); die(); } }
    if (pre < 0.5 && chill >= 0.5 && mine() && S.t - S.coldMsgAt > 40) { S.coldMsgAt = S.t; S.say("The cold is biting the crew: get them below deck or give them something hot"); }
  }
  public void update(double dt) {
    actT += dt; getT = Math.max(0, getT - dt); if (hitT > hitPrev + 1e-9) hitAge = 0; else hitAge += dt; if (blockT > blockPrev + 1e-9) blockAge = 0; else blockAge += dt; hitT = Math.max(0, hitT - dt); blockT = Math.max(0, blockT - dt); hitPrev = hitT; blockPrev = blockT; coolT = Math.max(0, coolT - dt); flash = Math.max(0, flash - dt * 6);
    if (!loaded && mode != M_DEAD && reloadT > 0) { reloadT -= dt; if (reloadT <= 0) { loaded = true; if (gun != null) { left = Math.max(1, gun.shots); if (mode == M_PLAYER && Roster.R != null) { Roster.R.rounds.merge(fload.id, -1, Integer::sum); pouch = roundsLeft(); } else { pouch--; if (sailor != null && sailor.id >= 0) sailor.rounds = Math.max(0, pouch); } } } }
    if (rd != null) { swordLive = false; flailLive = false; guardWant = false; pushOn = false; if (bindWith != null) bindEnd(); fsPh = 0; if (mode == M_DEAD) deadT += dt; else { act = CrewAnim.A_HIT; atk = null; } x = rd.px(); y = rd.lowest() - 2; return; }       // the ragdoll moves him (Squad.ragStep)
    if (mode == M_DEAD) { swordLive = false; flailLive = false; guardWant = false; pushOn = false; deadT += dt; act = CrewAnim.A_DEAD; u = Math.min(1, deadT / 0.9); pose(dt); return; }
    if (hp <= 0) { die(); pose(dt); return; }
    coldStep(dt);
    if (raid >= 2) { raidFly(dt); return; }
    if (mode == M_PLAYER) return;                                                          // the captain is stepped by the squad (playerUpdate)
    if (mode != M_FIGHT) { flailLive = false; fPh = 0; swordLive = false; guardWant = false; fsPh = 0; } flailHits(dt); swordHits(dt);
    if (layerWalk(dt)) return;
    if (mode == M_WATER) return;                                                            // the swimmers are stepped by the game (swim)
    if (seatI >= 0 && mode != M_SEAT && mode != M_SIT) leaveSeat();
    supT -= dt; if (supT <= 0) { supT = 0.3 + sq.rnd.nextDouble() * 0.2; if (mode != M_SLEEP && !supported() && sq.body != null) { tumble(); return; } }
    if (dodgeBall != null && (dodgeBall.dead || dodgeBall.hit || dodgeBall.age > dodgeAge + 2.5)) { if (sailor != null) sailor.xp += Roster.XP_DODGE; dodgeBall = null; }
    if (dodgeT > 0 && mode != M_SLEEP) { dodgeT -= dt; if (moving()) follow(dt, true); else idle(); pose(dt); return; }
    if (mode != M_FIRE && fireF != null) fireF = null;
    if (mode != M_PLUG && plugL != null) plugL = null;
    if (mode != M_FIRE && mode != M_PLUG && mode != M_WATER) stam = Math.min(1, stam + (mode == M_SLEEP ? 0.07 : moving() ? 0 : 0.025 + (mode == M_SIT ? 0.05 * comfort() : 0)) * endurance() * dt);
    onTop = checkTop(); if (mode == M_SLEEP) rest += dt; else if (mode != M_DEAD && mode != M_RAID) labor += dt;
    switch (mode) {
      case M_SLEEP: if ((sq.alarm && sq.alarmT >= wakeAt) || (!sq.alarm && (sq.allHands || Squad.DARK < 0.5 || rest >= Squad.SLEEP_T) && rest >= 0.3 * (id % 8))) { labor = 0; rest = 0; mode = M_MUSTER; int n = sq.pickTop(this); goTo(n); runs = true; } break;
      case M_MUSTER: if (!follow(dt, true)) { mode = M_STAND; wait = 1 + sq.rnd.nextDouble() * 3; idle(); } break;
      case M_STAND: standing(dt); break;
      case M_SEAT: seating(dt); break;
      case M_SIT: sitting(dt); break;
      case M_WATCH: watching(dt); break;
      case M_RETURN: if (!follow(dt, false)) { mode = M_SLEEP; rest = 0; idle(); } break;
      case M_FLEE: if (!follow(dt, true)) { mode = watch ? M_WATCH : M_STAND; wait = 3; idle(); } break;
      case M_FIGHT: fight(dt); break;
      case M_RAID: raidWalk(dt); break;
      case M_FIRE: fireWork(dt); break;
      case M_PLUG: plugWork(dt); break;
      case M_KEG: kegWork(dt); break;
      case M_GUN: gunWork(dt); break;
      case M_COOK: cookWork(dt); break;
      case M_CARE: careWork(dt); break;
      case M_SAIL: sailWork(dt); break;
    }
    if (mode != M_FIGHT && mode != M_SLEEP && mode != M_DEAD && mode != M_RAID) seekFight();
    if (fireT > 0) { fireT -= dt; if (mode == M_GUN || moving() || mode == M_FIGHT || mode == M_DEAD || mode == M_SLEEP) fireT = 0; else { act = CrewAnim.A_FIRE; if (fireGun != null) face = fireGun.mx >= x ? 1 : -1; } }
    pose(dt);
  }
  boolean checkTop() { return !covered(); }
  /** the hull is over his head: some planking above him (more than a head's height up), so he is inside the ship. A well deck, a recess or the weather deck has nothing above it: he is in the open there, however far below the ship's highest point he stands */
  public boolean covered() {
    Body b = sq.body; if (b == null) return false; double lim = y - 26;
    for (Block bl : sq.nav.d.blocks) { double[][] P = bl.pts; for (int i = 0; i < P.length; i++) { double[] a = P[i], c2 = P[(i + 1) % P.length]; if ((a[0] - x) * (c2[0] - x) > 0 || a[0] == c2[0]) continue; double yy = a[1] + (c2[1] - a[1]) * (x - a[0]) / (c2[0] - a[0]); if (yy < lim) return true; } }
    return false;
  }
  public Object blend;   // the picture blend between clips (CaptainSprite.Blend)
  public int seatI = -1; double sitT;
  void leaveSeat() { if (seatI >= 0 && sq.seatBy != null && seatI < sq.seatBy.length && sq.seatBy[seatI] == this) sq.seatBy[seatI] = null; seatI = -1; }
  /** a tired or idle sailor takes a free chair nearby: walks to it, sits, and gets his breath back faster */
  boolean takeSeat() {
    Squad.Seat[] st = sq.seats(); if (st.length == 0) return false; int best = -1; double bd = 1e9;
    for (int i = 0; i < st.length; i++) { if (sq.seatBy[i] != null || !sq.seatUsable(i)) continue; double d = Math.abs(st[i].x - x) + Math.abs(st[i].y - y) * 3; if (d < 240 * K() && d < bd) { bd = d; best = i; } }
    if (best < 0) return false; sq.seatBy[best] = this; seatI = best; goTo(st[best].node); mode = M_SEAT; return true;
  }
  void seating(double dt) {
    if (seatI < 0 || !sq.seatUsable(seatI)) { leaveSeat(); mode = watch ? M_WATCH : M_STAND; wait = 1; idle(); return; }
    if (follow(dt, false)) return; Squad.Seat s = sq.seats()[seatI]; if (Math.abs(x - s.x) > 1.5) { x += Math.signum(s.x - x) * Math.min(Math.abs(s.x - x), WALK * K() * dt); face = s.x > x ? 1 : -1; act = CrewAnim.A_WALK; return; }
    x = s.x; y = s.y; face = s.flip ? -1 : 1; mode = M_SIT; sitT = 10 + sq.rnd.nextDouble() * 20;
  }
  void sitting(double dt) {
    idle(); act = CrewAnim.A_SIT; sitT -= dt; if (seatI < 0 || !sq.seatUsable(seatI) || sq.alarm || sitT <= 0 || (stam >= 1 && sitT < 6)) { leaveSeat(); mode = watch ? M_WATCH : M_STAND; wait = 2 + sq.rnd.nextDouble() * 4; idle(); }
  }
  double comfort() { if (seatI < 0) return 0; Squad.Seat s = sq.seats()[seatI]; return s.type.comfort * (sq.tableNear(s) ? 1.25 : 1); }
  void standing(double dt) {
    idle(); if (stay > 0 && !sq.alarm && sq.foe == null && !moving()) { stay -= dt; return; } if (stay > 0 && (sq.alarm || sq.foe != null)) stay = 0;
    wait -= dt;
    if (away() && !moving()) { Crew e = nearestFoe(1e9); if (e != null) { tgt = e; mode = M_FIGHT; return; } }       // boarders hunt the defenders down
    if (wait <= 0) {                                                       // shuffle a little along the deck now and then
      wait = 2 + sq.rnd.nextDouble() * 5; if (!sq.alarm && sq.foe == null && stam < 0.9 + sq.rnd.nextDouble() * 0.2 && sq.rnd.nextDouble() < 0.5 && takeSeat()) return; int n = sq.pickTop(this); if (n >= 0 && Math.abs(sq.nav.nodes.get(n)[0] - x) < 70 * K()) goTo(n);
    }
    if (moving()) follow(dt, false); else if (sq.foe != null) { Crew e = nearestFoe(300 * K()); if (e != null) face = e.x >= x ? 1 : -1; }
  }
  void watching(double dt) {
    if (moving()) { follow(dt, false); return; }
    idle(); wait -= dt;
    if (wait <= 0) { wait = 2 + sq.rnd.nextDouble() * 6; if (stam < 0.95 && sq.rnd.nextDouble() < 0.5 && takeSeat()) return; int n = sq.pickLow(this); if (n >= 0) goTo(n); }
  }

  // ------------------------------------------------------------------ powder-keg mines
  int kegPh, kegDir, kegEdge = -1; double kegT;
  boolean canKeg() { return !dead() && (mode == M_STAND || mode == M_WATCH) && sq == home && hp > 0.3 * maxHp && stam > 0.25 && sq.foe == null && foes().isEmpty(); }
  /** go to the grand magazine (node `mag`), take a keg, carry it to the end of the weather deck (node `edge`) and throw it over the side `dir` (+1 right, -1 left) */
  void startKeg(int mag, int edge, int dir) { kegEdge = edge; kegDir = dir; kegPh = 0; kegT = 0; mode = M_KEG; atk = null; goTo(mag); runs = true; }
  void endKeg() { mode = watch ? M_WATCH : M_STAND; wait = 2 + sq.rnd.nextDouble() * 2; idle(); atk = null; kegPh = 0; }
  public static int kegsThrown;
  // ------------------------------------------------------------------ cooking (see Squad.cookDuty)
  public int cookStop, cookNode = -1; public double cookT, cookCool; public String cookAt = "";
  public boolean canCook() { return !dead() && sailor != null && "cook".equals(sailor.job) && job == null && (mode == M_STAND || mode == M_WATCH) && !away() && !sq.alarm && sq.foe == null && foes().isEmpty() && cookCool <= 0; }
  public int cookFurn = -1, haulAmt;                                  // the piece of furniture of the stop he is at (a pantry, a cask), what he carries from cask to pantry
  void startCook(Squad.CookSpot s) { startCook(s.node, s.what, s.secs); cookFurn = s.furn; }
  void startCook(int node, String what, double secs) { cookFurn = -1; mode = M_COOK; atk = null; cookNode = node; cookAt = what; cookT = secs; goTo(node); runs = false; }
  public int workIdx;                                                // which of the galleys is his next (one cook, several galleys: he goes round them)
  public Galley.Hob cookHob; public String cookPlan = "";
  /** he leaves the pots (an alarm, a raid, hands wanted for a boat): what he had begun is dropped and the food is left to itself */
  public void dropGalley() { if (cookAt.startsWith("haul")) { haulAmt = 0; carry = false; carryKind = -1; } if (cookHob != null && cookHob.reserved == this) cookHob.reserved = null; cookHob = null; cookPlan = ""; if (mode == M_COOK) endCook(); }
  public boolean kitchen() { return mode == M_COOK && ("stove".equals(cookAt) || "table".equals(cookAt) || "pantry".equals(cookAt) || cookAt.startsWith("haul")); }
  int haulDst = -1;
  /** a man with nothing to do carries food from a cask of the hold to the low pantry */
  void startHaul(int src, int dst) { Squad.CookSpot s = sq.stores.spot(src, "haul-take", 4); if (s == null) return; haulDst = dst; haulAmt = 0; startCook(s); cookAt = "haul-take"; }
  void haulWork(double dt) {
    if (sq.alarm || sq.foe != null || !foes().isEmpty()) { endHaul(true); return; }
    if (moving()) { follow(dt, false); if (carry) act = CrewAnim.A_HAUL; return; }
    cookT -= dt; act = CrewAnim.A_GRAB; if (cookT > 0) return;
    if ("haul-take".equals(cookAt)) { Stores st = sq.stores; double amt = Math.min(12, st.held[cookFurn]); st.held[cookFurn] -= amt; haulAmt = (int) Math.round(amt * 10); carryOn(100); Squad.CookSpot d = st.spot(haulDst, "haul-put", 3); if (d == null) { endHaul(true); return; } startCook(d); cookAt = "haul-put"; carryOn(100); }
    else { Stores st = sq.stores; st.held[cookFurn] = Math.min(st.cap(cookFurn), st.held[cookFurn] + haulAmt / 10.0); haulAmt = 0; Stores.hauls++; endHaul(false); }
  }
  void endHaul(boolean lost) { if (lost && haulAmt > 0 && sq.stores.held.length > 0) { /* what he carried is put down where he stands: lost for now */ } haulAmt = 0; carry = false; carryKind = -1; cookCool = Math.max(cookCool, 15); endCook(); }
  void endCook() { if (cookHob != null && cookHob.reserved == this) cookHob.reserved = null; cookHob = null; cookPlan = ""; workIdx++; mode = watch ? M_WATCH : M_STAND; wait = 1 + sq.rnd.nextDouble() * 2; cookCool = 20 + sq.rnd.nextDouble() * 25; cookAt = ""; idle(); }
  void cookWork(double dt) {
    if ("bell".equals(cookAt)) { bellWork(dt); return; }
    if ("boat".equals(cookAt)) { boatWork(dt); return; }
    if (cookAt.startsWith("haul")) { haulWork(dt); return; }
    if (sq.alarm || sq.foe != null || !foes().isEmpty()) { endCook(); return; }
    if (moving()) { follow(dt, false); return; }
    cookT -= dt; act = "table".equals(cookAt) ? CrewAnim.A_CHOP : CrewAnim.A_COOK; face = sq.cookFace(this); stam = Math.max(0, stam - 0.001 * dt);
    if (cookT <= 0) { Squad.CookSpot nx = sq.galley.finish(this); if (nx == null) endCook(); else startCook(nx); }
  }
  // ------------------------------------------------------------------ the ship's bell (see ShipBell)
  public int bellIdx, bellI; public double bellT; public ShipBell.Pat bellPat;
  public boolean canRing(boolean urgent) { return !dead() && job == null && (mode == M_STAND || mode == M_WATCH || urgent && mode == M_MUSTER) && sq == home && (urgent || !sq.alarm && sq.foe == null && foes().isEmpty()); }
  // ---- the salvage boat (see Salvage): walk to the crane, get into the boat (the crew leaves the ship's list and the boat carries them), later climb out again
  public boolean boarded; Salvage.Op boatOp;
  /** idle hands who can be sent to a boat */
  boolean canRow() { return !dead() && !inWater && !boarded && (mode == M_STAND || mode == M_WATCH) && hp > 0.5 * maxHp && (cookAt == null || cookAt.isEmpty()); }
  void startBoat(int node, Salvage.Op op) { mode = M_COOK; atk = null; cookAt = "boat"; cookNode = node; boatOp = op; boarded = false; goTo(node); runs = false; }
  void endBoat() { boatOp = null; boarded = false; mode = watch ? M_WATCH : M_STAND; wait = 1 + sq.rnd.nextDouble() * 2; cookAt = ""; idle(); atk = null; }
  void boatWork(double dt) {
    if (boatOp == null || sq.alarm || sq.foe != null) { endBoat(); return; }
    if (moving()) { follow(dt, false); return; }
    if (!boarded) { boarded = true; sq.out(this); }
  }
  public static final double FADE_T = 9;
  /** a shark's bite on a rower: he is hurt (dead if it is enough) but does not turn to fight; true when it killed him */
  public boolean bitten(double dmg) { if (dead()) return true; hp -= dmg; fear = Math.min(1, fear + 0.10 + 0.4 * dmg / maxHp); sq.events.add(new double[] { 0, x, y - 14 * K(), face }); if (hp <= 0) { die(); return true; } return false; }
  /** hauled out of the sea into a boat: he sits in it and is carried */
  public void intoBoat(Salvage.Op op) { inWater = false; doom = false; fade = 0; swimT = 0; sinkT = 0; depth = 0; mode = M_COOK; cookAt = "boat"; boatOp = op; boarded = true; atk = null; tgt = null; path = new int[0]; act = CrewAnim.A_IDLE; u = 0; }
  /** out of the boat and into the sea: he swims (or floats, if he is dead) */
  public void intoWater(World S) { boarded = false; boatOp = null; cookAt = ""; inWater = true; swimT = 0; fade = 0; mode = dead() ? M_DEAD : M_WATER; atk = null; tgt = null; path = new int[0]; wvy = 0; depth = 0; sinkT = 0; rising = false; doomUp = false; if (!dead()) { act = CrewAnim.A_JUMP; actT = 0; u = 0; } if (!S.swimmers.contains(this)) S.swimmers.add(this); }
  /** climb out of the boat on to the deck at `node` and go back to work */
  public void rejoin(int node) {
    sq.out.remove(this); sq.pendingOut.remove(this); if (!sq.crew.contains(this)) sq.crew.add(this); double[] pt = node >= 0 && node < sq.nav.nodes.size() ? sq.nav.nodes.get(node) : null; if (pt != null) { x = pt[0]; y = pt[1]; }
    boarded = false; inWater = false; boatOp = null; path = new int[0]; endBoat(); cookCool = Math.max(cookCool, 8);
  }
  void startBell(int node, int bell, ShipBell.Pat p) { mode = M_COOK; atk = null; cookAt = "bell"; cookNode = node; bellIdx = bell; bellPat = p; bellI = 0; bellT = 0; goTo(node); runs = p.urgent; }
  void endBell() { mode = watch ? M_WATCH : M_STAND; wait = 1 + sq.rnd.nextDouble() * 2; cookCool = Math.max(cookCool, 6); cookAt = ""; bellPat = null; idle(); atk = null; }
  void bellWork(double dt) {
    ShipBell.Pat p = bellPat; if (p == null || sq.body == null || sq.body.idz == null || bellIdx >= sq.body.idz.bells.size()) { endBell(); return; }
    if (!p.urgent && (sq.alarm || sq.foe != null || !foes().isEmpty())) { endBell(); return; }
    if (moving()) { follow(dt, p.urgent); return; }
    face = sq.body.idz.bells.get(bellIdx).x >= x ? 1 : -1; act = CrewAnim.A_PULL; stam = Math.max(0, stam - 0.0004 * dt); bellT += dt;
    while (bellI < p.n() && bellT >= p.t[bellI]) { ShipBell.struck(sq, bellIdx, p.a[bellI]); bellI++; }
    if (bellI >= p.n() && bellT > p.t[p.n() - 1] + 0.7) endBell();
  }
  // ------------------------------------------------------------------ the surgeon and his patient (see Surgery)
  public int careRole;     // 1 = the surgeon, 0 = the patient
  void startCare(Surgery host, int node, int role) { careRole = role; cs = host; mode = M_CARE; atk = null; if (!sendTo(host.sq.layerNo, node)) goTo(node); runs = false; }
  public double stay;      // seconds he stays where he stands (the surgeon stays by the cockpit as if nothing had happened; the cured man goes back to his labours)
  void endCare() { if (mode == M_CARE) { mode = watch ? M_WATCH : M_STAND; if (careRole == 1) { wait = 1 + sq.rnd.nextDouble() * 2; stay = Surgery.STAY + sq.rnd.nextDouble() * 10; } else wait = 1.2; } carry = false; carryKind = -1; idle(); }
  void careWork(double dt) {
    Surgery s = cs != null ? cs : sq.surgery; if (s == null || s.phase < 0) { endCare(); return; }
    if (moving()) { follow(dt, false); if (carry) act = CrewAnim.A_HAUL; return; }
    if (careRole == 0) { act = CrewAnim.A_SIT; return; }
    act = s.phase == 2 || s.phase == 3 ? CrewAnim.A_GRAB : s.phase == 1 || s.phase == 4 ? CrewAnim.A_CHOP : CrewAnim.A_IDLE; Crew p = s.pat; if (p != null) face = p.x >= x ? 1 : -1;
  }
  // ------------------------------------------------------------------ gun service (see GunService)
  public GunService.Job job; public boolean carry; public int carryKind = -1;
  boolean canServe() { return !dead() && job == null && (mode == M_STAND || mode == M_WATCH || mode == M_MUSTER && sq.alarm) && sq == home && stam > 0.2 && hp > 0.3 * maxHp && sq.foe == null && foes().isEmpty(); }
  public int gunRole; public String gunKey; public boolean screwGun; public double fireT; public Body.Gun fireGun;
  void startGun(GunService.Job j, int node) { job = j; gunKey = GunService.keyOf(j.gun); screwGun = Data.CANNONS[j.gun.type].screw; carry = false; mode = M_GUN; atk = null; goTo(node); runs = true; }
  void carryOn(int kind) { carry = true; carryKind = kind; }
  void endGun() { stX = 0; job = null; carry = false; carryKind = -1; if (mode == M_GUN) { mode = watch ? M_WATCH : M_STAND; wait = 1 + sq.rnd.nextDouble() * 2; } idle(); atk = null; }
  void gunWork(double dt) {
    GunService.Job j = job; if (j == null || j.dead) { endGun(); return; }
    if (moving()) { follow(dt, !carry); if (carry) act = j.team.size() > 1 ? CrewAnim.A_HAUL : CrewAnim.A_CARRY; return; }
    stam = Math.max(0, stam - 0.004 * dt * (1 + j.kg / 30) / endurance()); face = j.faceX(this, sq) >= x ? 1 : -1;
    switch (j.step) {
      case 1: act = j.t > 0.65 * j.grabT() ? CrewAnim.A_LIFT : CrewAnim.A_GRAB; break;                       // stoop, then straighten up with the shot
      case 2: act = carry ? CrewAnim.A_HOLD : CrewAnim.A_IDLE; break;                                          // waiting for the rest of the team with the shot in his arms
      case 3: if (j.aim) { if ("mallet".equals(GunService.keyOf(j.gun)) || Data.CANNONS[j.gun.type].screw) { malletAim(j); break; } act = CrewAnim.A_AIM; break; } if (j.refill) { act = CrewAnim.A_GRAB; break; } int si = serveStep(j.t / j.actT(), craneGun(j.gun)); if (si == 5 && craneGun(j.gun)) { craneWork(j); break; } if (si == 5 && Data.CANNONS[j.gun.type].byHand) { stX *= Math.max(0, 1 - 4 * dt); act = CrewAnim.A_SHOVEL; break; } stX *= Math.max(0, 1 - 4 * dt); act = SERVE[si]; break;
      default: idle();
    }
  }
  /** setting the Mallet's elevation by hand, the way it was done: the men on the spanner (roles 0 and 2) stand by the screw at the rear and work it round until the barrel is at the angle, then the man with the mallet (role 1), who has waited at the quoin, drives the quoin in (in z) under the lifted breech while the spanner men ease the screw down; each time the gun is set for fire */
  void malletAim(GunService.Job j) {
    Body.Gun g = j.gun; double tl = Data.CANNONS[g.type].len, sd = Math.cos(Math.toRadians(g.aim)) >= 0 ? 1 : -1; int r = Math.min(gunRole, 2);
    boolean turning = !Double.isNaN(g.want) && Math.abs(g.aim - g.want) > Game.AIM_TOL * 0.75;
    double[] at = Data.CANNONS[g.type].screw ? new double[] { -0.60, -0.80, -0.70 } : new double[] { 1.02, 0.80, 1.12 };                                                                                                                    // gun lengths behind the mount: the spanner men at the screw's lever, the mallet man at the quoin
    double want = g.mx - sd * tl * at[r] - x; stX += (want - stX) * 0.18; face = (int) sd;
    act = r == 1 ? (turning ? CrewAnim.A_IDLE : CrewAnim.A_AIM) : (turning ? CrewAnim.A_AIM : CrewAnim.A_IDLE);
  }
  /** the shell crane: three men work it. Duties by how far the lift has got (p): 0 = sling the shell on the hook (at the start, and unslinging at the end), 1 = crank the winch (hoisting, then lowering into the muzzle),
   *  2 = haul the topping-lift tail (the boom luffs out over the muzzle, then back); the rigger also trips the hook's latch. With fewer than three men a man takes several duties. Each man stands at the place of his duty (ship pixels from the gun). */
  void craneWork(GunService.Job j) {
    Body.Gun g = j.gun; double p = liftPhase(j.t / j.actT()), tl = Data.CANNONS[g.type].len, sd = Math.cos(Math.toRadians(g.aim)) >= 0 ? 1 : -1;
    int duty = p < 0.04 || (p >= 0.75 && p < 0.9) ? 0 : (p < 0.25 || (p >= 0.55 && p < 0.75)) ? 1 : 2, n = Math.max(1, j.team.size());
    boolean mine = duty % n == gunRole % n; 
    double[] at = { 0.93, 1.95, 2.3 };                                  // where the duties are done, behind the breech (crane side) in gun lengths
    int d = mine ? duty : gunRole % 3;
    double want = g.mx - sd * tl * at[d] - x; stX += (want - stX) * 0.18;
    face = d == 0 ? (int) -sd : (int) sd;
    act = !mine ? CrewAnim.A_IDLE : duty == 0 ? CrewAnim.A_SLING : duty == 1 ? CrewAnim.A_CRANK : CrewAnim.A_PULL;
  }
  /** the order of the work at a gun, and how much of the loading time each step gets */
  static final int[] SERVE = { CrewAnim.A_WORM, CrewAnim.A_SWAB, CrewAnim.A_VENT, CrewAnim.A_POWDER, CrewAnim.A_RAM, CrewAnim.A_LIFT, CrewAnim.A_WAD, CrewAnim.A_RAM, CrewAnim.A_PRICK, CrewAnim.A_PRIME, CrewAnim.A_COVER, CrewAnim.A_COVER };
  static final double[] SHARE = { .09, .09, .05, .10, .13, .08, .09, .12, .05, .08, .03, .09 };
  /** the same order where a crane lifts the shell: the haul, swing, lowering and unslinging take much longer */
  static final double[] SHARE_CRANE = craneShares();
  static double[] craneShares() { double[] r = new double[SHARE.length]; double rest = 1 - SHARE[5]; for (int i = 0; i < r.length; i++) r[i] = i == 5 ? 0.30 : SHARE[i] * 0.70 / rest; return r; }
  static boolean craneGun(Body.Gun g) { return g != null && g.type >= 0 && g.type < Data.CANNONS.length && Data.CANNONS[g.type] != null && Data.craneKey(Data.CANNONS[g.type]) != null; }
  static int serveStep(double f) { return serveStep(f, false); }
  static int serveStep(double f, boolean crane) { double[] sh = crane ? SHARE_CRANE : SHARE; double a = 0; for (int i = 0; i < sh.length; i++) { a += sh[i]; if (f < a) return i; } return sh.length - 1; }
  /** how far the crane's lift has got (0 before the lift step, 0..1 during it, 1 after) at fraction f of the load */
  static double liftPhase(double f) { double a = 0; for (int i = 0; i < 5; i++) a += SHARE_CRANE[i]; return Math.max(0, Math.min(1, (f - a) / SHARE_CRANE[5])); }
  /** the gun this man stands at has just fired: he plays the firing step (linstock, lanyard, fuse) */
  void fireCue(Body.Gun g) { fireGun = g; gunKey = GunService.keyOf(g); fireT = 1.8; }
  void tickCook(double dt) { if (cookCool > 0) cookCool -= dt; }
  void kegWork(double dt) {
    Body b = sq.body; if (b == null || b.sunk) { endKeg(); return; }
    if (moving()) { follow(dt, true); return; }
    World S = World.S; act = CrewAnim.A_RELOAD; kegT += dt;
    if (kegPh == 0) {                                                           // at the magazine: lifts a keg onto his shoulder
      if (kegT < 1.2) return; kegT = 0;
      if (b.player && S.inv[Data.KEG] < 1) { S.say("No powder kegs left"); endKeg(); return; }
      if (b.player) S.inv[Data.KEG]--; kegPh = 1; goTo(kegEdge); runs = true; return;
    }
    if (kegT < 0.7) return;                                                     // at the rail: swings it over the side
    double[] w = b.worldOf(x, y - 26 * K()); Combat.throwKeg(b, w[0] + kegDir * 10, w[1], kegDir); kegsThrown++; labor(0.6); stam = Math.max(0, stam - 0.04 / endurance()); if (sailor != null) sailor.xp += Roster.XP_HIT * 0.2;
    if (b.player) S.say("A powder keg goes over the side"); endKeg();
  }

  // ------------------------------------------------------------------ fire duty
  /** how well this sailor stands hard labour: his job, his skill and his health */
  /** how strong he is: a multiplier on the force of his blows (1 = an untrained man). Roster sailors and the captain train it; strangers get a share from their skill */
  public double str() { if (sailor != null) return sailor.strengthMul(); if (isCap() && Roster.R != null) return Roster.strMul(Roster.R.captainBrawn); return 1 + 0.6 * Math.max(0, (skill - 0.45) / 0.55); }
  /** strength tier 0..TIERS-1, for the art that shows a stronger body */
  public int strTier() { return sailor != null ? sailor.tier() : isCap() && Roster.R != null ? Roster.tierOf(Roster.R.captainBrawn) : 0; }
  /** labour and fighting train the body: w units of work */
  public void labor(double w) { if (sailor != null) sailor.brawn += w; else if (isCap() && Roster.R != null) Roster.R.captainBrawn += w; }
  public double endurance() { double sk = sailor != null ? sailor.skill() : 0.3; return (sailor != null ? Jobs.endurance(sailor.job) : 1.0) * (0.7 + 0.6 * sk) * (sailor != null ? sailor.vigor() : 1); }
  public Body.Leak plugL; int plugNode = -1; double plugT; public static int plugged;
  boolean canPlug() { return canFightFire() && stam > 0.3; }
  void startPlug(Body.Leak l, int node) { plugL = l; plugNode = node; plugT = 0; mode = M_PLUG; atk = null; goTo(node); runs = true; }
  void endPlug() { plugL = null; mode = watch ? M_WATCH : M_STAND; wait = 2 + sq.rnd.nextDouble() * 2; idle(); atk = null; }
  /** a leak is sealed by hands at the hole: wedges, oakum and a hammer. The carpenter works twice as fast; a tired sailor slower */
  void plugWork(double dt) {
    Body b = sq.body; Body.Leak l = plugL;
    if (l == null || b == null || b.leaks == null || !b.leaks.contains(l)) { endPlug(); return; }
    if (moving()) { follow(dt, true); return; }
    if (stam < 0.1) { endPlug(); wait = 6; return; }
    double sk = sailor != null ? sailor.skill() : 0.3, sf = 0.4 + 0.6 * stam, job = sailor != null && "carpenter".equals(sailor.job) ? 2 : 1;
    face = l.x >= x ? 1 : -1; act = CrewAnim.A_RELOAD; plugT += dt; u = (plugT % 0.7) / 0.7; stam = Math.max(0, stam - 0.012 / endurance() * dt);
    double k = 0.05 * (0.6 + 0.8 * sk) * sf * job * dt; l.A *= 1 - k; l.r = Math.sqrt(l.A / Math.PI);
    if (l.A < 6) { b.leaks.remove(l); plugged++; labor(0.8); if (sailor != null) sailor.xp += Roster.XP_HIT * 0.5; if (b.player) World.S.say("A leak is plugged"); b.intDirty = true; endPlug(); }
  }
  // ------------------------------------------------------------------ sail handling: the hands go to the foot of a mast and haul on the clewlines and buntlines while the Boatswain stands by and directs them
  public int sailRole; public double sailMastX; public boolean hauling;
  boolean canSail() { return !dead() && (mode == M_STAND || mode == M_WATCH || mode == M_SLEEP || mode == M_MUSTER && !sq.alarm) && sq == home && stam > 0.3 && hp > 0.4 * maxHp && sq.foe == null && foes().isEmpty(); }
  void startSail(int node, int role, double mx) { if (mode == M_SLEEP) { labor = 0; rest = 0; } sailRole = role; sailMastX = mx; hauling = false; mode = M_SAIL; atk = null; goTo(node); runs = true; }
  void endSail() { hauling = false; if (mode == M_SAIL) { mode = watch ? M_WATCH : M_STAND; wait = 1 + sq.rnd.nextDouble() * 2; } idle(); atk = null; }
  void sailWork(double dt) {
    hauling = false;
    if (!sq.sailWanted || dead()) { endSail(); return; }
    if (moving()) { follow(dt, true); return; }
    if (stam < 0.12) { endSail(); wait = 6; return; }                                              // worn out: sits out until recovered
    face = sailMastX >= x ? 1 : -1;
    if (sailRole == 1) { act = CrewAnim.A_GUARD; return; }                                         // the Boatswain stands by the mast and gives the orders
    hauling = true; act = CrewAnim.A_PULL; stam = Math.max(0, stam - 0.012 * dt / endurance()); labor(0.05);
  }
  boolean canFightFire() { return !dead() && (mode == M_STAND || mode == M_WATCH) && sq == home && stam > 0.4 && hp > 0.4 * maxHp && sq.foe == null && foes().isEmpty(); }
  void startFire(Body.Fire f, int node, boolean sand) { fireF = f; fireNode = node; fireSand = sand; sandPaid = false; sandT = 0; mode = M_FIRE; atk = null; goTo(node); runs = true; }
  void endFire() { fireF = null; mode = watch ? M_WATCH : M_STAND; wait = 2 + sq.rnd.nextDouble() * 2; idle(); atk = null; }
  /** how well the weapon in hand cuts planks */
  double chopF() { String fam = main == null ? "" : main.family; switch (fam) { case "axe": return 1.5; case "twohand": return 1.3; case "blunt": return 1.0; case "sabre": return 1.0; case "polearm": return 0.7; case "rapier": return 0.5; case "dagger": return 0.4; default: return 0.35; } }
  CrewAnim.Atk chopAtk() { CrewAnim.Atk best = null; for (CrewAnim.Atk a : style.atk) if (a.kind == 0 && (best == null || a.dmax > best.dmax)) best = a; return best; }
  void fireWork(double dt) {
    Body b = sq.body; Body.Fire f = fireF;
    if (f == null || b == null || !b.fires.contains(f) || !Combat.fireAlive(f) || f.t >= f.life) { endFire(); return; }
    Body.Blk bl = (Body.Blk) f.ref;
    if (moving()) { follow(dt, true); return; }
    if (stam < 0.1) { endFire(); wait = 6; return; }                                              // worn out: sits out until recovered (canFightFire needs 0.4)
    face = bl.gx >= x ? 1 : -1; double sk = sailor != null ? sailor.skill() : 0.3, sf = 0.4 + 0.6 * stam;
    if (fireSand) {
      if (!sandPaid) { if (b.player && Roster.R != null) { if (Roster.R.metalOf("sand") < 1) { fireSand = false; return; } Roster.R.addMetal("sand", -1); } sandPaid = true; }
      act = CrewAnim.A_RELOAD; sandT += dt; u = (sandT % 0.9) / 0.9;
      if (sandT >= 0.9) { sandT = 0; sandThrows++; stam = Math.max(0, stam - 0.02 / endurance()); f.snuff += 0.2 * (0.6 + 0.8 * sk) * sf; if (f.snuff >= 1) { f.t = f.life; if (b.player) World.S.say("Wet sand put the fire out"); endFire(); } }
      return;
    }
    if (atk != null) {
      u = Math.min(1, actT / atk.dur); act = CrewAnim.A_ATTACK;
      if (!hitDone && u >= atk.hit) { hitDone = true; chop(b, bl, sk, sf); }
      if (u >= 1) { atk = null; coolT = 0.15 + 0.2 * (1 - sf); act = CrewAnim.A_GUARD; }
      return;
    }
    if (coolT > 0) { act = CrewAnim.A_GUARD; return; }
    CrewAnim.Atk a = chopAtk(); if (a == null) { atk = null; act = CrewAnim.A_GUARD; sandT += dt; if (sandT > 0.9) { sandT = 0; chop(b, bl, sk, sf); } return; }
    atk = a; actT = 0; u = 0; hitDone = false; act = CrewAnim.A_ATTACK;
  }
  /** one blow at the burning plank: it is chopped away a bit at a time, and when it gives it falls into the sea */
  public static int chops, sandThrows;
  void chop(Body b, Body.Blk bl, double sk, double sf) { chops++;
    stam = Math.max(0, stam - 0.045 / endurance()); labor(0.3); if (sailor != null) sailor.xp += Roster.XP_HIT * 0.2;
    double dmg = bl.maxHp * 0.045 * chopF() * (0.6 + 0.8 * sk) * sf; boolean was = bl.alive; Combat.hitBlock(b, bl, dmg, null);
    if (was && !bl.alive && b.player) World.S.say("The crew hacked a burning plank away");
  }

  // ------------------------------------------------------------------ fighting
  /** whoever this sailor fights: the other squad in a rehearsal; the boarders on his own ship; the defenders on the ship he boarded */
  /** on another ship (a boarder or one who boards)? A man in another layer of his own ship is not away. */
  public boolean away() { return sq != home && !(sq.layers != null && sq.layers == home.layers); }
  public List<Crew> foes() { Squad sq = away() || this.sq.layers == null ? this.sq : this.sq.layers[this.sq.net.centre]; if (sq.foe != null) { if (Squad.DUEL && sq.foe.captain != null && !sq.foe.captain.dead()) { ArrayList<Crew> l = new ArrayList<>(sq.foe.crew); l.add(sq.foe.captain); return l; } return sq.foe.crew; } return !away() ? sq.guests : sq.defenders(); }
  Crew nearestFoe(double range) {
    List<Crew> fl = foes(); if (fl.isEmpty()) return null; Crew best = null; double bd = range;
    for (Crew c : fl) { if (c.dead() || c.mode == M_SLEEP || c.mode == M_WATER) continue; double d = Math.abs(c.x - x) + Math.abs(c.y - y) * 2; if (d < bd) { bd = d; best = c; } }
    return best;
  }
  /** the duel ring: this fighter goes for that one and keeps at it */
  public void duelAggro(Crew t) { if (dead() || t == null || t.dead()) return; if (mode != M_FIGHT || tgt != t) { tgt = t; mode = M_FIGHT; path = new int[0]; repath = 0; } }
  void seekFight() {
    if (foes().isEmpty()) return; Crew e = nearestFoe(watch ? 90 * K() : 260 * K()); if (e == null) return;
    if (hp < maxHp * 0.3 && cour() < 0.6) return; tgt = e; mode = M_FIGHT; path = new int[0]; repath = 0; coolT = Math.max(coolT, 0.2 + sq.rnd.nextDouble() * 0.4);
  }
  double wantRange() { if (fenceable() && tgt != null && tgt.rd != null && tgt.mode != M_DEAD) return fenceReach() * 0.75;      /* a man on the ground: walk right up to him */
    if (fenceable()) return Math.min(style.want * K(), fenceReach() * 1.0) * (1 + 1.1 * fear); return flailWeapon() && mode != M_PLAYER ? Math.max(style.want * K(), flailReach() * 0.7) : style.want * K(); }
  void fight(double dt) {
    if (atk != null) { attacking(dt); return; }
    if (blockT > 0) { act = CrewAnim.A_BLOCK; return; }
    if (hitT > 0) { act = CrewAnim.A_HIT; return; }
    if (tgt == null || tgt.dead() || tgt.mode == M_SLEEP) { tgt = nearestFoe((watch ? 120 : 320) * K()); if (tgt == null) { mode = watch ? M_WATCH : M_STAND; wait = 1; idle(); return; } }
    if (hp < maxHp * 0.25 && cour() < 0.65) { flee(); return; }
    double dx = tgt.x - x, ad = Math.abs(dx), dy = Math.abs(tgt.y - y), k = K(); if (tgt.rd != null && tgt.mode != M_DEAD) { double[][] tb = tgt.bodyBones(); if (tb != null) for (double[] b : tb) { ad = Math.min(ad, Math.abs(b[0] - x)); ad = Math.min(ad, Math.abs(b[2] - x)); } } /* the man is lying: the distance is to the nearest part of him, not to his hips */ double adk = ad / k; if (Math.abs(dx) > 0.5) face = dx > 0 ? 1 : -1;
    boolean sameDeck = dy < 22 * k;
    // pick what to do from the weapon state and the range
    boolean real = gun != null && style.gun;                                 // a real gun is reloaded by every gunner who is not in a melee, with rounds in his pouch
    if ((style.gunOnly || real) && !loaded && reloadT <= 0 && adk > (style.gunOnly ? 30 : 45) && (gun == null || pouch > 0)) { reloadT = reloadTime(); }
    if (reloadT > 0 && (style.gunOnly || real) && adk > (style.gunOnly ? 18 : 30)) { act = CrewAnim.A_RELOAD; return; }
    if (flailWeapon() && mode != M_PLAYER) { if (flailBrain(dt, ad, sameDeck)) return; }
    else flailLive = false;
    swordLive = false; if (fenceable()) fenceBrain(dt, ad, sameDeck);
    if (coolT <= 0 && sameDeck && !(flailWeapon() && mode != M_PLAYER) && !fenceable()) {
      CrewAnim.Atk a = chooseAtk(adk); if (a != null) { atk = a; actT = 0; u = 0; hitDone = false; act = CrewAnim.A_ATTACK; lethalSwap(); return; }
    }
    // movement: close in, or keep away with a pistol
    double want = wantRange();
    if (style.gunOnly && adk < 22 && !loaded && (gun == null || pouch > 0)) { retreat(dt); return; }
    if (sameDeck && ad <= want + 2 && (!style.gunOnly || loaded || adk < 40)) { act = CrewAnim.A_GUARD; return; }
    if (style.gunOnly && loaded && adk < 130 && adk > 22 && sameDeck) { act = CrewAnim.A_GUARD; return; }
    if ((style.gun && !style.gunOnly) && loaded && adk > 30 && adk < 120 && sameDeck) { act = CrewAnim.A_GUARD; return; }
    if (tgt.rd != null && sameDeck && !Double.isNaN(sq.duelFloor) && mode != M_PLAYER) { double dir = Math.signum(tgt.x - x); if (dir != 0) { face = (int) dir; x += dir * WALK * K() * dt; phase += WALK * K() * dt / (13.0 * K()) * Math.PI; act = CrewAnim.A_WALK; runs = false; } else act = CrewAnim.A_GUARD; return; }      // the duel ring has few path nodes: walk straight up to the man on the ground
    repath -= dt; if (!moving() || repath <= 0) { int gn = sq.nav.nearest(tgt.x, tgt.y, 40); if (gn < 0 && tgt.rd != null) gn = sq.nav.nearest(tgt.x, tgt.y, 220 * K()); goTo(gn); repath = 0.5; }
    if (!follow(dt, adk > 60)) {
      if (tgt.rd != null && sameDeck && !Double.isNaN(sq.duelFloor) && ad > want + 2) { double dir = Math.signum(tgt.x - x); if (dir != 0) { face = (int) dir; x += dir * WALK * K() * dt; phase += WALK * K() * dt / (13.0 * K()) * Math.PI; act = CrewAnim.A_WALK; runs = false; } else act = CrewAnim.A_GUARD; }      // the duel ring has few path nodes: walk straight up to the man on the ground
      else act = CrewAnim.A_GUARD; }
  }
  void retreat(double dt) {
    int n = sq.nav.nearest(x - face * 45 * K(), y, 30 * K()); if (n >= 0 && !moving()) goTo(n);
    if (!follow(dt, true)) act = CrewAnim.A_GUARD;
  }
  void flee() { mode = M_FLEE; tgt = null; int best = -1; double bd = 0; for (int k = 0; k < 12; k++) { int n = sq.pickLow(this); if (n < 0) break; double d = Math.abs(sq.nav.nodes.get(n)[0] - x); if (d > bd) { bd = d; best = n; } } goTo(best); }
  CrewAnim.Atk chooseAtk(double ad) {
    CrewAnim.Atk[] A = style.atk; ArrayList<CrewAnim.Atk> ok = new ArrayList<>();
    for (CrewAnim.Atk a : A) {
      if (a.kind == 1 && gun != null) { if (!loaded || ad < a.minR || ad > gunReach() || mateInLine()) continue; if (pouch <= 1 && ad > 40 && hitChance(ad) < 0.3) continue; ok.add(a); continue; }   // the last rounds are not wasted on a long shot
      if (ad < a.minR || ad > a.maxR) continue; if (a.kind == 1 && !loaded) continue; ok.add(a); }
    if (ok.isEmpty()) return null;
    // a gun is used first when it is loaded
    for (CrewAnim.Atk a : ok) if (a.kind == 1) return a;
    return ok.get(sq.rnd.nextInt(ok.size()));
  }
  double preDmg = 0;
  /** the finisher: a two-hander precalculates the thrust's damage, and when that would kill the target he plays the finisher thrust instead of the plain one */
  void lethalSwap() {
    preDmg = 0; if (atk == null || tgt == null || tgt.dead() || main == null || !main.family.equals("twohand") || atk.name == null || !atk.name.contains("thrust")) return;
    CrewAnim.Atk f = null; for (CrewAnim.Atk a : style.atk) if (a.name != null && a.name.contains("finisher")) f = a; if (f == null) return;
    double d = atk.dmin + (atk.dmax - atk.dmin) * sq.rnd.nextDouble();
    if (tgt.hp <= d) { atk = f; preDmg = Math.max(d, tgt.hp + 0.01); } else preDmg = d;
  }
  void attacking(double dt) {
    u = Math.min(1, actT / atk.dur); act = CrewAnim.A_ATTACK;
    if (atk.flashAt >= 0 && !hitDone && u >= atk.flashAt) flash = 1;
    if (!hitDone && u >= atk.hit) { hitDone = true; resolve(); }
    if (u >= 1) { atk = null; coolT = (0.15 + sq.rnd.nextDouble() * 0.5) * (1.5 - skill); act = CrewAnim.A_GUARD; }
  }
  /** the captain's gun follows the crosshair: aimA is the elevation (rad, up positive) toward the mouse, aimFace the side the mouse is on */
  public double aimA, aimTo; public int aimFace = 1; boolean aimLive;
  public void aimAt(boolean on, double lx, double ly) {
    aimLive = on && gun != null && style != null && style.gun && mode == M_PLAYER;
    if (!aimLive) { aimTo = 0; return; }
    double k = K(), dxm = lx - x, dym = ly - (y - 14 * k); aimFace = dxm >= 0 ? 1 : -1;
    aimTo = Math.max(-Math.toRadians(50), Math.min(Math.toRadians(70), Math.atan2(-dym, Math.max(Math.abs(dxm), 10 * k))));
  }
  /** the height of the aim line over a given x (ship coordinates) */
  double aimLineY(double px) { return y - 14 * K() - Math.tan(aimA) * Math.abs(px - x); }
  public double[] muzzle() { double k = K(), a = mode == M_PLAYER ? aimA : 0; return new double[] { x + face * Math.cos(a) * 12 * k, y - 14 * k - Math.sin(a) * 12 * k }; }
  /** a foe within this many px ahead or behind on his level */
  boolean foeWithin(double d) { for (Crew c : foes()) { if (c.dead() || c.mode == M_SLEEP || c.mode == M_WATER) continue; if (Math.abs(c.x - x) <= d && Math.abs(c.y - y) <= 22 * K()) return true; } return false; }
  /** the captain's attack button with a gun in the hand: a shot toward where he faces at the nearest foe on his level (or into the air), or, with the gun empty, the reload from the ship's rounds.
   *  False when it is not for the gun (a foe in arm's reach, or no shooting attack): the melee swing follows. */
  boolean playerGun() {
    if (gun == null || !style.gun || reloadT > 0 && !loaded) return false; CrewAnim.Atk shoot = null; for (CrewAnim.Atk a : style.atk) if (a.kind == 1) { shoot = a; break; } if (shoot == null) return false;
    if (foeWithin(28 * K())) return false;
    if (!loaded) { if (roundsLeft() > 0) reloadT = reloadTime(); return reloadT > 0; }
    if (aimLive) { face = aimFace; aimA = aimTo; }
    atk = shoot; actT = 0; u = 0; hitDone = false; act = CrewAnim.A_ATTACK; tgt = null; double best = gunReach() * K(), k = K();
    for (Crew c : foes()) { if (c.dead() || c.mode == M_SLEEP || c.mode == M_WATER) continue; double dxx = c.x - x; if (dxx * face < -4 * k || Math.abs(c.y - 14 * k - aimLineY(c.x)) > 24 * k) continue; double d = Math.abs(dxx); if (d < best) { best = d; tgt = c; } }
    return true;
  }
  /** one pull of the trigger with the real gun: a misfire is a flash in the pan; otherwise the hit chance, then the load's damage (a charge of shot counts half its pellets) */
  /** the sigma (rad) of the bullet's wander across the line of fire (depth in the side view): the gun's own error, more for a handful of shot, plus a little for the wind */
  public static final double SIG_GUN = 0.0035, SIG_GUN_ACC = 0.0022, SIG_GUN_WIND = 0.0004, ROPE_SHOT_P = 0.5, PIERCE_ABSORB = 14, PIERCE_MIN = 10, THIN_ROPE = 1.6;  /* (kept for tests: a rope this fine goes with one ball) */
  /** P(a shot that crosses a thin rope really strikes it) = ROPE_SHOT_P x [Phi(hw/sz) - Phi(-hw/sz)], sz = R tan(sigma), R = the distance to the rope, hw = half of (rope + ball) thickness, all in px
   *  (4.5 px to the metre). It is far below the cannon's chance because a ball is 2 cm wide and a rope as thin as that; a handful of shot gets one try per two pellets. */
  public double ropeShotP(Firearms.Shot sh, double R) { return ropeShotP(sh, R, 1); }
  public double ropeShotP(Firearms.Shot sh, double R, double gauge) {
    double acc = gun == null ? 3 : gun.acc, ws = World.S != null && World.S.wind != null ? World.S.wind.speed : 0;
    double sg = (SIG_GUN + SIG_GUN_ACC * (9 - Math.min(8, acc)) + SIG_GUN_WIND * ws) * (sh.pellets > 1 ? 2.5 : 1), sz = Math.max(1e-6, R * Math.tan(sg));
    double hw = (1.5 * gauge + 2) / 2 / 100 * 4.5 * K(), p = ROPE_SHOT_P * (Jx.cdf(hw / sz) - Jx.cdf(-hw / sz));
    return sh.pellets > 1 ? 1 - Math.pow(1 - p, Math.max(1, sh.pellets * 0.5)) : p;
  }
  /** where the segment (ox,oy)+t(dx,dy), t in 0..reach crosses the segment a-b: {x, y, t}, or null */
  static double[] crossSeg(double ox, double oy, double dx, double dy, double reach, double[] a, double[] b) {
    double ex = b[0] - a[0], ey = b[1] - a[1], den = dx * ey - dy * ex; if (Math.abs(den) < 1e-9) return null;
    double t = ((a[0] - ox) * ey - (a[1] - oy) * ex) / den, s = ((a[0] - ox) * dy - (a[1] - oy) * dx) / den;
    if (t < 0 || t > reach || s < 0 || s > 1) return null; return new double[] { ox + dx * t, oy + dy * t, t };
  }
  /** one pull of the trigger: the flash, then the ball flies the line from the muzzle at elevation `a` (up positive): it may cut a thin rope it crosses (rarely) and pass through
   *  more than one man while it has the strength left (each man it strikes costs it PIERCE_ABSORB; a handful of shot never passes through) */
  public void fireLine(Firearms.Shot sh, double[] mz, double a) {
    double k = K(), reach = gunReach() * k, dx = face * Math.cos(a), dy = -Math.sin(a);
    // thin ropes the line crosses (on the deck he stands on)
    Body bd = sq.body; if (bd != null && !bd.ropes.isEmpty()) for (Body.RopeRt rp : bd.ropes) {
      if (!rp.alive || rp.snap > 0 || rp.mm == null || rp.mm.isEmpty()) continue;
      double[][] e = Rig.ropeLocalPts(bd, rp); double[] c = crossSeg(mz[0], mz[1], dx, dy, reach, e[0], e[1]); if (c == null) continue; double gg = Rig.ropeGauge(bd, rp);
      if (sq.rnd.nextDouble() >= ropeShotP(sh, Math.max(4, c[2]), gg)) continue;
      double en = (sh.pellets > 1 ? sh.damage * 0.5 : sh.damage) * (1 - 0.4 * Math.min(1, c[2] / Math.max(1, reach))); double was = rp.dmg; Combat.ropeStrike(bd, rp, c[0], c[1], dx, dy, en); ropeHits++; if (rp.snap > 0 && was < 1) ropeCuts++;
    }
    // the men on the line, nearest first
    ArrayList<Crew> hit = new ArrayList<>(); ArrayList<Double> ds = new ArrayList<>();
    for (Crew c : foes()) { if (c.dead() || c.mode == M_SLEEP || c.mode == M_WATER) continue; double d = (c.x - mz[0]) * face; if (d < -2 * k || d > reach) continue; if (Math.abs(c.y - 14 * k - (mz[1] + dy / Math.max(0.05, Math.abs(dx)) * Math.abs(c.x - mz[0]))) > 24 * k) continue;
      int at = 0; while (at < ds.size() && ds.get(at) < d) at++; ds.add(at, d); hit.add(at, c); }
    double e0 = sh.pellets > 1 ? 0 : sh.damage * (1 - 0.4 * Math.min(1, reach > 0 ? ds.isEmpty() ? 0 : ds.get(0) / reach : 0)), en = e0; int struck = 0;
    for (int i = 0; i < hit.size(); i++) {
      Crew c = hit.get(i); double ad = Math.max(0, ds.get(i)) / k;
      if (sq.rnd.nextDouble() < hitChance(ad) * (1 - c.sq.coverBetween(x, c.x, c.y)) * (i == 0 ? 1 : 0.85)) {
        double f = sh.pellets > 1 || e0 <= 0 ? 1 : Math.max(0.45, Math.min(1, en / e0));
        c.hurt(sh.damage * Math.max(1, sh.pellets * 0.5) * f * (0.8 + 0.4 * sq.rnd.nextDouble()), this); struck++;
        if (sailor != null) sailor.xp += Roster.XP_HIT; if (playerSide()) Quests.onHit(gun.id);
        en -= PIERCE_ABSORB; if (sh.pellets > 1 || en < PIERCE_MIN) break;
      }
    }
    if (struck > 1) throughs++;
  }
  public int ropeCuts, ropeHits, throughs;
  /** the shot he fires: the load is spent (a misfire gives a flash and nothing else), the line is flown */
  void shootLine() {
    Firearms.Shot sh = shotNow(); left--; if (left <= 0) loaded = false;
    double[] mz = muzzle(); boolean fizz = sq.rnd.nextDouble() * 100 < sh.misfire; if (fizz) { sq.events.add(new double[] { 0, mz[0], mz[1], face }); loaded = false; left = 0; return; }
    sq.events.add(new double[] { 1, mz[0], mz[1], face });
    double a = mode == M_PLAYER ? aimA : tgt != null && !tgt.dead() ? Math.atan2(-(tgt.y - 14 * K() - mz[1]), Math.max(1, Math.abs(tgt.x - mz[0]))) : 0;
    fireLine(sh, mz, a);
  }
  void shootReal(double ad, double dy) { shootLine(); }
  void resolve() {
    if ((tgt == null || tgt.dead()) && atk != null && atk.kind == 1 && gun != null && mode == M_PLAYER) { shootLine(); return; }      // the captain fired with nobody in front: the shot is spent
    if (tgt == null || tgt.dead()) return; double k = K(), ad = Math.abs(tgt.x - x) / k, dy = (mode == M_PLAYER && gun != null ? Math.abs(tgt.y - 14 * k - aimLineY(tgt.x)) : Math.abs(tgt.y - y)) / k;
    double dmg = preDmg > 0 ? preDmg : atk.dmin + (atk.dmax - atk.dmin) * sq.rnd.nextDouble(); preDmg = 0;
    if (atk.kind == 1) {                                                   // a shot: a puff at the muzzle, the chance falls with distance
      if (gun != null) { shootReal(ad, dy); return; }
      loaded = false; sq.events.add(new double[] { 1, x + face * 11 * K(), y - 14 * K(), face });
      if (sq.rnd.nextDouble() < atk.acc * skill * Math.max(0.2, 1 - ad / 260) * (1 - tgt.sq.coverBetween(x, tgt.x, tgt.y)) && dy < 24) tgt.hurt(dmg, this);
      return;
    }
    if (main != null && main.risky && backfire(dmg)) return;               // a chain swung by a green hand comes back on his mates or on himself
    if (ad > atk.maxR + 4 || dy > 22) return;
    if (sq.rnd.nextDouble() < 0.18 + 0.2 * tgt.skill && tgt.atk == null) { tgt.blockT = 0.35; dmg *= 0.25; }          // parried
    else if (sq.rnd.nextDouble() > 0.55 + 0.4 * skill) return;                                                           // missed
    if (sailor != null) sailor.xp += Roster.XP_HIT;
    tgt.hurt(dmg, this);
  }
  public static final double CHAIN_SAFE = 0.6;                              // skill from which a sailor can be trusted with a chain
  /** an inexperienced sailor swinging a chain may lash the nearest mate (or himself): returns true when it went wrong */
  boolean backfire(double dmg) {
    double sk = sailor != null ? sailor.skill() : 0.3; if (sk >= CHAIN_SAFE || sq.rnd.nextDouble() > 0.4 * (CHAIN_SAFE - sk) / CHAIN_SAFE) return false;
    double k = K(); Crew v = null, best = null; double bd = 1e9;
    for (Crew o : sq.crew) { if (o == this || o.dead() || o.mode == M_SLEEP) continue; double d = Math.abs(o.x - x) / k, dy = Math.abs(o.y - y) / k; if (d < 48 && dy < 22 && d < bd) { bd = d; best = o; } }
    v = best != null && sq.rnd.nextDouble() < 0.7 ? best : this;
    sq.events.add(new double[] { 0, v.x, v.y - 14 * k, v.face }); v.hurt(dmg * 0.8, this); return true;
  }
  /** a flying wood splinter hurts him: the harm grows with its size and the square of its speed (a heavy fast shard of oak cuts deep, a light slow chip only scratches) */
  public void splinterHit(double dmg) { hurt(dmg, null); }
  public void hurt(double dmg, Crew by) {
    if (dead()) return; if (mode == M_PLAYER && by != null && by != this && sq != null && sq.captain == this && !sq.helm && main != null && !playerGun()) sq.capFight = true;      // struck by a blade (a foe, or a turncoat from any ship): the captain is in fight mode at once
    { double gp = guardPass(by); if (gp < 1) { dmg *= gp; SW_BLOCKED++; } } hp -= dmg; sq.events.add(new double[] { 0, x, y - 14 * K(), face });
    if (atk == null) { hitT = 0.28; act = CrewAnim.A_HIT; }
    if (!Boolean.getBoolean("cp.nofall") && hp > 0 && swordLive && rd == null && by != null && by != this) { bal -= dmg / 55 * (1.5 - 0.5 * fStam) * (1 + 0.6 * swLean) * (1 + 0.8 * legHurt); if (bal <= 0 || dmg > 38) { bal = 0.7; double dir = Math.signum(x - by.x); if (dir == 0) dir = -face; if (ragdollOn(dir * (15 + 0.8 * dmg), -8, true)) falls++; else if (Boolean.getBoolean("cp.dbgfall")) System.err.println("FALLFAIL rd=" + rd + " sq.body=" + (sq == null ? null : sq.body) + " inWater=" + inWater + " mode=" + mode + " init=" + rig.init + " raid=" + raid + " idz=" + (sq == null || sq.body == null ? null : sq.body.idz)); } }      // a hard blow, or several, knocks a fencer off his feet: he falls and gets up again
    if (hp <= 0) { if (by != null && by.sailor != null) { by.sailor.xp += Roster.XP_KILL; by.sailor.kills++; } die(); } else if (mode != M_FIGHT && mode != M_SLEEP && mode != M_RAID && mode != M_PLAYER) { tgt = by; mode = M_FIGHT; path = new int[0]; } else if (mode == M_SLEEP) { mode = M_FIGHT; tgt = by; }
  }
  /** a sailor of the player's ship (the jobs of the ship work on him) */
  boolean mine() { return home != null && home.body != null && home.body == World.S.player; }
  /** courage with the quartermaster and the cook behind him */
  double cour() { return courage + (mine() ? Jobs.courage(World.S.jobQ) : 0); }
  void grieve() { if (home != null && home.body != null && home.body.player && home.body == World.S.player) World.S.mourn(sailor != null && sailor.name != null && !sailor.name.isEmpty() ? sailor.name : "A sailor"); }
  void die() { if (mode != M_DEAD) { grieve(); if (sq != null && sq == home) ShipBell.mourn(sq); } mode = M_DEAD; atk = null; deadT = 0; hp = 0; act = CrewAnim.A_DEAD; sq.events.add(new double[] { 2, x, y - 10 * K(), face }); 
    ragdollOn(kickVx, kickVy, false); kickVx = kickVy = 0; }

  // ------------------------------------------------------------------ the raid
  public int raid;                                    // 0 not raiding, 1 walking to the rail, 2 in the air, 3 climbing the enemy hull
  public Body rTarget; int launchNode = -1, goalNode = -1; boolean rClimb; double rH, rLx, rLy, rT, rDur, launchWait;
  /** told to board: walk to the rail, wait one's turn, then jump */
  void sendRaid(Body tb, int launch, int goal, boolean climb, double climbH, double delay) {
    rTarget = tb; launchNode = launch; goalNode = goal; rClimb = climb; rH = climbH; launchWait = delay; raid = 1; mode = M_RAID; tgt = null; atk = null; blockT = 0; hitT = 0; goTo(launch); runs = true;
  }
  public String tgtDbg() { return tgt == null ? "none" : tgt.x + "," + tgt.y + " path " + path.length; }
  public String launchNodeDbg() { double[] q = sq.nav.nodes.get(launchNode); return launchNode + "@" + (int) q[0] + "," + (int) q[1] + " wait " + launchWait; }
  void raidWalk(double dt) {
    Body tb = rTarget;
    if (tb == null || tb.sunk || tb.dead || tb.captured || tb.squad == null || sq.body == null) { raid = 0; rTarget = null; mode = watch ? M_WATCH : M_STAND; wait = 1; idle(); return; }
    if (follow(dt, true)) return;
    double[] lp = sq.nav.nodes.get(launchNode); if (Math.abs(lp[0] - x) > 10 * K() || Math.abs(lp[1] - y) > 6 * K()) { goTo(launchNode); if (moving()) return; if (Math.abs(lp[0] - x) > 40 * K()) { raid = 0; rTarget = null; mode = M_STAND; wait = 1; idle(); return; } }
    idle(); face = tb.x >= sq.body.x ? 1 : -1; launchWait -= dt;
    if (launchWait <= 0 && Raid.alongside(sq.body, tb)) launch();
  }
  public boolean isCap() { return home != null && home.captain == this; }
  /** the captain (or anyone) leaps now from where he stands, no walk to the rail */
  public void jumpOver(Body tb, int goal, boolean climb, double climbH) {
    rTarget = tb; goalNode = goal; rClimb = climb; rH = climbH; launchWait = 0; atk = null; tgt = null; ea = eb = -1; pm = 0; helmLock = false; launch();
  }
  /** a boarder on the enemy deck falls back: to the rail on the side of his own ship, then the jump home */
  void sendBack() {
    Squad es = sq, hs = home; if (es == hs || hs == null || hs.body == null || es.body == null || raid != 0 || dead() || rTarget != null && raid != 0) return;
    Body tb = hs.body; int h = here(); if (h < 0) return; int ln = es.railToward(tb, h); if (ln < 0) return;
    double[] lp = es.nav.nodes.get(ln); int gn = hs.landing(es.body, es.body.worldOf(lp[0], lp[1])); if (gn < 0) return; boolean climb = Raid.climb(es.body, tb);
    rTarget = tb; launchNode = ln; goalNode = gn; rClimb = climb; rH = climb ? Math.max(20, Raid.deckY(es.body) - Raid.deckY(tb)) : 0; launchWait = sq.rnd.nextDouble() * 1.2; raid = 1; mode = M_RAID; tgt = null; atk = null; blockT = 0; hitT = 0; goTo(ln); runs = true;
  }
  void launch() {
    Body me = sq.body, tb = rTarget; double[] gp = tb.squad.nav.nodes.get(goalNode);
    rLx = gp[0] + (sq.rnd.nextDouble() - 0.5) * 22 * K(); rLy = rClimb ? gp[1] + rH : gp[1];
    double[] w = me.worldOf(x, y); wx = w[0]; wy = w[1]; double[] tw = tb.worldOf(rLx, rLy);
    rDur = Math.max(0.55, Math.min(1.4, Math.hypot(tw[0] - wx, tw[1] - wy) / 170)); rT = 0; raid = 2; jumping = true; climbing = false; onTop = false; path = new int[0]; act = CrewAnim.A_JUMP; actT = 0; u = 0;
    if (sq != home) sq.guests.remove(this); else sq.crew.remove(this); if (!home.raiders.contains(this)) home.raiders.add(this); World.S.flyers.add(this);
  }
  /** in the air (a ballistic arc that re-aims at the moving enemy every frame, so the landing is true) or climbing the enemy hull */
  void raidFly(double dt) {
    Body tb = rTarget; actT += dt;
    if (tb == null || tb.sunk || tb.dead) { splashDown(); return; }
    if (raid == 2) {
      double G = Data.PXG, tau = Math.max(0.03, rDur - rT), tw[] = tb.worldOf(rLx, rLy);
      double vx = (tw[0] - wx) / tau, vy = ((tw[1] - wy) - 0.5 * G * tau * tau) / tau; rT += dt; wx += vx * dt; wy += vy * dt + 0.5 * G * dt * dt;
      if (Math.abs(vx) > 1) face = vx > 0 ? 1 : -1; u = Math.min(1, rT / rDur); act = CrewAnim.A_JUMP; phase += dt * 6;
      if (rT >= rDur) { if (!rClimb) { board(goalNode); return; } raid = 3; jumping = false; climbing = true; act = CrewAnim.A_CLIMB; }
    } else {
      double[] gp = tb.squad.nav.nodes.get(goalNode); rLy -= 28 * K() * dt; double[] w = tb.worldOf(rLx, rLy); wx = w[0]; wy = w[1]; act = CrewAnim.A_CLIMB; phase += dt * 5; u = 0.5;
      if (rLy <= gp[1] + 2) { board(goalNode); return; }
    }
    pose(dt);
  }
  /** feet on the enemy deck: from now on the sailor belongs to that ship's frame and fights its defenders */
  void board(int node) {
    Squad es = rTarget.squad; double[] p = es.nav.nodes.get(node); raid = 0; jumping = false; climbing = false; World.S.flyers.remove(this); boolean back = es == home;
    if (back) { home.raiders.remove(this); if (!isCap()) home.crew.add(this); sq = home; } else { sq = es; es.guests.add(this); }
    x = p[0]; y = p[1]; mode = isCap() ? M_PLAYER : M_STAND; if (isCap()) { pn = node; ea = eb = -1; pm = 0; } dest = node; path = new int[0]; wait = 0.2; idle(); onTop = true; tgt = null; actT = 0; if (!isCap()) nudge((sq.rnd.nextDouble() - 0.5) * 24 * K()); pose(0.01);
  }
  /** the ship we were jumping to is gone, or a cannonball got us: into the sea from where we are */
  void splashDown() {
    raid = 0; jumping = false; climbing = false; World w = World.S; w.flyers.remove(this); inWater = true; mode = M_WATER; wvy = 0; rolled = false; doom = false; swimT = 0; fade = 0; sinkT = 0; depth = 0; atk = null; tgt = null; path = new int[0]; act = CrewAnim.A_JUMP; actT = 0; u = 0;
    home.raiders.remove(this); home.out.add(this); w.swimmers.add(this);
  }

  // ------------------------------------------------------------------ cannonballs, falling, the water
  /** is there ship under the feet? (the hull blocks that are still alive) */
  /** the floor broke under him: on a chance he drops onto a deck or floor still standing below him, otherwise (or when there is none) he falls to the sea. True when he stayed aboard */
  /** are these two nodes one step apart on the walkable graph (a stair's next step is not a 'hatch' to go through) */
  boolean joined(int a, int b) { for (Nav.Edge e : sq.nav.adj.get(a)) if (e.to == b) return true; for (Nav.Edge e : sq.nav.adj.get(b)) if (e.to == a) return true; return false; }
  public boolean tumble() {
    Body b = sq.body; if (b != null && sq.rnd.nextDouble() < DROP_DECK) {
      int best = -1; double by = 1e9;
      for (int i = 0; i < sq.nav.nodes.size(); i++) { double[] q = sq.nav.nodes.get(i); if (q[2] == Nav.K_STAIR || Math.abs(q[0] - x) > 34 || q[1] < y + 16 || q[1] >= by) continue;
        boolean held = q[2] == Nav.K_DECK; if (!held) for (Body.Blk bl : b.blocks) if (bl.alive && Geo.pointInPoly(bl.pts, q[0], q[1] + 8, 3)) { held = true; break; }
        if (held) { best = i; by = q[1]; } }
      if (best >= 0) {
        double h = by - y; settle(best); mode = M_STAND; wait = 1.5; path = new int[0]; atk = null; tgt = null; hitT = 0.6; act = CrewAnim.A_HIT;
        if (h > FALL_SAFE) { double dmg = Math.min(maxHp + 1, (h - FALL_SAFE) * FALL_DMG); hp -= dmg; lastFall = "Fell " + (int) h + " px: -" + (int) dmg + " hp"; if (hp <= 0) { hp = 0; die(); } }
        return true;
      }
    }
    fall(World.S, b, 0); return false;
  }
  boolean supported() {
    Body b = sq.body; if (b == null || b.blocks.isEmpty()) return true;
    for (Body.Blk bl : b.blocks) if (bl.alive && (Geo.pointInPoly(bl.pts, x, y + 8, 3) || Geo.pointInPoly(bl.pts, x, y - 10, 3))) return true;
    Design z = b.idz != null ? b.idz : sq.nav.d;   // a deck or a stair of the interior still under his feet holds him even where the hull is holed
    for (Design.Deck e : z.decks) if (Interior.deckAt(e, x) && Math.abs(Interior.dkTop(e, x) - y) < 6) return true;
    for (Design.Stair st : z.stairs) { double lo = Math.min(st.x0, st.x1), hi = Math.max(st.x0, st.x1); if (x >= lo - 3 && x <= hi + 3 && hi > lo && Math.abs(st.y0 + (st.y1 - st.y0) * (x - st.x0) / (st.x1 - st.x0 == 0 ? 1 : st.x1 - st.x0) - y) < 8) return true; }
    if (ea >= 0 || pn >= 0) { double[] q = sq.nav.nodes.get(ea >= 0 ? ea : pn); if (q[2] == Nav.K_STAIR || q[2] == Nav.K_DECK) return true; }
    for (int i = 0; i < sq.nav.nodes.size(); i++) { double[] q = sq.nav.nodes.get(i); if (q[2] == Nav.K_DECK && Math.abs(q[0] - x) < 10 && Math.abs(q[1] - y) < 6 && sq.nav.reach[i]) return true; }     // a standing place of the ship's own floor (the ends of a deck, where a crowd pushes a man to the very edge)
    return false;
  }
  /** the sailor becomes a ragdoll, with his pose as it is and this extra speed (px/s, the ship's coordinates). alive: knocked down, he gets up again. */
  public boolean ragdolling() { return rd != null; }
  public boolean ragdollOn(double kvx, double kvy, boolean alive) {
    if (rd != null || sq == null || (sq.body == null && Double.isNaN(sq.duelFloor)) || inWater || mode == M_WATER || !rig.init || raid >= 2 || (sq.body != null && sq.body.idz == null)) return false;
    double[] J = rig.cur.clone(); String rid = cp.draw.RagSprite.id(this); double[] dm = rid == null ? null : cp.draw.RagSprite.dims(rid); double[][] P = CrewRig.points(J, fig, dm != null ? dm : CrewRig.dims(fig)); double low = Math.max(P[CrewRig.P_FTA][1], P[CrewRig.P_FTB][1]);
    double mvx = jumping || climbing ? vx : 0, mvy = jumping ? vy : 0; if (Boolean.getBoolean("cp.dbgrag")) System.err.println("RAGDOLLON mode=" + mode + " jumping=" + jumping + " vx=" + vx + " vy=" + vy + " kvx=" + kvx + " kvy=" + kvy + " pupPts=" + (pupPts != null) + " age=" + (System.nanoTime() - pupT) / 1e6); if (pupOk() && System.nanoTime() - pupT < 1_500_000_000L && Math.abs(pupOx - (x + stX + leanShiftX())) < 8 && Math.abs(pupOy - y) < 8 && dm != null) rd = new Ragdoll(fig, face >= 0 ? 1 : -1, pupPts, pupOx, pupOy, mvx + kvx, mvy + kvy, rid, dm); else rd = new Ragdoll(fig, face >= 0 ? 1 : -1, pupT != 0 ? new double[J.length] : J, x, y - low, mvx + kvx, mvy + kvy, dm != null ? rid : null, dm);  rd.muscle(alive ? 0.50 : 0.35, alive ? 0.5 : 0.25); if (Math.abs(kvx) > 1) rd.topple(Math.signum(kvx), Math.max(0.6, Math.min(1.8, Math.abs(kvx) * 0.014))); rdT = 0; rdSlow = 0; rdAlive = alive; atk = null; jumping = false; climbing = false; lad = null; return true;
  }
  /** knocked off his feet by a blow (a near miss of a ball, a blast): he flies a little and gets up */
  public void knock(double kvx, double kvy) {
    if (dead() || mode == M_PLAYER || mode == M_WATER || mode == M_SLEEP || raid != 0) return; if (swordLive && rd == null) { bal -= Math.hypot(kvx, kvy) / 500; x += Math.signum(kvx) * Math.min(4, Math.abs(kvx) * 0.05); return; }      // a fencer shoved by a blade staggers, he does not fly: the balance decides when he falls
    if (rd != null) { rd.shove(kvx * 0.5, kvy * 0.5); rdT = Math.min(rdT, 0.3); return; }
    if (ragdollOn(kvx, kvy, true)) { hitT = 1; sq.events.add(new double[] { 0, x, y - 14 * K(), face }); }
  }
  /** one step of the ragdoll: lets go of it when a living sailor has come to rest (back on his feet at the nearest place he can stand), or hands him to the sea */
  void ragStep(double dt, double[] g, RagTerrain gr) {
    if (rd == null) return;
    if (!rd.asleep) { gr.prep(rd); rd.step(dt, g[0], g[1], gr); } if (!rd.ok()) { rd = null; if (!dead()) die(); return; }
    if (mode != M_DEAD) { x = rd.px(); y = rd.lowest() - 2; }      // wherever the lying body is, that is where he is: the foe aims at x,y, and a stale one made him fight a ghost standing where the man had fallen
    World S = World.S;
    if (gr.depth(rd.px(), rd.py()) > 8 && !rd.asleep) {       // into the sea
      boolean was = dead(); x = rd.px(); y = rd.lowest(); rd = null; mode = M_STAND; hp = Math.max(hp, 1); if (sq.body != null) fall(S, sq.body, 0);
      if (was) { hp = 0; die(); sinkT = 1; doom = true; } return;
    }
    if (rd.asleep || rd.speed() < 70) rdSlow += dt; else rdSlow = 0; rdT += dt;
    if (rdAlive && !dead()) {
      if (rdT > 1.1 && rdSlow > 0.3 || rdT > 5) {
        int n = sq.nav.nearest(rd.px(), rd.lowest(), 60 * K()); if (n < 0) n = sq.nav.nearest(rd.px(), rd.lowest(), 220 * K());
        if (n >= 0) { double rx0 = rd.px(); rd = null; settle(n); if (Boolean.getBoolean("cp.dbgsettle")) System.err.println("SETTLE jump " + (int) (x - rx0)); hitT = 0; getT = 2.4; act = CrewAnim.A_IDLE; wait = 1.0; if (dest == pn) path = new int[0]; } else if (rdT > 12) { rd = null; die(); }
      }
    }
  }
  /** a cannonball hit this sailor: dead (a floating one only on the 40% roll made by the game) */
  /** tests only: balls pass through the captain */
  public static boolean GOD; public boolean forceKill;
  public void ballKill() {
    if (dead() || (GOD && mode == M_PLAYER && !forceKill)) return; sq.events.add(new double[] { 0, x, y - 14 * K(), face }); hp = 0; die(); if (inWater) { sinkT = 1; doom = true; }
    if (raid >= 2) { splashDown(); mode = M_DEAD; hp = 0; rolled = true; deadT = 0; act = CrewAnim.A_DEAD; }
  }
  /** an electric shock (lightning through iron): `dmg` hit points at once; the shock stuns whoever survives it */
  public void shock(double dmg) {
    if (dead() || (GOD && mode == M_PLAYER)) return; sq.events.add(new double[] { 0, x, y - 14 * K(), face }); hp -= dmg;
    if (hp <= 0) { hp = 0; die(); if (inWater) { sinkT = 1; doom = true; } } else { hitT = 0.9; act = CrewAnim.A_HIT; atk = null; }
  }
  /** this sailor learns of a ball and steps away from where it will land (the skilled ones see it coming) */
  public void dodge(double dir, Combat.Ball b) {
    if (mode == M_PLAYER || dead() || mode == M_SLEEP || mode == M_WATER || dodgeT > 0) return;
    int n = sq.nav.nearest(x + dir * 62 * K(), y, 30 * K()); if (n < 0) return;
    atk = null; goTo(n); if (!moving()) return; dodgeT = 0.9; dodgeBall = b; dodgeAge = b.age; if (mode == M_STAND || mode == M_WATCH) wait = 1;
  }
  /** over the side: the ship's world position of the sailor, falling to the water; the one drowning roll is made when the splash happens (skill lowers it) */
  public void fall(World S, Body from, double spread) {
    if (inWater || dead()) return; double[] w = from.worldOf(x, y); wx = w[0] + spread; wy = w[1]; wvy = 0; inWater = true; mode = M_WATER; atk = null; tgt = null; path = new int[0]; act = CrewAnim.A_JUMP; actT = 0; u = 0; rolled = false; doom = false; swimT = 0; fade = 0; sinkT = 0; depth = 0;
    rising = wy > S.surfaceY(wx) + 4; doomUp = rising && sq.rnd.nextDouble() < Roster.drownChance(sailor != null ? sailor.skill() : 0.3); if (rising) act = CrewAnim.A_CLIMB;   // came out under the water: they swim up, or do not make it
    sq.out(this); S.swimmers.add(this);
  }
  /** one step in the water. Returns false when this sailor is gone (sunk) */
  public boolean swim(World S, double dt) {
    double surf = S.surfaceY(wx); actT += dt; phase += dt * 6;
    if (dead()) { deadT += dt; depth += 26 * dt; act = CrewAnim.A_DEAD; u = Math.min(1, deadT / 0.9); wy = surf; pose(dt); return depth < 40; }
    if (rising) {                                                                                                                       // under the surface in a flooded hull
      act = CrewAnim.A_CLIMB; actT += 0; u = 0.5;
      if (doomUp) { depth += 30 * dt; if (depth > 40) { hp = 0; if (mode != M_DEAD) grieve(); mode = M_DEAD; gone = true; return false; } }
      else { wy -= 55 * dt; if (wy <= surf) { wy = surf; rising = false; rolled = true; doom = false; sinkT = 0; S.splash(wx, 3, 2); } }
      pose(dt); return true;
    }
    if (!rolled) {
      wvy += Data.PXG * dt; wy += wvy * dt; act = CrewAnim.A_JUMP; u = Math.min(0.9, actT * 1.4);
      if (wy >= surf) { wy = surf; rolled = true; doom = false; swimT = 0; fade = 0; S.splash(wx, 3, 2); if (S.seaHits.size() < 64) S.seaHits.add(new double[] { wx, surf, 0, wvy, 9, 0, 0 }); sinkT = 0; act = CrewAnim.A_CLIMB; }
      pose(dt); return true;
    }
    if (S.saved) { doom = false; depth = Math.max(0, depth - 60 * dt); }                                                             // the battle ended before they went under
    { double wk = S.weather != null ? S.weather.waterK() : 0; chill = Math.min(1, chill + dt * 0.011 * wk); if (chill >= 1 && !doom && !S.saved) { doom = true; sinkT = 0; } }              // the sea takes his heat: he stiffens and goes under
    swimT += dt;                                                                                                                     // each full minute afloat he may lose his strength: a few seconds of weakness (a boat can still reach him), then he goes under
    if (!doom && fade <= 0 && !S.saved && swimT >= 60) { swimT -= 60; if (sq.rnd.nextDouble() < Roster.drownPerMinute(sailor != null ? sailor.skill() : 0.3, hp / Math.max(1, maxHp), chill)) { fade = FADE_T; if (mine()) S.say((sailor != null && sailor.name != null && !sailor.name.isEmpty() ? sailor.name : "A sailor") + " is losing his strength in the water!"); } }
    if (fade > 0 && !doom) { fade -= dt; if (fade <= 0) { fade = 0; doom = true; sinkT = 0; } }
    act = CrewAnim.A_CLIMB; wx += Math.sin(S.t * 0.7 + id) * 3 * dt + (doom ? 0 : Salvage.pull(S, this) * dt);
    if (doom) { sinkT += dt; if (sinkT > 1) { depth += 38 * dt; wy = surf; if (depth > 40) { hp = 0; if (mode != M_DEAD) grieve(); mode = M_DEAD; gone = true; return false; } } else wy = surf; }
    else wy = surf + Math.sin(S.t * 1.6 + id * 1.3) * 1.2;
    pose(dt); return true;
  }

  // ------------------------------------------------------------------ the picture
  /** works out the target pose and eases the puppet toward it */
  void pose(double dt) {
    int a = act; double run = runs ? 1 : 0.5;
    if (a == CrewAnim.A_IDLE && tgt != null && mode == M_FIGHT) a = CrewAnim.A_GUARD;
    CrewAnim.target(a, style, atk, u, phase, run, sq.t + id * 0.37, J);
    if (flailLive) flailArm(dt); else if (swordLive) { swordArm(dt); guardArm(dt); } else guardT = 0;
    if (mode == M_PLAYER && gun != null) { aimA += (aimTo - aimA) * Math.min(1, dt * 14); if (a != CrewAnim.A_RELOAD && Math.abs(aimA) > 0.01 && (a == CrewAnim.A_IDLE || a == CrewAnim.A_WALK || a == CrewAnim.A_RUN || a == CrewAnim.A_ATTACK || a == CrewAnim.A_GUARD)) { J[6] += aimA; if (style.main != null && style.main.hands == 2) J[4] += aimA; } }
    double rate = flailLive || swordLive ? 40 : a == CrewAnim.A_ATTACK ? 34 : a == CrewAnim.A_HIT || a == CrewAnim.A_BLOCK ? 30 : a == CrewAnim.A_DEAD ? 12 : a == CrewAnim.A_WALK || a == CrewAnim.A_RUN || a == CrewAnim.A_STAIR ? 18 : a == CrewAnim.A_CLIMB || a == CrewAnim.A_HANG ? 22 : 12;
    CrewAnim.step(rig, J, dt, rate);
  }
}
