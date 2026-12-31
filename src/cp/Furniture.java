package cp;

import java.util.*;

/** Furniture of the rooms: flat front-view sprites (OBJ_ART "Furn_<id>") drawn in proportion to the crew (48 px = 1.7 m). Each piece costs materials from the player's stock
 *  (wood, ceramic and metals: Roster.metal holds them all, the shop sells them in GOODS). */
public final class Furniture {
  private Furniture() {}
  public static final class Type {
    public final String id, name; public final double w, h; public final boolean hang;
    /** what it does: a seat (comfort = how much faster a sitter recovers), cover (crew behind it are harder to shoot, 0..1 of the shots stopped), table (a sitter beside it is eating or writing: a little extra rest), storage (stowage units it holds) */
    public boolean seat, table; public double comfort = 1, cover, storage; public String role = ""; public double keep = 1; public int slots; public final LinkedHashMap<String, Double> cost = new LinkedHashMap<>();
    // slots: places for shot (a rack: two rows of five, see slotPos); role: the job that needs the piece; keep: how much longer food lasts in it than loose in the hold (< 1 = spoils slower)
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
    new Type("writing_table", "Writing table", 23.8, 21.2, false, "wood", 3, "bronze", 0.1),
    new Type("captain_desk", "Captain's desk", 42.3, 35.0, false, "wood", 4, "bronze", 0.2),
    new Type("captain_bed", "Four-poster bed", 56.4, 45.7, false, "wood", 6),
    new Type("peg_rack", "Peg rack", 41.7, 45.1, false, "wood", 2, "iron", 0.1),
    new Type("wardrobe", "Wardrobe", 49.0, 56.4, false, "wood", 6, "iron", 0.2),
    new Type("nav_desk", "Navigator's chart desk", 42.3, 35.0, false, "wood", 4, "bronze", 0.6),
    new Type("chest_of_drawers", "Wide chest of drawers", 36.7, 28.2, false, "wood", 4, "bronze", 0.3),
    new Type("chart_table", "Chart table", 39.5, 28.0, false, "wood", 3, "bronze", 0.2),
    new Type("bookcase", "Bookcase", 47.9, 56.4, false, "wood", 5),
    new Type("writing_desk", "Writing desk", 36.7, 31.9, false, "wood", 3, "bronze", 0.1),
    new Type("glazed_cabinet", "Glazed cabinet", 53.2, 53.6, false, "wood", 5, "ceramic", 1),
    new Type("galley_stove", "Galley stove", 42.4, 39.5, false, "wood", 1, "iron", 3),
    new Type("kitchen_table", "Kitchen worktable", 45.1, 25.4, false, "wood", 3),
    new Type("pantry", "Pantry cupboard", 52.1, 42.3, false, "wood", 5, "ceramic", 1),
    new Type("operating_table", "Operating table", 47.9, 22.6, false, "wood", 4, "iron", 0.3),
    new Type("instrument_table", "Surgeon's instrument table", 28.2, 25.3, false, "wood", 2, "iron", 0.4),
    new Type("apothecary", "Apothecary cabinet", 29.5, 36.7, false, "wood", 4, "ceramic", 1, "bronze", 0.2),
    new Type("washstand", "Washstand", 25.4, 25.2, false, "wood", 2, "ceramic", 1),
    new Type("iron_chest", "Iron-bound chest", 31.0, 20.7, false, "wood", 2, "iron", 0.8),
    new Type("long_table", "Long mess table", 62.0, 29.0, false, "wood", 4),
    new Type("settle_bench", "Settle bench", 36.7, 27.1, false, "wood", 3),
    new Type("ball_rack", "Cannonball rack", 36.7, 18.9, false, "wood", 3, "iron", 0.3),
    new Type("bar_rack", "Bar-shot rack (brass-edged)", 14.7, 42.0, false, "wood", 2, "bronze", 0.2),
    new Type("weapon_rack", "Weapon rack (the captain changes his weapon here)", 40.0, 40.0, false, "wood", 3, "iron", 0.3),
    new Type("oil_lamp", "Brass oil lamp", 11.0, 17.3, false, "bronze", 0.3, "ceramic", 0.2),
    new Type("hanging_lamp", "Ship's hanging lamp", 12.0, 22.0, true, "bronze", 0.4, "iron", 0.1),
    new Type("candle", "Brass candlestick", 7.0, 17.5, false, "bronze", 0.05),
    new Type("bar_rack_iron", "Bar-shot rack (iron-edged)", 14.7, 42.0, false, "wood", 2, "iron", 0.3),
    new Type("stool", "Stool", 13, 15, false, "wood", 1),
    new Type("day_bed", "Day bed", 52, 22, false, "wood", 3),
    new Type("ship_locker", "Ship's locker", 20, 40, false, "wood", 3, "iron", 0.1),
    new Type("hat_stand", "Hat and coat stand", 11, 50, false, "wood", 1, "bronze", 0.1),
    new Type("chart_chest", "Chart chest", 34, 16, false, "wood", 3, "bronze", 0.2),
    new Type("barrel_table", "Barrel table", 18, 22, false, "wood", 2, "iron", 0.2),
    new Type("card_table", "Card table", 26, 20, false, "wood", 2),
    new Type("globe_stand", "Globe on a stand", 16, 34, false, "wood", 2, "bronze", 0.2),
    new Type("grandfather_clock", "Long-case clock", 10, 56, false, "wood", 4, "bronze", 0.3),
    new Type("spice_cabinet", "Spice cabinet", 14, 18, false, "wood", 1, "bronze", 0.1),
    new Type("officers_trunk", "Officer's trunk", 26, 16, false, "wood", 2, "iron", 0.2),
    new Type("lectern", "Lectern", 14, 34, false, "wood", 1),
    new Type("ladder_back_chair", "Ladder-back chair", 15, 27, false, "wood", 1),
    new Type("hanging_mirror", "Gilt mirror", 14, 20, true, "bronze", 0.2),
    new Type("domestic_chair", "Domestic chair", 16, 27, false, "wood", 2),
    new Type("windsor_chair", "Windsor chair", 16, 27, false, "wood", 2),
    new Type("folding_chair", "Folding chair", 15, 24, false, "wood", 1, "bronze", 0.1),
    new Type("concertina_chair", "Concertina chair", 17, 26, false, "wood", 1, "bronze", 0.1),
    new Type("mess_bench", "Mess bench", 44, 15, false, "wood", 2),
    new Type("built_in_bench", "Built-in bench", 52, 24, false, "wood", 4),
    new Type("transom_bench", "Transom bench (with locker)", 60, 24, false, "wood", 4, "bronze", 0.1),
    new Type("captain_dining_table", "Captain's dining table", 56, 27, false, "wood", 4),
    new Type("wardroom_table", "Wardroom dining table", 70, 28, false, "wood", 5),
    new Type("navigation_table", "Navigation table", 44, 31, false, "wood", 4, "bronze", 0.3),
    new Type("davenport_desk", "Davenport desk", 28, 31, false, "wood", 3, "bronze", 0.1),
    new Type("lap_desk", "Lap desk", 14, 8, false, "wood", 1, "bronze", 0.05),
    new Type("writing_slope", "Writing slope", 15, 9, false, "wood", 1, "bronze", 0.05),
    new Type("campaign_chest", "Campaign chest of drawers", 28, 22, false, "wood", 3, "bronze", 0.2),
    new Type("buffet_cupboard", "Buffet cupboard", 38, 37, false, "wood", 4, "ceramic", 0.5),
    new Type("built_in_berth", "Built-in berth", 58, 37, false, "wood", 5),
    new Type("cot_frame", "Cot frame", 52, 24, false, "wood", 2, "bronze", 0.1) };
  static { for (Type t : TYPES) switch (t.id) {
      case "armchair": t.seat = true; t.comfort = 1.6; break; case "settle_bench": t.seat = true; t.comfort = 1.2; break;
      case "wing_chair": t.seat = true; t.comfort = 2.0; break;
      case "side_chair": t.seat = true; t.comfort = 1.0; break;
      case "stool": t.seat = true; t.comfort = 0.6; break; case "day_bed": t.seat = true; t.comfort = 1.5; break; case "ladder_back_chair": t.seat = true; t.comfort = 0.9; break; case "domestic_chair": t.seat = true; t.comfort = 1.0; break; case "windsor_chair": t.seat = true; t.comfort = 1.2; break;
      case "folding_chair": t.seat = true; t.comfort = 0.8; break; case "concertina_chair": t.seat = true; t.comfort = 0.9; break;
      case "mess_bench": t.seat = true; t.comfort = 0.7; break; case "built_in_bench": t.seat = true; t.comfort = 1.3; break; case "transom_bench": t.seat = true; t.comfort = 1.4; t.storage = 30; break;
      case "mess_table": case "dropleaf_table": case "tilt_table": case "lowboy_table": case "writing_table": case "dressing_table": case "long_table": case "kitchen_table": case "writing_desk": case "captain_desk": case "chart_table": case "nav_desk": case "captain_dining_table": case "wardroom_table": case "card_table": case "barrel_table": case "lectern": case "navigation_table": case "davenport_desk": case "lap_desk": case "writing_slope": t.table = true; break;
      default: }
    for (Type t : TYPES) switch (t.id) {   // the job that needs the piece: without it that job cannot be done
      case "galley_stove": case "kitchen_table": case "pantry": t.role = "cook"; break;
      case "operating_table": case "instrument_table": case "apothecary": case "washstand": t.role = "surgeon"; break;
      case "ball_rack": t.role = "gunner"; t.slots = 10; break; case "bar_rack": case "bar_rack_iron": t.role = "gunner"; t.slots = 5; break;
      case "nav_desk": case "chart_table": case "navigation_table": case "chart_chest": case "globe_stand": t.role = "sailing_master"; break; case "writing_desk": case "captain_desk": case "davenport_desk": case "lap_desk": case "writing_slope": t.role = "purser"; break; default: }
    for (Type t : TYPES) switch (t.id) {   // cover: tall solid pieces; storage: what the chests and cupboards hold (sailor-days of stores)
      case "secretary": case "highboy": case "galley_dresser": t.cover = 0.5; break;
      case "cask": case "bachelor_chest": case "sideboard": case "buffet_cupboard": case "campaign_chest": t.cover = 0.35; break; default: }
    for (Type t : TYPES) switch (t.id) {
      case "cask": t.storage = 40; break; case "sea_chest": t.storage = 25; break; case "bachelor_chest": t.storage = 30; break; case "highboy": t.storage = 60; break; case "secretary": t.storage = 45; break;
      case "galley_dresser": case "sideboard": t.storage = 20; break; case "buffet_cupboard": t.storage = 30; break; case "campaign_chest": t.storage = 22; break; case "ship_locker": t.storage = 28; break; case "chart_chest": t.storage = 15; break; case "officers_trunk": t.storage = 24; break; case "spice_cabinet": t.storage = 8; break; case "davenport_desk": t.storage = 12; break; case "pantry": t.storage = 70; t.keep = 0.5; break; case "apothecary": t.storage = 20; break; case "iron_chest": t.storage = 35; t.keep = 0.8; break; case "wardrobe": t.storage = 30; break; case "chest_of_drawers": t.storage = 30; break; case "bookcase": case "glazed_cabinet": t.storage = 15; break; case "meat_safe": t.storage = 35; t.keep = 0.6; break; case "plate_rack": t.storage = 10; break; default: } }
  /** where the shot of a rack lies: centre of slot i (0..9: top row left to right, then the bottom row) as a fraction of the sprite's width and height, and a ball's diameter as a fraction of its width */
  public static final double[] SLOT_X = { 0.169, 0.338, 0.504, 0.665, 0.829 }, SLOT_Y = { 0.21, 0.595 }; public static final double SLOT_D = 0.1434;
  /** the bar-shot racks: two uprights with the bar shot standing between them with the bar pointing at the viewer (z), so each one is seen end-on as a small ball, half the sprite's width across; 5 piled on each other from the bottom, no gap */
  public static final double BAR_D = 0.5 * 89 / 254.0, BAR_FOOT = 0.03;   // a bar shot's diameter as a fraction of the rack's height; the shot are piled on each other with no gap, the lowest on the rack's foot
  public static boolean barRack(Type t) { return t.id.startsWith("bar_rack"); }
  public static double[] barPos(int i) { return new double[] { 0.5, 1 - BAR_FOOT - BAR_D * (i + 0.5) }; }
  public static double[] slotPos(int i) { return new double[] { SLOT_X[i % 5], SLOT_Y[(i / 5) % 2] }; }
  /** stowage units the furniture of a design holds */
  public static double stowage(Design d) { double n = 0; for (Design.Furn f : d.furn) { Type t = of(f.t); if (t != null) n += t.storage; } return n; }
  /** light given by a piece: {radius px, strength 0..1, flame height as a fraction of the sprite (from its foot; hanging: from its hook), flicker 0..1}; null = none */
  public static double[] light(Type t) { switch (t.id) { case "candle": return new double[] { 70, 0.55, 0.82, 0.9 }; case "oil_lamp": return new double[] { 120, 0.8, 0.62, 0.35 }; case "hanging_lamp": return new double[] { 140, 0.85, 0.62, 0.45 }; default: return null; } }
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
