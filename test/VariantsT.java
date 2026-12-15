import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** Variants: a rolled copy of a base ship keeps its ropes tied and stays sailable, the original is untouched, and the rolls stay inside the limits */
public class VariantsT {
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    Art0.load(); Rng.seedM32(3); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    String names = ""; for (Data.Cannon c : Data.CANNONS) if (c != null && !c.forged) { names += (names.isEmpty() ? "" : ",") + "\"" + c.name + "\""; if (names.length() > 160) break; }
    java.util.Map<String, Object> mm = cp.yard.Js.O(cp.yard.Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); cp.yard.Quarters.auto(mm); String js = cp.yard.Js.str(mm); String[] pool = names.split(","); String small = pool[0] + "," + pool[1], heavy = pool[pool.length - 1];
    js = js.substring(0, js.length() - 1) + ",\"variants\":{\"gunPool\":[" + small + "],\"richPool\":[" + heavy + "],\"gunSwap\":0.5,\"grandGuns\":999,\"richChance\":0.5}}";
    Design base = Design.parse(js); String before = base.raw.toJson(JsonWriter.OutputType.json); int bunks = new Nav(base).bunks();
    int[] ints = new int[3]; int rich = 0, swapped = 0, taller = 0, shorter = 0, wider = 0, runs = 150; double minFill = 9, maxFill = 0, minLo = 9, maxHi = 0, maxWear = 0; boolean allTied = true, orig = true, indep = true, sails = true;
    String baseTies = Variants.ties(base, -base.fwdSign());
    for (int i = 0; i < runs; i++) {
      Design d = Variants.dress(base, new Random((1000 + i) * 0x9E3779B97F4A7C15L), -base.fwdSign()); Variants.Roll v = d.roll; if (v == null) { ok(false, "a roll was made"); return; }
      ints[v.intent]++; if (v.rich) rich++; swapped += v.swapped; minFill = Math.min(minFill, v.crewFill); maxFill = Math.max(maxFill, v.crewFill); minLo = Math.min(minLo, v.skillLo); maxHi = Math.max(maxHi, v.skillHi); maxWear = Math.max(maxWear, v.wear);
      if (v.mastK > 1.0 && d.masts.get(1).h > base.masts.get(1).h) taller++; if (v.mastK < 1.0 && d.masts.get(1).h < base.masts.get(1).h) shorter++; if (v.sailK > 1.01 && Sails.sailWide(d.masts.get(1), 0) > 1.01) wider++;
      allTied &= Variants.ties(d, -base.fwdSign()).equals(baseTies); orig &= base.raw.toJson(JsonWriter.OutputType.json).equals(before) && d != base && d.masts != base.masts;
      Body b = Body.make(d, 1); sails &= b.masts.size() == base.masts.size() && Sails.sailLive(b.masts.get(1)) > 0; if (i == 0) System.out.println("   first roll: " + v);
    }
    ok(allTied, "every roll keeps all ropes tied the way the base ship has them (" + runs + " rolls)"); ok(orig, "the base design is never changed and each roll is its own copy"); ok(sails, "a rolled ship builds into a body with working sails");
    ok(minFill >= 0.5 && maxFill <= 1.0, "crew fill within limits: " + String.format("%.2f..%.2f", minFill, maxFill) + " of " + bunks + " bunks"); ok(minLo >= 0.04 && maxHi <= 0.95 && minLo < 0.25 && maxHi > 0.5, "crew skill varies between ships: " + String.format("%.2f..%.2f", minLo, maxHi));
    ok(maxWear > 0.05, "condition varies (worst wear " + String.format("%.2f", maxWear) + ")"); Variants.Roll bigRoll = Variants.dress(Design.parse(js.substring(0, js.length() - 1).replace("\"grandGuns\":999", "\"grandGuns\":3") + "}"), new Random(2), -1).roll; ok(bigRoll.intent >= 0 && bigRoll.wealth > 1.5, "a big ship is worth about three times as much (wealth " + String.format("%.1f", bigRoll.wealth) + ")");
    ok(ints[0] > 0 && ints[1] > 0 && ints[2] == 0, "a small ship is a robber or a killer, never grand: " + Arrays.toString(ints) + " (robber " + ints[0] + ")");
    ok(rich > 20 && rich < 130, "some ships are rich corsairs with a heavy gun: " + rich + " of " + runs); ok(swapped > 100, "guns are swapped from the type's own list: " + swapped); ok(taller > 10 && shorter > 10, "mast heights vary both ways (" + taller + " taller, " + shorter + " shorter)"); ok(wider > 10, "sails vary in size (" + wider + " wider)");
    // the same roll twice is the same ship (seeded)
    Design x = Variants.dress(base, new Random(7), -1), y = Variants.dress(base, new Random(7), -1); ok(x.roll.toString().equals(y.roll.toString()) && x.masts.get(1).h == y.masts.get(1).h, "the same seed gives the same ship");
    // off: the base ship comes back as it is
    Variants.ON = false; ok(Variants.dress(base, new Random(1), -1) == base, "switched off, nothing changes"); Variants.ON = true;
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); }
  static class Art0 { static void load() throws Exception { cp.draw.Art.load("res/art"); } }
}
