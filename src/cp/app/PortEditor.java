package cp.app;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.draw.Art;
import cp.port.*;
import java.util.*;
import java.util.function.IntPredicate;

/** The port editor (F4 in a port): every piece of the harbour is a box you click, drag, resize with the eight handles, restack, copy, delete and save. Textured pieces can be 9-patches
 *  (margins L R T B in picture pixels, kept at scale k). The saved file (~/CannonPool_port_<id>.json, also res/art/ports/layout_<id>.json when run from the project) is what the game then draws. */
public final class PortEditor {
  final PortScreen ps; public boolean active; public int sel = -1; int handle = -1, margin = 0, pal = 0, drag; double dx0, dy0, ox, oy, ow, oh, panX; String msg = ""; double msgT; boolean snap = true, bakeAsk; double bakeT;
  public PortLayout.Piece pending; final ArrayDeque<String> undo = new ArrayDeque<>(); String dragSnap;
  static final double[] GOLD = { 255, 232, 156 }, GREY = { 90, 90, 90 }, CREAM = Ui.CREAM;
  static final double GRID = 10;
  static final String[] LABELS = { "Shop", "Tavern", "Warehouse", "Shipyard", "Harbourmaster", "Customs House", "Chandler", "Inn", "Bank", "Chapel", "Blacksmith" }, ACTIONS = { "", "shop", "crew", "hold", "yard", "smith" };
  static final double[][] COLS = { { 255, 255, 255 }, { 70, 62, 56 }, { 176, 164, 148 }, { 96, 84, 74 }, { 150, 70, 50 }, { 90, 120, 70 }, { 40, 34, 30 }, { 0, 0, 0 } };
  final ArrayList<String> items = new ArrayList<>();
  public PortEditor(PortScreen ps) { this.ps = ps; }
  PortLayout.Piece typing; double lastMx = 640, lastMy = 300;
  /** a typed character for a key press (letters, digits, a few marks), or 0 */
  static char chr(int key, boolean shift) {
    if (key >= Input.Keys.A && key <= Input.Keys.Z) { char c = (char) ('a' + key - Input.Keys.A); return shift ? Character.toUpperCase(c) : c; }
    if (key >= Input.Keys.NUM_0 && key <= Input.Keys.NUM_9) { char c = (char) ('0' + key - Input.Keys.NUM_0); return shift ? ")!@#$%^&*(".charAt(key - Input.Keys.NUM_0) : c; }
    switch (key) { case Input.Keys.SPACE: return ' '; case Input.Keys.COMMA: return ','; case Input.Keys.PERIOD: return shift ? ':' : '.'; case Input.Keys.MINUS: return shift ? '_' : '-'; case Input.Keys.SLASH: return shift ? '?' : '/'; case Input.Keys.APOSTROPHE: return '\''; case Input.Keys.SEMICOLON: return shift ? ':' : ';'; case Input.Keys.EQUALS: return shift ? '+' : '='; default: return 0; }
  }
  void typeKey(int key, boolean shift) {
    PortLayout.Piece n = typing; if (key == Input.Keys.ENTER || key == Input.Keys.ESCAPE || key == Input.Keys.NUMPAD_ENTER) { typing = null; if (n.label.isEmpty()) { L().pieces.remove(n); sel = -1; } return; }
    if (key == Input.Keys.BACKSPACE && !n.label.isEmpty()) n.label = n.label.substring(0, n.label.length() - 1); else { char c = chr(key, shift); if (c != 0 && n.label.length() < 90) n.label += c; }
    n.w = Math.max(60, Ui.textWidth(n.label, 14) + 16);
  }
  public void reset() { sel = -1; pending = null; undo.clear(); }
  PortLayout L() { return ps.layout; }

  void loadItems() {
    if (!items.isEmpty()) return; items.addAll(Arrays.asList("#rect", "#gable", "#railing", "#label", "#smoke", "#lighthouse", "#stocks"));
    try { ArrayList<String> o = new ArrayList<>(); for (JsonValue j = new JsonReader().parse(Art.text("ports/ports.json")).get("items").child; j != null; j = j.next) { String id = j.getString("id"); if (!id.startsWith("S_") && !id.startsWith("L_") || true) o.add(id); } Collections.sort(o); items.addAll(o); } catch (RuntimeException e) { }
  }
  void say(String s) { msg = s; msgT = 4; }
  void push() { if (L() == null) return; undo.push(L().toJson()); while (undo.size() > 40) undo.removeLast(); }
  public void toggle() {
    active = !active; if (active) { loadItems(); if (ps.layout == null) { ps.layout = PortLayout.bake(ps.def, ps.gen); say("Baked the town into pieces: now you can edit everything"); } } else { sel = -1; pending = null; }
  }

  // ---- coordinates: the piece boxes on screen
  public double[] box(PortLayout.Piece p) { return new double[] { ps.sx(p.x), PortScreen.sy(p.y + p.h), ps.sx(p.x + p.w), PortScreen.sy(p.y) }; }
  double wx(double mx) { return mx + ps.camX; } double wh(double my) { return PortScreen.SEA - my; }
  double sn(double v) { return snap ? Math.round(v / GRID) * GRID : v; }
  int order(PortLayout.Piece p) { return p.layer; }
  /** the topmost piece under the pointer: front layers first, later pieces first */
  public int pick(double mx, double my) {
    for (int ly = 4; ly >= 0; ly--) for (int i = L().pieces.size() - 1; i >= 0; i--) { PortLayout.Piece p = L().pieces.get(i); if (p.layer != ly) continue; double[] b = box(p); if (mx >= b[0] - 2 && mx <= b[2] + 2 && my >= b[1] - 2 && my <= b[3] + 2) return i; }
    return -1;
  }
  int handleAt(double mx, double my) {
    if (sel < 0) return -1; double[] b = box(L().pieces.get(sel)); double[] hx = { b[0], (b[0] + b[2]) / 2, b[2], b[0], b[2], b[0], (b[0] + b[2]) / 2, b[2] }, hy = { b[1], b[1], b[1], (b[1] + b[3]) / 2, (b[1] + b[3]) / 2, b[3], b[3], b[3] };
    for (int i = 0; i < 8; i++) if (Math.abs(mx - hx[i]) < 8 && Math.abs(my - hy[i]) < 8) return i; return -1;
  }
  PortLayout.Piece make(String id, double cx, double h) {
    PortLayout.Piece p = new PortLayout.Piece(); p.layer = 2;
    switch (id) {
      case "#rect": p.type = "rect"; p.w = 120; p.h = 40; p.col = new double[] { 120, 100, 80 }; break;
      case "#gable": p.type = "gable"; p.key = "S_roof_tiles_terracotta"; p.w = 320; p.h = 100; p.k = 0.5; break;
      case "#railing": p.type = "railing"; p.w = 130; p.h = 42; break;
      case "#label": p.type = "label"; p.label = "Shop"; p.w = 100; p.h = 20; p.layer = 2; break;
      case "#smoke": p.type = "smoke"; p.w = 20; p.h = 60; p.layer = 3; break;
      case "#lighthouse": p.type = "lighthouse"; p.key = "S_stone_wall_beige"; p.w = 110; p.h = 600; break;
      case "#stocks": p.type = "stocks"; p.w = 170; p.h = 60; p.layer = 3; break;
      default: { Art.Tex T = Art.tex("port:" + id); p.key = id; if (T == null) { p.type = "rect"; break; }
        if (id.startsWith("P_")) { p.type = "pic"; double th = T.h * (id.contains("tree") ? 0.6 : id.contains("window") || id.contains("door") ? 0.5 : 0.62); p.h = th; p.w = th * T.w / T.h; p.k = th / T.h; p.layer = id.contains("tree") || id.contains("rock") || id.contains("bush") || id.contains("grass") ? 1 : 2; }
        else { p.type = "patch"; p.w = 240; p.h = 160; p.k = 0.6; } } }
    p.x = sn(cx - p.w / 2); p.y = sn(h - p.h / 2); return p;
  }

  // ---- one frame: input, then the overlay
  public void frame(Ui ui, double mx, double my, boolean down, boolean pressed, int key, IntPredicate held) {
    double dt = Math.min(0.05, ps.dtLast); msgT -= dt; if (bakeAsk && (bakeT -= dt) < 0) bakeAsk = false;
    boolean shift = held.test(Input.Keys.SHIFT_LEFT) || held.test(Input.Keys.SHIFT_RIGHT), ctrl = held.test(Input.Keys.CONTROL_LEFT) || held.test(Input.Keys.CONTROL_RIGHT);
    PortLayout.Piece s = sel >= 0 && sel < L().pieces.size() ? L().pieces.get(sel) : null; if (s == null) sel = -1;
    // camera and nudge
    int ax = (held.test(Input.Keys.RIGHT) ? 1 : 0) - (held.test(Input.Keys.LEFT) ? 1 : 0), ay = (held.test(Input.Keys.UP) ? 1 : 0) - (held.test(Input.Keys.DOWN) ? 1 : 0);
    if (!shift && ax != 0) { ps.camX = Math.max(ps.camMin, Math.min(Math.min(ps.camMax, ps.def.width - PortScreen.W), ps.camX + ax * 900 * dt)); }
    if (s != null && shift && key != -1 && (key == Input.Keys.LEFT || key == Input.Keys.RIGHT || key == Input.Keys.UP || key == Input.Keys.DOWN)) { push(); double st = ctrl ? 10 : 1; s.x += st * ((key == Input.Keys.RIGHT ? 1 : 0) - (key == Input.Keys.LEFT ? 1 : 0)); s.y += st * ((key == Input.Keys.UP ? 1 : 0) - (key == Input.Keys.DOWN ? 1 : 0)); }
    // keys
    lastMx = mx; lastMy = my; if (typing != null && key != -1) { typeKey(key, shift); key = -1; }
    if (key != -1 && typing == null) keys(key, s, shift);
    s = sel >= 0 && sel < L().pieces.size() ? L().pieces.get(sel) : null;
    // mouse
    boolean inPanel = mx > 1000 && my > 40 && my < 600, inBar = my < 40 || my > 640;
    if (pressed && !inPanel && !inBar) {
      if (pending != null) { push(); pending.x = sn(wx(mx) - pending.w / 2); pending.y = sn(wh(my) - pending.h / 2); L().pieces.add(pending); sel = L().pieces.size() - 1; pending = null; say("Placed"); }
      else { int h = handleAt(mx, my); if (h >= 0 && s != null) { drag = 2; handle = h; dragSnap = L().toJson(); ox = s.x; oy = s.y; ow = s.w; oh = s.h; dx0 = wx(mx); dy0 = wh(my); }
        else { int i = pick(mx, my); if (i >= 0) { sel = i; s = L().pieces.get(i); drag = 1; dragSnap = L().toJson(); ox = s.x; oy = s.y; dx0 = wx(mx); dy0 = wh(my); } else { sel = -1; drag = 3; panX = ps.camX + mx; } } }
    }
    if (drag != 0 && down) {
      if (drag == 3) ps.camX = Math.max(ps.camMin, Math.min(Math.min(ps.camMax, ps.def.width - PortScreen.W), panX - mx));
      else if (s != null && drag == 1) { s.x = sn(ox + wx(mx) - dx0); s.y = sn(oy + wh(my) - dy0); }
      else if (s != null && drag == 2) resize(s, wx(mx), wh(my));
    }
    if (drag != 0 && !down) { if ((drag == 1 || drag == 2) && dragSnap != null) { undo.push(dragSnap); } drag = 0; dragSnap = null; }
    overlay(ui, mx, my, pressed, held, s, inPanel);
  }
  void resize(PortLayout.Piece s, double wxm, double whm) {
    double x0 = ox, x1 = ox + ow, y0 = oy, y1 = oy + oh, px = sn(wxm), py = sn(whm); int h = handle;
    boolean left = h == 0 || h == 3 || h == 5, right = h == 2 || h == 4 || h == 7, top = h == 0 || h == 1 || h == 2, bot = h == 5 || h == 6 || h == 7;     // top = the upper edge (larger height)
    if (left) x0 = Math.min(px, x1 - 4); if (right) x1 = Math.max(px, x0 + 4); if (top) y1 = Math.max(py, y0 + 4); if (bot) y0 = Math.min(py, y1 - 4);
    s.x = x0; s.w = x1 - x0; s.y = y0; s.h = y1 - y0;
  }
  void keys(int key, PortLayout.Piece s, boolean shift) {
    switch (key) {
      case Input.Keys.F4: case Input.Keys.ESCAPE: if (pending != null) { pending = null; say("Cancelled"); } else toggle(); return;
      case Input.Keys.F5: save(); return; case Input.Keys.F6: load(); return;
      case Input.Keys.F8: push(); ps.layout = null; sel = -1; active = false; return;
      case Input.Keys.B: if (bakeAsk) { push(); ps.layout = PortLayout.bake(ps.def, ps.gen); sel = -1; bakeAsk = false; say("Baked again from the procedural town"); } else { bakeAsk = true; bakeT = 3; say("B again: rebuild every piece from the procedural town (your edits are replaced, Z undoes)"); } return;
      case Input.Keys.Z: if (!undo.isEmpty()) { ps.layout = PortLayout.parse(undo.pop()); say("Undone"); } return;
      case Input.Keys.G: snap = !snap; say(snap ? "Snap to a 10 px grid" : "No snap"); return;
      case Input.Keys.N: { push(); PortLayout.Piece n = new PortLayout.Piece(); n.type = "note"; n.layer = 4; n.label = ""; n.w = 60; n.h = 24; n.x = sn(wx(lastMx)); n.y = sn(wh(lastMy)); L().pieces.add(n); sel = L().pieces.size() - 1; typing = n; say("Type your note, Enter to finish"); return; }
      case Input.Keys.ENTER: if (sel >= 0 && L().pieces.get(sel).type.equals("note")) { typing = L().pieces.get(sel); say("Editing the note, Enter to finish"); } return;
      case Input.Keys.TAB: { int n = L().pieces.size(); if (n > 0) sel = (sel + (shift ? -1 : 1) + n) % n; return; }
      case Input.Keys.PAGE_UP: pal = Math.max(0, pal - 9); return; case Input.Keys.PAGE_DOWN: pal = Math.min(Math.max(0, items.size() - 1), pal + 9); return;
      default: break;
    }
    if (s == null) return;
    switch (key) {
      case Input.Keys.FORWARD_DEL: case Input.Keys.DEL: push(); L().pieces.remove(sel); sel = -1; break;
      case Input.Keys.C: { push(); PortLayout.Piece c = s.copy(); c.x += 30; L().pieces.add(c); sel = L().pieces.size() - 1; break; }
      case Input.Keys.F: push(); s.flip = !s.flip; break;
      case Input.Keys.COMMA: push(); s.layer = Math.max(0, s.layer - 1); break; case Input.Keys.PERIOD: push(); s.layer = Math.min(3, s.layer + 1); break;
      case Input.Keys.LEFT_BRACKET: { push(); L().pieces.remove(sel); L().pieces.add(Math.max(0, sel - 1), s); sel = Math.max(0, sel - 1); break; }
      case Input.Keys.RIGHT_BRACKET: { push(); L().pieces.remove(sel); L().pieces.add(Math.min(L().pieces.size(), sel + 1), s); sel = Math.min(L().pieces.size() - 1, sel + 1); break; }
      case Input.Keys.NUM_1: margin = 0; break; case Input.Keys.NUM_2: margin = 1; break; case Input.Keys.NUM_3: margin = 2; break; case Input.Keys.NUM_4: margin = 3; break;
      case Input.Keys.EQUALS: case Input.Keys.MINUS: { push(); double d = key == Input.Keys.EQUALS ? 2 : -2; if (margin == 0) s.l = Math.max(0, s.l + d); else if (margin == 1) s.r = Math.max(0, s.r + d); else if (margin == 2) s.t = Math.max(0, s.t + d); else s.b = Math.max(0, s.b + d);
        if (s.nine() && s.k == 0.6 && s.type.equals("pic")) { Art.Tex T = Art.tex("port:" + s.key); if (T != null) s.k = s.h / T.h; } break; }
      case Input.Keys.Y: push(); s.f = Math.min(200, s.f + 4); break; case Input.Keys.H: push(); s.f = Math.max(0, s.f - 4); break;
      case Input.Keys.K: push(); s.k *= 1.1; break; case Input.Keys.J: push(); s.k /= 1.1; break;
      case Input.Keys.V: { push(); int i = 0; for (; i < COLS.length; i++) if (Arrays.equals(COLS[i], s.col)) break; s.col = COLS[(i + 1) % COLS.length].clone(); break; }
      case Input.Keys.NUM_9: push(); s.a = Math.max(20, s.a - 25); break; case Input.Keys.NUM_0: push(); s.a = Math.min(255, s.a + 25); break;
      case Input.Keys.L: if (s.type.equals("label")) { push(); int i = Arrays.asList(LABELS).indexOf(s.label); s.label = LABELS[(i + 1) % LABELS.length]; s.w = Ui.textWidth(s.label, 15) + 24; } break;
      case Input.Keys.A: { push(); int i = Arrays.asList(ACTIONS).indexOf(s.action); s.action = ACTIONS[(i + 1) % ACTIONS.length]; if (!s.action.isEmpty() && s.label.isEmpty()) s.label = "Door"; break; }
      default: break;
    }
  }
  void save() {
    try { String js = L().toJson(); java.io.File f = new java.io.File(PortScreen.layoutFile(ps.def.id)); java.nio.file.Files.write(f.toPath(), js.getBytes("UTF-8"));
      java.io.File d = new java.io.File("res/art/ports"); if (d.isDirectory()) java.nio.file.Files.write(new java.io.File(d, "layout_" + ps.def.id + ".json").toPath(), js.getBytes("UTF-8"));
      say("Saved " + f.getPath() + "  (" + (js.length() / 1024 + 1) + " KB, " + L().pieces.size() + " pieces)"); } catch (Exception e) { say("Could not save: " + e.getMessage()); }
  }
  void load() { try { java.io.File f = new java.io.File(PortScreen.layoutFile(ps.def.id)); if (!f.exists()) { say("No saved file yet"); return; } push(); ps.layout = PortLayout.parse(new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8")); sel = -1; say("Loaded " + f.getPath()); } catch (Exception e) { say("Could not load: " + e.getMessage()); } }

  // ---- drawing the tools
  boolean button(Ui ui, String label, double x, double y, double w, double mx, double my, boolean pressed, boolean on) {
    boolean hot = Ui.in(mx, my, x, y, w, 28); ui.plate(x, y, w, 28, GREY, on, hot, false); double fs = ui.fit(label, 14, w, 28); ui.text(x + w / 2, y + (28 - fs) / 2 - 1, fs, label, CREAM, true); return hot && pressed;
  }
  void overlay(Ui ui, double mx, double my, boolean pressed, IntPredicate held, PortLayout.Piece s, boolean inPanel) {
    ui.rect(0, 0, 1280, 40, new double[] { 18, 14, 10 }, 215); ui.rect(0, 640, 1280, 80, new double[] { 18, 14, 10 }, 215);
    double x = 8; String[] names = { "Save F5", "Load F6", "Bake B", "Undo Z", "Copy C", "Delete", snap ? "Snap ON G" : "Snap off G", "Back F4" }; double[] ws = { 74, 74, 66, 66, 66, 66, 100, 70 };
    for (int i = 0; i < names.length; i++) { if (button(ui, names[i], x, 6, ws[i], mx, my, pressed, i == 6 && snap)) { switch (i) { case 0: save(); break; case 1: load(); break; case 2: keys(Input.Keys.B, s, false); break; case 3: keys(Input.Keys.Z, s, false); break; case 4: keys(Input.Keys.C, s, false); break; case 5: keys(Input.Keys.FORWARD_DEL, s, false); break; case 6: keys(Input.Keys.G, s, false); break; default: toggle(); return; } } x += ws[i] + 6; }
    ui.text(700, 12, 13, pending != null ? "Click in the world to place it (Esc cancels)" : "Arrows pan  Shift+arrows nudge  drag to move  handles resize", GOLD, false);
    for (PortLayout.Piece p : L().pieces) if (p.type.equals("note")) { double[] b = box(p); ui.rect(b[0] + 2, b[1] + 2, b[2] - b[0], b[3] - b[1], new double[] { 0, 0, 0 }, 80); ui.rect(b[0], b[1], b[2] - b[0], b[3] - b[1], new double[] { 255, 236, 120 }, 245); ui.text(b[0] + 8, b[1] + 3, 14, p.label.isEmpty() ? "..." : p.label + (p == typing && (int) (ps.t * 2) % 2 == 0 ? "|" : ""), new double[] { 40, 30, 10 }, false); }
    // hover and selection
    int hv = pick(mx, my); if (hv >= 0 && !inPanel) { double[] b = box(L().pieces.get(hv)); outline(ui, b, new double[] { 190, 220, 255 }, 1); }
    if (s != null) { double[] b = box(s); outline(ui, b, GOLD, 2); double[] hx = { b[0], (b[0] + b[2]) / 2, b[2], b[0], b[2], b[0], (b[0] + b[2]) / 2, b[2] }, hy = { b[1], b[1], b[1], (b[1] + b[3]) / 2, (b[1] + b[3]) / 2, b[3], b[3], b[3] };
      for (int i = 0; i < 8; i++) { ui.rect(hx[i] - 5, hy[i] - 5, 10, 10, new double[] { 20, 16, 10 }, 255); ui.rect(hx[i] - 4, hy[i] - 4, 8, 8, GOLD, 255); }
      if (s.nine()) { double sc = s.k; double[] g = { b[0] + (s.flip ? s.r : s.l) * sc, b[2] - (s.flip ? s.l : s.r) * sc }, gy = { b[1] + s.t * sc, b[3] - s.b * sc }; for (double gx : g) ui.line(gx, b[1], gx, b[3], 1, new double[] { 120, 255, 160 }, 220); for (double yy : gy) ui.line(b[0], yy, b[2], yy, 1, new double[] { 120, 255, 160 }, 220); } }
    // properties
    String info = s == null ? "Nothing selected: click a piece (Tab cycles), or pick something from the right and click to place it. " + (L().pieces.size()) + " pieces"
      : String.format(Locale.ROOT, "%d/%d  %s %s   x %.0f  height %.0f   w %.0f  h %.0f   layer %d   k %.2f   feather %.0f   9-patch L%.0f R%.0f T%.0f B%.0f (1-4 pick, + - change)%s%s", sel + 1, L().pieces.size(), s.type, s.key, s.x, s.y, s.w, s.h, s.layer, s.k, s.f, s.l, s.r, s.t, s.b, s.flip ? "  flipped" : "", s.action.isEmpty() ? "" : "  door: " + s.action);
    ui.text(10, 648, 13, Ui.clip(info, 13, 1260), CREAM, false);
    ui.text(10, 668, 12, "Y H feather edges (blend)   N note (type, Enter)   F flip   , . layer   [ ] stack   K J tile scale   V colour   9 0 opacity   L label text   A door action   Shift+arrows nudge   F8 back to the procedural town", new double[] { 214, 200, 160 }, false);
    ui.text(10, 688, 12, "This is a tool to show me what you want: move and resize things, leave notes with N, F5 saves CannonPool_port_" + ps.def.id + ".json in your home folder. Send me that file.", new double[] { 214, 200, 160 }, false);
    if (msgT > 0 && !msg.isEmpty()) { double w = Math.min(1240, Ui.textWidth(msg, 14) + 30); ui.rect(640 - w / 2, 48, w, 26, new double[] { 18, 14, 10 }, 230); ui.text(640, 52, 14, msg, GOLD, true); }
    // palette
    ui.rect(1000, 44, 280, 556, new double[] { 18, 14, 10 }, 215); ui.text(1010, 50, 13, "Place (click, then click the world)", GOLD, false);
    for (int i = 0; i < 17; i++) { int k = pal + i; if (k >= items.size()) break; String id = items.get(k); double yy = 72 + i * 30; boolean hot = Ui.in(mx, my, 1008, yy, 264, 26); ui.plate(1008, yy, 264, 26, GREY, pending != null && pending.key.equals(id.startsWith("#") ? pending.key : id) && false, hot, false);
      ui.text(1018, yy + 5, 13, Ui.clip(id.startsWith("#") ? "new " + id.substring(1) : id, 13, 244), CREAM, false); if (hot && pressed) { pending = make(id, 640 + ps.camX, 300); say("Click in the world to place " + id); } }
    if (button(ui, "Prev", 1008, 574, 126, mx, my, pressed, false)) keys(Input.Keys.PAGE_UP, s, false); if (button(ui, "Next", 1146, 574, 126, mx, my, pressed, false)) keys(Input.Keys.PAGE_DOWN, s, false);
    if (pending != null) { PortLayout.Piece g = pending.copy(); g.x = sn(wx(mx) - g.w / 2); g.y = sn(wh(my) - g.h / 2); double[] b = box(g); outline(ui, b, new double[] { 120, 255, 160 }, 2); }
  }
  void outline(Ui ui, double[] b, double[] c, double w) { ui.line(b[0], b[1], b[2], b[1], w, c, 255); ui.line(b[2], b[1], b[2], b[3], w, c, 255); ui.line(b[2], b[3], b[0], b[3], w, c, 255); ui.line(b[0], b[3], b[0], b[1], w, c, 255); }
}
