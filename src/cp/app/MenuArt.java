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
    this.ui = ui; this.cx = cx; this.cy = cy; this.sc = sc; double roll = Math.sin(t * 0.55) * 0.010; sin = Math.sin(roll); cos = Math.cos(roll);
    this.cy += Math.sin(t * 0.8) * 2.5;
    for (int i = -14; i <= 15; i++) seg(i * 40, 8, i * 40 - 22, 24, 0.8, LINE, 100); seg(-580, 3, 620, 3, 1.2, LINE, 190);
    // the hull: a rounded bottom, a sheer line that dips amidships, a raised stern and a beakhead
    double[][] hull = { { -440, -180 }, { -304, -180 }, { -304, -118 }, { -150, -108 }, { 80, -106 }, { 330, -118 }, { 410, -146 }, { 466, -148 }, { 474, -112 }, { 540, -80 }, { 470, -30 }, { 400, 10 }, { 300, 34 }, { 150, 46 }, { -50, 50 }, { -200, 44 }, { -320, 28 }, { -400, 0 }, { -440, -50 }, { -450, -110 } };
    fill(hull, new double[] { 30, 70, 120 }, 120); poly(hull, 1.8, INK, 255, true);
    double[][] wale = { { -448, -88 }, { -150, -76 }, { 80, -74 }, { 330, -86 }, { 474, -108 } }; poly(wale, 1, LINE, 170, false);
    double[][] wale2 = { { -420, -20 }, { -150, 6 }, { 80, 8 }, { 330, -2 }, { 440, -14 } }; poly(wale2, 1, LINE, 130, false);
    for (int i = 0; i < 13; i++) { double x = -240 + i * 42; double y = -66 + Math.abs(x - 40) * 0.01; double[][] gp = { { x, y - 8 }, { x + 18, y - 8 }, { x + 18, y + 8 }, { x, y + 8 } }; poly(gp, 1, INK, 200, true); }
    for (int i = 0; i < 4; i++) { double x = -428 + i * 28; double[][] w = { { x, -156 }, { x + 14, -156 }, { x + 14, -134 }, { x, -134 } }; poly(w, 0.9, INK, 170, true); }
    seg(-304, -118, -304, -66, 1, LINE, 150); seg(-446, -180, -446, -112, 1.6, INK, 230);
    // masts, with a top on each; the sails of the main are the widest, the fore a size smaller
    double[][] mast = { { -270, -420 }, { -40, -640 }, { 230, -540 } };
    for (double[] m : mast) { seg(m[0], -108, m[0], m[1], 3, INK, 255); double ty = m[1] * 0.42 - 40; double[][] top = { { m[0] - 15, ty }, { m[0] + 15, ty }, { m[0] + 11, ty + 8 }, { m[0] - 11, ty + 8 } }; fill(top, new double[] { 30, 70, 120 }, 200); poly(top, 1, INK, 230, true); double[] tp = at(m[0], m[1]); ui.circle(tp[0], tp[1], 2.5, BRASS, 255); }
    sail(-40, -566, -410, 96, 124, 32); sail(-40, -402, -226, 124, 144, 38); sail(-40, -218, -126, 144, 150, 20); sail(-40, -616, -572, 58, 76, 12);
    sail(230, -474, -350, 74, 92, 26); sail(230, -342, -204, 92, 104, 26); sail(230, -196, -126, 104, 108, 14); sail(230, -516, -478, 46, 60, 8);
    seg(-380, -158, -200, -316, 2.6, INK, 240); double[][] lat = { { -372, -164 }, { -204, -312 }, { -216, -160 } }; fill(lat, CLOTH, 24); poly(lat, 1.3, INK, 215, true);
    seg(470, -128, 664, -236, 2.6, INK, 255); double[][] jib = { { 230, -516 }, { 650, -232 }, { 300, -150 } }; fill(jib, CLOTH, 18); poly(jib, 1.1, LINE, 200, true);
    double[][] jib2 = { { 230, -300 }, { 560, -190 }, { 330, -140 } }; fill(jib2, CLOTH, 14); poly(jib2, 1, LINE, 170, true);
    // rigging: the stays, and three shrouds a side
    seg(-270, -420, -40, -634, 0.9, LINE, 190); seg(-40, -640, 230, -534, 0.9, LINE, 190); seg(230, -540, 560, -222, 0.9, LINE, 170); seg(-270, -420, -440, -180, 0.9, LINE, 170);
    for (double[] m : mast) for (int i = 0; i < 3; i++) { double yy = m[1] * 0.42 - 36 + 0; double u = 36 + i * 22; seg(m[0], yy, m[0] - u - 18, -108, 0.8, LINE, 150); seg(m[0], yy, m[0] + u + 18, -108, 0.8, LINE, 150); }
    for (double[] m : mast) { double[] p = at(m[0], m[1]); double w = Math.sin(t * 3 + m[0]) * 2.5; ui.line(p[0], p[1], p[0] - 38 * sc, p[1] + 3 * sc + w, 2, new double[] { 196, 60, 52 }, 255); }
    // the measures
    double bx0 = -450, bx1 = 540, dy = 100; seg(bx0, dy, bx1, dy, 1, INK, 220); seg(bx0, dy - 6, bx0, dy + 6, 1, INK, 220); seg(bx1, dy - 6, bx1, dy + 6, 1, INK, 220); seg(bx0, 50, bx0, dy + 6, 0.7, LINE, 130); seg(bx1, 0, bx1, dy + 6, 0.7, LINE, 130);
    double[] lp = at((bx0 + bx1) / 2, dy + 8); spaced(ui, lp[0], lp[1], 10.5, "LENGTH OVERALL", INK, 1, 2);
    seg(-520, -640, -520, 3, 1, INK, 200); seg(-526, -640, -514, -640, 1, INK, 200); seg(-526, 3, -514, 3, 1, INK, 200); double[] hp = at(-536, -330); spaced(ui, hp[0], hp[1], 10.5, "AIR DRAFT", INK, 2, 2);
  }
  /** the player's own ship, when its picture is in res/art/GUI_menu_ship.png (transparent, bow to the right): fitted into the box, on a sea line, with the plan's measures */
  public boolean custom(Ui ui, double x, double y, double w, double h) {
    cp.draw.Art.Tex T = cp.draw.Art.tex("gui:menu_ship"); if (T == null) return false;
    double k = Math.min(w / T.w, (h - 60) / T.h), iw = T.w * k, ih = T.h * k, ix = x + (w - iw) / 2, iy = y + (h - 60) - ih;
    for (double hx = x; hx < x + w; hx += 20) ui.line(hx, iy + ih - 6, hx - 12, iy + ih + 8, 0.8, LINE, 100); ui.rect(x, iy + ih - 6, w, 1.2, LINE, 190);
    ui.image("menu_ship", ix, iy, iw, ih, 255);
    double dy = iy + ih + 44; ui.line(ix, dy, ix + iw, dy, 1, INK, 220); ui.line(ix, dy - 6, ix, dy + 6, 1, INK, 220); ui.line(ix + iw, dy - 6, ix + iw, dy + 6, 1, INK, 220); spaced(ui, ix + iw / 2, dy + 8, 10.5, "LENGTH OVERALL", INK, 1, 2);
    return true;
  }
  /** letter-spaced text: align 0 left, 1 centre, 2 right */
  public static void spaced(Ui ui, double x, double y, double size, String s, double[] col, int align, double sp) {
    double w = 0; for (int i = 0; i < s.length(); i++) w += Ui.textWidth(s.substring(i, i + 1), size) + sp; w -= sp;
    double cx = align == 0 ? x : align == 1 ? x - w / 2 : x - w;
    for (int i = 0; i < s.length(); i++) { String c = s.substring(i, i + 1); ui.text(cx, y, size, c, col, false); cx += Ui.textWidth(c, size) + sp; }
  }
  /** the plate's title block, bottom right */
  public static void titleBlock(Ui ui, double x, double y, double w, double h) {
    ui.rect(x, y, w, h, Ui.P_FILL, 200); ui.rect(x, y, w, 1.5, LINE, 230); ui.rect(x, y + h - 1.5, w, 1.5, LINE, 230); ui.rect(x, y, 1.5, h, LINE, 230); ui.rect(x + w - 1.5, y, 1.5, h, LINE, 230);
    ui.rect(x, y + h * 0.5, w, 1, LINE, 130); ui.rect(x + w * 0.5, y + h * 0.5, 1, h * 0.5, LINE, 130);
    spaced(ui, x + 12, y + 9, 10, "CANNON POOL  -  GENERAL PLAN", INK, 0, 1.5); spaced(ui, x + 12, y + h * 0.5 + 8, 9.5, "SHEET 1 / 1", LINE, 0, 1.5); spaced(ui, x + w * 0.5 + 12, y + h * 0.5 + 8, 9.5, "SCALE 1 : 100", LINE, 0, 1.5);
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
