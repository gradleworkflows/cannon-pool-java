package cp.draw;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.Nav;
import cp.Weapon;

/** The crew puppet: 10 cut-out parts of a character sheet figure (head, torso, two arms of two parts, two legs of two parts) hung on joints.
 *  A pose is 12 numbers (see CrewAnim); the figure is drawn with its feet at (0,0) of "character space" (game px, y down, +x forward). */
public final class CrewRig {
  private CrewRig() {}
  public static final String ATLAS = "gui:crew_atlas";
  public static final int HEAD = 0, TORSO = 1, ALU = 2, ALL = 3, ARU = 4, ARL = 5, TLL = 6, SLL = 7, TRL = 8, SRL = 9;
  static final String[] NM = { "head", "torso", "armLu", "armLl", "armRu", "armRl", "thighL", "shinL", "thighR", "shinR" };
  public static final class Part { public double x, y, w, h, px, py, jx, jy, hx, hy; }
  public static final class Fig { public String name, row; public Part[] p = new Part[10]; }
  public static Fig[] FIGS = new Fig[0]; public static double H = 96;
  public static synchronized void load() {
    if (FIGS.length > 0) return;
    JsonValue r = new JsonReader().parse(Art.text("crew.json")); H = r.getDouble("H"); int n = r.get("figs").size; Fig[] f = new Fig[n]; int i = 0;
    for (JsonValue j = r.get("figs").child; j != null; j = j.next, i++) {
      Fig g = new Fig(); g.name = j.getString("name"); g.row = j.getString("row");
      for (int k = 0; k < 10; k++) { JsonValue q = j.get("parts").get(NM[k]); Part a = new Part(); a.x = q.getDouble("x"); a.y = q.getDouble("y"); a.w = q.getDouble("w"); a.h = q.getDouble("h"); a.px = q.getDouble("px"); a.py = q.getDouble("py"); a.jx = q.getDouble("jx"); a.jy = q.getDouble("jy"); a.hx = q.getDouble("hx", a.px + (k == ARL ? 11.9 : k == ALL ? -11.9 : 0)); a.hy = q.getDouble("hy", a.py + 2.4); g.p[k] = a; }
      f[i] = g;
    }
    FIGS = f;
  }
  public static int count() { load(); return FIGS.length; }

  // ------------------------------------------------------------------ 2x3 matrices {a,b,c,d,e,f}: x' = a x + c y + e, y' = b x + d y + f
  public static double[] mul(double[] A, double[] B) {
    return new double[] { A[0] * B[0] + A[2] * B[1], A[1] * B[0] + A[3] * B[1], A[0] * B[2] + A[2] * B[3], A[1] * B[2] + A[3] * B[3], A[0] * B[4] + A[2] * B[5] + A[4], A[1] * B[4] + A[3] * B[5] + A[5] };
  }
  public static double[] T(double x, double y) { return new double[] { 1, 0, 0, 1, x, y }; }
  public static double[] R(double a) { double c = Math.cos(a), s = Math.sin(a); return new double[] { c, s, -s, c, 0, 0 }; }
  public static double[] S(double sx, double sy) { return new double[] { sx, 0, 0, sy, 0, 0 }; }
  static double[] ap(double[] M, double x, double y) { return new double[] { M[0] * x + M[2] * y + M[4], M[1] * x + M[3] * y + M[5] }; }

  /** how the figure is dressed this frame */
  public static final class Look { public int fig; public Weapon main, off; /** a hand tool of the gun service (res/art/carriages.json), drawn in the fist instead of the weapon, and its length in metres */ public String prop; public double propLen = 1; public double anchor = -1, alpha = 255, flash, tr = 255, tg = 255, tb = 255; public boolean pistolOut = true; /** villager dress: hat 0 none 1 straw 2 flat cap 3 kerchief 4 wide felt; beard 0 none 1 stubble 2 full 3 long; colours; shirt and trouser tints multiply the figure's own */ public int hat, beard; /** the head of another figure of the sheet on this body (-1: its own), and a tint for the skin of the head */ public int headFig = -1; public double[] skinT = { 255, 255, 255 }; public double[] hatC = { 200, 170, 90 }, beardC = { 70, 50, 34 }, shirt = { 255, 255, 255 }, pants = { 255, 255, 255 }; public Look style(CrewAnim.Style s) { main = s.main; off = s.off; return this; } }

  /** direction on screen for an angle measured from straight down, positive toward the front */
  static double[] dir(double a) { return new double[] { Math.sin(a), Math.cos(a) }; }

  /** draws the figure; W maps character space to the painter's space; J = pose joints (CrewAnim layout) */
  public static void draw(Painter dr, double[] W, double[] J, Look lk) {
    load(); Fig f = FIGS[Math.floorMod(lk.fig, FIGS.length)]; double sc = Nav.CREW_PX / H;
    Fig fh = lk.headFig >= 0 ? FIGS[lk.headFig % FIGS.length] : f; Part hd = fh.p[HEAD], to = f.p[TORSO], alu = f.p[ALU], all = f.p[ALL], aru = f.p[ARU], arl = f.p[ARL], tl = f.p[TLL], sl = f.p[SLL], tr = f.p[TRL], sr = f.p[SRL];
    double lean = J[2], hx = J[0] * Nav.CREW_PX, hy = J[1] * Nav.CREW_PX;
    double[] pel = { to.jx * sc + hx, to.jy * sc + hy };                                   // the pelvis, where the torso turns
    double[] Rl = R(lean);
    double[] neck = add(pel, ap(Rl, (hd.jx - to.jx) * sc, (hd.jy - to.jy) * sc)), shB = add(pel, ap(Rl, (alu.jx - to.jx) * sc, (alu.jy - to.jy) * sc)), shA = add(pel, ap(Rl, (aru.jx - to.jx) * sc, (aru.jy - to.jy) * sc));
    double lenUB = Math.abs(all.jx - alu.jx) * sc, lenUA = Math.abs(arl.jx - aru.jx) * sc, lenLA = hl(arl, 1) * sc, lenLB = hl(all, 1) * sc;
    double phB = J[4], eB = J[5], phA = J[6], eA = J[7];
    double[] elA = add(shA, mulv(dir(phA), lenUA)), handA = add(elA, mulv(dir(phA + eA), lenLA));
    Weapon wm = lk.main; boolean two = wm != null && wm.hands == 2 && wm.gripB > 0; double sB = 1; lk.anchor = -1;
    if (two) {
      // both hands on the haft: the front hand takes the grip toward the tip when the weapon points forward, the near one when it points back (blended, so the hands slide along the shaft instead of jumping);
      // the back shoulder turns toward the front one (the body is side-on), and the free arm stretches to wherever its grip is
      double fa = phA + eA + J[12], t = clamp01((Math.sin(fa) + 0.35) / 0.7); t = t * t * (3 - 2 * t);
      double gA = wm.gripA + (wm.gripB - wm.gripA) * t, gB = wm.gripB + (wm.gripA - wm.gripB) * t; lk.anchor = gA;
      shB = add(shB, mulv(new double[] { shA[0] - shB[0], shA[1] - shB[1] }, 0.75));
      double[] tg = add(handA, mulv(dir(fa), (gB - gA) * wm.lenPx())); double dd = Math.hypot(tg[0] - shB[0], tg[1] - shB[1]), L = (lenUB + lenLB) * 0.97;
      double l1 = lenUB, l2 = lenLB, lmin = Math.abs(l1 - l2) + 1.0; sB = dd > L ? Math.min(2.0, dd / L) : dd < lmin ? Math.max(0.5, dd / lmin) : 1; double[] q = ik(shB, tg, lenUB * sB, lenLB * sB); phB = q[0]; eB = q[1];
      if (DBG) System.out.printf("dd %.1f L %.1f%n", dd, L);
    }
    double[] elB = add(shB, mulv(dir(phB), lenUB * sB)), handB = add(elB, mulv(dir(phB + eB), hl(all, sB) * sc));
    if (two) { double fa2 = phA + eA + J[12], t2 = clamp01((Math.sin(fa2) + 0.35) / 0.7); t2 = t2 * t2 * (3 - 2 * t2); double gA2 = wm.gripA + (wm.gripB - wm.gripA) * t2, gB2 = wm.gripB + (wm.gripA - wm.gripB) * t2; double[] tg2 = add(handA, mulv(dir(fa2), (gB2 - gA2) * wm.lenPx())); gap = Math.hypot(tg2[0] - handB[0], tg2[1] - handB[1]); stretch = sB; }
    double thL = (sl.jy - tl.jy) * sc, thR = (sr.jy - tr.jy) * sc;                          // thigh lengths
    double[] hipB = { tl.jx * sc + hx, tl.jy * sc + hy }, hipA = { tr.jx * sc + hx, tr.jy * sc + hy };
    double[] knB = add(hipB, mulv(dir(J[8]), thL)), knA = add(hipA, mulv(dir(J[10]), thR));
    double a = lk.alpha, rr = lk.tr, gg = lk.tg, bb = lk.tb;
    // back arm (in front of the chest when it is raised), legs, torso, head, working arm
    boolean frontB = phB > 55 * Math.PI / 180 && phB < 200 * Math.PI / 180;
    if (!frontB) backArm(dr, W, f, shB, elB, handB, phB, eB, sc, sB, lk);
    double pr = rr * lk.pants[0] / 255, pg = gg * lk.pants[1] / 255, pb = bb * lk.pants[2] / 255, sr_ = rr * lk.shirt[0] / 255, sg_ = gg * lk.shirt[1] / 255, sb_ = bb * lk.shirt[2] / 255;
    part(dr, W, f, TLL, hipB, -J[8], sc, a, pr, pg, pb); part(dr, W, f, SLL, knB, -(J[8] - J[9]), sc, a, pr, pg, pb);
    part(dr, W, f, TRL, hipA, -J[10], sc, a, pr, pg, pb); part(dr, W, f, SRL, knA, -(J[10] - J[11]), sc, a, pr, pg, pb);
    part(dr, W, f, TORSO, pel, lean, sc, a, sr_, sg_, sb_);
    part(dr, W, fh, HEAD, neck, lean + J[3], sc, a, rr * lk.skinT[0] / 255, gg * lk.skinT[1] / 255, bb * lk.skinT[2] / 255); if (lk.hat != 0 || lk.beard != 0) gear(dr, W, hd, neck, lean + J[3], sc, a, lk);
    if (frontB) backArm(dr, W, f, shB, elB, handB, phB, eB, sc, sB, lk);
    part(dr, W, f, ARU, shA, Math.PI / 2 - phA, sc, a, sr_, sg_, sb_); part(dr, W, f, ARL, elA, Math.PI / 2 - (phA + eA) - ha(arl, 1), sc, a, sr_, sg_, sb_);
    lastHandA = handA; weapon(dr, W, handA, phA + eA + J[12], 0, lk);
    if (two) part(dr, W, f, ALL, elB, Math.PI / 2 - (phB + eB) - ha(all, sB), sc, sB, a, sr_, sg_, sb_);       // the free forearm over the haft
  }
  /** hats and beards drawn over the head picture, in the head's own pixels (36 wide, 23 tall, the neck at x 18): the same rotation as the head, so they turn with it */
  static void gear(Painter dr, double[] W, Part q, double[] neck, double rot, double sc, double a, Look lk) {
    double[] M = mul(W, mul(T(neck[0], neck[1]), mul(R(rot), mul(S(sc, sc), T(-q.px, -q.py)))));
    double[] bc = lk.beardC, hc = lk.hatC;
    if (lk.beard > 0) {
      double len = lk.beard == 3 ? 29 : lk.beard == 2 ? 24.5 : 21; double al = lk.beard == 1 ? 90 : 235;
      fillL(dr, M, new double[][] { { 8.5, 11 }, { 10.5, 18.5 }, { 14, len - 1 }, { 18, len }, { 22, len - 1 }, { 25.5, 18.5 }, { 27.5, 11 }, { 25, 14.5 }, { 22, 17 }, { 18, 16.2 }, { 14, 17 }, { 11, 14.5 } }, bc[0], bc[1], bc[2], a * al / 255);
      if (lk.beard > 1) fillL(dr, M, new double[][] { { 13.5, 17.5 }, { 18, 18.6 }, { 22.5, 17.5 }, { 20.5, 19.5 }, { 15.5, 19.5 } }, bc[0] * 0.55, bc[1] * 0.55, bc[2] * 0.55, a * 0.9);    // the mouth in shadow
    }
    if (lk.hat == 1) {           // straw hat: wide brim, domed crown, a band, and the weave
      fillL(dr, M, new double[][] { { 18, 4.6 }, { 25, 5 }, { 33, 6.4 }, { 36, 8 }, { 30.5, 8.4 }, { 18, 8 }, { 5.5, 8.4 }, { 0, 8 }, { 3, 6.4 }, { 11, 5 } }, hc[0] * 0.75, hc[1] * 0.72, hc[2] * 0.7, a);
      fillL(dr, M, new double[][] { { 9, 5.6 }, { 10.5, -1 }, { 14, -4.5 }, { 18, -5.4 }, { 22, -4.5 }, { 25.5, -1 }, { 27, 5.6 }, { 18, 6.6 } }, hc[0], hc[1], hc[2], a);
      fillL(dr, M, new double[][] { { 9.2, 3.2 }, { 18, 4.4 }, { 26.8, 3.2 }, { 27, 5.6 }, { 18, 6.6 }, { 9, 5.6 } }, hc[0] * 0.45, hc[1] * 0.3, hc[2] * 0.22, a);
      fillL(dr, M, new double[][] { { 12.5, -2.5 }, { 15, -4.2 }, { 16, -3.4 }, { 13.5, -1.6 } }, Math.min(255, hc[0] * 1.2), Math.min(255, hc[1] * 1.2), Math.min(255, hc[2] * 1.15), a * 0.7);
    } else if (lk.hat == 2) {    // flat cap
      fillL(dr, M, new double[][] { { 8, 6 }, { 9.5, 0.5 }, { 14, -2.5 }, { 22, -2.5 }, { 26.5, 0.5 }, { 28, 6 }, { 18, 5 } }, hc[0], hc[1], hc[2], a);
      fillL(dr, M, new double[][] { { 24, 5 }, { 31, 6 }, { 31.5, 7.8 }, { 24, 7 } }, hc[0] * 0.6, hc[1] * 0.6, hc[2] * 0.6, a);
    } else if (lk.hat == 3) {    // kerchief tied round the head
      fillL(dr, M, new double[][] { { 8.5, 7 }, { 9, 1 }, { 14, -2 }, { 22, -2 }, { 27, 1 }, { 27.5, 7 }, { 18, 4.8 } }, hc[0], hc[1], hc[2], a);
      fillL(dr, M, new double[][] { { 27, 3.6 }, { 33, 5 }, { 31, 8 }, { 27.5, 6.6 } }, hc[0] * 0.8, hc[1] * 0.8, hc[2] * 0.8, a);
    } else if (lk.hat == 4) {    // wide soft felt hat
      fillL(dr, M, new double[][] { { 18, 3.6 }, { 28, 4.4 }, { 35, 7.2 }, { 29, 7.6 }, { 18, 6.6 }, { 7, 7.6 }, { 1, 7.2 }, { 8, 4.4 } }, hc[0] * 0.8, hc[1] * 0.8, hc[2] * 0.8, a);
      fillL(dr, M, new double[][] { { 9.5, 5 }, { 11, -1.5 }, { 15, -4 }, { 21, -4 }, { 25, -1.5 }, { 26.5, 5 }, { 18, 6 } }, hc[0], hc[1], hc[2], a);
    }
  }
  static void fillL(Painter dr, double[] M, double[][] Q, double r, double g, double b, double al) {
    double[][] P = new double[Q.length][]; for (int i = 0; i < Q.length; i++) P[i] = ap(M, Q[i][0], Q[i][1]); dr.fill(P, r, g, b, al);
  }
  /** two-bone arm: shoulder, target for the hand, upper and lower lengths -> {direction of the upper arm, elbow bend}; the elbow is the lower of the two solutions */
  static double[] ik(double[] sh, double[] tg, double l1, double l2) {
    double dx = tg[0] - sh[0], dy = tg[1] - sh[1], d = Math.hypot(dx, dy), dm = Math.max(Math.abs(l1 - l2) + 0.5, Math.min(l1 + l2 - 0.2, d)), beta = Math.atan2(dx, dy);
    double c = (l1 * l1 + dm * dm - l2 * l2) / (2 * l1 * dm), al = Math.acos(Math.max(-1, Math.min(1, c))), bp = 0, bey = -1e9;
    for (int sg = -1; sg <= 1; sg += 2) { double p = beta + sg * al, ey = sh[1] + Math.cos(p) * l1; if (ey > bey) { bey = ey; bp = p; } }
    double ex = sh[0] + Math.sin(bp) * l1, ey = sh[1] + Math.cos(bp) * l1, fa = Math.atan2(tg[0] - ex, tg[1] - ey), e = fa - bp;
    while (e > Math.PI) e -= 2 * Math.PI; while (e < -Math.PI) e += 2 * Math.PI;
    return new double[] { bp, e };
  }
  static void backArm(Painter dr, double[] W, Fig f, double[] sh, double[] el, double[] hand, double ph, double e, double sc, double sx, Look lk) {
    part(dr, W, f, ALU, sh, -Math.PI / 2 - ph, sc, sx, lk.alpha, lk.tr * lk.shirt[0] / 255, lk.tg * lk.shirt[1] / 255, lk.tb * lk.shirt[2] / 255); part(dr, W, f, ALL, el, Math.PI / 2 - (ph + e) - ha(f.p[ALL], sx), sc, sx, lk.alpha, lk.tr * lk.shirt[0] / 255, lk.tg * lk.shirt[1] / 255, lk.tb * lk.shirt[2] / 255);
    if (lk.off != null && (lk.pistolOut || !lk.off.family.equals("pistol"))) weapon(dr, W, hand, ph + e, 1, lk);
  }
  /** the hand's centre in a forearm picture, from the pivot (the picture stretched sx along its length): its length and its angle in the picture */
  static double hl(Part q, double sx) { return Math.hypot((q.hx - q.px) * sx, q.hy - q.py); }
  static double ha(Part q, double sx) { return Math.atan2(q.hy - q.py, (q.hx - q.px) * sx); }
  static double clamp01(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
  static double[] add(double[] a, double[] b) { return new double[] { a[0] + b[0], a[1] + b[1] }; }
  static double[] mulv(double[] a, double k) { return new double[] { a[0] * k, a[1] * k }; }

  static void part(Painter dr, double[] W, Fig f, int k, double[] joint, double rot, double sc, double a, double r, double g, double b) { part(dr, W, f, k, joint, rot, sc, 1, a, r, g, b); }
  /** sx stretches the part along its length (arms: the image x axis) so a hand can reach a grip beyond the arm */
  static void part(Painter dr, double[] W, Fig f, int k, double[] joint, double rot, double sc, double sx, double a, double r, double g, double b) {
    Part q = f.p[k]; double[] M = mul(W, mul(T(joint[0], joint[1]), mul(R(rot), mul(S(sc * sx, sc), T(-(q.x + q.px), -(q.y + q.py))))));
    double[][] P = new double[4][]; double[][] c = { { q.x, q.y }, { q.x + q.w, q.y }, { q.x + q.w, q.y + q.h }, { q.x, q.y + q.h } };
    for (int i = 0; i < 4; i++) P[i] = ap(M, c[i][0], c[i][1]);
    dr.tex(P, ATLAS, r, g, b, a, M);
  }

  /** a weapon in a hand: slot 0 = the working hand, 1 = the other hand. Pistols are drawn by the rig, everything else from the weapon atlas, at its real length, the grip at the hand */
  static void weapon(Painter dr, double[] W, double[] hand, double ang, int slot, Look lk) {
    if (slot == 0 && lk.prop != null && Carriage.has(lk.prop)) { prop(dr, W, hand, ang, lk); return; }      // a gun-service tool instead of the sword
    Weapon w = slot == 0 ? lk.main : lk.off; if (w == null) return;
    if (!w.family.equals("pistol")) { sprite(dr, W, hand, ang, w, lk); return; }
    double[] u = dir(ang), v = { u[1], -u[0] }; double al = lk.alpha; wk = Nav.CREW_PX / 27.0;
    {
      poly(dr, W, hand, u, v, new double[][] { { -0.8, -0.5 }, { 5.6, -0.7 }, { 5.6, 0.3 }, { -0.8, 0.9 } }, 38, 38, 44, al);                          // barrel and lock
      poly(dr, W, hand, u, v, new double[][] { { -0.8, 0.4 }, { 1.2, 0.4 }, { 0.5, 2.6 }, { -1.3, 2.4 } }, 96, 62, 34, al);                              // grip
      if (lk.flash > 0.02) { double k = lk.flash; poly(dr, W, hand, u, v, new double[][] { { 5.6, -0.2 }, { 6.5 + 3 * k, -2.2 * k }, { 7 + 6 * k, -0.2 }, { 6.5 + 3 * k, 1.8 * k } }, 255, 214, 110, al * Math.min(1, k * 1.4)); }
    }
  }
  /** a hand tool made of maths shapes (Carriage): grip in the fist, the business end along the baked weapon direction. Crew space is about 24.6 px to the metre. */
  static void prop(Painter dr, double[] W, double[] hand, double ang, Look lk) {
    double ppm = Nav.CREW_PX / 1.75, L = lk.propLen * ppm, dx = Math.sin(ang), dy = Math.cos(ang), px = dy, py = -dx;     // u along the tool, v the way 'up' of the tool
    double[] o = { W[0] * hand[0] + W[2] * hand[1] + W[4], W[1] * hand[0] + W[3] * hand[1] + W[5] };
    double[] t = lk.alpha < 255 || lk.tr != 255 || lk.tg != 255 || lk.tb != 255 ? new double[] { lk.tr, lk.tg, lk.tb } : null;
    Carriage.drawAffine(dr, lk.prop, L, 1.7, o[0], o[1], W[0] * dx + W[2] * dy, W[1] * dx + W[3] * dy, W[0] * px + W[2] * py, W[1] * px + W[3] * py, lk.alpha, t);
  }
  /** the weapon picture: tip down in the atlas; the grip point sits on the hand and the tip points along the weapon direction */
  static void sprite(Painter dr, double[] W, double[] hand, double ang, Weapon w, Look lk) {
    double k = Weapon.pxPerM() / Weapon.ATLAS_PXM, gy = (lk.anchor >= 0 ? lk.anchor : w.gripA) * w.h;
    double[] M = mul(W, mul(T(hand[0], hand[1]), mul(R(-ang), mul(S(k, k), T(-(w.x + w.cx), -(w.y + gy))))));
    double[][] c = { { w.x, w.y }, { w.x + w.w, w.y }, { w.x + w.w, w.y + w.h }, { w.x, w.y + w.h } }, P = new double[4][];
    for (int i = 0; i < 4; i++) P[i] = ap(M, c[i][0], c[i][1]);
    dr.tex(P, Weapon.ATLAS, lk.tr, lk.tg, lk.tb, lk.alpha, M);
  }
  static double wk = 1;
  /** debugging: how far the free hand is from the weapon's second grip in the last two-handed figure, and how much its arm stretched */
  public static double gap, stretch; public static double[] lastHandA; public static boolean DBG;
  static void poly(Painter dr, double[] W, double[] o, double[] u, double[] v, double[][] Q, double r, double g, double b, double a) {
    double[][] P = new double[Q.length][]; for (int i = 0; i < Q.length; i++) P[i] = ap(W, o[0] + (u[0] * Q[i][0] + v[0] * Q[i][1]) * wk, o[1] + (u[1] * Q[i][0] + v[1] * Q[i][1]) * wk);
    dr.fill(P, r, g, b, a);
  }
}
