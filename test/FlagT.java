import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a pirate that means to board comes in under a friendly flag with his guns silent, and shows his colours when the hooks fly or he is hit. FlagT */
public class FlagT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Battle bt; static InputState in = new InputState();
  static void run(int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Crew.GOD = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); run(30);
    World S = World.S; Body p = S.player; S.trueFaction = Factions.OSTRA; S.flagUp = Factions.OSTRA; Mast m0 = p.masts.get(0); for (Mast k : p.masts) k.fl.col = Flag.UNSET;
    Flags.update(S, p, 0.016); ck("colours go up at once at first sight", m0.fl.col == Factions.OSTRA && m0.fl.hoist == 1);
    int tops = 0; for (Mast k : p.masts) if (k.fl.ensign) tops++; ck("one ensign, the rest pennants", tops == 1);
    S.flagUp = Factions.PIRATES; double lo = 1; boolean changed = false; for (int i = 0; i < 400; i++) { Flags.update(S, p, 0.016); lo = Math.min(lo, m0.fl.hoist); if (m0.fl.col == Factions.PIRATES) changed = true; }
    ck("the old colours come all the way down (" + lo + ")", lo < 0.05); ck("then the new colours go up", changed && m0.fl.hoist >= 0.99);
    S.flagUp = -1; for (int i = 0; i < 400; i++) Flags.update(S, p, 0.016); ck("no colours: nothing flies", m0.fl.col == Flag.NONE && !m0.fl.shows());
    S.flagUp = Factions.OSTRA; for (int i = 0; i < 400; i++) Flags.update(S, p, 0.016); ck("colours again", m0.fl.shows() && m0.fl.col == Factions.OSTRA);
    S.wind.dir = 1; S.wind.speed = 0.8; p.vx = 0; Flags.update(S, p, 0.016); ck("wind to the right: the flag streams to the right", m0.fl.app > 0.5);
    p.vx = 0; S.wind.dir = -1; Flags.update(S, p, 0.016); ck("wind to the left: it streams left", m0.fl.app < -0.5);
    S.wind.dir = 1; S.wind.speed = 0.3; p.vx = 120; Flags.update(S, p, 0.016); ck("the ship runs with the wind: the apparent wind falls", Math.abs(m0.fl.app) < 0.1);
    Mast mt = m0; for (Mast k : p.masts) if (k.fl.ensign) mt = k; Sails.Shape sh = Sails.mastShape(mt, p.facing, S.t, S.wind, false); double[][] o = sh.flag; ck("the flag has an outline", o != null && o.length > 8);
    Flags.strike(m0, 0.5, 0.5, 0.2); ck("a hit leaves a hole and frays the cloth", m0.fl.holes.size() == 1 && m0.fl.tear > 0.2);
    for (int i = 0; i < 10; i++) Flags.strike(m0, 0.3, 0.3, 0.2); ck("shot to rags the flag is gone when the ball cuts it", m0.fl.tear >= 0.97);
    Flags.shootAway(m0); S.flagUp = Factions.OSTRA; for (int i = 0; i < 100; i++) Flags.update(S, p, 0.016); ck("a flag shot away stays away", !m0.fl.shows());
    Flags.restore(m0); Flags.update(S, p, 0.016); ck("a new flag can be bent on", m0.fl.shows());
    p.captured = true; for (int i = 0; i < 400; i++) Flags.update(S, p, 0.016); ck("a taken ship strikes her colours", !m0.fl.shows());
    System.out.println(fails == 0 ? "fails 0" : "fails " + fails); System.exit(fails == 0 ? 0 : 1);
  }
  static void aiRe(Body e) {}
}
