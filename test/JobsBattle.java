import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import java.awt.*; import javax.imageio.ImageIO;
/** JobsBattle out_prefix : the real Battle with crewed ships: the crew sleep hidden, wake when the enemy is near, climb up and stand on the top deck (game view) */
public class JobsBattle {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int fails = 0; Roster.R.newGame(); for (int f = 0; f < 200; f++) bt.frame(1.0 / 60, in);
    World S = World.S; Body p = S.player; Squad q = p.squad; System.out.printf("jobQ %s%n", Arrays.toString(Arrays.stream(S.jobQ).map(v -> Math.round(v * 100) / 100.0).toArray()));
    boolean ok = true; for (double v : S.jobQ) if (v < 0.6) ok = false; if (!ok) { System.out.println("FAIL with everybody aboard every job is done"); fails++; }
    Crew gunner = null, surgeon = null; for (Crew c : q.crew) { if (c.sailor != null && Jobs.GUN == Jobs.index(c.sailor.job)) gunner = c; if (c.sailor != null && Jobs.SURG == Jobs.index(c.sailor.job)) surgeon = c; }
    if (gunner == null || surgeon == null) { System.out.println("FAIL gunner or surgeon not in the crew of the ship"); fails++; }
    else {
      Body.Leak lk = new Body.Leak(); double[] lc = p.blocks.get(0).pts[0]; lk.x = lc[0]; lk.y = lc[1]; lk.A = 300; lk.r = 10; p.leaks.add(lk); double a0 = lk.A; for (int f = 0; f < 60 * 5; f++) bt.frame(1.0 / 60, in);
      System.out.println("   over " + S.over + " result " + S.result + " leaks " + p.leaks.size() + " sunk " + p.sunk + " crewFrac " + S.crewFrac + " jobQ[carp] " + S.jobQ[Jobs.CARP]);
      System.out.printf("carpenter: a leak of %.0f became %.0f in 8 s%n", a0, lk.A); if (lk.A > a0 * 0.97 && p.leaks.contains(lk)) { System.out.println("FAIL the carpenter does not plug"); fails++; }
      double rl0 = Jobs.reload(S.jobQ); gunner.hp = 0; for (int f = 0; f < 90; f++) bt.frame(1.0 / 60, in);
      System.out.printf("gunner dead: reload x%.2f (was x%.2f)%n", Jobs.reload(S.jobQ), rl0); if (Jobs.reload(S.jobQ) < 1.29) { System.out.println("FAIL a dead gunner leaves the guns slow"); fails++; }
      Crew hurt = null; for (Crew c : q.crew) if (c != surgeon && !c.dead()) { hurt = c; break; } hurt.hp = 40; double h0 = hurt.hp; for (int f = 0; f < 60 * 6; f++) bt.frame(1.0 / 60, in);
      System.out.printf("surgeon alive: a wounded sailor went from %.0f to %.0f hp in 6 s%n", h0, hurt.hp); if (hurt.hp < h0 + 1) { System.out.println("FAIL the surgeon does not heal"); fails++; }
      surgeon.hp = 0; for (int f = 0; f < 90; f++) bt.frame(1.0 / 60, in); Crew hurt2 = null; for (Crew c : q.crew) if (!c.dead() && c != hurt && c.hp > 90) { hurt2 = c; break; } hurt2.hp = 40; for (int f = 0; f < 60 * 4; f++) bt.frame(1.0 / 60, in);
      System.out.printf("surgeon dead: a wounded sailor stays at %.0f hp%n", hurt2.hp); if (hurt2.hp > 41) { System.out.println("FAIL nobody should heal without a surgeon"); fails++; }
      double[] mm = S.jobQ.clone(); System.out.printf("sail power x%.2f, courage %+.2f%n", Jobs.sail(mm), Jobs.courage(mm));
    }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
