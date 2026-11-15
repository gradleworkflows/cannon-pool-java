import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** GunCmp: renders a many-gun ship with SoftRaster (the same scene meshes the game draws) so two builds can be compared pixel by pixel. args: out.png [guns] */
public class GunCmp {
  @SuppressWarnings("unchecked") static Design withBeds(JsonValue j, int guns) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m);
    if (guns > 0) { List<Object> ms = (List<Object>) m.get("mounts"); int n0 = ms.size(); for (int i = 0; ms.size() < guns; i++) { Map<String, Object> c = new LinkedHashMap<>((Map<String, Object>) ms.get(i % n0)); double k = 1 + i / n0; c.put("x", ((Number) c.get("x")).doubleValue() + (i % 2 == 0 ? 1 : -1) * 4 * k); ms.add(c); } }
    return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(2), sb = r.get("ships").get(1);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt(); int gn = a.length > 1 ? Integer.parseInt(a[1]) : 700;
    Battle bt = new Battle(withBeds(sa.get("design"), gn), inv, sa.getInt("invCap"), withBeds(sb.get("mirror"), 0), 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 200; f++) bt.frame(1.0 / 60, in);
    java.lang.reflect.Field fs = Battle.class.getDeclaredField("scene"); fs.setAccessible(true); SceneView sv = (SceneView) fs.get(bt); Body p = World.S.player;
    BufferedImage o = new BufferedImage(1600, 600, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = o.createGraphics();
    for (int i = 0; i < 2; i++) { SoftRaster sr = new SoftRaster(800, 600); sr.clear(150, 200, 235); sr.view(p.x + (i == 0 ? -150 : 250), p.y - 40, i == 0 ? 1.3 : 2.2); for (SceneView.ShipDraw d : sv.ships) { double al = d.alpha / 255; sr.draw(d.v.stat, d.v.model); sr.draw(d.v.dyn, null); } g.drawImage(sr.image(), i * 800, 0, null); }
    ImageIO.write(o, "png", new java.io.File(a[0]));
  }
}
