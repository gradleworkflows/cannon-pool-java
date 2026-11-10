package cp.port;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.*;

/** One port, as data (res/art/ports/port_<id>.json): where its shore and cliff are, the pier, the town stretch, its buildings and which trees and rocks grow around it.
 *  The terrain itself is made from this by PortGen (same file, same seed = same island). */
public final class PortDef {
  public static final class Bld {
    public String type = "house", label, action, wall = "S_stone_wall_beige", roof = "S_roof_tiles_terracotta"; public boolean sign, awning, chimney, decor;
    public double x, w = 240, h = 170, door = 0.5, roofH = -1; public String[] stock = new String[0];
  }
  public String id, name, culture = "free", tagline = ""; public long seed = 1;
  public double width = 4200, shoreL = 840, shoreR = 3500, base = 90, hills = 36, cliff = 60, townL = 1250, townR = 3000, dockX = 360, dockLen = 520;
  public String[] trees = new String[0], dockProps = new String[0]; public double treeDensity = 1, rockDensity = 1;
  public final ArrayList<Bld> buildings = new ArrayList<>();

  static String[] strs(JsonValue v) { if (v == null) return new String[0]; String[] a = new String[v.size]; int i = 0; for (JsonValue c = v.child; c != null; c = c.next) a[i++] = c.asString(); return a; }
  public static PortDef parse(String json) {
    JsonValue r = new JsonReader().parse(json); PortDef d = new PortDef();
    d.id = r.getString("id"); d.name = r.getString("name", d.id); d.culture = r.getString("culture", "free"); d.tagline = r.getString("tagline", ""); d.seed = r.getLong("seed", 1);
    d.width = r.getDouble("width", d.width); d.shoreL = r.getDouble("shoreL", d.shoreL); d.shoreR = r.getDouble("shoreR", d.shoreR); d.base = r.getDouble("base", d.base); d.hills = r.getDouble("hills", d.hills);
    d.cliff = r.getDouble("cliff", d.cliff); d.townL = r.getDouble("townL", d.townL); d.townR = r.getDouble("townR", d.townR); d.dockX = r.getDouble("dockX", d.dockX); d.dockLen = r.getDouble("dockLen", d.dockLen);
    d.trees = strs(r.get("trees")); d.dockProps = strs(r.get("dockProps")); d.treeDensity = r.getDouble("treeDensity", 1); d.rockDensity = r.getDouble("rockDensity", 1);
    JsonValue bs = r.get("buildings");
    if (bs != null) for (JsonValue j = bs.child; j != null; j = j.next) {
      Bld b = new Bld(); b.type = j.getString("type", "house"); b.label = j.getString("label", null); b.action = j.getString("action", null); b.wall = j.getString("wall", b.wall); b.roof = j.getString("roof", b.roof);
      b.sign = j.getBoolean("sign", false); b.awning = j.getBoolean("awning", false); b.chimney = j.getBoolean("chimney", false); b.decor = j.getBoolean("decor", false);
      b.x = j.getDouble("x"); b.w = j.getDouble("w", b.w); b.h = j.getDouble("h", b.h); b.door = j.getDouble("door", 0.5); b.roofH = j.getDouble("roofH", -1); b.stock = strs(j.get("stock")); d.buildings.add(b);
    }
    return d;
  }
  /** the ids listed in ports/list.json */
  public static List<String> list() {
    ArrayList<String> o = new ArrayList<>();
    try { for (JsonValue j = new JsonReader().parse(cp.draw.Art.text("ports/list.json")).get("ports").child; j != null; j = j.next) o.add(j.asString()); } catch (RuntimeException e) { }
    return o;
  }
  public static PortDef load(String id) { return parse(cp.draw.Art.text("ports/port_" + id + ".json")); }
}
