import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SitTest : tired sailors take free chairs (one each), sit, recover faster, get up on the alarm; furniture cover stops shots; stowage adds up */
public class SitTest {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5);
    Roster R = new Roster(); Roster.R = R; R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design dA = Design.parse(Js.str(m));
    Map<String, Object> m2 = Js.O(Js.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json))); Quarters.auto(m2); Design dB = Design.parse(Js.str(m2));
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); World S = World.S; Body p = S.player;
    Squad q0 = Squad.of(dA, p, 0, 5, R.aboard()); int mid = 0; { Crew c0 = q0.crew.get(0); double bd = 1e9; for (int i = 0; i + 2 < q0.nav.nodes.size(); i++) { double[] n1 = q0.nav.nodes.get(i), n2 = q0.nav.nodes.get(i + 2); if (Math.abs(n1[1] - n2[1]) > 1) continue; double d = Math.abs(n1[0] - c0.x) + Math.abs(n1[1] - c0.y) * 3; if (d < bd) { bd = d; mid = i; } } } double[] nd = q0.nav.nodes.get(mid);
    for (int k = 0; k < 2; k++) { Design.Furn f = new Design.Furn(); f.t = k == 0 ? "wing_chair" : "armchair"; double[] nk = q0.nav.nodes.get(mid + k * 2); f.x = nk[0]; f.y = nk[1]; dA.furn.add(f); }
    Design.Furn tb = new Design.Furn(); tb.t = "tilt_table"; tb.x = nd[0] + 15; tb.y = nd[1]; dA.furn.add(tb);
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); S = World.S; p = S.player;
    Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q;
    System.out.println("   furn " + dA.furn.size() + " seats " + q.seats().length + " node " + nd[0] + "," + nd[1] + " idz==dA " + (p.idz == dA));
    ck("two chairs are seats", q.seats().length == 2);
    int w = 0; for (Crew c : q.crew) { c.stam = 0.2; if (w++ < 3) c.setWatch(); }
    int maxSit = 0; boolean exclusive = true; for (int i = 0; i < 60 * 40; i++) { q.update(1 / 60.0); int n = 0; for (Crew c : q.crew) if (c.mode == Crew.M_SIT) n++; maxSit = Math.max(maxSit, n); Set<Integer> used = new HashSet<>(); for (Crew c : q.crew) if (c.seatI >= 0 && !used.add(c.seatI)) exclusive = false; }
    if (false) { int wi = 0; for (Crew c : q.crew) if (wi++ < 3) System.out.println("   crew " + c.id + " mode " + c.mode + " stam " + c.stam + " x " + c.x + " y " + c.y + " seat0 " + q.seats()[0].x + "," + q.seats()[0].y + " usable " + q.seatUsable(0) + " by " + q.seatBy[0]); }
    System.out.println("   most sitting at once: " + maxSit);
    ck("tired sailors sit down on the free chairs", maxSit >= 1 && maxSit <= 2); ck("never two on one chair", exclusive);
    Crew sitter = null; for (Crew c : q.crew) if (c.mode == Crew.M_SIT || c.mode == Crew.M_SEAT) sitter = c; 
    if (sitter != null) { q.alarm(true); for (int i = 0; i < 60 * 6; i++) q.update(1 / 60.0); ck("the alarm gets the sitter up", sitter.mode != Crew.M_SIT && sitter.seatI < 0); } else System.out.println("   (nobody sitting at that moment; alarm check skipped)");
    ck("wing chair rests more than a side chair", Furniture.of("wing_chair").comfort > Furniture.of("side_chair").comfort);
    { Design.Furn hbx = new Design.Furn(); hbx.t = "highboy"; hbx.x = 50; hbx.y = 200; p.idz.furn.add(hbx); ck("a highboy between shooter and target stops half the shots", Math.abs(q.coverBetween(0, 100, 200) - 0.5) < 1e-9 && q.coverBetween(0, 40, 200) == 0 && q.coverBetween(0, 100, 260) == 0); p.idz.furn.remove(hbx); }
    Design dz = Design.parse(Js.str(m)); Design.Furn hb = new Design.Furn(); hb.t = "highboy"; hb.x = 100; hb.y = 200; dz.furn.add(hb); Design.Furn ck2 = new Design.Furn(); ck2.t = "cask"; ck2.x = 300; ck2.y = 200; dz.furn.add(ck2);
    ck("stowage of a design sums its chests (highboy 60 + cask 40)", Math.abs(Furniture.stowage(dz) - 100) < 1e-9);
    System.out.println(fail == 0 ? "ALL OK" : "FAILED");
  }
}
