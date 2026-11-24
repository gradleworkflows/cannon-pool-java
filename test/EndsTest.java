import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** EndsTest: bow/stern markers decide the ship's forward direction; each gun can face the bow (default) or the stern */
public class EndsTest {
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  static Design mk(JsonValue j, boolean bowLeft, boolean rev0) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m);
    if (bowLeft) { m.put("bow", new ArrayList<Object>(Arrays.asList(-100.0, 0.0))); m.put("stern", new ArrayList<Object>(Arrays.asList(100.0, 0.0))); }
    if (rev0) Js.O(Js.L(m.get("mounts")).get(0)).put("dir", -1.0);
    return Design.parse(Js.str(m)); }
  static Body.Gun first(World S) { for (Body.Gun g : S.player.cannons) return g; return null; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    boolean[][] cases = { { false, false }, { true, false }, { false, true } }; int[] fac = new int[3], face = new int[3]; double[] aim = new double[3];
    for (int k = 0; k < 3; k++) { Battle bt = new Battle(mk(sa.get("design"), cases[k][0], cases[k][1]), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 3200, "A", "B"); bt.frame(1.0 / 60, new InputState()); World S = World.S; fac[k] = S.player.facing; face[k] = first(S).face; aim[k] = first(S).aim; }
    chk("default: bow right, the ship faces the enemy side, gun faces bow (facing " + fac[0] + ", gun face " + face[0] + ")", fac[0] == 1 && face[0] == 1 && Math.cos(Math.toRadians(aim[0])) > 0);
    chk("bow marker on the left: the ship is mirrored (facing " + fac[1] + ")", fac[1] == -1 * fac[0] || fac[1] != fac[0]);
    chk("a reversed gun faces the stern (face " + face[2] + ", aim " + aim[2] + ")", face[2] == -face[0] && Math.cos(Math.toRadians(aim[2])) < 0);
    Design d1 = mk(sa.get("design"), true, false); chk("fwdSign is -1 with the bow on the left", d1.fwdSign() == -1);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
