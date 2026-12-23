package cp.draw;

import cp.Weapon;
import java.util.WeakHashMap;

/** The chain of a flail: a short verlet rope hung from the end of the handle, with a heavy spiked ball on its last link. The handle is the weapon's picture (it follows the animation);
 *  the chain and the ball follow it with real inertia, so a swing whips the ball round behind the hand and a stop makes it lash on. State per wielder (the Look is made again every frame).
 *  Units: painter pixels; one metre of weapon = mpx pixels. */
public final class Chain {
  private Chain() {}
  public static final class State {
    public double[] x, y, px, py; public double lastNano, acc; public boolean init; public double bvx, bvy; /** the ball in the wielder's character space (x forward, y down, px) with its velocity (px/s), radius (px), speed (m/s), and what it weighs (links), updated when drawn */ public double cx, cy, cvx, cvy, rad, spd, mass; public boolean live; public int idx;         // bvx, bvy: the ball's velocity in metres per second (for the game to judge a blow by)
    public double bx() { return x[x.length - 1]; } public double by() { return y[y.length - 1]; }
  }
  static final double G = 9.8, DAMP = 0.992, BALL_MASS = 5;                       // the ball weighs five links

  /** straight out along (dx, dy) from the anchor: the rest pose, also used when the wielder jumps (new scene, teleport) */
  public static void reset(State s, int n, double ax, double ay, double dx, double dy, double seg) {
    s.x = new double[n + 1]; s.y = new double[n + 1]; s.px = new double[n + 1]; s.py = new double[n + 1]; double l = Math.hypot(dx, dy); if (l < 1e-9) { dx = 0; dy = 1; l = 1; } dx /= l; dy /= l;
    for (int i = 0; i <= n; i++) { s.x[i] = s.px[i] = ax + dx * seg * i; s.y[i] = s.py[i] = ay + dy * seg * i; } s.init = true; s.bvx = s.bvy = 0;
  }
  /** one physics step of dt seconds with the anchor (the handle's end) at (ax, ay) */
  public static void step(State s, double ax, double ay, double dx, double dy, double mpx, double chainLen, double dt) { step(s, ax, ay, dx, dy, mpx, chainLen, dt, BALL_MASS); }
  public static void step(State s, double ax, double ay, double dx, double dy, double mpx, double chainLen, double dt, double ballMass) { step(s, ax, ay, dx, dy, mpx, chainLen, dt, ballMass, 0.055); }
  public static void step(State s, double ax, double ay, double dx, double dy, double mpx, double chainLen, double dt, double ballMass, double pitch) {
    int n = Math.max(3, (int) Math.round(chainLen / pitch)); double seg = chainLen * mpx / n;
    if (!s.init || s.x.length != n + 1 || Math.hypot(ax - s.x[0], ay - s.y[0]) > mpx * 1.5) reset(s, n, ax, ay, dx, dy, seg);       // a jump of more than a metre and a half is not a swing
    final double H = 1.0 / 240; s.acc += dt; int sub = Math.min(16, (int) (s.acc / H)); if (sub == 0) return; s.acc = Math.min(s.acc - sub * H, H); dt = sub * H;        // a fixed physics step, whatever the frame time: the same swing gives the same chain, and a stutter in the frame rate does not make the ball jerk
    double h = H, g = G * mpx;
    double bx0 = s.x[n], by0 = s.y[n];
    double a0x = s.x[0], a0y = s.y[0];
    for (int k = 0; k < sub; k++) {
      double t = (k + 1.0) / sub;
      for (int i = 1; i <= n; i++) {
        double vx = (s.x[i] - s.px[i]) * DAMP, vy = (s.y[i] - s.py[i]) * DAMP; s.px[i] = s.x[i]; s.py[i] = s.y[i];
        s.x[i] += vx; s.y[i] += vy + g * h * h;
      }
      s.px[0] = s.x[0]; s.py[0] = s.y[0]; s.x[0] = a0x + (ax - a0x) * t; s.y[0] = a0y + (ay - a0y) * t;      // the anchor glides to where the hand put it
      for (int it = 0; it < 24; it++)
        for (int i = 0; i < n; i++) {
          double ex = s.x[i + 1] - s.x[i], ey = s.y[i + 1] - s.y[i], d = Math.hypot(ex, ey); if (d < 1e-9) continue; double diff = (d - seg) / d;
          double wi = i == 0 ? 0 : 1, wj = i + 1 == n ? 1.0 / ballMass : 1, sw = wi + wj;
          s.x[i] += ex * diff * wi / sw; s.y[i] += ey * diff * wi / sw; s.x[i + 1] -= ex * diff * wj / sw; s.y[i + 1] -= ey * diff * wj / sw;
        }
    }
    s.bvx = (s.x[n] - bx0) / dt / mpx; s.bvy = (s.y[n] - by0) / dt / mpx;
  }
  /** surface of the cast iron ball, fixed on the ball and turning with it: {u, v (-1..1 across the ball), size (of the radius), kind, random}; kind 0 pit, 1 glint, 2 rust patch, 3 scratch */
  static final double[][] TEX = new double[150][];
  static { java.util.Random q = new java.util.Random(77); for (int i = 0; i < TEX.length; i++) { double a = q.nextDouble() * 2 * Math.PI, d = Math.sqrt(q.nextDouble()) * .93; int kind = i < 70 ? 0 : i < 105 ? 1 : i < 113 ? 2 : 3;
    TEX[i] = new double[] { Math.cos(a) * d, Math.sin(a) * d, kind == 2 ? .16 + q.nextDouble() * .12 : kind == 3 ? .16 + q.nextDouble() * .14 : .025 + q.nextDouble() * .045, kind, q.nextDouble() }; } }
  static final double LX = -0.62, LY = -0.78;                                              // light from the upper left, in the picture's plane
  static double lit(double nx, double ny) { double l = Math.hypot(nx, ny); if (l < 1e-9) return .5; return Math.max(0, Math.min(1, .5 + .5 * (nx * LX + ny * LY) / l)); }
  /** one tint-multiplied, shaded grey: v = brightness 0..255 of untinted steel */
  static double texScale = 0.1;                                                              // painter pixels per texture pixel, set from the weapon's size in paint()
  static void shaded(Painter dr, double[][] P, double v, double r, double g, double b, double al) {
    if (Art.has("metal:steel")) { double t = Math.min(255, v * 1.75); dr.tex(P, "metal:steel", t * r / 255, t * g / 255, t * b / 255, al, new double[] { texScale, 0, 0, texScale, 0, 0 }); }     // real steel, lit by the tint
    else dr.fill(P, v * r / 255, v * g / 255, v * b / 255, al); }
  /** a disc of real wrought iron that turns with the ball */
  static void ironDisc(Painter dr, double cx, double cy, double rb, double ang, double r, double g, double b, double al) {
    double[][] c = new double[24][]; for (int k = 0; k < 24; k++) c[k] = new double[] { cx + Math.cos(2 * Math.PI * k / 24) * rb, cy + Math.sin(2 * Math.PI * k / 24) * rb };
    if (!Art.has("metal:wrought")) { dr.fill(c, 70 * r / 255, 70 * g / 255, 74 * b / 255, al); return; }
    for (int pass = 0; pass < 2; pass++) {                                                                                  // wrought iron, and a second coarser layer of cast iron turned another way over it, so the surface is not one repeated patch
      double ts = rb * (pass == 0 ? 1.5 : 2.6) / 256, an = ang + pass * 1.1, ca = Math.cos(an) * ts, sa = Math.sin(an) * ts; String key = pass == 0 ? "metal:wrought" : "metal:iron";
      dr.tex(c, key, 255 * r / 255 * (pass == 0 ? 1.0 : 1.0), 255 * g / 255, 255 * b / 255, al * (pass == 0 ? 1 : .55), new double[] { ca, sa, -sa, ca, cx - (ca * 128 - sa * 128), cy - (sa * 128 + ca * 128) }); }
  }
  /** a flat link seen face-on: a long ring built from lit quads (inner and outer ellipse), so it has a real hole and a bright side toward the light */
  static void ring(Painter dr, double cx, double cy, double ux, double uy, double hl, double hw, double tube, double r, double g, double b, double al, double base) {
    int N = 14; double vx = -uy, vy = ux; double[][] o = new double[N + 1][], in = new double[N + 1][];
    for (int k = 0; k <= N; k++) { double a = 2 * Math.PI * k / N, ca = Math.cos(a), sa = Math.sin(a);
      o[k] = new double[] { cx + ux * ca * hl + vx * sa * hw, cy + uy * ca * hl + vy * sa * hw }; in[k] = new double[] { cx + ux * ca * (hl - tube) + vx * sa * (hw - tube), cy + uy * ca * (hl - tube) + vy * sa * (hw - tube) }; }
    for (int k = 0; k < N; k++) { double a = 2 * Math.PI * (k + .5) / N, nx = ux * Math.cos(a) * hw + vx * Math.sin(a) * hl, ny = uy * Math.cos(a) * hw + vy * Math.sin(a) * hl, L = lit(nx, ny);
      shaded(dr, new double[][] { o[k], o[k + 1], in[k + 1], in[k] }, base * (.38 + .95 * L) + (L > .88 ? 55 * (L - .88) / .12 : 0), r, g, b, al); }
  }
  /** the dark gap and contact shadow a link throws on the neighbours it hangs through: a slightly larger dark shape under it, which gives the chain weight */
  static void ringShadow(Painter dr, double cx, double cy, double ux, double uy, double hl, double hw, double r, double g, double b, double al) {
    double vx = -uy, vy = ux; double[][] o = new double[14][]; for (int k = 0; k < 14; k++) { double a = 2 * Math.PI * k / 14; o[k] = new double[] { cx + ux * Math.cos(a) * (hl + hw * .22) + vx * Math.sin(a) * hw * 1.22 + .5 * hw * .25, cy + uy * Math.cos(a) * (hl + hw * .22) + vy * Math.sin(a) * hw * 1.22 + .5 * hw * .25 }; }
    dr.fill(o, 8 * r / 255, 8 * g / 255, 10 * b / 255, al * .55);
  }
  /** a link seen edge-on: a thin round bar, dark on the shadow side and bright on the lit side */
  static void bar(Painter dr, double cx, double cy, double ux, double uy, double hl, double hw, double r, double g, double b, double al, double base) {
    double vx = -uy, vy = ux; double[] w = { -1, -.34, .34, 1 }; double[] sh = { .42, .8, 1.0, .55 };
    for (int k = 0; k < 3; k++) { double a0 = w[k] * hw, a1 = w[k + 1] * hw, m = (a0 + a1) / 2; double L = lit(vx * m, vy * m); double br = base * (.45 + .75 * L) * (k == 1 ? 1.0 : .82);
      shaded(dr, new double[][] { { cx - ux * hl + vx * a0, cy - uy * hl + vy * a0 }, { cx + ux * hl + vx * a0, cy + uy * hl + vy * a0 }, { cx + ux * hl + vx * a1, cy + uy * hl + vy * a1 }, { cx - ux * hl + vx * a1, cy - uy * hl + vy * a1 } }, br, r, g, b, al); }
  }
  /** the spiked ball, lit from the upper left: a sphere of stacked discs moving toward the light, cone spikes with a bright and a dark flank, spikes facing us as little domes, a hot highlight */
  static void ball(Painter dr, double cx, double cy, double rb, double ang, double r, double g, double b, double al, boolean spikes) {
    int sp = 10;
    if (spikes) for (int k = 0; k < sp; k++) {
      double a = ang + 2 * Math.PI * k / sp, w = 0.21, ca = Math.cos(a), sa = Math.sin(a), tx = cx + ca * rb * 1.62, ty = cy + sa * rb * 1.62;
      double[] p1 = { cx + Math.cos(a - w) * rb * .92, cy + Math.sin(a - w) * rb * .92 }, p2 = { cx + Math.cos(a + w) * rb * .92, cy + Math.sin(a + w) * rb * .92 }, pm = { cx + ca * rb * .85, cy + sa * rb * .85 };
      double l1 = lit(-sa - ca * .35, ca - sa * .35), l2 = lit(sa - ca * .35, -ca - sa * .35);                          // the two flanks face slightly different ways
      shaded(dr, new double[][] { p1, { tx, ty }, pm }, 55 + 125 * l1, r, g, b, al); shaded(dr, new double[][] { pm, { tx, ty }, p2 }, 55 + 125 * l2, r, g, b, al);
    }
    int disc = 9; double[][] c;
    if (spikes) for (int k = 0; k < sp; k++) { double a = ang + 2 * Math.PI * k / sp, ca = Math.cos(a), sa = Math.sin(a), w = .17;       // a collar where each spike is forged into the ball
      shaded(dr, new double[][] { { cx + Math.cos(a - w) * rb * .98, cy + Math.sin(a - w) * rb * .98 }, { cx + Math.cos(a - w * .8) * rb * 1.12, cy + Math.sin(a - w * .8) * rb * 1.12 }, { cx + Math.cos(a + w * .8) * rb * 1.12, cy + Math.sin(a + w * .8) * rb * 1.12 }, { cx + Math.cos(a + w) * rb * .98, cy + Math.sin(a + w) * rb * .98 } }, 34 + 70 * lit(sa * .5 - ca, -ca * .5 - sa), r, g, b, al); }
    c = new double[16][]; for (int k = 0; k < 16; k++) c[k] = new double[] { cx + Math.cos(2 * Math.PI * k / 16) * rb * 1.04, cy + Math.sin(2 * Math.PI * k / 16) * rb * 1.04 }; dr.fill(c, 10 * r / 255, 10 * g / 255, 12 * b / 255, al);       // dark rim line
    ironDisc(dr, cx, cy, rb, ang, r * 1.0, g * 1.0, b * 1.0, al);
    c = new double[16][]; for (int k = 0; k < 16; k++) c[k] = new double[] { cx + Math.cos(2 * Math.PI * k / 16) * rb, cy + Math.sin(2 * Math.PI * k / 16) * rb }; dr.fill(c, 0, 0, 0, al * .38);        // shade the whole ball, then bring the light back toward the upper left
    for (int d = 0; d < disc; d++) { double f = 1.0 - d / (double) disc * .92, rr = rb * f * .98, sh = (1 - f) * .5 * rb, mx = cx + LX * sh, my = cy + LY * sh;
      c = new double[16][]; for (int k = 0; k < 16; k++) c[k] = new double[] { mx + Math.cos(2 * Math.PI * k / 16) * rr, my + Math.sin(2 * Math.PI * k / 16) * rr }; dr.fill(c, 235, 235, 240, al * .07); }
    {                                                                                                                       // cast-iron skin: pits with a bright lip, glints, rust, scratches and a forging seam, all turning with the ball
      for (int k = 0; k < 2; k++) {                                                                                          // the seam where the two halves of the mould met, and a faint ridge beside it
        double sa2 = ang + Math.PI / 2 + k * .0, ex = Math.cos(sa2), ey = Math.sin(sa2); double[][] seam = new double[2 * 13][];
        for (int i = 0; i <= 12; i++) { double th = -Math.PI / 2 + Math.PI * i / 12, px_ = Math.sin(th) * .985, bow = Math.cos(th) * .22; seam[i] = new double[] { cx + (ex * Math.cos(th) * .985 + -ey * bow * .55) * rb, cy + (ey * Math.cos(th) * .985 + ex * bow * .55) * rb }; seam[25 - i] = new double[] { seam[i][0] + .018 * rb, seam[i][1] + .018 * rb }; }
        shaded(dr, seam, 22, r, g, b, al * .8);
      }
    }
    if (spikes) for (int k = 0; k < 5; k++) {                                                                               // spikes pointing at us, drawn as little domes with their own highlight
      double a = ang + 2 * Math.PI * (k + .37) / 5 + .6, rad = rb * (k % 2 == 0 ? .5 : .66), sx = cx + Math.cos(a) * rad, sy = cy + Math.sin(a) * rad * .8, q = rb * .2;
      c = new double[10][]; for (int m = 0; m < 10; m++) c[m] = new double[] { sx + Math.cos(2 * Math.PI * m / 10) * q, sy + Math.sin(2 * Math.PI * m / 10) * q }; shaded(dr, c, 46, r, g, b, al);
      c = new double[10][]; for (int m = 0; m < 10; m++) c[m] = new double[] { sx + LX * q * .3 + Math.cos(2 * Math.PI * m / 10) * q * .8, sy + LY * q * .3 + Math.sin(2 * Math.PI * m / 10) * q * .8 }; shaded(dr, c, 100, r, g, b, al);
      c = new double[10][]; for (int m = 0; m < 10; m++) c[m] = new double[] { sx + LX * q * .42 + Math.cos(2 * Math.PI * m / 10) * q * .55, sy + LY * q * .42 + Math.sin(2 * Math.PI * m / 10) * q * .55 }; shaded(dr, c, 150, r, g, b, al);
      c = new double[10][]; for (int m = 0; m < 10; m++) c[m] = new double[] { sx + LX * q * .55 + Math.cos(2 * Math.PI * m / 10) * q * .3, sy + LY * q * .55 + Math.sin(2 * Math.PI * m / 10) * q * .3 }; shaded(dr, c, 215, r, g, b, al);
    }
    c = new double[10][]; for (int k = 0; k < 10; k++) c[k] = new double[] { cx + LX * rb * .46 + Math.cos(2 * Math.PI * k / 10) * rb * .16, cy + LY * rb * .46 + Math.sin(2 * Math.PI * k / 10) * rb * .12 }; shaded(dr, c, 238, r, g, b, al * .9);   // specular
  }
  /** draws the chain and ball of the state: links (alternately flat and edge-on, each lit), then the spiked ball; a fast ball leaves a motion-blur trail */
  public static void paint(Painter dr, State s, double mpx, double ballR, double r, double g, double b, double al) { paint(dr, s, mpx, ballR, r, g, b, al, null, 1, null); }
  /** one photographed link, centred on (cx, cy), long axis along (ux, uy), len long; wscale narrows it (a link turned edge-on to us) */
  static void photoLink(Painter dr, Weapon lw, double cx, double cy, double ux, double uy, double len, double wscale, double fu0, double fu1, double fv0, double fv1, double r, double g, double b, double al) {
    double k = len / lw.h, kw = k * wscale, th = Math.atan2(uy, ux) - Math.PI / 2, ca = Math.cos(th), sa = Math.sin(th), u0 = lw.x + lw.w / 2, v0 = lw.y + lw.h / 2;
    double[] M = { ca * kw, sa * kw, -sa * k, ca * k, 0, 0 }; M[4] = cx - (M[0] * u0 + M[2] * v0); M[5] = cy - (M[1] * u0 + M[3] * v0);
    double xa = lw.x + lw.w * fu0, xb = lw.x + lw.w * fu1, ya = lw.y + lw.h * fv0, yb = lw.y + lw.h * fv1; double[][] c = { { xa, ya }, { xb, ya }, { xb, yb }, { xa, yb } }, P = new double[4][];
    for (int i = 0; i < 4; i++) P[i] = new double[] { M[0] * c[i][0] + M[2] * c[i][1] + M[4], M[1] * c[i][0] + M[3] * c[i][1] + M[5] };
    dr.tex(P, Weapon.ATLAS, r, g, b, al, M);
  }
  /** the ball as a photographed spiked head (an atlas picture whose stem points at the chain), turning with the chain's last link; centre = its widest row */
  static void photoBall(Painter dr, Weapon bw, double K, double cx, double cy, double mpx, double ang, double r, double g, double b, double al) {
    double k = mpx / bw.pxm * K, th = ang + (bw.ballUp ? Math.PI / 2 : -Math.PI / 2), ca = Math.cos(th) * k, sa = Math.sin(th) * k, u0 = bw.x + bw.cx, v0 = bw.y + bw.gripA * bw.h;
    double[] M = { ca, sa, -sa, ca, cx - (ca * u0 - sa * v0), cy - (sa * u0 + ca * v0) }; double[][] c = { { bw.x, bw.y }, { bw.x + bw.w, bw.y }, { bw.x + bw.w, bw.y + bw.h }, { bw.x, bw.y + bw.h } }, P = new double[4][];
    for (int i = 0; i < 4; i++) P[i] = new double[] { M[0] * c[i][0] + M[2] * c[i][1] + M[4], M[1] * c[i][0] + M[3] * c[i][1] + M[5] };
    dr.tex(P, Weapon.ATLAS, r, g, b, al, M);
  }
  /** link drawing: sub windows per segment, each len = pitch/sub * lenK long (sub 1 and lenK ~1.1: a window that is one whole period of a photographed chain; 2 and 1.75: single links passing through each other) */
  public static int linkSub = 2; public static double linkLenK = 1.75;
  public static void paint(Painter dr, State s, double mpx, double ballR, double r, double g, double b, double al, Weapon bw, double K_, Weapon linkW) {
    texScale = Math.max(0.05, mpx * 0.0009); int n = s.x.length - 1; double lw = Math.max(1.1, (bw != null ? 0.0125 : 0.014) * mpx);
    if (linkW != null) {                                                                                                       // photographed links: those turned edge-on first, then the face-on ones over them, so each edge-on link passes through the hole of its neighbours
      int sub = linkSub, m = n * sub; double[] cxs = new double[m], cys = new double[m], uxs = new double[m], uys = new double[m], lens = new double[m];
      for (int q = 0; q < m; q++) { int i = q / sub; double f = ((q % sub) + .5) / sub, ex = s.x[i + 1] - s.x[i], ey = s.y[i + 1] - s.y[i], dd = Math.hypot(ex, ey); cxs[q] = s.x[i] + ex * f; cys[q] = s.y[i] + ey * f; uxs[q] = dd < 1e-6 ? 0 : ex / dd; uys[q] = dd < 1e-6 ? 1 : ey / dd; lens[q] = dd / sub * linkLenK; }
      for (int q = 0; q < m; q++) photoLink(dr, linkW, cxs[q], cys[q], uxs[q], uys[q], lens[q], linkSub == 1 ? 1.0 : q % 2 == 0 ? 1.15 : -1.15, 0, 1, 0, 1, r, g, b, al);     // every second link mirrored, each lying over the one before it...
      if (linkSub > 1) for (int q = 0; q < m - 1; q++) photoLink(dr, linkW, cxs[q], cys[q], uxs[q], uys[q], lens[q], q % 2 == 0 ? 1.15 : -1.15, q % 2 == 0 ? .5 : 0, q % 2 == 0 ? 1 : .5, .6, 1, r, g, b, al);   // ...then the lower end of each link, on one side only, is put back on top of the next: it passes through
    } else
    for (int i = 0; i < n; i++) {
      double ex = s.x[i + 1] - s.x[i], ey = s.y[i + 1] - s.y[i], d = Math.hypot(ex, ey); if (d < 1e-6) continue; double ux = ex / d, uy = ey / d, len = d * (i == n - 1 ? .8 : 1.0);
      double mx = s.x[i] + ux * len / 2, my = s.y[i] + uy * len / 2;
      if (i % 2 == 0) { ringShadow(dr, mx, my, ux, uy, len * .66, lw * 1.55, r, g, b, al); ring(dr, mx, my, ux, uy, len * .66, lw * 1.55, lw * .98, r, g, b, al, 150); }
      else { ringShadow(dr, mx, my, ux, uy, len * .58, lw * .95, r, g, b, al); bar(dr, mx, my, ux, uy, len * .58, lw * .95, r, g, b, al, 128); }
    }
    double cx = s.x[n], cy = s.y[n], rb = ballR * mpx, ang = Math.atan2(s.y[n] - s.y[n - 1], s.x[n] - s.x[n - 1]);
    double vx = s.bvx * mpx / 60, vy = s.bvy * mpx / 60, sp = Math.hypot(vx, vy);                                         // where the ball was a sixtieth of a second ago, at most three radii back
    if (sp > 3.2 * rb) { vx *= 3.2 * rb / sp; vy *= 3.2 * rb / sp; sp = 3.2 * rb; }
    if (bw != null) {                                                                                                         // a photographed head
      if (sp > rb * .9) for (int k = 3; k >= 1; k--) { double f = k / 3.0; photoBall(dr, bw, K_, cx - vx * f, cy - vy * f, mpx, ang - f * .25, r, g, b, al * .09 * (1 - f * .7)); }
      photoBall(dr, bw, K_, cx, cy, mpx, ang, r, g, b, al); return; }
    if (sp > rb * .35) { int gh = 6; for (int k = gh; k >= 1; k--) { double f = k / (double) gh; ball(dr, cx - vx * f, cy - vy * f, rb, ang - f * .25, r, g, b, al * .16 * (1 - f * .7), false); } }
    ball(dr, cx, cy, rb, ang, r, g, b, al, true);
  }
  /** the game's entry point: called from the weapon picture with its matrix M (atlas pixels to painter pixels); the chain hangs from the bottom of the picture */
  static void draw(Painter dr, double[] M, Weapon w, CrewRig.Look lk) {
    double mpx = w.pxm * Math.hypot(M[0], M[1]); long now = System.nanoTime();
    java.util.List<Weapon.ChainSpec> specs = w.chains;
    if (specs == null) { specs = new java.util.ArrayList<>(); Weapon.ChainSpec a = new Weapon.ChainSpec(); a.len = w.chainLen; a.mass = w.chainMass; a.ballR = w.ballR; a.ballK = w.ballK; a.ballItem = w.ballItem; a.linkItem = w.linkItem; specs.add(a);
      if (w.chain2) { Weapon.ChainSpec b2 = new Weapon.ChainSpec(); b2.len = a.len; b2.mass = a.mass; b2.ballR = a.ballR; b2.ballK = a.ballK; b2.ballItem = a.ballItem; b2.linkItem = a.linkItem; b2.top = true; specs.add(b2); } }
    int ns = specs.size(); State[] st = new State[ns];
    for (int c = 0; c < ns; c++) { Weapon.ChainSpec sp = specs.get(c); double yy = sp.top ? w.y + 4 : w.y + w.h - 4, dir = sp.top ? -10 : 10, xx = w.x + w.cx + sp.dx * w.pxm;
      double[] A = CrewRig.ap(M, xx, yy), B = CrewRig.ap(M, xx, yy + dir); State s = st[c] = state(lk.chainKey, w.id + (c == 0 ? "" : "#" + (c + 1))); double dt = s.lastNano == 0 ? 1.0 / 60 : Math.min(0.05, (now - s.lastNano) * 1e-9); s.lastNano = now; if (dt < 1e-4) dt = 1e-4;
      step(s, A[0], A[1], B[0] - A[0], B[1] - A[1], mpx, sp.len, dt, sp.mass, sp.pitch); }
    for (int c = 0; c < ns; c++) publish(st[c], curW, mpx, specs.get(c).ballR, specs.get(c).mass, c);
    for (int c = 0; c < ns; c++) { splay(st[c], specs.get(c).fan * mpx); }       // a splay: the chains of one handle lean apart
    for (int a = 0; a < ns; a++) for (int b = a + 1; b < ns; b++) {                                                      // chains from the same end do not pass through each other: their nodes keep apart
      if (specs.get(a).top != specs.get(b).top) continue; State p = st[a], q = st[b]; double minD0 = 0.065 * mpx;
      for (int it = 0; it < 2; it++) for (int i = 1; i < p.x.length; i++) { int j = Math.min(q.x.length - 1, i); double minD = minD0 * Math.min(1.0, (i - 0.5) / 4.0); double ex = q.x[j] - p.x[i], ey = q.y[j] - p.y[i], d = Math.hypot(ex, ey); if (d >= minD) continue;
        if (d < 1e-6) { ex = 1; ey = 0; d = 1; } double push = (minD - d) / d * .5; p.x[i] -= ex * push; p.y[i] -= ey * push; q.x[j] += ex * push; q.y[j] += ey * push; } }
    for (int c = 0; c < ns; c++) { Weapon.ChainSpec sp = specs.get(c); linkSub = sp.sub; linkLenK = sp.lenK; paint(dr, st[c], mpx, sp.ballR, lk.tr, lk.tg, lk.tb, lk.alpha, sp.ballItem == null ? null : Weapon.get(sp.ballItem), sp.ballK, sp.linkItem == null ? null : Weapon.get(sp.linkItem)); linkSub = 2; linkLenK = 1.75; }
  }
  public static void splay(State q, double f) { if (f == 0) return; int nn = q.x.length - 1; for (int i = 1; i <= nn; i++) { double o = f * i / nn; q.x[i] += o; q.px[i] += o; } }
  /** the wielder\'s transform of the figure being drawn (set by the rig), to bring the balls back into character space */
  public static double[] curW;
  /** the balls of a wielder\'s weapon as last drawn (one per chain): for judging a blow */
  public static java.util.List<State> balls(Object key, String id, int n) {
    java.util.ArrayList<State> r = new java.util.ArrayList<>(); if (key == null) return r;
    synchronized (STH) { java.util.HashMap<String, State> m = STH.get(key); if (m == null) return r; for (int i = 0; i < n; i++) { State s = m.get(id + (i == 0 ? "" : "#" + (i + 1))); if (s != null && s.live) r.add(s); } }
    return r;
  }
  static void publish(State s, double[] W, double mpx, double ballR, double mass, int idx) {
    if (W == null || s.x == null) return; double a = W[0], b = W[1], c = W[2], d = W[3], e = W[4], f = W[5], det = a * d - b * c; if (Math.abs(det) < 1e-9) return;
    double X = s.bx() - e, Y = s.by() - f, sF = Math.sqrt(Math.abs(det)); s.cx = (d * X - c * Y) / det; s.cy = (-b * X + a * Y) / det;
    double Vx = s.bvx * mpx, Vy = s.bvy * mpx; s.cvx = (d * Vx - c * Vy) / det; s.cvy = (-b * Vx + a * Vy) / det; s.rad = ballR * mpx / sF; s.spd = Math.hypot(s.bvx, s.bvy); s.mass = mass; s.idx = idx; s.live = true;
  }
  static State state(Object key, String id) {
    if (key == null) return new State();                                  // no wielder given: a throwaway chain that hangs straight
    synchronized (STH) { return STH.computeIfAbsent(key, k -> new java.util.HashMap<String, State>()).computeIfAbsent(id, k -> new State()); }
  }
  static final WeakHashMap<Object, java.util.HashMap<String, State>> STH = new WeakHashMap<>();
}
