package cp.draw;

import cp.*;
import java.util.*;
import static cp.draw.Gfx.*;

/** the staged mast: lower mast, topmast, topgallant (each stage overlaps the one below it, with caps, cheeks and wooldings), and at each joint
 *  a top (platform), crosstrees or a crow's nest. Three looks (Mast.ms): 0 = 1500s-1600s galleon (round fighting tops, basket nest),
 *  1 = 1700s (large square tops with rails and netting, barrel nest), 2 = 1800s (iron-banded, small tops, crosstrees, barrel nest). */
public final class MastBuild {
  public static final String[] ERAS = { "1500s-1600s", "1700s", "1800s" };
  static final double[] IRON = { 66, 66, 72 };
  /** every fitting is filled with the real picture: iron with the metal texture, wood with the mast grain (flat colour only if the picture is missing) */
  /** thick bars (platform, braces, trestle-trees, hoops) get the texture too; hair lines stay plain */
  static void line(Painter dr, double x1, double y1, double x2, double y2, double th, double[] col, double alpha, Tf tf) {
    double dx = x2 - x1, dy = y2 - y1, l = Math.sqrt(dx * dx + dy * dy);
    boolean darkWood = col != IRON && Math.max(col[0], Math.max(col[1], col[2])) < 150 && col[0] >= col[2];       // the dark edge lines of wooden parts are wood too
    if ((th < 1.4 && !(darkWood && th >= 0.7)) || alpha < 250 || l < 0.01) { Gfx.line(dr, x1, y1, x2, y2, th, col, alpha, tf); return; }
    if (col == IRON && GfxCloth.band(dr, "metal", (x1 + x2) / 2, (y1 + y2) / 2, -dy / l, dx / l, th, l + 0.6, tf, 255)) return;       // iron bar at any angle: the metal band picture laid along it
    double nx = -dy / l * th / 2, ny = dx / l * th / 2;
    poly(dr, new double[][] { { x1 + nx, y1 + ny }, { x2 + nx, y2 + ny }, { x2 - nx, y2 - ny }, { x1 - nx, y1 - ny } }, col, alpha, tf);
  }
  static void poly(Painter dr, double[][] P, double[] col, double alpha, Tf tf) {
    boolean iron = col == IRON || (col[0] == IRON[0] && col[1] == IRON[1] && col[2] == IRON[2]);
    if (alpha >= 250 && P.length >= 3) {
      if (iron) {                                                              // the metal picture is one band: stretch it over the part (axis-aligned bounding box)
        double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (double[] q : P) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); }
        if (x1 - x0 > 1.5 && y1 - y0 > 1.5 && P.length == 4 && Math.abs(P[0][1] - P[1][1]) < 0.01) { GfxCloth.band(dr, "metal", (x0 + x1) / 2, (y0 + y1) / 2, 1, 0, x1 - x0, y1 - y0, tf, 255); return; }
      } else if (GfxCloth.sparFill(dr, P, "mast", col, tf, P[0][0], P[0][1], 1, 0, 255)) return;
    }
    Gfx.poly(dr, P, col, alpha, tf);
  }
  static double[] woodOf(Mast m, double[] YARD) { return m.mc != null && m.mc.length >= 3 ? new double[] { m.mc[0], m.mc[1], m.mc[2] } : YARD; }
  /** a mast with at least one joint (not a nest) is drawn stage by stage */
  public static boolean staged(Mast m) { if (Sails.isRopeSail(m) || Sails.isFixed(m) || m.rig.equals("sprittop")) return false; for (Rig.XtPt q : Rig.xtPts(m)) if (!q.nest) return true; return false; }
  static int era(Mast m) { return Math.max(0, Math.min(2, m.ms)); }

  /** the joint types between two stages of a mast (the list the designer picks from; 0 = by era) */
  public static final String[] JOINTS = { "by era", "1 Fidded doubling (cap, trestle-trees, fid)", "2 Cross-tree and trestle-tree fid joint", "3 Continuous pole with shoulder / stop", "4 Step-and-cap joint (stepped heel, ring cap)", "5 Double iron collar / clasp hoop", "6 Lashed / woolded overlap", "7 Scarfed and hooped extension" };
  /** the joint type used at joint k (0 = lowest) */
  static int jtOf(Mast m, Rig.XtPt x, int k) { if (x != null && x.jt > 0 && x.jt <= 7) return x.jt; int e = era(m); return e == 0 ? (k == 0 ? 1 : 6) : e == 1 ? (k == 0 ? 1 : 2) : (k == 0 ? 1 : 5); }
  static double ratioOf(int jt) { return jt == 3 ? 0.86 : jt == 7 ? 0.92 : jt == 5 ? 0.82 : 0.72; }
  static double fwdOf(int jt) { return jt == 3 || jt == 7 ? 0 : jt == 5 ? 0.35 : 1.0; }
  static double mhOf(int jt, double pw) { return jt == 2 ? Math.max(15, pw * 2.4) : jt == 1 ? Math.max(9, pw * 1.5) : jt == 4 ? Math.max(16, pw * 2.4) : jt == 5 ? Math.max(18, pw * 2.7) : jt == 6 ? Math.max(5, pw) : 0; }
  static double ovOf(int jt, double pw, double len) { double o = jt == 1 ? pw * 4.5 : jt == 2 ? pw * 3 : jt == 4 ? pw * 3.4 : jt == 5 ? pw * 2.4 : jt == 6 ? pw * 8 : 0; return Math.min(o, len * 0.3); }
  static ArrayList<Rig.XtPt> joints(Mast m) { ArrayList<Rig.XtPt> js = new ArrayList<>(); for (Rig.XtPt x : Rig.xtPts(m)) if (!x.nest) js.add(x); js.sort((a, b) -> Double.compare(b.y, a.y)); return js; }
  static double kThickOf(Mast m) { int e = era(m); return e == 0 ? 1.18 : e == 1 ? 1.0 : 0.88; }
  /** the x of each stage's axis (stage 0 is the lower mast): an upper stage stands a little forward of the one below, passing through its cap in front */
  static double[] axes(Mast m, ArrayList<Rig.XtPt> js) { double pw = m.pw != 0 ? m.pw : 7, kt = kThickOf(m); double[] c = new double[js.size() + 1]; c[0] = m.x; double sc = 1;
    for (int k = 0; k < js.size(); k++) { int jt = jtOf(m, js.get(k), k); sc *= ratioOf(jt); c[k + 1] = c[k] + pw * kt * 0.95 * (sc / 0.72) * 0.72 * fwdOf(jt); } return c; }

  /** the stages of the pole (not the sails): drawn before the joints */
  public static void stages(Painter dr, Mast m, Tf tf, double[] YARD) {
    ArrayList<Rig.XtPt> js = joints(m); int e = era(m); double[] W = woodOf(m, YARD), dark = rgb(W, 0.62), hi = rgb(W, 1.5);
    double pw = m.pw != 0 ? m.pw : 7, top = m.y - m.h; int n = js.size() + 1; double kThick = kThickOf(m);
    int[] jt = new int[Math.max(1, n - 1)]; double[] mh = new double[Math.max(1, n - 1)]; for (int k = 0; k < n - 1; k++) { jt[k] = jtOf(m, js.get(k), k); mh[k] = mhOf(jt[k], pw); }
    double[] yLo = new double[n], yHi = new double[n];
    for (int i = 0; i < n; i++) { yLo[i] = i == 0 ? m.y : js.get(i - 1).y - mh[i - 1]; yHi[i] = i == n - 1 ? top : js.get(i).y - mh[i]; }     // the masthead of a stage stands above the joint's platform: the cap sits on top
    double[] CX = axes(m, js); double[] SC = new double[n]; SC[0] = 1; for (int i = 1; i < n; i++) SC[i] = SC[i - 1] * ratioOf(jt[i - 1]);
    for (int i = 0; i < n; i++) {                                              // bottom to top: a stage, then its head, then the next stage passes in front of that head
      double a = yLo[i], b = yHi[i]; if (a - b < 4) continue; double cx = CX[i], sc = SC[i]; int jh = i < n - 1 ? jt[i] : 0, jl = i > 0 ? jt[i - 1] : 0;
      double fT = (m.y - b) / m.h, fL = (m.y - a) / m.h;
      double wT = 2 * pw * (1 - 0.53 * fT) * kThick * sc, wL = 2 * pw * (1 - 0.53 * fL) * kThick * sc;
      double ov = i == 0 ? 0 : jl == 1 || jl == 2 ? mhOf(jl, pw) - 2 : jl == 4 ? mhOf(jl, pw) - 6.5 : jl == 5 ? 13 : ovOf(jl, pw, a - b);       // the heel of a fidded stage rests on top of the trestle-trees (a step block under it for type 4)                            // the heel of this stage goes down beside the head of the one below
      double topY = jh == 3 || jh == 7 ? b : b + 4;                              // a continuous pole or a scarf has no gap at the joint
      double[][] sl = { { cx - wL / 2, a + ov }, { cx + wL / 2, a + ov }, { cx + wT / 2, topY }, { cx - wT / 2, topY } };
      if (!GfxCloth.sparFill(dr, sl, "mast", i == 0 ? W : rgb(W, 1.04), tf, cx, m.y, 1, 0, 255)) poly(dr, sl, W, 255, tf);
      line(dr, sl[0][0], sl[0][1], sl[3][0], sl[3][1], 1.2, dark, 255, tf); line(dr, sl[1][0], sl[1][1], sl[2][0], sl[2][1], 1.2, dark, 255, tf);
      if (i > 0) heel(dr, m, tf, W, dark, e, jl, cx, CX[i - 1], a, ov, wL, SC[i - 1], pw, kThick, m.y, m.h);
      if (i == 0) {                                                            // wooldings: rope bands round the lower mast (iron hoops in the 1800s)
        double gap = Math.max(14, pw * 3.4); for (double yy = a - gap; yy > b + 24; yy -= gap) { double ww = pw * (1 - 0.53 * (m.y - yy) / m.h) * kThick + 0.8;
          if (e == 2) poly(dr, new double[][] { { cx - ww, yy }, { cx + ww, yy }, { cx + ww, yy + 2.2 }, { cx - ww, yy + 2.2 } }, IRON, 255, tf);
          else GfxCloth.band(dr, "rope", cx, yy, 1, 0, ww * 2, 2.6, tf, 255); } }
      if (i < n - 1) head(dr, m, tf, W, dark, hi, e, jh, cx, b, a, wT, pw);
      else { double r = Math.max(2.6, wT * 0.7); circle(dr, cx, b - 1, r, rgb(W, 1.25), 255, tf, 10); line(dr, cx - r, b - 1, cx + r, b - 1, 0.8, dark, 255, tf); line(dr, cx, b - r - 1, cx, b - r - 6, 1.0, dark, 255, tf); }      // the truck on the very top
    }
  }

  /** the head of a stage: what the joint type puts on it (hounds and cheeks with bibbs, cap, ring, collars, bands) */
  static void head(Painter dr, Mast m, Tf tf, double[] W, double[] dark, double[] hi, int e, int jt, double cx, double b, double a, double wT, double pw) {
    double cw = wT * 0.5 + wT * 0.7, ch = Math.max(5, pw * 0.9), hl = Math.min(Math.min(a - b, 0.05 * m.h), jt == 2 ? 24 : 40) * 0.8; double[] wd = rgb(W, 0.8);
    if (jt == 1 || jt == 2 || jt == 4) {
      for (int sg = -1; sg <= 1; sg += 2) { double bx = cx + sg * wT * 0.5; poly(dr, new double[][] { { bx, b + 4 }, { bx + sg * wT * 0.32, b + 6 }, { bx + sg * wT * 0.32, b + 4 + hl }, { bx, b + 6 + hl } }, wd, 255, tf);       // the hounds / cheeks
        if (jt != 4) poly(dr, new double[][] { { bx + sg * wT * 0.32, b + 5 }, { bx + sg * wT * 0.32 + sg * wT * 0.32, b + 5 }, { bx + sg * wT * 0.32, b + 5 + wT * 0.6 } }, rgb(W, 0.7), 255, tf); }                                   // the bibbs: small brackets that carry the trestle-trees
      double cwj = jt == 2 ? cw * 0.8 : cw;
      poly(dr, new double[][] { { cx - cwj, b + ch * 0.6 }, { cx + cwj, b + ch * 0.6 }, { cx + cwj, b - ch * 0.6 }, { cx - cwj, b - ch * 0.6 } }, e == 2 ? IRON : dark, 255, tf);       // the cap: a wooden block mortised with two holes
      poly(dr, new double[][] { { cx + cwj * 0.2, b + ch * 0.6 }, { cx + cwj * 0.78, b + ch * 0.6 }, { cx + cwj * 0.78, b - ch * 0.6 }, { cx + cwj * 0.2, b - ch * 0.6 } }, rgb(W, 0.35), 255, tf);
      line(dr, cx - cwj, b - ch * 0.6, cx + cwj, b - ch * 0.6, 1.4, hi, 255, tf); for (int sg = -1; sg <= 1; sg += 2) circle(dr, cx + sg * cwj * 0.85, b, 1.1, hi, 255, tf, 6);
      circle(dr, cx + cwj * 0.5, b - ch * 0.6 - 2.2, Math.max(1.2, pw * 0.22), IRON, 255, tf, 8);                                                      // the top-rope sheave in the head of the stage above
      if (jt == 4) poly(dr, new double[][] { { cx - cwj - 1, b - ch * 0.6 }, { cx + cwj + 1, b - ch * 0.6 }, { cx + cwj + 1, b - ch * 0.6 - 2.6 }, { cx - cwj - 1, b - ch * 0.6 - 2.6 } }, IRON, 255, tf);       // the ring cap on top
    } else if (jt == 5) {                                                      // the collars are drawn with the heel of the stage above (they go round both spars)
    } else if (jt == 6) {                                                      // lashed: nothing on the head, the bands are drawn with the heel
    } else if (jt == 3) {                                                      // a subtle shoulder: the pole steps down a little, one iron collar where the rigging attaches
      poly(dr, new double[][] { { cx - wT * 0.5 - 1.3, b + 2.6 }, { cx + wT * 0.5 + 1.3, b + 2.6 }, { cx + wT * 0.5 + 1.3, b }, { cx - wT * 0.5 - 1.3, b } }, IRON, 255, tf);
    }
  }

  /** the heel of a stage and what holds it to the head below (fid and fid-hole, tenon, step, hoop, lashing, scarf) */
  static void heel(Painter dr, Mast m, Tf tf, double[] W, double[] dark, int e, int jt, double cx, double cxLow, double a, double ov, double wL, double scLow, double pw, double kThick, double my, double mhgt) {
    double hwid = wL * 0.5, bot = a + ov;
    double xl = Math.min(cx, cxLow) - Math.max(wL, 2 * pw * kThick * scLow) / 2, xr = Math.max(cx, cxLow) + Math.max(wL, 2 * pw * kThick * scLow) / 2;
    if (jt == 1 || jt == 2) {
      poly(dr, new double[][] { { cx - wL * 0.2, bot - 7 }, { cx + wL * 0.2, bot - 7 }, { cx + wL * 0.2, bot - 3.6 }, { cx - wL * 0.2, bot - 3.6 } }, rgb(W, 0.3), 255, tf);       // the fid-hole through the heel
      poly(dr, new double[][] { { cx - hwid - 2.4, bot - 3.4 }, { cx + hwid + 2.4, bot - 3.0 }, { cx + hwid + 2.4, bot - 0.2 }, { cx - hwid - 2.4, bot - 0.2 } }, e == 2 ? IRON : rgb(W, 1.45), 255, tf);       // the fid: a pin through the heel, lying flush on top of the trestle-trees
      line(dr, cx - hwid - 2.4, bot - 3.4, cx + hwid + 2.4, bot - 3.0, 0.7, dark, 255, tf);
    } else if (jt == 4) {
      poly(dr, new double[][] { { cx - wL * 0.75, bot }, { cx + wL * 0.75, bot }, { cx + wL * 0.75, bot + 4.5 }, { cx - wL * 0.75, bot + 4.5 } }, rgb(W, 0.7), 255, tf);       // a wooden step block on the trestle-trees: the flat heel stands on it
      line(dr, cx - wL * 0.75, bot, cx + wL * 0.75, bot, 1.0, dark, 255, tf); line(dr, cx - wL * 0.75, bot + 4.5, cx + wL * 0.75, bot + 4.5, 0.8, dark, 255, tf);
      poly(dr, new double[][] { { cx - hwid - 0.8, a + ov * 0.4 - 1.4 }, { cx + hwid + 0.8, a + ov * 0.4 - 1.4 }, { cx + hwid + 0.8, a + ov * 0.4 + 1.4 }, { cx - hwid - 0.8, a + ov * 0.4 + 1.4 } }, e == 2 ? IRON : rgb(W, 0.4), 255, tf);
    } else if (jt == 5) {                                                      // two iron collars round both spars; the heel passes through them and ends on a small stop under the lower one
      for (double dy : new double[] { 1.0, 6.5 }) { poly(dr, new double[][] { { xl - 1.3, a + dy }, { xr + 1.3, a + dy }, { xr + 1.3, a + dy + 3.0 }, { xl - 1.3, a + dy + 3.0 } }, IRON, 255, tf);
        for (int sg = -1; sg <= 1; sg += 2) circle(dr, sg < 0 ? xl - 2.0 : xr + 2.0, a + dy + 1.5, 1.4, IRON, 255, tf, 6); }
      poly(dr, new double[][] { { cx - wL * 0.8, bot }, { cx + wL * 0.8, bot }, { cx + wL * 0.8, bot + 3.4 }, { cx - wL * 0.8, bot + 3.4 } }, IRON, 255, tf);       // the stop / heel rest
    } else if (jt == 6) {
      for (double yy = a + 2; yy < a + ov; yy += 4.4) GfxCloth.band(dr, "rope", (xl + xr) / 2, yy, 1, 0, xr - xl + 0.6, 2.6, tf, 255);       // the long lashing: many turns of rope round both spars
    } else if (jt == 7) {                                                      // the scarf: a long diagonal cut where the two spars meet, with iron hoops directly over the seam
      double sl = wL * 1.5, ww = wL * 0.5;
      poly(dr, new double[][] { { cx - ww, a + sl }, { cx + ww, a - sl }, { cx + ww, a - sl + 2.8 }, { cx - ww, a + sl + 2.8 } }, rgb(W, 0.3), 255, tf);
      line(dr, cx - ww, a + sl - 0.8, cx + ww, a - sl - 0.8, 0.7, rgb(W, 1.45), 255, tf);
      for (double f : new double[] { -0.62, 0, 0.62 }) poly(dr, new double[][] { { cx - ww - 1.2, a + sl * f - 1.3 }, { cx + ww + 1.2, a + sl * f - 1.3 }, { cx + ww + 1.2, a + sl * f + 1.3 }, { cx - ww - 1.2, a + sl * f + 1.3 } }, IRON, 255, tf);
    }
  }
  /** how far forward the axis of stage k stands from the lower mast's axis */
  static double offOf(Mast m, int k) { double[] c = axes(m, joints(m)); return c[Math.min(k, c.length - 1)] - m.x; }
  /** the x of the pole axis at height y */
  static double axisX(Mast m, double y) { ArrayList<Rig.XtPt> js = joints(m); int k = 0; for (Rig.XtPt q : js) if (q.y > y + 0.5) k++; return axes(m, js)[k]; }
  /** one joint: a top (platform), crosstrees, or the crow's nest. kd: 0 auto, 1 crosstrees only, 2 top */
  public static void joint(Painter dr, Mast m, Rig.XtPt x, boolean lowest, Tf tf, double[] YARD) {
    int e = era(m); double[] W = woodOf(m, YARD); double pwh = (m.pw != 0 ? m.pw : 7) / 2, w = x.w;
    double cx = axisX(m, x.y); if (x.nest) { nest(dr, m, x, tf, W, e, cx); return; }
    { ArrayList<Rig.XtPt> jj = joints(m); int kk = 0; for (Rig.XtPt q : jj) if (q.y > x.y + 0.5) kk++; int jtt = jtOf(m, x, kk); if (jtt == 3 || jtt == 6 || jtt == 7) return; }       // a continuous pole, a lashed overlap and a scarf have no platform and no braces
    int kd = x.kd; boolean isTop = kd == 2 || (kd == 0 && lowest && x.jt != 2);
    double[] dk = rgb(W, 0.62), lt = rgb(W, 1.3), mid = rgb(W, 1.0);
    for (int sg = -1; sg <= 1; sg += 2) { line(dr, cx + sg * pwh, x.y + Math.min(20, w * 0.9), cx + sg * w * 0.92, x.y + 1, 2.0, rgb(W, 0.85), 255, tf); }       // the trestletrees / brackets from the mast
    if (!isTop) {                                                                // crosstrees: the bar across the mast that spreads the shrouds
      line(dr, cx - w, x.y, cx + w, x.y, e == 2 ? 3.0 : 3.8, rgb(W, 1.0), 255, tf);                                 // the trestletrees run fore and aft: that is the long bar seen from the side
      poly(dr, new double[][] { { cx - pwh * 1.5, x.y - 1.5 }, { cx + pwh * 1.5, x.y - 1.5 }, { cx + pwh * 1.5, x.y - 6.5 }, { cx - pwh * 1.5, x.y - 6.5 } }, rgb(W, 0.9), 255, tf);       // the crosstree itself runs across the ship: seen end-on, a short block line(dr, cx - w, x.y - 1.6, cx + w, x.y - 1.6, 0.8, lt, 255, tf);
      for (int sg = -1; sg <= 1; sg += 2) { circle(dr, cx + sg * w, x.y, 2.3, e == 2 ? IRON : rgb(W, 1.3), 255, tf, 8); }
      if (e >= 1) { line(dr, cx - w * 0.55, x.y - 5, cx + w * 0.55, x.y - 5, 1.2, dk, 255, tf); }                // a short spreader on top
      return; }
    if (e == 0) {                                                                // the round fighting top: a thick disc with a high wall of painted panels
      double hh = Math.max(10, w * 0.62), r = w * 0.96;
      poly(dr, new double[][] { { cx - r, x.y }, { cx + r, x.y }, { cx + r * 1.04, x.y - 5 }, { cx - r * 1.04, x.y - 5 } }, rgb(W, 0.9), 255, tf);
      poly(dr, new double[][] { { cx - r * 1.04, x.y - 5 }, { cx + r * 1.04, x.y - 5 }, { cx + r * 1.12, x.y - 5 - hh }, { cx - r * 1.12, x.y - 5 - hh } }, rgb(W, 1.05), 255, tf);
      int pn = Math.max(4, (int) (r / 5)); for (int q = 0; q <= pn; q++) { double u = -1 + 2.0 * q / pn; line(dr, cx + u * r * 1.04, x.y - 5, cx + u * r * 1.12, x.y - 5 - hh, 0.9, dk, 255, tf); }
      line(dr, cx - r * 1.12, x.y - 5 - hh, cx + r * 1.12, x.y - 5 - hh, 2.6, lt, 255, tf); line(dr, cx - r * 1.04, x.y - 5 - hh * 0.5, cx + r * 1.08, x.y - 5 - hh * 0.5, 1.0, dk, 255, tf);
      line(dr, cx - r, x.y, cx + r, x.y, 2.4, dk, 255, tf); return; }
    double sc = e == 1 ? 1.0 : 0.78, r = w * sc, hh = Math.max(7, w * (e == 1 ? 0.42 : 0.3));       // a platform seen from the side: planks, rail posts, rails, netting
    poly(dr, new double[][] { { cx - r, x.y }, { cx + r, x.y }, { cx + r, x.y - 4.5 }, { cx - r, x.y - 4.5 } }, mid, 255, tf);
    line(dr, cx - r, x.y - 4.5, cx + r, x.y - 4.5, 1.0, lt, 255, tf); line(dr, cx - r, x.y, cx + r, x.y, 1.4, dk, 255, tf);
    int pn = Math.max(4, (int) (r / (e == 1 ? 6 : 9)));
    for (int q = 0; q <= pn; q++) { double px = cx - r + 2 * r * q / pn; line(dr, px, x.y - 4.5, px, x.y - 4.5 - hh, 1.1, e == 2 ? IRON : rgb(W, 0.8), 255, tf); }
    for (int q = 0; q < pn; q++) { double a0 = cx - r + 2 * r * q / pn, a1 = cx - r + 2 * r * (q + 1) / pn; line(dr, a0, x.y - 4.5, a1, x.y - 4.5 - hh, 0.5, dk, 150, tf); line(dr, a0, x.y - 4.5 - hh, a1, x.y - 4.5, 0.5, dk, 150, tf); }      // the netting
    line(dr, cx - r, x.y - 4.5 - hh, cx + r, x.y - 4.5 - hh, 1.8, lt, 255, tf);
    line(dr, cx - w * 1.12, x.y + 1.5, cx + w * 1.12, x.y + 1.5, e == 2 ? 2.6 : 3.2, rgb(W, 0.75), 255, tf);       // the crosstrees under the platform
    for (int sg = -1; sg <= 1; sg += 2) circle(dr, cx + sg * (w * 1.1), x.y + 1.5, 2.0, e == 2 ? IRON : rgb(W, 1.3), 255, tf, 8);
  }

  static void nest(Painter dr, Mast m, Rig.XtPt x, Tf tf, double[] W, int e, double cx) {
    double dk[] = rgb(W, 0.6), lt[] = rgb(W, 1.35);
    double hh = Math.max(12, x.w * (e == 0 ? 0.85 : 1.05)), bw = x.w * 0.62, tw = x.w * 0.8;
    line(dr, cx - x.w * 0.9, x.y, cx + x.w * 0.9, x.y, 3.0, rgb(W, 0.9), 255, tf);                                  // the crosstrees it stands on
    if (e == 0) {                                                                // a wicker basket
      poly(dr, new double[][] { { cx - bw, x.y }, { cx + bw, x.y }, { cx + tw * 1.1, x.y - hh }, { cx - tw * 1.1, x.y - hh } }, rgb(W, 1.08), 255, tf);
      for (int q = -3; q <= 3; q++) line(dr, cx + q * bw / 3.4, x.y, cx + q * tw * 1.1 / 3.4, x.y - hh, 0.8, dk, 255, tf);
      for (int q = 1; q <= 3; q++) line(dr, cx - (bw + (tw * 1.1 - bw) * q / 4), x.y - hh * q / 4, cx + (bw + (tw * 1.1 - bw) * q / 4), x.y - hh * q / 4, 0.8, dk, 255, tf);
      line(dr, cx - tw * 1.1, x.y - hh, cx + tw * 1.1, x.y - hh, 2.4, lt, 255, tf); return; }
    poly(dr, new double[][] { { cx - bw, x.y }, { cx + bw, x.y }, { cx + tw, x.y - hh }, { cx - tw, x.y - hh } }, rgb(W, 1.0), 255, tf);       // a barrel: staves, two iron hoops, a rim
    for (int q = -3; q <= 3; q++) line(dr, cx + q * bw / 3.4, x.y, cx + q * tw / 3.4, x.y - hh, 0.7, dk, 255, tf);
    for (double f : new double[] { 0.28, 0.72 }) { double bx = bw + (tw - bw) * f; line(dr, cx - bx - 0.4, x.y - hh * f, cx + bx + 0.4, x.y - hh * f, 1.8, IRON, 255, tf); }
    line(dr, cx - tw * 1.06, x.y - hh, cx + tw * 1.06, x.y - hh, 2.6, lt, 255, tf); line(dr, cx - tw, x.y - hh - 1.8, cx + tw, x.y - hh - 1.8, 0.8, dk, 255, tf);
  }

  public static final String[] BJOINTS = { "by order", "8 Bowsprit cap and saddle (heel lashing, chain, fid)", "9 Bees and wythe (jib-boom to flying jib-boom)" };
  /** a bowsprit built in parts: bowsprit, jib-boom, flying jib-boom, with the joint between them. Returns false when the bowsprit has no joints (the plain pole is drawn then). */
  public static boolean sprit(Painter dr, Mast m, double[][] pole, Tf tf, double[] POLE) {
    if (!Sails.isSpar(m) || m.bj == null || m.bj.isEmpty() || pole == null || pole.length < 4) return false;
    ArrayList<double[]> js = new ArrayList<>(m.bj); js.sort((a, b) -> Double.compare(a[0], b[0])); int nj = Math.min(2, js.size());
    double[] W = POLE, dark = rgb(W, 0.6), hi = rgb(W, 1.45); double[] ts = new double[nj + 2]; double[] sc = new double[nj + 1]; ts[0] = 0; ts[nj + 1] = 1; for (int i = 0; i < nj; i++) ts[i + 1] = Math.max(0.2, Math.min(0.95, js.get(i)[0])); sc[0] = 1; for (int i = 1; i <= nj; i++) { int jti = (int) js.get(i - 1)[1]; if (jti != 8 && jti != 9) jti = i == 1 ? 8 : 9; sc[i] = Math.min(sc[i - 1] * 0.7, jti == 9 ? 0.40 : 0.62); }
    for (int i = 0; i <= nj; i++) {                                           // each part, from the thick bowsprit out: the thinner part lies over the end of the one before
      int q = i; double t0 = q == 0 ? 0 : Math.max(0, ts[q] - 0.12), t1 = ts[q + 1];
      double[][] poly = band(pole, t0, t1, sc[q]);
      if (!GfxCloth.sparFill(dr, poly, "mast", W, tf, pole[0][0], pole[0][1], 1, 0, 255)) poly(dr, poly, W, 255, tf);
      line(dr, poly[0][0], poly[0][1], poly[3][0], poly[3][1], 1.0, dark, 255, tf); line(dr, poly[1][0], poly[1][1], poly[2][0], poly[2][1], 1.0, dark, 255, tf);
    }
    if (nj >= 1) { int jl = (int) js.get(nj - 1)[1]; if (jl != 8 && jl != 9) jl = nj == 1 ? 8 : 9;
      if (jl == 9) {                                                          // the flying jib-boom: a thinner spar run out beyond the tip, through the wythe
        double[][] ext = band(pole, 0.97, 1.3, sc[nj] * 0.62);
        if (!GfxCloth.sparFill(dr, ext, "mast", rgb(W, 1.04), tf, pole[0][0], pole[0][1], 1, 0, 255)) poly(dr, ext, W, 255, tf);
        line(dr, ext[0][0], ext[0][1], ext[3][0], ext[3][1], 0.9, dark, 255, tf); line(dr, ext[1][0], ext[1][1], ext[2][0], ext[2][1], 0.9, dark, 255, tf);
        double[] e = { (ext[2][0] + ext[3][0]) / 2, (ext[2][1] + ext[3][1]) / 2 }; circle(dr, e[0], e[1], Math.max(1.2, Math.hypot(ext[2][0] - ext[3][0], ext[2][1] - ext[3][1]) * 0.7), rgb(W, 0.8), 255, tf, 10);       // the button on the tip
      } }
    for (int i = 0; i < nj; i++) { int jt = (int) js.get(i)[1]; if (jt != 8 && jt != 9) jt = i == 0 ? 8 : 9; spritJoint(dr, pole, ts[i + 1], sc[i], sc[i + 1], jt, tf, W, dark, hi); }
    return true;
  }
  /** the part of the pole between t0 and t1 (0 = heel, 1 = tip), its width scaled to s about the centre line: {left base, right base, right tip, left tip} like the pole itself */
  static double[][] band(double[][] p, double t0, double t1, double s) {
    double[] a0 = lerp(p[0], p[3], t0), a1 = lerp(p[0], p[3], t1), b0 = lerp(p[1], p[2], t0), b1 = lerp(p[1], p[2], t1);
    double[] c0 = { (a0[0] + b0[0]) / 2, (a0[1] + b0[1]) / 2 }, c1 = { (a1[0] + b1[0]) / 2, (a1[1] + b1[1]) / 2 };
    return new double[][] { { c0[0] + (a0[0] - c0[0]) * s, c0[1] + (a0[1] - c0[1]) * s }, { c0[0] + (b0[0] - c0[0]) * s, c0[1] + (b0[1] - c0[1]) * s }, { c1[0] + (b1[0] - c1[0]) * s, c1[1] + (b1[1] - c1[1]) * s }, { c1[0] + (a1[0] - c1[0]) * s, c1[1] + (a1[1] - c1[1]) * s } };
  }
  static double[] lerp(double[] a, double[] b, double t) { return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t }; }
  /** the joint at t between a part of width scale sIn (inner, thicker) and sOut (outer): 8 = cap and saddle, 9 = bees and wythe */
  static void spritJoint(Painter dr, double[][] p, double t, double sIn, double sOut, int jt, Tf tf, double[] W, double[] dark, double[] hi) {
    double[] a = lerp(p[0], p[3], t), b = lerp(p[1], p[2], t), c = { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2 };
    double[] a0 = lerp(p[0], p[3], 0), b0 = lerp(p[1], p[2], 0), a1 = lerp(p[0], p[3], 1), b1 = lerp(p[1], p[2], 1); double[] cb = { (a0[0] + b0[0]) / 2, (a0[1] + b0[1]) / 2 }, ct = { (a1[0] + b1[0]) / 2, (a1[1] + b1[1]) / 2 };
    double L = Math.hypot(ct[0] - cb[0], ct[1] - cb[1]); if (L < 1) return; final double ux = (ct[0] - cb[0]) / L, uy = (ct[1] - cb[1]) / L; final boolean fl = ux > 0;      // n points up on the screen
    final double nx = fl ? uy : -uy, ny = fl ? -ux : ux;
    double hw = Math.hypot(a[0] - b[0], a[1] - b[1]) / 2 * sIn, hwo = hw * sOut / Math.max(0.01, sIn);
    java.util.function.BiFunction<Double, Double, double[]> P = (al, ac) -> new double[] { c[0] + ux * al + nx * ac, c[1] + uy * al + ny * ac };       // along the axis, across it (+ up)
    java.util.function.BiConsumer<double[][], double[]> fill = (q, col) -> { poly(dr, q, col, 255, tf); for (int i = 0; i < q.length; i++) { double[] u = q[i], v = q[(i + 1) % q.length]; line(dr, u[0], u[1], v[0], v[1], 0.8, dark, 255, tf); } };
    if (jt == 8) {
      double cl = hw * 1.5, ch = hw * 1.45;                                                              // the cap: a heavy block on the end of the bowsprit
      fill.accept(new double[][] { P.apply(-cl, -ch), P.apply(cl * 0.4, -ch), P.apply(cl * 0.4, ch), P.apply(-cl, ch) }, rgb(W, 0.85));
      fill.accept(new double[][] { P.apply(-cl * 0.5, ch), P.apply(cl * 0.3, ch), P.apply(cl * 0.3, ch + hw * 0.7), P.apply(-cl * 0.5, ch + hw * 0.7) }, rgb(W, 0.7));       // the saddle the jib-boom rests in
      for (int q = 0; q < 4; q++) { double al = -hw * 3.2 + q * hw * 0.7; double[] r0 = P.apply(al, -hwo * 1.25), r1b = P.apply(al, hwo * 1.25 + hw * 0.7); double rl = Math.hypot(r1b[0] - r0[0], r1b[1] - r0[1]); if (!GfxCloth.band(dr, "rope", (r0[0] + r1b[0]) / 2, (r0[1] + r1b[1]) / 2, (r1b[0] - r0[0]) / rl, (r1b[1] - r0[1]) / rl, rl, 2.6, tf, 255)) fill2(dr, tf, r0, r1b, 2.0, new double[] { 196, 160, 98 }); }       // the heel lashing: turns of rope round the boom heel
      double[] ch0 = P.apply(-hw * 2.6, -hwo), ch1 = P.apply(-cl * 0.8, -ch);                                         // the heel chain
      for (int q = 0; q <= 4; q++) { double[] z = lerp(ch0, ch1, q / 4.0); circle(dr, z[0], z[1], 0.9, IRON, 255, tf, 6); }
      double[] f0 = P.apply(-cl * 0.1, -ch * 0.9), f1 = P.apply(-cl * 0.1, ch * 0.9); line(dr, f0[0], f0[1], f1[0], f1[1], 1.4, IRON, 255, tf);       // the fid through the cap
    } else {
      double bl = hw * 3.0, bh = hw * 0.8;                                                               // the bees: two cheek blocks on the sides of the jib-boom end, with a sheave each
      fill.accept(new double[][] { P.apply(-bl, -hw), P.apply(-hw * 0.4, -hw), P.apply(-hw * 0.4, -hw - bh), P.apply(-bl, -hw - bh * 0.4) }, rgb(W, 0.8));
      fill.accept(new double[][] { P.apply(-bl, hw), P.apply(-hw * 0.4, hw), P.apply(-hw * 0.4, hw + bh), P.apply(-bl, hw + bh * 0.4) }, rgb(W, 0.8));
      for (double al : new double[] { -bl * 0.7, -bl * 0.3 }) { double[] z = P.apply(al, hw + bh * 0.5); circle(dr, z[0], z[1], Math.max(1.1, hw * 0.24), IRON, 255, tf, 8); double[] z2 = P.apply(al, -hw - bh * 0.5); circle(dr, z2[0], z2[1], Math.max(1.1, hw * 0.24), IRON, 255, tf, 8); }
      double hf = hwo;                                                                                     // the wythe: a figure-8 iron ring at the tip of the jib-boom, one loop round it, one round the heel of the thinner flying jib-boom
      double r1 = hw * 1.15, r2 = Math.max(1.6, hf * 1.5), c1 = 0, c2 = hw * 0.15;
      for (int q = 0; q < 2; q++) { double r = q == 0 ? r1 : r2, off = q == 0 ? -hw * 0.45 : hw * 0.6; double[] pr = null;
        for (int z = 0; z <= 16; z++) { double an = z * Math.PI * 2 / 16, al = Math.cos(an) * Math.max(3.4, hw * 0.8), ac = off + Math.sin(an) * r * 1.12; double[] pt = P.apply(al, ac);
          if (pr != null) line(dr, pr[0], pr[1], pt[0], pt[1], 2.6, IRON, 255, tf); pr = pt; } }       // two round loops, one round each spar
      double[] x0 = P.apply(-2.6, -hw * 0.45 + r1), x1 = P.apply(2.6, hw * 0.6 - r2), x2 = P.apply(-2.6, hw * 0.6 - r2), x3 = P.apply(2.6, -hw * 0.45 + r1);                  // the crossing in the middle of the 8
      for (double[][] cr : new double[][][] { { x0, x1 }, { x2, x3 } }) line(dr, cr[0][0], cr[0][1], cr[1][0], cr[1][1], 2.6, IRON, 255, tf);
    }
  }
  static void fill2(Painter dr, Tf tf, double[] a, double[] b, double th, double[] col) { line(dr, a[0], a[1], b[0], b[1], th, col, 255, tf); }
}
