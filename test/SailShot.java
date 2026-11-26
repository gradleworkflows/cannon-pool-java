import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SailShot out_prefix : the ship drawn with the sails cut every frame and with them cut 20 times a second (and put onto the moving hull in between): the two pictures and how many pixels differ */
public class SailShot { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  World S = World.S; Body b = S.player; ShipView cached = new ShipView(), fresh = new ShipView(); int W = 1280, H = 720; double z = 0.6;
  for (int f = 0; f < 400; f++) { bt.frame(1 / 60.0, in); double cx = b.x, cy = b.y - 60; GfxCloth.setView(cx, cy, W / z, H / z, z);
    ShipView.SAIL_HZ = 20; cached.updateStatic(b); cached.updateDynamic(b, S); cached.setModel(b); ShipView.SAIL_HZ = 0; fresh.updateStatic(b); fresh.updateDynamic(b, S); fresh.setModel(b);
    if (f % 100 == 99) { int[][] px = new int[2][]; for (int k = 0; k < 2; k++) { ShipView v = k == 0 ? cached : fresh; SoftRaster sr = new SoftRaster(W, H); sr.clear(70, 120, 160); sr.view(cx, cy, z); sr.draw(v.stat, v.model, 1, false); sr.draw(v.dyn, null, 1, false); sr.save(a[0] + (k == 0 ? "_cached_" : "_fresh_") + f + ".png"); }
      System.out.println("frame " + f + " saved"); } }
} }
