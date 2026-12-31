import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** LifeSim ship.json minutes : a whole crew lives on a ship with layers for some minutes (sleep, jobs, wounds, alarm); it logs where everybody is and what he does, and finds the stuck ones */
public class LifeSim {
  static Design withBeds(String js) { Map<String, Object> m = Js.O(Js.parse(js)); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> mm = Js.O(Js.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json))); Quarters.auto(mm); Design dB = Design.parse(Js.str(mm));
    Design dA = withBeds(new String(Files.readAllBytes(Paths.get(a[0])))); double minutes = a.length > 1 ? Double.parseDouble(a[1]) : 5;
    Squad.DARK = 0; Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); Body p = World.S.player; Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q;
    System.out.println("crew " + q.crew.size() + " layers " + (q.layers == null ? 0 : q.layers.length) + " links " + (q.net == null ? 0 : q.net.links.size()) + " beds " + dA.beds.size());
    if (System.getProperty("scan") != null) { StringBuilder ok = new StringBuilder(); for (int x = -300; x <= 560; x += 20) { Design.Furn f = new Design.Furn(); f.t = "galley_stove"; f.x = x; f.y = 472; dA.furn.add(f); if (q.cookSpots("stove").size() > 0) ok.append(x).append(' '); dA.furn.remove(f); } System.out.println("stove ok at x: " + ok); }
    { int nd = q.nav.nearest(330, 472, 100); double[] np = q.nav.nodes.get(nd); for (int k = 0; k < 3; k++) { Design.Furn fr = new Design.Furn(); fr.t = new String[] { "galley_stove", "kitchen_table", "pantry" }[k]; fr.x = np[0] + 30 + 24 * k; fr.y = np[1]; p.idz.furn.add(fr); } if (System.getProperty("casks") != null) for (int k = 0; k < 3; k++) { Design.Furn fr = new Design.Furn(); fr.t = "cask"; fr.x = np[0] - 40 - 30 * k; fr.y = np[1]; p.idz.furn.add(fr); } }
    if (System.getProperty("multi") != null) { for (Squad ly : q.layers) if (ly != null && ly != q) { int nd = ly.nav.nearest(330, 472, 100); double[] np = ly.nav.nodes.get(nd); for (int k = 0; k < 3; k++) { Design.Furn fr = new Design.Furn(); fr.t = new String[] { "galley_stove", "kitchen_table", "pantry" }[k]; fr.x = np[0] + 30 + 24 * k; fr.y = np[1]; ly.nav.d.furn.add(fr); } }
      int cj = 0, sj = 0; for (Crew c : q.crew) if (c.sailor != null && c.sailor.job == null) { if (cj < 1 && System.getProperty("onecook") == null) { c.sailor.job = "cook"; cj++; } else if (sj < 1) { c.sailor.job = "surgeon"; sj++; } } }
    System.out.println("stove role " + Furniture.of("galley_stove").role + " table role " + Furniture.of("kitchen_table").role); System.out.println("cook spots (stove/table/pantry) " + q.cookSpotsDbg()); Map<String, Integer> jobs = new TreeMap<>(); for (Crew c : q.crew) jobs.merge(c.sailor == null ? "-" : String.valueOf(c.sailor.job), 1, Integer::sum); System.out.println("jobs " + jobs);
    if (System.getProperty("nomeds") != null) for (Squad ly : q.layers) if (ly != null) { ly.stores.total(Stores.MED); for (int i = 0; i < ly.stores.held.length; i++) if (Stores.kind(Furniture.of(ly.dz().furn.get(i).t)) == Stores.MED) ly.stores.held[i] = 0; }
    double food0 = q.stores.total(Stores.FOOD); int n = q.crew.size(); double dt = 1 / 30.0; int steps = (int) (minutes * 60 / dt);
    Map<Crew, int[]> modeT = new HashMap<>(); Map<Crew, int[]> layerT = new HashMap<>(); Map<Crew, Integer> cross = new HashMap<>(), lastL = new HashMap<>(); Map<Crew, double[]> still = new HashMap<>(); Map<Crew, Double> worstStill = new HashMap<>(); Map<Crew, Double> dist = new HashMap<>(); Map<Crew, double[]> lastP = new HashMap<>();
    for (Crew c : q.crew) { modeT.put(c, new int[16]); layerT.put(c, new int[4]); lastL.put(c, c.layerNo()); cross.put(c, 0); still.put(c, new double[] { c.x, c.y, 0 }); worstStill.put(c, 0.0); dist.put(c, 0.0); lastP.put(c, new double[] { c.x, c.y }); }
    int[] busyL = new int[4]; int nb = 0; int nan = 0, surg = 0, curtain = 0, cook = 0; double maxCur = 0; boolean woundedOnce = false; HashSet<Integer> doorQ = new HashSet<>(); int maxAtDoor = 0;
    for (int f = 0; f < steps; f++) { double t = f * dt;
      if (Math.abs(t - 90) < dt / 2) { int wn = System.getProperty("multi") != null ? 3 : 1; for (Crew pat : q.crew) { if (wn <= 0) break; if (pat.sailor == null || "surgeon".equals(pat.sailor.job) || pat.hp < pat.maxHp) continue; wn--; { pat.hp = pat.maxHp * 0.35; System.out.println("t=90 wounded " + pat.sailor.name + " (layer " + pat.layerNo() + ")"); } } }
      if (Math.abs(t - 200) < dt / 2) { q.alarm(true); System.out.println("t=200 ALARM"); }
      if (Math.abs(t - 260) < dt / 2) { q.alarm(false); System.out.println("t=260 alarm off"); }
      if (System.getProperty("urgent") != null && Math.abs(t - 150) < dt / 2) { for (Crew c : q.crew) if (c.kitchen()) { c.dropGalley(); c.cookCool = 70; System.out.println("t=150 the cook is called away for 70 s"); } }
      if (Math.abs(t - minutes * 60 * 0.75) < dt / 2) { Squad.DARK = 1; System.out.println("t=" + Math.round(t) + " night falls"); }
      q.update(dt); for (Squad ly : q.layers == null ? new Squad[] { q } : q.layers) if (ly != null) { maxCur = Math.max(maxCur, ly.surgery.curtain); if (ly.surgery.busy()) { surg++; busyL[Math.min(3, ly.layerNo)]++; } } if (nb > 1) {} int atDoor = 0;
      for (Crew c : q.crew) { if (Double.isNaN(c.x + c.y)) { nan++; continue; } modeT.get(c)[Math.min(15, c.mode)]++; layerT.get(c)[Math.min(3, c.layerNo())]++;
        if (c.layerNo() != lastL.get(c)) { cross.merge(c, 1, Integer::sum); lastL.put(c, c.layerNo()); }
        double[] lp = lastP.get(c); dist.merge(c, Math.hypot(c.x - lp[0], c.y - lp[1]), Double::sum); lp[0] = c.x; lp[1] = c.y;
        double[] st = still.get(c); if (Math.hypot(c.x - st[0], c.y - st[1]) < 1) { st[2] += dt; if (st[2] > worstStill.get(c) && c.mode != Crew.M_SLEEP) worstStill.put(c, st[2]); } else { st[0] = c.x; st[1] = c.y; st[2] = 0; }
        if (c.xr != null) atDoor++; }
      maxAtDoor = Math.max(maxAtDoor, atDoor); }
    { int asl = 0, ret = 0; for (Crew c : q.crew) { if (c.mode == Crew.M_SLEEP) asl++; if (c.mode == Crew.M_RETURN) ret++; } System.out.println("at the end: asleep " + asl + ", walking to bed " + ret + " of " + q.crew.size()); }
    System.out.println("stores: food " + Math.round(q.stores.total(Stores.FOOD)) + " (start " + Math.round(food0) + "), pantries refilled " + Stores.hauls + " times, medicine " + Math.round(q.stores.total(Stores.MED)) + ", doses used " + Stores.meds + ", empty cabinet " + Stores.noMed);
    System.out.println("galley: dishes started " + Galley.started + ", served " + Galley.served + " (" + Galley.portions + " portions), burnt " + Galley.burnt + ", stock " + Math.round(q.galley.stock * 10) / 10.0 + ", hunger owed " + Math.round(q.galley.demand * 10) / 10.0);
    if (System.getProperty("glog") != null) for (String l : Galley.LOG) System.out.println("  G " + l);
    String[] mn = { "sleep", "muster", "stand", "watch", "fight", "flee", "return", "dead", "water", "raid", "fire", "keg", "player", "cook", "care", "x" };
    System.out.println("surgery seconds per layer " + Math.round(busyL[0] * dt) + "/" + Math.round(busyL[1] * dt)); System.out.println("NaN " + nan + ", surgery busy " + surg * dt + " s, max curtain " + maxCur + ", most men on a door route at once " + maxAtDoor);
    System.out.printf("%-12s %-5s %-6s %6s %6s %6s  %s%n", "job", "layer", "cross", "dist", "stillS", "bedL", "seconds per mode");
    for (Crew c : q.crew) { StringBuilder sb = new StringBuilder(); int[] mt = modeT.get(c); for (int i = 0; i < mt.length; i++) if (mt[i] > 0) sb.append(mn[Math.min(i, mn.length - 1)]).append(' ').append(Math.round(mt[i] * dt)).append("  "); int[] lt = layerT.get(c);
      System.out.printf("%-12s %-5d %-6d %6.0f %6.0f %6d  %s | layers %d/%d/%d%n", c.sailor == null ? "-" : String.valueOf(c.sailor.job), c.layerNo(), cross.get(c), dist.get(c), worstStill.get(c), c.bedLayer, sb, Math.round(lt[0] * dt), Math.round(lt[1] * dt), Math.round(lt[2] * dt)); }
  }
}
