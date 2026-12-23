package cp;

import cp.draw.CrewRig;
import java.util.*;

/** A crewman as a physical body: 11 points joined by bones (head, neck, pelvis, two elbows and hands, two knees and feet), moved by position-based dynamics (the same method as the flag cloth).
 *  The bones keep their length, the knees and elbows bend only the way a knee or an elbow bends, the hips, the neck and the knees have limits. The points collide with the ground (through a Terrain), with the water and with other ragdolls.
 *  It lives in the ship's own coordinates (x right, y down), so a ship that heaves carries it; gravity is given in those coordinates. */
public final class Ragdoll {
  /** what the body meets. All in the ship's coordinates. */
  public interface Terrain {
    /** a ball of radius r at (x, y) that came from (px, py): the vector that moves it out of the ground, or null. Index 0 and 1 are the push, 2 and 3 the surface normal (pointing out of the ground). */
    double[] push(double x, double y, double px, double py, double r);
    /** how far under water the point is (0 or less: dry; a room inside a hull is dry) */
    double depth(double x, double y);
  }
  public final int fig, face; /** the side-view rig the body is drawn from (null: the puppet) */ public String rig; public final double[] x = new double[CrewRig.NP], y = new double[CrewRig.NP], px = new double[CrewRig.NP], py = new double[CrewRig.NP], r = new double[CrewRig.NP], w = new double[CrewRig.NP];
  final double[] len; public double age, still; public boolean asleep, inWater, touched; public double hurt;
  /** the ground normal under the feet and pelvis last step (for standing up) */
  public int contacts;
  /** muscles: for a moment the body holds the pose it was in (pulled back toward it, relative to the pelvis), the less the longer it has been hit: he staggers and goes down instead of going limp at once */
  double[][] tgt; double tone0, toneT, mAge;
  public void muscle(double tone, double secs) { tgt = new double[CrewRig.NP][2]; for (int i = 0; i < CrewRig.NP; i++) { tgt[i][0] = face * (x[i] - x[CrewRig.P_PEL]); tgt[i][1] = y[i] - y[CrewRig.P_PEL]; } tone0 = tone; toneT = Math.max(0.05, secs); mAge = 0; }
  static final int[][] BONES = { { CrewRig.P_HEAD, CrewRig.P_NECK }, { CrewRig.P_NECK, CrewRig.P_PEL }, { CrewRig.P_NECK, CrewRig.P_ELA }, { CrewRig.P_ELA, CrewRig.P_HNA }, { CrewRig.P_NECK, CrewRig.P_ELB }, { CrewRig.P_ELB, CrewRig.P_HNB },
    { CrewRig.P_PEL, CrewRig.P_KNA }, { CrewRig.P_KNA, CrewRig.P_FTA }, { CrewRig.P_PEL, CrewRig.P_KNB }, { CrewRig.P_KNB, CrewRig.P_FTB } };
  final double[] bl = new double[BONES.length];
  static final boolean NOLIM = Boolean.getBoolean("cp.nolim");
  static final boolean NOKL = Boolean.getBoolean("cp.nokl"), NOKB = Boolean.getBoolean("cp.nokb");
  static final boolean NOBEND = Boolean.getBoolean("cp.nobend");
  public static final double SUB = 1.0 / 120, DAMP = 0.992, FRICTION = 0.18, ITER = 10;

  /** from a pose J (CrewAnim layout) of a figure standing with the pelvis at (ox, oy) in the ship's coordinates, facing `face` (+1 right, -1 left), moving at (vx, vy) px/s */
  public Ragdoll(int fig, int face, double[] J, double ox, double oy, double vx, double vy) { this(fig, face, J, ox, oy, vx, vy, null, null); }
  public Ragdoll(int fig, int face, double[] J, double ox, double oy, double vx, double vy, String rig, double[] dims) {
    this(fig, face, CrewRig.points(J, fig, dims != null ? dims : CrewRig.dims(fig)), ox, oy, vx, vy, rig, dims != null ? dims : CrewRig.dims(fig));
  }
  /** the body starts in the pose P (points in the figure's space: x forward, y down; origin at ox, oy in the world) */
  public Ragdoll(int fig, int face, double[][] P, double ox, double oy, double vx, double vy, String rig, double[] d) {
    this.fig = fig; this.face = face >= 0 ? 1 : -1; this.rig = rig; len = d;
    for (int i = 0; i < CrewRig.NP; i++) { x[i] = ox + this.face * P[i][0]; y[i] = oy + P[i][1]; px[i] = x[i] - vx * SUB; py[i] = y[i] - vy * SUB; }
    double s = Nav.CREW_PX / 43.0;
    r[CrewRig.P_HEAD] = 4.2 * s; r[CrewRig.P_NECK] = 3 * s; r[CrewRig.P_PEL] = 4 * s; r[CrewRig.P_ELA] = r[CrewRig.P_ELB] = 2.4 * s; r[CrewRig.P_HNA] = r[CrewRig.P_HNB] = 2 * s; r[CrewRig.P_KNA] = r[CrewRig.P_KNB] = 2.8 * s; r[CrewRig.P_FTA] = r[CrewRig.P_FTB] = 2.2 * s;
    Arrays.fill(w, 1); w[CrewRig.P_PEL] = 0.5; w[CrewRig.P_NECK] = 0.7; w[CrewRig.P_HEAD] = 0.8;       // the heavy parts move less
    for (int i = 0; i < BONES.length; i++) bl[i] = Math.hypot(x[BONES[i][0]] - x[BONES[i][1]], y[BONES[i][0]] - y[BONES[i][1]]);
    for (int i = 0; i < BONES.length; i++) if (bl[i] < 1) bl[i] = 1;
  }

  /** the figure's pose J and the pelvis position, to draw with CrewRig (the world matrix is T(pelvis) * S(face, 1)) */
  public double[] pose() {
    double[][] P = new double[CrewRig.NP][2]; for (int i = 0; i < CrewRig.NP; i++) { P[i][0] = face * (x[i] - x[CrewRig.P_PEL]); P[i][1] = y[i] - y[CrewRig.P_PEL]; }
    return CrewRig.pose(P, fig);
  }
  public double px() { return x[CrewRig.P_PEL]; }
  public double py() { return y[CrewRig.P_PEL]; }
  /** the lowest point of the body (the feet or whatever is lowest) */
  public double lowest() { double m = -1e18; for (int i = 0; i < CrewRig.NP; i++) m = Math.max(m, y[i] + r[i]); return m; }
  public double speed() { double m = 0; for (int i = 0; i < CrewRig.NP; i++) m = Math.max(m, Math.hypot(x[i] - px[i], y[i] - py[i]) / SUB); return m; }
  /** is it lying down? (the torso is nearer to horizontal than to upright) */
  public boolean lying() { return Math.abs(y[CrewRig.P_NECK] - y[CrewRig.P_PEL]) < 0.6 * Math.hypot(x[CrewRig.P_NECK] - x[CrewRig.P_PEL], y[CrewRig.P_NECK] - y[CrewRig.P_PEL]) || y[CrewRig.P_NECK] > y[CrewRig.P_PEL]; }

  public void wake() { asleep = false; still = 0; }
  /** a blow: everything within `rad` of (cx, cy) is pushed away at up to `v` px/s (less with distance) */
  public void blast(double cx, double cy, double rad, double v) {
    wake(); for (int i = 0; i < CrewRig.NP; i++) { double dx = x[i] - cx, dy = y[i] - cy, d = Math.hypot(dx, dy); if (d > rad) continue; double k = (1 - d / rad) * v * SUB / Math.max(1, d); px[i] -= dx * k; py[i] -= dy * k; }
  }
  /** a heavy thing moving through the box (x0, y0)-(x1, y1) at (vx, vy) carries along every point of the body that is inside it */
  public void sweep(double x0, double y0, double x1, double y1, double vx, double vy) {
    for (int i = 0; i < CrewRig.NP; i++) if (x[i] + r[i] >= x0 && x[i] - r[i] <= x1 && y[i] + r[i] >= y0 && y[i] - r[i] <= y1) { wake(); double cx = x[i] - px[i], cy = y[i] - py[i], tx = vx * SUB, ty = vy * SUB; px[i] = x[i] - (cx + (tx - cx) * 0.6); py[i] = y[i] - (cy + (ty - cy) * 0.6); }
  }
  /** push everything with the velocity (vx, vy) in px/s */
  /** a blow to the upper body: the higher a point, the more it is thrown along dir (px per substep at the head), so he topples over instead of dropping onto his seat */
  public void topple(double dir, double amt) { double top = Double.MAX_VALUE, bot = -Double.MAX_VALUE; for (int i = 0; i < CrewRig.NP; i++) { top = Math.min(top, y[i]); bot = Math.max(bot, y[i]); } double hgt = Math.max(1, bot - top); for (int i = 0; i < CrewRig.NP; i++) { double hf = (bot - y[i]) / hgt; px[i] -= dir * amt * hf * hf; } wake(); }
  public void shove(double vx, double vy) { if (Boolean.getBoolean("cp.dbgshove")) { System.err.println("SHOVE " + vx + " " + vy); new Throwable().printStackTrace(); } wake(); for (int i = 0; i < CrewRig.NP; i++) { px[i] -= vx * SUB; py[i] -= vy * SUB; } }

  /** moves the body by dt seconds; gx, gy: gravity in the ship's coordinates (px/s^2); the ship moves by (sx, sy) px since the last call (so the body does not stay behind) */
  public void step(double dt, double gx, double gy, Terrain T) {
    if (asleep) return; age += dt; int n = Math.max(1, Math.min(6, (int) Math.ceil(dt / SUB - 1e-9))); double h = dt / n; double hh = h * h;
    contacts = 0; inWater = false;
    for (int k = 0; k < n; k++) {
      for (int i = 0; i < CrewRig.NP; i++) {
        double vx = (x[i] - px[i]) * DAMP, vy = (y[i] - py[i]) * DAMP; px[i] = x[i]; py[i] = y[i];
        double sub = T == null ? -1 : T.depth(x[i], y[i]);
        double ax = gx, ay = gy;
        if (sub > 0) { inWater = true; double depth = Math.min(1, sub / 10); ay -= gy * 1.25 * depth; vx *= 1 - 0.05 * depth * 6 * h * 60 / 6; vy *= 1 - 0.09 * depth; }       // the sea holds him up and slows him
        x[i] += vx + ax * hh; y[i] += vy + ay * hh;
      }
      if (tgt != null) { mAge += h; double tn = tone0 * Math.max(0, 1 - mAge / toneT); if (tn <= 0) tgt = null; else { double tx = x[CrewRig.P_PEL], ty = y[CrewRig.P_PEL]; for (int i = 0; i < CrewRig.NP; i++) { if (i == CrewRig.P_PEL) continue; double mk = tn * 0.30 * (i == CrewRig.P_NECK || i == CrewRig.P_KNA || i == CrewRig.P_KNB || i == CrewRig.P_FTA || i == CrewRig.P_FTB ? 1.0 : 0.7); x[i] += (tx + face * tgt[i][0] - x[i]) * mk; y[i] += (ty + tgt[i][1] - y[i]) * mk; } } }
      double m0 = DBG ? md() : 0; solve(T); if (DBG && age > 0.5 && md() > 9) { StringBuilder sb = new StringBuilder("JUMP " + (int) age + " "); for (int i = 0; i < CrewRig.NP; i++) sb.append(String.format("[%d %.0f,%.0f d%.1f w%.2f r%.0f] ", i, x[i], y[i], Math.hypot(x[i]-px[i], y[i]-py[i]), w[i], r[i])); System.err.println(sb); }
    }
    for (int i = 0; i < CrewRig.NP; i++) { double dx = x[i] - px[i], dy = y[i] - py[i], m = Math.hypot(dx, dy), cap = 10; if (m > cap) { px[i] = x[i] - dx / m * cap; py[i] = y[i] - dy / m * cap; } }      // no point moves faster than 1200 px/s
    wT += dt; if (wT >= 0.5) { double mv = 0; for (int i = 0; i < CrewRig.NP; i++) mv = Math.max(mv, Math.hypot(x[i] - wx[i], y[i] - wy[i])); if (wx[0] == 0 && wy[0] == 0) mv = 99; boolean calm = mv < 5 && contacts > 0 && !inWater; for (int i = 0; i < CrewRig.NP; i++) { wx[i] = x[i]; wy[i] = y[i]; } wT = 0; calmN = calm ? calmN + 1 : 0; if (calmN >= 2) { asleep = true; for (int i = 0; i < CrewRig.NP; i++) { px[i] = x[i]; py[i] = y[i]; } } }      // a body that has stayed within 5 px for a second lies still, however much its points buzz
    double sp = speed(); if (sp < 48) still += dt; else still = 0; if (still > 0.6 && contacts > 0 && !inWater) asleep = true;
  }

  double wT; int calmN; final double[] wx = new double[CrewRig.NP], wy = new double[CrewRig.NP];
  static final boolean DBG = Boolean.getBoolean("cp.dbgrag2");
  double md() { double m = 0; for (int i = 0; i < CrewRig.NP; i++) m = Math.max(m, Math.hypot(x[i] - px[i], y[i] - py[i])); return m; }
  void solve(Terrain T) {
    for (int it = 0; it < ITER; it++) {
      for (int i = 0; i < BONES.length; i++) { int a = BONES[i][0], b = BONES[i][1]; dist(a, b, bl[i], bl[i], 1); }
      // the shape: the neck does not fold the head onto the chest, the hips and the knees have limits, a knee and an elbow bend one way
      limit(CrewRig.P_HEAD, CrewRig.P_NECK, CrewRig.P_PEL, 125, 180);
      limit(CrewRig.P_NECK, CrewRig.P_PEL, CrewRig.P_KNA, 30, 180); limit(CrewRig.P_NECK, CrewRig.P_PEL, CrewRig.P_KNB, 30, 180);
      if (!NOKL) { limit(CrewRig.P_PEL, CrewRig.P_KNA, CrewRig.P_FTA, 18, 180); limit(CrewRig.P_PEL, CrewRig.P_KNB, CrewRig.P_FTB, 18, 180); }
      limit(CrewRig.P_NECK, CrewRig.P_ELA, CrewRig.P_HNA, 8, 180); limit(CrewRig.P_NECK, CrewRig.P_ELB, CrewRig.P_HNB, 8, 180);      // the arm bends (the fencing body has a real elbow); it was 160, which fought the bent arms of the fencing pose
      limit(CrewRig.P_PEL, CrewRig.P_NECK, CrewRig.P_ELA, 0, 175); limit(CrewRig.P_PEL, CrewRig.P_NECK, CrewRig.P_ELB, 0, 175);
      if (!NOBEND) { if (!NOKB) { bend(CrewRig.P_PEL, CrewRig.P_KNA, CrewRig.P_FTA, +1); bend(CrewRig.P_PEL, CrewRig.P_KNB, CrewRig.P_FTB, +1); }
      bend(CrewRig.P_NECK, CrewRig.P_ELA, CrewRig.P_HNA, -1); bend(CrewRig.P_NECK, CrewRig.P_ELB, CrewRig.P_HNB, -1); }
      // the legs do not pass through each other: the feet and knees keep a little apart
      dist(CrewRig.P_FTA, CrewRig.P_FTB, 3.5, 1e9, 0.5); dist(CrewRig.P_KNA, CrewRig.P_KNB, 3.5, 1e9, 0.5);
      if (T != null && it >= ITER - 4) collide(T, it == ITER - 1);
    }
    for (int k = 0; k < 3; k++) for (int i = 0; i < BONES.length; i++) dist(BONES[i][0], BONES[i][1], bl[i], bl[i], 1);
  }

  /** keeps the distance between two points between lo and hi; k = how much of the error to correct */
  void dist(int a, int b, double lo, double hi, double k) {
    double dx = x[b] - x[a], dy = y[b] - y[a], d = Math.hypot(dx, dy); if (d < 1e-9) return; double e = d < lo ? d - lo : d > hi ? d - hi : 0; if (e == 0) return;
    double wa = w[a], wb = w[b], s = wa + wb; if (s == 0) return; double c = e / d * k / s; x[a] += dx * c * wa; y[a] += dy * c * wa; x[b] -= dx * c * wb; y[b] -= dy * c * wb;
  }
  /** the angle at b between the bones b-a and b-c stays between lo and hi degrees (as a limit on the distance a-c by the law of cosines) */
  void limit(int a, int b, int c, double lo, double hi) {
    double la = Math.hypot(x[a] - x[b], y[a] - y[b]), lc = Math.hypot(x[c] - x[b], y[c] - y[b]); if (la < 1e-6 || lc < 1e-6) return;
    double dl = Math.sqrt(Math.max(0, la * la + lc * lc - 2 * la * lc * Math.cos(Math.toRadians(lo)))), dh = hi >= 179.9 ? 1e9 : Math.sqrt(la * la + lc * lc - 2 * la * lc * Math.cos(Math.toRadians(hi)));
    if (NOLIM) return; dist(a, c, dl, dh, 0.6);
  }
  /** a hinge that bends only one way: side +1 = the knee (the lower bone swings backward, away from the facing side), -1 = the elbow (forward). If the joint is bent the wrong way the end is mirrored across the upper bone. */
  void bend(int a, int b, int c, int side) {
    double ux = x[b] - x[a], uy = y[b] - y[a], vx = x[c] - x[b], vy = y[c] - y[b], cr = (ux * vy - uy * vx) * face * side, ul = Math.hypot(ux, uy); if (ul < 1e-9) return;
    double c2 = cr / ul; if (c2 >= -0.4) return;       // only when it is clearly the wrong way
    // the middle joint is carried across the line from the first point to the last: a mirror image keeps both bones their length, so the bone constraints have nothing to fight (moving the end point made the foot buzz at the speed cap); no speed is given to it
    double lx = x[c] - x[a], ly = y[c] - y[a], ll = Math.hypot(lx, ly); if (ll < 1e-6) return; double nx = -ly / ll, ny = lx / ll, off = (x[b] - x[a]) * nx + (y[b] - y[a]) * ny, mv = -2 * off * 0.5;
    x[b] += nx * mv; y[b] += ny * mv; px[b] += nx * mv; py[b] += ny * mv;
  }

  void collide(Terrain T, boolean last) {
    for (int i = 0; i < CrewRig.NP; i++) {
      double[] q = T.push(x[i], y[i], px[i], py[i], r[i]); if (q == null) continue;
      x[i] += q[0]; y[i] += q[1]; if (Math.abs(q[2]) > 0.5) { px[i] += q[0]; py[i] += q[1]; } touched = true;      // a wall puts a body back without giving it the speed of the correction if (last) contacts++;
      // friction and no bounce: the part of the move that went into the ground is lost, the part along it is slowed
      double vx = x[i] - px[i], vy = y[i] - py[i], vn = vx * q[2] + vy * q[3];
      if (vn < 0) { vx -= vn * q[2] * 1.12; vy -= vn * q[3] * 1.12; double tx = -q[3], ty = q[2], vt = vx * tx + vy * ty; vx -= vt * tx * FRICTION; vy -= vt * ty * FRICTION; px[i] = x[i] - vx * 0.8; py[i] = y[i] - vy * 0.8; } else if (q[3] < -0.5) { px[i] = x[i] - vx * 0.6; py[i] = y[i] - vy * 0.6; }      // resting on the ground: a point that keeps touching it is calmed, so a hand or a foot cannot buzz      // a body on the ground loses a fifth of its speed at every touch: it lies down, it does not crawl or skate
    }
  }

  /** bodies against each other: heads, chests, pelvises, knees and feet keep a body's width apart */
  public static void collide(List<Ragdoll> list) {
    int n = list.size(); int[] idx = { CrewRig.P_HEAD, CrewRig.P_NECK, CrewRig.P_PEL, CrewRig.P_KNA, CrewRig.P_KNB, CrewRig.P_FTA, CrewRig.P_FTB };
    for (int i = 0; i < n; i++) { Ragdoll a = list.get(i); for (int j = i + 1; j < n; j++) { Ragdoll b = list.get(j); if (a.asleep && b.asleep) continue; if (Math.abs(a.px() - b.px()) > 60 || Math.abs(a.py() - b.py()) > 60) continue;
      for (int p : idx) for (int q : idx) { double dx = b.x[q] - a.x[p], dy = b.y[q] - a.y[p], m = a.r[p] + b.r[q] + 0.8, d2 = dx * dx + dy * dy; if (d2 >= m * m || d2 < 1e-12) continue; double d = Math.sqrt(d2), c = (m - d) / d * 0.5 * 0.6;
        double wa = a.w[p], wb = b.w[q], s = wa + wb; a.x[p] -= dx * c * wa / s * 2; a.y[p] -= dy * c * wa / s * 2; b.x[q] += dx * c * wb / s * 2; b.y[q] += dy * c * wb / s * 2; if (a.asleep && Math.abs(c) > 0.05) a.wake(); if (b.asleep && Math.abs(c) > 0.05) b.wake(); } } }
  }

  /** is any point finite? (a guard against a blown-up simulation) */
  public boolean ok() { for (int i = 0; i < CrewRig.NP; i++) if (!(Math.abs(x[i]) < 1e7 && Math.abs(y[i]) < 1e7)) return false; return true; }
}
