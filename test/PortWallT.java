import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import cp.port.*; import java.nio.file.*; import java.util.*;
/** how often the captain is stopped: per layer, the free run before a wall (walking along the layer, new rule) and the share of positions where a step in / out to the next layer is refused. PortWallT port [stride] */
public class PortWallT { public static void main(String[] a) throws Exception { Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen();
  com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m));
  ps.open(a[0]); Island I = ps.isl; int L = I.L, hz = I.hz; double x0 = ps.minX(), x1 = ps.maxX(); int B = 6, nb = (int) ((x1 - x0) / B) + 1; double stepX = 3.2;
  System.out.println(a[0] + ": layers " + L + ", harbour " + hz + ", x " + (int) x0 + ".." + (int) x1 + "   (a 'run' = distance walked along a layer before a wall or the sea stops you)");
  System.out.println("  z   land%  wall-or-sea blocks/1000px   median run   shortest 10% run   step-in refused   step-out refused   (refused = target is sea or > " + (int) PortScreen.STEP_Z + " units away)");
  for (int z = 0; z < L; z++) { int land = 0, blocks = 0, inNo = 0, outNo = 0, tot = 0; ArrayList<Double> runs = new ArrayList<>(); double run = 0; boolean prevOk = false;
    for (int i = 0; i < nb - 1; i++) { double x = x0 + i * B, g = I.walk(x, z); boolean here = z == hz || g >= 2; if (here) land++;
      if (!here) { if (prevOk && run > 0) runs.add(run); run = 0; prevOk = false; continue; }
      ps.capX = x; ps.capZ = z; ps.capH = g; boolean wall = ps.wall(x + B, stepX) || (z != hz && I.walk(x + B, z) < 2); if (wall) { blocks++; if (run > 0) runs.add(run); run = 0; } else run += B; prevOk = true;
      tot++; for (int dz = -1; dz <= 1; dz += 2) { int nz = z + dz; if (nz < 0 || nz >= L) continue; double tg = I.walk(x, nz); boolean ok = tg >= 2 && Math.abs(tg - g) <= PortScreen.STEP_Z; if (!ok) { if (dz > 0) inNo++; else outNo++; } } }
    if (run > 0) runs.add(run); Collections.sort(runs); double med = runs.isEmpty() ? 0 : runs.get(runs.size() / 2), p10 = runs.isEmpty() ? 0 : runs.get((int) (runs.size() * 0.1));
    System.out.printf("%3d  %5.1f  %8.2f                  %9.0f   %12.0f        %5.1f%%             %5.1f%%%n", z, 100.0 * land / (nb - 1), 1000.0 * blocks / ((nb - 1) * (double) B), med, p10, 100.0 * inNo / Math.max(1, tot), 100.0 * outNo / Math.max(1, tot)); } } }
