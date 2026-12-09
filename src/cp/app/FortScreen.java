package cp.app;

import cp.*;
import java.util.*;

/** The fort editor and the enemy picker of the sandbox's fort battle: two menu screens driven by Menus. The editor is its own small tool (an island, walls, towers, guns, a garrison); the picker shows a card for each enemy ship type with its picture and history, and lets you set how far each one lies. */
final class FortScreen {
  final Menus M; Fort fort = Fort.sample(); String tool = "select"; int selK = -1, sel = -1;        // selK: 0 wall, 1 tower, 2 gun
  double dragX = Double.NaN; boolean prevDown; int gunType = 3, gunDir = 1; double newWallH = 90, newWallT = 38, newTowerW = 130, newTowerH = 200; String note = "";
  static final double CX = 480, SEAY = 470, S = 0.3, CV_X = 24, CV_Y = 118, CV_W = 912, CV_H = 520;
  static final String FILE = "CannonPool_fort.json";
  FortScreen(Menus m) { M = m; load(false); }

  double sx(double x) { return CX + x * S; } double sy(double y) { return SEAY + y * S; } double wx(double px) { return (px - CX) / S; } double wy(double py) { return (py - SEAY) / S; }
  void save() { try { com.badlogic.gdx.Gdx.files.external(FILE).writeString(fort.toJson(), false, "UTF-8"); note = "Fort saved"; } catch (RuntimeException e) { note = "Could not save"; } }
  void load(boolean say) { try { com.badlogic.gdx.files.FileHandle f = com.badlogic.gdx.Gdx.files.external(FILE); if (f.exists()) { Fort r = Fort.fromJson(f.readString("UTF-8")); if (r != null) { fort = r; if (say) note = "Fort loaded"; } } } catch (RuntimeException e) { /* no file */ } }

  // ======================================================================= the editor
  void editor() {
    Ui ui = M.ui; M.title("Fort editor", "build the island fort: walls, towers, guns and a garrison   -   then choose who attacks it");
    // the canvas
    ui.rect(CV_X - 2, CV_Y - 2, CV_W + 4, CV_H + 4, Ui.EDGE, 255); ui.rect(CV_X, CV_Y, CV_W, SEAY - CV_Y, new double[] { 112, 168, 214 }, 255); ui.rect(CV_X, SEAY, CV_W, CV_Y + CV_H - SEAY, new double[] { 30, 92, 150 }, 255);
    double W = fort.islandW / 2, top = fort.top(), dep = Math.min(fort.islandDepth, 520);
    ui.rects.fill(new double[][] { { sx(-W - 260), sy(dep) }, { sx(-W), sy(0) }, { sx(-W + 260), sy(top) }, { sx(W - 260), sy(top) }, { sx(W), sy(0) }, { sx(W + 260), sy(dep) } }, 100, 94, 82, 255);
    ui.rects.fill(new double[][] { { sx(-W + 260), sy(top) }, { sx(W - 260), sy(top) }, { sx(W - 260), sy(top) + 5 }, { sx(-W + 260), sy(top) + 5 } }, 74, 120, 64, 255);
    for (int i = 0; i < fort.walls.size(); i++) { Fort.Wall w = fort.walls.get(i); box(Math.min(w.x0, w.x1), top - w.h, Math.max(w.x0, w.x1), top, 156, 150, 140, selK == 0 && sel == i); }
    for (int i = 0; i < fort.towers.size(); i++) { Fort.Tower t = fort.towers.get(i); box(t.x - t.w / 2, top - t.h, t.x + t.w / 2, top, 170, 164, 154, selK == 1 && sel == i);
      if (t.roof) ui.rects.fill(new double[][] { { sx(t.x - t.w / 2 - 10), sy(top - t.h) }, { sx(t.x + t.w / 2 + 10), sy(top - t.h) }, { sx(t.x), sy(top - t.h - t.w * 0.55) } }, 138, 70, 50, 255); }
    for (int i = 0; i < fort.guns.size(); i++) { Fort.Gun g = fort.guns.get(i); double x = sx(g.x), y = sy(g.y); boolean on = selK == 2 && sel == i; ui.line(x - 6 * g.dir, y - 3, x + 18 * g.dir, y - 6, 4, on ? new double[] { 255, 224, 120 } : new double[] { 40, 40, 44 }, 255); ui.circle(x, y - 3, 4, new double[] { 60, 50, 40 }, 255); }
    ui.text(CV_X + 8, CV_Y + 6, 12, "sea level", new double[] { 20, 60, 100 }, false);
    // the tools
    double bx = 950, by = 124, bw = 150, bh = 34, gp = 4;
    String[] tools = { "select", "wall", "tower", "gun", "delete" }; String[] tl = { "Select", "Wall (drag)", "Tower (click)", "Gun (click)", "Delete" };
    for (int i = 0; i < tools.length; i++) if (M.btn(bx, by + i * (bh + gp), bw, bh, tl[i], M.OAK, tool.equals(tools[i]), 15)) { tool = tools[i]; }
    double ry = by + 5 * (bh + gp) + 6;
    if (M.btn(bx, ry, 72, bh, "Island -", M.OAK, false, 13)) { fort.islandW = Math.max(900, fort.islandW - 100); } if (M.btn(bx + 78, ry, 72, bh, "Island +", M.OAK, false, 13)) { fort.islandW = Math.min(3000, fort.islandW + 100); }
    ry += bh + gp; if (M.btn(bx, ry, 72, bh, "Lower", M.OAK, false, 13)) { fort.islandH = Math.max(80, fort.islandH - 20); } if (M.btn(bx + 78, ry, 72, bh, "Higher", M.OAK, false, 13)) { fort.islandH = Math.min(420, fort.islandH + 20); }
    ry += bh + gp; if (M.btn(bx, ry, 72, bh, "Crew -", M.OAK, false, 13)) { fort.garrison = Math.max(0, fort.garrison - 4); } if (M.btn(bx + 78, ry, 72, bh, "Crew +", M.OAK, false, 13)) { fort.garrison = Math.min(400, fort.garrison + 4); }
    ui.text(bx + 75, ry + bh + 14, 12, "crew " + (int) fort.garrison + " (" + String.format(Locale.ROOT, "%.0f%%", 100 * Game.garrisonKFor((int) fort.garrison, fort.guns.size())) + " gun rate)", M.SUB, true);
    // the properties of what is selected / what is placed next
    double px = 1112, py = 124, pw = 150; ui.panel(px - 6, py - 6, pw + 12, 420, 255); ui.text(px + pw / 2, py + 4, 14, "PROPERTIES", Ui.BRASS_HI, true); double y = py + 30;
    if (selK == 0 && sel >= 0 && sel < fort.walls.size()) { Fort.Wall w = fort.walls.get(sel); ui.text(px + pw / 2, y, 13, "wall  h " + (int) w.h + "  t " + (int) w.t, M.SUB, true); y += 22;
      if (M.btn(px, y, 72, 30, "Taller", M.OAK, false, 13)) w.h = Math.min(320, w.h + 10); if (M.btn(px + 78, y, 72, 30, "Shorter", M.OAK, false, 13)) w.h = Math.max(30, w.h - 10); y += 34;
      if (M.btn(px, y, 72, 30, "Thicker", M.OAK, false, 13)) w.t = Math.min(120, w.t + 4); if (M.btn(px + 78, y, 72, 30, "Thinner", M.OAK, false, 13)) w.t = Math.max(12, w.t - 4); y += 34;
      if (M.btn(px, y, 72, 30, "< move", M.OAK, false, 13)) { w.x0 -= 20; w.x1 -= 20; } if (M.btn(px + 78, y, 72, 30, "move >", M.OAK, false, 13)) { w.x0 += 20; w.x1 += 20; } y += 34;
      if (M.btn(px, y, 72, 30, "Longer", M.OAK, false, 13)) { if (w.x1 >= w.x0) w.x1 += 20; else w.x0 += 20; } if (M.btn(px + 78, y, 72, 30, "Shorter", M.OAK, false, 13)) { if (Math.abs(w.x1 - w.x0) > 60) { if (w.x1 >= w.x0) w.x1 -= 20; else w.x0 -= 20; } } y += 34;
    } else if (selK == 1 && sel >= 0 && sel < fort.towers.size()) { Fort.Tower t = fort.towers.get(sel); ui.text(px + pw / 2, y, 13, "tower  w " + (int) t.w + "  h " + (int) t.h, M.SUB, true); y += 22;
      if (M.btn(px, y, 72, 30, "Taller", M.OAK, false, 13)) t.h = Math.min(420, t.h + 10); if (M.btn(px + 78, y, 72, 30, "Shorter", M.OAK, false, 13)) t.h = Math.max(60, t.h - 10); y += 34;
      if (M.btn(px, y, 72, 30, "Wider", M.OAK, false, 13)) t.w = Math.min(320, t.w + 10); if (M.btn(px + 78, y, 72, 30, "Thinner", M.OAK, false, 13)) t.w = Math.max(60, t.w - 10); y += 34;
      if (M.btn(px, y, 72, 30, "< move", M.OAK, false, 13)) t.x -= 20; if (M.btn(px + 78, y, 72, 30, "move >", M.OAK, false, 13)) t.x += 20; y += 34;
      if (M.btn(px, y, 150, 30, t.roof ? "Roof: on" : "Roof: off", M.OAK, t.roof, 13)) t.roof = !t.roof; y += 34;
    } else if (selK == 2 && sel >= 0 && sel < fort.guns.size()) { Fort.Gun g = fort.guns.get(sel); ui.text(px + pw / 2, y, 13, "gun", M.SUB, true); y += 22; gunInfo(px, y, pw, g.type); y += 56;
      if (M.btn(px, y, 72, 30, "< type", M.OAK, false, 13)) g.type = nextGun(g.type, -1); if (M.btn(px + 78, y, 72, 30, "type >", M.OAK, false, 13)) g.type = nextGun(g.type, 1); y += 34;
      if (M.btn(px, y, 150, 30, g.dir > 0 ? "Faces: right" : "Faces: left", M.OAK, false, 13)) g.dir = -g.dir; y += 34;
    } else if (tool.equals("gun")) { ui.text(px + pw / 2, y, 13, "next gun", M.SUB, true); y += 22; gunInfo(px, y, pw, gunType); y += 56;
      if (M.btn(px, y, 72, 30, "< type", M.OAK, false, 13)) gunType = nextGun(gunType, -1); if (M.btn(px + 78, y, 72, 30, "type >", M.OAK, false, 13)) gunType = nextGun(gunType, 1); y += 34;
      if (M.btn(px, y, 150, 30, gunDir > 0 ? "Faces: right" : "Faces: left", M.OAK, false, 13)) gunDir = -gunDir; y += 34;
    } else if (tool.equals("wall")) { ui.text(px + pw / 2, y, 13, "next wall  h " + (int) newWallH + "  t " + (int) newWallT, M.SUB, true); y += 22;
      if (M.btn(px, y, 72, 30, "Taller", M.OAK, false, 13)) newWallH = Math.min(320, newWallH + 10); if (M.btn(px + 78, y, 72, 30, "Shorter", M.OAK, false, 13)) newWallH = Math.max(30, newWallH - 10); y += 34;
      if (M.btn(px, y, 72, 30, "Thicker", M.OAK, false, 13)) newWallT = Math.min(120, newWallT + 4); if (M.btn(px + 78, y, 72, 30, "Thinner", M.OAK, false, 13)) newWallT = Math.max(12, newWallT - 4); y += 34;
    } else if (tool.equals("tower")) { ui.text(px + pw / 2, y, 13, "next tower  w " + (int) newTowerW + "  h " + (int) newTowerH, M.SUB, true); y += 22;
      if (M.btn(px, y, 72, 30, "Taller", M.OAK, false, 13)) newTowerH = Math.min(420, newTowerH + 10); if (M.btn(px + 78, y, 72, 30, "Shorter", M.OAK, false, 13)) newTowerH = Math.max(60, newTowerH - 10); y += 34;
      if (M.btn(px, y, 72, 30, "Wider", M.OAK, false, 13)) newTowerW = Math.min(320, newTowerW + 10); if (M.btn(px + 78, y, 72, 30, "Thinner", M.OAK, false, 13)) newTowerW = Math.max(60, newTowerW - 10); y += 34;
    } else ui.text(px + pw / 2, y, 12, "pick a tool, or click a part to select it", M.DIM, true);
    // the bottom row
    double yb = 650; if (M.btn(24, yb, 140, 44, "Back", M.OAK, false, 18)) { M.go(Menus.Screen.SBMODE); return; }
    if (M.btn(176, yb, 120, 44, "Save", M.OAK, false, 18)) save(); if (M.btn(308, yb, 120, 44, "Load", M.OAK, false, 18)) load(true); if (M.btn(440, yb, 160, 44, "Sample fort", M.OAK, false, 16)) { fort = Fort.sample(); sel = -1; note = "Sample fort"; }
    if (M.btn(1010, yb, 250, 44, "Choose the enemy  >", M.GREEN, false, 18)) { if (fort.guns.isEmpty()) note = "Put at least one gun on the fort first"; else { save(); pickerInit(); M.go(Menus.Screen.FORTFOES); return; } }
    ui.text(700, yb + 12, 14, note, M.GOLD, true);
    canvasInput();
  }
  void box(double x0, double y0, double x1, double y1, double r, double g, double b, boolean on) {
    M.ui.rects.fill(new double[][] { { sx(x0), sy(y0) }, { sx(x1), sy(y0) }, { sx(x1), sy(y1) }, { sx(x0), sy(y1) } }, r, g, b, 255);
    if (on) { M.ui.line(sx(x0), sy(y0), sx(x1), sy(y0), 2, new double[] { 255, 224, 120 }, 255); M.ui.line(sx(x1), sy(y0), sx(x1), sy(y1), 2, new double[] { 255, 224, 120 }, 255); M.ui.line(sx(x1), sy(y1), sx(x0), sy(y1), 2, new double[] { 255, 224, 120 }, 255); M.ui.line(sx(x0), sy(y1), sx(x0), sy(y0), 2, new double[] { 255, 224, 120 }, 255); }
  }
  int nextGun(int t, int d) { int n = Data.CANNONS.length; for (int k = 1; k <= n; k++) { int i = ((t + d * k) % n + n) % n; if (Data.CANNONS[i] != null) return i; } return t; }
  void gunInfo(double x, double y, double w, int type) { Data.Cannon c = type >= 0 && type < Data.CANNONS.length ? Data.CANNONS[type] : null; if (c == null) return; M.ui.text(x + w / 2, y, 13, Ui.clip(c.name, 13, w), Ui.CREAM, true); M.ui.text(x + w / 2, y + 18, 11, String.format(Locale.ROOT, "mass %.0f t  reload %.0f s", c.mass * 100, c.reload), M.DIM, true); }
  boolean inCanvas() { return Ui.in(M.mx, M.my, CV_X, CV_Y, CV_W, CV_H); }
  void canvasInput() {
    boolean rel = prevDown && !M.down; prevDown = M.down; double x = Math.round(wx(M.mx) / 10) * 10, y = wy(M.my); double top = fort.top(), W = fort.islandW / 2 - 260;
    if (tool.equals("wall")) { if (M.pressed && inCanvas()) dragX = x; if (!Double.isNaN(dragX) && M.down) { double a = Math.min(dragX, x), b = Math.max(dragX, x); box(a, top - newWallH, b, top, 156, 150, 140, true); } if (rel && !Double.isNaN(dragX)) { double a = Math.max(-W, Math.min(dragX, x)), b = Math.min(W, Math.max(dragX, x)); dragX = Double.NaN; if (b - a >= 40) { fort.walls.add(new Fort.Wall(a, b, newWallH, newWallT)); selK = 0; sel = fort.walls.size() - 1; } } return; }
    if (!M.pressed || !inCanvas()) return;
    if (tool.equals("tower")) { if (Math.abs(x) <= W + 60) { fort.towers.add(new Fort.Tower(x, newTowerW, newTowerH)); selK = 1; sel = fort.towers.size() - 1; } return; }
    if (tool.equals("gun")) { if (Math.abs(x) <= W + 60) { fort.guns.add(new Fort.Gun(x, fort.topAt(x), gunType, gunDir)); selK = 2; sel = fort.guns.size() - 1; } return; }
    int bk = -1, bi = -1; double bd = 1e9; double wxm = wx(M.mx), wym = wy(M.my);
    for (int i = 0; i < fort.guns.size(); i++) { Fort.Gun g = fort.guns.get(i); double d = Math.hypot(g.x - wxm, g.y - wym); if (d < 40 && d < bd) { bd = d; bk = 2; bi = i; } }
    if (bk < 0) for (int i = 0; i < fort.towers.size(); i++) { Fort.Tower t = fort.towers.get(i); if (Math.abs(wxm - t.x) <= t.w / 2 && wym >= top - t.h - (t.roof ? t.w * 0.55 : 0) && wym <= top) { bk = 1; bi = i; } }
    if (bk < 0) for (int i = 0; i < fort.walls.size(); i++) { Fort.Wall w = fort.walls.get(i); if (wxm >= Math.min(w.x0, w.x1) && wxm <= Math.max(w.x0, w.x1) && wym >= top - w.h && wym <= top) { bk = 0; bi = i; } }
    if (tool.equals("delete")) { if (bk == 0) fort.walls.remove(bi); else if (bk == 1) fort.towers.remove(bi); else if (bk == 2) fort.guns.remove(bi); selK = -1; sel = -1; return; }
    selK = bk; sel = bi;
  }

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
