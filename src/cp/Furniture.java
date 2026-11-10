package cp;

import java.util.*;

/** Furniture of the rooms: flat front-view sprites (OBJ_ART "Furn_<id>") drawn in proportion to the crew (48 px = 1.7 m). Each piece costs materials from the player's stock
 *  (wood, ceramic and metals: Roster.metal holds them all, the shop sells them in GOODS). */
public final class Furniture {
  private Furniture() {}
  public static final class Type {
    public final String id, name; public final double w, h; public final boolean hang;
    /** what it does: a seat (comfort = how much faster a sitter recovers), cover (crew behind it are harder to shoot, 0..1 of the shots stopped), table (a sitter beside it is eating or writing: a little extra rest), storage (stowage units it holds) */
    public boolean seat, table; public double comfort = 1, cover, storage; public final LinkedHashMap<String, Double> cost = new LinkedHashMap<>();
    Type(String id, String name, double w, double h, boolean hang, Object... c) { this.id = id; this.name = name; this.w = w; this.h = h; this.hang = hang; for (int i = 0; i < c.length; i += 2) cost.put((String) c[i], ((Number) c[i + 1]).doubleValue()); }
  }
  /** sizes: game px at 28.2 px per metre; cost: material id -> quintals / loads */
  public static final Type[] TYPES = {
    new Type("mess_table", "Hanging mess table", 53.6, 48.8, true, "wood", 3, "iron", 0.5),
    new Type("galley_dresser", "Galley dresser", 49.9, 53.6, false, "wood", 5, "iron", 0.3, "ceramic", 1),
    new Type("cask", "Brass-bound cask", 34.0, 32.5, false, "wood", 3, "bronze", 0.5),
    new Type("dropleaf_table", "Drop-leaf swing table", 29.8, 21.2, false, "wood", 3),
    new Type("meat_safe", "Slatted meat safe", 34.9, 42.4, false, "wood", 3, "iron", 0.2),
    new Type("plate_rack", "Plate rack", 35.8, 36.7, false, "wood", 2, "ceramic", 2),
    new Type("sideboard", "Sideboard with bottle recesses", 37.0, 32.5, false, "wood", 5, "iron", 0.2, "ceramic", 1),
    new Type("sea_chest", "Sea chest", 23.6, 14.1, false, "wood", 2, "iron", 0.4),
    new Type("armchair", "Carver armchair", 19.7, 29.6, false, "wood", 3, "ceramic", 0.5),
    new Type("bachelor_chest", "Chest of drawers", 23.8, 24.0, false, "wood", 4, "bronze", 0.3),
    new Type("lowboy_table", "Lowboy side table", 19.0, 21.2, false, "wood", 2),
    new Type("secretary", "Secretary bookcase", 26.1, 48.0, false, "wood", 6, "bronze", 0.4, "ceramic", 1),
    new Type("tilt_table", "Tilt-top tea table", 21.0, 20.3, false, "wood", 2),
    new Type("wing_chair", "Wing chair", 19.6, 31.0, false, "wood", 3, "ceramic", 0.5),
    new Type("dressing_table", "Dressing table", 30.3, 22.6, false, "wood", 3, "bronze", 0.2),
    new Type("highboy", "Tall chest of drawers", 25.2, 48.0, false, "wood", 6, "bronze", 0.5),
    new Type("side_chair", "Side chair", 15.6, 26.8, false, "wood", 2),
    new Type("writing_table", "Writing table", 23.8, 21.2, false, "wood", 3, "bronze", 0.1) };
  static { for (Type t : TYPES) switch (t.id) {
      case "armchair": t.seat = true; t.comfort = 1.6; break;
      case "wing_chair": t.seat = true; t.comfort = 2.0; break;
      case "side_chair": t.seat = true; t.comfort = 1.0; break;
      case "mess_table": case "dropleaf_table": case "tilt_table": case "lowboy_table": case "writing_table": case "dressing_table": t.table = true; break;
      default: }
    for (Type t : TYPES) switch (t.id) {   // cover: tall solid pieces; storage: what the chests and cupboards hold (sailor-days of stores)
      case "secretary": case "highboy": case "galley_dresser": t.cover = 0.5; break;
      case "cask": case "bachelor_chest": case "sideboard": t.cover = 0.35; break; default: }
    for (Type t : TYPES) switch (t.id) {
      case "cask": t.storage = 40; break; case "sea_chest": t.storage = 25; break; case "bachelor_chest": t.storage = 30; break; case "highboy": t.storage = 60; break; case "secretary": t.storage = 45; break;
      case "galley_dresser": case "sideboard": t.storage = 20; break; case "meat_safe": t.storage = 35; break; case "plate_rack": t.storage = 10; break; default: } }
  /** stowage units the furniture of a design holds */
  public static double stowage(Design d) { double n = 0; for (Design.Furn f : d.furn) { Type t = of(f.t); if (t != null) n += t.storage; } return n; }
  public static Type of(String id) { for (Type t : TYPES) if (t.id.equals(id)) return t; return null; }
  public static String matName(String id) { switch (id) { case "wood": return "oak planks"; case "ceramic": return "crockery"; case "iron": return "cast iron"; case "bronze": return "bronze"; case "sand": return "sand"; default: return id; } }
  public static String costText(Type t) { StringBuilder sb = new StringBuilder(); for (Map.Entry<String, Double> e : t.cost.entrySet()) sb.append(sb.length() > 0 ? ", " : "").append(fmt(e.getValue())).append(' ').append(matName(e.getKey())); return sb.toString(); }
  static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }
  /** what all the furniture of a design costs */
  public static LinkedHashMap<String, Double> need(Design d) {
    LinkedHashMap<String, Double> m = new LinkedHashMap<>(); for (Design.Furn f : d.furn) { Type t = of(f.t); if (t != null) for (Map.Entry<String, Double> e : t.cost.entrySet()) m.merge(e.getKey(), e.getValue(), Double::sum); } return m;
  }
  /** what is missing from the stock to add one more piece of this type ("" when it can be afforded) */
  public static String lacks(Type t) { StringBuilder sb = new StringBuilder(); for (Map.Entry<String, Double> e : t.cost.entrySet()) { double have = Roster.R.metalOf(e.getKey()); if (have + 1e-9 < e.getValue()) sb.append(sb.length() > 0 ? ", " : "").append(fmt(Math.ceil((e.getValue() - have) * 10) / 10)).append(' ').append(matName(e.getKey())); } return sb.toString(); }
}
