package cp.app;

import cp.*;
import java.util.*;

/** The enemy picker of the sandbox's fort battle (the fort itself is built in the fort yard, the shipyard's editor with a fort's rules: cp.yard.YardFort); the picker shows a card for each enemy ship type with its picture and history, and lets you set how far each one lies. */
final class FortScreen {
  final Menus M; Fort fort = Fort.sample(); String tool = "select"; int selK = -1, sel = -1;        // selK: 0 wall, 1 tower, 2 gun, 3 gate
  double dragX = Double.NaN; boolean prevDown; int gunType = 5, gunDir = 1; double newWallH = 90, newTowerW = 280, camX = 0; int newFloors = 2; String note = "";
  double S = 0.3; Design design; String sig = "";
  static final double CX = 480, SEAY = 520, CV_X = 24, CV_Y = 118, CV_W = 912, CV_H = 520;
  static final String FILE = "CannonPool_fort.json";
  FortScreen(Menus m) { M = m; load(false); }

  double sx(double x) { return CX + (x - camX) * S; } double sy(double y) { return SEAY + y * S; } double wx(double px) { return (px - CX) / S + camX; } double wy(double py) { return (py - SEAY) / S; }
  void save() { try { com.badlogic.gdx.Gdx.files.external(FILE).writeString(fort.toJson(), false, "UTF-8"); note = "Fort saved"; } catch (RuntimeException e) { note = "Could not save"; } }
  void load(boolean say) { try { com.badlogic.gdx.files.FileHandle f = com.badlogic.gdx.Gdx.files.external(FILE); if (f.exists()) { Fort r = Fort.fromJson(f.readString("UTF-8")); if (r != null) { fort = r; if (say) note = "Fort loaded"; } } } catch (RuntimeException e) { /* no file */ } }

  // ======================================================================= the enemy picker
  final List<EnemyCatalog.Card> cards = EnemyCatalog.load(); int cardSel = 0; double listOff; final ArrayList<String> chosen = new ArrayList<>(); final ArrayList<Double> dists = new ArrayList<>(); int distSel = -1;
  void pickerInit() { if (cardSel >= cards.size()) cardSel = 0; }
  void picker() {
    Ui ui = M.ui; M.title("Who attacks the fort?", "pick the enemy ships from the cards   -   add as many as you like and set how far each one lies from the fort");
    double LX = 24, LY = 118, LW = 330, LH = 520, rowH = 62;
    ui.panel(LX, LY, LW, LH, 255); ui.text(LX + LW / 2, LY + 20, 14, "ENEMY SHIPS  (" + cards.size() + ")", Ui.BRASS_HI, true);
    double lt = LY + 42, lb = LY + LH - 12, vis = lb - lt, total = cards.size() * rowH, maxO = Math.max(0, total - vis);
    if (M.over(LX, LY, LW, LH)) listOff += Math.signum(M.wheel) * 46; listOff = Math.max(0, Math.min(maxO, listOff));
    for (int i = 0; i < cards.size(); i++) { double y = lt + i * rowH - listOff; if (y < lt - 1 || y + rowH - 4 > lb + 1) continue; EnemyCatalog.Card c = cards.get(i);
      boolean on = i == cardSel, hot = M.over(LX + 10, y, LW - 20, rowH - 4); ui.plate(LX + 10, y, LW - 20, rowH - 4, M.OAK, on, hot, false);
      portrait(c, LX + 16, y + 4, 78, rowH - 12); ui.text(LX + 102, y + 8, 15, Ui.clip(c.name, 15, LW - 130), Ui.CREAM, false); ui.text(LX + 102, y + 30, 12, Ui.clip(c.kind + "  -  " + c.era, 12, LW - 130), M.DIM, false);
      if (hot && M.pressed) cardSel = i; }
    // the detail card
    double DX = 366, DW = 520; ui.panel(DX, LY, DW, LH, 255);
    if (!cards.isEmpty()) { EnemyCatalog.Card c = cards.get(Math.min(cardSel, cards.size() - 1)); portrait(c, DX + 14, LY + 14, DW - 28, 230);
      ui.text(DX + DW / 2, LY + 254, 24, c.name, M.GOLD, true); ui.text(DX + DW / 2, LY + 284, 14, c.kind + "   -   " + c.era, M.SUB, true);
      double ty = LY + 312; for (String ln : EnemyCatalog.wrap(c.history, 13, DW - 40)) { if (ty > LY + LH - 66) break; ui.text(DX + 20, ty, 13, ln, Ui.CREAM, false); ty += 17; }
      if (M.btn(DX + DW / 2 - 110, LY + LH - 54, 220, 42, "Add to the fight  +", M.GREEN, false, 17)) { if (chosen.size() < 8) { chosen.add(c.id); dists.add(1500.0 + 350 * chosen.size()); distSel = chosen.size() - 1; } } }
    // the chosen enemies and their distances
    double RX = 898, RW = 358; ui.panel(RX, LY, RW, LH, 255); ui.text(RX + RW / 2, LY + 20, 14, "IN THE FIGHT  (" + chosen.size() + ")", Ui.BRASS_HI, true);
    double y = LY + 44; for (int i = 0; i < chosen.size(); i++) { EnemyCatalog.Card c = byId(chosen.get(i)); if (c == null) continue; boolean on = i == distSel; ui.plate(RX + 10, y, RW - 20, 66, M.OAK, on, M.over(RX + 10, y, RW - 20, 66), false);
      if (M.over(RX + 10, y, RW - 90, 66) && M.pressed) distSel = i; ui.text(RX + 20, y + 4, 14, Ui.clip(c.name, 14, RW - 120), Ui.CREAM, false); ui.text(RX + 20, y + 22, 12, (int) (double) dists.get(i) + " px from the fort", M.DIM, false);
      if (M.btn(RX + 20, y + 42, 56, 20, "-", M.OAK, false, 13)) dists.set(i, Math.max(500, dists.get(i) - 100)); if (M.btn(RX + 80, y + 42, 56, 20, "+", M.OAK, false, 13)) dists.set(i, Math.min(18000, dists.get(i) + 100));
      if (M.btn(RX + RW - 78, y + 8, 60, 28, "remove", M.RED, false, 11)) { chosen.remove(i); dists.remove(i); distSel = -1; break; } y += 72; }
    if (chosen.isEmpty()) ui.text(RX + RW / 2, LY + 120, 13, "add at least one ship", M.DIM, true);
    double yb = 650; if (M.btn(24, yb, 140, 44, "Back", M.OAK, false, 18)) { M.go(Menus.Screen.FORT); return; }
    if (M.btn(176, yb, 260, 44, "Attack from: " + new String[] { "the right", "the left", "both sides" }[fort.attack], M.OAK, false, 16)) { fort.attack = (fort.attack + 1) % 3; save(); }
    if (M.btn(1010, yb, 250, 44, "Start the battle", M.GREEN, false, 20)) { if (chosen.isEmpty()) note = "Add at least one enemy ship"; else { double[] d = new double[dists.size()]; for (int i = 0; i < d.length; i++) d[i] = dists.get(i); ArrayList<String> src = new ArrayList<>(); for (String id : chosen) { EnemyCatalog.Card c = byId(id); if (c != null) src.add(c.source); } M.host.fortBattle(fort, src, d); } }
    ui.text(640, yb + 12, 14, note, M.GOLD, true);
  }
  EnemyCatalog.Card byId(String id) { for (EnemyCatalog.Card c : cards) if (c.id.equals(id)) return c; return null; }
  /** the picture of a card: its own art, else the ship's thumbnail */
  void portrait(EnemyCatalog.Card c, double x, double y, double w, double h) {
    Ui ui = M.ui; ui.rect(x - 1, y - 1, w + 2, h + 2, Ui.EDGE, 255); ui.rect(x, y, w, h, new double[] { 18, 52, 84 }, 255);
    String key = cp.draw.Art.tex("enemy:" + c.id) != null ? "enemy:" + c.id : M.host.foeThumb(c.source); if (key == null) return;
    cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) return; double s = Math.min(w / T.w, h / T.h), iw = T.w * s, ih = T.h * s; ui.image(key, x + (w - iw) / 2, y + (h - ih) / 2, iw, ih, 255);
  }
}
