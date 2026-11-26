import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RodmanLoadT: a Rodman (and a Mallet) put on player mounts, emptied, must be loaded by the crew (crane + ram) within a few minutes */
public class RodmanLoadT {
  public static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    int type = a.length > 0 ? Integer.parseInt(a[0]) : 11; Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = 400;
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    ArrayList<Body.Gun> mine = new ArrayList<>(); int f0 = 1800; HashSet<String> steps = new HashSet<>(); int loadedAt = -1;
    for (int f = 0; f <= 12000; f++) {
      bt.frame(1.0 / 60, in); World S = World.S; Body p = S.player; Squad q = p.squad; if (q == null) continue; for (Body.Gun g : p.cannons) if (g.svc && !Double.isNaN(g.want)) g.aim = g.want;
      if (f == f0) { int k = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc && k < 40) { if (type >= 0) { g.type = type; g.lastAmmo = -1; } g.loaded = false; mine.add(g); k++; } System.out.println("converted " + mine.size() + " guns to type " + type); }
      if (f > f0) { for (GunService.Job j : q.guns.jobs) steps.add("step" + j.step + (j.refill ? "R" : "")); if (loadedAt < 0) for (Body.Gun g : mine) if (g.loaded) { loadedAt = f; System.out.println("gun loaded at frame " + f + " (" + (f - f0) / 60 + " s)"); } }
      if (f > f0 && f % 2000 == 0) { StringBuilder sb = new StringBuilder(); for (GunService.Job j : q.guns.jobs) sb.append(" job(step " + j.step + " team " + j.team.size() + " t " + (int) j.t + ")"); System.out.println("f " + f + " loaded " + mine.stream().filter(g -> g.loaded).count() + "/" + mine.size() + " jobs" + sb); }
    }
    { World S = World.S; Squad q = S.player.squad; int sh = 0; for (Body.Gun g : mine) if (!g.loaded) { if (sh++ > 3) break; int ii = q.guns.shotIdx(g); Data.Ammo am = ii >= 0 ? Data.AMMO_ITEMS[ii] : null; System.out.println("unloaded gun at " + (int) g.mx + "," + (int) g.my + " alive " + g.alive + " svc " + g.svc + " shot " + (am == null ? "-" : am.name) + " inv " + (ii < 0 ? -1 : S.inv[ii]) + " node " + q.guns.gunNode(g) + " kg " + (am == null ? 0 : GunCrew.shotKg(Data.CANNONS[g.type], am)) + " need " + (am == null ? 0 : Math.max(GunCrew.haulTeam(GunCrew.shotKg(Data.CANNONS[g.type], am)), GunCrew.serveCrew(GunCrew.shotKg(Data.CANNONS[g.type], am)))) + " crew " + q.crew.size()); } }
    System.out.println("steps seen " + steps);
    int n = 0; for (Body.Gun g : mine) if (g.loaded) n++; System.out.println(n > 0 ? "ok   a heavy gun was loaded by the crew" : "FAIL no heavy gun got loaded");
  }
}
