package cp.app;

import cp.*;
import java.util.*;

/** The blacksmith of a port (immediate mode, 1280 x 720): the smiths who work here on the left, the pieces the chosen one can make on the right, with his fee per piece. Pay, and he makes it:
 *  shot is ready at once in the warehouse, a gun takes days (it appears with the finished guns). The first piece made teaches you what it is. */
public final class SmithScreen {
  public Runnable changed = () -> {}; public int sel = 0, qtyIdx = 0, tab = 0; String portId = ""; int danger = 2; List<Smiths.Smith> smiths = new ArrayList<>(); double off; boolean down, pressed; double mx, my; Ui ui; String msg = ""; double msgT; boolean fresh = true;
  static final double[] OAK = { 43, 95, 143 }, GREEN = { 47, 122, 76 }, RED = { 138, 58, 47 }, GOLD = { 255, 232, 156 }, DIM = { 200, 186, 150 };
  static final int[] QTY = { 1, 5, 20 };
  boolean over(double x, double y, double w, double h) { return Ui.in(mx, my, x, y, w, h); }
  boolean btn(double x, double y, double w, double h, String label, double[] role, boolean on, double size) {
    boolean hot = over(x, y, w, h); ui.plate(x, y, w, h, role, on, hot, hot && down); double fs = ui.fit(label, size, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && pressed;
  }
  public void open(String id, int dng) { portId = id == null ? "home" : id; danger = dng; smiths = Smiths.at(portId, dng); sel = 0; off = 0; msg = ""; fresh = false; }
  /** the pieces this smith can make, in order: shot, then guns by difficulty; unknown ones too (he tells you what he can do) */
  static final String[] TABS = { "SHOT", "GUNS", "ARMS", "RAILINGS", "BELLS", "SEA GEAR" };
  List<String> pieces(Smiths.Smith s) {
    ArrayList<String> l = new ArrayList<>();
    if (tab == 0) { for (int i = 0; i < Data.AMMO_ITEMS.length; i++) { String k = Smiths.ammoKey(i); if (Smiths.canMake(s, k)) l.add(k); } }
    else if (tab == 1) { for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && !Data.CANNONS[i].forged) { String k = Smiths.gunKey(i); if (Smiths.canMake(s, k)) l.add(k); } }
    else if (tab == 2) { for (String k : Smiths.weaponKeys()) if (Smiths.canMake(s, k)) l.add(k); }
    else if (tab == 3) { for (int i = 0; i < Smiths.FENCES.length; i++) { String k = Smiths.fenceKey(i); if (Smiths.canMake(s, k)) l.add(k); } }
    else if (tab == 5) { for (int i = 0; i < Smiths.SEA.length; i++) { String k = Smiths.seaKey(i); if (Smiths.canMake(s, k)) l.add(k); } }
    else for (int i = 0; i < Smiths.BELLS.length; i++) { String k = Smiths.bellKey(i); if (Smiths.canMake(s, k)) l.add(k); }
    l.sort(Comparator.comparingDouble(Smiths::difficulty)); return l;
  }
  List<Smiths.Smith> visible() { ArrayList<Smiths.Smith> l = new ArrayList<>(); for (Smiths.Smith s : smiths) if (!s.hidden()) l.add(s); return l; }
  java.util.Random rng = new java.util.Random();
  public boolean frame(Ui ui, double mx, double my, boolean down, boolean pressed, double wheel, Inventory inv, String portId, int danger) {
    this.ui = ui; this.mx = mx; this.my = my; this.down = down; this.pressed = pressed; if (msgT > 0) msgT -= 1 / 60.0; boolean close = false;
    if (fresh || !(portId == null ? "home" : portId).equals(this.portId)) open(portId, danger);
    ui.image("bg_hold", 0, 0, 1280, 720, 255); ui.rect(0, 0, 1280, 720, new double[] { 6, 4, 4 }, 120);
    ui.panel(40, 8, 1200, 100, 240); ui.text(640, 40, 26, "THE BLACKSMITH  -  " + this.portId.toUpperCase(), GOLD, true);
    ui.text(640, 74, 13, "gold: " + Shop.gold() + (Shop.INFINITE ? "  (testing)" : "") + "   -   a smith makes what his skill allows; the great pieces only a specialist can make", Ui.CREAM, true);
    ui.panel(40, 118, 400, 520, 235);
    List<Smiths.Smith> vis0 = visible();
    for (int i = 0; i < vis0.size(); i++) {
      Smiths.Smith s = vis0.get(i); double y = 138 + i * 88; if (y + 80 > 630) break; boolean hot = over(60, y, 360, 80); ui.plate(60, y, 360, 80, OAK, i == sel, hot, hot && down); if (hot && pressed) { sel = i; off = 0; }
      ui.text(72, y + 6, 15, s.name, Ui.CREAM, false); ui.text(72, y + 31, 12, s.title(), DIM, false);
      ui.gauge(72, y + 52, 120, 10, s.skill, new double[] { 220, 170, 50 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1); ui.text(200, y + 50, 11, "skill " + Math.round(s.skill * 100) + "%", DIM, false);
      int tl = Smiths.trustOf(s); ui.text(280, y + 52, 11, Known.TRUST_NAME[tl], tl >= 3 ? GOLD : DIM, false); if (s.dealer() && Smiths.toNext(s) > 0) ui.text(72, y + 66, 10, Smiths.toNext(s) + " gold more to be trusted further", DIM, false);
      if (s.special()) ui.text(250, y + 30, 11, "knows a trade of his own", GOLD, false);
    }
    ui.panel(460, 118, 780, 520, 235);
    if (sel >= vis0.size()) sel = 0; Smiths.Smith s = vis0.get(sel);
    if (btn(60, 590, 360, 40, "ASK AROUND THE TAVERN", OAK, false, 13)) { msg = Smiths.askAround(this.portId, danger, rng); msgT = 9; }
    for (int t = 0; t < TABS.length; t++) if (btn(480 + t * 92, 130, 88, 32, TABS[t], OAK, tab == t, 11)) { tab = t; off = 0; }
    for (int q = 0; q < QTY.length; q++) if (btn(1050 + q * 62, 130, 56, 32, "x" + QTY[q], OAK, q == qtyIdx, 13)) qtyIdx = q;
    List<String> L = pieces(s); int tl = Smiths.trustOf(s); int hidden = 0; ArrayList<String> shown = new ArrayList<>();
    for (String k : L) { if (Smiths.tier(s, k) <= tl + 1 || Known.ammo(Integer.parseInt(k.substring(2))) && k.charAt(0) == 'a' || k.charAt(0) == 'g' && Known.gun(Integer.parseInt(k.substring(2)))) shown.add(k); else hidden++; }
    shown.sort(Comparator.comparingInt((String k) -> Smiths.tier(s, k)));
    final double ROW = 58; double vis = 470 - 54, total = (shown.size() + (hidden > 0 ? 1 : 0)) * ROW, maxO = Math.max(0, total - vis); if (over(460, 118, 780, 520)) off += Math.signum(wheel) * ROW; off = Math.max(0, Math.min(maxO, off));
    for (int i = 0; i < shown.size(); i++) {
      double y = 176 + i * ROW - off; if (y < 170 || y + ROW > 630) continue; String k = shown.get(i); int idx = Integer.parseInt(k.substring(2)); boolean ammo = k.charAt(0) == 'a';
      boolean known = ammo ? Known.ammo(idx) : k.charAt(0) == 'b' ? Roster.R.stock.containsKey("bell:" + idx) : k.charAt(0) == 'x' ? Roster.R.stock.containsKey("gear:" + idx) : Known.gun(idx), ok = Smiths.trusted(s, k), reveal = known || ok;
      ui.plate(480, y, 740, ROW - 6, OAK, false, false, false);
      if (reveal) { if (ammo) ui.ammo(idx, 512, y + 25, 38); else ui.text(512, y + 18, 20, "o", DIM, true); } else ui.text(512, y + 14, 26, "?", GOLD, true);
      if (!reveal) { ui.text(550, y + 6, 14, "? ? ?", GOLD, false); ui.text(550, y + 30, 11, Smiths.hint(k) + "   -   not yet: buy more from him", DIM, false); continue; }
      int day = (int) Roster.R.day; boolean stock = Smiths.have(s, k, day); String mt = Smiths.materialsText(k, s);
      ui.text(550, y + 6, 14, Smiths.nameOf(k), Ui.CREAM, false); ui.text(550, y + 30, 11, (known ? "known" : "never had this made") + (Smiths.niche(k) ? "   -   his own trade, rare" : "") + (Smiths.days(k) > 0 ? "   -   " + Smiths.days(k) + " days" : "   -   while you wait") + (mt.isEmpty() ? "" : "   -   bring him " + mt), known ? DIM : GOLD, false);
      int tr = Smiths.trend(s.port, k, day); ui.text(930, y + 8, 14, Smiths.price(s, k, day) + " gold " + (tr > 0 ? "up" : tr < 0 ? "down" : ""), tr > 0 ? new double[] { 255, 150, 120 } : tr < 0 ? new double[] { 150, 230, 150 } : GOLD, false);
      if (!ok) { ui.text(1135, y + 18, 12, "not yet trusted", DIM, true); continue; }
      if (!stock) { ui.text(1135, y + 18, 12, "none to be had this week", DIM, true); continue; }
      if (btn(1060, y + 6, 150, ROW - 18, "ORDER x" + QTY[qtyIdx], GREEN, false, 14)) { String e = Smiths.order(s, k, QTY[qtyIdx], Roster.R, inv); msg = e.isEmpty() ? s.name + " gets to work on " + QTY[qtyIdx] + " x " + Smiths.nameOf(k) + (Smiths.trustOf(s) > tl ? "   -   he looks at you differently now" : "") : e; msgT = 6; changed.run(); }
    }
    if (hidden > 0) { double y = 176 + shown.size() * ROW - off; if (y >= 170 && y + ROW <= 630) ui.text(850, y + 18, 13, "He hints at " + hidden + " more thing" + (hidden == 1 ? "" : "s") + " he does not show to strangers...", DIM, true); }
    if (tl >= 2) { String r = Smiths.rumour(s); if (r != null) ui.text(850, 624, 11, r, DIM, true); }
    if (shown.isEmpty() && hidden == 0) ui.text(850, 360, 16, "Nothing of this kind is within his skill.", new double[] { 255, 224, 150 }, true);
    if (msgT > 0) ui.text(640, 656, 15, msg, new double[] { 255, 224, 150 }, true);
    if (btn(540, 668, 200, 44, "BACK", GREEN, false, 20)) close = true;
    return close;
  }
}
