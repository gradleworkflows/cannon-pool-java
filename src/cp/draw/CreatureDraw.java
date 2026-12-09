package cp.draw;

import cp.*;

/** The sea creatures as plain silhouettes along their skeleton (cp.Beast): a body of quads with a darker back and a paler belly, fins, and a dark gape when the mouth is open. The sea's front layer tints them with depth.
 *  This is the stand-in until the painted strips are mapped on the same spine. */
public final class CreatureDraw {
  static double[] mix(int[] c, double k) { return new double[] { Math.min(255, c[0] * k), Math.min(255, c[1] * k), Math.min(255, c[2] * k) }; }
  /** the painted sprite of an animal (baked by tools/bake_animals.py from the real puppet rigs): the nose of the picture sits on the head of the spine, it turns with the heading, mirrors when it faces left and is belly up when dead.
   *  Returns false when there is no picture (the silhouette is drawn instead). */
  static boolean sprite(Batch2 dr, Creatures.Animal a, double k) {
    com.badlogic.gdx.utils.JsonValue j = Art.ANIM.get(a.sp.art); if (j == null) return false; Beast b = a.b;
    String set = (a.mouth > -0.5 && j.get("sets").has("open")) ? "open" : "swim"; if (!j.get("sets").has(set)) return false;
    com.badlogic.gdx.utils.JsonValue st = j.get("sets").get(set); int n = st.getInt("n"), row = st.getInt("row"), cols = j.getInt("cols"), cw = j.getInt("cw"), ch = j.getInt("ch");
    int f = a.dead || a.corpse ? 0 : (int) Math.floor(((b.phase / (2 * Math.PI)) % 1 + 1) % 1 * n) % n; double mag = j.getDouble("mag");
    com.badlogic.gdx.utils.JsonValue nzs = j.get("nose").get("swim"); com.badlogic.gdx.utils.JsonValue nz = nzs.get(Math.min(f, nzs.size - 1)); double nx = nz.getDouble(0), ny = nz.getDouble(1);          // the closed-mouth snout: the jaws open around a fixed head, the anchor must not jump with them double nx = nz.getDouble(0), ny = nz.getDouble(1);
    int col = f % cols, r2 = row + f / cols; double u0 = col * cw, v0 = r2 * ch;
    double sx = mag, sy = mag * (b.facing < 0 ? -1 : 1) * (a.corpse ? -1 : 1), c = Math.cos(b.heading), s = Math.sin(b.heading);
    double[] m = { c * sx, s * sx, -s * sy, c * sy, 0, 0 };                                                    // image px (u, v) -> world: rotate (u*sx, v*sy)
    m[4] = b.x - (m[0] * (u0 + nx) + m[2] * (v0 + ny)); m[5] = b.y - (m[1] * (u0 + nx) + m[3] * (v0 + ny));
    double[][] P = new double[4][]; double[][] Q = { { u0, v0 }, { u0 + cw, v0 }, { u0 + cw, v0 + ch }, { u0, v0 + ch } };
    for (int i = 0; i < 4; i++) P[i] = new double[] { m[0] * Q[i][0] + m[2] * Q[i][1] + m[4], m[1] * Q[i][0] + m[3] * Q[i][1] + m[5] };
    dr.tex(P, "an:" + a.sp.art, 255 * k, 255 * k, 255 * k, 255 * Math.min(1, a.fade), m); return true;
  }
  /** lane 1 (front) goes into top, drawn over the ships; lane 0 (the sea behind the ships) into back, drawn before them and a little darker */
  public static void draw(Batch2 top, Batch2 back, World S, double cx, double viewW) {
    for (Creatures.Animal a : S.sea.animals) {
      if (a.dead || Math.abs(a.b.x - cx) > viewW / 2 + a.sp.len + 600) continue;
      boolean front = a.front(); Batch2 dr = front ? top : back; double k = front ? 1 : 0.78;
      if (!sprite(dr, a, k)) body(dr, a);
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
