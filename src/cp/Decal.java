package cp;

import java.util.*;
import java.util.regex.*;

/** A picture for a gun barrel, kept as vectors: closed outlines (filled, even-odd) and open lines with a width. It comes from an SVG file, or from an image that is traced into outlines;
 *  either way it is the same thing afterwards, so it can be scaled, wrapped round the barrel and cut into the metal (engraved) or raised from it (embossed).
 *  Coordinates of the shapes are in picture units: the picture is 1 wide and `asp` high. */
public final class Decal {
  public String name = "picture";
  public final ArrayList<double[]> rings = new ArrayList<>();      // closed outlines: x0, y0, x1, y1, ...
  public final ArrayList<double[]> lines = new ArrayList<>();      // open lines: width, x0, y0, x1, y1, ...
  public double asp = 1;                                           // height / width of the picture
  // where it sits on the barrel
  public double x = 20;                                            // along the barrel from the breech, game px (the middle of the picture)
  public double ang = 0;                                           // around the barrel, degrees: 0 faces the viewer, + turns it down, - up (the barrel is round, so the picture bends and narrows toward the edge)
  public double w = 12;                                            // the width of the picture on the barrel, game px
  public double rot = 0;                                           // turned on the barrel, degrees
  public boolean emboss = false;                                   // false: engraved into the metal; true: raised out of it
  public double depth = 0.5;                                       // 0..1, how deep or how high

  public static final int MAX_DECALS = 8, MAX_RINGS = 400, MAX_PTS = 6000;

  public Decal copy() { Decal d = new Decal(); d.name = name; d.asp = asp; d.x = x; d.ang = ang; d.w = w; d.rot = rot; d.emboss = emboss; d.depth = depth; for (double[] r : rings) d.rings.add(r.clone()); for (double[] l : lines) d.lines.add(l.clone()); return d; }
  public int points() { int n = 0; for (double[] r : rings) n += r.length / 2; for (double[] l : lines) n += (l.length - 1) / 2; return n; }

  // ------------------------------------------------------------------------------------------------ the mask: the picture as coverage 0..1 on a grid
  transient float[] mask; transient int mw, mh;
  public void dirty() { mask = null; }
  /** coverage of the picture on a grid of up to `res` cells on the long side */
  public float[] mask(int res) {
    if (mask != null && Math.max(mw, mh) == res) return mask;
    int W = asp <= 1 ? res : (int) Math.max(4, Math.round(res / asp)), H = asp <= 1 ? (int) Math.max(4, Math.round(res * asp)) : res; mw = W; mh = H; float[] m = new float[W * H]; int SS = 4;
    float[] acc = new float[W]; ArrayList<double[]> cr = new ArrayList<>();
    for (int j = 0; j < H; j++) {
      Arrays.fill(acc, 0);
      for (int s = 0; s < SS; s++) {
        double py = (j + (s + 0.5) / SS) / W; cr.clear();            // picture units: x = i / W, y = j / W (a cell is square)
        for (double[] r : rings) { int n = r.length / 2; for (int k = 0; k < n; k++) { double x1 = r[2 * k], y1 = r[2 * k + 1], x2 = r[2 * ((k + 1) % n)], y2 = r[2 * ((k + 1) % n) + 1]; if ((y1 <= py) != (y2 <= py)) cr.add(new double[] { x1 + (py - y1) / (y2 - y1) * (x2 - x1) }); } }
        if (cr.size() < 2) continue; double[] xs = new double[cr.size()]; for (int k = 0; k < xs.length; k++) xs[k] = cr.get(k)[0] * W; Arrays.sort(xs);
        for (int k = 0; k + 1 < xs.length; k += 2) { double a = Math.max(0, xs[k]), b = Math.min(W, xs[k + 1]); if (b <= a) continue; int ia = (int) a, ib = (int) b; if (ia == ib) acc[ia] += (float) (b - a); else { acc[ia] += (float) (ia + 1 - a); for (int i = ia + 1; i < ib; i++) acc[i] += 1; if (ib < W) acc[ib] += (float) (b - ib); } }
      }
      for (int i = 0; i < W; i++) m[j * W + i] = Math.min(1, acc[i] / SS);
    }
    for (double[] l : lines) { double hw = l[0] / 2 * W; for (int k = 1; k + 3 < l.length; k += 2) stamp(m, W, H, l[k] * W, l[k + 1] * W, l[k + 2] * W, l[k + 3] * W, hw); }
    mask = m; return m;
  }
  static void stamp(float[] m, int W, int H, double x1, double y1, double x2, double y2, double hw) {
    int i0 = (int) Math.max(0, Math.floor(Math.min(x1, x2) - hw - 1)), i1 = (int) Math.min(W - 1, Math.ceil(Math.max(x1, x2) + hw + 1)), j0 = (int) Math.max(0, Math.floor(Math.min(y1, y2) - hw - 1)), j1 = (int) Math.min(H - 1, Math.ceil(Math.max(y1, y2) + hw + 1));
    double dx = x2 - x1, dy = y2 - y1, l2 = Math.max(1e-9, dx * dx + dy * dy);
    for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) { double px = i + 0.5 - x1, py = j + 0.5 - y1, t = Math.max(0, Math.min(1, (px * dx + py * dy) / l2)), ex = px - t * dx, ey = py - t * dy, d = Math.sqrt(ex * ex + ey * ey); float c = (float) Math.max(0, Math.min(1, hw - d + 0.5)); if (c > m[j * W + i]) m[j * W + i] = c; }
  }
  /** bilinear coverage at picture position (u, v) in 0..1 x 0..1 (0 outside) */
  public float at(float[] m, double u, double v) {
    double fx = u * mw - 0.5, fy = v * mh - 0.5; int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy); double tx = fx - x0, ty = fy - y0; double a = c(m, x0, y0), b = c(m, x0 + 1, y0), c = c(m, x0, y0 + 1), d = c(m, x0 + 1, y0 + 1);
    return (float) ((a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * ty);
  }
  float c(float[] m, int x, int y) { return x < 0 || y < 0 || x >= mw || y >= mh ? 0 : m[y * mw + x]; }

  // ------------------------------------------------------------------------------------------------ saving
  public Map<String, Object> toMap() {
    Map<String, Object> o = new LinkedHashMap<>(); o.put("name", name); o.put("asp", asp); o.put("x", x); o.put("ang", ang); o.put("w", w); o.put("rot", rot); o.put("emboss", emboss ? 1.0 : 0.0); o.put("depth", depth);
    ArrayList<Object> rs = new ArrayList<>(); for (double[] r : rings) { ArrayList<Object> q = new ArrayList<>(); for (double v : r) q.add(Math.round(v * 2000) / 2000.0); rs.add(q); } o.put("rings", rs);
    ArrayList<Object> ls = new ArrayList<>(); for (double[] r : lines) { ArrayList<Object> q = new ArrayList<>(); for (double v : r) q.add(Math.round(v * 2000) / 2000.0); ls.add(q); } o.put("lines", ls); return o;
  }
  public static Decal fromMap(Map<String, Object> m) {
    if (m == null) return null; Decal d = new Decal(); d.name = m.get("name") instanceof String ? (String) m.get("name") : "picture"; d.asp = cp.yard.Js.n(m, "asp", 1); d.x = cp.yard.Js.n(m, "x", 20); d.ang = cp.yard.Js.n(m, "ang", 0); d.w = cp.yard.Js.n(m, "w", 12); d.rot = cp.yard.Js.n(m, "rot", 0);
    d.emboss = cp.yard.Js.n(m, "emboss", 0) > 0.5; d.depth = cp.yard.Js.n(m, "depth", 0.5);
    for (Object o : cp.yard.Js.L(m.get("rings")) == null ? new ArrayList<Object>() : cp.yard.Js.L(m.get("rings"))) { List<Object> q = cp.yard.Js.L(o); if (q == null || q.size() < 6) continue; double[] r = new double[q.size() & ~1]; for (int i = 0; i < r.length; i++) r[i] = cp.yard.Js.n(q.get(i), 0); d.rings.add(r); }
    for (Object o : cp.yard.Js.L(m.get("lines")) == null ? new ArrayList<Object>() : cp.yard.Js.L(m.get("lines"))) { List<Object> q = cp.yard.Js.L(o); if (q == null || q.size() < 5) continue; double[] r = new double[q.size() % 2 == 1 ? q.size() : q.size() - 1]; for (int i = 0; i < r.length; i++) r[i] = cp.yard.Js.n(q.get(i), 0); d.lines.add(r); }
    return d.rings.isEmpty() && d.lines.isEmpty() ? null : d;
  }
  /** the picture as SVG text (what an imported image was turned into) */
  public String toSvg() {
    StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 1 %.4f\"><path fill-rule=\"evenodd\" d=\"", asp));
    for (double[] r : rings) { for (int i = 0; i + 1 < r.length; i += 2) b.append(i == 0 ? "M" : "L").append(String.format(Locale.ROOT, "%.4f %.4f ", r[i], r[i + 1])); b.append("Z "); }
    b.append("\"/>"); for (double[] l : lines) { b.append(String.format(Locale.ROOT, "<polyline fill=\"none\" stroke=\"black\" stroke-width=\"%.4f\" points=\"", l[0])); for (int i = 1; i + 1 < l.length; i += 2) b.append(String.format(Locale.ROOT, "%.4f,%.4f ", l[i], l[i + 1])); b.append("\"/>"); }
    return b.append("</svg>").toString();
  }

  // ------------------------------------------------------------------------------------------------ SVG
  /** read an SVG: paths (all commands), rects, circles, ellipses, lines, polygons and polylines, with transforms, fill and stroke. Null if there is nothing to draw. */
  public static Decal fromSvg(String svg, String name) {
    Decal d = new Decal(); d.name = name; ArrayList<double[]> ringsIn = new ArrayList<>(), linesIn = new ArrayList<>(); ArrayDeque<double[]> stack = new ArrayDeque<>(); stack.push(new double[] { 1, 0, 0, 1, 0, 0 }); ArrayDeque<String[]> styles = new ArrayDeque<>(); styles.push(new String[] { null, null, null });
    Matcher tag = Pattern.compile("<\\s*(/?)\\s*([a-zA-Z][\\w:-]*)([^>]*?)(/?)\\s*>", Pattern.DOTALL).matcher(svg.replaceAll("(?s)<!--.*?-->", "")); int skip = 0; ArrayDeque<Boolean> skipStack = new ArrayDeque<>();
    double[] vb = null; Matcher vm = Pattern.compile("viewBox\\s*=\\s*\"([^\"]*)\"").matcher(svg); if (vm.find()) { double[] v = nums(vm.group(1)); if (v.length >= 4) vb = v; }
    while (tag.find()) {
      boolean close = !tag.group(1).isEmpty(), self = !tag.group(4).isEmpty(); String nm = tag.group(2).toLowerCase(); Map<String, String> at = attrs(tag.group(3));
      if (close) { if (nm.equals("g") || nm.equals("svg") || nm.equals("a") || nm.equals("switch")) { if (stack.size() > 1) { stack.pop(); styles.pop(); } } else if (nm.equals("defs") || nm.equals("clippath") || nm.equals("mask") || nm.equals("symbol") || nm.equals("pattern") || nm.equals("marker") || nm.equals("lineargradient") || nm.equals("radialgradient") || nm.equals("style") || nm.equals("title") || nm.equals("desc") || nm.equals("metadata")) skip = Math.max(0, skip - 1); continue; }
      if (nm.equals("defs") || nm.equals("clippath") || nm.equals("mask") || nm.equals("symbol") || nm.equals("pattern") || nm.equals("marker") || nm.equals("lineargradient") || nm.equals("radialgradient") || nm.equals("style") || nm.equals("title") || nm.equals("desc") || nm.equals("metadata")) { if (!self) skip++; continue; }
      if (skip > 0) continue;
      double[] M = stack.peek(); String[] st = styles.peek().clone(); String sty = at.get("style"); if (sty != null) for (String kv : sty.split(";")) { int c = kv.indexOf(':'); if (c > 0) at.put(kv.substring(0, c).trim(), kv.substring(c + 1).trim()); }
      if (at.get("fill") != null) st[0] = at.get("fill"); if (at.get("stroke") != null) st[1] = at.get("stroke"); if (at.get("stroke-width") != null) st[2] = at.get("stroke-width");
      if (at.get("transform") != null) M = mul(M, transform(at.get("transform")));
      if (nm.equals("g") || nm.equals("svg") || nm.equals("a") || nm.equals("switch")) { if (!self) { stack.push(M); styles.push(st); } continue; }
      String fill = st[0] == null ? "#000" : st[0], stroke = st[1] == null ? "none" : st[1]; double sw = st[2] == null ? 1 : parse(st[2], 1); boolean doFill = !fill.equals("none") && !paper(fill) && !fill.startsWith("url"), doStroke = !stroke.equals("none") && !paper(stroke) && !stroke.startsWith("url") && sw > 0;
      if ("0".equals(at.get("fill-opacity")) ) doFill = false; if ("none".equals(at.get("display"))) continue;
      ArrayList<double[]> polys = new ArrayList<>(); ArrayList<Boolean> closed = new ArrayList<>();
      switch (nm) {
        case "path": path(at.get("d"), polys, closed); break;
        case "rect": { double x = parse(at.get("x"), 0), y = parse(at.get("y"), 0), w = parse(at.get("width"), 0), h = parse(at.get("height"), 0); if (w > 0 && h > 0) { polys.add(new double[] { x, y, x + w, y, x + w, y + h, x, y + h }); closed.add(true); } break; }
        case "circle": { double cx = parse(at.get("cx"), 0), cy = parse(at.get("cy"), 0), r = parse(at.get("r"), 0); if (r > 0) { polys.add(ell(cx, cy, r, r)); closed.add(true); } break; }
        case "ellipse": { double cx = parse(at.get("cx"), 0), cy = parse(at.get("cy"), 0), rx = parse(at.get("rx"), 0), ry = parse(at.get("ry"), 0); if (rx > 0 && ry > 0) { polys.add(ell(cx, cy, rx, ry)); closed.add(true); } break; }
        case "line": { polys.add(new double[] { parse(at.get("x1"), 0), parse(at.get("y1"), 0), parse(at.get("x2"), 0), parse(at.get("y2"), 0) }); closed.add(false); break; }
        case "polygon": case "polyline": { double[] p = nums(at.getOrDefault("points", "")); if (p.length >= 4) { polys.add(Arrays.copyOf(p, p.length & ~1)); closed.add(nm.equals("polygon")); } break; }
        default: break;
      }
      double sc = Math.sqrt(Math.abs(M[0] * M[3] - M[1] * M[2]));
      for (int i = 0; i < polys.size(); i++) {
        double[] p = polys.get(i).clone(); for (int k = 0; k + 1 < p.length; k += 2) { double px = p[k], py = p[k + 1]; p[k] = M[0] * px + M[2] * py + M[4]; p[k + 1] = M[1] * px + M[3] * py + M[5]; }
        if (closed.get(i) && doFill && p.length >= 6) ringsIn.add(p);
        if (doStroke) { double[] l = new double[p.length + 1 + (closed.get(i) ? 2 : 0)]; l[0] = sw * sc; System.arraycopy(p, 0, l, 1, p.length); if (closed.get(i)) { l[l.length - 2] = p[0]; l[l.length - 1] = p[1]; } linesIn.add(l); }
      }
    }
    if (ringsIn.isEmpty() && linesIn.isEmpty()) return null;
    double x0 = 1e18, y0 = 1e18, x1 = -1e18, y1 = -1e18;
    for (double[] r : ringsIn) for (int k = 0; k + 1 < r.length; k += 2) { x0 = Math.min(x0, r[k]); x1 = Math.max(x1, r[k]); y0 = Math.min(y0, r[k + 1]); y1 = Math.max(y1, r[k + 1]); }
    for (double[] l : linesIn) for (int k = 1; k + 1 < l.length; k += 2) { x0 = Math.min(x0, l[k] - l[0] / 2); x1 = Math.max(x1, l[k] + l[0] / 2); y0 = Math.min(y0, l[k + 1] - l[0] / 2); y1 = Math.max(y1, l[k + 1] + l[0] / 2); }
    double bw = Math.max(1e-9, x1 - x0), bh = Math.max(1e-9, y1 - y0); if (bw < 1e-6 && bh < 1e-6) return null; double k = 1 / Math.max(bw, bh * 0.05);       // a picture much wider than tall is still sized by its width
    d.asp = bh / bw; if (d.asp > 8) { d.asp = 8; } if (d.asp < 0.05) d.asp = 0.05;
    int pts = 0; for (double[] r : ringsIn) { if (d.rings.size() >= MAX_RINGS || pts > MAX_PTS) break; double[] q = new double[r.length]; for (int i = 0; i + 1 < r.length; i += 2) { q[i] = (r[i] - x0) / bw; q[i + 1] = (r[i + 1] - y0) / bw; } d.rings.add(simplify(q, 0.0008)); pts += q.length / 2; }
    for (double[] l : linesIn) { if (d.lines.size() >= MAX_RINGS || pts > MAX_PTS) break; double[] q = new double[l.length]; q[0] = l[0] / bw; for (int i = 1; i + 1 < l.length; i += 2) { q[i] = (l[i] - x0) / bw; q[i + 1] = (l[i + 1] - y0) / bw; } d.lines.add(q); pts += l.length / 2; }
    return d.rings.isEmpty() && d.lines.isEmpty() ? null : d;
  }
  static boolean paper(String c) { String s = c.trim().toLowerCase(); if (s.equals("white") || s.equals("#fff") || s.equals("#ffffff") || s.equals("#fefefe")) return true; Matcher m = Pattern.compile("rgb\\(\\s*(\\d+)[ ,]+(\\d+)[ ,]+(\\d+)").matcher(s); if (m.find()) return Integer.parseInt(m.group(1)) > 240 && Integer.parseInt(m.group(2)) > 240 && Integer.parseInt(m.group(3)) > 240; return false; }
  static double[] ell(double cx, double cy, double rx, double ry) { int n = (int) Math.max(24, Math.min(96, (rx + ry))); double[] p = new double[n * 2]; for (int i = 0; i < n; i++) { double a = 2 * Math.PI * i / n; p[2 * i] = cx + Math.cos(a) * rx; p[2 * i + 1] = cy + Math.sin(a) * ry; } return p; }
  static Map<String, String> attrs(String s) { Map<String, String> m = new HashMap<>(); Matcher a = Pattern.compile("([a-zA-Z_:][\\w:.-]*)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", Pattern.DOTALL).matcher(s); while (a.find()) m.put(a.group(1), a.group(2) != null ? a.group(2) : a.group(3)); return m; }
  static double parse(String s, double def) { if (s == null) return def; Matcher m = Pattern.compile("^\\s*([-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?)").matcher(s); return m.find() ? Double.parseDouble(m.group(1)) : def; }
  static double[] nums(String s) { Matcher m = Pattern.compile("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?").matcher(s); ArrayList<Double> l = new ArrayList<>(); while (m.find()) l.add(Double.parseDouble(m.group())); double[] r = new double[l.size()]; for (int i = 0; i < r.length; i++) r[i] = l.get(i); return r; }
  static double[] mul(double[] a, double[] b) { return new double[] { a[0] * b[0] + a[2] * b[1], a[1] * b[0] + a[3] * b[1], a[0] * b[2] + a[2] * b[3], a[1] * b[2] + a[3] * b[3], a[0] * b[4] + a[2] * b[5] + a[4], a[1] * b[4] + a[3] * b[5] + a[5] }; }
  static double[] transform(String t) {
    double[] M = { 1, 0, 0, 1, 0, 0 }; Matcher m = Pattern.compile("(matrix|translate|scale|rotate|skewX|skewY)\\s*\\(([^)]*)\\)").matcher(t);
    while (m.find()) { double[] n = nums(m.group(2)), T = { 1, 0, 0, 1, 0, 0 };
      switch (m.group(1)) {
        case "matrix": if (n.length >= 6) T = new double[] { n[0], n[1], n[2], n[3], n[4], n[5] }; break;
        case "translate": T[4] = n.length > 0 ? n[0] : 0; T[5] = n.length > 1 ? n[1] : 0; break;
        case "scale": T[0] = n.length > 0 ? n[0] : 1; T[3] = n.length > 1 ? n[1] : T[0]; break;
        case "rotate": { double a = Math.toRadians(n.length > 0 ? n[0] : 0), c = Math.cos(a), s = Math.sin(a); T = new double[] { c, s, -s, c, 0, 0 }; if (n.length >= 3) T = mul(mul(new double[] { 1, 0, 0, 1, n[1], n[2] }, T), new double[] { 1, 0, 0, 1, -n[1], -n[2] }); break; }
        case "skewX": T[2] = Math.tan(Math.toRadians(n.length > 0 ? n[0] : 0)); break;
        case "skewY": T[1] = Math.tan(Math.toRadians(n.length > 0 ? n[0] : 0)); break;
      }
      M = mul(M, T); }
    return M;
  }
  /** a path's d: every command, curves flattened into short lines; each subpath is a polygon, closed or not */
  static void path(String d, ArrayList<double[]> polys, ArrayList<Boolean> closed) {
    if (d == null) return; int n = d.length(), p = 0; ArrayList<Double> cur = new ArrayList<>(); double x = 0, y = 0, sx = 0, sy = 0, lcx = 0, lcy = 0; char cmd = 0, prev = 0;
    while (true) {
      while (p < n && (Character.isWhitespace(d.charAt(p)) || d.charAt(p) == ',')) p++; if (p >= n) break;
      char c = d.charAt(p); if (Character.isLetter(c)) { cmd = c; p++; } else if (cmd == 0) break;
      boolean rel = Character.isLowerCase(cmd); char C = Character.toUpperCase(cmd); int need = C == 'M' || C == 'L' || C == 'T' ? 2 : C == 'H' || C == 'V' ? 1 : C == 'C' ? 6 : C == 'S' || C == 'Q' ? 4 : C == 'A' ? 7 : 0;
      if (C == 'Z') { if (cur.size() >= 4) flush(cur, polys, closed, true); x = sx; y = sy; cur = new ArrayList<>(); cur.add(x); cur.add(y); prev = 'Z'; cmd = 0; continue; }
      if (need == 0) break; double[] a = new double[need];
      for (int k = 0; k < need; k++) { while (p < n && (Character.isWhitespace(d.charAt(p)) || d.charAt(p) == ',')) p++;
        if (C == 'A' && (k == 3 || k == 4) && p < n && (d.charAt(p) == '0' || d.charAt(p) == '1')) { a[k] = d.charAt(p) - '0'; p++; continue; }
        Matcher m = NUM.matcher(d); m.region(p, n); if (!m.lookingAt()) return; a[k] = Double.parseDouble(m.group()); p = m.end(); }
      double ox = x, oy = y;
      switch (C) {
        case 'M': { x = a[0] + (rel ? ox : 0); y = a[1] + (rel ? oy : 0); if (cur.size() >= 4) flush(cur, polys, closed, false); cur = new ArrayList<>(); cur.add(x); cur.add(y); sx = x; sy = y; cmd = rel ? 'l' : 'L'; break; }
        case 'L': x = a[0] + (rel ? ox : 0); y = a[1] + (rel ? oy : 0); cur.add(x); cur.add(y); break;
        case 'H': x = a[0] + (rel ? ox : 0); cur.add(x); cur.add(y); break;
        case 'V': y = a[0] + (rel ? oy : 0); cur.add(x); cur.add(y); break;
        case 'C': { double x1 = a[0] + (rel ? ox : 0), y1 = a[1] + (rel ? oy : 0), x2 = a[2] + (rel ? ox : 0), y2 = a[3] + (rel ? oy : 0), x3 = a[4] + (rel ? ox : 0), y3 = a[5] + (rel ? oy : 0); cubic(cur, ox, oy, x1, y1, x2, y2, x3, y3); lcx = x2; lcy = y2; x = x3; y = y3; break; }
        case 'S': { double x1 = (prev == 'C' || prev == 'S') ? 2 * ox - lcx : ox, y1 = (prev == 'C' || prev == 'S') ? 2 * oy - lcy : oy, x2 = a[0] + (rel ? ox : 0), y2 = a[1] + (rel ? oy : 0), x3 = a[2] + (rel ? ox : 0), y3 = a[3] + (rel ? oy : 0); cubic(cur, ox, oy, x1, y1, x2, y2, x3, y3); lcx = x2; lcy = y2; x = x3; y = y3; break; }
        case 'Q': { double x1 = a[0] + (rel ? ox : 0), y1 = a[1] + (rel ? oy : 0), x2 = a[2] + (rel ? ox : 0), y2 = a[3] + (rel ? oy : 0); cubic(cur, ox, oy, ox + 2.0 / 3 * (x1 - ox), oy + 2.0 / 3 * (y1 - oy), x2 + 2.0 / 3 * (x1 - x2), y2 + 2.0 / 3 * (y1 - y2), x2, y2); lcx = x1; lcy = y1; x = x2; y = y2; break; }
        case 'T': { double x1 = (prev == 'Q' || prev == 'T') ? 2 * ox - lcx : ox, y1 = (prev == 'Q' || prev == 'T') ? 2 * oy - lcy : oy, x2 = a[0] + (rel ? ox : 0), y2 = a[1] + (rel ? oy : 0); cubic(cur, ox, oy, ox + 2.0 / 3 * (x1 - ox), oy + 2.0 / 3 * (y1 - oy), x2 + 2.0 / 3 * (x1 - x2), y2 + 2.0 / 3 * (y1 - y2), x2, y2); lcx = x1; lcy = y1; x = x2; y = y2; break; }
        case 'A': { double ex = a[5] + (rel ? ox : 0), ey = a[6] + (rel ? oy : 0); arc(cur, ox, oy, a[0], a[1], a[2], a[3] != 0, a[4] != 0, ex, ey); x = ex; y = ey; break; }
        default: break;
      }
      prev = C; if (cur.size() > 200000) break;
    }
    if (cur.size() >= 4) flush(cur, polys, closed, false);
  }
  static final Pattern NUM = Pattern.compile("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?");
  static void flush(ArrayList<Double> cur, ArrayList<double[]> polys, ArrayList<Boolean> closed, boolean cl) { double[] p = new double[cur.size()]; for (int i = 0; i < p.length; i++) p[i] = cur.get(i); polys.add(p); closed.add(cl); }
  static void cubic(ArrayList<Double> out, double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3) {
    double len = Math.hypot(x1 - x0, y1 - y0) + Math.hypot(x2 - x1, y2 - y1) + Math.hypot(x3 - x2, y3 - y2); int n = (int) Math.max(6, Math.min(40, len / 3 + 6));
    for (int i = 1; i <= n; i++) { double t = i / (double) n, u = 1 - t; out.add(u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3); out.add(u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3); }
  }
  static void arc(ArrayList<Double> out, double x1, double y1, double rx, double ry, double phi, boolean large, boolean sweep, double x2, double y2) {
    if (rx == 0 || ry == 0 || (x1 == x2 && y1 == y2)) { out.add(x2); out.add(y2); return; } rx = Math.abs(rx); ry = Math.abs(ry); double ph = Math.toRadians(phi), c = Math.cos(ph), s = Math.sin(ph), dx = (x1 - x2) / 2, dy = (y1 - y2) / 2, xp = c * dx + s * dy, yp = -s * dx + c * dy;
    double lam = xp * xp / (rx * rx) + yp * yp / (ry * ry); if (lam > 1) { double q = Math.sqrt(lam); rx *= q; ry *= q; }
    double num = rx * rx * ry * ry - rx * rx * yp * yp - ry * ry * xp * xp, den = rx * rx * yp * yp + ry * ry * xp * xp, co = Math.sqrt(Math.max(0, num / Math.max(1e-12, den))) * (large == sweep ? -1 : 1), cxp = co * rx * yp / ry, cyp = -co * ry * xp / rx;
    double cx = c * cxp - s * cyp + (x1 + x2) / 2, cy = s * cxp + c * cyp + (y1 + y2) / 2, a1 = Math.atan2((yp - cyp) / ry, (xp - cxp) / rx), a2 = Math.atan2((-yp - cyp) / ry, (-xp - cxp) / rx), da = a2 - a1;
    if (sweep && da < 0) da += 2 * Math.PI; else if (!sweep && da > 0) da -= 2 * Math.PI; int n = (int) Math.max(8, Math.min(64, Math.abs(da) * Math.max(rx, ry) / 3 + 8));
    for (int i = 1; i <= n; i++) { double a = a1 + da * i / n; out.add(cx + rx * Math.cos(a) * c - ry * Math.sin(a) * s); out.add(cy + rx * Math.cos(a) * s + ry * Math.sin(a) * c); }
  }
  /** Douglas-Peucker on a closed ring (eps in picture units) */
  static double[] simplify(double[] r, double eps) {
    int n = r.length / 2; if (n < 8) return r; boolean[] keep = new boolean[n]; keep[0] = true; int far = 0; double bd = -1; for (int i = 1; i < n; i++) { double d = Math.hypot(r[2 * i] - r[0], r[2 * i + 1] - r[1]); if (d > bd) { bd = d; far = i; } } keep[far] = true;
    dp(r, 0, far, eps, keep); dp2(r, far, n, eps, keep); int c = 0; for (boolean k : keep) if (k) c++; if (c < 3) return r; double[] o = new double[c * 2]; int j = 0; for (int i = 0; i < n; i++) if (keep[i]) { o[j++] = r[2 * i]; o[j++] = r[2 * i + 1]; } return o;
  }
  static void dp(double[] r, int a, int b, double eps, boolean[] keep) { if (b - a < 2) return; double bd = -1; int bi = a; for (int i = a + 1; i < b; i++) { double d = dist(r, i, a, b); if (d > bd) { bd = d; bi = i; } } if (bd > eps) { keep[bi] = true; dp(r, a, bi, eps, keep); dp(r, bi, b, eps, keep); } }
  static void dp2(double[] r, int a, int n, double eps, boolean[] keep) { if (n - a < 2) return; double bd = -1; int bi = a; for (int i = a + 1; i < n; i++) { double d = dist2(r, i, a, 0); if (d > bd) { bd = d; bi = i; } } if (bd > eps) { keep[bi] = true; dp(r, a, bi, eps, keep); dp2(r, bi, n, eps, keep); } }
  static double dist(double[] r, int i, int a, int b) { return seg(r[2 * i], r[2 * i + 1], r[2 * a], r[2 * a + 1], r[2 * b], r[2 * b + 1]); }
  static double dist2(double[] r, int i, int a, int b) { return seg(r[2 * i], r[2 * i + 1], r[2 * a], r[2 * a + 1], r[2 * b], r[2 * b + 1]); }
  static double seg(double px, double py, double ax, double ay, double bx, double by) { double dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy; if (l2 < 1e-18) return Math.hypot(px - ax, py - ay); double t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / l2)); return Math.hypot(px - ax - t * dx, py - ay - t * dy); }

  // ------------------------------------------------------------------------------------------------ images: traced into outlines
  /** trace a picture (argb pixels, w x h) into outlines: the darker (or the opaque) part becomes the shape. Null if nothing is there. */
  public static Decal fromImage(int[] argb, int w, int h, String name) {
    if (w < 2 || h < 2 || argb.length < w * h) return null;
    int max = 200; double sc = Math.min(1.0, max / (double) Math.max(w, h)); int W = Math.max(2, (int) Math.round(w * sc)), H = Math.max(2, (int) Math.round(h * sc)); float[] lum = new float[W * H], alp = new float[W * H];
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {                       // box average down to the working size
      int x0 = (int) (i / sc), x1 = Math.max(x0 + 1, Math.min(w, (int) ((i + 1) / sc))), y0 = (int) (j / sc), y1 = Math.max(y0 + 1, Math.min(h, (int) ((j + 1) / sc))); double sl = 0, sa = 0; int c = 0;
      for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) { int p = argb[y * w + x]; double a = ((p >>> 24) & 255) / 255.0; double l = (0.299 * ((p >> 16) & 255) + 0.587 * ((p >> 8) & 255) + 0.114 * (p & 255)); sl += l * a + 255 * (1 - a); sa += a; c++; }
      lum[j * W + i] = (float) (sl / c); alp[j * W + i] = (float) (sa / c); }
    boolean hasAlpha = false; int clear = 0; for (float a : alp) if (a < 0.5f) clear++; hasAlpha = clear > W * H * 0.04 && clear < W * H * 0.97;
    float[] f = new float[W * H];
    if (hasAlpha) for (int i = 0; i < f.length; i++) f[i] = alp[i];                    // a cut-out picture: its opaque part is the shape
    else {                                                                           // otherwise a threshold (Otsu); the smaller side is the shape
      int[] hist = new int[256]; for (float l : lum) hist[Math.max(0, Math.min(255, (int) l))]++; double tot = lum.length, sumAll = 0; for (int i = 0; i < 256; i++) sumAll += i * hist[i]; double wB = 0, sB = 0, best = -1; int thr = 128;
      for (int t = 0; t < 256; t++) { wB += hist[t]; if (wB == 0) continue; double wF = tot - wB; if (wF == 0) break; sB += t * hist[t]; double mB = sB / wB, mF = (sumAll - sB) / wF, v = wB * wF * (mB - mF) * (mB - mF); if (v > best) { best = v; thr = t; } }
      int dark = 0; for (float l : lum) if (l <= thr) dark++; boolean darkShape = dark <= lum.length / 2; for (int i = 0; i < f.length; i++) { double d = (lum[i] - (thr + 0.5)) / 12.0; f[i] = (float) Math.max(0, Math.min(1, 0.5 + (darkShape ? -d : d))); }
    }
    // a little blur to take the stair-steps out, a border of empty cells so every outline closes
    int PW = W + 2, PH = H + 2; float[] g = new float[PW * PH]; for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) g[(j + 1) * PW + i + 1] = f[j * W + i]; float[] b = new float[PW * PH];
    for (int j = 0; j < PH; j++) for (int i = 0; i < PW; i++) { float s = 0, k = 0; for (int dj = -1; dj <= 1; dj++) for (int di = -1; di <= 1; di++) { int x = i + di, y = j + dj; if (x < 0 || y < 0 || x >= PW || y >= PH) { k += (di == 0 || dj == 0) ? 2 : 1; continue; } float wgt = (di == 0 || dj == 0) ? 2 : 1; s += g[y * PW + x] * wgt; k += wgt; } b[j * PW + i] = s / k; }
    ArrayList<double[]> rs = contours(b, PW, PH, 0.5f); Decal d = new Decal(); d.name = name; d.asp = H / (double) W;
    for (double[] r : rs) {
      int n = r.length / 2; if (n < 4) continue; double area = 0; for (int i = 0; i < n; i++) { int j = (i + 1) % n; area += r[2 * i] * r[2 * j + 1] - r[2 * j] * r[2 * i + 1]; } if (Math.abs(area) / 2 < 5) continue;       // specks
      double[] q = new double[r.length]; for (int i = 0; i < n; i++) { q[2 * i] = (r[2 * i] - 1) / W; q[2 * i + 1] = (r[2 * i + 1] - 1) / W; }
      double[] s = simplify(q, 0.0035); if (s.length >= 6) d.rings.add(s); if (d.rings.size() >= MAX_RINGS) break; }
    return d.rings.isEmpty() ? null : d;
  }
  /** marching squares on a scalar field: the closed outlines of where it is above `lv` (points in cell units) */
  static ArrayList<double[]> contours(float[] f, int W, int H, float lv) {
    // edge ids: horizontal edge (i, j)-(i+1, j) = 2 * (j * W + i); vertical edge (i, j)-(i, j+1) = 2 * (j * W + i) + 1
    HashMap<Integer, int[]> link = new HashMap<>(); ArrayList<int[]> segs = new ArrayList<>();
    for (int j = 0; j + 1 < H; j++) for (int i = 0; i + 1 < W; i++) {
      float a = f[j * W + i], bb = f[j * W + i + 1], c = f[(j + 1) * W + i + 1], d = f[(j + 1) * W + i]; int cs = (a > lv ? 1 : 0) | (bb > lv ? 2 : 0) | (c > lv ? 4 : 0) | (d > lv ? 8 : 0); if (cs == 0 || cs == 15) continue;
      int top = 2 * (j * W + i), right = 2 * (j * W + i + 1) + 1, bottom = 2 * ((j + 1) * W + i), left = 2 * (j * W + i) + 1; boolean ctr = (a + bb + c + d) / 4 > lv;
      int[][] pairs;
      switch (cs) { case 1: case 14: pairs = new int[][] { { left, top } }; break; case 2: case 13: pairs = new int[][] { { top, right } }; break; case 3: case 12: pairs = new int[][] { { left, right } }; break; case 4: case 11: pairs = new int[][] { { right, bottom } }; break;
        case 6: case 9: pairs = new int[][] { { top, bottom } }; break; case 7: case 8: pairs = new int[][] { { left, bottom } }; break; case 5: pairs = ctr ? new int[][] { { left, bottom }, { top, right } } : new int[][] { { left, top }, { right, bottom } }; break;
        default: pairs = ctr ? new int[][] { { left, top }, { right, bottom } } : new int[][] { { left, bottom }, { top, right } }; break; }
      for (int[] p : pairs) { int s = segs.size(); segs.add(p); for (int e : p) { int[] l = link.get(e); if (l == null) link.put(e, new int[] { s, -1 }); else l[1] = s; } }
    }
    boolean[] used = new boolean[segs.size()]; ArrayList<double[]> out = new ArrayList<>();
    for (int s0 = 0; s0 < segs.size(); s0++) {
      if (used[s0]) continue; ArrayList<Integer> edges = new ArrayList<>(); int s = s0, e = segs.get(s0)[0]; edges.add(e); int guard = 0;
      while (guard++ < 200000) { used[s] = true; int[] sg = segs.get(s); int nxt = sg[0] == e ? sg[1] : sg[0]; edges.add(nxt); int[] l = link.get(nxt); int ns = l[0] == s ? l[1] : l[0]; if (ns < 0 || used[ns]) break; s = ns; e = nxt; }
      if (edges.size() < 4) continue; edges.remove(edges.size() - 1); double[] p = new double[edges.size() * 2];
      for (int k = 0; k < edges.size(); k++) { int id = edges.get(k), v = id & 1, cell = id >> 1, ci = cell % W, cj = cell / W; double va = f[cj * W + ci], vb = v == 0 ? f[cj * W + ci + 1] : f[(cj + 1) * W + ci], t = Math.abs(vb - va) < 1e-9 ? 0.5 : (lv - va) / (vb - va); t = Math.max(0, Math.min(1, t)); p[2 * k] = v == 0 ? ci + t : ci; p[2 * k + 1] = v == 0 ? cj : cj + t; }
      out.add(p);
    }
    return out;
  }
}
