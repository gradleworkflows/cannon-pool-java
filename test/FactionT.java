import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** FactionT: flags, suspicion, the ambush, and the accident ledger */
public class FactionT {
  static int ok, bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); InputState in = new InputState();
    World S = World.S; Squad.DARK = 0; for (int f = 0; f < 120; f++) bt.frame(1.0 / 60, in);
    Body p = S.player; Body foe = null; for (Body b : S.bodies) if (b.team != p.team) foe = b; S.furled = true;
    chk("the enemy was given a power (" + Factions.name(foe.faction) + ")", foe.faction >= 0);
    // true colours: nobody stands down, fights as before
    foe.faction = Factions.OSTRA; foe.susp = 0; foe.engaged = false; S.trueFaction = Factions.PIRATES; S.flagUp = Factions.PIRATES;
    chk("true colours: the Ostrian ship does not stand down", !Factions.standsDown(S, foe, p));
    // false English colours: it stands down
    S.flagUp = Factions.OSTRA; chk("under the Ostrian flag the Ostrian ship stands down", Factions.standsDown(S, foe, p));
    S.flagUp = Factions.VARN; chk("under the Varn flag the Ostrian ship does not stand down (the Varn raid their coast)", !Factions.standsDown(S, foe, p));
    S.flagUp = Factions.MERCHANT; chk("a merchant's flag is taken by a navy for a friend", Factions.standsDown(S, foe, p));
    S.flagUp = Factions.OSTRA;
    // the ambush: far off it neither fires nor doubts you
    long fired0 = Combat.FIRED_E; for (int f = 0; f < 60 * 40; f++) { foe.x = p.x + 2900; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; } 
    chk("far off: it has not fired (" + (Combat.FIRED_E - fired0) + " shots) and does not doubt you (" + foe.susp + ")", Combat.FIRED_E == fired0 && foe.susp == 0);
    // close: it comes to see through the colours
    foe.watch = 0.3; for (int f = 0; f < 60 * 120 && foe.susp < 1; f++) { foe.x = p.x + 1000; foe.vx = 0; Factions.watch(S, p, 1.0 / 60); } chk("close up it sees through the flag (" + foe.susp + ")", foe.susp >= 1 && !Factions.standsDown(S, foe, p));
    foe.susp = 0; double s1 = 0, s2 = 0; foe.watch = 0.3; for (int f = 0; f < 600; f++) { foe.x = p.x + 1000; Factions.watch(S, p, 1.0 / 60); } s1 = foe.susp; foe.susp = 0; foe.watch = 1.0; for (int f = 0; f < 600; f++) { foe.x = p.x + 1000; Factions.watch(S, p, 1.0 / 60); } s2 = foe.susp; chk("a keen watch doubts faster (" + s1 + " vs " + s2 + ")", s2 > s1);
    foe.susp = 0; S.known[Factions.OSTRA] = true; foe.watch = 0.3; for (int f = 0; f < 600; f++) { foe.x = p.x + 1000; Factions.watch(S, p, 1.0 / 60); } chk("a ship that knows yours doubts much faster (" + foe.susp + ")", foe.susp > 3 * s1 || foe.susp >= 1); S.known[Factions.OSTRA] = false; foe.susp = 0;
    // first shot: true colours go up, it fights
    S.flagUp = Factions.OSTRA; Factions.shotAt(S, foe, true); chk("the first shot runs up the true colours", S.flagUp == Factions.PIRATES && foe.engaged && !Factions.standsDown(S, foe, p));
    // the ledger: a navy man by birth sinks allied ships by accident
    S.trueFaction = Factions.OSTRA; S.flagUp = Factions.OSTRA; Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false);
    ArrayList<Body.Gun> allGuns = foe.cannons; foe.cannons = new ArrayList<>(allGuns.subList(0, 4));      // a small ship
    for (int i = 1; i <= 3; i++) { foe.faction = Factions.HESHI; foe.hitByPlayer = true; foe.designated = false; foe.fixed = false; foe.firedFirst = false; Factions.sunk(S, foe); } chk("three accidents are forgiven (" + S.pts[Factions.HESHI] + ")", !S.hostile[Factions.HESHI] && S.pts[Factions.HESHI] == 3);
    foe.hitByPlayer = true; Factions.sunk(S, foe); chk("the fourth is not", S.hostile[Factions.HESHI]);
    Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.fixed = true;
    foe.hitByPlayer = true; Factions.sunk(S, foe); chk("one influential ship is 2 points and forgiven", !S.hostile[Factions.HESHI] && S.pts[Factions.HESHI] == 2);
    foe.hitByPlayer = true; Factions.sunk(S, foe); chk("two influential ships are enough", S.hostile[Factions.HESHI]);
    Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.fixed = false; foe.designated = true; foe.hitByPlayer = true; Factions.sunk(S, foe); chk("a ship he chose and sank counts at once", S.hostile[Factions.HESHI] && S.bounty[Factions.HESHI] > 0);
    Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.designated = false; foe.firedFirst = true; foe.hitByPlayer = true; Factions.sunk(S, foe); chk("a ship that opened fire is no blame", S.pts[Factions.HESHI] == 0 && !S.hostile[Factions.HESHI]);
    Arrays.fill(S.pts, 0); foe.firedFirst = false; foe.faction = Factions.VARN; foe.hitByPlayer = true; Factions.sunk(S, foe); chk("sinking an enemy at war with him is no blame", S.pts[Factions.VARN] == 0);
    S.pts[Factions.QADAR] = 3; Factions.days(S, 5); chk("accidents are forgotten with the days", S.pts[Factions.QADAR] == 1);
    foe.cannons = allGuns; foe.faction = Factions.HESHI; Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.hitByPlayer = true; foe.designated = false; Factions.sunk(S, foe); chk("a big ship (24 guns or more) is worth 2 points (" + S.pts[Factions.HESHI] + ")", S.pts[Factions.HESHI] == 2);
    // Y cycles the flag
    S.trueFaction = Factions.PIRATES; S.flagUp = Factions.PIRATES; int s0 = S.flagUp; in.flagKey = true; bt.frame(1.0 / 60, in); in.flagKey = false; bt.frame(1.0 / 60, in); chk("Y raises the next flag (" + Factions.name(S.flagUp) + ")", S.flagUp == (s0 + 1) % Factions.N);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
