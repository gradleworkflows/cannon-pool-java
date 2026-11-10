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
  public static int TIMBER_COUNT;

  static {
    try {
      InputStream in = Timbers.class.getResourceAsStream("/timbers.json");
      String s; try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) { StringBuilder sb = new StringBuilder(); String ln; while ((ln = r.readLine()) != null) sb.append(ln); s = sb.toString(); }
      JsonValue root = new JsonReader().parse(s); int idx = 0;
      for (JsonValue t = root.child; t != null; t = t.next) {
        Timber x = new Timber(); x.i = idx++; x.name = t.getString("name"); x.bot = t.getString("botanical_name", ""); x.use = t.getString("primary_use", ""); x.note = t.getString("special_attributes", "");
        x.kg = t.getDouble("density_kg_m3"); x.janka = t.getDouble("janka_hardness_n"); x.shrink = t.getDouble("radial_shrinkage_pct", 0); x.sm = t.getDouble("splinter_modifier", 0);
        JsonValue c = t.get("col"); x.col = new double[] { c.get(0).asDouble(), c.get(1).asDouble(), c.get(2).asDouble() };
        for (JsonValue f = t.get("fx").child; f != null; f = f.next) x.fx.put(f.name, f.asDouble());
        x.h = x.janka / OAK_JANKA; x.dens = timberDens(x.kg); x.hp = 56 * Math.pow(x.h, 0.55); x.cost = clamp(0.6 + 0.4 * Math.pow(x.h, 0.8), 0.7, 2.4);
        STRUCT_MATS.add(x);
      }
    } catch (Exception e) { throw new RuntimeException("timbers.json: " + e); }
    TIMBER_COUNT = STRUCT_MATS.size();
    Timber iron = new Timber(); iron.i = TIMBER_COUNT; iron.name = "Iron"; iron.bot = "wrought iron"; iron.kg = 7800; iron.janka = 40000; iron.shrink = 0; iron.sm = 0; iron.use = "Heavy gun support"; iron.note = "Carries the heaviest guns; very heavy and dear.";
    iron.col = new double[] { 120, 134, 152 }; iron.fx.put("load", 1.0); iron.h = 4; iron.dens = 1.15; iron.hp = 136; iron.cost = 2.2; iron.iron = true; STRUCT_MATS.add(iron);
    for (int k = 0; k < TIMBER_COUNT; k++) if (STRUCT_MATS.get(k).name.equals("English Oak")) { OAK = k; break; }
  }
  /** a wood number (design "wood" field) -> the timber, or null (Integer.MIN_VALUE = undefined) */
  public static Timber timberOf(int i) { return i >= 0 && i < TIMBER_COUNT ? STRUCT_MATS.get(i) : null; }
  public static Timber structOf(int i) { return i >= 0 && i < STRUCT_MATS.size() ? STRUCT_MATS.get(i) : STRUCT_MATS.get(OAK); }

  /** stats of a hull block: a timber overrides the plain oak numbers */
  public static final class MatInfo { public String name; public double dens, hp, cost; public double[] col; public int tex; public Timber timber; }
  public static MatInfo matOf(String mat, int wood) {
    Timber t = "oak".equals(mat) ? timberOf(wood) : null; MatInfo m = new MatInfo();
    if (t != null) { m.name = t.name; m.dens = t.dens; m.hp = t.hp; m.cost = t.cost; m.col = t.col; m.tex = Data.MATS.get("oak").tex; m.timber = t; }
    else { Data.Mat b = Data.MATS.get(mat); m.name = b.name; m.dens = b.dens; m.hp = b.hp; m.cost = b.cost; m.col = b.col; m.tex = b.tex; }
    return m;
  }
  public static MatInfo matOf(Block b) { return matOf(b.mat, b.wood); }
  public static final HashMap<String, Double> NO_FX = new HashMap<>();
  /** special effects of a block's wood (blocks: mat "oak" + wood; others: wood only) */
  public static HashMap<String, Double> woodFx(String mat, int wood) { Timber t = "oak".equals(mat) ? timberOf(wood) : timberOf(wood); return t != null ? t.fx : NO_FX; }
  public static double fx(HashMap<String, Double> m, String k) { Double v = m.get(k); return v == null ? 0 : v; }

  public static double mastWoodHp(int wood) { Timber t = timberOf(wood); return t != null ? Math.pow(t.h, 0.55) * orOne(t.fx("flex")) * (t.fx("brittle") != 0 ? 0.8 : 1) * orOne(t.fx("shear")) : 1; }
  public static double mastWoodMass(int wood) { Timber t = timberOf(wood); return t != null ? t.kg / 770 : 1; }
  private static double orOne(double v) { return v != 0 ? v : 1; }
}
