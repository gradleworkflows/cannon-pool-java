package cp;

import java.util.*;

/** One procedural skeleton for every animal: a spine that follows its head (so turns curve the body), a travelling wave along it (swimming), appendages (fins, flippers, flukes), tentacles (verlet chains that trail
 *  in the water), and legs with two-bone IK and a gait (cats, dogs, bears). A species is only data: segment lengths, a width profile, which appendages and how they move. Logic only: no drawing here.
 *  World units are px, y down, the animal faces +x when facing = 1. */
public final class Beast {
  public static final int FISH = 0, WHALE = 1, SQUID = 2, SEAL = 3, BEAR = 4, CAT = 5, DOG = 6, SERPENT = 7, RAY = 8;
  public String name; public int kind;
  public double x, y, facing = 1, heading;            // the head; heading in radians (0 = +x), already includes facing
  public double[] px, py, len, wid, rx, ry;                    // spine points head -> tail, segment lengths, half widths
  public double phase, freq = 1.5, amp = 0.2, waveLen = 1.0, speed, jet;      // amp: tail beat as a fraction of body length at the tip
  public boolean arch;                                 // the seal: the body humps along the ground instead of swimming
  public final ArrayList<Fin> fins = new ArrayList<>(); public final ArrayList<Tent> tents = new ArrayList<>(); public final ArrayList<Leg> legs = new ArrayList<>();
  public double groundY = Double.NaN;                  // land animals walk on this
  public double bodyLen, turnRate = 2.2;

  /** a flipper, fin or fluke on the spine: swings about its root with a phase offset */
  public static final class Fin { public int at; public double side = 1, length, width, swing, phaseOff, baseAng; public boolean tail; public double ang, sq = 1; public double[] tip = new double[2], root = new double[2]; }
  /** a verlet chain hanging from a spine point (squid arms, kraken, whiskers, tails of cats) */
  public static final class Tent { public int at, n; public double seg, thick, curl, droop; public double[] x, y, ox, oy; public double ax, ay; }
  /** a leg: hip on the spine, two bones, planted foot and a gait phase */
  public static final class Leg { public int at; public double thigh, shin, gaitOff, hipDy, lift = 12, stride = 30, duty = 0.6; public boolean kneeBack; public double hx, hy, kx, ky, fx, fy, t; public boolean planted; public double plantX, plantY; }

  // ---------------------------------------------------------------- species
  static double[] prof(int n, double[] key) { double[] w = new double[n]; for (int i = 0; i < n; i++) { double s = i / (double) (n - 1) * (key.length - 1); int a = (int) Math.min(key.length - 2, Math.floor(s)); double t = s - a; t = t * t * (3 - 2 * t); w[i] = key[a] * (1 - t) + key[a + 1] * t; } return w; }
  static Beast base(String name, int kind, int n, double total, double[] widthKey) { Beast b = new Beast(); b.name = name; b.kind = kind; b.px = new double[n]; b.py = new double[n]; b.rx = new double[n]; b.ry = new double[n]; b.len = new double[n - 1]; b.wid = prof(n, widthKey); for (int i = 0; i < n - 1; i++) b.len[i] = total / (n - 1); b.bodyLen = total; return b; }
  static Fin fin(int at, double side, double length, double width, double swing, double off, double baseAng) { Fin f = new Fin(); f.at = at; f.side = side; f.length = length; f.width = width; f.swing = swing; f.phaseOff = off; f.baseAng = baseAng; return f; }
  static Tent tent(int at, int n, double seg, double thick, double curl, double droop) { Tent t = new Tent(); t.at = at; t.n = n; t.seg = seg; t.thick = thick; t.curl = curl; t.droop = droop; t.x = new double[n]; t.y = new double[n]; t.ox = new double[n]; t.oy = new double[n]; return t; }
  static Leg leg(int at, double thigh, double shin, double off, boolean kneeBack, double stride) { Leg l = new Leg(); l.at = at; l.thigh = thigh; l.shin = shin; l.gaitOff = off; l.kneeBack = kneeBack; l.stride = stride; return l; }

  /** a small schooling fish: tail beats fast, the body stays stiff in front */
  public static Beast fish(double size) { Beast b = base("fish", FISH, 9, 60 * size, new double[] { 0.1, 0.62, 0.78, 0.5, 0.22, 0.14 }); b.freq = 3.2; b.amp = 0.2; b.waveLen = 0.8;
    Fin t = fin(8, 1, 22 * size, 24 * size, 0, 0, 0); t.tail = true; b.fins.add(t); b.fins.add(fin(3, 1, 14 * size, 8 * size, 0.5, 0, 0.9)); b.fins.add(fin(2, -1, 10 * size, 6 * size, 0.3, 0.5, -0.7)); return b.finish(); }
  /** a baleen whale: long and slow, vertical flukes, big flippers (humpback has very long ones) */
  public static Beast whale(double size, double flipper) { Beast b = base("whale", WHALE, 14, 420 * size, new double[] { 0.08, 0.55, 0.95, 1.0, 0.8, 0.45, 0.22, 0.12 }); b.freq = 0.45; b.amp = 0.12; b.waveLen = 0.9;
    Fin t = fin(13, 1, 70 * size, 110 * size, 0, 0, 0); t.tail = true; b.fins.add(t); b.fins.add(fin(4, 1, flipper * 70 * size, 22 * size, 0.35, 0, 0.7)); b.fins.add(fin(3, -1, flipper * 62 * size, 18 * size, 0.35, 0.5, -0.6)); b.fins.add(fin(9, 1, 30 * size, 18 * size, 0, 0, 0.1)); return b.finish(); }
  /** a squid: a pulsing mantle behind, eight arms and two long feeding tentacles that trail when it jets */
  public static Beast squid(double size) { Beast b = base("squid", SQUID, 8, 150 * size, new double[] { 0.12, 0.5, 0.6, 0.66, 0.5, 0.1 }); b.freq = 0.5; b.amp = 0.03; b.waveLen = 0.5;
    for (int i = 0; i < 8; i++) b.tents.add(tent(0, 9, 14 * size, 4 * size, 0.15 * (i - 3.5), 0.4)); for (int i = 0; i < 2; i++) b.tents.add(tent(0, 14, 20 * size, 3 * size, 0.3 * (i - 0.5), 0.2));
    b.fins.add(fin(6, 1, 36 * size, 60 * size, 0.2, 0, 0)); b.fins.get(0).tail = true; return b.finish(); }
  /** a seal: humps along the ground on its belly with two flippers, swims with hind flippers */
  public static Beast seal(double size) { Beast b = base("seal", SEAL, 9, 100 * size, new double[] { 0.25, 0.7, 0.95, 0.9, 0.6, 0.3, 0.2 }); b.freq = 1.1; b.amp = 0.1; b.arch = true; b.waveLen = 1.2; b.fins.add(fin(2, 1, 22 * size, 9 * size, 0.6, 0, 1.2)); Fin t = fin(8, 1, 24 * size, 26 * size, 0, 0, 0); t.tail = true; b.fins.add(t); return b.finish(); }
  /** a polar bear / large quadruped */
  public static Beast bear(double size) { Beast b = quad("bear", BEAR, 120 * size, size, 0.9, 38 * size, 36 * size, 40 * size); return b; }
  public static Beast cat(double size) { Beast b = quad("cat", CAT, 40 * size, size, 0.6, 12 * size, 12 * size, 14 * size); b.tents.add(tent(7, 8, 5 * size, 2.2 * size, 0.0, -0.6)); return b.finish(); }
  public static Beast dog(double size) { Beast b = quad("dog", DOG, 60 * size, size, 0.65, 18 * size, 18 * size, 20 * size); b.tents.add(tent(7, 5, 5 * size, 2.5 * size, 0.0, -0.9)); return b.finish(); }
  static Beast quad(String name, int kind, double total, double size, double tall, double th, double sh, double stride) { Beast b = base(name, kind, 9, total, new double[] { 0.45, 0.6, 0.62, 0.55, 0.5, 0.5, 0.3 }); b.freq = 1.2; b.amp = 0.01;
    b.legs.add(leg(1, th, sh, 0.0, false, stride)); b.legs.add(leg(1, th, sh, 0.5, false, stride)); b.legs.add(leg(6, th, sh, 0.25, true, stride)); b.legs.add(leg(6, th, sh, 0.75, true, stride)); return b.finish(); }
  /** an endless serpent: a long sine of a body (sea serpent, eel) */
  public static Beast serpent(double size) { Beast b = base("serpent", SERPENT, 26, 700 * size, new double[] { 0.12, 0.6, 0.5, 0.45, 0.3, 0.1 }); b.freq = 0.7; b.amp = 0.16; b.waveLen = 1.7; return b.finish(); }
  Beast finish() { place(0, 0, 1); return this; }

  // ---------------------------------------------------------------- motion
  /** put the head at (hx, hy) facing dir and lay the spine straight behind it */
  public void place(double hx, double hy, double dir) { x = hx; y = hy; facing = dir; heading = dir > 0 ? 0 : Math.PI; double acc = 0; for (int i = 0; i < px.length; i++) { rx[i] = px[i] = hx - dir * acc; ry[i] = py[i] = hy; if (i < len.length) acc += len[i]; } resetTents(); }
  void resetTents() { for (Tent t : tents) { double[] a = anchor(t.at); for (int i = 0; i < t.n; i++) { t.x[i] = a[0] - facing * i * t.seg; t.y[i] = a[1]; t.ox[i] = t.x[i]; t.oy[i] = t.y[i]; } } }
  double[] anchor(int at) { return new double[] { px[at], py[at] }; }

  /** move the head toward (tx, ty) at the given speed (px/s); the body follows */
  public void swim(double dt, double tx, double ty, double spd) {
    double dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy); double want = Math.atan2(dy, dx); if (d < 1) want = heading;
    double da = Math.atan2(Math.sin(want - heading), Math.cos(want - heading)); double turn = Math.max(-turnRate * dt, Math.min(turnRate * dt, da)); heading += turn; facing = Math.cos(heading) >= 0 ? 1 : -1;
    speed += (spd - speed) * Math.min(1, dt * 3); x += Math.cos(heading) * speed * dt; y += Math.sin(heading) * speed * dt;
    step(dt);
  }
  /** a land animal walks along the ground toward x */
  public void walk(double dt, double tx, double spd) { double d = tx - x; double dir = Math.abs(d) < 2 ? 0 : Math.signum(d); if (dir != 0) { facing = dir; heading = dir > 0 ? 0 : Math.PI; } speed += ((dir == 0 ? 0 : spd) - speed) * Math.min(1, dt * 4); x += facing * speed * dt; if (!Double.isNaN(groundY)) y = groundY - (legs.isEmpty() ? bodyLen * 0.2 : bodyHeight()); step(dt); }
  double bodyHeight() { double h = 0; for (Leg l : legs) h = Math.max(h, (l.thigh + l.shin) * 0.88); return h; }

  void step(double dt) {
    double rate = freq * (0.35 + 0.65 * Math.min(2.5, speed / Math.max(10, bodyLen * 0.6)));
    if (kind == SQUID) { // jet: a burst, a glide
      phase += dt * freq * 2 * Math.PI; jet = Math.max(0, Math.sin(phase)); speed *= 0.5 + 0.5 * (0.35 + jet);
    } else phase += dt * rate * 2 * Math.PI;
    // 1. the spine follows the head (each point is dragged to stay one segment behind the one in front)
    rx[0] = x; ry[0] = y;                                   // the rest spine (no wave) is what follows the head; the wave is laid on top of it each frame
    for (int i = 1; i < rx.length; i++) { double dx = rx[i] - rx[i - 1], dy = ry[i] - ry[i - 1], d = Math.hypot(dx, dy); if (d < 1e-6) { dx = -facing; dy = 0; d = 1; } rx[i] = rx[i - 1] + dx / d * len[i - 1]; ry[i] = ry[i - 1] + dy / d * len[i - 1]; }
    px[0] = x; py[0] = y; for (int i = 1; i < px.length; i++) { px[i] = rx[i]; py[i] = ry[i]; }
    // 2. the swimming wave, perpendicular to the local direction, growing toward the tail
    double[] ox = new double[px.length], oy = new double[px.length]; double sp = Math.min(1, 0.25 + speed / Math.max(10, bodyLen));
    for (int i = 1; i < px.length; i++) { double s = i / (double) (px.length - 1); double dx = rx[i - 1] - rx[i], dy = ry[i - 1] - ry[i], d = Math.hypot(dx, dy); if (d < 1e-6) continue; double nx = -dy / d, ny = dx / d;
      double env = kind == SERPENT ? 0.3 + 0.7 * s : 0.08 + 0.92 * s * s; double w = Math.sin(phase - 2 * Math.PI * waveLen * s) * amp * bodyLen * env * sp * (arch ? 0 : 1);
      if (arch) { double a = Math.max(0, Math.sin(phase - 2 * Math.PI * waveLen * s)); w = -a * 0.16 * bodyLen * sp * Math.sin(Math.PI * s); nx = 0; ny = 1; }
      ox[i] = nx * w; oy[i] = ny * w; }
    for (int i = 1; i < px.length; i++) { px[i] += ox[i]; py[i] += oy[i]; }
    // 3. fins
    for (Fin f : fins) { double[] r = { px[f.at], py[f.at] }; int j = Math.min(px.length - 1, f.at + 1), k = Math.max(0, f.at - 1); double ang = Math.atan2(py[k] - py[j], px[k] - px[j]);   // body direction at the root, head first
      f.root[0] = r[0]; f.root[1] = r[1];
      if (f.tail) { double bend = Math.atan2(py[px.length - 2] - py[px.length - 1], px[px.length - 2] - px[px.length - 1]); f.ang = bend + Math.PI; f.sq = kind == FISH || kind == SEAL ? Math.abs(Math.cos(phase - 2 * Math.PI * waveLen)) * 0.7 + 0.3 : 1; }
      else { f.ang = ang + Math.PI + facing * (f.baseAng + f.swing * Math.sin(phase * 0.7 + f.phaseOff * Math.PI)); f.sq = 1; }
      f.tip[0] = r[0] + Math.cos(f.ang) * f.length; f.tip[1] = r[1] + Math.sin(f.ang) * f.length; }
    // 4. tentacles
    for (Tent t : tents) tentacle(t, dt);
    // 5. legs
    for (Leg l : legs) leg(l, dt);
  }
  void tentacle(Tent t, double dt) {
    double[] a = anchor(t.at); t.x[0] = a[0]; t.y[0] = a[1]; double back = Math.atan2(py[Math.max(0, t.at - 1)] - py[Math.min(px.length - 1, t.at + 1)], px[Math.max(0, t.at - 1)] - px[Math.min(px.length - 1, t.at + 1)]) + Math.PI;
    double drive = kind == SQUID ? 0.15 + 0.85 * (1 - jet) : 1;
    for (int i = 1; i < t.n; i++) { double vx = (t.x[i] - t.ox[i]) * 0.94, vy = (t.y[i] - t.oy[i]) * 0.94; t.ox[i] = t.x[i]; t.oy[i] = t.y[i];
      double want = back + t.curl * (1 + i * 0.25) + Math.sin(phase * 0.8 + i * 0.7 + t.curl * 9) * 0.25 * drive;               // the arm streams behind with a lazy wave
      double tx = t.x[i - 1] + Math.cos(want) * t.seg, ty = t.y[i - 1] + Math.sin(want) * t.seg;
      t.x[i] += vx + (tx - t.x[i]) * 0.35 * Math.min(1, dt * 60); t.y[i] += vy + (ty - t.y[i]) * 0.35 * Math.min(1, dt * 60) + t.droop * 14 * dt; }
    for (int pass = 0; pass < 3; pass++) for (int i = 1; i < t.n; i++) { double dx = t.x[i] - t.x[i - 1], dy = t.y[i] - t.y[i - 1], d = Math.hypot(dx, dy); if (d < 1e-6) continue; t.x[i] = t.x[i - 1] + dx / d * t.seg; t.y[i] = t.y[i - 1] + dy / d * t.seg; }
  }
  /** two-bone IK: the knee lies on the side given by bend (+1 / -1) */
  static void ik(double hx, double hy, double fx, double fy, double a, double b, double bend, double[] knee) {
    double dx = fx - hx, dy = fy - hy, d = Math.hypot(dx, dy), maxd = a + b - 0.01; if (d > maxd) { dx *= maxd / d; dy *= maxd / d; d = maxd; } if (d < Math.abs(a - b) + 0.01) d = Math.abs(a - b) + 0.01;
    double c = (a * a + d * d - b * b) / (2 * a * d); c = Math.max(-1, Math.min(1, c)); double ang = Math.acos(c), base = Math.atan2(dy, dx) + bend * ang; knee[0] = hx + Math.cos(base) * a; knee[1] = hy + Math.sin(base) * a; }
  void leg(Leg l, double dt) {
    l.hx = px[l.at]; l.hy = py[l.at] + bodyHeightHip(l); double cyc = (phase / (2 * Math.PI) + l.gaitOff) % 1.0; if (cyc < 0) cyc += 1; double gy = Double.isNaN(groundY) ? l.hy + (l.thigh + l.shin) * 0.9 : groundY;
    double reach = speed < 3 ? 0 : l.stride; double fx, fy;
    if (cyc < l.duty) { double u = cyc / l.duty; fx = l.hx + facing * reach * (0.5 - u); fy = gy; l.planted = true; }                       // stance: the foot stays on the ground and slides back under the body
    else { double u = (cyc - l.duty) / (1 - l.duty); fx = l.hx + facing * reach * (-0.5 + u); fy = gy - Math.sin(Math.PI * u) * l.lift * (reach > 0 ? 1 : 0); l.planted = false; }   // swing: lift and carry forward
    l.fx = fx; l.fy = fy; double[] k = new double[2]; ik(l.hx, l.hy, fx, fy, l.thigh, l.shin, (l.kneeBack ? -1 : 1) * -facing, k); l.kx = k[0]; l.ky = k[1];
  }
  double bodyHeightHip(Leg l) { return l.hipDy; }
}
