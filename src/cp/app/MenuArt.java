package cp.app;

import java.util.ArrayList;

/** The hero drawings of the main menu, all drawn in code in the plans style: a great ship in section lines, a compass rose, a stamped seal, a soft vignette. */
public final class MenuArt {
  static final double[] INK = Ui.P_INK, LINE = Ui.P_LINE, BRASS = { 236, 200, 116 }, CLOTH = { 238, 230, 208 };
  double cx, cy, sc, sin, cos;                      // the ship's place on the sheet, its scale and its slow roll
  Ui ui;
  double[] at(double x, double y) { double rx = x * cos - y * sin, ry = x * sin + y * cos; return new double[] { cx + rx * sc, cy + ry * sc }; }
  void seg(double x0, double y0, double x1, double y1, double w, double[] c, double a) { double[] p = at(x0, y0), q = at(x1, y1); ui.line(p[0], p[1], q[0], q[1], w, c, a); }
  void poly(double[][] p, double w, double[] c, double a, boolean close) { for (int i = 0; i + 1 < p.length; i++) seg(p[i][0], p[i][1], p[i + 1][0], p[i + 1][1], w, c, a); if (close) seg(p[p.length - 1][0], p[p.length - 1][1], p[0][0], p[0][1], w, c, a); }
  void fill(double[][] p, double[] c, double a) { double[][] q = new double[p.length][]; for (int i = 0; i < q.length; i++) q[i] = at(p[i][0], p[i][1]); ui.rects.fill(q, c[0], c[1], c[2], a); }

  /** a square sail hung from the yard at (mx, y0) down to (mx, y1), half-width w at the head and w2 at the foot, belly to the right (the wind) */
  void sail(double mx, double y0, double y1, double w, double w2, double belly) {
    ArrayList<double[]> p = new ArrayList<>(); int n = 8;
    for (int i = 0; i <= n; i++) { double t = i / (double) n; p.add(new double[] { mx + w - (w - w2) * t + 4 * t * (1 - t) * belly, y0 + (y1 - y0) * t }); }
    for (int i = n; i >= 0; i--) { double t = i / (double) n; p.add(new double[] { mx - w + (w - w2) * t + 4 * t * (1 - t) * belly, y0 + (y1 - y0) * t }); }
    p.add(new double[] { mx - w, y0 });
    double[][] a = p.toArray(new double[0][]); fill(a, CLOTH, 26); poly(a, 1.3, INK, 215, false);
    for (int i = 1; i < 3; i++) { double t = i / 3.0; seg(mx - w + (w - w2) * t + 4 * t * (1 - t) * belly - 0, y0 + (y1 - y0) * t, mx + w - (w - w2) * t + 4 * t * (1 - t) * belly, y0 + (y1 - y0) * t, 0.7, LINE, 110); }   // the seams
    seg(mx - w - 8, y0, mx + w + 8, y0, 2.4, INK, 240);                                               // the yard
  }
  /** the whole galleon, bow to the right, in local units (about 1000 wide); t = seconds for the roll */
  public void ship(Ui ui, double cx, double cy, double sc, double t) {
    this.ui = ui; this.cx = cx; this.cy = cy; this.sc = sc; double roll = Math.sin(t * 0.55) * 0.012; sin = Math.sin(roll); cos = Math.cos(roll);
    double bob = Math.sin(t * 0.8) * 3; this.cy += bob;
    // the sea line and its hatching
    for (int i = -14; i <= 14; i++) seg(i * 40, 6, i * 40 - 22, 22, 0.8, LINE, 110); seg(-560, 2, 600, 2, 1.2, LINE, 190);
    // the hull
    double[][] hull = { { -440, -176 }, { -300, -176 }, { -300, -112 }, { 330, -112 }, { 432, -142 }, { 468, -142 }, { 474, -104 }, { 532, -72 }, { 410, 18 }, { 200, 46 }, { -250, 46 }, { -402, 10 }, { -446, -62 } };
    fill(hull, new double[] { 30, 70, 120 }, 120); poly(hull, 1.8, INK, 255, true);
    seg(-446, -62, 474, -90, 1, LINE, 170); seg(-402, 10, 410, 6, 1, LINE, 140); seg(-300, -112, -300, -60, 1, LINE, 150);   // wales
    for (int i = 0; i < 14; i++) { double x = -250 + i * 40; double[][] gp = { { x, -84 }, { x + 18, -84 }, { x + 18, -68 }, { x, -68 } }; poly(gp, 1, INK, 200, true); }   // gun ports
    for (int i = 0; i < 4; i++) { double x = -420 + i * 20; double[][] w = { { x, -140 }, { x + 11, -140 }, { x + 11, -122 }, { x, -122 } }; poly(w, 0.9, INK, 170, true); }  // stern windows
    // masts: x, top, and the sails (yard y values), mizzen has a lateen
    double[][] mast = { { -250, -400 }, { -20, -640 }, { 230, -540 } };
    for (double[] m : mast) { seg(m[0], -112, m[0], m[1], 3, INK, 255); ui.circle(at(m[0], m[1])[0], at(m[0], m[1])[1], 2.5, BRASS, 255); }
    sail(-20, -560, -400, 118, 150, 34); sail(-20, -392, -214, 150, 170, 40); sail(-20, -206, -126, 170, 178, 22); sail(-20, -612, -566, 70, 92, 14);
    sail(230, -468, -336, 100, 124, 30); sail(230, -330, -190, 124, 140, 30); sail(230, -184, -126, 140, 146, 16); sail(230, -512, -472, 58, 76, 10);
    // the mizzen's lateen: a long yard and a triangle
    seg(-370, -150, -130, -330, 2.6, INK, 240); double[][] lat = { { -362, -156 }, { -134, -326 }, { -150, -150 } }; fill(lat, CLOTH, 24); poly(lat, 1.3, INK, 215, true);
    // bowsprit and its sails
    seg(468, -124, 650, -232, 2.6, INK, 255); double[][] jib = { { 230, -520 }, { 640, -228 }, { 288, -146 } }; fill(jib, CLOTH, 18); poly(jib, 1.1, LINE, 200, true);
    // rigging: stays and shrouds
    seg(-250, -400, -20, -632, 0.9, LINE, 200); seg(-20, -640, 230, -534, 0.9, LINE, 200); seg(230, -540, 590, -214, 0.9, LINE, 190); seg(-250, -400, -420, -176, 0.9, LINE, 190);
    for (double[] m : mast) for (int i = 0; i < 7; i++) { double yy = -(180 + i * (m[1] == -400 ? 28 : 46)); if (yy < m[1] + 30) break; double u = (-112 - yy) / 160.0; seg(m[0], yy, m[0] - 62 - u * 14, -112, 0.7, LINE, 150); seg(m[0], yy, m[0] + 62 + u * 14, -112, 0.7, LINE, 150); }
    // pennants
    for (double[] m : mast) { double[] p = at(m[0], m[1]); double w = Math.sin(t * 3 + m[0]) * 3; ui.line(p[0], p[1], p[0] - 34 * sc, p[1] + 3 * sc + w, 2, new double[] { 196, 60, 52 }, 255); }
    // the plan's measures
    double bx0 = -446, bx1 = 532, dy = 96; seg(bx0, dy, bx1, dy, 1, INK, 220); seg(bx0, dy - 6, bx0, dy + 6, 1, INK, 220); seg(bx1, dy - 6, bx1, dy + 6, 1, INK, 220); seg(bx0, 46, bx0, dy + 6, 0.7, LINE, 130); seg(bx1, 20, bx1, dy + 6, 0.7, LINE, 130);
    double[] lp = at((bx0 + bx1) / 2, dy + 8); ui.text(lp[0], lp[1], 11, "LENGTH OVERALL", INK, true);
    seg(640, -640, 640, 0, 1, INK, 200); seg(634, -640, 646, -640, 1, INK, 200); seg(634, 0, 646, 0, 1, INK, 200); double[] hp = at(654, -330); ui.text(hp[0], hp[1], 11, "AIR DRAFT", INK, false);
  }
  /** a compass rose with tick marks */
  public static void compass(Ui ui, double x, double y, double r) {
    ui.ring(x, y, r, 1.2, INK, 220); ui.ring(x, y, r * 0.82, 0.8, LINE, 170); ui.ring(x, y, r * 0.28, 0.8, LINE, 170);
    for (int i = 0; i < 72; i++) { double a = i * Math.PI / 36, l = i % 18 == 0 ? 0.22 : i % 6 == 0 ? 0.14 : 0.07; ui.line(x + Math.cos(a) * r, y + Math.sin(a) * r, x + Math.cos(a) * r * (1 - l), y + Math.sin(a) * r * (1 - l), 0.8, LINE, 190); }
    for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 - Math.PI / 2, len = i % 2 == 0 ? 0.98 : 0.6, w = i % 2 == 0 ? 0.11 : 0.07; double ca = Math.cos(a), sa = Math.sin(a);
      double[][] pt = { { x + ca * r * len, y + sa * r * len }, { x - sa * r * w * 1.6, y + ca * r * w * 1.6 }, { x, y }, { x + sa * r * w * 1.6, y - ca * r * w * 1.6 } };
      ui.rects.fill(pt, BRASS[0], BRASS[1], BRASS[2], i % 2 == 0 ? 230 : 120); ui.line(pt[0][0], pt[0][1], pt[1][0], pt[1][1], 0.8, INK, 200); ui.line(pt[0][0], pt[0][1], pt[3][0], pt[3][1], 0.8, INK, 200); }
    ui.text(x, y - r - 17, 13, "N", INK, true);
  }
  /** a round stamp: two rings, a ring of dots, a star in the middle */
  public static void seal(Ui ui, double x, double y, double r, String l1, String l2) {
    ui.ring(x, y, r, 2, BRASS, 230); ui.ring(x, y, r * 0.88, 0.9, BRASS, 190); ui.ring(x, y, r * 0.52, 0.9, BRASS, 190);
    for (int i = 0; i < 28; i++) { double a = i * Math.PI / 14; ui.circle(x + Math.cos(a) * r * 0.7, y + Math.sin(a) * r * 0.7, 1.4, BRASS, 200); }
    double[][] st = new double[10][]; for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5 - Math.PI / 2, rr = i % 2 == 0 ? r * 0.44 : r * 0.18; st[i] = new double[] { x + Math.cos(a) * rr, y + Math.sin(a) * rr }; } ui.rects.fill(st, BRASS[0], BRASS[1], BRASS[2], 235);
    if (!l1.isEmpty()) ui.text(x, y - r * 0.86 + 3, 8.5, l1, BRASS, true); if (!l2.isEmpty()) ui.text(x, y + r * 0.62, 8.5, l2, BRASS, true);
  }
  /** soft darkening at the edges so the sheet feels like a surface */
  public static void vignette(Ui ui) {
    double[] k = { 0, 0, 0 };
    for (int i = 0; i < 26; i++) { double a = 80 * Math.pow(1 - i / 26.0, 2), s = 4; ui.rect(0, i * s, 1280, s, k, a); ui.rect(0, 720 - (i + 1) * s, 1280, s, k, a); ui.rect(i * s * 1.6, 0, s * 1.6, 720, k, a * 0.8); ui.rect(1280 - (i + 1) * s * 1.6, 0, s * 1.6, 720, k, a * 0.8); }
  }
}
