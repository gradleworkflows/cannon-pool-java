import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*;
/** OpenShot prefix [shipIdx] [openOn=1]: a structure with an opening, in the sea scene, zoomed on it */
public class OpenShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); boolean on = a.length < 3 || a[2].equals("1");
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(a.length > 1 ? Integer.parseInt(a[1]) : 0);
    Map<String, Object> dm = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(dm);
    Design d0 = Design.parse(Js.str(dm)); int sb = -1; for (int i = 0; i < d0.blocks.size(); i++) if (d0.blocks.get(i).st) { sb = i; break; }
    double[][] P = d0.blocks.get(sb).pts; int e = 0; double best = 0; for (int i = 0; i < P.length; i++) { double l = Math.hypot(P[(i + 1) % P.length][0] - P[i][0], P[(i + 1) % P.length][1] - P[i][1]); if (l > best && Math.abs(P[i][1] - P[(i + 1) % P.length][1]) > 0.5 * l) { best = l; e = i; } }
    if (on) { Map<String, Object> bm = Js.O(Js.L(dm.get("blocks")).get(sb)); List<Object> ol = new ArrayList<>(); List<Object> el = new ArrayList<>(); el.add((double) e); el.add(0.2); el.add(0.8); ol.add(el); bm.put("open", ol); }
    double[] q = { (P[e][0] + P[(e + 1) % P.length][0]) / 2, (P[e][1] + P[(e + 1) % P.length][1]) / 2 };
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dd = Design.parse(Js.str(dm)); Battle bt = new Battle(dd, inv, sa.getInt("invCap"), dd, 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; double[] w = p.worldOf(q[0], q[1]); double z = 4;
    bt.scene.update(S, 0, w[0], w[1], 1280 / z, 720 / z, z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
    for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(bt.scene.top, null); sr.draw(bt.scene.waterFront, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + (on ? "_on.png" : "_off.png"))); System.out.println("edge " + e + " voids " + (p.voids == null ? -1 : p.voids.size()));
  }
}
