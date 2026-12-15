package cp.yard;

import cp.app.Ui;
import java.util.ArrayList;
import java.util.List;

/** The sail wiki: every sail preset drawn on its mast, what it is in real life, and how to make and work it in the shipyard. Same hall as the gun wiki. */
public final class YardSailWiki {
  final Yard y; public int shown = 0; int first = 0; double scroll;
  static final double[] BG = { 20, 14, 8 }, OAK = Yui.BTN, DIM = { 190, 165, 120 };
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
  static final double FX = YardWiki.FX, FY = YardWiki.FY, FW = YardWiki.FW, FH = YardWiki.FH, IX = YardWiki.IX, IY = YardWiki.IY, IW = YardWiki.IW, IH = YardWiki.IH;

  public void draw(Ui ui) {
    ui.rect(0, 0, 1280, 720, BG, 255); ui.image("wiki_bg", 0, 0, 1280, 720, 255);
    ui.heading(640, 44, 32, "SAIL WIKI", Yui.TITLE, true);
    if (btn(ui, 1112, 10, 160, 30, "BACK TO SHIPYARD", Yui.GREEN, false, 11.5)) { y.sailWikiOn = false; return; }
    String[] e = E[shown]; page(ui, e); picture(ui, e[0]); list(ui);
  }
  void list(Ui ui) {
    YIn in = y.in; int n = E.length, vis = 7; double gap = 6, x0 = 76, w = (1280 - 2 * x0 - (vis - 1) * gap) / vis, h = 32, yy = 630;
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
  void page(Ui ui, String[] e) {
    YIn in = y.in; ui.rect(IX, IY, IW, IH, new double[] { 12, 7, 3 }, 214); ui.rect(IX, IY, IW, 1, Ui.BRASS, 200); ui.rect(IX, IY + IH - 1, IW, 1, Ui.BRASS, 200); ui.rect(IX, IY, 1, IH, Ui.BRASS, 200); ui.rect(IX + IW - 1, IY, 1, IH, Ui.BRASS, 200);
    ui.heading(IX + IW / 2, IY + 10, 22, e[1], Yui.TITLE, true);
    ui.text(IX + IW / 2, IY + 40, 11, e[0] == null ? "SAILS" : "SAIL PRESET   -   a custom sail", Yui.HEAD, true);
    ui.rect(IX + 16, IY + 60, IW - 32, 1, Ui.BRASS, 120);
    double x0 = IX + 18, top = IY + 68, bot = IY + IH - 6, tw = IW - 36, size = 12;
    List<Object[]> ls = new ArrayList<>(); // {text, colour, gap-before}
    String[] heads = e[0] == null ? new String[] { "WHAT IT IS", "THE SHAPE", "HOW TO USE IT" } : new String[] { "THE REAL SAIL", "THE SHAPE", "IN THE SHIPYARD" };
    String[] body = e[0] == null ? new String[] { e[2], e[3], e[4] } : new String[] { e[2], e[3], e[4] };
    for (int s = 0; s < 3; s++) { ls.add(new Object[] { heads[s], Yui.HEAD, 10 }); for (String l : Yui.wrap(body[s], tw, size)) ls.add(new Object[] { l, Ui.CREAM, 0 }); }
    double total = 0; for (Object[] o : ls) total += 16 + (int) o[2]; double maxS = Math.max(0, total - (bot - top));
    if (Ui.in(in.mx, in.my, IX, IY, IW, IH) && in.wheel != 0) { scroll -= Math.signum(in.wheel) * 36; in.wheel = 0; } scroll = Math.max(0, Math.min(maxS, scroll));
    double cy = top - scroll;
    for (Object[] o : ls) { cy += (int) o[2]; if (cy >= top - 2 && cy + 14 <= bot) ui.text(x0, cy, o[1] == Yui.HEAD ? 11 : size, (String) o[0], (double[]) o[1], false); cy += 16; }
    if (maxS > 0) ui.text(IX + IW - 14, IY + IH - 16, 10, "wheel scrolls", DIM, false);
  }
  static final double[] CLOTH = { 238, 228, 196 }, SPAR = { 120, 78, 40 }, MAST = { 96, 62, 32 };
  /** the preset drawn on its mast: corners clockwise, each edge a curve with its bulge, the spars, the mast */
  void picture(Ui ui, String kind) {
    double H = FH - 40, gy = FY + FH, cx = FX + FW / 2, top = FY + 10; double pre = 0;
    if (kind == null) { String[] ks = { "trap", "lateen", "gaff" }; for (int i = 0; i < 3; i++) draw(ui, ks[i], FX + FW * (0.17 + 0.33 * i), top + 90, FH - 160); return; }
    draw(ui, kind, cx, top, H);
  }
  void draw(Ui ui, String kind, double mx, double top, double H) {
    YardRig.Pre p = YardRig.PRE.get(kind); if (p == null) return; double wpx = p.wt * H / 2;     // pixels for one u unit
    int n = p.v.length; ArrayList<double[]> pts = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      double[] a = p.v[i], b = p.v[(i + 1) % n]; double ax = mx + (a[0] - p.mu) * wpx, ay = top + a[1] * H, bx = mx + (b[0] - p.mu) * wpx, by = top + b[1] * H;
      double dx = bx - ax, dy = by - ay, len = Math.sqrt(dx * dx + dy * dy), nx = dy / (len + 1e-9), ny = -dx / (len + 1e-9), k = p.k[i] == 0 ? 0.004 : p.k[i];
      for (int s = 0; s < 10; s++) { double t = s / 10.0, off = 4 * t * (1 - t) * k * len; pts.add(new double[] { ax + dx * t + nx * off, ay + dy * t + ny * off }); }
    }
    double[][] poly = pts.toArray(new double[0][]); ui.rects.fill(poly, CLOTH[0], CLOTH[1], CLOTH[2], 245);
    for (int i = 0; i < poly.length; i++) { double[] a = poly[i], b = poly[(i + 1) % poly.length]; ui.line(a[0], a[1], b[0], b[1], 1.5, new double[] { 150, 130, 90 }, 255); }
    ui.line(mx, top - 6, mx, top + H + 10, 5, MAST, 255);
    if (p.sp != null) for (double[][] e : p.sp) ui.line(mx + (e[0][0] - p.mu) * wpx, top + e[0][1] * H, mx + (e[1][0] - p.mu) * wpx, top + e[1][1] * H, 4, SPAR, 255);
    for (int i = 0; i < n; i++) ui.circle(mx + (p.v[i][0] - p.mu) * wpx, top + p.v[i][1] * H, 4, Yui.HEAD, 255);
  }
}
