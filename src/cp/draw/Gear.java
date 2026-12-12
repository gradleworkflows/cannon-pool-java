package cp.draw;

/** Hats and beards on a baked crew frame. The figures face right. head = {centre x, top y, front x, back x, chin y} in the frame's pixels (res/art/chars/heads.json), M = frame -> painter.
 *  Every piece is built from smooth shapes in layers (base, shade, highlight, trim, weave) so it reads as cloth, straw or felt and not as a flat polygon. */
final class Gear {
  private Gear() {}
  /** a closed Catmull-Rom curve through the points */
  static double[][] sm(double[][] p) {
    int n = p.length, S = 4; double[][] o = new double[n * S][];
    for (int i = 0; i < n; i++) { double[] a = p[(i + n - 1) % n], b = p[i], c = p[(i + 1) % n], d = p[(i + 2) % n];
      for (int k = 0; k < S; k++) { double t = k / (double) S, t2 = t * t, t3 = t2 * t; o[i * S + k] = new double[] { 0.5 * (2 * b[0] + (-a[0] + c[0]) * t + (2 * a[0] - 5 * b[0] + 4 * c[0] - d[0]) * t2 + (-a[0] + 3 * b[0] - 3 * c[0] + d[0]) * t3), 0.5 * (2 * b[1] + (-a[1] + c[1]) * t + (2 * a[1] - 5 * b[1] + 4 * c[1] - d[1]) * t2 + (-a[1] + 3 * b[1] - 3 * c[1] + d[1]) * t3) }; } }
    return o;
  }
  static double[] col(double[] c, double k) { return new double[] { Math.min(255, c[0] * k), Math.min(255, c[1] * k), Math.min(255, c[2] * k) }; }
  static void poly(Painter dr, double[] M, double[][] Q, double[] c, double a) { double[][] P = new double[Q.length][]; for (int i = 0; i < Q.length; i++) P[i] = CaptainSprite.ap(M, Q[i][0], Q[i][1]); dr.fill(P, c[0], c[1], c[2], a); }
  static void smooth(Painter dr, double[] M, double[][] Q, double[] c, double a) { poly(dr, M, sm(Q), c, a); }
  /** a thin line from (x0,y0) to (x1,y1), w pixels wide */
  static void line(Painter dr, double[] M, double x0, double y0, double x1, double y1, double w, double[] c, double a) {
    double dx = x1 - x0, dy = y1 - y0, d = Math.max(1e-6, Math.hypot(dx, dy)), nx = -dy / d * w / 2, ny = dx / d * w / 2; poly(dr, M, new double[][] { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } }, c, a);
  }
  static double rnd(int i, double s) { double v = Math.sin(i * 12.9898 + s * 78.233) * 43758.5453; return v - Math.floor(v); }

  static void draw(Painter dr, double[] M, double[] hd, CrewRig.Look lk, double a) {
    double cx = hd[0], top = hd[1], fx = hd[2], bx = hd[3], ch = hd[4], hw = fx - bx, ry = top + 10.5;
    if (lk.beard > 0) beard(dr, M, cx, top, fx, bx, ch, hw, lk, a);
    double[] hc = lk.hatC, dk = col(hc, 0.62), lt = col(hc, 1.22), vd = col(hc, 0.42);
    if (lk.hat == 1 || lk.hat == 4 || lk.hat == 2) { double k = lk.hat == 2 ? 0.7 : 1; poly(dr, M, new double[][] { { bx + 5, ry + 2.5 }, { fx + 0.5, ry + 2.5 }, { fx + 0.5, ry + 7 * k }, { fx - 5, ry + 6.5 * k }, { bx + 5, ry + 5 } }, new double[] { 20, 12, 8 }, a * 0.34); }   // the brim's shadow on the face
    switch (lk.hat) {
      case 1: {   // straw hat: wide brim with a droop, domed crown, ribbon band with a knot and tail, weave
        smooth(dr, M, new double[][] { { bx - 11, ry + 0.6 }, { bx - 4, ry - 1.2 }, { cx, ry - 1.7 }, { fx + 6, ry - 0.4 }, { fx + 14.5, ry + 2.2 }, { fx + 8, ry + 3.6 }, { cx + 1, ry + 3.2 }, { bx - 3, ry + 3.4 } }, col(hc, 0.86), a);
        poly(dr, M, new double[][] { { bx - 10, ry + 1.6 }, { cx, ry + 2.4 }, { fx + 13, ry + 2.4 }, { fx + 8, ry + 3.6 }, { cx + 1, ry + 3.2 }, { bx - 3, ry + 3.4 } }, dk, a * 0.85);                  // the brim's shaded underside
        for (int k = 0; k < 9; k++) { double x = bx - 6 + k * (hw + 18) / 8.0; line(dr, M, x, ry - 1, x + (x - cx) * 0.18, ry + 3, 0.5, vd, a * 0.28); }              // the weave across the brim
        smooth(dr, M, new double[][] { { bx - 3, ry }, { bx - 3.6, top + 3 }, { bx + 1, top - 4.6 }, { cx - 1, top - 8 }, { cx + 4, top - 8.4 }, { fx - 0.5, top - 5.2 }, { fx + 3.6, top + 2.4 }, { fx + 4.2, ry } }, hc, a);
        smooth(dr, M, new double[][] { { bx - 3, ry }, { bx - 3.6, top + 3 }, { bx - 1, top - 2 }, { cx - 4, top - 1 }, { cx - 3, ry - 1 } }, dk, a * 0.7);                              // the back of the crown in shade
        smooth(dr, M, new double[][] { { cx + 3, top - 7.4 }, { fx - 1, top - 4.6 }, { fx + 1.8, top + 1.6 }, { fx - 1, top } , { cx + 5, top - 5 } }, lt, a * 0.55);                  // light on the front
        for (int k = 0; k < 8; k++) { double y = top - 6.4 + k * 1.9, t = (ry - y) / (ry - top + 8.4), w = (hw / 2 + 3.8) * Math.sqrt(Math.max(0.02, 1 - t * t * 0.95)); line(dr, M, cx + 0.6 - w, y, cx + 0.6 + w, y, 0.45, vd, a * 0.3); }   // the weave of the crown
        double[] rb = { 112, 46, 34 }; poly(dr, M, new double[][] { { bx - 3.2, ry - 4.4 }, { cx, ry - 5.2 }, { fx + 3.4, ry - 4.4 }, { fx + 4.1, ry - 0.6 }, { cx, ry - 0.8 }, { bx - 3.4, ry - 0.4 } }, rb, a);
        line(dr, M, bx - 3, ry - 2.6, fx + 3.8, ry - 2.6, 0.7, new double[] { 205, 170, 90 }, a * 0.7);
        poly(dr, M, new double[][] { { bx - 3, ry - 3.6 }, { bx - 8, ry + 1.5 }, { bx - 6.4, ry + 2.8 }, { bx - 2.2, ry - 0.8 } }, col(rb, 0.8), a);                                // the ribbon tail
        break; }
      case 2: {   // flat cap: a full crown that pouches forward, panel seams, a button, a stiff short peak
        smooth(dr, M, new double[][] { { bx - 3.2, ry + 0.4 }, { bx - 4.4, top + 2 }, { cx - 3, top - 3.8 }, { cx + 4, top - 5 }, { fx + 2, top - 2.4 }, { fx + 6.2, top + 4.4 }, { fx + 6, ry + 0.6 }, { cx, ry + 1.4 } }, hc, a);
        smooth(dr, M, new double[][] { { bx - 3.2, ry + 0.4 }, { bx - 4.4, top + 2 }, { cx - 3, top - 3.8 }, { cx - 1, top + 1 }, { cx - 3, ry + 0.4 } }, dk, a * 0.75);
        smooth(dr, M, new double[][] { { cx + 4, top - 4.4 }, { fx + 1.6, top - 2 }, { fx + 5, top + 3 }, { fx + 2, top + 1 }, { cx + 6, top - 2.5 } }, lt, a * 0.5);
        for (int k = 0; k < 3; k++) { double ex = cx - 4 + k * 6.5; line(dr, M, cx + 1, top - 4.4, ex + 2, ry + 0.8, 0.5, vd, a * 0.4); }
        for (int k = 0; k < 26; k++) { double x = bx - 2 + rnd(k, 1) * (hw + 7), y = top - 3 + rnd(k, 2) * 12; poly(dr, M, new double[][] { { x, y }, { x + 0.8, y }, { x + 0.8, y + 0.8 }, { x, y + 0.8 } }, rnd(k, 3) < 0.5 ? dk : lt, a * 0.3); }   // wool flecks
        poly(dr, M, new double[][] { { cx + 0.2, top - 5.2 }, { cx + 2.4, top - 5.2 }, { cx + 2.4, top - 3.4 }, { cx + 0.2, top - 3.4 } }, dk, a);
        poly(dr, M, new double[][] { { fx + 1, ry - 0.8 }, { fx + 10.5, ry + 1.8 }, { fx + 10, ry + 3.4 }, { fx + 1, ry + 2.4 } }, col(hc, 0.55), a); line(dr, M, fx + 1.5, ry + 0.2, fx + 9.5, ry + 2.1, 0.6, lt, a * 0.6);
        poly(dr, M, new double[][] { { bx - 3.6, ry - 0.8 }, { fx + 6, ry - 0.8 }, { fx + 6.2, ry + 1.2 }, { bx - 3.6, ry + 1.4 } }, col(hc, 0.72), a);
        break; }
      case 3: {   // kerchief knotted at the back with two tails, patterned
        smooth(dr, M, new double[][] { { bx - 3.4, ry + 2.5 }, { bx - 4.2, top + 2 }, { cx - 3, top - 3 }, { cx + 4, top - 3.6 }, { fx + 0.5, top - 1 }, { fx + 3.2, top + 5.5 }, { fx + 3.4, ry + 0.8 }, { cx, ry + 1.8 } }, hc, a);
        smooth(dr, M, new double[][] { { bx - 3.4, ry + 2.5 }, { bx - 4.2, top + 2 }, { cx - 3, top - 3 }, { cx - 2, top + 3 }, { cx - 4, ry } }, dk, a * 0.7);
        poly(dr, M, new double[][] { { bx - 3, ry - 0.5 }, { cx, ry - 1.2 }, { fx + 3.4, ry - 0.6 }, { fx + 3.4, ry + 1.2 }, { cx, ry + 1.8 }, { bx - 3, ry + 2.4 } }, col(hc, 0.82), a);                  // the tied edge across the brow
        for (int k = 0; k < 14; k++) { double x = bx - 1 + rnd(k, 5) * (hw + 3), y = top - 1.6 + rnd(k, 6) * 9; poly(dr, M, new double[][] { { x, y }, { x + 1.1, y }, { x + 1.1, y + 1.1 }, { x, y + 1.1 } }, col(hc, 1.5), a * 0.55); }   // polka dots
        smooth(dr, M, new double[][] { { bx - 5.4, ry - 3.4 }, { bx - 2.6, ry - 4.4 }, { bx - 1.4, ry - 1.2 }, { bx - 3.8, ry } }, dk, a);                                                   // the knot
        poly(dr, M, new double[][] { { bx - 4.6, ry - 1.4 }, { bx - 11, ry + 1.5 }, { bx - 12, ry + 4 }, { bx - 7.6, ry + 3 }, { bx - 3.4, ry + 0.4 } }, col(hc, 0.9), a);
        poly(dr, M, new double[][] { { bx - 4.2, ry - 0.8 }, { bx - 8.5, ry + 5.5 }, { bx - 6.4, ry + 7.5 }, { bx - 3, ry + 2 } }, col(hc, 0.74), a);
        break; }
      case 4: {   // soft felt hat: dented crown, brim up behind and turned down in front, band with a buckle, a feather
        smooth(dr, M, new double[][] { { bx - 9.5, ry - 1.4 }, { bx - 3, ry + 0.2 }, { cx, ry + 0.9 }, { fx + 4, ry + 0.6 }, { fx + 12.5, ry + 3.6 }, { fx + 6, ry + 4.2 }, { cx + 1, ry + 3 }, { bx - 3, ry + 2.8 }, { bx - 10.5, ry + 0.8 } }, col(hc, 0.84), a);
        poly(dr, M, new double[][] { { cx, ry + 1.6 }, { fx + 11.5, ry + 3.8 }, { fx + 6, ry + 4.2 }, { cx + 1, ry + 3 } }, vd, a * 0.55);
        smooth(dr, M, new double[][] { { bx - 3, ry + 0.4 }, { bx - 3.8, top + 2 }, { bx + 0.5, top - 5.6 }, { cx - 1, top - 7 }, { cx + 1.6, top - 4.8 }, { cx + 4.6, top - 7.4 }, { fx, top - 4.6 }, { fx + 3.6, top + 2.4 }, { fx + 4.2, ry + 0.6 } }, hc, a);
        smooth(dr, M, new double[][] { { bx - 3, ry + 0.4 }, { bx - 3.8, top + 2 }, { bx + 0.5, top - 5.6 }, { cx - 1, top - 7 }, { cx - 0.4, top + 1 }, { cx - 3, ry } }, dk, a * 0.7);
        smooth(dr, M, new double[][] { { cx + 4.8, top - 6.6 }, { fx - 0.4, top - 4.2 }, { fx + 2.4, top + 1.6 }, { cx + 6.4, top - 3.5 } }, lt, a * 0.45);
        poly(dr, M, new double[][] { { bx - 3.2, ry - 3.4 }, { cx, ry - 4.4 }, { fx + 3.6, ry - 3.4 }, { fx + 4.1, ry + 0.2 }, { cx, ry - 0.4 }, { bx - 3.4, ry + 0.2 } }, col(hc, 0.3), a);
        poly(dr, M, new double[][] { { fx + 0.4, ry - 3.6 }, { fx + 3.2, ry - 3.4 }, { fx + 3.4, ry - 0.2 }, { fx + 0.6, ry - 0.2 } }, new double[] { 214, 176, 74 }, a); poly(dr, M, new double[][] { { fx + 1.2, ry - 2.6 }, { fx + 2.6, ry - 2.6 }, { fx + 2.6, ry - 1.2 }, { fx + 1.2, ry - 1.2 } }, col(hc, 0.3), a);
        if (lk.hatDeco == 1) { smooth(dr, M, new double[][] { { bx - 2, ry - 3 }, { bx - 7, top - 3 }, { bx - 13, top - 4.6 }, { bx - 8.5, top - 0.6 }, { bx - 3, ry - 2 } }, new double[] { 236, 230, 214 }, a); line(dr, M, bx - 2, ry - 3, bx - 12, top - 4, 0.6, new double[] { 150, 140, 120 }, a * 0.8); }
        break; }
      case 5: {   // knitted wool cap: ribbed folded band, slouch hanging down the back
        smooth(dr, M, new double[][] { { bx - 3, ry + 1 }, { bx - 4, top + 1 }, { cx - 4, top - 5 }, { cx + 3, top - 5.4 }, { fx + 1, top - 1.4 }, { fx + 3.8, top + 5 }, { fx + 3.8, ry + 0.4 }, { cx, ry + 1.6 } }, hc, a);
        smooth(dr, M, new double[][] { { bx - 4, top + 1 }, { bx - 8, top + 7 }, { bx - 13, top + 12.5 }, { bx - 8, top + 12 }, { bx - 3, top + 6.5 }, { bx - 3.4, ry } }, col(hc, 0.82), a);          // the slouch falling behind
        poly(dr, M, new double[][] { { bx - 3.4, ry - 3.6 }, { cx, ry - 4.4 }, { fx + 3.8, ry - 3.6 }, { fx + 4, ry + 0.6 }, { cx, ry + 0.2 }, { bx - 3.4, ry + 1 } }, col(hc, 1.12), a);                 // the folded band
        for (int k = 0; k < 11; k++) { double x = bx - 2.4 + k * (hw + 6) / 10.0; line(dr, M, x, ry - 3.8, x, ry + 0.5, 0.5, vd, a * 0.35); line(dr, M, x + (x - cx) * 0.05, top - 4 + Math.abs(x - cx) * 0.2, x, ry - 4, 0.45, vd, a * 0.22); }
        smooth(dr, M, new double[][] { { bx - 3, ry + 1 }, { bx - 4, top + 1 }, { cx - 4, top - 5 }, { cx - 2, top + 2 }, { cx - 4, ry } }, dk, a * 0.6);
        break; }
      default: break;
    }
  }
  /** a beard on the jaw (never over the mouth and nose): stubble, a short full beard, a long one, a goatee; each with darker undersides, light strands and a moustache */
  static void beard(Painter dr, double[] M, double cx, double top, double fx, double bx, double ch, double hw, CrewRig.Look lk, double a) {
    double[] bc = lk.beardC, dk = col(bc, 0.62), lt = col(bc, 1.35); int b = lk.beard;
    if (b == 1) { for (int k = 0; k < 60; k++) { double t = rnd(k, 11), x = fx - 12 + t * 11, y = top + 15.5 + t * 3 + rnd(k, 12) * (ch - top - 16.5 - t * 1.5); poly(dr, M, new double[][] { { x, y }, { x + 0.9, y }, { x + 0.9, y + 0.9 }, { x, y + 0.9 } }, bc, a * 0.5); } return; }
    double len = b == 3 ? 12.5 : b == 2 ? 6 : 3.5;
    double[][] jaw = b == 4 ? new double[][] { { fx - 3.8, ch - 3 }, { fx - 0.8, ch - 2.6 }, { fx - 0.8, ch + len * 0.4 }, { fx - 2.4, ch + len }, { fx - 4.2, ch + len * 0.3 } }
      : new double[][] { { fx - 12.5, top + 13.5 }, { fx - 9.5, top + 16 }, { fx - 6.5, top + 18.6 }, { fx - 3.6, top + 19.6 }, { fx - 1.2, top + 20.4 }, { fx - 0.4, ch - 1.5 }, { fx - 1.8, ch + len }, { fx - 6, ch + len * 0.9 }, { fx - 11, ch - 0.5 }, { fx - 13.5, top + 17.5 } };
    smooth(dr, M, jaw, bc, a * 0.96);
    if (b != 4) { smooth(dr, M, new double[][] { { fx - 11, ch - 0.5 }, { fx - 6, ch + len * 0.9 }, { fx - 1.8, ch + len }, { fx - 5, ch + len * 0.2 } }, dk, a * 0.8);                       // the underside in shade
      int n = b == 3 ? 10 : 7; for (int k = 0; k < n; k++) { double t = k / (double) (n - 1), x0 = fx - 10 + 8.5 * t, y0 = top + 17 + 2.5 * t, x1 = x0 + 0.4 + rnd(k, 14) * 1.2, y1 = ch + len * (0.5 + 0.45 * rnd(k, 15)); line(dr, M, x0, y0, x1, y1, 0.55, k % 2 == 0 ? lt : dk, a * 0.5); } }
    smooth(dr, M, new double[][] { { fx - 5.2, top + 17.6 }, { fx - 0.2, top + 17.9 }, { fx + 0.7, top + 18.9 }, { fx - 0.2, top + 19.6 }, { fx - 4.6, top + 19 } }, col(bc, 1.05), a);   // the moustache
    line(dr, M, fx - 5, top + 18.4, fx + 0.6, top + 19, 0.45, lt, a * 0.6);
  }
}
