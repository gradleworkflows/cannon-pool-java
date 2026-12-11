import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** CPU cost of making one far-layer tile of a port island (the work the renderer does when a tile is missing or its light changed): FarBuildT port */
public class FarBuildT { public static void main(String[] a) throws Exception { Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen();
  com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m));
  ps.open(a[0]); ps.dtOverride = 1 / 60.0; Ui ui = new Ui(); for (int f = 0; f < 5; f++) { ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false); }
  System.out.println("tiles listed: " + ps.scene.farTiles.size()); double sum = 0, worst = 0; int n = 0; int verts = 0;
  for (int rep = 0; rep < 30; rep++) for (SceneView.FarTile ft : ps.scene.farTiles) { long t0 = System.nanoTime(); Batch2 g = ft.geo.get(); double ms = (System.nanoTime() - t0) / 1e6; if (rep >= 10) { sum += ms; worst = Math.max(worst, ms); n++; verts = g.n; } }
  System.out.printf("one tile: avg %.2f ms, worst %.2f ms, %d verts (builds happen once per tile, not every frame)%n", sum / n, worst, verts); System.out.println(ps.scene.farTiles.size() >= 2 && verts > 0 ? "ALL OK" : "FAIL"); } }
