import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** HeelShot out.png gunType heel : the player ship with that gun on its deck, rolled by `heel` rad, as the battle draws it */
public class HeelShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); int gt = Integer.parseInt(a[1]); double heel = Double.parseDouble(a[2]);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design d = Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)); double x = 40; Design.Mount m = new Design.Mount(); m.type = gt; m.x = x; double[] t = Interior.topAt(d, x); m.y = t[0]; d.mounts.add(m);
    Battle bt = new Battle(d, inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 90000, "A", "B"); InputState in = new InputState(); for (int i = 0; i < 5; i++) bt.frame(1 / 60.0, in);
    World S = World.S; Body b = S.player; b.ang = heel; if (a.length > 4) b.cannons.get(b.cannons.size() - 1).aim = Double.parseDouble(a[4]); ShipView v = new ShipView(); v.updateStatic(b); v.updateDynamic(b, S); v.setModel(b);
    double[] gw = b.worldOf(x, m.y); SoftRaster sr = new SoftRaster(900, 500); sr.clear(70, 100, 130); sr.view(gw[0], gw[1] - 40, a.length > 3 ? Double.parseDouble(a[3]) : 2.0); sr.draw(v.stat, v.model); sr.draw(v.dyn, null);
    ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
