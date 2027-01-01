package cp.draw;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.math.EarClippingTriangulator;
import java.awt.BasicStroke; import java.awt.Shape;
import java.awt.geom.*;
import java.util.*;

/**
 * Gun carriages built from mathematics, not pictures. A carriage is a list of PARTS; a part is a material (a wood or a metal texture) and a list of
 * SHAPES that are added to it or cut out of it (java.awt.geom.Area does the boolean work). Every number may be an expression of L (barrel length) and D (barrel
 * thickness), so one definition fits every size of gun. The parts are cut into polygons and triangles once per (carriage, L, D) and drawn with the textures.
 * Local frame: origin = the trunnion (where the barrel pivots), x towards the muzzle, y UP.  Definitions: res/art/carriages.json, edited with test/CarriageBench.
 */
public final class Carriage {
  /** one finished piece of the carriage: polygons, their triangles, and how its texture lies */
  static final class Piece { String id; double[][][] P; int[][] tri; String key; double[] tint; double ts, grain; double alpha = 1; }
  static final class Built { ArrayList<Piece> pieces = new ArrayList<>(); HashMap<String, double[]> anchors = new HashMap<>(); }
  static final class Def { String name; JsonValue json; HashMap<String, Built> cache = new HashMap<>(); }
  static final HashMap<String, Def> DEFS = new HashMap<>();
  static final EarClippingTriangulator EAR = new EarClippingTriangulator();

  public static void load(String text) {
    DEFS.clear(); JsonValue r = new JsonReader().parse(text);
    for (JsonValue j = r.get("carriages").child; j != null; j = j.next) { Def d = new Def(); d.name = j.name; d.json = j; DEFS.put(j.name, d); }
  }
  /** a gun on its carriage seen from inside/behind: the swivel gun on its fork mount (both layers, the front one too), everything else on the truck carriage */
  public static void drawGun(Painter dr, cp.Data.Cannon t, double L, double D, double x, double y, double side, double ux, double uy, Gfx.Tf tf, double alpha, double[] tint) {
    boolean sw = t != null && "gun_swivel".equals(t.sideArt) && has("swivel"); boolean bb = t != null && "gun_naval_bombard".equals(t.sideArt) && has("bomb_block"); draw(dr, sw ? "swivel" : bb ? "bomb_block" : "truck", L, D, x, y, side, ux, uy, tf, alpha, tint); if (sw) draw(dr, "swivel_front", L, D, x, y, side, ux, uy, tf, alpha, tint); }
  public static boolean has(String name) { return name != null && DEFS.containsKey(name); }
  public static Set<String> names() { return DEFS.keySet(); }

  // ---- numbers: every value is a number or an expression ("D*1.4+2", "L*0.35", "max(4,D)")
  static final class Ex {
    final String s; int p; final Map<String, Double> v; Ex(String s, Map<String, Double> v) { this.s = s; this.v = v; }
    double run() { double x = expr(); ws(); if (p < s.length()) throw new IllegalArgumentException("bad expression: " + s); return x; }
    void ws() { while (p < s.length() && s.charAt(p) == ' ') p++; }
    boolean eat(char c) { ws(); if (p < s.length() && s.charAt(p) == c) { p++; return true; } return false; }
    double expr() { double x = term(); for (;;) { if (eat('+')) x += term(); else if (eat('-')) x -= term(); else return x; } }
    double term() { double x = unary(); for (;;) { if (eat('*')) x *= unary(); else if (eat('/')) x /= unary(); else return x; } }
    double unary() { if (eat('-')) return -unary(); return atom(); }
    double atom() {
      ws(); if (eat('(')) { double x = expr(); eat(')'); return x; }
      int q = p; while (p < s.length() && (Character.isLetterOrDigit(s.charAt(p)) || s.charAt(p) == '.' || s.charAt(p) == '_')) p++;
      String t = s.substring(q, p); if (t.isEmpty()) throw new IllegalArgumentException("bad expression: " + s);
      if (Character.isDigit(t.charAt(0)) || t.charAt(0) == '.') return Double.parseDouble(t);
      if (eat('(')) { ArrayList<Double> a = new ArrayList<>(); if (!eat(')')) { do a.add(expr()); while (eat(',')); eat(')'); }
        switch (t) { case "sin": return Math.sin(Math.toRadians(a.get(0))); case "cos": return Math.cos(Math.toRadians(a.get(0))); case "sqrt": return Math.sqrt(a.get(0)); case "abs": return Math.abs(a.get(0));
          case "min": return Math.min(a.get(0), a.get(1)); case "max": return Math.max(a.get(0), a.get(1)); default: throw new IllegalArgumentException("unknown function " + t); } }
      Double x = v.get(t); if (x == null) throw new IllegalArgumentException("unknown name " + t + " in " + s); return x;
    }
  }
  static double num(JsonValue j, String k, Map<String, Double> v, double def) { JsonValue c = j.get(k); if (c == null) return def; return val(c, v); }
  static double val(JsonValue c, Map<String, Double> v) { return c.isNumber() ? c.asDouble() : new Ex(c.asString(), v).run(); }

  // ---- shapes
  static Area shape(JsonValue s, Map<String, Double> v) {
    String t = s.getString("s");
    switch (t) {
      case "rect": { double x = num(s, "x", v, 0), y = num(s, "y", v, 0), w = num(s, "w", v, 1), h = num(s, "h", v, 1), r = num(s, "r", v, 0), rot = num(s, "rot", v, 0);
        Shape sh = r > 0 ? new RoundRectangle2D.Double(-w / 2, -h / 2, w, h, 2 * r, 2 * r) : new Rectangle2D.Double(-w / 2, -h / 2, w, h);
        AffineTransform at = AffineTransform.getTranslateInstance(x, y); at.rotate(Math.toRadians(rot)); return new Area(at.createTransformedShape(sh)); }
      case "poly": { Path2D.Double p = new Path2D.Double(); JsonValue q = s.get("p"); boolean first = true;
        for (JsonValue pt = q.child; pt != null; pt = pt.next) { double x = val(pt.get(0), v), y = val(pt.get(1), v); if (first) p.moveTo(x, y); else p.lineTo(x, y); first = false; } p.closePath(); return new Area(p); }
      case "circle": { double x = num(s, "x", v, 0), y = num(s, "y", v, 0), r = num(s, "r", v, 1); return new Area(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r)); }
      case "ellipse": { double x = num(s, "x", v, 0), y = num(s, "y", v, 0), rx = num(s, "rx", v, 1), ry = num(s, "ry", v, 1), rot = num(s, "rot", v, 0);
        AffineTransform at = AffineTransform.getTranslateInstance(x, y); at.rotate(Math.toRadians(rot)); return new Area(at.createTransformedShape(new Ellipse2D.Double(-rx, -ry, 2 * rx, 2 * ry))); }
      case "arc": { double x = num(s, "x", v, 0), y = num(s, "y", v, 0), r0 = num(s, "r0", v, 0), r1 = num(s, "r1", v, 1), a0 = num(s, "a0", v, 0), a1 = num(s, "a1", v, 180);      // a ring sector: from r0 to r1, angles in degrees, 0 = +x, counter-clockwise (y up)
        Path2D.Double p = new Path2D.Double(); int n = Math.max(6, (int) Math.ceil(Math.abs(a1 - a0) / 6));
        for (int i = 0; i <= n; i++) { double a = Math.toRadians(a0 + (a1 - a0) * i / n); double px = x + r1 * Math.cos(a), py = y + r1 * Math.sin(a); if (i == 0) p.moveTo(px, py); else p.lineTo(px, py); }
        for (int i = n; i >= 0; i--) { double a = Math.toRadians(a0 + (a1 - a0) * i / n); p.lineTo(x + r0 * Math.cos(a), y + r0 * Math.sin(a)); } p.closePath(); return new Area(p); }
      case "bar": { double x0 = num(s, "x0", v, 0), y0 = num(s, "y0", v, 0), x1 = num(s, "x1", v, 1), y1 = num(s, "y1", v, 0), w = num(s, "w", v, 1); boolean round = s.getBoolean("round", false);
        double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy); if (l < 1e-9) return new Area(); double nx = -dy / l * w / 2, ny = dx / l * w / 2;
        Path2D.Double p = new Path2D.Double(); p.moveTo(x0 + nx, y0 + ny); p.lineTo(x1 + nx, y1 + ny); p.lineTo(x1 - nx, y1 - ny); p.lineTo(x0 - nx, y0 - ny); p.closePath(); Area a = new Area(p);
        if (round) { a.add(new Area(new Ellipse2D.Double(x0 - w / 2, y0 - w / 2, w, w))); a.add(new Area(new Ellipse2D.Double(x1 - w / 2, y1 - w / 2, w, w))); } return a; }
      case "rope": { double x0 = num(s, "x0", v, 0), y0 = num(s, "y0", v, 0), x1 = num(s, "x1", v, 1), y1 = num(s, "y1", v, 0), w = num(s, "w", v, 1), sag = num(s, "sag", v, 0); int n = (int) Math.max(4, num(s, "n", v, 10));      // a rope that hangs in a curve: sag = how far the middle drops below the chord
        Path2D.Double p = new Path2D.Double(); for (int i = 0; i <= n; i++) { double u = (double) i / n, x = x0 + (x1 - x0) * u, y = y0 + (y1 - y0) * u - sag * 4 * u * (1 - u); if (i == 0) p.moveTo(x, y); else p.lineTo(x, y); }
        return new Area(new BasicStroke((float) Math.max(w, 0.2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(p)); }
      case "dots": { double x0 = num(s, "x0", v, 0), y0 = num(s, "y0", v, 0), x1 = num(s, "x1", v, 1), y1 = num(s, "y1", v, 0), r = num(s, "r", v, 0.5); int n = (int) Math.max(1, num(s, "n", v, 3)); Area a = new Area();
        for (int i = 0; i < n; i++) { double t2 = n == 1 ? 0.5 : (double) i / (n - 1), x = x0 + (x1 - x0) * t2, y = y0 + (y1 - y0) * t2; a.add(new Area(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r))); } return a; }
      default: throw new IllegalArgumentException("unknown shape " + t);
    }
  }

  // ---- area -> polygons -> triangles
  static ArrayList<double[][]> rings(Area a) {
    ArrayList<double[][]> out = new ArrayList<>(); ArrayList<double[]> cur = new ArrayList<>(); double[] c = new double[6];
    for (PathIterator it = a.getPathIterator(null, 0.12); !it.isDone(); it.next()) {
      int t = it.currentSegment(c);
      if (t == PathIterator.SEG_MOVETO) { cur = new ArrayList<>(); cur.add(new double[] { c[0], c[1] }); }
      else if (t == PathIterator.SEG_LINETO) cur.add(new double[] { c[0], c[1] });
      else if (t == PathIterator.SEG_CLOSE) { if (cur.size() > 1) { double[] f = cur.get(0), l = cur.get(cur.size() - 1); if (Math.abs(f[0] - l[0]) < 1e-9 && Math.abs(f[1] - l[1]) < 1e-9) cur.remove(cur.size() - 1); } if (cur.size() >= 3) out.add(cur.toArray(new double[0][])); cur = new ArrayList<>(); }
    }
    return out;
  }
  static double area(double[][] p) { double s = 0; for (int i = 0; i < p.length; i++) { double[] a = p[i], b = p[(i + 1) % p.length]; s += a[0] * b[1] - b[0] * a[1]; } return s / 2; }
  static boolean inside(double[][] outer, double x, double y) { boolean in = false; for (int i = 0, j = outer.length - 1; i < outer.length; j = i++) if ((outer[i][1] > y) != (outer[j][1] > y) && x < (outer[j][0] - outer[i][0]) * (y - outer[i][1]) / (outer[j][1] - outer[i][1]) + outer[i][0]) in = !in; return in; }
  /** an Area without holes goes through as it is; one with holes is sliced between its vertices into simple pieces */
  static ArrayList<double[][]> simple(Area a) {
    ArrayList<double[][]> r = rings(a); boolean holes = false;
    for (int i = 0; i < r.size() && !holes; i++) for (int j = 0; j < r.size(); j++) if (i != j && inside(r.get(j), r.get(i)[0][0], r.get(i)[0][1]) && Math.abs(area(r.get(j))) > Math.abs(area(r.get(i)))) { holes = true; break; }
    if (!holes) return r;
    TreeSet<Double> xs = new TreeSet<>(); for (double[][] q : r) for (double[] p : q) xs.add(Math.round(p[0] * 1000) / 1000.0);
    ArrayList<double[][]> out = new ArrayList<>(); Double prev = null;
    for (double x : xs) { if (prev != null && x - prev > 1e-3) { Area s = new Area(new Rectangle2D.Double(prev, -1e5, x - prev, 2e5)); s.intersect(a); out.addAll(rings(s)); } prev = x; }
    return out;
  }

  static Built build(Def d, double L, double D) { return build(d, L, D, 0); }
  /** A: an animation value 0..1 the definition may use (a crane's lift) */
  /** where the bore's mouth is, relative to the carriage origin (a crane's target); set by the caller before draw() */
  public static double TX, TY, TM, TXM, BX, BY, BR;
  /** the hanging load's sideways swing (a crane's hook): a damped pendulum driven by the trolley, stepped by swayStep(); NOW = the clock in seconds (negative: the real clock) */
  public static double SW, NOW = -1;
  static final HashMap<String, double[]> SWAY = new HashMap<>();
  /** advances the pendulum of the hook that hangs `len` below a trolley at x = tx; held (0..1) = the load rests on something (swing dies away). Returns the sideways offset of the hook, in the crane's units */
  public static double swayStep(String key, double tx, double len, double held) { return swayStep(key, tx, len, held, 0); }
  /** tilt = tan of the angle the carriage's up axis leans from the world's vertical (the load hangs plumb in the world, so its rest point shifts sideways by len*tilt) */
  public static double swayStep(String key, double tx, double len, double held, double tilt) {
    double now = NOW >= 0 ? NOW : System.nanoTime() * 1e-9; double[] st = SWAY.get(key);
    if (st == null) { st = new double[] { 0, 0, now, tx, 0 }; SWAY.put(key, st); }
    double dt = now - st[2]; if (dt <= 1e-4) return st[0]; if (dt > 0.25) { st[0] = st[1] = 0; st[2] = now; st[3] = tx; st[4] = 0; return 0; }
    len = Math.max(len, 12); double g = 686, w0 = Math.sqrt(g / len), zeta = 0.10 + 2.5 * held; double vT = (tx - st[3]) / dt, aT = (vT - st[4]) / dt;
    double xe = len * Math.max(-0.6, Math.min(0.6, tilt)); int n = (int) Math.ceil(dt / 0.01); double h = dt / n;
    for (int i = 0; i < n; i++) { double acc = -w0 * w0 * (st[0] - xe) - 2 * zeta * w0 * st[1] - aT; st[1] += acc * h; st[0] += st[1] * h; }
    double lim = 0.45 * len; st[0] = Math.max(-lim, Math.min(lim, st[0])); st[2] = now; st[3] = tx; st[4] = vT; return st[0];
  }
  static Built build(Def d, double L, double D, double A) {
    A = Math.round(A * 100) / 100.0; double tx = Math.round(TX * 0.5) * 2, ty = Math.round(TY * 0.5) * 2; if (d.cache.size() > 400) d.cache.clear();
    String ck = Math.round(SW * 2) + "/" + Math.round(L * 10) + ":" + Math.round(D * 10) + ":" + A + ":" + tx + ":" + ty + ":" + Math.round(TM * 0.5) + ":" + Math.round(TXM * 0.5) + ":" + Math.round(BX * 50) + ":" + Math.round(BY * 50) + ":" + Math.round(BR * 4); Built b = d.cache.get(ck); if (b != null) return b; b = new Built();
    HashMap<String, Double> v = new HashMap<>(); v.put("L", L); v.put("D", D); v.put("A", A); v.put("TX", tx); v.put("TY", ty); v.put("TM", TM); v.put("TXM", TXM); v.put("BX", BX); v.put("BY", BY); v.put("BR", BR); v.put("SW", SW);
    JsonValue vars = d.json.get("vars"); if (vars != null) for (JsonValue c = vars.child; c != null; c = c.next) v.put(c.name, val(c, v));
    JsonValue an = d.json.get("anchors"); if (an != null) for (JsonValue c = an.child; c != null; c = c.next) b.anchors.put(c.name, new double[] { val(c.get(0), v), val(c.get(1), v) });
    for (JsonValue pj = d.json.get("parts").child; pj != null; pj = pj.next) {
      int firstPiece = b.pieces.size(); Area a = new Area();
      for (JsonValue sj = pj.get("ops").child; sj != null; sj = sj.next) { Area s = shape(sj, v); String op = sj.getString("op", "add"); if (op.equals("cut")) a.subtract(s); else if (op.equals("and")) a.intersect(s); else a.add(s); }
      if (a.isEmpty()) continue;
      String mat = pj.getString("mat", "wood:0"); double[] tint = pj.has("tint") ? new double[] { pj.get("tint").getDouble(0), pj.get("tint").getDouble(1), pj.get("tint").getDouble(2) } : new double[] { 255, 255, 255 };
      double ts = num(pj, "ts", v, mat.startsWith("wood") ? 0.3 : 0.25), grain = num(pj, "grain", v, 0), edge = num(pj, "edge", v, 0), alpha = num(pj, "alpha", v, 1);
      if (edge > 0) {            // a dark rim: the same shape grown by 'edge', drawn first, so every part has a shadowed outline
        Area grown = new Area(new BasicStroke((float) (edge * 2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(a)); grown.add(a);
        b.pieces.add(piece(grown, mat, new double[] { tint[0] * 0.28, tint[1] * 0.28, tint[2] * 0.3 }, ts, grain, alpha)); }
      b.pieces.add(piece(a, mat, tint, ts, grain, alpha));
      for (int pi = firstPiece; pi < b.pieces.size(); pi++) b.pieces.get(pi).id = pj.getString("id", "");
    }
    d.cache.put(ck, b); return b;
  }
  static Piece piece(Area a, String mat, double[] tint, double ts, double grain, double alpha) {
    Piece p = new Piece(); ArrayList<double[][]> rs = simple(a); p.P = rs.toArray(new double[0][][]); p.tri = new int[p.P.length][];
    for (int i = 0; i < p.P.length; i++) { double[][] q = p.P[i]; float[] f = new float[q.length * 2]; for (int k = 0; k < q.length; k++) { f[2 * k] = (float) q[k][0]; f[2 * k + 1] = (float) q[k][1]; }
      com.badlogic.gdx.utils.ShortArray sa = EAR.computeTriangles(f, 0, f.length); int[] t = new int[sa.size]; for (int k = 0; k < t.length; k++) t[k] = sa.items[k]; p.tri[i] = t; }
    p.key = mat.startsWith("wood:") || mat.startsWith("metal:") ? mat : "wood:0"; p.tint = tint; p.ts = ts; p.grain = grain; p.alpha = alpha; return p;
  }

  /** where a named point of the carriage is (handspike, quoin, muzzle, ...), local coordinates (x towards the muzzle, y up) */
  /** the parts of a definition as flat-coloured polygons for the stage editor (tools/stage): JSON [{id, color:[r,g,b], rings:[[[x,y]...]]}], without the parts named in skip */
  public static String dumpJson(String name, double L, double D, double A, java.util.Set<String> skip) {
    Def d = DEFS.get(name); if (d == null) return "[]"; Built b = build(d, L, D, A); StringBuilder sb = new StringBuilder("[");
    for (Piece p : b.pieces) { if (skip.contains(p.id) || p.id.startsWith("mv_")) continue; double[] base = p.key.startsWith("metal:steel") ? new double[] { 150, 156, 168 } : p.key.startsWith("metal") ? new double[] { 88, 88, 96 } : new double[] { 255, 255, 255 };
      if (sb.length() > 1) sb.append(','); sb.append("{\"id\":\"").append(p.id).append("\",\"color\":[").append(Math.round(base[0] * p.tint[0] / 255)).append(',').append(Math.round(base[1] * p.tint[1] / 255)).append(',').append(Math.round(base[2] * p.tint[2] / 255)).append("],\"rings\":[");
      for (int i = 0; i < p.P.length; i++) { if (i > 0) sb.append(','); sb.append('['); for (int k = 0; k < p.P[i].length; k++) { if (k > 0) sb.append(','); sb.append('[').append(Math.round(p.P[i][k][0] * 100) / 100.0).append(',').append(Math.round(p.P[i][k][1] * 100) / 100.0).append(']'); } sb.append(']'); }
      sb.append("]}"); }
    return sb.append(']').toString();
  }
  public static double[] anchorA(String name, String anchor, double L, double D, double A) { Def d = DEFS.get(name); if (d == null) return null; return build(d, L, D, A).anchors.get(anchor); }
  public static double[] anchor(String name, String anchor, double L, double D) { Def d = DEFS.get(name); if (d == null) return null; return build(d, L, D).anchors.get(anchor); }

  /**
   * draws the carriage with its trunnion at (px,py): the deck's 'up' is (upx,upy) in the target space, the muzzle side is side = +1 / -1.
   * tf (optional) maps the target space to the screen. alpha 0..255, tint multiplies the colours (null = none).
   */
  public static boolean draw(Painter dr, String name, double L, double D, double px, double py, double side, double upx, double upy, Gfx.Tf tf, double alpha, double[] tint) { return draw(dr, name, L, D, 0, px, py, side, upx, upy, tf, alpha, tint); }
  public static boolean draw(Painter dr, String name, double L, double D, double A, double px, double py, double side, double upx, double upy, Gfx.Tf tf, double alpha, double[] tint) {
    double hx = -upy * side, hy = upx * side;               // the muzzle direction along the deck
    double[] o = w(tf, px, py, 0, 0, hx, hy, upx, upy), ex = w(tf, px, py, 1, 0, hx, hy, upx, upy), ey = w(tf, px, py, 0, 1, hx, hy, upx, upy);
    return drawAffine(dr, name, L, D, A, o[0], o[1], ex[0] - o[0], ex[1] - o[1], ey[0] - o[0], ey[1] - o[1], alpha, tint);
  }
  /** the general form: local (u,v) goes to (ox + exx*u + eyx*v, oy + exy*u + eyy*v). Hand tools use it: origin at the grip, x along the tool, the axes carry the scale. */
  public static boolean drawAffine(Painter dr, String name, double L, double D, double ox, double oy, double exx, double exy, double eyx, double eyy, double alpha, double[] tint) { return drawAffine(dr, name, L, D, 0, ox, oy, exx, exy, eyx, eyy, alpha, tint); }
  public static boolean drawAffine(Painter dr, String name, double L, double D, double A, double ox, double oy, double exx, double exy, double eyx, double eyy, double alpha, double[] tint) {
    Def d = DEFS.get(name); if (d == null) return false; Built b = build(d, L, D, A);
    for (Piece pc : b.pieces) {
      double cg = Math.cos(Math.toRadians(pc.grain)), sg = Math.sin(Math.toRadians(pc.grain));
      double[] m = { exx * pc.ts * cg + eyx * pc.ts * sg, exy * pc.ts * cg + eyy * pc.ts * sg, -exx * pc.ts * sg + eyx * pc.ts * cg, -exy * pc.ts * sg + eyy * pc.ts * cg, ox, oy };
      double r = pc.tint[0], g = pc.tint[1], bl = pc.tint[2]; if (tint != null) { r = r * tint[0] / 255; g = g * tint[1] / 255; bl = bl * tint[2] / 255; }
      for (int i = 0; i < pc.P.length; i++) {
        double[][] q = pc.P[i], Q = new double[q.length][]; for (int k = 0; k < q.length; k++) Q[k] = new double[] { ox + exx * q[k][0] + eyx * q[k][1], oy + exy * q[k][0] + eyy * q[k][1] };
        dr.texTri(Q, pc.tri[i], pc.key, r, g, bl, alpha * pc.alpha, m);
      }
    }
    return true;
  }
  static double[] w(Gfx.Tf tf, double px, double py, double u, double v, double hx, double hy, double upx, double upy) { double x = px + hx * u + upx * v, y = py + hy * u + upy * v; return tf != null ? tf.at(x, y) : new double[] { x, y }; }
}
