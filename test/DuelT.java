import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** DuelT typeA typeB maxSec [hull=1] [mid=2500] : two copies of one hull, every gun swapped for the given gun types, both steered by the AI (a stand-in ship keeps the "player" slot) */
public class DuelT {
  static boolean GALIVE_STOP = false; static int MAXB; static java.util.TreeSet<Integer> TEAMS = new java.util.TreeSet<>(); static java.util.IdentityHashMap<Combat.Ball, double[]> TRK = new java.util.IdentityHashMap<>();
  static Design ship(JsonValue r, int hull, int type, boolean mirror) {
    if (System.getenv("HULLFILE") != null && !(mirror && System.getenv("HULLB") != null)) try {   // a stripped hull from a file (no guns), then GUNS guns of the type on its deck slots
      JsonValue f = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(System.getenv("HULLFILE"))))), sl = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/vodoo_slots.json")))); JsonValue d = f.get("design"); int keep = Integer.parseInt(System.getenv().getOrDefault("GUNS", "4")), k = 0;
      JsonValue arr = new JsonValue(JsonValue.ValueType.array); for (JsonValue m = sl.child; m != null && k < keep; m = m.next, k++) { JsonValue o = new JsonValue(JsonValue.ValueType.object); o.addChild("x", new JsonValue((double) (mirror ? -m.getDouble("x") : m.getDouble("x")))); o.addChild("y", new JsonValue((double) m.getDouble("y"))); o.addChild("type", new JsonValue((double) type)); o.addChild("band", new JsonValue((double) m.getInt("band"))); arr.addChild(o); }
      d.remove("mounts"); d.addChild("mounts", arr);
      if (mirror) for (JsonValue bl = d.get("blocks").child; bl != null; bl = bl.next) for (JsonValue pt = bl.get("pts").child; pt != null; pt = pt.next) pt.child.set(-pt.child.asDouble(), null);   // the foe: the hull turned the other way
      return Design.from(d);
    } catch (Exception e) { throw new RuntimeException(e); }
    JsonValue s = r.get("ships").get(hull); JsonValue d = s.get(mirror ? "mirror" : "design");
    int keep = Integer.parseInt(System.getenv().getOrDefault(System.getenv("HULLB") != null ? "GUNSB" : "GUNS", "999")), k = 0; JsonValue prev = null; for (JsonValue m = d.get("mounts").child; m != null; m = m.next) { if (k++ >= keep) { if (prev != null) prev.next = null; break; } m.get("type").set((double) type, null); prev = m; }
    return Design.from(d);
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(77); int ta = Integer.parseInt(a[0]), tb = Integer.parseInt(a[1]); double maxSec = Double.parseDouble(a[2]); int hull = a.length > 3 ? Integer.parseInt(a[3]) : 1; double mid = a.length > 4 ? Double.parseDouble(a[4]) : 2500;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    ArrayList<Game.Slot> A = new ArrayList<>(), B = new ArrayList<>(); A.add(new Game.Slot(ship(r, hull, ta, false), "A", false)); B.add(new Game.Slot(ship(r, hull, tb, true), "B", false));
    JsonValue s0 = r.get("ships").get(hull); JsonValue d0 = s0.get("design"); d0.remove("mounts"); d0.addChild("mounts", new JsonValue(JsonValue.ValueType.array)); A.add(new Game.Slot(Design.from(d0), "stand-in", true));
    JsonValue iv = s0.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = 400;
    Battle bt = new Battle(A, B, mid, 200, inv, 2000); InputState in = new InputState(); double dt = 1.0 / 30; int frames = (int) (maxSec / dt);
    World S = World.S; Body ba = S.vsAllies.isEmpty() ? null : S.vsAllies.get(0), bb = S.vsFoes.get(0); String res = "draw"; double t = 0; if (System.getenv("HULLFILE") != null) { ba.idz = null; if (System.getenv("HULLB") == null) bb.idz = null; }   // the hull file has no decks, so every gun would count as unsupported and fall: switch the structure check off for the test
    double ha0 = Combat.hullFrac(ba), hb0 = Combat.hullFrac(bb);
    for (int f = 0; f < frames; f++) { bt.frame(dt, in); t += dt; if (System.getenv("BALLS") != null) { MAXB = Math.max(MAXB, S.balls.size()); for (Combat.Ball q : S.balls) TEAMS.add(q.team); for (Combat.Ball bl : S.balls) { if (bl.dead || bl.mass < 0.0001 || Math.hypot(bl.x - ba.x, bl.y - ba.y) / 28.2 > 400 || bl.team != ba.team) continue; if (!TRK.containsKey(bl)) TRK.put(bl, new double[] { 1e9, 0 }); double[] r2 = TRK.get(bl); double dd = Math.hypot(bl.x - bb.x, bl.y - bb.y) / 28.2; if (dd < r2[0]) { r2[0] = dd; r2[1] = bl.y - bb.y; } } } if (System.getenv("GALIVE") != null && f < 400) { int al = 0; for (Body.Gun g : ba.cannons) if (g.alive) al++; if (al < ba.cannons.size()) { System.out.println("guns die at frame " + f + " alive=" + al + " blocks=" + ba.blocks.size() + " hull=" + Combat.hullFrac(ba)); GALIVE_STOP = true; } } if (GALIVE_STOP) break; if (System.getenv("TRACE") != null && f % 300 == 0) System.out.println(String.format("t=%.0f dist=%.0f m holdA=%.0f holdB=%.0f M=%.0f vxA=%.1f vxB=%.1f", t, Math.abs(ba.x - bb.x) / 28.2, ba.ai.hold / 28.2, bb.ai.hold / 28.2, ba.M, ba.vx, bb.vx)); if (ba.sunk || ba.dead || bb.sunk || bb.dead) { res = (ba.sunk || ba.dead) && (bb.sunk || bb.dead) ? "both" : ba.sunk || ba.dead ? "B wins" : "A wins"; break; } }
    { int n = 0, al = 0, ld = 0; double cd = 0; for (Body.Gun g : ba.cannons) { n++; if (g.alive) al++; if (g.loaded) ld++; cd += g.cd; } System.out.println("gunsA n=" + n + " alive=" + al + " loaded=" + ld + " cdsum=" + cd + " reachA=" + (ba.cannons.isEmpty() ? 0 : Combat.aiGunReach(ba.cannons.get(0)) / 28.2)); }
    { int n = 0; double best = 1e9, sum = 0; for (double[] r2 : TRK.values()) { n++; best = Math.min(best, r2[0]); sum += r2[0]; } if (n > 0) System.out.println(String.format("balls tracked %d closest %.1f m mean-closest %.1f m", n, best, sum / n)); }
    System.out.println("early returns cap/loose/accepts " + java.util.Arrays.toString(Combat.RET));
    System.out.println("maxballs " + MAXB + " teams " + TEAMS + " ba.team=" + ba.team + " bb.team=" + bb.team);
    System.out.println("shots A(team0)=" + Combat.FIRED_P + " B=" + Combat.FIRED_E);
    System.out.println(String.format("why: A water=%.1f/%.1f under=%.1f lift=%.2f M=%.0f | B water=%.1f/%.1f M=%.0f", ba.water, ba.wres, ba.under, ba.lift, ba.M, bb.water, bb.wres, bb.M)); System.out.println(String.format("A=%d B=%d: %s at %.0fs  hullA=%.2f hullB=%.2f  dist=%.0f m", ta, tb, res, t, Combat.hullFrac(ba), Combat.hullFrac(bb), Math.abs(ba.x - bb.x) / 28.2));
  }
}
