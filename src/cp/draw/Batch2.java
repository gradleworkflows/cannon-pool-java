package cp.draw;

import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.utils.ShortArray;
import java.util.*;

/** Collects shapes as triangles (x, y, u, v, packed colour, texMix) in runs of one picture each; a run is one draw call. */
public final class Batch2 implements Painter {
  public static final int STRIDE = 6;
  public static final class Run { public String tex; public int first, count; }
  public float[] v = new float[6 * 3 * 256];
  public int n;                                  // vertices
  public final ArrayList<Run> runs = new ArrayList<>();
  Run cur;
  private final EarClippingTriangulator ear = new EarClippingTriangulator();
  private float[] tmp = new float[64];

  public int version;                            // counts clear()s: a renderer re-uploads when it changed
  /** a light field laid over this mesh, and the map from this mesh's coordinates to the field's picture ({a, b, c, d, e, f}: u = a x + c y + e, v = b x + d y + f); the GL renderer lights it per pixel, with a bump from the picture itself */
  public LightField lit; public double[] litM;
  public void clear() { n = 0; runs.clear(); cur = null; version++; lit = null; litM = null; }
  public boolean isEmpty() { return n == 0; }
  /** a finished piece of mesh (its vertices and the picture runs they use), kept to be pasted again when what made it has not changed */
  public static final class Seg { float[] v; int n; String[] tex; int[] cnt; }
  /** the piece drawn since vertex n0 */
  public Seg capture(int n0) {
    Seg g = new Seg(); g.n = n - n0; g.v = Arrays.copyOfRange(v, n0 * STRIDE, n * STRIDE); ArrayList<String> t = new ArrayList<>(); ArrayList<Integer> c = new ArrayList<>();
    for (Run r : runs) { int a = Math.max(r.first, n0), b = Math.min(r.first + r.count, n); if (b > a) { t.add(r.tex); c.add(b - a); } }
    g.tex = t.toArray(new String[0]); g.cnt = new int[c.size()]; for (int i = 0; i < g.cnt.length; i++) g.cnt[i] = c.get(i); return g;
  }
  /** another mesh pasted in through an affine map {a, b, c, d, tx, ty}: x' = a x + c y + tx, y' = b x + d y + ty (a ship-local mesh put onto the ship where it is now) */
  public void pasteXf(Batch2 o, double[] m) {
    if (o.n == 0) return; ensure(o.n); float a = (float) m[0], b = (float) m[1], c = (float) m[2], d = (float) m[3], tx = (float) m[4], ty = (float) m[5];
    for (Run r : o.runs) { if (r.count == 0) continue; Run q = run("white".equals(r.tex) ? null : r.tex);
      for (int i = r.first; i < r.first + r.count; i++) { int s = i * STRIDE, t = n * STRIDE; float x = o.v[s], y = o.v[s + 1]; v[t] = a * x + c * y + tx; v[t + 1] = b * x + d * y + ty; v[t + 2] = o.v[s + 2]; v[t + 3] = o.v[s + 3]; v[t + 4] = o.v[s + 4]; v[t + 5] = o.v[s + 5]; n++; }
      q.count += r.count; }
  }
  /** the next vertices start a run of their own (so a captured piece begins and ends on a run boundary) */
  public void cut() { cur = null; }
  public void paste(Seg g) {
    ensure(g.n); int o = 0;
    for (int i = 0; i < g.tex.length; i++) { Run r = run("white".equals(g.tex[i]) ? null : g.tex[i]); System.arraycopy(g.v, o * STRIDE, v, n * STRIDE, g.cnt[i] * STRIDE); n += g.cnt[i]; r.count += g.cnt[i]; o += g.cnt[i]; }
  }

  Run run(String tex) {
    if (tex == null) { if (cur == null) { cur = new Run(); cur.tex = "white"; cur.first = n; runs.add(cur); } return cur; }
    if (cur != null && cur.tex.equals(tex)) return cur;
    if (cur != null && cur.tex.equals("white") && cur.count == 0) { cur.tex = tex; return cur; }
    cur = new Run(); cur.tex = tex; cur.first = n; runs.add(cur); return cur;
  }
  void ensure(int add) { if ((n + add) * STRIDE > v.length) v = Arrays.copyOf(v, Math.max(v.length * 2, (n + add) * STRIDE)); }
  static float pack(double r, double g, double b, double a) {
    int ri = clamp8(r), gi = clamp8(g), bi = clamp8(b), ai = clamp8(a);
    return Float.intBitsToFloat(((ai << 24) | (bi << 16) | (gi << 8) | ri) & 0xfeffffff);
  }
  static int clamp8(double x) { int i = (int) Math.round(x); return i < 0 ? 0 : i > 255 ? 255 : i; }
  void vert(Run r, double x, double y, double u, double w, float col, float mix) { int o = n * STRIDE; v[o] = (float) x; v[o + 1] = (float) y; v[o + 2] = (float) u; v[o + 3] = (float) w; v[o + 4] = col; v[o + 5] = mix; n++; r.count++; }

  static boolean convex(double[][] P) {
    int m = P.length; if (m <= 3) return true; int sg = 0; double[] a = P[m - 2], b = P[m - 1];
    for (int i = 0; i < m; i++) { double[] c = P[i]; double z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]); if (z > 1e-9) { if (sg < 0) return false; sg = 1; } else if (z < -1e-9) { if (sg > 0) return false; sg = -1; } a = b; b = c; }
    return true;
  }
  /** triangle index list (3 per triangle) for polygon P */
  int[] tris(double[][] P) {
    int m = P.length; if (m < 3) return new int[0];
    if (m == 3 || convex(P)) { int[] r = new int[(m - 2) * 3]; for (int i = 0; i < m - 2; i++) { r[i * 3] = 0; r[i * 3 + 1] = i + 1; r[i * 3 + 2] = i + 2; } return r; }
    if (tmp.length < m * 2) tmp = new float[m * 2];
    long h = m; for (int i = 0; i < m; i++) { tmp[i * 2] = (float) P[i][0]; tmp[i * 2 + 1] = (float) P[i][1]; h = h * 1000003L + Float.floatToIntBits(tmp[i * 2]) * 31L + Float.floatToIntBits(tmp[i * 2 + 1]); }
    Cached c; synchronized (triCache) { c = triCache.get(h); } if (c != null && c.pts.length == m * 2) { boolean same = true; for (int i = 0; i < m * 2; i++) if (c.pts[i] != tmp[i]) { same = false; break; } if (same) return c.tri; }
    ShortArray s = ear.computeTriangles(tmp, 0, m * 2);
    int[] r = new int[s.size]; for (int i = 0; i < r.length; i++) r[i] = s.items[i];
    synchronized (triCache) { triCache.put(h, new Cached(java.util.Arrays.copyOf(tmp, m * 2), r)); } return r;
  }
  /** a concave polygon is cut into triangles once, not every frame (the shapes of a ship do not change between frames) */
  static final class Cached { final float[] pts; final int[] tri; Cached(float[] p, int[] t) { pts = p; tri = t; } }
  static final java.util.Map<Long, Cached> triCache = new java.util.LinkedHashMap<Long, Cached>(256, 0.75f, true) { protected boolean removeEldestEntry(java.util.Map.Entry<Long, Cached> e) { return size() > 600; } };

  @Override public void fill(double[][] P, double r, double g, double b, double a) {
    if (P.length < 3 || a <= 0) return;
    Run ru = run(null); int[] t = tris(P); if (t.length == 0) return; ensure(t.length);
    float c = pack(r, g, b, a);
    for (int k : t) vert(ru, P[k][0], P[k][1], 0, 0, c, 0);
  }

  /** fill a polygon that is known to be convex (a circle, a line's rectangle): a fan, no test */
  public void fillConvex(double[][] P, double r, double g, double b, double a) {
    int m = P.length; if (m < 3 || a <= 0) return; Run ru = run(null); ensure((m - 2) * 3); float c = pack(r, g, b, a);
    for (int i = 0; i < m - 2; i++) { vert(ru, P[0][0], P[0][1], 0, 0, c, 0); vert(ru, P[i + 1][0], P[i + 1][1], 0, 0, c, 0); vert(ru, P[i + 2][0], P[i + 2][1], 0, 0, c, 0); }
  }
  @Override public void tex(double[][] P, String key, double r, double g, double b, double a, double[] m) { texImpl(P, null, key, r, g, b, a, m); }
  @Override public void texTri(double[][] P, int[] tri, String key, double r, double g, double b, double a, double[] m) { texImpl(P, tri, key, r, g, b, a, m); }
  private void texImpl(double[][] P, int[] tri, String key, double r, double g, double b, double a, double[] m) {
    Art.Tex T = Art.tex(key);
    if (P.length < 3 || a <= 0) return;
    if (T == null) { fill(P, r * 0.6, g * 0.6, b * 0.6, a); return; }
    double det = m[0] * m[3] - m[1] * m[2]; if (Math.abs(det) < 1e-12) return;
    double ia = m[3] / det, ib = -m[1] / det, ic = -m[2] / det, id = m[0] / det;
    Run ru = run(key); int[] t = tri != null ? tri : tris(P); if (t.length == 0) return; ensure(t.length);
    float c = pack(r, g, b, a);
    // one polygon shares an offset so the picture coordinates stay small
    double ox = P[0][0] - m[4], oy = P[0][1] - m[5], u0 = Math.floor((ia * ox + ic * oy) / T.w), v0 = Math.floor((ib * ox + id * oy) / T.h);
    if (T.wrap == Art.CLAMP) { u0 = 0; v0 = 0; }
    for (int k : t) { double x = P[k][0] - m[4], y = P[k][1] - m[5]; vert(ru, P[k][0], P[k][1], (ia * x + ic * y) / T.w - u0, (ib * x + id * y) / T.h - v0, c, 1); }
  }

  /** one column of ground for the ground shader (res/shaders/ground.frag): the top edge follows the surface from height ha to hb (above the sea), the column runs down to y = bottom.
   *  ya, yb are the screen heights of the surface; world x = screen x + camX is what the textures and the noise are laid out in. */
  public void ground(double xa, double ya, double xb, double yb, double ha, double hb, double bottom, double camX) { ground(xa, ya, xb, yb, ha, hb, ha, hb, bottom, camX); }
  /** the same, with the heights the layers are mixed by (haS, hbS) apart from the true ones (ha, hb, which give the slope): the mix of sand, earth and rock follows a smoothed height, so a steep step does not show a hard seam */
  public void ground(double xa, double ya, double xb, double yb, double ha, double hb, double haS, double hbS, double bottom, double camX) { ground(xa, ya, xb, yb, ha, hb, haS, hbS, bottom, camX, 0, 1); }
  /** the same, for a view that zooms and scrolls both ways: the picture position is the world position, (screen + cam) / zoom, so the earth, pebbles and sand stay where they are on the ground and grow with it */
  public void ground(double xa, double ya, double xb, double yb, double ha, double hb, double haS, double hbS, double bottom, double camX, double camY, double zoom) {
    Run ru = run("@ground"); ensure(6); float sl = (float) Math.min(2, Math.abs(hb - ha) / Math.max(1e-6, xb - xa)) * 127.5f;
    double[][] q = { { xa, ya, haS, 0 }, { xb, yb, hbS, 0 }, { xb, bottom, hbS, bottom - yb }, { xa, bottom, haS, bottom - ya } };
    for (int i : new int[] { 0, 1, 2, 0, 2, 3 }) { double[] c = q[i]; vert(ru, c[0], c[1], (c[0] + camX) / zoom, (c[1] + camY) / zoom, pack(Math.max(0, Math.min(255, (c[2] + 400) / 800 * 255)), sl, 0, 255), (float) c[3] / (float) zoom); }
  }
  /** set by the renderer when the ice shader works (res/shaders/ice.frag): the bergs are then drawn with it, and with textures otherwise */
  public static boolean ICE_SHADER;
  /** a polygon for the ice shader: the picture position is the berg's own (anchored at (ax, ay) and turned with it, plus a seed shift), mix[i] says height or depth at P[i] */
  public void ice(double[][] P, double ax, double ay, double cr, double sr, double seed, double r, double g, double b, double a, double[] mix) {
    if (P.length < 3 || a <= 0) return; Run ru = run("@ice"); int[] t = tris(P); if (t.length == 0) return; ensure(t.length); float c = pack(r, g, b, a);
    for (int k : t) { double dx = P[k][0] - ax, dy = P[k][1] - ay; vert(ru, P[k][0], P[k][1], dx * cr + dy * sr + seed * 977, -dx * sr + dy * cr + seed * 613, c, (float) mix[k]); }
  }
  public static boolean SNOW_SHADER;
  /** a drift for the snow shader (res/shaders/snow.frag): uv = the position the noise is laid out in, mix = 0 at the foot .. 1 at the top surface */
  public void snow(double[][] P, double[][] uv, double[] mix, double r, double g, double b, double a) {
    if (P.length < 3 || a <= 0) return; Run ru = run("@snow"); int[] t = tris(P); if (t.length == 0) return; ensure(t.length); float c = pack(r, g, b, a);
    for (int k : t) vert(ru, P[k][0], P[k][1], uv[k][0], uv[k][1], c, (float) mix[k]);
  }
  /** like tex, but every corner has its own alpha (0..255): a texture that fades in or out across the polygon. av[i] belongs to P[i]. */
  public void texFade(double[][] P, String key, double r, double g, double b, double[] av, double[] m) {
    Art.Tex T = Art.tex(key); if (P.length < 3) return;
    if (T == null) { double s = 0; for (double v : av) s += v; fill(P, r * 0.6, g * 0.6, b * 0.6, s / av.length); return; }
    double det = m[0] * m[3] - m[1] * m[2]; if (Math.abs(det) < 1e-12) return; double ia = m[3] / det, ib = -m[1] / det, ic = -m[2] / det, id = m[0] / det;
    Run ru = run(key); int[] t = tris(P); if (t.length == 0) return; ensure(t.length);
    double ox = P[0][0] - m[4], oy = P[0][1] - m[5], u0 = Math.floor((ia * ox + ic * oy) / T.w), v0 = Math.floor((ib * ox + id * oy) / T.h); if (T.wrap == Art.CLAMP) { u0 = 0; v0 = 0; }
    for (int k : t) { double x = P[k][0] - m[4], y = P[k][1] - m[5]; vert(ru, P[k][0], P[k][1], (ia * x + ic * y) / T.w - u0, (ib * x + id * y) / T.h - v0, pack(r, g, b, av[k]), 1); }
  }

  /** like tex, but only the picture's shape is used: it is filled with the colour r, g, b (a haze / silhouette over a picture drawn before) */
  public void texMask(double[][] P, String key, double r, double g, double b, double a, double[] m) {
    Art.Tex T = Art.tex(key);
    if (P.length < 3 || a <= 0) return;
    if (T == null) { return; }
    double det = m[0] * m[3] - m[1] * m[2]; if (Math.abs(det) < 1e-12) return;
    double ia = m[3] / det, ib = -m[1] / det, ic = -m[2] / det, id = m[0] / det;
    Run ru = run(key); int[] t = tris(P); if (t.length == 0) return; ensure(t.length);
    float c = pack(r, g, b, a);
    // one polygon shares an offset so the picture coordinates stay small
    double ox = P[0][0] - m[4], oy = P[0][1] - m[5], u0 = Math.floor((ia * ox + ic * oy) / T.w), v0 = Math.floor((ib * ox + id * oy) / T.h);
    if (T.wrap == Art.CLAMP) { u0 = 0; v0 = 0; }
    for (int k : t) { double x = P[k][0] - m[4], y = P[k][1] - m[5]; vert(ru, P[k][0], P[k][1], (ia * x + ic * y) / T.w - u0, (ib * x + id * y) / T.h - v0, c, 2); }
  }

  /** the water below a wave line: from (xs[i], ys[i] + dy) down to `bottom`, as quads (no triangulation needed) */
  public void below(double[] xs, double[] ys, double dy, double bottom, double r, double g, double b, double a) {
    int n = xs.length; if (n < 2 || a <= 0) return; Run ru = run(null); ensure((n - 1) * 6); float c = pack(r, g, b, a);
    for (int i = 0; i + 1 < n; i++) {
      double x0 = xs[i], x1 = xs[i + 1], y0 = ys[i] + dy, y1 = ys[i + 1] + dy;
      vert(ru, x0, bottom, 0, 0, c, 0); vert(ru, x0, y0, 0, 0, c, 0); vert(ru, x1, y1, 0, 0, c, 0);
      vert(ru, x0, bottom, 0, 0, c, 0); vert(ru, x1, y1, 0, 0, c, 0); vert(ru, x1, bottom, 0, 0, c, 0);
    }
  }
  /** the water below a wave line as one smooth gradient: at depth[k] below the line the colour is col[k] = {r, g, b, a}; below the last stop it stays that colour down to `bottom` */
  /** a convex polygon as a fan from its centre: the centre has alpha aC, each corner its own (soft edges, fades with depth) */
  public void fanSoft(double[][] P, double r, double g, double b, double aC, double[] aV) {
    int n = P.length; if (n < 3) return; Run ru = run(null); ensure(n * 3); double cx = 0, cy = 0; for (double[] q : P) { cx += q[0]; cy += q[1]; } cx /= n; cy /= n; float cc = pack(r, g, b, aC);
    for (int i = 0; i < n; i++) { int j = (i + 1) % n; vert(ru, cx, cy, 0, 0, cc, 0); vert(ru, P[i][0], P[i][1], 0, 0, pack(r, g, b, aV[i]), 0); vert(ru, P[j][0], P[j][1], 0, 0, pack(r, g, b, aV[j]), 0); }
  }
  /** a rectangle whose four corners have their own alpha (top-left, top-right, bottom-left, bottom-right), blended smoothly: soft fog */
  public void quadAlpha(double x, double y, double w, double h, double r, double g, double b, double a00, double a10, double a01, double a11) {
    if (a00 <= 0 && a10 <= 0 && a01 <= 0 && a11 <= 0) return; Run ru = run(null); ensure(6); float c00 = pack(r, g, b, a00), c10 = pack(r, g, b, a10), c01 = pack(r, g, b, a01), c11 = pack(r, g, b, a11);
    vert(ru, x, y, 0, 0, c00, 0); vert(ru, x + w, y, 0, 0, c10, 0); vert(ru, x + w, y + h, 0, 0, c11, 0); vert(ru, x, y, 0, 0, c00, 0); vert(ru, x + w, y + h, 0, 0, c11, 0); vert(ru, x, y + h, 0, 0, c01, 0);
  }
  public void belowGradient(double[] xs, double[] ys, double[] depth, double[][] col, double bottom) {
    int n = xs.length, K = depth.length; if (n < 2 || K < 1) return; Run ru = run(null); ensure((n - 1) * K * 6);
    float[] cf = new float[K]; for (int k = 0; k < K; k++) cf[k] = pack(col[k][0], col[k][1], col[k][2], col[k][3]);
    for (int i = 0; i + 1 < n; i++) for (int k = 0; k < K; k++) {
      double ya0 = Math.min(bottom, ys[i] + depth[k]), ya1 = Math.min(bottom, ys[i + 1] + depth[k]), yb0 = k + 1 < K ? Math.min(bottom, ys[i] + depth[k + 1]) : bottom, yb1 = k + 1 < K ? Math.min(bottom, ys[i + 1] + depth[k + 1]) : bottom; float ca = cf[k], cb = k + 1 < K ? cf[k + 1] : cf[k];
      if (ya0 >= bottom && ya1 >= bottom) break;
      vert(ru, xs[i], ya0, 0, 0, ca, 0); vert(ru, xs[i + 1], ya1, 0, 0, ca, 0); vert(ru, xs[i + 1], yb1, 0, 0, cb, 0);
      vert(ru, xs[i], ya0, 0, 0, ca, 0); vert(ru, xs[i + 1], yb1, 0, 0, cb, 0); vert(ru, xs[i], yb0, 0, 0, cb, 0);
    }
  }
  /** a strip between two lines (up[i], dn[i]) over xs */
  public void strip(double[] xs, double[] up, double[] dn, double r, double g, double b, double a) {
    int n = xs.length; if (n < 2 || a <= 0) return; Run ru = run(null); ensure((n - 1) * 6); float c = pack(r, g, b, a);
    for (int i = 0; i + 1 < n; i++) {
      vert(ru, xs[i], up[i], 0, 0, c, 0); vert(ru, xs[i + 1], up[i + 1], 0, 0, c, 0); vert(ru, xs[i + 1], dn[i + 1], 0, 0, c, 0);
      vert(ru, xs[i], up[i], 0, 0, c, 0); vert(ru, xs[i + 1], dn[i + 1], 0, 0, c, 0); vert(ru, xs[i], dn[i], 0, 0, c, 0);
    }
  }
}
