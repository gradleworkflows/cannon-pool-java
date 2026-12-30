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
  /** the cutaway view: a gun port is an open hole (nothing dark behind it), the gun inside shows through it */
  public static boolean CUT;
  /** guns pulled in (not fight time): lidded ports show their closed lid and no barrel */
  public static boolean STOW;
  /** how far the lid of the next lidded port is up (0 shut .. 1 fully raised); -1 = not animated: STOW decides (shut or fully open) */
  public static double OPENP = -1;
  /** how far the two half-port boards are slotted round the barrel (0 away .. 1 in place) */
  public static double HALFP;
  /** the shadow a lifted lid throws on the hull: screen offset per unit of lift (from the sun of the design) */
  public static double SUNX = -0.1, SUNY = 0.9;
  /** a fitting on the top rail for the next deck gun: 1 bulwark notch, 2 swivel-gun socket (read and reset by cannon()) */
  public static int RAIL;
  /** how rusty the next gun is drawn (0..1), set by the caller */
  public static double RUST;
  public static final String[] LIDS = { "open (no lid)", "full lid (top-hinged)", "half-port (shutters)", "scuttle lid (with a flap)", "dummy / false port", "sweep port (oar, shut)", "cable port (open, rope)", "ballast port (big, shut)", "musket loophole (slit)", "chase window (glazed sash, lifts out)" };
  public static final class Bnd { public double t; public double[] col; public int pass; public int shape, lid; public double[] frame, frame0; public double fw = 2; public int style, wood;
    public Bnd(double t, double[] col, int pass) { this.t = t; this.col = col; this.pass = pass; frame = frame0 = rgb(col, 0.45); }
    public Bnd(Band bd, double t, int pass) { this(t, BAND_COLS[Math.max(0, Math.min(BAND_COLS.length - 1, bd.c))], pass); shape = bd.pk; lid = bd.lid; style = bd.pst; wood = bd.pwd; if (bd.pf >= 0) frame = BAND_COLS[Math.min(BAND_COLS.length - 1, bd.pf)]; if (bd.pw > 0) fw = bd.pw; } }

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
    if (!Carriage.has("lift_screw")) return; double e = SCREW, el = Math.min(80, Math.toDegrees(Math.asin(Math.min(1, Math.abs(Math.sin(Math.toRadians(aimDeg))))))), bx = Carriage.BX, by = Carriage.BY;      // the elevation above the horizon: a gun that faces left has an aim near -180 (the screw drawing blew up there: thousands of thread dots, a frame took seconds)
    Carriage.BX = t.ph(); Carriage.BY = ((System.nanoTime() / 1e9) * 1.3 * e + el / 90) % 1; Carriage.draw(dr, "lift_screw", tl, t.wid, el / 90, wx, wy, dx >= 0 ? 1 : -1, upx, upy, tf, GA, null); Carriage.BX = bx; Carriage.BY = by;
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
  /** no port frame round the guns of the side bands: the holes belong to the outer wall layers only (the inside layers show the gun standing in the open) */
  public static boolean NOFRAME = false;
  /** a gun: (bx,by) = mount base on the deck, the pivot sits ph "up" along (upx,upy); bnd = the port of a side band (then (bx,by) is the port centre) */
  public static void cannon(Painter dr, double bx, double by, double aimDeg, int type, int team, Tf tf, double z, double upx, double upy, Bnd bnd) {
    int rail = RAIL; RAIL = 0; double ls0 = LEN; cannon0(dr, bx, by, aimDeg, type, team, tf, z, upx, upy, bnd);
    if (bnd == null && rail > 0 && Data.CANNONS[type] != null) railFit(dr, rail, bx, by, Math.cos(aimDeg * RAD), upx, upy, Data.CANNONS[type], Data.CANNONS[type].len * ls0, tf);       // the notch slab / the socket post, drawn after the gun: the barrel lies in the notch, the gun sits on the post
  }
  static void cannon0(Painter dr, double bx, double by, double aimDeg, int type, int team, Tf tf, double z, double upx, double upy, Bnd bnd) {
    if (type == 9 && SCREW > 0) aimDeg -= Math.signum(aimDeg) * 2.4 * SCREW;                                                                              // the screw lifts the breech a little (the angle drops) while it works; the quoin then takes the weight
    double ls = LEN; LEN = 1; boolean full = FULL; FULL = false; double crane = CRANE; CRANE = 0; Cannon t = Data.CANNONS[type]; double tl = t.len * ls; double a = aimDeg * RAD, dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx;
    double[] barrel = team == 0 ? c(74, 78, 88) : c(100, 58, 58), wood = c(120, 84, 48);
    double sx = -upy, sy = upx;
    LIDWOOD = bnd != null && bnd.style == 2 && bnd.wood >= 0 ? bnd.wood : 7;
    if (bnd != null) {
      boolean old = false;       // square ports keep the plain look they always had
      double hs = Math.min(Data.portSize(t) * (bnd.lid == 5 ? 0.55 : bnd.lid == 6 ? 0.85 : bnd.lid == 7 ? 1.5 : bnd.lid == 8 ? 0.45 : 1) + (old || !(t.sideArt != null && Jx.tr(t.sk)) ? 0 : t.wid * (t.sk - 1)), bnd.t - 2) / 2;
      if (old && bnd.pass != 2) { poly(dr, sq(bx, by, sx, sy, upx, upy, hs + 2), rgb(bnd.col, 0.45), GA, tf); poly(dr, sq(bx, by, sx, sy, upx, upy, hs), DARK, GA, tf); }
      else if (bnd.pass != 2) {
        double a0 = hs * (bnd.shape == 3 ? 1.3 : 1) * (bnd.lid == 8 ? 1.6 : 1), b0 = hs * (bnd.shape == 3 ? 0.8 : 1) * (bnd.lid == 8 ? 0.35 : 1), fw = bnd.fw;
        if (!NOFRAME) portFrame(dr, bnd, bx, by, sx, sy, upx, upy, a0, b0, fw, tf);
        if (!CUT && !NOFRAME && lidClosed(bnd)) { lid(dr, bnd, bx, by, sx, sy, upx, upy, a0, b0, tf); }
        else if (!CUT && !NOFRAME) {
        double lu = lidUp(bnd), hp = HALFP; HALFP = 0;
        poly(dr, portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0, b0, 0), c(12, 10, 10), GA, tf);
        poly(dr, portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0 * 0.84, b0 * 0.8, -b0 * 0.14), DARK, GA, tf);
        if (bnd.lid == 9 && lu > 0.02) windowSash(dr, bnd, bx, by, sx, sy, upx, upy, a0, b0, tf, lu);
        else if (lu > 0.02 && lu < 1.001) liftedLid(dr, bnd, bx, by, sx, sy, upx, upy, a0, b0, tf, lu);
        if (bnd.lid == 2 && hp > 0.02) halfBoards(dr, bnd, bx, by, sx, sy, upx, upy, a0, b0, Math.max(2, t.wid * 0.62), hp, tf);
        if (bnd.lid == 6) { line(dr, bx - sx * a0 * 0.9, by - sy * a0 * 0.9 + 1, bx + sx * a0 * 0.9, by + sy * a0 * 0.9 + 1, 3.2, c(150, 126, 84), GA, tf); line(dr, bx - sx * a0 * 0.9, by - sy * a0 * 0.9 + 1, bx + sx * a0 * 0.9, by + sy * a0 * 0.9 + 1, 1, c(96, 78, 50), GA, tf); }       // the cable runs out through it
        }                   // the lit lower part of the opening: the top is in shadow
      }
      if (bnd.pass == 1) return;
      if (!CUT && !NOFRAME && (lidClosed(bnd) || bnd.lid == 6 || bnd.lid == 8)) return;
      double L = Data.bandBarrel(t, aimDeg) * ls, w = t.wid / 2, side = dx >= 0 ? 1 : -1, gx = bx, gy = by;
      if (full) { L = tl; gx = bx - dx * 0.4 * tl; gy = by - dy * 0.4 * tl; }
      double[][] open = null; double[] plane = null, shd = null;
      if (!full) { double a0 = hs * (bnd.shape == 3 ? 1.3 : 1), b0 = hs * (bnd.shape == 3 ? 0.8 : 1); open = portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0 * 0.94, b0 * 0.94, 0); double e0 = Math.min(hs * 0.8, L * 0.55); plane = new double[] { bx + dx * e0, by + dy * e0, dx, dy }; shd = new double[4]; for (int k = 0; k < 4; k++) shd[k] = Math.min(hs * (0.2 + 0.3 * k) + 1, L * (0.15 + 0.16 * k) + 1); Gfx.CLIPSH = shd; Gfx.CLIPO = new double[] { bx, by, dx, dy }; }
      Gfx.CLIP = open; Gfx.CLIPPL = plane;
      Gfx.LNOM = full ? 0 : tl;
      boolean artOk = t.sideArt != null && Gfx.gunArt(dr, t.sideArt, bx, by, dx, dy, L, t.wid * (Jx.tr(t.sk) ? t.sk : 1), tf, GA, team == 1 ? c(255, 205, 195) : RUST > 0.02 ? c(255, 250 - 70 * RUST, 250 - 150 * RUST) : null, full);
      Gfx.CLIP = null; Gfx.CLIPPL = null; Gfx.CLIPSH = null;
      if (!artOk) { double[][] qd = new double[][] { { gx - dx * 3 + nx * w, gy - dy * 3 + ny * w }, { gx + dx * L + nx * (w - 1), gy + dy * L + ny * (w - 1) }, { gx + dx * L - nx * (w - 1), gy + dy * L - ny * (w - 1) }, { gx - dx * 3 - nx * w, gy - dy * 3 - ny * w } }; if (open != null) { for (double[][] pc : new double[][][] { Gfx.clipHalf(qd, plane[0], plane[1], dx, dy, true), Gfx.clipConvex(Gfx.clipHalf(qd, plane[0], plane[1], dx, dy, false), open) }) if (pc.length >= 3) poly(dr, pc, rgb(barrel, 1), GA, tf); } else poly(dr, qd, rgb(barrel, 1), GA, tf); }
      if (!artOk) line(dr, gx + dx * (L - 3), gy + dy * (L - 3), gx + dx * L, gy + dy * L, t.wid + 2, rgb(barrel, 1.4), GA, tf);
      // the breech is inside the port: the back of the barrel sinks into the dark (shade only on the barrel itself, see Gfx.gunArt for the picture)
      if (!artOk && open != null) { double[][] qd = new double[][] { { gx - dx * 3 + nx * w, gy - dy * 3 + ny * w }, { gx + dx * L + nx * (w - 1), gy + dy * L + ny * (w - 1) }, { gx + dx * L - nx * (w - 1), gy + dy * L - ny * (w - 1) }, { gx - dx * 3 - nx * w, gy - dy * 3 - ny * w } };
        for (double e : shd) { double[][] pc = Gfx.clipConvex(Gfx.clipHalf(qd, bx + dx * e, by + dy * e, dx, dy, false), open); if (pc.length >= 3) poly(dr, pc, c(12, 10, 10), GA * 0.34, tf); } }
      return;
    }
    double ph0 = t.ph(), px = bx + upx * ph0, py = by + upy * ph0;
    if (t.forged) poly(dr, new double[][] { { bx + sx * (8 + t.wid * 0.3), by + sy * (8 + t.wid * 0.3) }, { px + sx * (6 + t.wid * 0.25), py + sy * (6 + t.wid * 0.25) }, { px - sx * (6 + t.wid * 0.25), py - sy * (6 + t.wid * 0.25) }, { bx - sx * (8 + t.wid * 0.3), by - sy * (8 + t.wid * 0.3) } }, rgb(wood, 1), GA, tf);
    if (t.art != null && Art.can(t.art) != null) {
      Art.Can A = Art.can(t.art); double s = tl / Jx.hypot(A.mx - A.px, A.my - A.py); double nat = t.art.equals("mallet") || t.art.equals("rodman") || t.art.equals("basilisk") || t.art.equals("jaivana") || t.art.equals("pocketpistol") || t.art.equals("tsar") || t.art.equals("pumhart") || t.art.equals("dardanelles") || t.art.equals("dulle_griet") || t.art.equals("paixhans") || t.art.equals("dahlgren20") || t.art.equals("dahlgren32") || t.art.equals("dahlgren8") || t.art.equals("dahlgren8r") || t.art.equals("dahlgren11") || t.art.equals("dahlgren_r20") || t.art.equals("dahlgren_r30") || t.art.equals("dahlgren_r50") || t.art.equals("dahlgren_r80") || t.art.equals("dahlgren_r150") || t.art.equals("dahlgren_r12in") || t.art.startsWith("dahlgren_h") || t.art.startsWith("dahlgren10") || t.art.startsWith("dahlgren9") || t.art.startsWith("dahlgren13") || t.art.startsWith("dahlgren15") || t.art.startsWith("paix_") || t.art.startsWith("thanjavur") ? -1 : 1;
      double[] tn = team == 1 ? c(255, 205, 195) : RUST > 0.02 ? c(255, 250 - 70 * RUST, 250 - 150 * RUST) : null; boolean mr = (dx >= 0 ? 1 : -1) != nat;
      boolean ok = true; for (String k : new String[] { t.art0, t.art, t.art2, t.art3 }) if (k != null && Art.can(k) == null) ok = false;
      if (ok) {
        double mm = mr ? -1 : 1, el0 = Jx.hypot(A.mx - A.px, A.my - A.py), lx0 = mm * (A.mx - A.px) / el0, ly0 = (A.my - A.py) / el0;
        // the carriage stands on the deck: it turns with the deck's 'up' (upx, upy), or it would stay upright while the ship heels and seem to hover
        double cf = -upy, sf = upx, lx = lx0 * cf - ly0 * sf, ly = lx0 * sf + ly0 * cf;
        if (t.screw && !"mallet".equals(t.art)) { double ox0 = Double.isNaN(A.bx) ? 0 : mm * s * (A.px - A.bx), oy0 = Double.isNaN(A.bx) ? 0 : s * (A.py - A.by); screwMount(dr, t, tl, px, py, px + ox0 * cf - oy0 * sf, py + ox0 * sf + oy0 * cf, dx, dy, upx, upy, s, tf, aimDeg); }       // the screw is inside the carriage and comes out of its top: drawn first, so the bed, wheels and barrel cover it
        if (t.art0 != null) Gfx.sprite(dr, t.art0, px, py, lx, ly, mr, s, tf, GA, tn);
        double ox = Double.isNaN(A.bx) ? 0 : mm * s * (A.px - A.bx), oy = Double.isNaN(A.bx) ? 0 : s * (A.py - A.by);
        double wx = px + ox * cf - oy * sf, wy = py + ox * sf + oy * cf;
        if (crane > 0.55 && Data.craneKey(t) != null && !NOCRANE && Carriage.has("crane_" + Data.craneKey(t))) craneBlock(dr, t, tl, ls, ph0, bx, by, wx, wy, dx, dy, mr, s, upx, upy, tf, crane, tn, 1);   // going into the muzzle the shell is behind the barrel
        if ("mallet".equals(t.art) && Art.can("mallet_c") != null) malletQuoin(dr, px, py, wx, wy, dx, dy, lx, ly, mr, s, tf, aimDeg);
        if (Gfx.sprite(dr, t.art, wx, wy, dx, dy, mr, s, tf, GA, tn)) {
          if (t.art2 != null) Gfx.sprite(dr, t.art2, px, py, lx, ly, mr, s, tf, GA, tn);
          if ("mallet".equals(t.art) && Art.can("mallet_c") != null) malletScrew(dr, px, py, wx, wy, dx, dy, lx, ly, mr, s, tf, aimDeg);
          if (t.art3 != null) Gfx.sprite(dr, t.art3, px, py, lx, ly, mr, s, tf, GA, tn);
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
  /** a port outline: kind 0 square, 1 round, 2 arched (flat sill, round top), 3 wide; a = half width, b = half height, dv = shift along "up" */
  public static double[][] portPoly(int kind, double bx, double by, double sx, double sy, double upx, double upy, double a, double b, double dv) {
    double cx = bx + upx * dv, cy = by + upy * dv; ArrayList<double[]> L = new ArrayList<>();
    if (kind == 1) { int n = 40; for (int i = 0; i < n; i++) { double q = i * 2 * Math.PI / n, u = Math.cos(q) * a, v = Math.sin(q) * b; L.add(new double[] { cx + sx * u + upx * v, cy + sy * u + upy * v }); } }
    else if (kind == 2) { L.add(new double[] { cx + sx * a - upx * b, cy + sy * a - upy * b }); int n = 10; for (int i = 0; i <= n; i++) { double q = i * Math.PI / n, u = Math.cos(q) * a, v = Math.sin(q) * b * 0.9 + b * 0.1; L.add(new double[] { cx + sx * u + upx * v, cy + sy * u + upy * v }); } L.add(new double[] { cx - sx * a - upx * b, cy - sy * a - upy * b }); }
    else { double r = kind == 3 ? Math.min(a, b) * 0.25 : 0; if (r < 0.5) return new double[][] { { cx + sx * a + upx * b, cy + sy * a + upy * b }, { cx - sx * a + upx * b, cy - sy * a + upy * b }, { cx - sx * a - upx * b, cy - sy * a - upy * b }, { cx + sx * a - upx * b, cy + sy * a - upy * b } };
      double[][] cs = { { 1, 1 }, { -1, 1 }, { -1, -1 }, { 1, -1 } };
      for (int k = 0; k < 4; k++) for (int i = 0; i < 4; i++) { double ang = Math.atan2(cs[k][1], cs[k][0]) + (i - 1.5) * Math.PI / 6, u = cs[k][0] * (a - r) + Math.cos(ang) * r, v = cs[k][1] * (b - r) + Math.sin(ang) * r; L.add(new double[] { cx + sx * u + upx * v, cy + sy * u + upy * v }); } }
    return L.toArray(new double[0][]);
  }
  /** the frame round a port: plain colour, golden trim (bevelled rings) or wooden planks (a wood colour with the joints between the planks) */
  /** the lid is shut: a lidded port while the guns are stowed, a dummy port always */
  static boolean noGun(int lid) { return lid >= 4; }
  /** the wood of the next lid / board / fitting (the band's frame wood) */
  static int LIDWOOD;
  /** a polygon of real planks (tex 4 = the lid wood, Art.METAL_TEX = iron plate), grain along ang; flat colour if the picture is missing */
  static void wpoly(Painter dr, double[][] P, int tex, double[] flat, double shade, double alpha, Tf tf, double ang, double sc) {
    int t = tex == 4 ? LIDWOOD : tex; double[] o0 = Gfx.pt(tf, P[0][0], P[0][1]), o1 = Gfx.pt(tf, P[0][0] + 1, P[0][1]); double zs = Math.max(1e-6, Math.hypot(o1[0] - o0[0], o1[1] - o0[1])) * Gfx.PLANK * sc;
    double ca = Math.cos(ang) * zs, sa = Math.sin(ang) * zs; boolean ok = Gfx.texPoly(dr, P, t, null, shade, alpha, new double[] { ca, sa, -sa, ca, o0[0], o0[1] }, tf);
    if (!ok) poly(dr, P, rgb(flat, shade), alpha, tf);
  }
  static double lidUp(Bnd b) { if ((b.lid < 1 || b.lid > 3) && b.lid != 9) return 0; return OPENP >= 0 ? OPENP : STOW ? 0 : 1; }
  static boolean lidClosed(Bnd b) { return b.lid == 4 || b.lid == 5 || b.lid == 7 || ((b.lid >= 1 && b.lid <= 3 || b.lid == 9) && lidUp(b) < 0.02); }
  /** a lid on its way up (or up): hinged at the top, it swings out of the wall; seen from the side it folds toward the hinge and throws a shadow on the planking; a rope hauls it. Half-port: the two boards slot round the barrel afterwards */
  static void liftedLid(Painter dr, Bnd bnd, double bx, double by, double sx, double sy, double upx, double upy, double a0, double b0, Tf tf, double op) {
    double th = op * 1.38, cs = Math.cos(th), sn = Math.sin(th), lift = sn * b0 * 0.5; double[] w = c(124, 88, 52);
    double[][] base = portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0, b0, 0), P = new double[base.length][], S = new double[base.length][];
    for (int i = 0; i < base.length; i++) { double u = (base[i][0] - bx) * sx + (base[i][1] - by) * sy, v = (base[i][0] - bx) * upx + (base[i][1] - by) * upy; double vv = b0 - (b0 - v) * cs + lift, ht = (b0 - v) * sn * 0.9 + 0.5;
      P[i] = new double[] { bx + sx * u + upx * vv, by + sy * u + upy * vv }; S[i] = new double[] { P[i][0] + SUNX * ht * 1.5, P[i][1] + SUNY * ht * 1.5 }; }
    poly(dr, S, c(6, 4, 3), GA * 0.6, tf);                                                                                                // the shadow on the hull
    wpoly(dr, P, 4, w, 0.92 - 0.2 * op, GA, tf, 0, 1);
    java.util.function.BiFunction<Double, Double, double[]> M = (u, v) -> { double vv = b0 - (b0 - v) * cs + lift; return new double[] { bx + sx * u + upx * vv, by + sy * u + upy * vv }; };
    int n = 4; for (int i = 1; i < n; i++) { double f = -1 + 2.0 * i / n; double[] p = M.apply(a0 * f, -b0 * 0.92), q = M.apply(a0 * f, b0 * 0.92); line(dr, p[0], p[1], q[0], q[1], 0.7, rgb(w, 0.32), GA, tf); }
    double[] iron = c(62, 60, 58); for (double vf : new double[] { 0.62, -0.5 }) { double[] p = M.apply(-a0 * 0.97, b0 * vf), q = M.apply(a0 * 0.97, b0 * vf); line(dr, p[0], p[1], q[0], q[1], 1.9, iron, GA, tf); line(dr, p[0], p[1] + 0.5, q[0], q[1] + 0.5, 0.6, c(150, 150, 152), GA, tf); }
    if (bnd.lid == 3) { double[] p = M.apply(0.0, b0 * 0.05); circle(dr, p[0], p[1], Math.min(a0, b0) * 0.2, rgb(w, 0.7), GA, tf, 8); }
    for (int sd = -1; sd <= 1; sd += 2) { double[] h = { bx + sx * a0 * 0.78 * sd + upx * (b0 + 0.6), by + sy * a0 * 0.78 * sd + upy * (b0 + 0.6) }; circle(dr, h[0], h[1], Math.max(1.1, a0 * 0.07), iron, GA, tf, 6); }          // the hinges stay at the top edge
    double[] r0 = M.apply(0.0, -b0 * 0.9), r1 = { bx + upx * (b0 * 2.6), by + upy * (b0 * 2.6) }; line(dr, r0[0], r0[1], r1[0], r1[1] + 0, 1.3, c(176, 150, 96), GA, tf); circle(dr, r1[0], r1[1], 1.6, c(60, 56, 50), GA, tf, 6);      // the port tackle
  }
  /** a glazed cabin-window sash in a chase port: the crew unlatch it and lift it inward, then the gun runs out. op 0 = shut, 1 = lifted out of the way (it shrinks, rises and fades into the dark of the cabin) */
  static void windowSash(Painter dr, Bnd bnd, double bx, double by, double sx, double sy, double upx, double upy, double a0, double b0, Tf tf, double op) {
    double k = 1 - op * 0.32, lift = op * b0 * 1.1, al = GA * (1 - op * 0.9); double[][] base = portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0, b0, 0), P = new double[base.length][];
    for (int i = 0; i < base.length; i++) { double u = ((base[i][0] - bx) * sx + (base[i][1] - by) * sy) * k, v = ((base[i][0] - bx) * upx + (base[i][1] - by) * upy) * k + lift; P[i] = new double[] { bx + sx * u + upx * v, by + sy * u + upy * v }; }
    poly(dr, P, c(26, 44, 60), al, tf);                                                                                                  // the glass: dark blue-green, lit from the sky
    double[][] gl = new double[P.length][]; for (int i = 0; i < P.length; i++) gl[i] = new double[] { bx + (P[i][0] - bx) * 0.86 + upx * lift * 0.14, by + (P[i][1] - by) * 0.86 + upy * lift * 0.14 };
    poly(dr, gl, c(92, 138, 164), al * 0.55, tf);
    double[] fw = c(150, 106, 62); wpoly(dr, new double[][] { { P[0][0], P[0][1] }, { P[1][0], P[1][1] }, { bx + (P[1][0] - bx) * 0.9 + upx * lift * 0.1, by + (P[1][1] - by) * 0.9 + upy * lift * 0.1 }, { bx + (P[0][0] - bx) * 0.9 + upx * lift * 0.1, by + (P[0][1] - by) * 0.9 + upy * lift * 0.1 } }, 4, fw, 0.95, al, tf, 0, 1);
    for (int i = 0; i < P.length; i++) { double[] p = P[i], q = P[(i + 1) % P.length]; line(dr, p[0], p[1], q[0], q[1], Math.max(1.4, a0 * 0.1), rgb(fw, 0.85), al, tf); }
    double[] t0 = { bx + upx * (b0 * k + lift), by + upy * (b0 * k + lift) }, t1 = { bx - upx * (b0 * k - lift), by - upy * (b0 * k - lift) }, l0 = { bx - sx * a0 * k + upx * lift, by - sy * a0 * k + upy * lift }, l1 = { bx + sx * a0 * k + upx * lift, by + sy * a0 * k + upy * lift };
    line(dr, t0[0], t0[1], t1[0], t1[1], Math.max(1, a0 * 0.07), rgb(fw, 0.85), al, tf); line(dr, l0[0], l0[1], l1[0], l1[1], Math.max(1, a0 * 0.07), rgb(fw, 0.85), al, tf);          // the muntins
    double[] gv = { bx - sx * a0 * 0.5 * k + upx * (lift - b0 * 0.6 * k), by - sy * a0 * 0.5 * k + upy * (lift - b0 * 0.6 * k) }, gw = { bx + sx * a0 * 0.1 * k + upx * (lift + b0 * 0.5 * k), by + sy * a0 * 0.1 * k + upy * (lift + b0 * 0.5 * k) };
    line(dr, gv[0], gv[1], gw[0], gw[1], 1.1, c(225, 238, 245), al * 0.5, tf);                                                          // a streak of reflection
    double[] ir = c(62, 60, 58); double lx = bx + upx * (-b0 * 0.85 * k + lift), ly = by + upy * (-b0 * 0.85 * k + lift), ang = op * Math.PI / 2; line(dr, lx - (sx * Math.cos(ang) + upx * Math.sin(ang)) * a0 * 0.18, ly - (sy * Math.cos(ang) + upy * Math.sin(ang)) * a0 * 0.18, lx + (sx * Math.cos(ang) + upx * Math.sin(ang)) * a0 * 0.18, ly + (sy * Math.cos(ang) + upy * Math.sin(ang)) * a0 * 0.18, 1.8, ir, al, tf);   // the latch turns
  }
  /** the half-port boards: an upper and a lower board slide in from above and below and close round the barrel */
  static void halfBoards(Painter dr, Bnd bnd, double bx, double by, double sx, double sy, double upx, double upy, double a0, double b0, double rn, double k, Tf tf) {
    double[] w = c(118, 82, 48), iron = c(62, 60, 58); double off = (1 - k) * b0 * 1.3;
    for (int top = 0; top < 2; top++) {
      double sg = top == 0 ? 1 : -1, y0 = sg * off; ArrayList<double[]> L = new ArrayList<>();
      L.add(new double[] { -a0, sg * b0 + y0 }); L.add(new double[] { a0, sg * b0 + y0 }); L.add(new double[] { a0, y0 });
      for (int i = 0; i <= 10; i++) { double an = Math.PI * i / 10; L.add(new double[] { rn * Math.cos(an), y0 + sg * rn * Math.sin(an) }); }
      L.add(new double[] { -a0, y0 }); double[][] P = new double[L.size()][];
      for (int i = 0; i < P.length; i++) { double u = L.get(i)[0], v = L.get(i)[1]; P[i] = new double[] { bx + sx * u + upx * v, by + sy * u + upy * v }; }
      double[][] SH = new double[P.length][]; for (int i = 0; i < P.length; i++) SH[i] = new double[] { P[i][0] + SUNX * 1.6, P[i][1] + SUNY * 1.6 };
      poly(dr, SH, c(6, 4, 3), GA * 0.35 * Math.min(1, k * 3), tf); wpoly(dr, P, 4, w, 0.88, GA * Math.min(1, k * 3), tf, 0, 1);
      for (int sd = -1; sd <= 1; sd += 2) { double u = a0 * 0.8 * sd, v = y0 + sg * b0 * 0.7; line(dr, bx + sx * u + upx * v - sx * 1.6, by + sy * u + upy * v - sy * 1.6, bx + sx * u + upx * v + sx * 1.6, by + sy * u + upy * v + sy * 1.6, 1.6, iron, GA * Math.min(1, k * 3), tf); }
    }
  }
  /** a notch in the top rail or a swivel-gun socket: the barrel lies in a U-cut of the rail slab, or sits in an iron yoke on a timberhead post */
  static void railFit(Painter dr, int kind, double bx, double by, double dx, double upx, double upy, Cannon t, double tl, Tf tf) {
    double sgn = dx >= 0 ? 1 : -1, sx = -upy * sgn, sy = upx * sgn, ph = t.ph(), wd = Math.max(3, t.wid), w = wd / 2;
    double[] wood = c(112, 78, 46), iron = c(64, 62, 60);
    if (kind == 1) {                                         // the rail slab in front of the muzzle, cut in a U round the barrel
      double dist = Math.min(tl * 0.8, tl - 2), th = Math.max(2.2, wd * 0.6), cap = ph + wd * 1.7;
      double[][] lo = quad(bx, by, sx, sy, upx, upy, dist, dist + th, 0, ph - w * 1.25), hi = quad(bx, by, sx, sy, upx, upy, dist, dist + th, ph + w * 1.25, cap);
      wpoly(dr, lo, 4, wood, 0.8, GA, tf, 0, 1); wpoly(dr, hi, 4, wood, 0.95, GA, tf, 0, 1);
      double[][] capp = quad(bx, by, sx, sy, upx, upy, dist - 1, dist + th + 1, cap, cap + 1.6); wpoly(dr, capp, 4, c(150, 106, 62), 1.0, GA, tf, 0, 1);
      line(dr, bx + sx * dist + upx * (ph - w * 1.25), by + sy * dist + upy * (ph - w * 1.25), bx + sx * (dist + th) + upx * (ph - w * 1.25), by + sy * (dist + th) + upy * (ph - w * 1.25), 0.8, rgb(wood, 0.4), GA, tf);
    } else {                                                 // swivel socket: a timberhead post, an iron collar and the yoke under the barrel
      double pw = wd * 1.3, pt = ph - w;
      wpoly(dr, quad(bx, by, sx, sy, upx, upy, -pw / 2, pw / 2, 0, pt), 4, wood, 0.9, GA, tf, 0, 1);
      wpoly(dr, quad(bx, by, sx, sy, upx, upy, -pw / 2 - 1, pw / 2 + 1, pt - 3, pt + 1.2), Art.METAL_TEX, iron, 1.0, GA, tf, 0, 1);
      for (int sd = -1; sd <= 1; sd += 2) line(dr, bx + sx * sd * pw * 0.45 + upx * pt, by + sy * sd * pw * 0.45 + upy * pt, bx + sx * sd * pw * 0.6 + upx * (ph + w * 0.8), by + sy * sd * pw * 0.6 + upy * (ph + w * 0.8), 1.8, iron, GA, tf);
    }
  }
  static double[][] quad(double bx, double by, double sx, double sy, double upx, double upy, double a, double b, double v0, double v1) {
    return new double[][] { { bx + sx * a + upx * v0, by + sy * a + upy * v0 }, { bx + sx * b + upx * v0, by + sy * b + upy * v0 }, { bx + sx * b + upx * v1, by + sy * b + upy * v1 }, { bx + sx * a + upx * v1, by + sy * a + upy * v1 } };
  }
  /** a closed lid in the port: planks, hinge at the top, a flap for the scuttle type, a painted look for the dummy */
  static void lid(Painter dr, Bnd bnd, double bx, double by, double sx, double sy, double upx, double upy, double a0, double b0, Tf tf) {
    double[] w = c(124, 88, 52); if (bnd.lid == 9) { windowSash(dr, bnd, bx, by, sx, sy, upx, upy, a0, b0, tf, 0); return; }
    wpoly(dr, portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0, b0, 0), 4, bnd.lid == 4 ? c(150, 112, 70) : w, 0.9, GA, tf, 0, 1);
    int n = 4; for (int i = 1; i < n; i++) { double f = -1 + 2.0 * i / n; line(dr, bx + sx * a0 * f - upx * b0 * 0.92, by + sy * a0 * f - upy * b0 * 0.92, bx + sx * a0 * f + upx * b0 * 0.92, by + sy * a0 * f + upy * b0 * 0.92, 0.7, rgb(w, 0.32), GA, tf); }
    line(dr, bx - sx * a0 * 0.9 + upx * b0 * 0.15, by - sy * a0 * 0.9 + upy * b0 * 0.15, bx + sx * a0 * 0.9 + upx * b0 * 0.15, by + sy * a0 * 0.9 + upy * b0 * 0.15, 0.6, rgb(w, 0.3), GA, tf);       // the seam of the half-ports
    double[] iron = c(60, 58, 56);
    if (bnd.lid != 2) for (int sd = -1; sd <= 1; sd += 2) line(dr, bx + sx * a0 * 0.55 * sd + upx * b0 * 0.85, by + sy * a0 * 0.55 * sd + upy * b0 * 0.85, bx + sx * a0 * 0.85 * sd + upx * b0 * 0.85, by + sy * a0 * 0.85 * sd + upy * b0 * 0.85, 1.3, iron, GA, tf);     // the hinges at the top
    if (bnd.lid == 3) { double[][] fl = portPoly(bnd.shape, bx, by, sx, sy, upx, upy, a0 * 0.3, b0 * 0.3, 0); wpoly(dr, fl, 4, w, 0.62, GA, tf, 0, 1); for (int i = 0; i < fl.length; i++) { double[] p = fl[i], q = fl[(i + 1) % fl.length]; line(dr, p[0], p[1], q[0], q[1], 0.9, c(30, 20, 12), GA, tf); } double[] hg = { bx + upx * b0 * 0.3, by + upy * b0 * 0.3 }; line(dr, hg[0] - sx * a0 * 0.22, hg[1] - sy * a0 * 0.22, hg[0] + sx * a0 * 0.22, hg[1] + sy * a0 * 0.22, 1.3, c(62, 60, 58), GA, tf); }       // the little flap
    if (bnd.lid == 1 || bnd.lid == 3) { double[] r = { bx - upx * b0 * 0.6, by - upy * b0 * 0.6 }; poly(dr, new double[][] { { r[0] + sx * 1.3, r[1] + sy * 1.3 }, { r[0] - sx * 1.3, r[1] - sy * 1.3 }, { r[0] - sx * 1.3 - upx * 2, r[1] - sy * 1.3 - upy * 2 }, { r[0] + sx * 1.3 - upx * 2, r[1] + sy * 1.3 - upy * 2 } }, iron, GA, tf); }
  }
  static void portFrame(Painter dr, Bnd bnd, double bx, double by, double sx, double sy, double upx, double upy, double a0, double b0, double fw, Tf tf) {
    int k = bnd.shape;
    if (CUT) {       // cutaway: the port is an open hole, only its frame is drawn as a ring (the inside shows through)
      double[] fc = bnd.style == 2 ? Gfx.woodAvg(bnd.wood, null) : bnd.style == 1 ? c(222, 176, 64) : bnd.frame; double[][] out = portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw, b0 + fw, 0), in = portPoly(k, bx, by, sx, sy, upx, upy, a0, b0, 0);
      for (int i = 0; i < out.length; i++) { double[] p = out[i], q = out[(i + 1) % out.length]; line(dr, p[0], p[1], q[0], q[1], Math.max(1, fw * 0.8), rgb(fc, 0.8), GA, tf); }
      for (int i = 0; i < in.length; i++) { double[] p = in[i], q = in[(i + 1) % in.length]; line(dr, p[0], p[1], q[0], q[1], 0.9, rgb(fc, 0.45), GA, tf); }
      return;
    }
    if (bnd.style == 1) {
      double[] g = bnd.frame0 != null && bnd.frame != bnd.frame0 ? bnd.frame : c(222, 176, 64);
      poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw + 0.7, b0 + fw + 0.7, 0), rgb(g, 0.45), GA, tf);
      poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw, b0 + fw, 0), rgb(g, 0.8), GA, tf);
      poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw * 0.62, b0 + fw * 0.62, 0), rgb(g, 1.12), GA, tf);
      poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw * 0.3, b0 + fw * 0.3, 0), rgb(g, 0.7), GA, tf);
      return;
    }
    if (bnd.style == 2) {
      double[] wd = Gfx.woodAvg(bnd.wood, null);
      double[][] out = portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw, b0 + fw, 0), in = portPoly(k, bx, by, sx, sy, upx, upy, a0, b0, 0);
      poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw + 0.7, b0 + fw + 0.7, 0), rgb(wd, 0.4), GA, tf);
      int n = out.length, step = Math.max(1, n / 8);
      boolean real = Art.tex(Gfx.woodKey(bnd.wood)) != null;
      if (!real) poly(dr, out, wd, GA, tf);
      else {                                                  // real planks of the chosen wood: each plank is a run of the frame with its grain along it
        double[] o0 = pt(tf, bx, by), o1 = pt(tf, bx + 1, by), o2 = pt(tf, bx, by + 1); double zs = Math.max(1e-6, Math.hypot(o1[0] - o0[0], o1[1] - o0[1])), sc = zs * Gfx.PLANK;
        for (int i = 0; i < n; i += step) {
          ArrayList<double[]> pc = new ArrayList<>(); int e = Math.min(n, i + step);
          for (int q = i; q <= e; q++) pc.add(out[q % n]); for (int q = e; q >= i; q--) pc.add(in[q % n]);
          double[] A = pt(tf, out[i][0], out[i][1]), B = pt(tf, out[e % n][0], out[e % n][1]); double L = Math.max(1e-6, Math.hypot(B[0] - A[0], B[1] - A[1])), ux = (B[0] - A[0]) / L * sc, uy = (B[1] - A[1]) / L * sc;
          Gfx.texPoly(dr, pc.toArray(new double[0][]), bnd.wood, null, 1, GA, new double[] { ux, uy, -uy, ux, A[0], A[1] }, tf);
        }
      }
      for (int i = 0; i < n; i += step) line(dr, in[i][0], in[i][1], out[i][0], out[i][1], 0.9, rgb(wd, 0.5), GA, tf);
      return;
    }
    poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw + 0.7, b0 + fw + 0.7, 0), rgb(bnd.frame, 0.55), GA, tf);          // a thin darker edge all round, so the frame stands out of the planking
    poly(dr, portPoly(k, bx, by, sx, sy, upx, upy, a0 + fw, b0 + fw, 0), bnd.frame, GA, tf);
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
    double[][] xr = new double[bands.size()][];
    for (Bands.Poly q : Bands.polys(bl, bands, cache)) {
      Band bd = bands.get(q.bi); if (bd.gs) continue;
      if (bd.vt > 0) { if (xr[q.bi] == null) xr[q.bi] = new double[] { 1e18, -1e18 }; for (double[] p : q.pts) { xr[q.bi][0] = Math.min(xr[q.bi][0], p[0]); xr[q.bi][1] = Math.max(xr[q.bi][1], p[0]); } }
      double[][] P = map(tf, q.pts);
      if (bd.isTrim()) { if (!trimPoly(dr, P, bd, tf, a)) poly(dr, P, rgb(bd.tint != null ? bd.tint : c(200, 150, 40), 1), a, null); continue; }
      int tex = bd.tex != Integer.MIN_VALUE && bd.tex >= 0 && m != null ? bd.tex : -1;
      double[] col = BAND_COLS[bd.c];
      if (tex >= 0) { if (!texPoly(dr, P, tex, bd.tint, 1, a, m, null)) poly(dr, P, rgb(woodAvg(tex, bd.tint), 1), a, null); col = woodAvg(tex, bd.tint); }
      else { if (bd.tint != null) col = bd.tint; poly(dr, P, rgb(col, 1), a, null); }
      double[] ec = rgb(col, 0.45); double th = Math.min(1.4, Math.max(0.15, bd.t * 0.2)) * (z > 0 ? z : 1);      // a thin band gets a thin edge line (a fixed 1.4 swamped it when zoomed in)
      for (double[][] run : bandEdgeRuns(q, bd)) {
        if (run.length == 2) { double[] a0 = pt(tf, run[0][0], run[0][1]), b0 = pt(tf, run[1][0], run[1][1]); line(dr, a0[0], a0[1], b0[0], b0[1], th, ec, a, null); continue; }
        poly(dr, ribbonPoly(run, th / (z > 0 ? z : 1)), ec, a, tf);      // this ribbon is in ship space (tf zooms it), the plain line above is in screen space: only that one takes the zoom factor
      }
    }
    for (int bi = 0; bi < bands.size(); bi++) if (xr[bi] != null) sideDetails(dr, bl, bands.get(bi), xr[bi], tf, a, m);
  }
  /** things hung on the side along a band: vertical ribs between the ports, channels with chain plates and deadeyes, an entry ladder */
  static void sideDetails(Painter dr, List<Block> bl, Band bd, double[] xr, Tf tf, double a, double[] m) {
    double[] col0 = bd.vc >= 0 ? BAND_COLS[Math.min(BAND_COLS.length - 1, bd.vc)] : bd.tint != null ? bd.tint : BAND_COLS[Math.max(0, Math.min(BAND_COLS.length - 1, bd.c))];
    final double[] col = bd.vst == 1 && bd.vc < 0 ? rgb(c(222, 176, 64), bd.vk) : rgb(col0, bd.vk);
    double st = Math.max(bd.vt == 3 ? 1 : 6, bd.vs), h = Math.max(4, bd.vh), w = Math.max(1, bd.vw);
    double[] dark = rgb(col, 0.45), iro = c(36, 34, 38), hi = rgb(col, 1.18);
    double[] tn = { Math.min(255, 255 * bd.vk), Math.min(255, 255 * bd.vk), Math.min(255, 255 * bd.vk) };
    java.util.function.Consumer<double[][]> fill = P -> {      // one piece of a detail, in the chosen material
      if (bd.vst == 2 && m != null && texPoly(dr, map(tf, P), bd.vwd, tn, 1, a, m, null)) return;
      poly(dr, P, bd.vst == 2 ? woodAvg(bd.vwd, null) : col, a, tf);
      if (bd.vst == 1) { double[] c0 = P[0], c2 = P[2]; line(dr, c0[0], c0[1], P[1][0], P[1][1], 0.5, hi, a, tf); }
    };
    double[] bx0 = Bands.detailXs(bd, xr);       // in the gaps between the guns when the band has guns; moved ones carry their offset
    for (int xi = 0; xi < bx0.length; xi++) {
      double x = bx0[xi] + (bd.vo != null && xi < bd.vo.length ? bd.vo[xi] : 0);
      if (x < xr[0] - 0.01 || x > xr[1] + 0.01) continue;
      double yc = Bands.yAt(bd, x), tt = Bands.tAt(bd, x); boolean in = false; for (Block k : bl) if (Geo.pointInPolyAny(k.pts, x, yc)) { in = true; break; }
      if (!in) continue;
      double ht = 1e18, hb = -1e18; for (Block k : bl) { double[] sp = Geo.vSpan(k.pts, x); if (sp != null) { ht = Math.min(ht, sp[0]); hb = Math.max(hb, sp[1]); } }   // nothing is hung above the sheer or below the keel
      double sl = (Bands.yAt(bd, x + 2) - Bands.yAt(bd, x - 2)) / 4, ca = 1 / Math.sqrt(1 + sl * sl), sa = sl * ca;      // the slope of the band here: the horizontal things lie along it
      if (bd.vt == 1) {                                          // a vertical rib: a timber from above the band to below it
        double y0 = Math.max(ht, yc - h / 2), y1 = Math.min(hb, yc + h / 2); if (y1 - y0 < 2) continue;
        poly(dr, new double[][] { { x - w / 2 - 0.7, y0 }, { x + w / 2 + 0.7, y0 }, { x + w / 2 + 0.7, y1 }, { x - w / 2 - 0.7, y1 } }, dark, a, tf);
        fill.accept(new double[][] { { x - w / 2, y0 }, { x + w / 2, y0 }, { x + w / 2, y1 }, { x - w / 2, y1 } });
        if (bd.vst != 2) poly(dr, new double[][] { { x - w / 2, y0 }, { x - w / 2 + Math.max(0.5, w * 0.25), y0 }, { x - w / 2 + Math.max(0.5, w * 0.25), y1 }, { x - w / 2, y1 } }, hi, a, tf);
      } else if (bd.vt == 2) {                                   // a channel (the ledge the shrouds are spread on): it lies along the band, with the chain plates hanging from it and their deadeyes
        double cw = Math.max(14, w * 6), ct = Math.max(2, Math.min(4, tt * 0.12));
        double[][] lg = new double[4][], lo = new double[4][]; double[][] cs = { { -1, -0.5 }, { 1, -0.5 }, { 1, 0.5 }, { -1, 0.5 } };
        for (int k = 0; k < 4; k++) { double lx = cs[k][0] * cw / 2, ly = cs[k][1] * ct; lg[k] = new double[] { x + lx * ca - ly * sa, yc + lx * sa + ly * ca }; lo[k] = new double[] { x + (lx + cs[k][0] * 0.7) * ca - (ly + cs[k][1] * 1.4) * sa, yc + (lx + cs[k][0] * 0.7) * sa + (ly + cs[k][1] * 1.4) * ca }; }
        poly(dr, lo, dark, a, tf); fill.accept(lg);
        for (int k = -1; k <= 1; k += 2) { double cx = x + k * cw * 0.28 * ca, ya = yc + k * cw * 0.28 * sa + ct / 2, yb = Math.min(hb, ya + h); if (yb - ya < 2) continue;
          line(dr, cx, ya, cx, yb, Math.max(0.5, w * 0.25), iro, a, tf);
          circle(dr, cx, ya + 1.6, 1.5, iro, a, tf, 8); circle(dr, cx, ya + 1.6, 0.6, rgb(col, 0.8), a, tf, 6); circle(dr, cx, yb, 1.3, iro, a, tf, 8); }
      } else if (bd.vt == 3) {                                   // an entry ladder, in one of several types; its size is the width / height of the details
        double lw = Math.max(5, w * 2.4), y0 = Math.max(ht, yc - h / 2), y1 = Math.min(hb, yc + h / 2), rg = Bands.stepGap(bd); if (y1 - y0 < 2) continue;
        double rl = Math.max(0.8, w * 0.3);
        if (bd.vl == 1) {                                        // plain wooden cleats nailed to the side
          for (double ry = y0 + 1.5; ry < y1; ry += rg) { fill.accept(new double[][] { { x - lw / 2, ry }, { x + lw / 2, ry }, { x + lw / 2, ry + rl * 1.3 }, { x - lw / 2, ry + rl * 1.3 } }); line(dr, x - lw / 2, ry + rl * 1.3, x + lw / 2, ry + rl * 1.3, 0.5, dark, a, tf); }
        } else if (bd.vl == 2) {                                 // a carved ladder: thick rails with a knob on every step, flat treads, a finial on top
          double rw = Math.max(1.2, lw * 0.14);
          for (int k = -1; k <= 1; k += 2) { double rx = x + k * lw / 2; poly(dr, new double[][] { { rx - rw / 2 - 0.5, y0 - 0.5 }, { rx + rw / 2 + 0.5, y0 - 0.5 }, { rx + rw / 2 + 0.5, y1 }, { rx - rw / 2 - 0.5, y1 } }, dark, a, tf); fill.accept(new double[][] { { rx - rw / 2, y0 }, { rx + rw / 2, y0 }, { rx + rw / 2, y1 }, { rx - rw / 2, y1 } }); circle(dr, rx, y0 - 0.8, rw * 0.9, hi, a, tf, 8); }
          for (double ry = y0 + 2; ry < y1; ry += rg) { fill.accept(new double[][] { { x - lw / 2, ry }, { x + lw / 2, ry }, { x + lw / 2, ry + rl }, { x - lw / 2, ry + rl } }); circle(dr, x - lw / 2, ry + rl / 2, rw * 0.7, hi, a, tf, 6); circle(dr, x + lw / 2, ry + rl / 2, rw * 0.7, hi, a, tf, 6); }
        } else if (bd.vl == 3) {                                 // a broad stairway with handrails: wide treads, rails with stanchions
          double sw = lw * 1.6;
          for (double ry = y0 + 1.5; ry < y1; ry += rg) { fill.accept(new double[][] { { x - sw / 2, ry }, { x + sw / 2, ry }, { x + sw / 2, ry + rl * 1.5 }, { x - sw / 2, ry + rl * 1.5 } }); line(dr, x - sw / 2, ry + rl * 1.5, x + sw / 2, ry + rl * 1.5, 0.5, dark, a, tf); }
          for (int k = -1; k <= 1; k += 2) { double rx = x + k * (sw / 2 + 1.5); line(dr, rx, y0 - 3, rx, y1, Math.max(0.6, rl * 0.7), iro, a, tf); for (double ry = y0 + 1; ry < y1; ry += rg * 2) line(dr, rx, ry, x + k * sw / 2, ry, 0.5, iro, a, tf); }
        } else {                                                 // a rope ladder: two rails, rungs
          line(dr, x - lw / 2, y0, x - lw / 2, y1, rl, dark, a, tf); line(dr, x + lw / 2, y0, x + lw / 2, y1, rl, dark, a, tf);
          for (double ry = y0 + 2; ry < y1; ry += rg) line(dr, x - lw / 2, ry, x + lw / 2, ry, 0.8, col, a, tf);
        }
      }
    }
  }

  // ---------- windows
  static boolean isArchWin(int s) { if (WinArt.isNew(s)) return WinArt.shape(s - WinArt.FIRST).equals("arch"); return s >= 0 && s % 4 == 1; }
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
      if (WinArt.isNew((int) w.s)) { WinArt.draw(dr, w.x, w.y, w.w, w.h, (int) w.s - WinArt.FIRST, w.fl, tf, a, w.a); continue; }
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
    HullLight sv = Gfx.LIT; if (p.free) Gfx.LIT = null;        // a free piece (the beakhead) hangs outside the hull: the hull's light map does not apply there
    try { Gfx.block(dr, p.pts, p.mat != null ? p.mat : "oak", 1, tf, p.free ? 255 : a, lk); } finally { Gfx.LIT = sv; }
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
  /** the mesh of each band kept between rebuilds: a band depends only on which blocks are alive and their outlines, not on their damage, so a hit that only wears a plank does not redo it */
  public static final class BandMesh { public long key; final java.util.IdentityHashMap<Band, Object[]> m = new java.util.IdentityHashMap<>(); }
  static void bandCached(BandMesh bm, Painter dr, Band b, Runnable draw) {
    if (bm == null || !(dr instanceof Batch2)) { draw.run(); return; }
    Batch2 B = (Batch2) dr; Object[] e = bm.m.get(b);
    if (e != null && (Long) e[0] == bm.key) { B.paste((Batch2.Seg) e[1]); return; }
    int n0 = B.n; B.cut(); draw.run(); bm.m.put(b, new Object[] { bm.key, B.capture(n0) });
  }
  public static void addDecor(Layers L, Painter dr, List<PaintRt> paint, List<RailRt> rails, List<WinRt> wins, List<Blk> blocks, List<Band> bands, Tf tf, double z, double a, double[] m, Bands.Cache cache) { addDecor(L, dr, paint, rails, wins, blocks, bands, tf, z, a, m, cache, null); }
  public static void addDecor(Layers L, Painter dr, List<PaintRt> paint, List<RailRt> rails, List<WinRt> wins, List<Blk> blocks, List<Band> bands, Tf tf, double z, double a, double[] m, Bands.Cache cache, BandMesh bm) {
    if (paint != null) for (PaintRt p : paint) L.add(dPaint(p), K_PAINT, () -> paintOne(dr, p, a, tf, m));
    if (rails != null) for (RailRt r : rails) L.add(dRail(r.d), K_RAIL, () -> rails(dr, java.util.Collections.singletonList(r), tf, z, a));
    if (wins != null) for (WinRt w : wins) L.add(dWin(w.d), K_WIN, () -> windows(dr, java.util.Collections.singletonList(w), tf, z, a));
    if (bands != null && !bands.isEmpty()) for (Band b : bands) L.add(dBand(b.d), K_BAND, () -> bandCached(bm, dr, b, () -> bands(dr, blocks, java.util.Collections.singletonList(b), tf, z, a, m, cache)));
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

  /** a balustrade end post seen end-on (the rail runs away from the viewer): base, post, finial. (x, y) = its foot */
  public static void railPostEnd(Painter dr, Tf tf, double x, double y, double h, double[] base, double z, double a) {
    double[] dk = rgb(base, 0.5), lt = rgb(base, 1.2); double top = y - h + 6.2;
    poly(dr, new double[][] { { x - 3.9, y }, { x - 3.9, top }, { x + 3.9, top }, { x + 3.9, y } }, dk, a, tf);
    poly(dr, new double[][] { { x - 3, y - 0.8 }, { x - 3, top }, { x + 3, top }, { x + 3, y - 0.8 } }, base, a, tf);
    poly(dr, new double[][] { { x - 3.4, y }, { x - 3.4, y - 3.2 }, { x + 3.4, y - 3.2 }, { x + 3.4, y } }, lt, a, tf);
    poly(dr, scaleAt(FINIAL, x, top, 1.2, 1.2), dk, a, tf); poly(dr, scaleAt(FINIAL, x, top, 1, 1), lt, a, tf);
  }
  /** a whole balustrade seen face-on from x0 to x1 (end posts with finials, top and bottom rail, turned balusters about every gap px) */
  public static void railFront(Painter dr, Tf tf, double x0, double x1, double y, double h, double gap, double[] base, double z, double a) {
    double[] dk = rgb(base, 0.5);
    for (double[] ot : new double[][] { { h - 1.2, 2.4 }, { 3.5, 1.8 } }) { double[] u = pt(tf, x0, y - ot[0]), v = pt(tf, x1, y - ot[0]); line(dr, u[0], u[1], v[0], v[1], (ot[1] + 1.2) * z, dk, a, null); line(dr, u[0], u[1], v[0], v[1], ot[1] * z, base, a, null); }
    int n = Math.max(1, (int) Math.round((x1 - x0) / Math.max(6, gap))); for (int i = 1; i < n; i++) { double x = x0 + (x1 - x0) * i / n; poly(dr, scaleAt(BALUSTER, x, y, 5.6, h + 1.2), dk, a, tf); poly(dr, scaleAt(BALUSTER, x, y, 4.4, h), base, a, tf); }
    railPostEnd(dr, tf, x0, y, h, base, z, a); railPostEnd(dr, tf, x1, y, h, base, z, a);
  }
}
