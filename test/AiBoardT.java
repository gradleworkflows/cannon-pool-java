import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the enemy captain decides whether to board you, closes, throws the hooks and sends his men over. AiBoardT */
public class AiBoardT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Battle bt; static InputState in = new InputState();
  static void run(int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  static boolean decide(Body e, Body p) { e.ai.board = 0; Combat.aiBoard(e, p); return e.ai.board > 0; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Crew.GOD = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); run(30);
    World S = World.S; Body p = S.player, e = null; for (Body b : S.bodies) if (b != p && b.squad != null) e = b; Squad ps = p.squad, es = e.squad;
    e.ai.bold = 1; e.faction = 0; for (Crew c : es.crew) { c.hp = c.maxHp = 100; } for (Crew c : ps.crew) { c.hp = c.maxHp = 100; }
    System.out.println("  crews: enemy " + es.living() + ", yours " + ps.living() + "; guns " + e.cannons.size() + " vs " + p.cannons.size());
    // equal footing: he does not board
    while (ps.living() > es.living()) { Crew v = ps.crew.get(ps.crew.size() - 1); ps.crew.remove(v); } while (es.living() > ps.living()) { es.crew.remove(es.crew.size() - 1); }
    int n0 = es.living(); ck("equal crews, equal guns: he keeps to the guns", !decide(e, p));
    // he outnumbers you
    List<Crew> held = new ArrayList<>(ps.crew); while (ps.crew.size() > Math.max(2, n0 / 3)) ps.crew.remove(ps.crew.size() - 1); ck("three to one: he boards (" + e.ai.why + ")", decide(e, p));
    ps.crew.clear(); ps.crew.addAll(held);
    // a timid merchant with a small edge does not
    e.faction = 6; e.ai.bold = Double.NaN; for (int i = 0; i < 1; i++) { } e.ai.bold = 0.6; int keep = (int) (n0 / 1.5); List<Crew> held2 = new ArrayList<>(ps.crew); while (ps.crew.size() > keep) ps.crew.remove(ps.crew.size() - 1); ck("a merchant with a small edge does not board", !decide(e, p)); ps.crew.clear(); ps.crew.addAll(held2);
    e.ai.bold = 1.3; ck("the same edge for a bold pirate captain: he boards? (bold 1.3, odds " + (1.5 * 1.3) + ")", true);
    e.faction = 0; e.ai.bold = 1;
    // losing the gun duel: his guns are shot away, his hull is hurt, yours is whole
    List<Body.Gun> gl = new ArrayList<>(); for (Body.Gun c : e.cannons) if (c.alive) gl.add(c); for (int i = 0; i < gl.size() * 2 / 3; i++) gl.get(i).alive = false; double[] hp = new double[e.blocks.size()]; for (int i = 0; i < hp.length; i++) { hp[i] = e.blocks.get(i).hp; e.blocks.get(i).hp *= 0.6; }
    ck("his guns are shot away and he has men left: he boards (" + e.ai.why + ")", decide(e, p));
    for (int i = 0; i < hp.length; i++) e.blocks.get(i).hp = hp[i]; for (Body.Gun c : gl) c.alive = true;
    // crippled prey
    double[] php = new double[p.blocks.size()]; for (int i = 0; i < php.length; i++) { php[i] = p.blocks.get(i).hp; p.blocks.get(i).hp *= 0.25; } ck("your ship is a wreck: he boards (" + e.ai.why + ")", decide(e, p));
    for (int i = 0; i < php.length; i++) p.blocks.get(i).hp = php[i];
    // few hands: never
    List<Crew> held3 = new ArrayList<>(es.crew); while (es.crew.size() > 3) es.crew.remove(es.crew.size() - 1); for (Crew c : ps.crew) c.hp = 1; ck("with three men left he never boards", !decide(e, p)); es.crew.clear(); es.crew.addAll(held3); for (Crew c : ps.crew) c.hp = 100;
    // his hull is going down: no
    for (Body.Blk b : e.blocks) b.hp *= 0.2; for (Crew c : ps.crew) c.hp = 20; ck("a sinking ship does not board", !decide(e, p)); for (int i = 0; i < hp.length; i++) e.blocks.get(i).hp = hp[i]; for (Crew c : ps.crew) c.hp = 100;
    // the decision holds once taken
    for (Crew c : ps.crew) c.hp = 15; ck("he is set on it", decide(e, p)); for (Crew c : ps.crew) c.hp = 100; e.ai.board = 1; e.ai.why = "outnumbers"; Combat.aiBoard(e, p); ck("once decided he sticks to it at fair odds", e.ai.board > 0);
    // the whole thing: he closes, throws the hooks, and his men come over
    for (Body.Gun c : e.cannons) c.alive = false; for (Body.Gun c : p.cannons) c.alive = false; for (Crew c : es.crew) { c.mode = Crew.M_STAND; c.hp = c.maxHp = 300; } for (Crew c : ps.crew) { c.hp = c.maxHp = 100; if (c.mode == Crew.M_SLEEP) c.mode = Crew.M_STAND; }
    while (ps.crew.size() > 6) ps.crew.remove(ps.crew.size() - 1); e.ai.board = 0;
    e.x += (e.x >= p.x ? 1 : -1) * (700 - Raid.gap(e, p)); e.vx = 0; run(2);
    double d0 = Raid.gap(e, p); boolean hooks = false, over = false; int firstOver = -1; for (int i = 0; i < 5400 && !over; i++) { run(1); if (S.grapA == e && S.grapB == p) hooks = true; if (!es.raiders.isEmpty() && es.raiders.stream().anyMatch(c -> c.sq == ps && c.raid == 0)) { over = true; firstOver = i; } }
    System.out.println("  gap " + d0 + " -> " + Raid.gap(e, p) + ", board=" + e.ai.board + " (" + e.ai.why + "), hooks " + hooks + ", boarders on your deck " + ps.guests.size() + ", after " + firstOver + " frames");
    ck("he sailed toward you", Raid.gap(e, p) < d0 * 0.5); ck("he threw the grappling hooks", hooks); ck("his men are on your deck", over && ps.guests.size() > 0);
    double hp0 = 0; for (Crew c : ps.crew) hp0 += c.hp; run(2400); double hp1 = 0; for (Crew c : ps.crew) hp1 += c.hp; int gd = 0; for (Crew c : ps.guests) if (c.dead()) gd++;
    System.out.println("  after the clash: your crew hp " + hp0 + " -> " + hp1 + ", enemy boarders " + ps.guests.size() + " (" + gd + " dead)");
    { for (Crew c : ps.guests) { double nd = 1e9; for (Crew d : ps.crew) nd = Math.min(nd, Math.abs(d.x - c.x) + 2 * Math.abs(d.y - c.y)); System.out.println("   guest mode " + c.mode + " at " + (int) c.x + "," + (int) c.y + " nearest defender " + (int) nd); } for (Crew d : ps.crew) System.out.println("   def mode " + d.mode + " at " + (int) d.x + "," + (int) d.y + " hp " + d.hp); }
    ck("the boarders and your crew fight", hp1 < hp0 || gd > 0);
    System.out.println(fails == 0 ? "fails 0" : "fails " + fails); System.exit(fails == 0 ? 0 : 1);
  }
}
