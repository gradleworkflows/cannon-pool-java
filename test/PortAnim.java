import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** PortAnim outPrefix lid [zoom] : every band gets this lid type; renders the first band gun at run-out 0, .1, .2, .3, .6, .95, 1 (and a rail notch / swivel when RAIL=1/2) */
public class PortAnim { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Design d = Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)); int lid = Integer.parseInt(a[1]); for (Band bd : d.bands) bd.lid = lid;
  int rail = System.getenv("RAIL") != null ? Integer.parseInt(System.getenv("RAIL")) : 0; if (rail > 0) for (Design.Mount m : d.mounts) if (m.band == Design.NOBAND) { m.rail = rail; if (rail == 2) for (int q = 0; q < Data.CANNONS.length; q++) if (Data.CANNONS[q] != null && Data.CANNONS[q].name.startsWith("Swivel")) m.type = q; }
  Battle bt = new Battle(d, inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  for (int i = 0; i < 30; i++) bt.frame(1 / 60.0, in); World S = World.S; Body b = S.player; double z = a.length > 2 ? Double.parseDouble(a[2]) : 5;
  Body.Gun g0 = null; for (Body.Gun c : b.cannons) if (rail > 0 ? c.band == Design.NOBAND && c.rail > 0 : c.band != Design.NOBAND) { g0 = c; break; } if (g0 == null) { System.out.println("no gun"); return; }
  if (rail > 0) { g0.aim = g0.face > 0 ? -3 : 183; g0.want = Double.NaN; }
  double[] ov = { 0, 0.1, 0.2, 0.3, 0.6, 0.95, 1 };
  for (int k = 0; k < ov.length; k++) { for (Body.Gun c : b.cannons) c.outP = ov[k];
    double[] c = b.worldOf(g0.mx + (g0.band == Design.NOBAND ? g0.rx : 0), g0.my); int W = 360, H = 300; ShipView sv = new ShipView(); ShipView.SAIL_HZ = 0; GfxCloth.setView(c[0], c[1], W / z, H / z, z); sv.updateStatic(b); sv.updateDynamic(b, S); sv.setModel(b);
    SoftRaster sr = new SoftRaster(W, H); sr.clear(70, 120, 160); sr.view(c[0], c[1], z); sr.draw(sv.stat, sv.model, 1, false); sr.draw(sv.dyn, null, 1, false); sr.save(a[0] + "_" + k + ".png"); }
  System.out.println("ok gun type " + g0.type + " band " + g0.band + " lid " + (g0.band >= 0 ? d.bands.get(g0.band).lid : -1));
} }
