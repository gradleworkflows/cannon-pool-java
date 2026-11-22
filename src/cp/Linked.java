package cp;
import java.util.*;
/** The shots that are several bodies joined together (chain, sliding bar, scissor star). Each part is a real Combat.Ball that flies and hits on its own; this object only keeps them joined:
 *  distance limits solved a few times a step (position-based, the correction becomes velocity), and for the chain a hanging rope of links that follows the two halves. */
public final class Linked {
  public static final int CHAIN = 1, SLIDE = 2, SCISSOR = 3;
  public double rh = 5.4, sc = 0.5;                          // rh: radius of a half-ball in world px (everything is sized in half-ball radii, so a bigger gun throws a bigger chain); sc: world px per picture px
  static final double DOME_PX = 10.5;                          // radius of the dome in the part picture
  public int kind; public boolean spiked; public Combat.Ball[] n; public double[][] con; public double len;
  public double[] cx, cy, cpx, cpy; public int cn;
  static final double OPEN = Math.toRadians(100);
  // sizes from museum pieces and treatises, in half-ball diameters d: chain shot ~6 d between the balls (Malta Maritime Museum chain shot: 83 cm overall; 4-in balls), bar shot ~7 d long, expanding bar ~9 d ("almost three feet" for 4-in heads), spans up to ~6 ft for big guns
  static final double CHAIN_D = 4.5, BAR_D = 7.0, SLIDE_D = 5.5, ARM_D = 1.8;       // the scissor star is small: each end ball is nearly the size of a chain shot's ball

  /** throw a linked shot from the template ball (already placed at the muzzle with the shot's velocity) */
  public static void launch(List<Combat.Ball> out, Combat.Ball t, Data.Ammo am) {
    Linked k = new Linked(); k.kind = am.rig; double Rh = Math.max(2.5, 0.6 * t.r), d2 = 2 * Rh, ARM = ARM_D * d2, CHAIN_L = CHAIN_D * d2, SLIDE_L = SLIDE_D * d2, HALF_R = Rh; k.rh = Rh; k.sc = Rh / DOME_PX; k.spiked = am.name.startsWith("Dismantling"); double sp = Math.max(1, Jx.hypot(t.vx, t.vy)), ux = t.vx / sp, uy = t.vy / sp, px = -uy, py = ux;
    if (k.kind == SCISSOR) {
      k.n = new Combat.Ball[5]; double th0 = Math.toRadians(9), tan = Math.min(0.3 * sp, 18 * ARM);
      for (int i = 0; i < 5; i++) { k.n[i] = part(t, i == 0 ? 0.45 * Rh : 0.9 * Rh, i == 0 ? 0.12 : 0.22); k.n[i].rig = k; }
      for (int b = 0; b < 2; b++) { double sg = b == 0 ? -1 : 1, a = Math.atan2(py, px) + sg * th0 / 2, dx = Math.cos(a), dy = Math.sin(a), tx = -dy * -sg, ty = dx * -sg;
        for (int e = 0; e < 2; e++) { Combat.Ball q = k.n[1 + b * 2 + e]; double s = e == 0 ? 1 : -1; q.x = t.x + dx * ARM * s; q.y = t.y + dy * ARM * s; q.vx = t.vx + tx * tan * s - dy * 14 * ARM * s; q.vy = t.vy + ty * tan * s + dx * 14 * ARM * s; } }       // the blades open against each other and the whole star turns
      double ch = 2 * ARM * Math.sin(OPEN / 2); k.con = new double[][] { { 0, 1, ARM, ARM }, { 0, 2, ARM, ARM }, { 0, 3, ARM, ARM }, { 0, 4, ARM, ARM }, { 1, 2, 2 * ARM, 2 * ARM }, { 3, 4, 2 * ARM, 2 * ARM }, { 1, 3, 0, ch }, { 2, 4, 0, ch } }; k.len = ARM;
    } else {
      k.n = new Combat.Ball[2]; double sv = 0.12 * sp, d = 0.5 * Rh;
      for (int i = 0; i < 2; i++) { double sg = i == 0 ? -1 : 1; Combat.Ball q = part(t, HALF_R, 0.5); q.rig = k; q.x = t.x + px * d * sg; q.y = t.y + py * d * sg; q.vx = t.vx + px * sv * sg + ux * 0.1 * sp * sg; q.vy = t.vy + py * sv * sg + uy * 0.1 * sp * sg; k.n[i] = q; }
      // the halves are pushed apart and given a turn, so the pair whirls about its middle
      k.len = k.kind == CHAIN ? CHAIN_L : SLIDE_L; k.con = new double[][] { { 0, 1, k.kind == SLIDE ? 1.2 * Rh : 0, k.len } };
      if (k.kind == CHAIN) { int N = (int) Math.round(k.len / (0.6 * Rh)) + 1; k.cn = N; k.cx = new double[N]; k.cy = new double[N]; k.cpx = new double[N]; k.cpy = new double[N];
        for (int i = 0; i < N; i++) { double f = i / (double) (N - 1), bulge = Math.sin(f * Math.PI) * 1.1 * Rh; k.cx[i] = k.cpx[i] = t.x + px * (-d + 2 * d * f) + ux * bulge; k.cy[i] = k.cpy[i] = t.y + py * (-d + 2 * d * f) + uy * bulge; } }
    }
    for (Combat.Ball q : k.n) out.add(q);
  }
  static Combat.Ball part(Combat.Ball t, double r, double massShare) {
    Combat.Ball q = new Combat.Ball(); q.obj = t.obj; q.skin = null; q.x = t.x; q.y = t.y; q.vx = t.vx; q.vy = t.vy; q.r = r; q.mass = Math.max(0.05, t.mass * massShare); q.k = t.k; q.dmul = t.dmul * (massShare >= 0.5 ? 0.8 : 0.35); q.team = t.team; q.ammo = t.ammo;
    q.gated = t.gated; q.ox = t.ox; q.v0 = t.v0; q.ev = t.ev; q.roll = t.roll; q.spin = 0; q.a0 = 0; q.last = t.last; q.age = t.age; return q;
  }
  public Combat.Ball drawer() { for (Combat.Ball q : n) if (!q.dead) return q; return null; }
  public Combat.Ball sampler() { for (Combat.Ball q : n) if (!q.dead && !q.hit) return q; return null; }
  boolean whole() { for (Combat.Ball q : n) if (q.dead) return false; return true; }
  /** one physics step: keep the parts joined, then let the chain rope follow */
  public void step(double dt) {
    if (!whole()) { for (Combat.Ball q : n) q.rig = null; return; }
    int m = n.length; double[] x0 = new double[m], y0 = new double[m]; for (int i = 0; i < m; i++) { x0[i] = n[i].x; y0[i] = n[i].y; }
    for (int it = 0; it < 8; it++) for (double[] c : con) {
      Combat.Ball a = n[(int) c[0]], b = n[(int) c[1]]; double dx = b.x - a.x, dy = b.y - a.y, d = Math.max(1e-6, Jx.hypot(dx, dy)), tgt = d < c[2] ? c[2] : d > c[3] ? c[3] : d; if (tgt == d) continue;
      double wa = 1 / a.mass, wb = 1 / b.mass, f = (d - tgt) / d / (wa + wb); a.x += dx * f * wa; a.y += dy * f * wa; b.x -= dx * f * wb; b.y -= dy * f * wb;
    }
    for (int i = 0; i < m; i++) { n[i].vx += (n[i].x - x0[i]) / dt; n[i].vy += (n[i].y - y0[i]) / dt; }
    if (kind == SLIDE) { Combat.Ball a = n[0], b = n[1]; double dx = b.x - a.x, dy = b.y - a.y, d = Math.max(1e-6, Jx.hypot(dx, dy)), ux = dx / d, uy = dy / d, rv = (b.vx - a.vx) * ux + (b.vy - a.vy) * uy, f = rv * Math.min(1, 0.6 * dt);
      a.vx += ux * f * 0.5; a.vy += uy * f * 0.5; b.vx -= ux * f * 0.5; b.vy -= uy * f * 0.5; }      // a little friction of the halves on the bar
    if (kind == CHAIN) rope(dt);
  }
  void rope(double dt) {
    int N = cn; double seg = len / (N - 1);
    for (int i = 1; i < N - 1; i++) { double vx = (cx[i] - cpx[i]) * 0.985, vy = (cy[i] - cpy[i]) * 0.985; cpx[i] = cx[i]; cpy[i] = cy[i]; cx[i] += vx; cy[i] += vy; }
    for (int it = 0; it < 12; it++) {
      cx[0] = n[0].x; cy[0] = n[0].y; cx[N - 1] = n[1].x; cy[N - 1] = n[1].y;
      for (int i = 0; i < N - 1; i++) {
        double dx = cx[i + 1] - cx[i], dy = cy[i + 1] - cy[i], d = Math.max(1e-6, Jx.hypot(dx, dy)), f = (d - seg) / d; boolean pa = i == 0, pb = i + 1 == N - 1; double wa = pa ? 0 : 1, wb = pb ? 0 : 1; if (wa + wb == 0) continue;
        double k = f / (wa + wb); cx[i] += dx * k * wa; cy[i] += dy * k * wa; cx[i + 1] -= dx * k * wb; cy[i + 1] -= dy * k * wb;
      }
    }
    cx[0] = n[0].x; cy[0] = n[0].y; cx[N - 1] = n[1].x; cy[N - 1] = n[1].y;
  }
  /** the parts that sweep through the air and can catch a mast or a rope: {x1, y1, x2, y2, radius} */
  public List<double[]> segments() {
    ArrayList<double[]> o = new ArrayList<>();
    if (kind == CHAIN) for (int i = 0; i + 1 < cn; i++) o.add(new double[] { cx[i], cy[i], cx[i + 1], cy[i + 1], 0.3 * rh });
    else if (kind == SLIDE) { double mx = (n[0].x + n[1].x) / 2, my = (n[0].y + n[1].y) / 2, dx = n[1].x - n[0].x, dy = n[1].y - n[0].y, d = Math.max(1e-6, Jx.hypot(dx, dy)), h = 21; o.add(new double[] { mx - dx / d * h, my - dy / d * h, mx + dx / d * h, my + dy / d * h, 0.3 * rh }); }
    else for (int i = 1; i < 5; i++) o.add(new double[] { n[0].x, n[0].y, n[i].x, n[i].y, 0.2 * rh });
    return o;
  }
}
