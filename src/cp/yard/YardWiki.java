package cp.yard;

import cp.*;
import cp.app.Ui;
import cp.draw.Art;
import java.util.*;

/** The gun wiki: it replaces the plain list of cannon types in the shipyard. Left: every gun, in groups. Right: its picture, its specs (never the cost: every port casts at its own price) and a button to use it.
 *  For now every gun is shown; later the historical ones will stay a question mark until the player finds their plans (project/GUN_WIKI.md). */
public final class YardWiki {
  final Yard y; public int shown = -1; double listScroll;
  static final double LX = 14, LW = 290, PX = 316, PW = 950;
  static final double[] BG = { 12, 7, 3 }, OAK = Yui.BTN, DIM = { 200, 186, 150 };
  /** facts the game's own numbers do not carry: real weights (with the carriage) and a line of history, by gun name */
  static final String[][] REAL = {
    { "Jaivana", "with its carriage", "The great gun of Jaigarh: a barrel about 6.15 m (20 ft 2 in) long on two huge wheels with a long trail, raised by a screw." },
    { "20-inch Rodman", "with its carriage", "A 20-inch smoothbore cast hollow, on an iron barbette carriage. Its barrel is raised by a bar over a ratchet, from -6 to +25 degrees." },
    { "Queen Elizabeth's Pocket Pistol", "(6 for the barrel, about 1.5 for the carriage: estimated)", "A 24 ft (7.3 m) bronze basilisk cast in 1544 by Jan Tolhuys of Utrecht, bore 4.75 in (121 mm). It threw a 10 to 12 lb ball with 15 to 18 lb of powder and was tested at 1,200 to 2,000 yards. Its original carriage is lost: this is a Tudor siege carriage of oak cheeks, an iron-strapped wheel and a long trail on the ground, raised with wooden wedges under the breech." },
    { "Mallet's mortar", "(42 long tons)", "A giant mortar: an 11 ft barrel lying in a sloped cast-iron bed." } };
  public YardWiki(Yard y) { this.y = y; }

  public void enter() { if (shown < 0 || shown >= Data.CANNONS.length || Data.CANNONS[shown] == null) shown = y.gun; }
  static String category(Data.Cannon t, int i) {
    if (t.forged) return "FORGED GUNS"; if (t.eMin() >= 45) return "MORTARS"; if (i == 7 || i == 9 || i == 10 || i == 11 || i == 28) return "GREAT GUNS"; return "POUNDERS AND LIGHT GUNS";
  }
  /** the game weighs a gun in units of 100 tons (the culverin, 2.5 tons, is 0.025) */
  static String tons(double tn) { return tn >= 0.2 ? (Math.abs(tn - Math.rint(tn)) < 0.05 ? String.format(Locale.ROOT, "%.0f tons", tn) : String.format(Locale.ROOT, "%.1f tons", tn)) : String.format(Locale.ROOT, "%.0f kg", tn * 1000); }
  boolean known(int i) { return true; }       // later: the historical guns are hidden until their plans are found

  public void update(double dt) {
    YIn in = y.in; in.textFocus = false;
    if (in.key((char) 27)) y.wikiOn = false;
  }

  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, boolean on, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, on, hot, hot && in.down); ui.text(x + w / 2, y0 + (h - size) / 2 - 1, size, label, Ui.CREAM, true); return hot && in.pressed;
  }

  public void draw(Ui ui) {
    YIn in = y.in; ui.rect(0, 0, 1280, 720, new double[] { 18, 52, 84 }, 255); ui.rect(0, 0, 1280, 720, BG, 232);
    ui.heading(640, 2, 28, "GUN WIKI", Yui.TITLE, true); ui.text(640, 36, 11.5, "Every gun in the game. Pick one to read about it, then use it in your ship.", DIM, true);
    if (btn(ui, 1120, 12, 144, 32, "BACK TO SHIPYARD", Yui.GREEN, false, 12)) { y.wikiOn = false; return; }
    list(ui); page(ui);
  }

  void list(Ui ui) {
    YIn in = y.in; ui.panel(LX, 52, LW, 654, 238);
    ArrayList<Object> rows = new ArrayList<>(); String last = null;
    String[] order = { "POUNDERS AND LIGHT GUNS", "MORTARS", "GREAT GUNS", "FORGED GUNS" };
    for (String cat : order) { boolean head = false; for (int i = 0; i < Data.CANNONS.length; i++) { Data.Cannon t = Data.CANNONS[i]; if (t == null || !category(t, i).equals(cat)) continue; if (!head) { rows.add(cat); head = true; } rows.add(i); } }
    double ly = 70, rh = 28, vis = 628, total = 0; for (Object o : rows) total += o instanceof String ? 24 : rh;
    if (Ui.in(in.mx, in.my, LX, ly, LW, vis) && in.wheel != 0) { listScroll -= Math.signum(in.wheel) * rh * 2; in.wheel = 0; } listScroll = Math.max(0, Math.min(Math.max(0, total - vis), listScroll));
    double yy = ly - listScroll;
    for (Object o : rows) {
      if (o instanceof String) { if (yy >= ly - 1 && yy + 20 <= ly + vis) ui.text(LX + 12, yy + 6, 11.5, (String) o, Yui.HEAD, false); yy += 24; continue; }
      int i = (Integer) o; double ry = yy; yy += rh; if (ry < ly - 1 || ry + rh - 3 > ly + vis) continue;
      boolean hot = Ui.in(in.mx, in.my, LX + 8, ry, LW - 16, rh - 3); ui.plate(LX + 8, ry, LW - 16, rh - 3, OAK, i == shown, hot, hot && in.down); if (hot && in.pressed) shown = i;
      ui.text(LX + 16, ry + 6, 12.5, known(i) ? Data.CANNONS[i].name : "?", Ui.CREAM, false); if (i == y.gun) ui.text(LX + LW - 50, ry + 7, 10.5, "in use", Yui.HEAD, true);
    }
  }

  /** the gun's pictures put together (carriage, barrel, covers) with their pivots on one point; scaled to fit the box */
  void picture(Ui ui, Data.Cannon t, double bx, double by, double bw, double bh) {
    ArrayList<String> keys = new ArrayList<>(); for (String k : new String[] { t.art0, t.art, t.art2, t.art3 }) if (k != null && Art.can(k) != null) keys.add(k);
    if (keys.isEmpty() && t.sideArt != null && Art.can(t.sideArt) != null) keys.add(t.sideArt);
    if (keys.isEmpty()) { ui.text(bx + bw / 2, by + bh / 2 - 8, 15, "No picture for this gun yet.", DIM, true); return; }
    double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
    for (String k : keys) { Art.Can A = Art.can(k); double ax = anchorX(t, k, A), ay = anchorY(t, k, A); x0 = Math.min(x0, -ax); y0 = Math.min(y0, -ay); x1 = Math.max(x1, A.w - ax); y1 = Math.max(y1, A.h - ay); }
    double sc = Math.min(3, Math.min((bw - 30) / (x1 - x0), (bh - 30) / (y1 - y0))), ox = bx + (bw - (x1 - x0) * sc) / 2 - x0 * sc, oy = by + (bh - (y1 - y0) * sc) / 2 - y0 * sc;
    for (String k : keys) { Art.Can A = Art.can(k); double ax = anchorX(t, k, A), ay = anchorY(t, k, A); ui.image("can:" + k, ox - ax * sc, oy - ay * sc, A.w * sc, A.h * sc, 255); }
  }
  static double anchorX(Data.Cannon t, String k, Art.Can A) { return k.equals(t.art) && !Double.isNaN(A.bx) ? A.bx : A.px; }
  static double anchorY(Data.Cannon t, String k, Art.Can A) { return k.equals(t.art) && !Double.isNaN(A.bx) ? A.by : A.py; }

  void page(Ui ui) {
    YIn in = y.in; if (shown < 0 || shown >= Data.CANNONS.length || Data.CANNONS[shown] == null) { shown = y.gun; }
    Data.Cannon t = Data.CANNONS[shown]; if (t == null) return;
    ui.panel(PX - 8, 52, PW + 16, 654, 238);
    ui.heading(PX + PW / 2, 66, 22, t.name, Yui.TITLE, true); ui.text(PX + PW / 2, 92, 11, category(t, shown), Yui.HEAD, true);
    double py = 112, ph = 236; ui.rect(PX, py, PW, ph, new double[] { 30, 19, 12 }, 255); ui.rect(PX, py + ph * 0.62, PW, ph * 0.38, new double[] { 20, 12, 8 }, 90);
    picture(ui, t, PX, py, PW, ph);
    String[] real = null; for (String[] r : REAL) if (r[0].equals(t.name)) real = r;
    double yy = py + ph + 14, c2 = PX + PW / 2 + 10;
    String mount = t.sideSet && !t.side ? "On the deck (too big for a gun port)" : "Gun port or deck";
    String ammo = t.shell != null ? t.shell.name + " only" : (t.forged ? "Rated by its maker" : "Standard shot");
    String elev = t.eMin() == t.eMax() ? String.format(Locale.ROOT, "fixed at %.0f deg", t.eMin()) : String.format(Locale.ROOT, "%.0f to %.0f deg, %s", t.eMin(), t.eMax(), t.estep > 0 ? "in steps of " + t.estep + " deg" : "any angle");
    String[][] left = { { "Mounting", mount }, { "Ammunition", ammo }, { "Elevation", elev }, { "Size", String.format(Locale.ROOT, "%.0f long, %.0f wide (px)", t.len, t.wid) }, { "Deck space", String.format(Locale.ROOT, "%.0f%s", t.space, t.decks > 1 ? ", " + (int) t.decks + " decks high" : "") } };
    String[][] right = { { "Weight", tons(t.mass * 100) }, { "Power", String.format(Locale.ROOT, "x%.2f", t.dmg) }, { "Shot speed", String.format(Locale.ROOT, "x%.2f", t.spd) },
      { "Reload", String.format(Locale.ROOT, "%.1f", t.reload) }, { "Strength", String.format(Locale.ROOT, "%.0f", t.hp) }, { "Recoil", String.format(Locale.ROOT, "x%.1f", t.recoil()) } };
    double lw = 0, rw = 0; for (String[] r : left) lw = Math.max(lw, Ui.textWidth(r[0], 12.5)); for (String[] r : right) rw = Math.max(rw, Ui.textWidth(r[0], 12.5));
    for (int i = 0; i < left.length; i++) { ui.text(PX + 8, yy + i * 22, 12.5, left[i][0], DIM, false); ui.text(PX + 8 + lw + 14, yy + i * 22, 12.5, Ui.clip(left[i][1], 12.5, c2 - 16 - (PX + 8 + lw + 14)), Ui.CREAM, false); }
    for (int i = 0; i < right.length; i++) { ui.text(c2, yy + i * 22, 12.5, right[i][0], DIM, false); ui.text(c2 + rw + 14, yy + i * 22, 12.5, right[i][1], Ui.CREAM, false); }
    double ty = yy + 6 * 22 + 8;
    if (real != null) { ui.rect(PX + 8, ty - 4, PW - 16, 1, new double[] { 178, 134, 58 }, 160); ty += 6; String para = (real[1].startsWith("(") ? "Weight " + real[1] + ". " : "") + real[2]; for (String l : Yui.wrap(para, PW - 28, 12.5)) { ui.text(PX + 8, ty, 12.5, l, Yui.HINT, false); ty += 17; } }
    boolean usable = known(shown);
    if (btn(ui, PX + PW - 250, 706 - 52, 242, 40, shown == y.gun ? "IN USE: place it on the deck" : "USE THIS GUN", usable ? Yui.GREEN : new double[] { 70, 60, 50 }, shown == y.gun, 14) && usable) { y.gun = shown; y.setTool("mount"); y.wikiOn = false; }
  }
}
