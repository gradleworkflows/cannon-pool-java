import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GunAlive : build the Vodoo hull with 4 guns and print each gun's state frame by frame */
public class GunAlive {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(77);
    JsonValue f = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/vodoo_stronghold.json")))), sl = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/vodoo_slots.json")))); JsonValue d = f.get("design");
    JsonValue arr = new JsonValue(JsonValue.ValueType.array); int k = 0; for (JsonValue m = sl.child; m != null && k < 4; m = m.next, k++) { JsonValue o = new JsonValue(JsonValue.ValueType.object); o.addChild("x", new JsonValue((double) m.getDouble("x"))); o.addChild("y", new JsonValue((double) m.getDouble("y"))); o.addChild("type", new JsonValue(5.0)); o.addChild("band", new JsonValue((double) m.getInt("band"))); arr.addChild(o); }
    d.remove("mounts"); d.addChild("mounts", arr); Design ds = Design.from(d);
    Body b = Body.make(ds, 0);
    for (Body.Gun g : b.cannons) System.out.println("gun x=" + g.mx + " y=" + g.my + " alive=" + g.alive + " host=" + (g.host != null) + " band=" + g.band);
    System.out.println("blocks=" + b.blocks.size());
  }
}
