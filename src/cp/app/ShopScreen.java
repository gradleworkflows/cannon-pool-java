package cp.app;

import cp.*;
import cp.yard.YardDraw;
import java.util.*;

/** The shop screen (immediate mode, 1280 x 720): the parts of the shop on the left (ammunition, handheld arms, heavy armament, crew, and the parts that are still empty),
 *  the wares of the chosen part in the middle with BUY and SELL, the chosen ware's details on the right. Reads a Market, so each city can have its own.
 *  Gold is unlimited while testing (Shop.INFINITE). */
public final class ShopScreen {
  public Runnable changed = () -> {}; public int tab, sel = -1, qtyIdx = 0; String grp = null; double off; boolean down, pressed; double mx, my; Ui ui; String msg = ""; double msgT; Inventory inv; boolean fresh = true;
  static final double[] OAK = { 43, 95, 143 }, GREEN = { 47, 122, 76 }, RED = { 138, 58, 47 }, GOLD = { 255, 232, 156 }, DIM = { 200, 186, 150 };
  static final int[] QTY = { 1, 10, 100 };
  static final double LX = 250, LY = 110, LW = 620, LH = 510, ROW = 108, RX = 890, RW = 350;

  boolean over(double x, double y, double w, double h) { return Ui.in(mx, my, x, y, w, h); }
  boolean btn(double x, double y, double w, double h, String label, double[] role, boolean on, double size) {
    boolean hot = over(x, y, w, h); ui.plate(x, y, w, h, role, on, hot, hot && down); double fs = ui.fit(label, size, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && pressed;
  }
  void say(String m) { msg = m; msgT = 6; }
  int qty() { return QTY[qtyIdx]; }

  /** the picture of a weapon, laid horizontal (tip to the right) and fitted in the box */
  void weaponPic(Weapon w, double bx, double by, double bw, double bh) {
    if (w == null || w.family.equals("pistol")) { if (w != null) ui.text(bx + bw / 2, by + bh / 2 - 8, 13, "PISTOL", DIM, true); return; }
    double k = Math.min(bw / w.h, bh / w.w), len = w.h * k, th = w.w * k, x0 = bx + (bw - len) / 2, y0 = by + (bh - th) / 2;
    double[] M = { 0, -k, k, 0, x0 - k * w.y, by + bh / 2 + k * (w.x + w.cx) };      // the blade's axis runs through the middle of the box
    double[][] c = { { w.x, w.y }, { w.x + w.w, w.y }, { w.x + w.w, w.y + w.h }, { w.x, w.y + w.h } }, P = new double[4][];
    for (int i = 0; i < 4; i++) P[i] = new double[] { M[0] * c[i][0] + M[2] * c[i][1] + M[4], M[1] * c[i][0] + M[3] * c[i][1] + M[5] };
    ui.rects.tex(P, Weapon.ATLAS, 255, 255, 255, 255, M);
  }
  /** a firearm, as the weapon wiki draws it (the stock to the left, the muzzle to the right), fitted in the box; a load is a ball and a puff of powder */
  void firePic(Shop.Item it, double bx, double by, double bw, double bh) {
    if (it.gun != null) { double k = Math.min(bw / it.gun.pw, bh / it.gun.ph), w = it.gun.pw * k, h = it.gun.ph * k; ui.image("arm_" + it.gun.id, bx + (bw - w) / 2, by + (bh - h) / 2, w, h, 255); return; }
    double r = Math.min(bw, bh) * 0.34; ui.image("fx_grain", bx + bw / 2 - r * 1.7, by + bh / 2 - r * 0.5, r * 1.2, r * 1.2, 255); ui.image("fx_ball", bx + bw / 2 - r * 0.2, by + bh / 2 - r, r * 2, r * 2, 255);
  }
  void pic(Shop.Item it, double bx, double by, double bw, double bh) {
    ui.box(bx, by, bw, bh, new double[] { 30, 19, 12 }, 245, new double[] { 14, 8, 5 }, 1.5); ui.rect(bx, by + bh * 0.55, bw, bh * 0.45, new double[] { 20, 12, 8 }, 90);       // dark wood under the picture so it can be seen
    bx += 4; by += 3; bw -= 8; bh -= 6;
    if (it.tab == Shop.FIRE) firePic(it, bx, by, bw, bh); else if (it.tab == Shop.AMMO) ui.ammo(it.type, bx + bw / 2, by + bh / 2, Math.min(bw, bh) * 0.8); else if (it.tab == Shop.ARMS) weaponPic(it.weapon, bx, by, bw, bh);
    else if (it.tab == Shop.GOODS) {      // a stack of ingots in the colour of the metal
      Forge.Metal m = Forge.metal(it.id.substring(2)); double u = Math.min(bw / 4.2, bh / 2.6), cx = bx + bw / 2, cy = by + bh / 2; double[] c = m.col;
      for (int r = 0; r < 3; r++) for (int k = 0; k <= 2 - r; k++) { double x = cx - (3 - r) * u * 0.55 + k * u * 1.1 + r * u * 0.0, y = cy + u * 0.35 - r * u * 0.62; ui.box(x - u * 0.5, y - u * 0.3, u * 1.0, u * 0.58, new double[] { Math.min(255, c[0] * 1.15), Math.min(255, c[1] * 1.15), Math.min(255, c[2] * 1.15) }, 255, new double[] { c[0] * 0.4, c[1] * 0.4, c[2] * 0.4 }, 1.5); ui.rect(x - u * 0.45, y - u * 0.26, u * 0.9, u * 0.12, new double[] { 255, 255, 255 }, 50); } }
    else if (it.tab == Shop.CONSUMABLES && it.food != null) {      // the food's own picture, fitted in the box
      Food f = it.food; double k = Math.min(bw / f.w, bh / f.h), w = f.w * k, h = f.h * k, x0 = bx + (bw - w) / 2, y0 = by + (bh - h) / 2;
      ui.rects.tex(new double[][] { { x0, y0 }, { x0 + w, y0 }, { x0 + w, y0 + h }, { x0, y0 + h } }, Food.ATLAS, 255, 255, 255, 255, new double[] { k, 0, 0, k, x0 - k * f.x, y0 - k * f.y }); }
    else if (it.tab == Shop.CONSUMABLES) {      // a crate of rations: planks, bands and a sack on top
      double cw = Math.min(bw * 0.5, bh * 0.9), cx = bx + bw / 2 - cw / 2, cy = by + bh / 2 - cw * 0.42;
      ui.box(cx, cy, cw, cw * 0.8, new double[] { 150, 104, 60 }, 255, new double[] { 60, 38, 20 }, 2);
      for (int k = 1; k < 4; k++) ui.rect(cx + 2, cy + k * cw * 0.2, cw - 4, 2, new double[] { 90, 60, 34 }, 255);
      ui.rect(cx + cw * 0.12, cy, 5, cw * 0.8, new double[] { 70, 76, 86 }, 255); ui.rect(cx + cw * 0.84, cy, 5, cw * 0.8, new double[] { 70, 76, 86 }, 255);
      ui.box(cx + cw * 0.25, cy - cw * 0.22, cw * 0.5, cw * 0.26, new double[] { 196, 170, 120 }, 255, new double[] { 90, 70, 40 }, 1.5); }
    else if (it.tab == Shop.HEAVY) {            // the gun as the ships draw it, scaled to the box
      Data.Cannon c = Data.CANNONS[it.type]; double ph = c.ph(), aim = YardDraw.dockAim(it.type, null), ar = Math.toRadians(aim), ca = Math.cos(ar), sa = Math.sin(ar);          // the pose the shipyard shows the gun in (a mortar is never level)
      double minx = -c.wid * 0.8, maxx = Math.max(0, c.len * ca) + c.wid * 0.5, miny = -ph + Math.min(0, c.len * sa) - c.wid * 0.6, maxy = c.wid * 0.6;
      double k = Math.min(bw / (maxx - minx), bh / (maxy - miny)), ox = bx + bw / 2 - k * (minx + maxx) / 2, oy = by + bh / 2 - k * (miny + maxy) / 2;
      cp.draw.GfxShip.cannon(ui.rects, 0, 0, aim, it.type, 0, (x, y) -> new double[] { ox + k * x, oy + k * y }, 1, 0, -1, null); }
  }

  /** one frame; returns true when the player leaves the shop */
  public boolean frame(Ui ui, double mx, double my, boolean down, boolean pressed, double wheel, Inventory inv) {
    wheelNow = wheel; this.ui = ui; this.mx = mx; this.my = my; this.down = down; this.pressed = pressed; this.inv = inv; boolean close = false; if (msgT > 0) msgT -= 1 / 60.0;
    if (fresh) { fresh = false; Shop.refreshRecruits(); }
    ui.image("bg_hold", 0, 0, 1280, 720, 255); ui.rect(0, 0, 1280, 720, new double[] { 6, 4, 4 }, 120);
    ui.panel(40, 8, 1200, 100, 240); ui.text(640, 40, 26, "THE SHOP  -  " + Shop.market.name.toUpperCase(), GOLD, true);
    ui.text(640, 74, 13, "gold: " + Shop.gold() + (Shop.INFINITE ? "  (testing)" : "") + "   -   you sell back at " + Math.round(Shop.market.sell * 100) + "% of the price", Ui.CREAM, true);
    // the parts
    for (int t = 0; t < Shop.TABS.length; t++) if (btn(40, 110 + t * 37, 196, 34, Shop.TABS[t], OAK, t == tab, 14)) { tab = t; sel = -1; off = 0; }
    ui.text(138, 494, 12, "AMOUNT PER CLICK", DIM, true);
    for (int q = 0; q < QTY.length; q++) if (btn(40 + q * 68, 510, 60, 34, "x" + QTY[q], OAK, q == qtyIdx, 14)) qtyIdx = q;
    ui.text(138, 566, 12, "stores:", DIM, true);
    ui.text(138, 584, 12, "ammunition in the warehouse", DIM, true); ui.text(138, 600, 12, "weapons in the crew's stock", DIM, true);
    ui.panel(LX, LY, LW, LH, 235);
    if (tab == Shop.PRIZES) prizeList(); else if (tab == Shop.CREW) crewList(wheel); else wares(wheel);
    ui.panel(RX, LY, RW, LH, 235); detail();
    if (msgT > 0) ui.text(640, 626, 15, msg, new double[] { 255, 224, 150 }, true);
    if (btn(540, 656, 200, 44, "BACK", GREEN, false, 20)) close = true;
    return close;
  }

  void wares(double wheel) {
    List<Shop.Item> L = visible(); double top = tab == Shop.CONSUMABLES ? 78 : tab == Shop.FIRE ? 44 : 0;
    if (tab == Shop.FIRE) {      // the port's gunsmith: his guns, or his shot and powder
      cp.Firearms.Shop f = Shop.gunsmith();
      if (f != null) { ui.text(LX + 26, LY + 6, 13, f.title, Ui.CREAM, false); ui.text(LX + 26, LY + 23, 11, Seasons.dateText(Roster.R.day), DIM, false); }
      if (btn(LX + LW - 336, LY + 6, 100, 26, "GUNS", OAK, !Shop.shot && !Shop.work, 12) && (Shop.shot || Shop.work)) { Shop.shot = false; Shop.work = false; sel = -1; off = 0; }
      if (btn(LX + LW - 232, LY + 6, 100, 26, "SHOT", OAK, Shop.shot && !Shop.work, 12) && (!Shop.shot || Shop.work)) { Shop.shot = true; Shop.work = false; sel = -1; off = 0; }
      if (btn(LX + LW - 128, LY + 6, 100, 26, "WORK", OAK, Shop.work, 12) && !Shop.work) { Shop.work = true; sel = -1; off = 0; }
      if (f == null) { ui.text(LX + LW / 2, LY + 190, 18, "No gunsmith works in this port.", new double[] { 255, 224, 150 }, true); ui.text(LX + LW / 2, LY + 220, 13, "Gunsmiths keep shop in about twenty ports.", DIM, true); return; }
      if (Shop.work) { jobs(); return; }
      if (L.isEmpty()) { ui.text(LX + LW / 2, LY + 200, 18, Shop.shot ? "He sells no shot or powder." : "He has no guns on the shelves today.", new double[] { 255, 224, 150 }, true); if (!Shop.shot) ui.text(LX + LW / 2, LY + 228, 13, "Try the SHOT list, or another port.", DIM, true); return; }
    }
    if (tab == Shop.CONSUMABLES) for (int g = -1; g < Food.GROUPS.length; g++) {      // the kinds of food
      int col = (g + 1) % 7, rowi = (g + 1) / 7; String name = g < 0 ? "all" : Food.GROUPS[g]; boolean on = g < 0 ? grp == null : name.equals(grp);
      if (btn(LX + 24 + col * 85, LY + 20 + rowi * 28, 83, 25, name, OAK, on, 11)) { grp = g < 0 ? null : name; sel = -1; off = 0; }
    }
    if (L.isEmpty()) { ui.text(LX + LW / 2, LY + 200, 18, Shop.NOTES[tab].isEmpty() ? "Nothing is on sale here." : Shop.NOTES[tab], new double[] { 255, 224, 150 }, true); return; }
    double vis = LH - 42 - top, total = L.size() * ROW, maxO = Math.max(0, total - vis); if (over(LX, LY, LW, LH)) off += Math.signum(wheelNow) * ROW; off = Math.max(0, Math.min(maxO, off));
    if (sel >= L.size()) sel = -1;
    for (int i = 0; i < L.size(); i++) {
      double y = LY + 22 + top + i * ROW - off; if (y < LY + 18 + top || y + ROW - 4 > LY + LH - 20) continue; Shop.Item it = L.get(i);
      boolean hot = over(LX + 22, y, LW - 60, ROW - 6); ui.plate(LX + 22, y, LW - 60, ROW - 6, OAK, i == sel, hot, hot && down); if (hot && pressed) sel = i;
      pic(it, LX + 46, y + 26, 96, ROW - 56);
      if (tab == Shop.FIRE) { String[] nm = wrap(it.name, 24); ui.text(LX + 150, y + 10, 12, nm[0], Ui.CREAM, false); if (!nm[1].isEmpty()) ui.text(LX + 150, y + 26, 12, nm[1], Ui.CREAM, false); ui.text(LX + 150, y + 46, 13, it.price() + " gold", GOLD, false); if (it.imported) ui.text(LX + 150 + Ui.textWidth(it.price() + " gold", 13) + 8, y + 47, 11, "IMPORT", new double[] { 255, 160, 90 }, false); ui.text(LX + 150, y + 65, 11, "sells for " + it.sellPrice() + "   -   you have " + Shop.owned(it, inv), DIM, false); }
      else { ui.text(LX + 150, y + 26, 14, it.name, Ui.CREAM, false); ui.text(LX + 150, y + 46, 13, it.price() + " gold", GOLD, false); ui.text(LX + 150, y + 65, 11, "sells for " + it.sellPrice() + "   -   you have " + Shop.owned(it, inv), DIM, false); }
      if (btn(LX + 334, y + 26, 108, 52, "BUY x" + qty(), GREEN, false, 14)) { say(Shop.buy(it, qty(), inv)); changed.run(); }
      boolean has = Shop.owned(it, inv) > 0; if (btn(LX + 446, y + 26, 108, 52, "SELL x" + qty(), has ? RED : new double[] { 70, 60, 50 }, false, 14) && has) { say(Shop.sell(it, qty(), inv)); changed.run(); }
    }
    scrollbar(L.size() * ROW, maxO, vis, top);
  }
  double wheelNow;
  /** the gunsmith's jobs: the ones he offers, the ones you are doing (anywhere), rumours, and the finished ones */
  void jobs() {
    String port = Shop.portName; List<cp.Quests.Card> C = cp.Quests.cards(port); double H = 128, vis = LH - 66;
    if (C.isEmpty()) { ui.text(LX + LW / 2, LY + 200, 17, "He has no work for you today.", new double[] { 255, 224, 150 }, true); ui.text(LX + LW / 2, LY + 228, 13, "New guns are made as the years go by: jobs and rumours will come.", DIM, true); return; }
    double total = C.size() * H, maxO = Math.max(0, total - vis); if (over(LX, LY, LW, LH)) off += Math.signum(wheelNow) * H; off = Math.max(0, Math.min(maxO, off));
    for (int i = 0; i < C.size(); i++) {
      cp.Quests.Card c = C.get(i); double y = LY + 44 + i * H - off; if (y < LY + 38 || y + H - 6 > LY + LH - 18) continue; double x = LX + 22, w = LW - 60;
      ui.plate(x, y, w, H - 8, OAK, c.active, false, false); cp.Firearms.Gun g = cp.Firearms.get(c.def.gun);
      if (g != null) { double k = Math.min(110 / g.pw, 44 / g.ph); ui.image("arm_" + g.id, x + 12, y + 12, g.pw * k, g.ph * k, c.done || c.rumour ? 150 : 255); }
      ui.text(x + 134, y + 10, 15, (c.rumour ? "RUMOUR  -  " : c.done ? "DONE  -  " : c.active ? "IN HAND  -  " : "OFFER  -  ") + (c.rumour ? "a new gun" : c.title), c.done || c.rumour ? DIM : GOLD, false);
      String[] bl = lines(c.rumour ? "" : c.brief, 62); for (int k = 0; k < Math.min(3, bl.length); k++) ui.text(x + 134, y + 32 + k * 15, 11, bl[k], DIM, false);
      String[] sl = lines(c.step, 56); for (int k = 0; k < Math.min(2, sl.length); k++) ui.text(x + 14, y + 66 + k * 15, 12, sl[k], Ui.CREAM, false);
      if (c.progress != null) ui.text(x + 14, y + 98, 11, c.progress, new double[] { 255, 224, 150 }, false);
      if (c.button != null) { double bx = x + w - 168;
        if (c.enabled) { if (btn(bx, y + H - 52, 156, 34, c.button, GREEN, false, 12)) { say(cp.Quests.act(c)); changed.run(); break; } }
        else { ui.plate(bx, y + H - 52, 156, 34, new double[] { 70, 60, 50 }, false, false, false); ui.text(bx + 78, y + H - 44, 11, c.hint == null ? c.button : c.hint, DIM, true); } }
    }
    scrollbar(total, maxO, vis, 22);
  }
  /** text broken into lines of about n letters */
  static String[] lines(String t, int n) { ArrayList<String> l = new ArrayList<>(); if (t == null) return new String[0]; StringBuilder b = new StringBuilder(); for (String w : t.split(" ")) { if (b.length() + w.length() + 1 > n && b.length() > 0) { l.add(b.toString()); b.setLength(0); } if (b.length() > 0) b.append(' '); b.append(w); } if (b.length() > 0) l.add(b.toString()); return l.toArray(new String[0]); }
  /** a name in two lines, broken at a space near n letters */
  static String[] wrap(String t, int n) { if (t.length() <= n) return new String[] { t, "" }; int c = t.lastIndexOf(' ', n); if (c < 8) c = t.indexOf(' ', n); if (c < 0) return new String[] { t, "" }; String b = t.substring(c + 1); return new String[] { t.substring(0, c), b.length() > n + 6 ? b.substring(0, n + 3) + "..." : b }; }
  List<Shop.Item> visible() { List<Shop.Item> L = Shop.items(tab); if (tab != Shop.CONSUMABLES || grp == null) return L; ArrayList<Shop.Item> r = new ArrayList<>(); for (Shop.Item i : L) if (i.food != null && i.food.group.equals(grp)) r.add(i); return r; }
  void scrollbar(double total, double maxO, double vis, double top) { if (maxO > 0) { double bh = Math.max(30, vis * vis / total), by = LY + 22 + top + (vis - bh) * (off / maxO); ui.rect(LX + LW - 28, LY + 22 + top, 8, vis, new double[] { 20, 12, 6 }, 170); ui.rect(LX + LW - 28, by, 8, bh, Ui.BRASS_HI, 240); } }

  void crewList(double wheel) {
    ui.text(LX + 26, LY + 24, 14, "Sailors looking for work. Hired sailors wait in the tavern.", Ui.CREAM, false);
    if (btn(LX + LW - 176, LY + 20, 144, 32, "NEW CROWD", OAK, false, 13)) { Shop.refreshRecruits(); sel = -1; say("A new crowd gathers on the quay."); }
    List<Shop.Recruit> L = Shop.recruits; if (sel >= L.size()) sel = -1;
    if (L.isEmpty()) ui.text(LX + LW / 2, LY + 220, 18, "Nobody is looking for work. Ask for a new crowd.", new double[] { 255, 224, 150 }, true);
    for (int i = 0; i < L.size(); i++) {
      double y = LY + 62 + i * 56; if (y + 52 > LY + LH - 20) break; Shop.Recruit c = L.get(i); Roster.Sailor s = c.s;
      boolean hot = over(LX + 22, y, LW - 60, 52); ui.plate(LX + 22, y, LW - 60, 52, OAK, i == sel, hot, hot && down); if (hot && pressed) sel = i;
      ui.text(LX + 34, y + 6, 15, s.name, Ui.CREAM, false); ui.text(LX + 34, y + 28, 12, s.rank(), DIM, false);
      ui.gauge(LX + 204, y + 10, 90, 9, s.skill(), new double[] { 220, 170, 50 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1); ui.text(LX + 204, y + 28, 11, "skill " + Math.round(s.skill() * 100) + "%", DIM, false);
      ui.text(LX + 344, y + 8, 14, c.price + " gold", GOLD, false);
      if (btn(LX + 440, y + 6, 126, 40, "HIRE", GREEN, false, 15)) { say(Shop.hire(c)); sel = -1; changed.run(); break; }
    }
  }

  /** captured ships: keep one whole (it goes to the shipyard's gallery), strip its guns into the hold, or sell it */
  public java.util.function.BiConsumer<String, String> keep;
  void prizeList() {
    List<Roster.Prize> L = Roster.R.prizes; if (sel >= L.size()) sel = -1;
    ui.text(LX + 26, LY + 24, 14, "Ships taken in battle. Keep one, strip its guns, or sell it for parts.", Ui.CREAM, false);
    if (L.isEmpty()) { ui.text(LX + LW / 2, LY + 220, 18, "No prizes yet. Beat a crew, board the ship and it is yours.", new double[] { 255, 224, 150 }, true); return; }
    for (int i = 0; i < L.size(); i++) {
      double y = LY + 52 + i * 62; if (y + 58 > LY + LH - 20) break; Roster.Prize z = L.get(i);
      boolean hot = over(LX + 22, y, LW - 60, 58); ui.plate(LX + 22, y, LW - 60, 58, OAK, i == sel, hot, hot && down); if (hot && pressed) sel = i;
      ui.text(LX + 34, y + 6, 15, z.name, Ui.CREAM, false); ui.text(LX + 34, y + 30, 12, z.gunTypes.length + " guns  hull " + Math.round(z.hull * 100) + "%  worth " + Math.round(Shop.market.sell * (z.hullValue() + z.gunValue())) + " gold", DIM, false);
      if (btn(LX + 300, y + 8, 84, 42, "KEEP", GREEN, false, 13)) { if (keep != null) keep.accept(z.name, z.json); L.remove(i); Roster.R.dirty = true; say("'" + z.name + "' joins your ships in the shipyard."); sel = -1; changed.run(); break; }
      boolean hg = z.gunTypes.length > 0; if (btn(LX + 388, y + 8, 84, 42, "GUNS", hg ? OAK : new double[] { 70, 60, 50 }, false, 13) && hg) { for (int t : z.gunTypes) inv.cannons[t]++; say(z.gunTypes.length + " guns go to your stores."); z.gunTypes = new int[0]; Roster.R.dirty = true; changed.run(); }
      if (btn(LX + 476, y + 8, 84, 42, "SELL", RED, false, 13)) { long got = Math.round(Shop.market.sell * (z.hullValue() + z.gunValue())); Shop.earnPublic(got); L.remove(i); Roster.R.dirty = true; say("Sold '" + z.name + "' for " + got + " gold" + (Shop.INFINITE ? " (no gold kept while testing)" : "") + "."); sel = -1; changed.run(); break; }
    }
  }

  void detail() {
    double x = RX + 20, y = LY + 16;
    if (tab == Shop.PRIZES) {
      List<Roster.Prize> L = Roster.R.prizes; if (sel < 0 || sel >= L.size()) { ui.text(RX + RW / 2, LY + 200, 16, "Choose a prize.", new double[] { 255, 224, 150 }, true); return; }
      Roster.Prize z = L.get(sel); ui.text(x, y, 20, z.name, GOLD, false);
      ui.text(x, y + 40, 13, "hull and fittings: " + Math.round(Shop.market.sell * z.hullValue()) + " gold", Ui.CREAM, false); ui.text(x, y + 62, 13, "guns (" + z.gunTypes.length + "): " + Math.round(Shop.market.sell * z.gunValue()) + " gold", Ui.CREAM, false);
      ui.text(x, y + 96, 12, "KEEP: the ship goes to the shipyard gallery,", DIM, false); ui.text(x, y + 112, 12, "guns and all, ready to sail or refit.", DIM, false);
      ui.text(x, y + 136, 12, "GUNS: its guns go to your stores (the ship is", DIM, false); ui.text(x, y + 152, 12, "worth less without them).  SELL: everything.", DIM, false); return;
    }
    if (tab == Shop.CREW) {
      if (sel < 0 || sel >= Shop.recruits.size()) { ui.text(RX + RW / 2, LY + 200, 16, "Choose a sailor.", new double[] { 255, 224, 150 }, true); return; }
      Shop.Recruit c = Shop.recruits.get(sel); Roster.Sailor s = c.s; ui.text(x, y, 20, s.name, GOLD, false); ui.text(x, y + 30, 14, s.rank(), Ui.CREAM, false);
      ui.text(x, y + 56, 12, "drowning chance each minute in the water: " + Math.round(Roster.drownChance(s.skill()) * 100) + "%", DIM, false); ui.text(x, y + 76, 12, "price " + c.price + " gold", DIM, false);
      ui.text(x, y + 104, 12, "Arm him on the CREW & TAVERN screen,", DIM, false); ui.text(x, y + 120, 12, "with weapons bought in HANDHELD ARMS.", DIM, false); return;
    }
    List<Shop.Item> L = visible();
    if (sel < 0 || sel >= L.size()) { ui.text(RX + RW / 2, LY + 200, 16, L.isEmpty() ? "" : "Choose a ware.", new double[] { 255, 224, 150 }, true); return; }
    Shop.Item it = L.get(sel); boolean fire = it.tab == Shop.FIRE; if (fire) { String[] nm = wrap(it.name, 30); ui.text(x, y - 4, 15, nm[0], GOLD, false); if (!nm[1].isEmpty()) ui.text(x, y + 14, 15, nm[1], GOLD, false); y += 14; } else ui.text(x, y, 20, it.name, GOLD, false); pic(it, x, y + 34, RW - 40, 90);
    if (fire && it.line2.contains("   reload")) { int c = it.line2.indexOf("   reload"); ui.text(x, y + 140, 12, it.line1, Ui.CREAM, false); ui.text(x, y + 158, 12, it.line2.substring(0, c), Ui.CREAM, false); ui.text(x, y + 174, 12, it.line2.substring(c + 3), Ui.CREAM, false); if (it.line3 != null) ui.text(x, y + 192, 12, it.line3, DIM, false); y += 14; }
    else {
    ui.text(x, y + 140, 12, it.line1, Ui.CREAM, false); ui.text(x, y + 160, 12, it.line2, Ui.CREAM, false); if (it.line3 != null && !it.line3.isEmpty()) ui.text(x, y + 180, 12, it.line3, DIM, false); }
    double ny = y + 220;
    if (it.line4 != null && !it.line4.isEmpty()) { ui.rect(x, y + 198, RW - 40, 1, Ui.BRASS, 120); String[] words = it.line4.split(" "); StringBuilder ln = new StringBuilder(); int rows = 0; double yy = y + 204;
      for (String w : words) { String t = ln.length() == 0 ? w : ln + " " + w; if (Ui.textWidth(t, 11) > RW - 44 && ln.length() > 0) { if (rows < 4) ui.text(x, yy + rows * 14, 11, ln.toString(), new double[] { 255, 190, 140 }, false); rows++; ln = new StringBuilder(w); } else ln = new StringBuilder(t); }
      if (rows < 4 && ln.length() > 0) { ui.text(x, yy + rows * 14, 11, ln.toString(), new double[] { 255, 190, 140 }, false); rows++; } ny = yy + Math.min(rows, 4) * 14 + 12; }
    ui.text(x, ny, 14, "price " + it.price() + " gold   -   sells back for " + it.sellPrice(), GOLD, false); ui.text(x, ny + 24, 14, "you have " + Shop.owned(it, inv), Ui.CREAM, false);
  }
}
