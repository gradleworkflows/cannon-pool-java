package cp.port;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.draw.Art;
import java.util.*;

/** A port made of pieces you can move and resize (the port editor makes and saves them): wall and floor patches (tiled or 9-patch), sprites (windows, doors, props, trees), plain colour rects,
 *  gable roofs, name boards, and a few builtins (lighthouse, chimney smoke, the stocks). Every piece is a box in world pixels: x = left, y = height of its bottom above the sea, w, h.
 *  Layers: 0 far, 1 behind the houses, 2 the houses, 3 in front of the captain. Pure data. */
public final class PortLayout {
  public static final String[] TYPES = { "patch", "pic", "rect", "gable", "label", "lighthouse", "smoke", "stocks", "note", "railing" };
  /** buildings that get the big double doors */
  public static boolean industrial(String t) { return t.equals("warehouse") || t.equals("shipyard") || t.equals("workshop") || t.equals("forge") || t.equals("smithy") || t.equals("foundry") || t.equals("factory") || t.equals("customs"); }
  public static final class Piece {
    public String type = "patch", key = "", label = "", action = ""; public double x, y, w = 100, h = 100, l, r, t, b, k = 0.6, a = 255, f; public int layer = 2; public boolean flip;
    public double[] col = { 255, 255, 255 };
    public Piece copy() { Piece p = new Piece(); p.type = type; p.key = key; p.label = label; p.action = action; p.x = x; p.y = y; p.w = w; p.h = h; p.l = l; p.r = r; p.t = t; p.b = b; p.k = k; p.a = a; p.f = f; p.layer = layer; p.flip = flip; p.col = col.clone(); return p; }
    public boolean nine() { return l + r + t + b > 0; }
  }
  public final ArrayList<Piece> pieces = new ArrayList<>();

  static String n(double v) { return Math.abs(v - Math.rint(v)) < 0.005 ? String.valueOf((long) Math.rint(v)) : String.format(Locale.ROOT, "%.2f", v); }
  static String q(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }
  public String toJson() {
    StringBuilder sb = new StringBuilder("{\"format\":\"port-layout-1\",\"pieces\":[\n");
    for (int i = 0; i < pieces.size(); i++) { Piece p = pieces.get(i);
      sb.append(" {\"type\":").append(q(p.type)).append(",\"layer\":").append(p.layer).append(",\"x\":").append(n(p.x)).append(",\"y\":").append(n(p.y)).append(",\"w\":").append(n(p.w)).append(",\"h\":").append(n(p.h));
      if (!p.key.isEmpty()) sb.append(",\"key\":").append(q(p.key)); if (p.nine()) sb.append(",\"m\":[").append(n(p.l)).append(',').append(n(p.r)).append(',').append(n(p.t)).append(',').append(n(p.b)).append(']');
      if (p.k != 0.6) sb.append(",\"k\":").append(n(p.k)); if (p.a != 255) sb.append(",\"a\":").append(n(p.a)); if (p.f != 0) sb.append(",\"f\":").append(n(p.f)); if (p.flip) sb.append(",\"flip\":true");
      if (p.col[0] != 255 || p.col[1] != 255 || p.col[2] != 255) sb.append(",\"col\":[").append(n(p.col[0])).append(',').append(n(p.col[1])).append(',').append(n(p.col[2])).append(']');
      if (!p.label.isEmpty()) sb.append(",\"label\":").append(q(p.label)); if (!p.action.isEmpty()) sb.append(",\"action\":").append(q(p.action));
      sb.append(i + 1 < pieces.size() ? "},\n" : "}\n"); }
    return sb.append("]}\n").toString();
  }
  public static PortLayout parse(String json) {
    PortLayout L = new PortLayout(); JsonValue r = new JsonReader().parse(json).get("pieces"); if (r == null) return L;
    for (JsonValue j = r.child; j != null; j = j.next) { Piece p = new Piece(); p.type = j.getString("type", "patch"); p.layer = j.getInt("layer", 2); p.x = j.getDouble("x", 0); p.y = j.getDouble("y", 0); p.w = j.getDouble("w", 100); p.h = j.getDouble("h", 100);
      p.key = j.getString("key", ""); p.k = j.getDouble("k", 0.6); p.a = j.getDouble("a", 255); p.f = j.getDouble("f", 0); p.flip = j.getBoolean("flip", false); p.label = j.getString("label", ""); p.action = j.getString("action", "");
      JsonValue m = j.get("m"); if (m != null && m.size >= 4) { p.l = m.get(0).asDouble(); p.r = m.get(1).asDouble(); p.t = m.get(2).asDouble(); p.b = m.get(3).asDouble(); }
      JsonValue c = j.get("col"); if (c != null && c.size >= 3) p.col = new double[] { c.get(0).asDouble(), c.get(1).asDouble(), c.get(2).asDouble() }; L.pieces.add(p); }
    return L;
  }

  // ---- baking: the procedural town as pieces
  static double aspect(String key) { Art.Tex T = Art.tex("port:" + key); return T == null ? 1 : (double) T.w / T.h; }
  Piece add(String type, int layer, double x, double y, double w, double h) { Piece p = new Piece(); p.type = type; p.layer = layer; p.x = x; p.y = y; p.w = w; p.h = h; pieces.add(p); return p; }
  Piece patch(double x, double y, double w, double h, String key, double k, double r, double g, double b) { Piece p = add("patch", 2, x, y, w, h); p.key = key; p.k = k; p.col = new double[] { r, g, b }; return p; }
  Piece rect(double x, double y, double w, double h, double r, double g, double b, double a) { Piece p = add("rect", 2, x, y, w, h); p.col = new double[] { r, g, b }; p.a = a; return p; }
  Piece pic(String key, double cx, double y, double h, boolean flip, int layer) { Piece p = add("pic", layer, cx - h * aspect(key) / 2, y, h * aspect(key), h); p.key = key; p.flip = flip; return p; }

  public static PortLayout bake(PortDef d, PortGen gen) {
    PortLayout L = new PortLayout();
    for (PortGen.Prop p : gen.props) { if (p.x < d.wildR) continue; double g = p.onDock ? PortGen.PIER_H : p.h; Art.Tex T = Art.tex("port:" + p.key); if (T == null) continue; String k = p.key; double th;
      if (k.contains("tree")) th = T.h * (k.contains("cypress") ? 0.62 : 0.58) * (0.9 + 0.2 * ((p.x * 7.13) % 1)); else if (k.contains("rock")) th = T.h * 0.85; else if (k.contains("bush")) th = T.h * 0.7; else if (k.contains("grass")) th = T.h * 0.55; else th = T.h * 0.62;
      Piece q = L.pic(p.key, p.x, g - 3, th, p.flip, p.front ? 3 : 1); if (p.tint != 1) { double c = Math.min(255, 255 * p.tint); q.col = new double[] { c, c, c }; } }
    for (PortDef.Bld b : d.buildings) L.bakeBuilding(b, gen.height(b.x));
    return L;
  }
  /** bakes one more building into this layout (ground = its floor height) */
  public void addBuilding(PortDef.Bld b, double ground) { bakeBuilding(b, ground); }
  /** a tree, rock, bush, grass tuft or dock prop (what the generator scatters), as opposed to a part of a building */
  public static boolean isProp(Piece p) { return p.type.equals("pic") && p.key.matches("P_(tree|rock|bush|grass|barrel|crate|cart|plank|post|beam|fence|ivy).*"); }
  void bakeBuilding(PortDef.Bld b, double g) {
    double x0 = b.x - b.w / 2, x1 = b.x + b.w / 2, top = g + b.h;
    if (b.type.equals("lighthouse")) { Piece p = add("lighthouse", 2, x0, g - 10, b.w, b.h + 80); p.key = b.wall; return; }
    double roofH = b.roofH > 0 ? b.roofH : Math.min(b.w * 0.22, 100), rk = b.roof.contains("L_") ? 0.4 : 0.5;
    if (b.chimney) { double chx = b.x + b.w * 0.2; patch(chx - 12, top + roofH * 0.2, 24, roofH * 0.8 + 8 - 0, "S_stone_blocks_grey", 0.4, 190, 180, 170); rect(chx - 15, top + roofH + 5, 30, 7, 70, 60, 54, 255); Piece s = add("smoke", 3, chx, top + roofH + 14, 20, 60); }
    patch(x0, g, b.w, b.h, b.wall, 0.62, 236, 232, 226);
    rect(x0, g, 7, b.h, 0, 0, 0, 44); rect(x1 - 7, g, 7, b.h, 0, 0, 0, 30); rect(x0, g, b.w, 30, 0, 0, 0, 26);
    patch(x0 - 4, g - 24, b.w + 8, 34, "S_stone_blocks_grey", 0.55, 190, 184, 176); rect(x0 - 4, g + 7, b.w + 8, 3, 255, 255, 255, 40);
    rect(x0 - 3, g, 9, b.h, 96, 84, 74, 255); rect(x1 - 3, g, 9, b.h, 96, 84, 74, 255);
    int floors = Math.max(1, (int) Math.round((b.h - 30) / 125.0)); double fh = (b.h - 30) / floors, dh = Math.min(140, fh * 0.9), dx = x0 + b.w * b.door, winH = Math.min(76, fh * 0.52);
    int cols = Math.max(2, (int) Math.floor((b.w - 60) / 135.0)); double colW = (b.w - 60) / cols;
    for (int f = 0; f < floors; f++) for (int c = 0; c < cols; c++) { double wx = x0 + 30 + (c + 0.5) * colW; if (f == 0 && Math.abs(wx - dx) < 80) continue; pic("P_window_shutters", wx, g + f * fh + fh * 0.24, winH, false, 2); }
    for (int f = 1; f < floors; f++) { double fy = g + f * fh; patch(x0 - 4, fy - 6, b.w + 8, 13, "S_stone_blocks_grey", 0.5, 215, 205, 192); rect(x0 - 4, fy - 11, b.w + 8, 5, 0, 0, 0, 60); rect(x0 - 4, fy + 5, b.w + 8, 2, 255, 255, 255, 60); }
    patch(x0 - 7, top - 11, b.w + 14, 13, "S_stone_blocks_grey", 0.5, 215, 205, 192); rect(x0 - 7, top - 16, b.w + 14, 5, 0, 0, 0, 55);
    Piece door;
    if (industrial(b.type)) door = pic("P_door_double", dx, g - 1, dh, false, 2);      // shipyards, warehouses, workshops: the big double doors
    else door = pic("P_door_arched", dx, g - 1, Math.min(125, fh * 1.05), false, 2);   // everything else: a normal door
    if (b.action != null) { door.action = b.action; door.label = b.label == null ? b.type : b.label; }
    if (b.awning) { double ay = g + dh + 10; Piece p = add("pic", 2, dx - 82, ay - 34, 164, 34); p.key = "L_awning_striped_blue"; }
    Piece rf = add("gable", 2, x0 - 18, top - 6, b.w + 36, roofH + 6); rf.key = b.roof; rf.k = rk;
    if (b.type.equals("shipyard")) { Piece s = add("stocks", 3, x1 + 30, g, 170, 60); }
    if (b.sign) pic("P_hanging_sign", x1 - 16, g + b.h * 0.42 - 60, 58, false, 2);
    if (b.label != null) { double bw = cp.app.Ui.textWidth(b.label, 15) + 24, by = g + dh + 34 + (b.awning ? 26 : 0) - 20; Piece p = add("label", 2, dx - bw / 2, by, bw, 20); p.label = b.label; }
  }
}
