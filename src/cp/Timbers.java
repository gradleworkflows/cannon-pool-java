package cp;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static cp.Geo.clamp;

/** The ship woods (timbers.js): density, hardness, special effects, and the stats derived from them. */
public final class Timbers {
  private Timbers() {}
  public static final double OAK_JANKA = 6000;
  public static double timberDens(double kg) { return 0.26 * Math.pow(kg / 770, 1.2); }

  public static final class Timber {
    public int i; public String name, bot, use, note; public double kg, janka, shrink, sm, h, dens, hp, cost; public double[] col; public final HashMap<String, Double> fx = new HashMap<>(); public boolean iron;
    public double fx(String k) { Double v = fx.get(k); return v == null ? 0 : v; }       // 0 = the JS "undefined" (absent effect)
  }
  public static final ArrayList<Timber> STRUCT_MATS = new ArrayList<>();
  public static int OAK;
  public static int TIMBER_COUNT, METAL_COUNT, LATE0; static ArrayList<JsonValue> LATE_JSON = new ArrayList<>();
  static Timber fromJson(JsonValue t, int idx) {
    Timber x = new Timber(); x.i = idx; x.name = t.getString("name"); x.bot = t.getString("botanical_name", ""); x.use = t.getString("primary_use", ""); x.note = t.getString("special_attributes", "");
    x.kg = t.getDouble("density_kg_m3"); x.janka = t.getDouble("janka_hardness_n"); x.shrink = t.getDouble("radial_shrinkage_pct", 0); x.sm = t.getDouble("splinter_modifier", 0);
    JsonValue c = t.get("col"); x.col = new double[] { c.get(0).asDouble(), c.get(1).asDouble(), c.get(2).asDouble() };
    for (JsonValue f = t.get("fx").child; f != null; f = f.next) x.fx.put(f.name, f.asDouble());
    x.h = x.janka / OAK_JANKA; x.dens = timberDens(x.kg); x.hp = 56 * Math.pow(x.h, 0.55); x.cost = clamp(0.6 + 0.4 * Math.pow(x.h, 0.8), 0.7, 2.4); return x;
  }
  static void metal(String name, String bot, double kg, double h, double dens, double hp, double cost, double[] col, String use, String note) {
    Timber t = new Timber(); t.i = STRUCT_MATS.size(); t.name = name; t.bot = bot; t.kg = kg; t.janka = 0; t.shrink = 0; t.sm = 0; t.use = use; t.note = note; t.col = col; t.fx.put("load", 1.0); t.h = h; t.dens = dens; t.hp = hp; t.cost = cost; t.iron = true; STRUCT_MATS.add(t);
  }
  /** is this design wood number one of the metals? */
  public static boolean isMetal(int w) { return w >= TIMBER_COUNT && w < TIMBER_COUNT + METAL_COUNT; }
  /** the rarest woods: nobody has them unless the port itself sells them */
  public static boolean isUltra(int w) { return w >= LATE0 && w < STRUCT_MATS.size(); }

  static {
    try {
      InputStream in = Timbers.class.getResourceAsStream("/timbers.json");
      String s; try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) { StringBuilder sb = new StringBuilder(); String ln; while ((ln = r.readLine()) != null) sb.append(ln); s = sb.toString(); }
      JsonValue root = new JsonReader().parse(s); int idx = 0; ArrayList<JsonValue> late = new ArrayList<>();
      for (JsonValue t = root.child; t != null; t = t.next) {
        if (t.getBoolean("late", false)) { late.add(t); continue; }
        STRUCT_MATS.add(fromJson(t, idx++));
      }
      LATE_JSON = late;
    } catch (Exception e) { throw new RuntimeException("timbers.json: " + e); }
    TIMBER_COUNT = STRUCT_MATS.size();
    // the metals (design "wood" numbers TIMBER_COUNT and up): density is relative to the same scale as the woods (compressed: beams and decks are thin), hardness h, hp, price x oak; the hull takes them too (mat "iron" + the number)
    metal("Wrought iron", "wrought iron", 7800, 4.0, 1.15, 136, 2.2, new double[] { 120, 134, 152 }, "Heavy gun support", "Carries the heaviest guns; very heavy and dear.");
    metal("Cast iron", "cast iron", 7200, 3.4, 1.07, 100, 0.9, new double[] { 86, 88, 94 }, "Cheap iron work", "Cheap and heavy; strong when squeezed but brittle, flaws weaken it.");
    metal("Steel", "crucible steel", 7850, 5.2, 1.165, 190, 4.0, new double[] { 152, 158, 170 }, "The strongest metal", "The strongest and lightest for its strength; very dear.");
    metal("Copper", "copper", 8960, 1.8, 1.33, 80, 2.8, new double[] { 176, 104, 70 }, "Sheathing and fittings", "Soft and heavy but never rusts; poor strength for the price.");
    METAL_COUNT = STRUCT_MATS.size() - TIMBER_COUNT; LATE0 = STRUCT_MATS.size();       // the rarest woods come after the metals, so every saved ship keeps its wood and metal numbers
    for (JsonValue t : LATE_JSON) STRUCT_MATS.add(fromJson(t, STRUCT_MATS.size()));
    for (int k = 0; k < TIMBER_COUNT; k++) if (STRUCT_MATS.get(k).name.equals("English Oak")) { OAK = k; break; }
  }
  /** a wood number (design "wood" field) -> the timber, or null (Integer.MIN_VALUE = undefined) */
  public static Timber timberOf(int i) { return i >= 0 && (i < TIMBER_COUNT || isUltra(i)) ? STRUCT_MATS.get(i) : null; }
  public static Timber structOf(int i) { return i >= 0 && i < STRUCT_MATS.size() ? STRUCT_MATS.get(i) : STRUCT_MATS.get(OAK); }

  /** stats of a hull block: a timber overrides the plain oak numbers */
  public static final class MatInfo { public String name; public double dens, hp, cost; public double[] col; public int tex; public Timber timber; }
  public static MatInfo matOf(String mat, int wood) {
    MatInfo m = new MatInfo();
    if ("iron".equals(mat) && isMetal(wood)) { Timber mt = STRUCT_MATS.get(wood); m.name = mt.name; m.dens = mt.dens; m.hp = mt.hp; m.cost = mt.cost; m.col = mt.col; m.tex = Data.MATS.get("iron").tex; m.timber = mt; return m; }
    Timber t = "oak".equals(mat) ? timberOf(wood) : null;
    if (t != null) { m.name = t.name; m.dens = t.dens; m.hp = t.hp; m.cost = t.cost; m.col = t.col; m.tex = Data.MATS.get("oak").tex; m.timber = t; }
    else { Data.Mat b = Data.MATS.get(mat); m.name = b.name; m.dens = b.dens; m.hp = b.hp; m.cost = b.cost; m.col = b.col; m.tex = b.tex; }
    return m;
  }
  public static MatInfo matOf(Block b) { return matOf(b.mat, b.wood); }
  public static final HashMap<String, Double> NO_FX = new HashMap<>();
  /** special effects of a block's wood (blocks: mat "oak" + wood; others: wood only) */
  public static HashMap<String, Double> woodFx(String mat, int wood) { Timber t = isMetal(wood) ? STRUCT_MATS.get(wood) : timberOf(wood); return t != null ? t.fx : NO_FX; }
  public static double fx(HashMap<String, Double> m, String k) { Double v = m.get(k); return v == null ? 0 : v; }

  public static double mastWoodHp(int wood) { Timber t = timberOf(wood); return t != null ? Math.pow(t.h, 0.55) * orOne(t.fx("flex")) * (t.fx("brittle") != 0 ? 0.8 : 1) * orOne(t.fx("shear")) : 1; }
  public static double mastWoodMass(int wood) { Timber t = timberOf(wood); return t != null ? t.kg / 770 : 1; }
  private static double orOne(double v) { return v != 0 ? v : 1; }
}
