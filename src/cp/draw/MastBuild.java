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

  /** the stages of the pole (not the sails): drawn before the joints */
  public static void stages(Painter dr, Mast m, Tf tf, double[] YARD) {
    ArrayList<Rig.XtPt> js = new ArrayList<>(); for (Rig.XtPt x : Rig.xtPts(m)) if (!x.nest) js.add(x); js.sort((a, b) -> Double.compare(b.y, a.y));       // lowest joint first
    int e = era(m); double[] W = woodOf(m, YARD), dark = rgb(W, 0.62), hi = rgb(W, 1.5);
    double pw = m.pw != 0 ? m.pw : 7, top = m.y - m.h; int n = js.size() + 1;
    double[] yLo = new double[n], yHi = new double[n];
    for (int i = 0; i < n; i++) { yLo[i] = i == 0 ? m.y : js.get(i - 1).y; yHi[i] = i == js.size() ? top : js.get(i).y; }
    double kThick = e == 0 ? 1.18 : e == 1 ? 1.0 : 0.88;                      // the galleon's masts were stubbier and thicker
    double mh = Math.max(9, pw * 1.5);                                         // the masthead of a stage stands above the joint's platform (trestletrees): the cap sits on top, the stage above passes through it
    for (int i = 0; i < n; i++) { if (i < n - 1) yHi[i] -= mh; if (i > 0) yLo[i] -= mh; }
    double off = pw * kThick * 0.8; double[] CX = new double[n]; for (int i = 0; i < n; i++) CX[i] = m.x + off * i;       // seen from the side each upper stage stands a little forward of the one below: it passes through the cap in front of the lower masthead
    for (int i = 0; i < n; i++) {                                              // bottom to top: each stage is drawn over the heel of the next one
      double a = yLo[i], b = yHi[i]; if (a - b < 4) continue; double cx = CX[i];
      double fT = (m.y - b) / m.h, fL = (m.y - a) / m.h, grow = 1.0 + 0.95 * (n - i - 1) / Math.max(1, n - 1) * (n > 1 ? 1 : 0);
      double wT = pw * (1 - 0.53 * fT) * kThick, wL = pw * (1 - 0.53 * fL) * kThick;
      double ov = i == 0 ? 0 : Math.min(26, (a - b) * 0.25);                   // the heel of this stage goes down behind the head of the one below
      double hw = i == 0 ? wL : wT * 0.96;                                      // the heel of an upper stage is its own thinner size
      double[][] sl = { { cx - (i == 0 ? wL * grow : wL * grow * 0.78) / 2, a + ov }, { cx + (i == 0 ? wL * grow : wL * grow * 0.78) / 2, a + ov }, { cx + (wT * grow + 0.4 * wT) / 2, b + 4 }, { cx - (wT * grow + 0.4 * wT) / 2, b + 4 } };
      if (!GfxCloth.sparFill(dr, sl, "mast", i == 0 ? W : rgb(W, 1.04), tf, cx, m.y, 1, 0, 255)) poly(dr, sl, W, 255, tf);
      line(dr, sl[0][0], sl[0][1], sl[3][0], sl[3][1], 1.2, dark, 255, tf); line(dr, sl[1][0], sl[1][1], sl[2][0], sl[2][1], 1.2, dark, 255, tf);
      if (i > 0 && ov > 4) {                                                   // the fid: an iron pin through the heel of the stage above, and the squared foot of the heel
        double hx = cx - wL * grow * 0.39, hx1 = cx + wL * grow * 0.39;
        line(dr, hx, a + ov, hx1, a + ov, 1.3, dark, 255, tf);
        circle(dr, cx, a + ov * 0.5, Math.max(1.3, pw * 0.2), e == 2 ? IRON : rgb(W, 0.35), 255, tf, 8);
        line(dr, cx - wL * grow * 0.5, a + ov * 0.5, cx + wL * grow * 0.5, a + ov * 0.5, 0.9, rgb(W, 0.35), 255, tf); }
      if (i == 0 && e >= 0) {                                                  // wooldings: rope bands round the lower mast
        double gap = Math.max(14, pw * 3.4); for (double yy = a - gap; yy > b + 24; yy -= gap) { double ww = pw * (1 - 0.53 * (m.y - yy) / m.h) * kThick * grow / 2 + 0.8;
          if (e == 2) poly(dr, new double[][] { { cx - ww, yy }, { cx + ww, yy }, { cx + ww, yy + 2.2 }, { cx - ww, yy + 2.2 } }, IRON, 255, tf);
          else GfxCloth.band(dr, "rope", cx, yy, 1, 0, ww * 2, 2.6, tf, 255); } }
    }
    for (int i = 0; i < n; i++) {                                              // heads: cheeks (bolsters), then the cap
      double b = yHi[i], a = yLo[i]; if (a - b < 4) continue; double cx = CX[i]; boolean tip = i == n - 1;
      double fT = (m.y - b) / m.h, wT = pw * (1 - 0.53 * fT) * kThick, grow = 1.0 + 0.95 * (n - i - 1) / Math.max(1, n - 1) * (n > 1 ? 1 : 0);
      if (!tip) {
        double hl = Math.min(a - b, 0.14 * m.h) * 0.8, cw = wT * grow * 0.5 + wT * 0.95, ch = Math.max(5, pw * 0.9);
        for (int sg = -1; sg <= 1; sg += 2) { double bx = cx + sg * wT * grow * 0.5; poly(dr, new double[][] { { bx, b + 4 }, { bx + sg * wT * 0.32, b + 6 }, { bx + sg * wT * 0.32, b + 4 + hl }, { bx, b + 6 + hl } }, rgb(W, 0.8), 255, tf); }
        if (e == 0) { poly(dr, new double[][] { { cx - cw, b + ch * 0.6 }, { cx + cw, b + ch * 0.6 }, { cx + cw * 0.82, b - ch * 0.6 }, { cx - cw * 0.82, b - ch * 0.6 } }, dark, 255, tf); }       // a round masthead block
        else poly(dr, new double[][] { { cx - cw, b + ch * 0.6 }, { cx + cw, b + ch * 0.6 }, { cx + cw, b - ch * 0.6 }, { cx - cw, b - ch * 0.6 } }, e == 2 ? IRON : dark, 255, tf);
        poly(dr, new double[][] { { cx + cw * 0.2, b + ch * 0.6 }, { cx + cw * 0.78, b + ch * 0.6 }, { cx + cw * 0.78, b - ch * 0.6 }, { cx + cw * 0.2, b - ch * 0.6 } }, rgb(W, 0.35), 255, tf);       // the hole of the cap: the stage above goes through it, in front
        line(dr, cx - cw, b - ch * 0.6, cx + cw, b - ch * 0.6, 1.4, hi, 255, tf); for (int sg = -1; sg <= 1; sg += 2) circle(dr, cx + sg * cw * 0.85, b, 1.1, hi, 255, tf, 6);
      } else { double r = Math.max(2.6, wT * 0.7); circle(dr, cx, b - 1, r, rgb(W, 1.25), 255, tf, 10); line(dr, cx - r, b - 1, cx + r, b - 1, 0.8, dark, 255, tf); line(dr, cx, b - r - 1, cx, b - r - 6, 1.0, dark, 255, tf); }   // the truck on the very top
    }
  }

  /** the x of the pole axis at height y: each stage above a joint stands a little forward of the one below it */
  static double axisX(Mast m, double y) { double pw = m.pw != 0 ? m.pw : 7, kThick = era(m) == 0 ? 1.18 : era(m) == 1 ? 1.0 : 0.88; int k = 0; for (Rig.XtPt q : Rig.xtPts(m)) if (!q.nest && q.y > y + 0.5) k++; return m.x + pw * kThick * 0.8 * k; }
  /** one joint: a top (platform), crosstrees, or the crow's nest. kd: 0 auto, 1 crosstrees only, 2 top */
  public static void joint(Painter dr, Mast m, Rig.XtPt x, boolean lowest, Tf tf, double[] YARD) {
    int e = era(m); double[] W = woodOf(m, YARD); double pwh = (m.pw != 0 ? m.pw : 7) / 2, w = x.w;
    double cx = axisX(m, x.y); if (x.nest) { nest(dr, m, x, tf, W, e, cx); return; }
    int kd = x.kd; boolean isTop = kd == 2 || (kd == 0 && lowest);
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
