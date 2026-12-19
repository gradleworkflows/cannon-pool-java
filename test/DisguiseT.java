import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a pirate that means to board comes in under a friendly flag with his guns silent, and shows his colours when the hooks fly or he is hit. DisguiseT */
public class DisguiseT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Battle bt; static InputState in = new InputState();
  static void run(int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Crew.GOD = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); run(30);
    World S = World.S; Body p = S.player, e = null; for (Body b : S.bodies) if (b != p && b.squad != null) e = b; Squad ps = p.squad, es = e.squad;
    S.trueFaction = Factions.OSTRA; S.flagUp = Factions.OSTRA; e.faction = Factions.PIRATES; e.flag = -2; e.ai.bold = 1; e.ai.ruse = false;
    for (Body.Gun c : p.cannons) c.alive = false; for (Crew c : es.crew) { c.mode = Crew.M_STAND; c.hp = c.maxHp = 300; } while (ps.crew.size() > 6) ps.crew.remove(ps.crew.size() - 1);
    e.x += (e.x >= p.x ? 1 : -1) * (900 - Raid.gap(e, p)); e.vx = 0; run(2);
    e.flag = -2; e.ai.ruse = false; e.ai.board = 0; ck("before: he flies his own colours", Factions.shown(S, e) == Factions.PIRATES);
    Combat.aiBoard(e, p); ck("he means to board", e.ai.board > 0); ck("a pirate comes under false colours", e.ai.ruse && e.flag != -2 && e.flag != Factions.PIRATES);
    int shown = Factions.shown(S, e); ck("the flag he shows is one your power trusts (" + Factions.name(shown) + ", relation " + Factions.rel(shown, S.trueFaction) + ")", Factions.rel(shown, S.trueFaction) >= 1);
    int shots = 0; boolean fooled = true, revealed = false; double gapAtReveal = -1; int firedBefore = 0;
    for (int i = 0; i < 3600 && !revealed; i++) { run(1); for (Combat.Ball q : S.balls) if (q.team == 1 && q.age < 0.05) firedBefore++; if (!e.ai.ruse) { revealed = true; gapAtReveal = Raid.gap(e, p); } else if (Factions.shown(S, e) == Factions.PIRATES) fooled = false; }
    ck("he held his fire while he came in", firedBefore == 0); ck("his flag stayed false the whole way", fooled);
    ck("he showed his colours (gap " + (int) gapAtReveal + ")", revealed && Factions.shown(S, e) == Factions.PIRATES && e.flag == -2); ck("and only when close (within 4 rails of yours)", gapAtReveal <= Raid.ALONG * 4 + 60);
    ck("the hooks are out", S.grapA == e || Raid.alongside(e, p));
    // a second ship: hit by the player first, he drops the ruse at once
    e.ai.board = 0; aiRe(e); e.ai.ruse = false; e.flag = -2; Combat.aiBoard(e, p); ck("again: false colours up", e.ai.ruse); e.engaged = true; e.hitByPlayer = true; Combat.aiBoardAct(S, e, p, 0.1); ck("hit by the player: the true colours go up", !e.ai.ruse && e.flag == -2);
    // a navy ship does not use the ruse
    e.engaged = false; e.hitByPlayer = false; e.faction = Factions.OSTRA; e.ai.board = 0; e.flag = -2; e.ai.ruse = false; int ruses = 0; for (int i = 0; i < 200; i++) { e.ai.board = 0; e.ai.ruse = false; e.flag = -2; Combat.aiBoard(e, p); if (e.ai.ruse) ruses++; }
    System.out.println("  navy ruses " + ruses + " of 200"); ck("a navy captain rarely uses a ruse", ruses < 50);
    System.out.println(fails == 0 ? "fails 0" : "fails " + fails); System.exit(fails == 0 ? 0 : 1);
  }
  static void aiRe(Body e) { Combat.aiReveal(e); }
}
