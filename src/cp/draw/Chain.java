package cp.draw;

import cp.Weapon;
import java.util.WeakHashMap;

/** The chain of a flail: a short verlet rope hung from the end of the handle, with a heavy spiked ball on its last link. The handle is the weapon's picture (it follows the animation);
 *  the chain and the ball follow it with real inertia, so a swing whips the ball round behind the hand and a stop makes it lash on. State per wielder (the Look is made again every frame).
 *  Units: painter pixels; one metre of weapon = mpx pixels. */
public final class Chain {
  private Chain() {}
  public static final class State {
    public double[] x, y, px, py; public double lastNano; public boolean init; public double bvx, bvy;         // bvx, bvy: the ball's velocity in metres per second (for the game to judge a blow by)
    public double bx() { return x[x.length - 1]; } public double by() { return y[y.length - 1]; }
  }
  static final double G = 9.8, DAMP = 0.992, BALL_MASS = 5;                       // the ball weighs five links

  /** straight out along (dx, dy) from the anchor: the rest pose, also used when the wielder jumps (new scene, teleport) */
  public static void reset(State s, int n, double ax, double ay, double dx, double dy, double seg) {
    s.x = new double[n + 1]; s.y = new double[n + 1]; s.px = new double[n + 1]; s.py = new double[n + 1]; double l = Math.hypot(dx, dy); if (l < 1e-9) { dx = 0; dy = 1; l = 1; } dx /= l; dy /= l;
    for (int i = 0; i <= n; i++) { s.x[i] = s.px[i] = ax + dx * seg * i; s.y[i] = s.py[i] = ay + dy * seg * i; } s.init = true; s.bvx = s.bvy = 0;
  }
  /** one physics step of dt seconds with the anchor (the handle's end) at (ax, ay) */
  public static void step(State s, double ax, double ay, double dx, double dy, double mpx, double chainLen, double dt) {
    int n = Math.max(4, (int) Math.round(chainLen / 0.055)); double seg = chainLen * mpx / n;
    if (!s.init || s.x.length != n + 1 || Math.hypot(ax - s.x[0], ay - s.y[0]) > mpx * 1.5) reset(s, n, ax, ay, dx, dy, seg);       // a jump of more than a metre and a half is not a swing
    int sub = Math.max(1, (int) Math.ceil(dt / (1.0 / 150))); double h = dt / sub, g = G * mpx;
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
          double wi = i == 0 ? 0 : 1, wj = i + 1 == n ? 1.0 / BALL_MASS : 1, sw = wi + wj;
          s.x[i] += ex * diff * wi / sw; s.y[i] += ey * diff * wi / sw; s.x[i + 1] -= ex * diff * wj / sw; s.y[i + 1] -= ey * diff * wj / sw;
        }
    }
    s.bvx = (s.x[n] - bx0) / dt / mpx; s.bvy = (s.y[n] - by0) / dt / mpx;
  }
  /** draws the chain and ball of the state (links, then the spiked ball) */
  public static void paint(Painter dr, State s, double mpx, double ballR, double r, double g, double b, double al) {
    int n = s.x.length - 1; double lw = Math.max(1.1, 0.014 * mpx);
    for (int i = 0; i < n; i++) {
      double ex = s.x[i + 1] - s.x[i], ey = s.y[i + 1] - s.y[i], d = Math.hypot(ex, ey); if (d < 1e-6) continue; double nx = -ey / d * lw, ny = ex / d * lw, sh = i % 2 == 0 ? 1.0 : 0.72;
      if (i == n - 1) { ex *= 0.8; ey *= 0.8; }
      dr.fill(new double[][] { { s.x[i] + nx, s.y[i] + ny }, { s.x[i] + ex + nx, s.y[i] + ey + ny }, { s.x[i] + ex - nx, s.y[i] + ey - ny }, { s.x[i] - nx, s.y[i] - ny } }, 150 * sh * r / 255, 148 * sh * g / 255, 145 * sh * b / 255, al);
    }
    double cx = s.x[n], cy = s.y[n], rb = ballR * mpx, ang = Math.atan2(s.y[n] - s.y[n - 1], s.x[n] - s.x[n - 1]);
    int sp = 10;
    for (int k = 0; k < sp; k++) {
      double a = ang + 2 * Math.PI * k / sp, w = 0.2;
      dr.fill(new double[][] { { cx + Math.cos(a - w) * rb * .9, cy + Math.sin(a - w) * rb * .9 }, { cx + Math.cos(a) * rb * 1.6, cy + Math.sin(a) * rb * 1.6 }, { cx + Math.cos(a + w) * rb * .9, cy + Math.sin(a + w) * rb * .9 } }, 70 * r / 255, 70 * g / 255, 72 * b / 255, al);
    }
    double[][] c = new double[14][]; for (int k = 0; k < 14; k++) c[k] = new double[] { cx + Math.cos(2 * Math.PI * k / 14) * rb, cy + Math.sin(2 * Math.PI * k / 14) * rb };
    dr.fill(c, 58 * r / 255, 58 * g / 255, 60 * b / 255, al);
    double[][] hi = new double[10][]; for (int k = 0; k < 10; k++) hi[k] = new double[] { cx - rb * .25 + Math.cos(2 * Math.PI * k / 10) * rb * .38, cy - rb * .3 + Math.sin(2 * Math.PI * k / 10) * rb * .38 };
    dr.fill(hi, 120 * r / 255, 118 * g / 255, 116 * b / 255, al * .8);
  }
  /** the game's entry point: called from the weapon picture with its matrix M (atlas pixels to painter pixels); the chain hangs from the bottom of the picture */
  static void draw(Painter dr, double[] M, Weapon w, CrewRig.Look lk) {
    double[] A = CrewRig.ap(M, w.x + w.cx, w.y + w.h), B = CrewRig.ap(M, w.x + w.cx, w.y + w.h + 10);
    double mpx = Weapon.ATLAS_PXM * Math.hypot(M[0], M[1]); long now = System.nanoTime();
    State s = state(lk.chainKey, w.id); double dt = s.lastNano == 0 ? 1.0 / 60 : Math.min(0.05, (now - s.lastNano) * 1e-9); s.lastNano = now; if (dt < 1e-4) dt = 1e-4;
    step(s, A[0], A[1], B[0] - A[0], B[1] - A[1], mpx, w.chainLen, dt);
    paint(dr, s, mpx, w.ballR, lk.tr, lk.tg, lk.tb, lk.alpha);
  }
  static State state(Object key, String id) {
    if (key == null) return new State();                                  // no wielder given: a throwaway chain that hangs straight
    synchronized (STH) { return STH.computeIfAbsent(key, k -> new java.util.HashMap<String, State>()).computeIfAbsent(id, k -> new State()); }
  }
  static final WeakHashMap<Object, java.util.HashMap<String, State>> STH = new WeakHashMap<>();
}
