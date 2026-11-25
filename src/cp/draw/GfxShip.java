package cp.draw;

import cp.*;
import cp.Body.*;
import cp.Data.*;
import java.util.*;
import static cp.Geo.clamp;
import static cp.draw.Gfx.*;

/** gfx.js: guns, bands, windows, paint and balustrades */
public final class GfxShip {
  static final double RAD = Math.PI / 180;
  public static final class Bnd { public double t; public double[] col; public int pass; public Bnd(double t, double[] col, int pass) { this.t = t; this.col = col; this.pass = pass; } }

  /** how much of its length the next gun shows: a gun that is turning round is foreshortened (set by the caller, read and reset by cannon()) */
  public static double LEN = 1;
  /** seen from inside the whole barrel is shown (outside only the part that peeks out of the port): the trunnion stays at the mount, 40% of the barrel behind it */
  public static boolean FULL;
  /** how far the shell crane of the next Mallet / Rodman is hoisted (0 hook down .. 1 over the muzzle); set by the caller, reset by cannon() */
  public static double CRANE;
  public static String CKEY = "";       // which gun's crane is drawn (its hook swings on its own)
  /** tests: leave the crane out */
  public static boolean NOCRANE;
  /** debug: the muzzle point of the last crane gun drawn (screen) */
  public static double[] MOUTH;
  static final double[] DARK = { 24, 20, 18 }, SOCK = { 50, 50, 54 };
  /** a point of a picture (picture pixels u, v) in the world, the way Gfx.sprite() places that picture */
  static double[] pic(String key, double x, double y, double dx, double dy, boolean mirror, double s, double u, double v) {
    Art.Can A = Art.can(key); double m = mirror ? -1 : 1, el = Jx.hypot(A.mx - A.px, A.my - A.py), ex = m * (A.mx - A.px) / el, ey = (A.my - A.py) / el;
    double th = Math.atan2(dy, dx) - Math.atan2(ey, ex) + Math.toRadians(A.lvl) * m, c = Math.cos(th), sn = Math.sin(th), ix = m * c, iy = m * sn, jx = -sn, jy = c;
    x += (ix * A.ofx + jx * (A.lvdy + A.ofy)) * s; y += (iy * A.ofx + jy * (A.lvdy + A.ofy)) * s;
    double a = u - A.px, b = v - A.py; return new double[] { x + (ix * a + jx * b) * s, y + (iy * a + jy * b) * s };
  }
  /** cut a painted plank (picture `key`, its grain along the picture's width) at precise angles: the plank runs from c0 to c1 with half width (hx, hy) across; the foot is cut along the line f0-f1, the head square to the direction h (given as the face's tangent) */
  static void cutPiece(Painter dr, String key, Tf tf, double[] c0, double[] c1, double hx, double hy, double[] f0, double[] f1, double[] unused, double[] h) {
    Art.Can A = Art.can(key); if (A == null) return; double ux = c1[0] - c0[0], uy = c1[1] - c0[1];
    double[][] ln = { { c0[0] + hx, c0[1] + hy }, { c0[0] - hx, c0[1] - hy } }; double[][] E = new double[2][];                                    // the two long edges, each from the foot cut to the head cut
    double[][] Q = new double[4][];
    for (int k = 0; k < 2; k++) { double[] o = ln[k]; double[] a = cutHit(o, ux, uy, f0, f1[0] - f0[0], f1[1] - f0[1]), b = cutHit(o, ux, uy, c1, h[0], h[1]); if (a == null || b == null) return; E[k] = a; Q[k == 0 ? 0 : 3] = a; Q[k == 0 ? 1 : 2] = b; }
    double[] P0 = pt(tf, E[0][0], E[0][1]), Pa = pt(tf, E[0][0] + ux / A.w, E[0][1] + uy / A.w), Pb = pt(tf, E[0][0] - 2 * hx / A.h, E[0][1] - 2 * hy / A.h);                // one texel along the grain / across it
    double ax = Pa[0] - P0[0], ay = Pa[1] - P0[1], bx = Pb[0] - P0[0], by = Pb[1] - P0[1];
    double[][] S = new double[4][]; for (int i = 0; i < 4; i++) S[i] = pt(tf, Q[i][0], Q[i][1]);
    // texel (u,v) = P0 + a*u + b*v; the edge 0 lies at v = 0 and edge 1 at v = A.h
    ((Painter) dr).tex(S, "can:" + key, 255, 255, 255, GA, new double[] { ax, ay, bx, by, P0[0] - ax * 0 - bx * 0, P0[1] });
  }
  /** where the line o + t*(ux, uy) meets the line through p with direction (qx, qy) */
  static double[] cutHit(double[] o, double ux, double uy, double[] p, double qx, double qy) {
    double det = ux * qy - uy * qx; if (Math.abs(det) < 1e-9) return null; double t = ((p[0] - o[0]) * qy - (p[1] - o[1]) * qx) / det; return new double[] { o[0] + ux * t, o[1] + uy * t }; }
  /** how far each Mallet's elevating screw is engaged (0 locked: a wedge under the breech and the screw run down, 1 lifting): set by the caller per gun, eased here */
  public static double SCREW; static final HashMap<String, double[]> SCR = new HashMap<>();
  public static double screwStep(String key, boolean turning) { double[] v = SCR.computeIfAbsent(key, k -> new double[] { 0, System.nanoTime() }); long n = System.nanoTime(); double dt = Math.min(0.1, (n - (long) v[1]) / 1e9); v[1] = n;
    v[0] = clamp(v[0] + (turning ? 1 : -1) * dt / 0.7, 0, 1); return v[0]; }
  /** a painted picture stretched over the parallelogram o, o+u, o+v (u along the grain) and drawn only inside the polygon P: any wedge or block can be cut from one texture this way */
  static void texQuad(Painter dr, String key, Tf tf, double[] o, double[] u, double[] v, double[][] P, double alpha, double k) {
    Art.Can A = Art.can(key); if (A == null) return; double[] P0 = pt(tf, o[0], o[1]), Pa = pt(tf, o[0] + u[0] / A.w, o[1] + u[1] / A.w), Pb = pt(tf, o[0] + v[0] / A.h, o[1] + v[1] / A.h);
    double[][] S = new double[P.length][]; for (int i = 0; i < P.length; i++) S[i] = pt(tf, P[i][0], P[i][1]);
    dr.tex(S, "can:" + key, 255 * k, 255 * k, 255 * k, alpha, new double[] { Pa[0] - P0[0], Pa[1] - P0[1], Pb[0] - P0[0], Pb[1] - P0[1], P0[0], P0[1] });
  }
  /** the Mallet's quoins, as the user drew them: the upper quoin is a short plank standing parallel to the barrel's axis just behind the breech, its head flat against the end of the breech base plate, and it slides in depth (z), so from the side it is only drawn larger while it is pulled toward the viewer; the lower quoin is the small wedge under its foot on the rear post's top face, which makes up the difference between the post and the plank. Drawn before the barrel */
  /** the up normal (away from the bed) for a direction along the post's top */
  static double[] ny0(double tx, double ty) { return tx >= 0 ? new double[] { ty, -tx } : new double[] { -ty, tx }; }
  static void malletQuoin(Painter dr, double px, double py, double wx, double wy, double dx, double dy, double lx, double ly, boolean mr, double s, Tf tf, double aimDeg) {
    double e = SCREW; double[] R = pic("mallet", wx, wy, dx, dy, mr, s, 174, 114), f0 = pic("mallet_c", px, py, lx, ly, mr, s, 176, 143), f1 = pic("mallet_c", px, py, lx, ly, mr, s, 188, 137);
    double pxn = f1[0] - f0[0], pyn = f1[1] - f0[1], pl = Math.hypot(pxn, pyn); pxn /= pl; pyn /= pl;                                                      // along the post's top face
    double nx = -dy, ny = dx; if (nx * pxn + ny * pyn < 0) { nx = -nx; ny = -ny; }                                                                      // across the plank (square to the barrel's axis), toward the rear
    double hw = s * 13; double[] Lv = { ny0(pxn, pyn)[0] * s * 10, ny0(pxn, pyn)[1] * s * 10 };                                                           // the lower quoin lifts the plank foot off the post by 10 picture pixels
    double[] Fl = { f0[0] + Lv[0], f0[1] + Lv[1] }, Fr = { f0[0] + Lv[0] + nx * hw, f0[1] + Lv[1] + ny * hw };
    double len = (R[0] - Fl[0]) * dx + (R[1] - Fl[1]) * dy; if (len < s * 6) return;                                                                      // the head is flat against the base plate (a plane square to the axis)
    len *= 1 - 0.35 * e;                                                                                                                                   // slid out it is shorter: its head leaves the base plate, driven in it fills the gap and lifts the barrel
    double[] Hl = { Fl[0] + dx * len, Fl[1] + dy * len }, Hr = { Fr[0] + dx * len, Fr[1] + dy * len };
    double[] Pr = cutHit(Fr, dx, dy, f0, pxn, pyn); double[] seam = { 30, 20, 16 };                                                                       // under the far corner: where it meets the post's top line
    if (Pr != null) { double[][] W = { f0, Pr, Fr, Fl }; texQuad(dr, "quoin", tf, f0, new double[] { pxn * hw, pyn * hw }, new double[] { Lv[0] * 1.8, Lv[1] * 1.8 }, W, GA, 1.6);
      for (int i = 0; i < 4; i++) line(dr, W[i][0], W[i][1], W[(i + 1) % 4][0], W[(i + 1) % 4][1], s * 1.0, rgb(seam, 1), GA, tf); }
    double z = 1 + 0.05 * e, mx = (Fl[0] + Fr[0] + Hl[0] + Hr[0]) / 4, my = (Fl[1] + Fr[1] + Hl[1] + Hr[1]) / 4;                                           // pulled out in z: larger
    double[][] Q = { Fl, Fr, Hr, Hl }; for (double[] q : Q) { q[0] = mx + (q[0] - mx) * z; q[1] = my + (q[1] - my) * z; }
    double[] blk = { 0, 0, 0 }; double inn = 1 - e;                                                                                                       // inn: 1 driven all the way in (z), 0 pulled out toward the viewer
    texQuad(dr, "quoin", tf, Q[0], new double[] { dx * len * z, dy * len * z }, new double[] { Q[1][0] - Q[0][0], Q[1][1] - Q[0][1] }, Q, GA, 0.8 + 0.5 * e);                                                                                                               // darker the further it is driven in under the barrel
    line(dr, Q[0][0], Q[0][1], Q[3][0], Q[3][1], s * 0.9, rgb(seam, 1), GA, tf); line(dr, Q[1][0], Q[1][1], Q[2][0], Q[2][1], s * 0.9, rgb(seam, 1), GA, tf); line(dr, Q[0][0], Q[0][1], Q[1][0], Q[1][1], s * 0.9, rgb(seam, 1), GA, tf); line(dr, Q[3][0], Q[3][1], Q[2][0], Q[2][1], s * 0.9, rgb(seam, 1), GA, tf);
    // depth shading: driven in, the plank sinks into the dark under the breech - a gradient that deepens toward the head, a dark band where the barrel's plate shadows it, a shadow thrown onto the lower wedge; pulled out, a light edge catches on the near side
    for (int i = 0; i < 4; i++) { double a0 = i / 4.0, a1 = (i + 1) / 4.0; double[] u0 = { Q[0][0] + (Q[3][0] - Q[0][0]) * a0, Q[0][1] + (Q[3][1] - Q[0][1]) * a0 }, u1 = { Q[0][0] + (Q[3][0] - Q[0][0]) * a1, Q[0][1] + (Q[3][1] - Q[0][1]) * a1 }, v0 = { Q[1][0] + (Q[2][0] - Q[1][0]) * a0, Q[1][1] + (Q[2][1] - Q[1][1]) * a0 }, v1 = { Q[1][0] + (Q[2][0] - Q[1][0]) * a1, Q[1][1] + (Q[2][1] - Q[1][1]) * a1 };
      poly(dr, new double[][] { u0, v0, v1, u1 }, blk, Math.round(GA * inn * (0.08 + 0.34 * (i + 1) / 4.0)), tf); }
    line(dr, Q[0][0] + (Q[1][0] - Q[0][0]) * 0.1, Q[0][1] + (Q[1][1] - Q[0][1]) * 0.1, Q[3][0] + (Q[2][0] - Q[3][0]) * 0.1, Q[3][1] + (Q[2][1] - Q[3][1]) * 0.1, s * 1.1, rgb(new double[] { 220, 170, 110 }, 1), Math.round(GA * 0.55 * e), tf);
    if (Pr != null) poly(dr, new double[][] { Fl, Fr, { Fr[0] - Lv[0] * 0.35, Fr[1] - Lv[1] * 0.35 }, { Fl[0] - Lv[0] * 0.35, Fl[1] - Lv[1] * 0.35 } }, blk, Math.round(GA * (0.15 + 0.4 * inn)), tf);
  }
  /** Mallet's elevating screw: bolted for good on the bed beside the quoin, its foot running down into the carriage; it turns while the crew work the spanner, and the spanner stays in its socket, hanging lower the further the screw has been turned */
  static void malletScrew(Painter dr, double px, double py, double wx, double wy, double dx, double dy, double lx, double ly, boolean mr, double s, Tf tf, double aimDeg) {
    double e = SCREW; double[] top = pic("mallet", wx, wy, dx, dy, mr, s, 152, 117), bot = pic("mallet_c", px, py, lx, ly, mr, s, 152, 152);
    double el = clamp(Math.abs(aimDeg), 40, 50), turns = (50 - el) / 10, spin = (System.nanoTime() / 1e9) * 9 * e;                                  // turns: 0 at 50 degrees, 1 at 40; the thread also runs round while they work it
    double ph = turns * 14 + spin;
    double[] iron = { 58, 58, 64 }, lite = { 120, 122, 130 }, dark = { 30, 28, 30 }, bed = { 46, 44, 48 }, bolt = { 150, 150, 158 };
    double[] t1 = pic("mallet_c", px, py, lx, ly, mr, s, 140, 154), t2 = pic("mallet_c", px, py, lx, ly, mr, s, 158, 152); double tx = t2[0] - t1[0], ty = t2[1] - t1[1], tn2 = Math.hypot(tx, ty); tx /= tn2; ty /= tn2;
    double Nx = -ty, Ny = tx; if (Nx * (top[0] - bot[0]) + Ny * (top[1] - bot[1]) < 0) { Nx = -Nx; Ny = -Ny; } double nh = s * 6;
    double sx0 = bot[0] + Nx * nh, sy0 = bot[1] + Ny * nh; double ax = top[0] - sx0, ay = top[1] - sy0, len = Math.hypot(ax, ay); ax /= len; ay /= len; double nx = -ay, ny = ax;
    double f = 1.0, cx = sx0 + ax * len * f, cy = sy0 + ay * len * f, lenS = len * f, sw = s * 4.2;
    // the shaft goes on down through the plate into the carriage: it is drawn from deep inside, and the collar and plate are drawn over its foot
    double dx0 = sx0 - ax * s * 8, dy0 = sy0 - ay * s * 8;
    line(dr, dx0, dy0, cx, cy, sw * 2, rgb(iron, 0.7), GA, tf); line(dr, dx0 + nx * sw * 0.2, dy0 + ny * sw * 0.2, cx + nx * sw * 0.2, cy + ny * sw * 0.2, sw * 1.2, rgb(iron, 1.15), GA, tf); line(dr, dx0 + nx * sw * 0.45, dy0 + ny * sw * 0.45, cx + nx * sw * 0.45, cy + ny * sw * 0.45, sw * 0.35, rgb(lite, 1), GA, tf);
    double pitch = s * 3.4, tot = Math.hypot(cx - dx0, cy - dy0); for (double d = ((ph * s * 0.9) % pitch + pitch) % pitch; d < tot; d += pitch) { double u0 = dx0 + ax * d, v0 = dy0 + ay * d;
      line(dr, u0 - nx * sw, v0 - ny * sw, u0 + nx * sw + ax * pitch * 0.45, v0 + ny * sw + ay * pitch * 0.45, s * 1.1, rgb(dark, 1.3), GA, tf); line(dr, u0 - nx * sw + ax * s * 1.1, v0 - ny * sw + ay * s * 1.1, u0 + nx * sw + ax * (pitch * 0.45 + s * 1.1), v0 + ny * sw + ay * (pitch * 0.45 + s * 1.1), s * 0.8, rgb(lite, 0.95), GA, tf); }
    // the bed plate with its collar (a flared boss the screw runs into), riveted down; the part of the shaft under it is hidden
    line(dr, bot[0] - tx * s * 17, bot[1] - ty * s * 17, bot[0] + tx * s * 17, bot[1] + ty * s * 17, s * 3.2, rgb(bed, 1), GA, tf);
    for (int i = -2; i <= 2; i += 4) circle(dr, bot[0] + tx * s * 7.5 * i, bot[1] + ty * s * 7.5 * i, s * 1.5, rgb(bolt, 1), GA, tf, 8);
    poly(dr, new double[][] { { bot[0] - tx * s * 9, bot[1] - ty * s * 9 }, { bot[0] + tx * s * 9, bot[1] + ty * s * 9 }, { sx0 + tx * s * 5.5, sy0 + ty * s * 5.5 }, { sx0 - tx * s * 5.5, sy0 - ty * s * 5.5 } }, rgb(bed, 1.5), GA, tf);
    line(dr, sx0 - tx * s * 6.5, sy0 - ty * s * 6.5, sx0 + tx * s * 6.5, sy0 + ty * s * 6.5, s * 1.6, rgb(bed, 2.4), GA, tf);
    for (int i = -1; i <= 1; i += 2) circle(dr, bot[0] + Nx * nh * 0.45 + tx * s * 6.3 * i, bot[1] + Ny * nh * 0.45 + ty * s * 6.3 * i, s * 1.1, rgb(bolt, 1), GA, tf, 8);
    // the head: a square collar with socket holes, then a cup bearing against the lug
    double hh = s * 8, hx = cx - ax * hh * 0.5, hy2 = cy - ay * hh * 0.5;
    line(dr, hx - ax * hh * 0.5, hy2 - ay * hh * 0.5, hx + ax * hh * 0.5, hy2 + ay * hh * 0.5, sw * 3.2, rgb(bed, 1.7), GA, tf);
    line(dr, hx - ax * hh * 0.5 + nx * sw * 1.4, hy2 - ay * hh * 0.5 + ny * sw * 1.4, hx + ax * hh * 0.5 + nx * sw * 1.4, hy2 + ay * hh * 0.5 + ny * sw * 1.4, s * 1.1, rgb(lite, 0.9), GA, tf);
    for (int i = -1; i <= 1; i += 2) circle(dr, hx + ax * hh * 0.18 * i + nx * sw * 0.9 * Math.cos(ph + i), hy2 + ay * hh * 0.18 * i + ny * sw * 0.9 * Math.cos(ph + i), s * 1.1, rgb(dark, 0.6), GA, tf, 8);
    circle(dr, cx, cy, sw * 1.7, rgb(bed, 1.9), GA, tf, 10); circle(dr, cx, cy, sw * 0.8, rgb(dark, 1.0), GA, tf, 8);
    // the long iron spanner stays in its socket and hangs lower the more the screw has been turned; while it is worked it swings a little
    double L2 = s * 46, drop = Math.toRadians(6 + turns * 52 + 7 * Math.sin(spin * 1.3) * e), sgn = (nx * (mr ? -1 : 1)) >= 0 ? 1 : -1;
    double lx0 = Math.cos(drop) * (mr ? -1 : 1), ly0 = Math.sin(drop);                                                                                // away from the barrel, downwards
    double sx1 = hx, sy1 = hy2, ex = sx1 + lx0 * L2, ey = sy1 + ly0 * L2;
    line(dr, sx1, sy1, ex, ey, s * 2.2, rgb(bed, 2.6), GA, tf); line(dr, sx1, sy1 - s * 0.5, ex, ey - s * 0.5, s * 0.7, rgb(lite, 0.9), GA, tf); circle(dr, ex, ey, s * 2.4, rgb(bed, 2.2), GA, tf, 8);
  }
  /** the elevating screw and quoin of the big lobbing guns (the Mallet has its own drawn parts): a screw stands on the bed under the breech and a wooden quoin, cut one notch bigger than the angle, is driven in beside it; the screw turns while the crew work it */
  static void screwMount(Painter dr, Cannon t, double tl, double px, double py, double wx, double wy, double dx, double dy, double upx, double upy, double s, Tf tf, double aimDeg) {
    double e = SCREW, sd = dx >= 0 ? 1 : -1, hx = upy * sd, hy = -upx * sd;                                        // (hx,hy): along the deck, away from the muzzle
    double el = Math.abs(aimDeg), er = Math.toRadians(el), tn = Math.tan(er), cs = Math.cos(er), sn = Math.sin(er), half = Math.max(3, t.wid * 0.5);
    double[] iron = { 58, 58, 64 }, lite = { 130, 132, 140 }, dark = { 26, 24, 28 }, wood = { 128, 90, 52 }, bolt = { 150, 150, 158 };
    double sw = Math.max(5, Math.min(t.wid * 0.45, tl * 0.045)), fu = tl * 0.72, floor = -Math.max(10, t.ph());               // a massive screw standing on the deck under the front of the barrel; (u: behind the pivot, v: up from it)
    double vT = fu * tn - half / cs - sw * 0.9;                                                                       // the top of the screw: the platform bears on it
    double ox = wx, oy = wy; java.util.function.BiFunction<Double, Double, double[]> P = (u, v) -> new double[] { ox + hx * u + upx * v, oy + hy * u + upy * v };
    double U = -fu, hs = sw * 1.5, hous = Math.min(vT - floor - sw * 2, (vT - floor) * 0.5 + sw);                         // the fixed housing (a thick iron-bound nut of oak) the screw runs up out of
    // the footing: a heavy timber sill on the deck
    double[] f0 = P.apply(U - sw * 4.2, floor), f1 = P.apply(U + sw * 4.2, floor), f2 = P.apply(U + sw * 3.2, floor + sw * 1.3), f3 = P.apply(U - sw * 3.2, floor + sw * 1.3); poly(dr, new double[][] { f0, f1, f2, f3 }, rgb(wood, 0.8), GA, tf); line(dr, f3[0], f3[1], f2[0], f2[1], 1, rgb(wood, 1.3), GA, tf);
    // the threaded shaft: a thick bar with a deep thread, turning (the thread runs along it) while the crew work the capstan bars
    double[] a0 = P.apply(U, floor + sw * 1.2), a1 = P.apply(U, vT);
    line(dr, a0[0], a0[1], a1[0], a1[1], sw * 2.2, rgb(dark, 1.2), GA, tf); line(dr, a0[0], a0[1], a1[0], a1[1], sw * 1.8, rgb(iron, 0.95), GA, tf);
    double pitch = sw * 1.2, ph = (System.nanoTime() / 1e9) * 9 * e + el * 1.4, y0 = floor + sw * 1.2;
    for (double d = ((ph * 0.3) % pitch + pitch) % pitch; d < vT - y0; d += pitch) { double[] c0 = P.apply(U - sw * 0.95, y0 + d), c1 = P.apply(U + sw * 0.95, y0 + d + pitch * 0.45); line(dr, c0[0], c0[1], c1[0], c1[1], Math.max(1.2, sw * 0.45), rgb(dark, 1.5), GA, tf);
      double[] d0 = P.apply(U - sw * 0.95, y0 + d + pitch * 0.5), d1 = P.apply(U + sw * 0.95, y0 + d + pitch); line(dr, d0[0], d0[1], d1[0], d1[1], Math.max(0.9, sw * 0.3), rgb(lite, 1.05), GA, tf); }
    double[] l0 = P.apply(U + sw * 0.62, y0), l1 = P.apply(U + sw * 0.62, vT); line(dr, l0[0], l0[1], l1[0], l1[1], Math.max(1, sw * 0.28), rgb(lite, 1.15), GA, tf);
    // the housing: a stout oak column bound with iron hoops, the shaft running out of its top
    double[] h0 = P.apply(U - hs, floor + sw * 1.3), h1 = P.apply(U + hs, floor + sw * 1.3), h2 = P.apply(U + hs, floor + sw * 1.3 + hous), h3 = P.apply(U - hs, floor + sw * 1.3 + hous);
    poly(dr, new double[][] { h0, h1, h2, h3 }, rgb(wood, 0.95), GA, tf); line(dr, h0[0], h0[1], h3[0], h3[1], 1, rgb(wood, 0.6), GA, tf); line(dr, h1[0], h1[1], h2[0], h2[1], 1, rgb(wood, 1.3), GA, tf);
    for (double k : new double[] { 0.05, 0.5, 0.95 }) { double[] r0 = P.apply(U - hs - 0.5, floor + sw * 1.3 + hous * k), r1 = P.apply(U + hs + 0.5, floor + sw * 1.3 + hous * k); line(dr, r0[0], r0[1], r1[0], r1[1], Math.max(1.5, sw * 0.5), rgb(iron, 1.5), GA, tf); }
    // the capstan head on the housing: a square collar with the holes for the long bars, and the bars put through (they swing round while it is worked)
    double cv = floor + sw * 1.3 + hous + sw * 0.6; double[] c0 = P.apply(U - hs * 0.9, cv - sw * 0.7), c1 = P.apply(U + hs * 0.9, cv - sw * 0.7), c2 = P.apply(U + hs * 0.9, cv + sw * 0.7), c3 = P.apply(U - hs * 0.9, cv + sw * 0.7);
    poly(dr, new double[][] { c0, c1, c2, c3 }, rgb(iron, 1.7), GA, tf); line(dr, c3[0], c3[1], c2[0], c2[1], Math.max(1, sw * 0.3), rgb(lite, 1), GA, tf);
    double bl = Math.max(tl * 0.16, sw * 7), swing = Math.cos(ph * 0.2) * e; for (int k = -1; k <= 1; k += 2) { double[] b0 = P.apply(U, cv), b1 = P.apply(U + k * bl * (0.55 + 0.45 * swing * k * 0 + 0.0), cv - sw * (0.4 + 0.5 * Math.abs(swing)));
      line(dr, b0[0], b0[1], b1[0], b1[1], Math.max(2, sw * 0.7), rgb(iron, 2.0), GA, tf); line(dr, b0[0], b0[1] - 0.5, b1[0], b1[1] - 0.5, Math.max(0.8, sw * 0.2), rgb(lite, 1), GA, tf); circle(dr, b1[0], b1[1], sw * 0.75, rgb(iron, 2.1), GA, tf, 8); }
    // the platform at the top: an iron-shod timber saddle laid under the barrel, turned to its angle, with iron straps; the screw's head turns under it
    double bx0 = -cs, by0 = sn, nx0 = -sn, ny0 = -cs;                                                                // along the barrel towards the muzzle (u,v), and its normal (down)
    double Lp = Math.max(half * 3.2, sw * 6), th = sw * 0.9; double[] T = { U, vT + sw * 0.1 };
    double[][] q = { { T[0] - bx0 * Lp / 2, T[1] - by0 * Lp / 2 }, { T[0] + bx0 * Lp / 2, T[1] + by0 * Lp / 2 }, { T[0] + bx0 * Lp / 2 + nx0 * th, T[1] + by0 * Lp / 2 + ny0 * th }, { T[0] - bx0 * Lp / 2 + nx0 * th, T[1] - by0 * Lp / 2 + ny0 * th } }, qq = new double[4][];
    for (int k = 0; k < 4; k++) qq[k] = P.apply(q[k][0], q[k][1]); poly(dr, qq, rgb(wood, 1.1), GA, tf);
    double[][] pl = { { T[0] - bx0 * Lp / 2 + nx0 * th, T[1] - by0 * Lp / 2 + ny0 * th }, { T[0] + bx0 * Lp / 2 + nx0 * th, T[1] + by0 * Lp / 2 + ny0 * th }, { T[0] + bx0 * Lp / 2 + nx0 * (th + sw * 0.5), T[1] + by0 * Lp / 2 + ny0 * (th + sw * 0.5) }, { T[0] - bx0 * Lp / 2 + nx0 * (th + sw * 0.5), T[1] - by0 * Lp / 2 + ny0 * (th + sw * 0.5) } }, pp = new double[4][];
    for (int k = 0; k < 4; k++) pp[k] = P.apply(pl[k][0], pl[k][1]); poly(dr, pp, rgb(iron, 1.5), GA, tf);        // the iron bearing plate under the timber
    for (int k = -1; k <= 1; k += 2) { double[] st = P.apply(T[0] + bx0 * Lp * 0.3 * k + nx0 * th * 0.5, T[1] + by0 * Lp * 0.3 * k + ny0 * th * 0.5), st2 = P.apply(T[0] + bx0 * Lp * 0.3 * k - nx0 * sw * 0.5, T[1] + by0 * Lp * 0.3 * k - ny0 * sw * 0.5);
      line(dr, st[0], st[1], st2[0], st2[1], Math.max(1.4, sw * 0.4), rgb(iron, 1.8), GA, tf); circle(dr, st2[0], st2[1], sw * 0.35, rgb(bolt, 1), GA, tf, 6); }
  }
  /** the Mallet / Rodman crane: mode 0 = shell and crane, 1 = only the shell (drawn behind the barrel while it goes into the muzzle), 2 = only the crane */
  static void craneBlock(Painter dr, Cannon t, double tl, double ls, double ph0, double bx, double by, double wx, double wy, double dx, double dy, boolean mr, double s, double upx, double upy, Tf tf, double crane, double[] tn, int mode) {
    double sd = dx >= 0 ? 1 : -1; double[] vm = Gfx.spriteMouth(t.art, wx, wy, dx, dy, mr, s); double mox = vm != null ? vm[0] : wx + dx * tl, moy = vm != null ? vm[1] : wy + dy * tl, adx = vm != null ? vm[2] : dx, ady = vm != null ? vm[3] : dy, kv = vm != null ? Jx.hypot(mox - wx, moy - wy) / tl : 1; double mx = mox - bx, my = moy - by; Carriage.TX = (mx * -upy + my * upx) * sd; Carriage.TY = mx * upx + my * upy; Carriage.TM = ph0 + kv * tl * Math.sin(Math.toRadians(Math.max(t.eMax(), 0))); Carriage.TXM = ((wx - bx) * -upy + (wy - by) * upx) * sd + kv * tl * Math.cos(Math.toRadians(Math.max(t.eMin(), 0))); Carriage.BX = (adx * -upy + ady * upx) * sd; Carriage.BY = adx * upx + ady * upy; { double[] bl0 = t.shell != null ? Combat.BALL_LOOK.get(t.shell.obj) : null; Carriage.BR = bl0 != null ? Math.min(bl0[1] * (t.cal != 0 ? t.cal : 1) * ls, t.wid * ls * (t.art.equals("mallet") ? 0.37 : 0.34)) : t.wid * 0.25; }
    if (mode != 1) { double[] tr = Carriage.anchorA("crane_" + Data.craneKey(t), "trolley", tl, t.wid, crane); Carriage.SW = 0; if (tr != null) Carriage.SW = Carriage.swayStep(CKEY + t.art, tr[0], tr[1], crane > 0.57 && crane < 0.82 ? 1 : 0, -upy > 0.3 ? upx * sd / -upy : 0); } if (mode != 1) Carriage.draw(dr, "crane_" + Data.craneKey(t), tl, t.wid, crane, bx, by, dx >= 0 ? 1 : -1, upx, upy, tf, GA, tn);
    if (mode == 2) return;
    double[] sa = Carriage.anchorA("crane_" + Data.craneKey(t), "shell", tl, t.wid, crane), sv = Carriage.anchorA("crane_" + Data.craneKey(t), "shellvis", tl, t.wid, crane);
            if (sa != null && sv != null && sv[0] > 0.5 && t.shell != null) { double[] bl = Combat.BALL_LOOK.get(t.shell.obj); Art.Obj bo = Art.OBJ.get(t.shell.obj);      // the real cannonball picture hangs in the sling
              if (bl != null && bo != null) { double rb = Carriage.BR, k = rb / bl[1] * bl[0], hx = -upy * sd, hy = upx * sd, X = bx + hx * sa[0] + upx * sa[1], Y = by + hy * sa[0] + upy * sa[1];
                double[] P0 = pt(tf, X, Y), Pi = pt(tf, X + hx * k, Y + hy * k), Pj = pt(tf, X - upx * k, Y - upy * k); double ax = Pi[0] - P0[0], ay = Pi[1] - P0[1], cx = Pj[0] - P0[0], cy = Pj[1] - P0[1], tx = P0[0] - ax * bo.ox - cx * bo.oy, ty = P0[1] - ay * bo.ox - cy * bo.oy;
                double[] M0 = pt(tf, mox, moy); MOUTH = M0; double[] M1 = pt(tf, mox + adx, moy + ady); double ux = M1[0] - M0[0], uy = M1[1] - M0[1];         // the muzzle face: only the part of the shot in front of it shows, the rest is inside the bore
                double[][] quad = new double[][] { { tx, ty }, { tx + ax * bo.w, ty + ay * bo.w }, { tx + ax * bo.w + cx * bo.h, ty + ay * bo.w + cy * bo.h }, { tx + cx * bo.h, ty + cy * bo.h } }, clip = new double[8][];
                boolean cut = false;      // the cut only exists while the shot is being pushed in: on the way to the mouth the picture is never clipped, so a misaligned mouth can not shear it
                int nc = 0; for (int i = 0; i < 4; i++) { double[] p0 = quad[i], p1 = quad[(i + 1) % 4]; double d0 = (p0[0] - M0[0]) * ux + (p0[1] - M0[1]) * uy, d1 = (p1[0] - M0[0]) * ux + (p1[1] - M0[1]) * uy;
                  if (!cut || d0 >= 0) clip[nc++] = p0; if (cut && (d0 >= 0) != (d1 >= 0)) { double f = d0 / (d0 - d1); clip[nc++] = new double[] { p0[0] + (p1[0] - p0[0]) * f, p0[1] + (p1[1] - p0[1]) * f }; } }
                if (nc >= 3) dr.tex(java.util.Arrays.copyOf(clip, nc), "obj:" + t.shell.obj, tn != null ? tn[0] : 255, tn != null ? tn[1] : 255, tn != null ? tn[2] : 255, GA, new double[] { ax, ay, cx, cy, tx, ty }); } }
  }
  /** a gun: (bx,by) = mount base on the deck, the pivot sits ph "up" along (upx,upy); bnd = the port of a side band (then (bx,by) is the port centre) */
  public static void cannon(Painter dr, double bx, double by, double aimDeg, int type, int team, Tf tf, double z, double upx, double upy, Bnd bnd) {
    if (type == 9 && SCREW > 0) aimDeg -= Math.signum(aimDeg) * 2.4 * SCREW;                                                                              // the screw lifts the breech a little (the angle drops) while it works; the quoin then takes the weight
    double ls = LEN; LEN = 1; boolean full = FULL; FULL = false; double crane = CRANE; CRANE = 0; Cannon t = Data.CANNONS[type]; double tl = t.len * ls; double a = aimDeg * RAD, dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx;
    double[] barrel = team == 0 ? c(74, 78, 88) : c(100, 58, 58), wood = c(120, 84, 48);
    double sx = -upy, sy = upx;
    if (bnd != null) {
      double hs = Math.min(Data.portSize(t), bnd.t - 2) / 2;
      if (bnd.pass != 2) { poly(dr, sq(bx, by, sx, sy, upx, upy, hs + 2), rgb(bnd.col, 0.45), GA, tf); poly(dr, sq(bx, by, sx, sy, upx, upy, hs), DARK, GA, tf); }
      if (bnd.pass == 1) return;
      double L = Data.bandBarrel(t, aimDeg) * ls, w = t.wid / 2, side = dx >= 0 ? 1 : -1, gx = bx, gy = by;
      if (full) { L = tl; gx = bx - dx * 0.4 * tl; gy = by - dy * 0.4 * tl; }
      boolean artOk = t.sideArt != null && Gfx.gunArt(dr, t.sideArt, bx, by, dx, dy, L, t.wid * (Jx.tr(t.sk) ? t.sk : 1), tf, GA, team == 1 ? c(255, 205, 195) : null, full);
      if (!artOk) poly(dr, new double[][] { { gx - dx * 3 + nx * w, gy - dy * 3 + ny * w }, { gx + dx * L + nx * (w - 1), gy + dy * L + ny * (w - 1) }, { gx + dx * L - nx * (w - 1), gy + dy * L - ny * (w - 1) }, { gx - dx * 3 - nx * w, gy - dy * 3 - ny * w } }, rgb(barrel, 1), GA, tf);
      if (!artOk) line(dr, gx + dx * (L - 3), gy + dy * (L - 3), gx + dx * L, gy + dy * L, t.wid + 2, rgb(barrel, 1.4), GA, tf);
      circle(dr, bx - side * 0, by, 1.5, SOCK, GA, tf, 6);
      return;
    }
    double ph0 = t.ph(), px = bx + upx * ph0, py = by + upy * ph0;
    if (t.forged) poly(dr, new double[][] { { bx + sx * (8 + t.wid * 0.3), by + sy * (8 + t.wid * 0.3) }, { px + sx * (6 + t.wid * 0.25), py + sy * (6 + t.wid * 0.25) }, { px - sx * (6 + t.wid * 0.25), py - sy * (6 + t.wid * 0.25) }, { bx - sx * (8 + t.wid * 0.3), by - sy * (8 + t.wid * 0.3) } }, rgb(wood, 1), GA, tf);
    if (t.art != null && Art.can(t.art) != null) {
      Art.Can A = Art.can(t.art); double s = tl / Jx.hypot(A.mx - A.px, A.my - A.py); double nat = t.art.equals("mallet") || t.art.equals("rodman") || t.art.equals("basilisk") || t.art.equals("jaivana") || t.art.equals("pocketpistol") || t.art.equals("tsar") || t.art.equals("pumhart") || t.art.equals("dardanelles") || t.art.equals("dulle_griet") || t.art.equals("paixhans") || t.art.equals("dahlgren20") || t.art.equals("dahlgren32") || t.art.equals("dahlgren8") || t.art.equals("dahlgren8r") || t.art.equals("dahlgren11") || t.art.equals("dahlgren_r20") || t.art.equals("dahlgren_r30") || t.art.equals("dahlgren_r50") || t.art.equals("dahlgren_r80") || t.art.equals("dahlgren_r150") || t.art.equals("dahlgren_r12in") || t.art.startsWith("dahlgren_h") || t.art.startsWith("dahlgren10") || t.art.startsWith("dahlgren9") || t.art.startsWith("dahlgren13") || t.art.startsWith("dahlgren15") || t.art.startsWith("paix_") || t.art.startsWith("thanjavur") ? -1 : 1;
      double[] tn = team == 1 ? c(255, 205, 195) : null; boolean mr = (dx >= 0 ? 1 : -1) != nat;
      boolean ok = true; for (String k : new String[] { t.art0, t.art, t.art2, t.art3 }) if (k != null && Art.can(k) == null) ok = false;
      if (ok) {
        double mm = mr ? -1 : 1, el0 = Jx.hypot(A.mx - A.px, A.my - A.py), lx0 = mm * (A.mx - A.px) / el0, ly0 = (A.my - A.py) / el0;
        // the carriage stands on the deck: it turns with the deck's 'up' (upx, upy), or it would stay upright while the ship heels and seem to hover
        double cf = -upy, sf = upx, lx = lx0 * cf - ly0 * sf, ly = lx0 * sf + ly0 * cf;
        if (t.art0 != null) Gfx.sprite(dr, t.art0, px, py, lx, ly, mr, s, tf, GA, tn);
        double ox = Double.isNaN(A.bx) ? 0 : mm * s * (A.px - A.bx), oy = Double.isNaN(A.bx) ? 0 : s * (A.py - A.by);
        double wx = px + ox * cf - oy * sf, wy = py + ox * sf + oy * cf;
        if (crane > 0.55 && Data.craneKey(t) != null && !NOCRANE && Carriage.has("crane_" + Data.craneKey(t))) craneBlock(dr, t, tl, ls, ph0, bx, by, wx, wy, dx, dy, mr, s, upx, upy, tf, crane, tn, 1);   // going into the muzzle the shell is behind the barrel
        if ("mallet".equals(t.art) && Art.can("mallet_c") != null) malletQuoin(dr, px, py, wx, wy, dx, dy, lx, ly, mr, s, tf, aimDeg);
        if (Gfx.sprite(dr, t.art, wx, wy, dx, dy, mr, s, tf, GA, tn)) {
          if (t.art2 != null) Gfx.sprite(dr, t.art2, px, py, lx, ly, mr, s, tf, GA, tn);
          if ("mallet".equals(t.art) && Art.can("mallet_c") != null) malletScrew(dr, px, py, wx, wy, dx, dy, lx, ly, mr, s, tf, aimDeg);
          if (t.art3 != null) Gfx.sprite(dr, t.art3, px, py, lx, ly, mr, s, tf, GA, tn);
          if (t.screw && !"mallet".equals(t.art)) screwMount(dr, t, tl, px, py, wx, wy, dx, dy, upx, upy, s, tf, aimDeg);
          if (Data.craneKey(t) != null && !NOCRANE && Carriage.has("crane_" + Data.craneKey(t))) { boolean behind = crane > 0.55; craneBlock(dr, t, tl, ls, ph0, bx, by, wx, wy, dx, dy, mr, s, upx, upy, tf, crane, tn, behind ? 2 : 0); }
          return;
        }
      }
    }
    if (t.look == null) poly(dr, new double[][] { { bx + sx * (8 + t.wid * 0.3), by + sy * (8 + t.wid * 0.3) }, { px + sx * (6 + t.wid * 0.25), py + sy * (6 + t.wid * 0.25) }, { px - sx * (6 + t.wid * 0.25), py - sy * (6 + t.wid * 0.25) }, { bx - sx * (8 + t.wid * 0.3), by - sy * (8 + t.wid * 0.3) } }, rgb(wood, 1), GA, tf);
    if (t.look != null) {
      double hw = t.wid / 2;
      double[][] prof = t.look.equals("rodman") ? new double[][] { { -12, 0.55 }, { -8, 0.9 }, { 0, 1 }, { tl * 0.42, 0.9 }, { tl * 0.7, 0.66 }, { tl * 0.93, 0.6 }, { tl, 0.74 } }
        : t.look.equals("jaivana") ? new double[][] { { -8, 0.8 }, { 0, 1 }, { tl * 0.5, 0.86 }, { tl * 0.9, 0.78 }, { tl, 0.98 } }
        : new double[][] { { -4, 0.62 }, { 2, 0.8 }, { tl * 0.4, 0.92 }, { tl * 0.8, 1 }, { tl, 1.04 } };
      int pn = prof.length; double[][] poly = new double[2 * pn][];
      for (int i = 0; i < pn; i++) { double u = prof[i][0], f = prof[i][1]; poly[i] = new double[] { px + dx * u + nx * hw * f, py + dy * u + ny * hw * f }; poly[2 * pn - 1 - i] = new double[] { px + dx * u - nx * hw * f, py + dy * u - ny * hw * f }; }
      double cw = t.look.equals("mallet") ? 1.5 : 1; double tdir = dx >= 0 ? -1 : 1; double trail = t.trail;
      if (t.look.equals("mallet")) { double L = tl * 0.7; poly(dr, new double[][] { { bx - sx * L * 0.62, by - sy * L * 0.62 }, { bx + sx * L * 0.62, by + sy * L * 0.62 }, { bx + sx * L * 0.5 + upx * (ph0 - 4), by + sy * L * 0.5 + upy * (ph0 - 4) }, { bx - sx * L * 0.5 + upx * (ph0 - 4), by - sy * L * 0.5 + upy * (ph0 - 4) } }, rgb(c(70, 72, 80), 1), GA, tf); }
      if (t.look.equals("jaivana")) {
        poly(dr, new double[][] { { bx + sx * tdir * 4 + upx * 2, by + sy * tdir * 4 + upy * 2 }, { bx + sx * tdir * (trail + 30), by + sy * tdir * (trail + 30) }, { bx + sx * tdir * (trail + 30) + upx * 6, by + sy * tdir * (trail + 30) + upy * 6 }, { bx + sx * tdir * 4 + upx * 14, by + sy * tdir * 4 + upy * 14 } }, rgb(wood, 0.85), GA, tf);
        double wx = bx + upx * 37, wy = by + upy * 37; circle(dr, wx, wy, 37, rgb(wood, 0.8), GA, tf, 28); circle(dr, wx, wy, 31, rgb(wood, 0.55), GA, tf, 28); circle(dr, wx, wy, 6, rgb(barrel, 1.1), GA, tf, 10);
        for (int k = 0; k < 8; k++) { double a2 = k * Math.PI / 4; line(dr, wx, wy, wx + Math.cos(a2) * 33, wy + Math.sin(a2) * 33, 2.2, rgb(wood, 1.15), GA, tf); }
      }
      if (t.look.equals("rodman")) {
        poly(dr, new double[][] { { bx + sx * tdir * (trail + 40), by + sy * tdir * (trail + 40) }, { bx - sx * tdir * 40, by - sy * tdir * 40 }, { bx - sx * tdir * 40 + upx * 7, by - sy * tdir * 40 + upy * 7 }, { bx + sx * tdir * (trail + 40) + upx * 7, by + sy * tdir * (trail + 40) + upy * 7 } }, rgb(c(60, 62, 70), 1), GA, tf);
        poly(dr, new double[][] { { bx + sx * 62, by + sy * 62 }, { bx - sx * 62, by - sy * 62 }, { px - sx * 22, py - sy * 22 }, { px + sx * 22, py + sy * 22 } }, rgb(c(78, 80, 90), 1), GA, tf);
        for (int k = 1; k < 4; k++) { double f = k / 4.0; line(dr, bx + (px - bx) * f - sx * (62 - 40 * f), by + (py - by) * f - sy * (62 - 40 * f), bx + (px - bx) * f + sx * (62 - 40 * f), by + (py - by) * f + sy * (62 - 40 * f), 1.5, rgb(c(50, 52, 60), 1), GA, tf); }
      }
      poly(dr, poly, rgb(barrel, 1), GA, tf);
      for (int i = 1; i < pn - 1; i++) { double u = prof[i][0], f = prof[i][1]; line(dr, px + dx * u + nx * hw * f, py + dy * u + ny * hw * f, px + dx * u - nx * hw * f, py + dy * u - ny * hw * f, 1.6, rgb(barrel, 0.55), GA, tf); }
      line(dr, px + dx * (tl - 4), py + dy * (tl - 4), px + dx * tl, py + dy * tl, t.wid * prof[pn - 1][1] + 1, rgb(barrel, 1.45), GA, tf);
      double br = hw * prof[pn - 1][1] * (1 - Math.abs(dx)) * 0.85; if (br > 0.8) circle(dr, px + dx * tl, py + dy * tl, br, c(18, 16, 16), GA, tf, 10);
      circle(dr, px, py, 5.5 + t.wid * 0.22 * cw, rgb(wood, 0.8), GA, tf, 10); circle(dr, px, py, 2.5, SOCK, GA, tf, 8);
      return;
    }
    double w = t.wid / 2, back = -7, fwd = tl;
    poly(dr, new double[][] { { px + dx * back + nx * w, py + dy * back + ny * w }, { px + dx * fwd + nx * (w - 1), py + dy * fwd + ny * (w - 1) }, { px + dx * fwd - nx * (w - 1), py + dy * fwd - ny * (w - 1) }, { px + dx * back - nx * w, py + dy * back - ny * w } }, rgb(barrel, 1), GA, tf);
    line(dr, px + dx * (fwd - 3), py + dy * (fwd - 3), px + dx * fwd, py + dy * fwd, t.wid + 2, rgb(barrel, 1.4), GA, tf);
    circle(dr, px, py, 5.5 + t.wid * 0.3, rgb(wood, 0.8), GA, tf, 10);
    circle(dr, px, py, 2, SOCK, GA, tf, 8);
  }
  static double[][] sq(double bx, double by, double sx, double sy, double upx, double upy, double h) {
    return new double[][] { { bx + sx * h + upx * h, by + sy * h + upy * h }, { bx - sx * h + upx * h, by - sy * h + upy * h }, { bx - sx * h - upx * h, by - sy * h - upy * h }, { bx + sx * h - upx * h, by + sy * h - upy * h } };
  }

  // ---------- bands
  public static double[][] simplifyRun(double[][] P, double tol) {
    if (P.length < 3) return P;
    boolean[] keep = new boolean[P.length]; keep[0] = keep[P.length - 1] = true; ArrayDeque<int[]> st = new ArrayDeque<>(); st.push(new int[] { 0, P.length - 1 });
    while (!st.isEmpty()) {
      int[] ab = st.pop(); int a = ab[0], b = ab[1]; double md = 0; int mi = -1; double ax = P[a][0], ay = P[a][1], dx = P[b][0] - ax, dy = P[b][1] - ay, l = Jx.hypot(dx, dy); if (l == 0) l = 1e-9;
      for (int i = a + 1; i < b; i++) { double d = Math.abs((P[i][0] - ax) * dy - (P[i][1] - ay) * dx) / l; if (d > md) { md = d; mi = i; } }
      if (md > tol && mi > 0) { keep[mi] = true; st.push(new int[] { a, mi }); st.push(new int[] { mi, b }); }
    }
    ArrayList<double[]> r = new ArrayList<>(); for (int i = 0; i < P.length; i++) if (keep[i]) r.add(P[i]); return r.toArray(new double[0][]);
  }
  static String key(double[] p) { return Math.round(p[0] * 20) + "," + Math.round(p[1] * 20); }
  /** the dark edge lines of one band piece, joined into runs of consecutive points */
  public static List<double[][]> bandEdgeRuns(Bands.Poly q, Band bd) {
    ArrayList<double[][]> segs = new ArrayList<>();
    if (q.edges != null) for (double[] e : q.edges) segs.add(new double[][] { { e[0], e[1] }, { e[2], e[3] } });
    else {
      double y0 = bd.y - bd.t / 2, y1 = bd.y + bd.t / 2;
      for (int i = 0; i < q.pts.length; i++) {
        double[] u = q.pts[i], v = q.pts[(i + 1) % q.pts.length];
        if ((Math.abs(u[1] - y0) < 0.01 && Math.abs(v[1] - y0) < 0.01) || (Math.abs(u[1] - y1) < 0.01 && Math.abs(v[1] - y1) < 0.01) || (Jx.def(bd.ea) && Math.abs(u[0] - bd.ea) < 0.01 && Math.abs(v[0] - bd.ea) < 0.01) || (Jx.def(bd.eb) && Math.abs(u[0] - bd.eb) < 0.01 && Math.abs(v[0] - bd.eb) < 0.01)) segs.add(new double[][] { u, v });
      }
    }
    HashMap<String, ArrayList<int[]>> at = new HashMap<>(); boolean[] used = new boolean[segs.size()]; ArrayList<double[][]> runs = new ArrayList<>();
    for (int i = 0; i < segs.size(); i++) for (int e = 0; e < 2; e++) at.computeIfAbsent(key(segs.get(i)[e]), k -> new ArrayList<>()).add(new int[] { i, e });
    for (int i0 = 0; i0 < segs.size(); i0++) {
      if (used[i0]) continue; used[i0] = true; ArrayList<double[]> run = new ArrayList<>(); run.add(segs.get(i0)[0]); run.add(segs.get(i0)[1]);
      for (int[] g = next(at, used, run.get(run.size() - 1)); g != null; g = next(at, used, run.get(run.size() - 1))) { used[g[0]] = true; run.add(segs.get(g[0])[1 - g[1]]); }
      for (int[] g = next(at, used, run.get(0)); g != null; g = next(at, used, run.get(0))) { used[g[0]] = true; run.add(0, segs.get(g[0])[1 - g[1]]); }
      int st = 0;
      for (int k = 1; k < run.size() - 1; k++) {
        double[] a0 = run.get(k - 1), b0 = run.get(k), c0 = run.get(k + 1); double zz = (b0[0] - a0[0]) * (c0[1] - b0[1]) - (b0[1] - a0[1]) * (c0[0] - b0[0]), dd = (b0[0] - a0[0]) * (c0[0] - b0[0]) + (b0[1] - a0[1]) * (c0[1] - b0[1]);
        if (Math.abs(Math.atan2(zz, dd)) > 0.6) { runs.add(run.subList(st, k + 1).toArray(new double[0][])); st = k; }
      }
      runs.add(run.subList(st, run.size()).toArray(new double[0][]));
    }
    ArrayList<double[][]> out = new ArrayList<>(); for (double[][] r : runs) out.add(simplifyRun(r, 0.1)); return out;
  }
  static int[] next(HashMap<String, ArrayList<int[]>> at, boolean[] used, double[] p) { ArrayList<int[]> L = at.get(key(p)); if (L != null) for (int[] ie : L) if (!used[ie[0]]) return ie; return null; }

  /** a golden trim band: the picture laid along the strip (bd.rt = its angle), P in drawing space, tf maps strip-local points to it */
  public static boolean trimPoly(Painter dr, double[][] P, Band bd, Tf tf, double alpha) {
    if (bd.trim < 0 || bd.trim >= Art.TRIM.size() || P.length < 3) return false;
    Art.Trim A = Art.TRIM.get(bd.trim);
    double ph = (Jx.tr(bd.rt) ? bd.rt : 0) * RAD, ux = Math.cos(ph), uy = Math.sin(ph), vx = -uy, vy = ux, s = bd.t / A.h;
    double ox = -vx * bd.t / 2, oy = bd.y - vy * bd.t / 2; double[] O = pt(tf, ox, oy), X = pt(tf, ox + ux, oy + uy), Y = pt(tf, ox + vx, oy + vy), c = bd.tint != null ? bd.tint : WHITE;
    dr.tex(P, "trim:" + bd.trim, Math.round(c[0]), Math.round(c[1]), Math.round(c[2]), alpha, new double[] { (X[0] - O[0]) * s, (X[1] - O[1]) * s, (Y[0] - O[0]) * s, (Y[1] - O[1]) * s, O[0], O[1] });
    return true;
  }
  /** side bands: coloured strips cut to the shape of the hull blocks. m = texture matrix of the ship */
  public static void bands(Painter dr, List<Blk> blocks, List<Band> bands, Tf tf, double z, double a, double[] m) { bands(dr, blocks, bands, tf, z, a, m, null); }
  public static void bands(Painter dr, List<Blk> blocks, List<Band> bands, Tf tf, double z, double a, double[] m, Bands.Cache cache) {
    ArrayList<Block> bl = new ArrayList<>(blocks.size());
    for (Blk k : blocks) { Block b = new Block(); b.pts = k.pts; b.alive = k.alive; bl.add(b); }
    for (Bands.Poly q : Bands.polys(bl, bands, cache)) {
      Band bd = bands.get(q.bi); if (bd.gs) continue;
      double[][] P = map(tf, q.pts);
      if (bd.isTrim()) { if (!trimPoly(dr, P, bd, tf, a)) poly(dr, P, rgb(bd.tint != null ? bd.tint : c(200, 150, 40), 1), a, null); continue; }
      int tex = bd.tex != Integer.MIN_VALUE && bd.tex >= 0 && m != null ? bd.tex : -1;
      double[] col = BAND_COLS[bd.c];
      if (tex >= 0) { if (!texPoly(dr, P, tex, bd.tint, 1, a, m, null)) poly(dr, P, rgb(woodAvg(tex, bd.tint), 1), a, null); col = woodAvg(tex, bd.tint); }
      else { if (bd.tint != null) col = bd.tint; poly(dr, P, rgb(col, 1), a, null); }
      double[] ec = rgb(col, 0.45); double th = Math.min(1.4, Math.max(0.15, bd.t * 0.2)) * (z > 0 ? z : 1);      // a thin band gets a thin edge line (a fixed 1.4 swamped it when zoomed in)
      for (double[][] run : bandEdgeRuns(q, bd)) {
        if (run.length == 2) { double[] a0 = pt(tf, run[0][0], run[0][1]), b0 = pt(tf, run[1][0], run[1][1]); line(dr, a0[0], a0[1], b0[0], b0[1], th, ec, a, null); continue; }
        poly(dr, ribbonPoly(run, th), ec, a, tf);
      }
    }
  }

  // ---------- windows
  static boolean isArchWin(int s) { return s >= 0 && s % 4 == 1; }
  public static double[][] windowPoly(double x, double y, double w, double h, int s, double grow, double deg) {
    double[][] P = windowPoly(x, y, w, h, s, grow); if (deg == 0) return P; double c = Math.cos(Math.toRadians(deg)), sn = Math.sin(Math.toRadians(deg));
    for (double[] q : P) { double dx = q[0] - x, dy = q[1] - y; q[0] = x + dx * c - dy * sn; q[1] = y + dx * sn + dy * c; } return P;
  }
  public static double[][] windowPoly(double x, double y, double w, double h, int s, double grow) {
    double hw = w / 2 + grow, hh = h / 2 + grow;
    if (isArchWin(s)) { ArrayList<double[]> P = new ArrayList<>(); P.add(new double[] { x - hw, y + hh }); P.add(new double[] { x + hw, y + hh }); double sy = y - hh + hw; for (int i = 0; i <= 10; i++) { double a = (i / 10.0) * Math.PI; P.add(new double[] { x + Math.cos(a) * hw, sy - Math.sin(a) * hw }); } return P.toArray(new double[0][]); }
    return new double[][] { { x - hw, y - hh }, { x + hw, y - hh }, { x + hw, y + hh }, { x - hw, y + hh } };
  }
  public static void windows(Painter dr, List<WinRt> wins, Tf tf, double z, double a) {
    int N = Art.WIN.size();
    for (WinRt w : wins) {
      if (w.host != null && !w.host.alive) continue;
      int si = (int) w.s, idx = ((si % N) + N) % N; Art.Win sp = Art.WIN.get(idx);
      double ox = w.fl ? w.x + w.w / 2 : w.x - w.w / 2, ex = (w.fl ? -1 : 1) * w.w / sp.w, oy = w.y - w.h / 2, ey = w.h / sp.h;
      double ca = Math.cos(Math.toRadians(w.a)), sa = Math.sin(Math.toRadians(w.a));
      double[] ro = { w.x + (ox - w.x) * ca - (oy - w.y) * sa, w.y + (ox - w.x) * sa + (oy - w.y) * ca }, ru = { ex * ca, ex * sa }, rv = { -ey * sa, ey * ca };
      double[] o = pt(tf, ro[0], ro[1]), eu = pt(tf, ro[0] + ru[0], ro[1] + ru[1]), ev = pt(tf, ro[0] + rv[0], ro[1] + rv[1]);
      double[][] q = map(tf, windowPoly(w.x, w.y, w.w, w.h, -1, 0, w.a));
      dr.tex(q, "win:" + idx, 255, 255, 255, a, new double[] { eu[0] - o[0], eu[1] - o[1], ev[0] - o[0], ev[1] - o[1], o[0], o[1] });
    }
  }

  // ---------- paint and balustrades
  public static void paint(Painter dr, List<PaintRt> list, int layer, double a, Tf tf, double[] m) {
    for (PaintRt p : list) if ((p.z == 0 ? 0 : 1) == layer) paintOne(dr, p, a, tf, m);
  }
  public static void paintOne(Painter dr, PaintRt p, double a, Tf tf, double[] m) {
    if (p.host != null && !p.host.alive) return;
    Look lk = new Look(); lk.tex = p.tex; lk.tint = p.tint; lk.m = m; lk.inner = p.inner; lk.fresh = p.fresh;
    Gfx.block(dr, p.pts, p.mat != null ? p.mat : "oak", 1, tf, a, lk);
  }
  // ---------- draw depth: every part has a number (z); higher is drawn later = in front. Equal numbers: hull, bands, paint, balustrades, windows.
  public static final int NO_D = Integer.MIN_VALUE, K_BLOCK = 0, K_BAND = 1, K_PAINT = 2, K_RAIL = 3, K_WIN = 4, K_INNER = 5;
  public static int dBlock(int d) { return d == NO_D ? 0 : d; }
  public static int dBand(int d) { return d == NO_D ? 0 : d; }
  public static int dPaint(PaintRt p) { return p.d != NO_D ? p.d : p.z == 0 ? -1 : 1; }
  public static int dRail(int d) { return d == NO_D ? 3 : d; }
  public static int dWin(int d) { return d == NO_D ? 4 : d; }
  public static final class Layers {
    final ArrayList<Object[]> ops = new ArrayList<>(); int seq;
    public void add(int d, int kind, Runnable r) { ops.add(new Object[] { d, kind, seq++, r }); }
    public void run() {
      ops.sort((x, y) -> { int c = Integer.compare((Integer) x[0], (Integer) y[0]); if (c == 0) c = Integer.compare((Integer) x[1], (Integer) y[1]); return c != 0 ? c : Integer.compare((Integer) x[2], (Integer) y[2]); });
      for (Object[] o : ops) ((Runnable) o[3]).run(); ops.clear(); seq = 0;
    }
  }
  /** the paint, balustrades, bands and windows of a ship as depth-sorted operations */
  public static void addDecor(Layers L, Painter dr, List<PaintRt> paint, List<RailRt> rails, List<WinRt> wins, List<Blk> blocks, List<Band> bands, Tf tf, double z, double a, double[] m) { addDecor(L, dr, paint, rails, wins, blocks, bands, tf, z, a, m, null); }
  public static void addDecor(Layers L, Painter dr, List<PaintRt> paint, List<RailRt> rails, List<WinRt> wins, List<Blk> blocks, List<Band> bands, Tf tf, double z, double a, double[] m, Bands.Cache cache) {
    if (paint != null) for (PaintRt p : paint) L.add(dPaint(p), K_PAINT, () -> paintOne(dr, p, a, tf, m));
    if (rails != null) for (RailRt r : rails) L.add(dRail(r.d), K_RAIL, () -> rails(dr, java.util.Collections.singletonList(r), tf, z, a));
    if (wins != null) for (WinRt w : wins) L.add(dWin(w.d), K_WIN, () -> windows(dr, java.util.Collections.singletonList(w), tf, z, a));
    if (bands != null && !bands.isEmpty()) for (Band b : bands) L.add(dBand(b.d), K_BAND, () -> bands(dr, blocks, java.util.Collections.singletonList(b), tf, z, a, m, cache));
  }
  public static final double[][] BALUSTER = svg("-0.3,0 -0.3,-0.14 -0.55,-0.24 -0.55,-0.46 -0.28,-0.58 -0.3,-0.78 -0.45,-0.82 -0.45,-1 0.45,-1 0.45,-0.82 0.3,-0.78 0.28,-0.58 0.55,-0.46 0.55,-0.24 0.3,-0.14 0.3,0");
  public static final double[][] FINIAL = svg("0,-6.2 2.2,-5.6 3.2,-3.8 2.6,-1.8 3.4,-0.6 3.4,1.2 -3.4,1.2 -3.4,-0.6 -2.6,-1.8 -3.2,-3.8 -2.2,-5.6");
  static double[][] svg(String s) { String[] t = s.trim().split("\\s+"); double[][] r = new double[t.length][]; for (int i = 0; i < t.length; i++) { String[] q = t[i].split(","); r[i] = new double[] { Double.parseDouble(q[0]), Double.parseDouble(q[1]) }; } return r; }
  static double[][] scaleAt(double[][] S, double x, double y, double sx, double sy) { double[][] r = new double[S.length][]; for (int i = 0; i < S.length; i++) r[i] = new double[] { x + S[i][0] * sx, y + S[i][1] * sy }; return r; }
  public static void rails(Painter dr, List<RailRt> rails, Tf tf, double z, double a) {
    for (RailRt r : rails) {
      double[] base = r.rgb, col = base, dk = rgb(base, 0.5), lt = rgb(base, 1.2);
      ArrayList<PillarRt> ps = new ArrayList<>(); for (PillarRt p : r.pillars) if (p.host == null || p.host.alive) ps.add(p);
      for (int i = 0; i + 1 < ps.size(); i++) {
        PillarRt p = ps.get(i), q = ps.get(i + 1); if (q.j != p.j + 1) continue;
        for (double[] ot : new double[][] { { r.h - 1.2, 2.4 }, { 3.5, 1.8 } }) {
          double[] u = pt(tf, p.x, p.y - ot[0]), v = pt(tf, q.x, q.y - ot[0]);
          line(dr, u[0], u[1], v[0], v[1], (ot[1] + 1.2) * z, dk, a, null); line(dr, u[0], u[1], v[0], v[1], ot[1] * z, col, a, null);
        }
      }
      for (PillarRt p : ps) {
        if (p.link != null) for (double[] ot : new double[][] { { p.link[2] - 1.2, 2.4 }, { 3.5, 1.8 } }) {
          double[] u = pt(tf, p.x, p.link[1] - ot[0]), v = pt(tf, p.link[0], p.link[1] - ot[0]);
          line(dr, u[0], u[1], v[0], v[1], (ot[1] + 1.2) * z, dk, a, null); line(dr, u[0], u[1], v[0], v[1], ot[1] * z, col, a, null);
        }
        if (p.end) {
          double top = p.y - p.h + 6.2;
          poly(dr, new double[][] { { p.x - 3.9, p.y }, { p.x - 3.9, top }, { p.x + 3.9, top }, { p.x + 3.9, p.y } }, dk, a, tf);
          poly(dr, new double[][] { { p.x - 3, p.y - 0.8 }, { p.x - 3, top }, { p.x + 3, top }, { p.x + 3, p.y - 0.8 } }, col, a, tf);
          poly(dr, new double[][] { { p.x - 3.4, p.y }, { p.x - 3.4, p.y - 3.2 }, { p.x + 3.4, p.y - 3.2 }, { p.x + 3.4, p.y } }, lt, a, tf);
          poly(dr, scaleAt(FINIAL, p.x, top, 1.2, 1.2), dk, a, tf);
          poly(dr, scaleAt(FINIAL, p.x, top, 1, 1), lt, a, tf);
        } else {
          poly(dr, scaleAt(BALUSTER, p.x, p.y, 5.6, p.h + 1.2), dk, a, tf);
          poly(dr, scaleAt(BALUSTER, p.x, p.y, 4.4, p.h), col, a, tf);
        }
      }
    }
  }
}
