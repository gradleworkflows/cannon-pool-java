import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class CrewFireT {
  @SuppressWarnings("unchecked") static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(5); int frames = Integer.parseInt(a[0]);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(2), sb = r.get("ships").get(1);
    int[] inv = new int[Data.AMMO_ITEMS.length]; Arrays.fill(inv, 50);
    Battle bt = new Battle(withBeds(sa.get("design")), inv, 2000, withBeds(sb.get("mirror")), 3200, "A", "B"); InputState in = new InputState(); World S = World.S; Body p = S.player;
    int s0 = 0; for (int v : S.inv) s0 += v; for (int f = 0; f < 12; f++) bt.frame(1 / 60.0, in);
    int tot = 0; for (int f = 0; f < frames; f++) { bt.frame(1 / 60.0, in); if (f % 600 == 599) { int s1 = 0; for (int v : S.inv) s1 += v; int ld = 0, al = 0; for (Body.Gun g : p.cannons) if (g.alive) { al++; if (g.loaded) ld++; } System.out.println("t=" + (f + 1) / 60 + "s shots fired " + (s0 - s1) + " guns " + al + " loaded " + ld + " charging " + S.charging); } }
    bt.frame(1 / 60.0, in); bt.cam.z = 0.6; bt.scene.update(S, 0, bt.cam.cx, bt.cam.cy, 1280 / bt.cam.z, 720 / bt.cam.z, bt.cam.z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File("/tmp/crewfire.png")); System.out.println("shot ok");
  }
}
