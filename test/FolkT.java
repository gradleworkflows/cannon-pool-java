import com.badlogic.gdx.utils.*; import java.nio.file.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import cp.yard.*; import com.badlogic.gdx.Input; import java.util.*;
/** FolkT: villagers spawn, wander on dry ground, go in at night, react to a blow */
public class FolkT { public static void main(String[] a) throws Exception { PortScreen.FAR_CACHE = false; Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m)); } ps.open(a.length > 0 ? a[0] : "aurelia");
  ps.dtOverride = 1 / 60.0; Ui ui = new Ui(); int bad = 0;
  System.out.println("hz " + ps.isl.hz + " L " + ps.isl.L); for (int z = 0; z < ps.isl.L; z++) { int c = 0, g = 0; for (Island.B b : ps.isl.city(z)) { if (b.kind <= 2) c++; if (b.gray) g++; } if (c > 0) System.out.print(" z" + z + ":" + c + (g > 0 ? "g" + g : "")); } System.out.println();
  for (int z = 9; z <= 14; z++) { ps.capZ = z; ps.hour = 11; ps.capX = ps.isl.city(z).isEmpty() ? 165000 : ps.isl.city(z).get(40).x; ps.capH = ps.isl.walk(ps.capX, z); ps.zCool = 9; ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false);
    int n = ps.folk.size(); double minx = 1e9, maxx = -1e9; for (PortScreen.Folk f : ps.folk) { minx = Math.min(minx, f.x); maxx = Math.max(maxx, f.x); }
    for (int i = 0; i < 1800; i++) { ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false); for (PortScreen.Folk f : ps.folk) if (ps.isl.walk(f.x, z) <= ps.lvl() + 2) { bad++; } }
    System.out.println("z" + z + " folk " + n + " x " + (long) minx + ".." + (long) maxx + " fig/hat/beard of first: " + (n > 0 ? ps.folk.get(0).fig + "/" + ps.folk.get(0).look.hat + "/" + ps.folk.get(0).look.beard : "-")); }
  { int[] cnt = new int[7], hats = new int[6], bd = new int[5]; for (PortScreen.Folk f : ps.folk) { cnt[f.fig]++; hats[f.look.hat]++; bd[f.look.beard]++; } System.out.println("bodies " + Arrays.toString(cnt) + " hats " + Arrays.toString(hats) + " beards " + Arrays.toString(bd)); }
  System.out.println("steps into water: " + bad);
  // night: they go indoors
  ps.capZ = 10; ps.hour = 22; double dmax = 0; for (int i = 0; i < 60 * 40; i++) { ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false); for (PortScreen.Folk f : ps.folk) dmax = Math.max(dmax, f.doorA); } System.out.println("max door open " + dmax); if (dmax < 0.9) System.exit(1); double vis = 0; for (PortScreen.Folk f : ps.folk) vis += f.presence; System.out.println("night presence sum " + vis + " of " + ps.folk.size());
  ps.hour = 9; for (int i = 0; i < 60 * 10; i++) { ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false); } vis = 0; for (PortScreen.Folk f : ps.folk) vis += f.presence; System.out.println("morning presence sum " + vis);
  // strike: stand next to one and swing until something happens
  int fled = 0, hostile = 0, dead = 0; for (int trial = 0; trial < 12; trial++) { ps.capZ = 10; ps.hour = 11; ps.thugs.clear(); ps.folkGone.clear(); ps.folkZ = -9; ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false); if (ps.folk.isEmpty()) continue; PortScreen.Folk f = ps.folk.get(0); ps.capX = f.x - 40; ps.face = 1; ps.capH = ps.isl.walk(ps.capX, 10); ps.thugs.clear();
    for (int i = 0; i < 200 && f.fleeT <= 0 && ps.thugs.isEmpty() && f.dead <= 0; i++) { ui.clear(); ps.ambushStep(1 / 60.0, i % 40 == 0); }
    if (f.dead > 0) dead++; else if (!ps.thugs.isEmpty()) hostile++; else if (f.fleeT > 0) fled++; }
  System.out.println("struck: fled " + fled + " hostile " + hostile + " dead " + dead);
  if (bad > 0) System.exit(1); } }
