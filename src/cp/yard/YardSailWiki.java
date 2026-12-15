package cp.yard;

import cp.app.Ui;
import java.util.ArrayList;
import java.util.List;

/** The sail wiki: every sail preset drawn on its mast, what it is in real life, and how to make and work it in the shipyard. Same hall as the gun wiki. */
public final class YardSailWiki {
  final Yard y; public int shown = 0; int first = 0; double scroll;
  static final double[] BG = { 14, 40, 78 }, OAK = { 34, 82, 138 }, DIM = { 130, 170, 215 }, INK = { 214, 236, 255 }, LINE = { 120, 180, 240 }, HEADC = { 255, 255, 255 };
  public YardSailWiki(Yard y) { this.y = y; }

  /** key into YardRig.PRE (null: the general page), the heading, the real-life paragraph, the shape facts, the shipyard how-to */
  public static final String[][] E = {
    { null, "HOW SAILS WORK HERE",
      "Every sail in the game is the same thing: a custom sail. A sail is a few corners, a bulge on each edge, some spars and some iron rings. The presets in this wiki are only starting shapes of that. Nothing about a preset is special: once placed, it can be moved, cut, flipped and tied like any other sail.\n"
      + "WHAT A PRESET GETS FOR FREE: the wind fills it and makes it belly; the loose edges flutter; a shot makes a hole that grows with the wind; a torn corner droops; a broken yard folds the sail; a sail shot away is gone; it takes the tint, whiteness and weave you give it; it furls into a bundle; ropes tie to its corners and rings.\n"
      + "SHAPE: corners are clockwise from the top left. A bulge above zero is an outward belly, below zero is hollow (the roach). A sail with no bulge cannot belly, so the shipyard always keeps a hair of bulge.\n"
      + "SIZE: the mast's height sets the sail's size. Make the mast taller or the sail wider with the mast tool, with limits.",
      "Shapes are drawn on the mast they stand on. The thin line is the mast, the brown lines are spars, the dots are rings.",
      "1. Pick a mast with the mast tool, then click the sail you want to change (it shows a yellow mark).\n2. In SAIL TYPE press the preset. It fits itself to the rig: the mast ends up where it belongs on that sail.\n3. Fine tune with the shape editor: MOVE drags a corner, ADD splits an edge, DELETE removes a corner, SPARS draws a yard or a boom, RING places an iron ring.\n4. FLIP turns the sail fore / aft. STRAIGHTEN EDGES flattens the bulges.\n5. Tie ropes to the corners and rings: a rope end near a corner follows it.\n6. Set tint, whiteness and weave under the sail type." },
    { "trap", "SQUARE SAIL (WITH ROACH)",
      "The workhorse of every ship from the Vikings to the clippers. It hangs from a yard across the mast and is set square to the keel. Good to run with the wind behind, poor at pointing up into it. The foot is cut with a hollow arch (the roach) so it clears the stay below.",
      "A trapezoid wider than it is tall: narrower at the head than at the foot. The yard runs past the head corners (the yardarms). The foot is arched up. The mast stands in the middle.",
      "Pick SAIL TYPE: Square sail (roach). Needs no spars of your own: the yard is already there. To make a topsail, copy a smaller one above it on the same mast. Widen the foot for a bigger sail but keep the head narrower, or it stops looking like a square sail." },
    { "gaff", "FOUR-SIDED GAFF",
      "The fore-and-aft sail of schooners, brigs' spankers and cutters. The head is held up by a gaff (a spar behind the mast, rising about 40 degrees) and the foot by a boom. It points well into the wind and is easy to handle with a small crew.",
      "Straight front edge along the mast. The gaff starts at the mast and rises aft; the boom runs past the clew. The leech (back edge) is roached.",
      "Pick SAIL TYPE: Four-sided gaff on a gaff mast. Both spars are made for you. To lengthen it move the clew corner aft and pull the boom's end with SPARS. For a ringtail, see its entry." },
    { "tri", "TRIANGLE (BERMUDAN)",
      "A tall triangle with its front edge up the mast and a boom at the foot. It is the sail of the late age of sail and of modern yachts: very efficient into the wind but it needs a tall mast. A similar leg-of-mutton sail was used in the Caribbean.",
      "Three corners: the head at the top of the mast, the tack at the foot of the mast, the clew aft. A boom runs past the clew. The leech bulges outward.",
      "Pick SAIL TYPE: Triangle (Bermudan). It is best on a tall thin mast: raise the mast with the mast tool, never widen it. Delete the boom with SPARS if you want a loose foot." },
    { "stay", "STAYSAIL TRIANGLE",
      "A triangle hung on a stay (a rope) between masts or from the mast to the bowsprit. No boom, no spar: the foot is loose. Staysails and jibs are the handiest sails there are: a few men set them, and they help the ship turn.",
      "Three corners; the front edge slopes down forward along the stay. The foot rises toward the mast and is free. A tiny hollow on the front edge keeps it taut.",
      "Pick SAIL TYPE: Staysail triangle. Tie a rope from its head corner to the mast top and one from its tack corner to the bow: the corners follow the ropes. A loose foot flutters most in a shot, so it shows damage clearly." },
    { "strip", "RINGTAIL STRIP",
      "A narrow strip set on extension spars beside the edge of a spanker. It catches the last of the breeze on a following wind. Only used in fine weather by the biggest ships.",
      "A tall narrow quadrilateral, wider at the head. Its head and foot sit on extensions of the gaff and the boom.",
      "Pick SAIL TYPE: Ringtail strip. It stands on its own for now. Put it behind a gaff mast's own sail so its head and foot meet the gaff and boom ends." },
    { "lateen", "LATEEN TRIANGLE",
      "The sail of the Mediterranean and the Arabs: a triangle on a long yard hung at an angle on a short mast. Handy and quick in tight water, good into the wind for its age but it must be swung round the mast to change tack.",
      "A triangle on a long slanted yard: the yard crosses the mast about a third from its low (fore) end. The foot is loose and sags up between the tack forward and the clew aft. The leech slants inward under the peak.",
      "Pick SAIL TYPE: Lateen triangle on a lateen mast. The yard rises to the peak. Drag the peak with MOVE to change the slope. A short mast with a long yard looks right." },
    { "lug", "LUG SAIL",
      "A four-sided sail on a yard that crosses the mast off centre: part of the cloth is forward of the mast. It is cheap, simple and strong; used on fishing boats and small trading craft. Handy at going to windward.",
      "A quadrilateral with a steep yard (about 35 degrees) and the mast about a fifth of the way back. The luff hangs free ahead of the mast. The foot is hollow. No boom.",
      "Pick SAIL TYPE: Lug sail. Because the luff hangs free it moves in the wind: tie it down with a rope from the tack corner to the deck." },
    { "rect", "RECTANGLE",
      "A plain flat panel. It has no real-world twin: a basic cloth to start your own shape from. Useful as a clean starting point for odd sails.",
      "Four corners, four straight edges with only a tiny bulge, no spars.",
      "Pick SAIL TYPE: Rectangle, then MOVE the corners, ADD points along edges and SPARS to add yards or battens." },
    { "junk", "JUNK (CHINESE, BATTENED)",
      "The sail of the Chinese junk: stiff battens of bamboo run across the whole sail. The battens hold its shape in a gale, let you reef it by dropping a section, and keep a hole from tearing wide. It sails extremely well across the wind.",
      "A lug-style trapezoid, the head yard angled up toward the stern, the leech curved out like a fan, the battens fanning out. The mast stands about 15 percent back from the front edge.",
      "Pick SAIL TYPE: Junk. The battens are spars: delete or add them with SPARS to make a lighter or a stiffer sail. Because the battens hold the shape, a shot makes a clean hole instead of a tear." },
  };

  public void enter() { if (shown < 0 || shown >= E.length) shown = 0; }
  public void update(double dt) {
    YIn in = y.in; in.textFocus = false;
    if (in.key((char) 27)) y.sailWikiOn = false;
  }
  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, boolean on, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, on, hot, hot && in.down); ui.text(x + w / 2, y0 + (h - size) / 2 - 1, size, label, Ui.CREAM, true); return hot && in.pressed;
  }
  static final double IX = 20, IY = 70, IW = 560, IH = 536, FX = 600, FY = 70, FW = 660, FH = 536;   // the text sheet on the left, the drawing sheet on the right

  // ---- the blueprint sheet
  static void box(Ui ui, double x, double y0, double w, double h, double a) {
    ui.rect(x, y0, w, h, new double[] { 10, 30, 62 }, a); double[] c = LINE;
    ui.rect(x, y0, w, 1.5, c, 220); ui.rect(x, y0 + h - 1.5, w, 1.5, c, 220); ui.rect(x, y0, 1.5, h, c, 220); ui.rect(x + w - 1.5, y0, 1.5, h, c, 220);
    ui.rect(x + 5, y0 + 5, w - 10, 0.8, c, 110); ui.rect(x + 5, y0 + h - 5.8, w - 10, 0.8, c, 110); ui.rect(x + 5, y0 + 5, 0.8, h - 10, c, 110); ui.rect(x + w - 5.8, y0 + 5, 0.8, h - 10, c, 110);
  }
  static void grid(Ui ui, double x, double y0, double w, double h) {
    for (double gx = 12; gx < w - 6; gx += 12) ui.rect(x + gx, y0 + 6, ((int) (gx / 12) % 5 == 0) ? 0.9 : 0.5, h - 12, LINE, ((int) (gx / 12) % 5 == 0) ? 62 : 28);
    for (double gy = 12; gy < h - 6; gy += 12) ui.rect(x + 6, y0 + gy, w - 12, ((int) (gy / 12) % 5 == 0) ? 0.9 : 0.5, LINE, ((int) (gy / 12) % 5 == 0) ? 62 : 28);
  }
  public void draw(Ui ui) {
    ui.rect(0, 0, 1280, 720, BG, 255);
    for (double gx = 0; gx < 1280; gx += 40) ui.rect(gx, 0, 0.6, 720, LINE, 22); for (double gy = 0; gy < 720; gy += 40) ui.rect(0, gy, 1280, 0.6, LINE, 22);
    ui.heading(640, 22, 26, "SAIL WIKI  -  PLANS", HEADC, true);
    if (btn(ui, 1112, 10, 160, 30, "BACK TO SHIPYARD", Yui.GREEN, false, 11.5)) { y.sailWikiOn = false; return; }
    String[] e = E[shown]; page(ui, e); sheet(ui, e[0]); list(ui);
  }
  void list(Ui ui) {
    YIn in = y.in; int n = E.length, vis = 7; double gap = 6, x0 = 76, w = (1280 - 2 * x0 - (vis - 1) * gap) / vis, h = 32, yy = 628;
    if (Ui.in(in.mx, in.my, 0, yy - 10, 1280, h + 20) && in.wheel != 0) { first += (int) Math.signum(in.wheel); in.wheel = 0; }
    first = Math.max(0, Math.min(n - vis, first));
    if (btn(ui, 30, yy, 38, h, "<", OAK, false, 16) && first > 0) first--; if (btn(ui, 1212, yy, 38, h, ">", OAK, false, 16) && first < n - vis) first++;
    for (int k = 0; k < vis; k++) {
      int i = first + k; double x = x0 + k * (w + gap); boolean hot = Ui.in(in.mx, in.my, x, yy, w, h);
      ui.plate(x, yy, w, h, OAK, i == shown, hot, hot && in.down); if (hot && in.pressed) { shown = i; scroll = 0; }
      String nm = i == 0 ? "How it works" : YardRig.custName(E[i][0]); double sz = Ui.fitSize(nm, 12, w - 14); ui.text(x + w / 2, yy + (h - sz) / 2 - 1, sz, nm, Ui.CREAM, true);
    }
    ui.text(640, yy + h + 4, 10, (first + 1) + "-" + (first + vis) + " of " + n + "   (arrows or the mouse wheel show the rest)", DIM, true);
  }

  // ---- the measurements of a preset, in mast heights (H): the cloth's own coordinates, u across (2 units = wt*H), w down (1 unit = H)
  static final class Geom {
    double[][] c; double[][] poly; double[] chord, k; double[][][] sp; double minX, maxX, minY, maxY, area, mastX;
  }
  static Geom geom(String kind) {
    YardRig.Pre p = YardRig.PRE.get(kind); Geom g = new Geom(); int n = p.v.length; double hw = p.wt / 2;
    g.c = new double[n][]; for (int i = 0; i < n; i++) g.c[i] = new double[] { (p.v[i][0] - p.mu) * hw, p.v[i][1] };
    g.k = new double[n]; g.chord = new double[n]; ArrayList<double[]> pts = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      double[] a = g.c[i], b = g.c[(i + 1) % n]; double dx = b[0] - a[0], dy = b[1] - a[1], len = Math.sqrt(dx * dx + dy * dy), nx = dy / (len + 1e-9), ny = -dx / (len + 1e-9), kk = p.k[i] == 0 ? 0.004 : p.k[i];
      g.k[i] = p.k[i]; g.chord[i] = len;
      for (int s = 0; s < 12; s++) { double t = s / 12.0, off = 4 * t * (1 - t) * kk * len; pts.add(new double[] { a[0] + dx * t + nx * off, a[1] + dy * t + ny * off }); }
    }
    g.poly = pts.toArray(new double[0][]); g.minX = 1e9; g.maxX = -1e9; g.minY = 1e9; g.maxY = -1e9;
    for (double[] q : g.poly) { g.minX = Math.min(g.minX, q[0]); g.maxX = Math.max(g.maxX, q[0]); g.minY = Math.min(g.minY, q[1]); g.maxY = Math.max(g.maxY, q[1]); }
    double a2 = 0; for (int i = 0; i < g.poly.length; i++) { double[] a = g.poly[i], b = g.poly[(i + 1) % g.poly.length]; a2 += a[0] * b[1] - b[0] * a[1]; } g.area = Math.abs(a2) / 2;
    g.sp = p.sp == null ? new double[0][][] : new double[p.sp.length][][];
    if (p.sp != null) for (int i = 0; i < p.sp.length; i++) g.sp[i] = new double[][] { { (p.sp[i][0][0] - p.mu) * hw, p.sp[i][0][1] }, { (p.sp[i][1][0] - p.mu) * hw, p.sp[i][1][1] } };
    g.mastX = 0; return g;
  }
  static double cornerMin(Geom g) { double m = 1e9; for (double[] c : g.c) m = Math.min(m, c[0]); return m; }
  static int texOf(String kind) { switch (kind) { case "tri": case "stay": case "lateen": return 2; case "gaff": case "lug": case "strip": return 1; default: return 0; } }
  static String f2(double d) { return String.format(java.util.Locale.ROOT, "%.2f", d); }

  /** the technical table of a preset as {label, value} rows */
  static List<String[]> table(String kind) {
    ArrayList<String[]> r = new ArrayList<>(); Geom g = geom(kind); YardRig.Pre p = YardRig.PRE.get(kind); double w = g.maxX - g.minX, h = g.maxY - g.minY;
    r.add(new String[] { "CORNERS", "" + g.c.length }); r.add(new String[] { "CLOTH WIDTH", f2(w) + " H     (" + f2(w * 100) + " on a 100-high mast)" }); r.add(new String[] { "CLOTH HEIGHT", f2(h) + " H" });
    r.add(new String[] { "ASPECT  W : H", f2(w / h) + " : 1" }); r.add(new String[] { "CLOTH AREA", f2(g.area) + " H2   (" + Math.round(100 * g.area / (w * h)) + "% of its box)" });
    r.add(new String[] { "MAST STANDS", Math.round((0 - cornerMin(g)) / w * 100) + "% of the width from the front edge" });
    for (int i = 0; i < g.c.length; i++) r.add(new String[] { "EDGE " + (i + 1) + "-" + ((i + 1) % g.c.length + 1), f2(g.chord[i]) + " H     bulge " + (g.k[i] == 0 ? "straight" : (g.k[i] > 0 ? "+" : "") + f2(g.k[i])) });
    for (int i = 0; i < g.sp.length; i++) { double[] a = g.sp[i][0], b = g.sp[i][1]; r.add(new String[] { "SPAR " + (i + 1), f2(Math.hypot(b[0] - a[0], b[1] - a[1])) + " H     " + Math.round(((Math.toDegrees(Math.atan2(-(b[1] - a[1]), -(b[0] - a[0]))) % 180) + 180) % 180) % 180 + " deg" }); }
    r.add(new String[] { "CLOTH TEXTURE", "type " + (texOf(kind) + 1) + " of 3 (the one the game gives this shape)" });
    return r;
  }

  void page(Ui ui, String[] e) {
    YIn in = y.in; box(ui, IX, IY, IW, IH, 215);
    ui.heading(IX + IW / 2, IY + 14, 22, e[1], HEADC, true);
    ui.text(IX + IW / 2, IY + 44, 11, e[0] == null ? "SAILS  -  GENERAL NOTES" : "SAIL PRESET  -  a custom sail", DIM, true);
    ui.rect(IX + 16, IY + 64, IW - 32, 1, LINE, 140);
    double x0 = IX + 20, top = IY + 72, bot = IY + IH - 10, tw = IW - 40, size = 12;
    List<Object[]> ls = new ArrayList<>(); // {text, colour, gap-before, value or null}
    String[] heads = e[0] == null ? new String[] { "WHAT IT IS", "THE SHAPE", "HOW TO USE IT" } : new String[] { "THE REAL SAIL", "THE SHAPE", "IN THE SHIPYARD" };
    String[] body = { e[2], e[3], e[4] };
    for (int s = 0; s < 3; s++) { ls.add(new Object[] { heads[s], LINE, 10, null }); for (String l : Yui.wrap(body[s], tw, size)) ls.add(new Object[] { l, INK, 0, null }); if (s == 1 && e[0] != null) { ls.add(new Object[] { "MEASUREMENTS  (H = the mast's height)", LINE, 10, null }); for (String[] row : table(e[0])) ls.add(new Object[] { row[0], DIM, 0, row[1] }); } }
    double total = 0; for (Object[] o : ls) total += 16 + (int) o[2]; double maxS = Math.max(0, total - (bot - top));
    if (Ui.in(in.mx, in.my, IX, IY, IW, IH) && in.wheel != 0) { scroll -= Math.signum(in.wheel) * 36; in.wheel = 0; } scroll = Math.max(0, Math.min(maxS, scroll));
    double cy = top - scroll;
    for (Object[] o : ls) {
      cy += (int) o[2];
      if (cy >= top - 2 && cy + 14 <= bot) { boolean hd = o[1] == LINE; ui.text(x0, cy, hd ? 11 : o[3] != null ? 11.5 : size, (String) o[0], (double[]) o[1], false); if (o[3] != null) ui.text(x0 + 140, cy, 11.5, (String) o[3], INK, false); }
      cy += 16;
    }
    if (maxS > 0) ui.text(IX + IW - 16, IY + IH - 16, 10, "wheel scrolls", DIM, false);
  }

  // ---- the drawing sheet
  void arrow(Ui ui, double x0, double y0, double x1, double y1) {   // a dimension line with end ticks
    ui.line(x0, y0, x1, y1, 1, INK, 230); double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy); if (l < 1) return; dx /= l; dy /= l;
    for (int s = 0; s < 2; s++) { double px = s == 0 ? x0 : x1, py = s == 0 ? y0 : y1, d = s == 0 ? 1 : -1; ui.line(px, py, px + d * dx * 9 - dy * 3.5, py + d * dy * 9 + dx * 3.5, 1, INK, 230); ui.line(px, py, px + d * dx * 9 + dy * 3.5, py + d * dy * 9 - dx * 3.5, 1, INK, 230); }
  }
  void dimH(Ui ui, double xa, double xb, double yd, double yEdge, String label) {
    ui.line(xa, yEdge, xa, yd + 5, 0.8, LINE, 150); ui.line(xb, yEdge, xb, yd + 5, 0.8, LINE, 150); arrow(ui, xa, yd, xb, yd); ui.text((xa + xb) / 2, yd + 4, 11, label, INK, true);
  }
  void dimV(Ui ui, double xd, double ya, double yb, double xEdge, String label) {
    ui.line(xEdge, ya, xd - 5, ya, 0.8, LINE, 150); ui.line(xEdge, yb, xd - 5, yb, 0.8, LINE, 150); arrow(ui, xd, ya, xd, yb); ui.text(xd - 6, (ya + yb) / 2 - 6, 11, label, INK, true);
  }
  void sheet(Ui ui, String kind) {
    box(ui, FX, FY, FW, FH, 200); grid(ui, FX, FY, FW, FH);
    // the title block
    double bx = FX + FW - 276, by = FY + FH - 62; ui.rect(bx, by, 270, 56, new double[] { 10, 30, 62 }, 235); ui.rect(bx, by, 270, 1, LINE, 220); ui.rect(bx, by, 1, 56, LINE, 220); ui.rect(bx, by + 18, 270, 1, LINE, 140); ui.rect(bx, by + 36, 270, 1, LINE, 140);
    ui.text(bx + 8, by + 3, 10, kind == null ? "PLATE 1 / " + E.length + "  -  ANATOMY OF A SAIL" : "PLATE " + (shown + 1) + "/" + E.length + " - " + Ui.clip(YardRig.custName(kind).toUpperCase(), 10, 190), HEADC, false);
    ui.text(bx + 8, by + 21, 10, "UNITS: H = the mast's height", INK, false); ui.text(bx + 8, by + 39, 10, "CLOTH: the in-game cloth picture", INK, false);
    if (kind == null) { anatomy(ui); return; }
    Geom g = geom(kind); double minX = g.minX, maxX = g.maxX, minY = g.minY, maxY = g.maxY;
    for (double[][] s : g.sp) for (double[] q : s) { minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]); minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]); }
    minX = Math.min(minX, -0.02); maxX = Math.max(maxX, 0.02); minY = Math.min(minY, -0.06); maxY = Math.max(maxY, 1.06);
    double z = Math.min((FW - 190) / (maxX - minX), (FH - 170) / (maxY - minY)), ox = FX + 100 + ((FW - 190) - (maxX - minX) * z) / 2 - minX * z, oy = FY + 44 + ((FH - 170) - (maxY - minY) * z) / 2 - minY * z;
    drawSail(ui, kind, g, ox, oy, z);
    double[] bo = g.poly.length > 0 ? new double[] { 0 } : null; double left = ox + g.minX * z, right = ox + g.maxX * z, topY = oy + g.minY * z, botY = oy + g.maxY * z;
    dimH(ui, left, right, botY + 48, botY + 6, "W = " + f2(g.maxX - g.minX) + " H");
    dimH(ui, left, ox, botY + 26, botY + 6, "a = " + f2(-g.minX) + " H");
    dimV(ui, left - 34 - 12, topY, botY, left - 4, "h = " + f2(g.maxY - g.minY) + " H");
    double mT = oy - 0.06 * z; ui.text(ox + 8, mT - 4, 10, "MAST", LINE, false);
    for (int i = 0; i < g.c.length; i++) {                                 // corner numbers, and each edge's chord length
      double[] a = g.c[i], b = g.c[(i + 1) % g.c.length]; double ax = ox + a[0] * z, ay = oy + a[1] * z, bxx = ox + b[0] * z, byy = oy + b[1] * z, dx = bxx - ax, dy = byy - ay, l = Math.hypot(dx, dy);
      double nx = dy / l, ny = -dx / l; double cxm = (ax + bxx) / 2 + nx * 26, cym = (ay + byy) / 2 + ny * 26;
      if (cxm > left - 20 || true) ui.text(cxm, cym - 5, 10, f2(g.chord[i]) + " H", LINE, true);
      double ccx = ax - (nx + (dx / l) * -1) * 0, ccy = ay; ui.circle(ax, ay, 9, new double[] { 14, 40, 78 }, 235); ui.ring(ax, ay, 9, 1, INK, 255); ui.text(ax, ay - 5.5, 10, "" + (i + 1), HEADC, true);
    }
  }
  /** the sail as it looks in the game: the cloth picture, a yard and boom in timber, the mast, an iron band on every spar end */
  void drawSail(Ui ui, String kind, Geom g, double ox, double oy, double z) {
    final double Z = z / 100.0;   // the game's cloth works in world units: here 100 units = one mast height
    cp.draw.Gfx.Tf tf = (x, yy) -> new double[] { ox + x * Z, oy + yy * Z };
    double[][] w = new double[g.poly.length][]; for (int i = 0; i < w.length; i++) w[i] = new double[] { g.poly[i][0] * 100, g.poly[i][1] * 100 };
    boolean ok = cp.draw.GfxCloth.cloth(ui.rects, w, texOf(kind), 1, tf, 255, 0, 0);
    if (!ok) ui.rects.fill(tfPoly(g.poly, ox, oy, z), 238, 230, 208, 255);
    // folds: a soft shade down the belly so the cloth is not flat
    double[] pole = { 104, 72, 42 }, yard = { 84, 58, 34 };
    ui.line(ox, oy - 0.06 * z, ox, oy + 1.06 * z, Math.max(4, 0.03 * z), pole, 255); ui.line(ox - 0.012 * z, oy - 0.06 * z, ox - 0.012 * z, oy + 1.06 * z, 1, new double[] { 150, 112, 70 }, 200);
    for (double[][] s : g.sp) { ui.line(ox + s[0][0] * z, oy + s[0][1] * z, ox + s[1][0] * z, oy + s[1][1] * z, Math.max(3.5, 0.022 * z), yard, 255); ui.line(ox + s[0][0] * z, oy + s[0][1] * z - 1.4, ox + s[1][0] * z, oy + s[1][1] * z - 1.4, 1, new double[] { 140, 104, 66 }, 180);
      for (int e = 0; e < 2; e++) ui.circle(ox + s[e][0] * z, oy + s[e][1] * z, 2.6, new double[] { 70, 70, 76 }, 255); }
  }
  static double[][] tfPoly(double[][] p, double ox, double oy, double z) { double[][] r = new double[p.length][]; for (int i = 0; i < r.length; i++) r[i] = new double[] { ox + p[i][0] * z, oy + p[i][1] * z }; return r; }

  /** page 1: one square sail with every part named */
  void anatomy(Ui ui) {
    String kind = "trap"; Geom g = geom(kind); double z = 300, ox = FX + 270, oy = FY + 80;
    for (int i = 0; i < g.poly.length; i++) {} drawSail(ui, kind, g, ox, oy, z);
    double l = ox + g.minX * z, r = ox + g.maxX * z, t = oy, b = oy + z;
    String[][] cal = { { "HEAD YARD  (the spar the sail hangs from)", "" + (ox + 0.62 * z) + "," + (t - 0) }, };
    call(ui, ox + 0.40 * z, t, FX + FW - 215, t - 20, "HEAD YARD (carries the sail)");
    call(ui, ox, oy + 0.45 * z, FX + FW - 215, oy + 0.45 * z - 10, "MAST (the sail's centre line)");
    call(ui, r, oy + 0.5 * z, FX + FW - 215, oy + 0.5 * z + 22, "LEECH / SIDE EDGE");
    call(ui, ox - 0.25 * z, b, FX + FW - 215, b - 18, "FOOT (roach: arched up)");
    call(ui, l, t, FX + 20, t - 20, "HEAD CORNER (1)");
    call(ui, l, b, FX + 20, b + 22, "CLEW / TACK CORNER (4)");
    call(ui, ox + 0.2 * z, oy + 0.3 * z, FX + FW - 215, oy + 0.28 * z, "CLOTH (billows in the wind)");
    dimH(ui, l, r, b + 52, b + 4, "W = " + f2(g.maxX - g.minX) + " H"); dimV(ui, l - 40, t, b, l - 4, "H = 1.00");
  }
  void call(Ui ui, double px, double py, double tx, double ty, String s) {
    ui.line(px, py, tx, ty, 1, INK, 200); ui.circle(px, py, 3, HEADC, 255); boolean left = tx < px; ui.text(left ? tx : tx - 4, ty - 6, 10.5, s, INK, false);
  }
  /** the drafting-table background both wikis share: the blue sheet with its fine and bold grid */
  static void sheetBg(Ui ui) {
    ui.rect(0, 0, 1280, 720, BG, 255);
    for (double gx = 0; gx < 1280; gx += 40) ui.rect(gx, 0, 0.6, 720, LINE, 22); for (double gy = 0; gy < 720; gy += 40) ui.rect(0, gy, 1280, 0.6, LINE, 22);
  }
}
