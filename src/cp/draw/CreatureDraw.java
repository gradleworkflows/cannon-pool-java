package cp.draw;

import cp.*;

/** The sea creatures as plain silhouettes along their skeleton (cp.Beast): a body of quads with a darker back and a paler belly, fins, and a dark gape when the mouth is open. The sea's front layer tints them with depth.
 *  This is the stand-in until the painted strips are mapped on the same spine. */
public final class CreatureDraw {
  static double[] mix(int[] c, double k) { return new double[] { Math.min(255, c[0] * k), Math.min(255, c[1] * k), Math.min(255, c[2] * k) }; }
  public static void draw(Batch2 top, World S, double cx, double viewW) {
    for (Creatures.Animal a : S.sea.animals) {
      if (a.dead || Math.abs(a.b.x - cx) > viewW / 2 + a.sp.len + 600) continue; body(top, a);
    }
    for (Creatures.Faller f : S.sea.fallers) { if (Math.abs(f.x - cx) > viewW / 2 + 200) continue; double s = Math.max(3, f.size * 0.5); double[][] P = new double[8][]; for (int i = 0; i < 8; i++) P[i] = new double[] { f.x + Math.cos(i * 0.785) * s * 1.3, f.y + Math.sin(i * 0.785) * s * 0.8 }; top.fillConvex(P, 150, 120, 90, 255); }
  }
  static void body(Batch2 top, Creatures.Animal a) {
    Beast b = a.b; int n = b.px.length; double[] d1 = mix(a.sp.rgb, 0.8), d2 = mix(a.sp.rgb, 1.35); int al = (int) (255 * Math.min(1, a.fade));
    double[] hw = new double[n]; for (int i = 0; i < n; i++) hw[i] = Math.max(0.8, b.wid[i] * a.sp.girth * a.sp.len);
    for (Beast.Fin f : b.fins) { if (f.tail) continue; fin(top, f, b, d1, al); }
    for (int i = 0; i + 1 < n; i++) {
      double dx = b.px[i + 1] - b.px[i], dy = b.py[i + 1] - b.py[i], l = Math.hypot(dx, dy); if (l < 1e-6) continue; dx /= l; dy /= l; double nx = -dy * b.facing, ny = dx * b.facing;
      double ax = b.px[i], ay = b.py[i], bx = b.px[i + 1], by = b.py[i + 1], ha = hw[i], hb = hw[i + 1], bel = 0.25;
      top.fillConvex(new double[][] { { ax + nx * ha, ay + ny * ha }, { bx + nx * hb, by + ny * hb }, { bx - nx * hb * bel, by - ny * hb * bel }, { ax - nx * ha * bel, ay - ny * ha * bel } }, d1[0], d1[1], d1[2], al);
      top.fillConvex(new double[][] { { ax - nx * ha * bel, ay - ny * ha * bel }, { bx - nx * hb * bel, by - ny * hb * bel }, { bx - nx * hb, by - ny * hb }, { ax - nx * ha, ay - ny * ha } }, d2[0], d2[1], d2[2], al);
    }
    for (Beast.Fin f : b.fins) if (f.tail) fin(top, f, b, d1, al);
    if (a.mouth > -0.9 && a.sp.cls != Creatures.FISH) {                                           // the gape
      double k = (a.mouth + 1) * 0.5, hx = b.px[0], hy = b.py[0], dx = b.px[0] - b.px[1], dy = b.py[0] - b.py[1], l = Math.max(1e-6, Math.hypot(dx, dy)); dx /= l; dy /= l; double nx = -dy * b.facing, ny = dx * b.facing, w = hw[1] * 0.9 * k, L = hw[1] * 2.2 * k;
      top.fillConvex(new double[][] { { hx - dx * L, hy - dy * L }, { hx + nx * w * 0.2, hy + ny * w * 0.2 }, { hx - nx * w, hy - ny * w } }, 90, 20, 25, al);
    }
  }
  static void fin(Batch2 top, Beast.Fin f, Beast b, double[] c, int al) {
    double dx = f.tip[0] - f.root[0], dy = f.tip[1] - f.root[1], l = Math.max(1e-6, Math.hypot(dx, dy)), nx = -dy / l, ny = dx / l, w = f.width * 0.5 * (f.tail ? f.sq : 1);
    if (f.tail) top.fillConvex(new double[][] { { f.root[0], f.root[1] }, { f.tip[0] + nx * w, f.tip[1] + ny * w }, { f.tip[0] - nx * w, f.tip[1] - ny * w } }, c[0], c[1], c[2], al);
    else top.fillConvex(new double[][] { { f.root[0] + nx * w * 0.3, f.root[1] + ny * w * 0.3 }, { f.tip[0], f.tip[1] }, { f.root[0] - nx * w * 0.3, f.root[1] - ny * w * 0.3 } }, c[0], c[1], c[2], al);
  }
}
