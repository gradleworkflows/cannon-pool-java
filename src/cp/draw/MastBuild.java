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
  static double[] woodOf(Mast m, double[] YARD) { return m.mc != null && m.mc.length >= 3 ? new double[] { m.mc[0], m.mc[1], m.mc[2] } : YARD; }
  /** a mast with at least one joint (not a nest) is drawn stage by stage */
  public static boolean staged(Mast m) { if (Sails.isRopeSail(m) || Sails.isFixed(m) || m.rig.equals("sprittop")) return false; for (Rig.XtPt q : Rig.xtPts(m)) if (!q.nest) return true; return false; }
  static int era(Mast m) { return Math.max(0, Math.min(2, m.ms)); }

  /** the joint types between two stages of a mast (the list the designer picks from; 0 = by era) */
  public static final String[] JOINTS = { "by era", "1 Fidded doubling (cap, trestle-trees, fid)", "2 Cross-tree and trestle-tree fid joint", "3 Continuous pole with shoulder / stop", "4 Step-and-cap joint (stepped heel, ring cap)", "5 Double iron collar / clasp hoop", "6 Lashed / woolded overlap", "7 Scarfed and hooped extension" };
  /** the joint type used at joint k (0 = lowest) */
  static int jtOf(Mast m, Rig.XtPt x, int k) { if (x != null && x.jt > 0 && x.jt <= 7) return x.jt; int e = era(m); return e == 0 ? (k == 0 ? 1 : 6) : e == 1 ? (k == 0 ? 1 : 2) : (k == 0 ? 1 : 5); }
  static double ratioOf(int jt) { return jt == 3 ? 0.80 : jt == 7 ? 0.92 : jt == 5 ? 0.82 : 0.72; }
  static double fwdOf(int jt) { return jt == 3 || jt == 7 ? 0 : jt == 5 ? 0.35 : 1.0; }
  static double mhOf(int jt, double pw) { return jt == 1 || jt == 2 || jt == 4 ? Math.max(9, pw * 1.5) : jt == 6 ? Math.max(5, pw) : 3; }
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
      double ov = i == 0 ? 0 : ovOf(jl, pw, a - b);                            // the heel of this stage goes down beside the head of the one below
      double[][] sl = { { cx - wL / 2, a + ov }, { cx + wL / 2, a + ov }, { cx + wT / 2, b + 4 }, { cx - wT / 2, b + 4 } };
      if (jl == 7) { sl[0][1] = a; sl[1][1] = a; }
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
    } else if (jt == 5) {                                                      // double iron collar: two hoops with clasp lugs
      for (double dy : new double[] { 0, 5.5 }) { poly(dr, new double[][] { { cx - wT * 0.5 - 1.2, b + dy + 3 }, { cx + wT * 0.5 + 1.2, b + dy + 3 }, { cx + wT * 0.5 + 1.2, b + dy }, { cx - wT * 0.5 - 1.2, b + dy } }, IRON, 255, tf); }
      for (int sg = -1; sg <= 1; sg += 2) circle(dr, cx + sg * (wT * 0.5 + 1.8), b + 3, 1.3, IRON, 255, tf, 6);
    } else if (jt == 6) {                                                      // lashed: a small round head and the rope bands
      poly(dr, new double[][] { { cx - wT * 0.55, b + 4 }, { cx + wT * 0.55, b + 4 }, { cx + wT * 0.4, b - 3 }, { cx - wT * 0.4, b - 3 } }, dark, 255, tf);
      for (int q = 0; q < 3; q++) GfxCloth.band(dr, "rope", cx, b + 6 + q * 3.6, 1, 0, wT * 1.1, 2.4, tf, 255);
    } else if (jt == 3) {                                                      // the shoulder: the pole steps down here, an iron band holds the stop
      poly(dr, new double[][] { { cx - wT * 0.5 - 2.4, b + 6 }, { cx + wT * 0.5 + 2.4, b + 6 }, { cx + wT * 0.5 + 0.6, b }, { cx - wT * 0.5 - 0.6, b } }, rgb(W, 0.9), 255, tf);
      poly(dr, new double[][] { { cx - wT * 0.5 - 2.6, b + 8.5 }, { cx + wT * 0.5 + 2.6, b + 8.5 }, { cx + wT * 0.5 + 2.6, b + 6 }, { cx - wT * 0.5 - 2.6, b + 6 } }, IRON, 255, tf);
    } else if (jt == 7) {                                                      // hoops round the scarf
      for (double dy : new double[] { 3, 9 }) poly(dr, new double[][] { { cx - wT * 0.5 - 1, b + dy + 2.2 }, { cx + wT * 0.5 + 1, b + dy + 2.2 }, { cx + wT * 0.5 + 1, b + dy }, { cx - wT * 0.5 - 1, b + dy } }, IRON, 255, tf);
    }
  }

  /** the heel of a stage and what holds it to the head below (fid and fid-hole, tenon, step, hoop, lashing, scarf) */
  static void heel(Painter dr, Mast m, Tf tf, double[] W, double[] dark, int e, int jt, double cx, double cxLow, double a, double ov, double wL, double scLow, double pw, double kThick, double my, double mhgt) {
    double ys = a + ov * 0.55, hwid = wL * 0.5;
    if (jt == 1 || jt == 2) {
      poly(dr, new double[][] { { cx - wL * 0.18, ys - 1.8 }, { cx + wL * 0.18, ys - 1.8 }, { cx + wL * 0.18, ys + 1.8 }, { cx - wL * 0.18, ys + 1.8 } }, rgb(W, 0.3), 255, tf);       // the fid-hole through the heel
      poly(dr, new double[][] { { cx - hwid - 1.6, ys - 1.0 }, { cx + hwid + 1.6, ys - 0.6 }, { cx + hwid + 1.6, ys + 0.8 }, { cx - hwid - 1.6, ys + 1.0 } }, e == 2 ? IRON : rgb(W, 1.45), 255, tf);       // the fid: a wedge pin of iron or hardwood
      poly(dr, new double[][] { { cx - wL * 0.22, a + ov }, { cx + wL * 0.22, a + ov }, { cx + wL * 0.22, a + ov + 4 }, { cx - wL * 0.22, a + ov + 4 } }, rgb(W, 0.8), 255, tf);       // the heel tenon: square, it sits on the trestle-trees
    } else if (jt == 4) {
      poly(dr, new double[][] { { cx, a + ov - ov * 0.4 }, { cx + hwid, a + ov - ov * 0.4 }, { cx + hwid, a + ov }, { cx, a + ov } }, rgb(W, 0.35), 255, tf);       // the stepped heel: a notch that sits on the head below
      poly(dr, new double[][] { { cx - hwid - 0.8, ys - 1.4 }, { cx + hwid + 0.8, ys - 1.4 }, { cx + hwid + 0.8, ys + 1.4 }, { cx - hwid - 0.8, ys + 1.4 } }, e == 2 ? IRON : rgb(W, 0.4), 255, tf);
    } else if (jt == 5) {
      poly(dr, new double[][] { { cx - hwid - 1.2, a + ov - 3 }, { cx + hwid + 1.2, a + ov - 3 }, { cx + hwid + 1.2, a + ov }, { cx - hwid - 1.2, a + ov } }, IRON, 255, tf);
      for (int sg = -1; sg <= 1; sg += 2) circle(dr, cx + sg * (hwid + 1.8), a + ov - 1.5, 1.3, IRON, 255, tf, 6);
    } else if (jt == 6) {
      double xl = Math.min(cx, cxLow) - Math.max(wL, 2 * pw * kThick * scLow) / 2, xr = Math.max(cx, cxLow) + Math.max(wL, 2 * pw * kThick * scLow) / 2;
      for (double yy = a + 2; yy < a + ov; yy += 4.4) GfxCloth.band(dr, "rope", (xl + xr) / 2, yy, 1, 0, xr - xl + 0.6, 2.6, tf, 255);       // the long lashing: many turns of rope round both spars
    } else if (jt == 7) {
      line(dr, cx - hwid, a + wL * 1.6, cx + hwid, a - wL * 1.6, 1.0, dark, 255, tf);                                                       // the scarf: the long diagonal seam
      line(dr, cx - hwid, a + wL * 1.6 + 1.4, cx + hwid, a - wL * 1.6 + 1.4, 0.6, rgb(W, 1.4), 255, tf);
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
}
