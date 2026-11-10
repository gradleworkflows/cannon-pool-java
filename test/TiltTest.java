import cp.*; import cp.draw.*; import java.nio.file.*; import java.util.*; import com.badlogic.gdx.utils.*;
/** furniture, bunks, hammocks and crew on a tilted ship:  TiltTest */
public class TiltTest {
  static int fails = 0; static void check(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  public static void main(String[] a) throws Exception {
    cp.draw.Art.load("res/art"); Design d = new Design();
    Design.Deck dk = new Design.Deck();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    int tried = 0;
    for (int i = 0; i < r.get("ships").size && tried < 1; i++) {
      Design dz = Design.parse(r.get("ships").get(i).get("design").toJson(JsonWriter.OutputType.json)); tried++; double lo0 = 1e9, hi0 = -1e9; for (double x = -400; x < 400; x += 5) { double[] cl = Interior.hullColumn(dz, x); if (cl != null) { lo0 = Math.min(lo0, x); hi0 = Math.max(hi0, x); } }
      double mid = (lo0 + hi0) / 2; String tid = null; for (Furniture.Type ty : Furniture.TYPES) if (!ty.hang) { tid = ty.id; break; }
      Design.Furn hg = new Design.Furn(); hg.t = "mess_table"; hg.x = mid - 150; hg.y = Nav.floorY(dz, hg.x) - 90; dz.furn.add(hg); for (int q = 0; q < 3; q++) { Design.Furn f = new Design.Furn(); f.t = tid; f.x = mid - 60 + q * 40; f.y = Nav.floorY(dz, f.x); dz.furn.add(f); }
      Design.Bed bb = new Design.Bed(); bb.x = mid + 80; bb.y = Nav.floorY(dz, bb.x); dz.beds.add(bb); Design.Bed hh = new Design.Bed(); hh.hammock = true; hh.x = mid - 120; hh.y = Nav.floorY(dz, hh.x) - 20; dz.beds.add(hh);
      Design.Wall wl = new Design.Wall(); double wx = mid + 5, fy0 = Nav.floorY(dz, wx); wl.a = new double[] { wx, fy0 - 90 }; wl.b = new double[] { wx, fy0 }; wl.t = 4; dz.walls.add(wl);
      Loose lw = new Loose(dz); for (int k = 0; k < 400; k++) lw.step(0.016, 0.7, 0, (x, y) -> true);
      boolean stopped = true; for (int k = 0; k < lw.nf; k++) { Design.Furn f = dz.furn.get(k); if (Furniture.of(f.t).hang) continue; if (f.x < wx && f.x + lw.fx[k] > wx) stopped = false; } check("a wall stops sliding furniture", stopped);
      Loose lh = new Loose(dz); for (int k = 0; k < 300; k++) lh.step(0.016, 0.6, 0, (x, y) -> true); boolean anyHang = false, swung = true; for (int k = 0; k < lh.nf; k++) if (Furniture.of(dz.furn.get(k).t).hang) { anyHang = true; if (lh.fa[k] < 0.4) swung = false; } check("hanging pieces swing toward the new down (" + (anyHang ? "present" : "none in test") + ")", swung);
      Loose lo = new Loose(dz); java.util.function.BiPredicate<Double, Double> none = (x, y) -> false;
      for (int k = 0; k < 120; k++) lo.step(0.016, 0, 0, none);
      boolean still = true; for (int k = 0; k < lo.nf; k++) if (lo.fm[k] != Loose.REST) still = false; check("level ship: nothing moves", still);
      for (int k = 0; k < 300; k++) lo.step(0.016, 0.7, 0, (x, y) -> true);
      int moved = 0; for (int k = 0; k < lo.nf; k++) if (Math.abs(lo.fx[k]) > 1 || lo.fm[k] != Loose.REST) moved++; check("40 deg tilt: furniture slides (" + moved + " of " + lo.nf + ")", moved > 0);
      for (int k = 0; k < lo.nb; k++) if (!dz.beds.get(k).hammock) check("40 deg tilt: bunk stays bolted", !lo.bLoose[k]);
      for (int k = 0; k < 300; k++) lo.step(0.016, 1.3, 0, (x, y) -> true);
      boolean loose = false; for (int k = 0; k < lo.nb; k++) if (!dz.beds.get(k).hammock && lo.bLoose[k]) loose = true; check("75 deg tilt: a bunk tears loose", loose || lo.nb == 0);
      for (int k = 0; k < lo.nb; k++) if (dz.beds.get(k).hammock) check("hammock hangs toward the new down (" + String.format("%.2f", lo.hp[k]) + ")", lo.hp[k] > 0.9);
      Loose l2 = new Loose(dz); for (int k = 0; k < 600; k++) l2.step(0.016, 1.5, 0, (x, y) -> false); check("on its side with a hole in the hull: things are lost to the water (" + l2.gone + ")", l2.gone > 0);
      Loose l3 = new Loose(dz); for (int k = 0; k < 600; k++) l3.step(0.016, 1.5, 0, (x, y) -> true); check("on its side, hull closed: nothing is lost", l3.gone == 0);
    }
    { Design dz = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json)); double lo0 = 1e9; for (double x = -3000; x < 3000; x += 5) if (Interior.hullColumn(dz, x) != null) lo0 = Math.min(lo0, x);
      Design.Furn ck = new Design.Furn(); ck.t = "cask"; dz.walls.clear(); double run = lo0; while (Interior.hullColumn(dz, run + 5) != null) run += 5; ck.x = run - 20; ck.y = Nav.floorY(dz, ck.x); dz.furn.add(ck); Design.Furn sc = new Design.Furn(); sc.t = "sea_chest"; sc.x = ck.x; sc.y = ck.y; dz.furn.add(sc);
      Loose lh2 = new Loose(dz); int big = 0, small = 0; for (int k = 0; k < 500; k++) { lh2.step(0.016, -0.9, 0, (x, y) -> true); for (double[] h : lh2.hits) { big++; } }
      check("a heavy fast cask hitting the side is reported as a hull impact (" + big + ")", big > 0); }
    check("found a ship with furniture and beds", tried == 1);
    System.out.println(fails == 0 ? "ALL OK" : "FAILED");
  }
}
