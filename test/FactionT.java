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
    foe.faction = Factions.ENGLAND; foe.susp = 0; foe.engaged = false; S.trueFaction = Factions.PIRATES; S.flagUp = Factions.PIRATES;
    chk("true colours: the English ship does not stand down", !Factions.standsDown(S, foe, p));
    // false English colours: it stands down
    S.flagUp = Factions.ENGLAND; chk("under the English flag the English ship stands down", Factions.standsDown(S, foe, p));
    S.flagUp = Factions.FRANCE; chk("under the French flag the English ship does not stand down (they are at war)", !Factions.standsDown(S, foe, p));
    S.flagUp = Factions.MERCHANT; chk("a merchant's flag is taken by a navy for a friend", Factions.standsDown(S, foe, p));
    S.flagUp = Factions.ENGLAND;
    // the ambush: far off it neither fires nor doubts you
    long fired0 = Combat.FIRED_E; for (int f = 0; f < 60 * 40; f++) { foe.x = p.x + 2900; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; } 
    chk("far off: it has not fired (" + (Combat.FIRED_E - fired0) + " shots) and does not doubt you (" + foe.susp + ")", Combat.FIRED_E == fired0 && foe.susp == 0);
    // close: it comes to see through the colours
    foe.watch = 0.3; for (int f = 0; f < 60 * 120 && foe.susp < 1; f++) { foe.x = p.x + 1000; foe.vx = 0; Factions.watch(S, p, 1.0 / 60); } chk("close up it sees through the flag (" + foe.susp + ")", foe.susp >= 1 && !Factions.standsDown(S, foe, p));
    foe.susp = 0; double s1 = 0, s2 = 0; foe.watch = 0.3; for (int f = 0; f < 600; f++) { foe.x = p.x + 1000; Factions.watch(S, p, 1.0 / 60); } s1 = foe.susp; foe.susp = 0; foe.watch = 1.0; for (int f = 0; f < 600; f++) { foe.x = p.x + 1000; Factions.watch(S, p, 1.0 / 60); } s2 = foe.susp; chk("a keen watch doubts faster (" + s1 + " vs " + s2 + ")", s2 > s1);
    foe.susp = 0; S.known[Factions.ENGLAND] = true; foe.watch = 0.3; for (int f = 0; f < 600; f++) { foe.x = p.x + 1000; Factions.watch(S, p, 1.0 / 60); } chk("a ship that knows yours doubts much faster (" + foe.susp + ")", foe.susp > 3 * s1 || foe.susp >= 1); S.known[Factions.ENGLAND] = false; foe.susp = 0;
    // first shot: true colours go up, it fights
    S.flagUp = Factions.ENGLAND; Factions.shotAt(S, foe, true); chk("the first shot runs up the true colours", S.flagUp == Factions.PIRATES && foe.engaged && !Factions.standsDown(S, foe, p));
    // the ledger: a navy man by birth sinks allied ships by accident
    S.trueFaction = Factions.ENGLAND; S.flagUp = Factions.ENGLAND; Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false);
    ArrayList<Body.Gun> allGuns = foe.cannons; foe.cannons = new ArrayList<>(allGuns.subList(0, 4));      // a small ship
    for (int i = 1; i <= 3; i++) { foe.faction = Factions.DUTCH; foe.hitByPlayer = true; foe.designated = false; foe.fixed = false; foe.firedFirst = false; Factions.sunk(S, foe); } chk("three accidents are forgiven (" + S.pts[Factions.DUTCH] + ")", !S.hostile[Factions.DUTCH] && S.pts[Factions.DUTCH] == 3);
    foe.hitByPlayer = true; Factions.sunk(S, foe); chk("the fourth is not", S.hostile[Factions.DUTCH]);
    Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.fixed = true;
    foe.hitByPlayer = true; Factions.sunk(S, foe); chk("one influential ship is 2 points and forgiven", !S.hostile[Factions.DUTCH] && S.pts[Factions.DUTCH] == 2);
    foe.hitByPlayer = true; Factions.sunk(S, foe); chk("two influential ships are enough", S.hostile[Factions.DUTCH]);
    Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.fixed = false; foe.designated = true; foe.hitByPlayer = true; Factions.sunk(S, foe); chk("a ship he chose and sank counts at once", S.hostile[Factions.DUTCH] && S.bounty[Factions.DUTCH] > 0);
    Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.designated = false; foe.firedFirst = true; foe.hitByPlayer = true; Factions.sunk(S, foe); chk("a ship that opened fire is no blame", S.pts[Factions.DUTCH] == 0 && !S.hostile[Factions.DUTCH]);
    Arrays.fill(S.pts, 0); foe.firedFirst = false; foe.faction = Factions.FRANCE; foe.hitByPlayer = true; Factions.sunk(S, foe); chk("sinking an enemy at war with him is no blame", S.pts[Factions.FRANCE] == 0);
    S.pts[Factions.SPAIN] = 3; Factions.days(S, 5); chk("accidents are forgotten with the days", S.pts[Factions.SPAIN] == 1);
    foe.cannons = allGuns; foe.faction = Factions.DUTCH; Arrays.fill(S.pts, 0); Arrays.fill(S.hostile, false); foe.hitByPlayer = true; foe.designated = false; Factions.sunk(S, foe); chk("a big ship (24 guns or more) is worth 2 points (" + S.pts[Factions.DUTCH] + ")", S.pts[Factions.DUTCH] == 2);
    chk("the United States is a power (" + Factions.name(Factions.AMERICA) + "), friendly to France, at war with pirates", Factions.rel(Factions.AMERICA, Factions.FRANCE) == 1 && Factions.rel(Factions.AMERICA, Factions.PIRATES) == -2 && Factions.N == 8);
    S.trueFaction = Factions.PIRATES; S.flagUp = Factions.AMERICA; foe.faction = Factions.FRANCE; foe.engaged = false; foe.susp = 0; chk("a French ship takes the American flag for a friend's", Factions.standsDown(S, foe, p));
    foe.faction = Factions.ENGLAND; chk("the English only keep an eye on it (neutral)", Factions.standsDown(S, foe, p)); foe.faction = Factions.SPAIN; chk("a Spanish ship does not stand down for the American flag", !Factions.standsDown(S, foe, p));
    // Y cycles the flag
    S.trueFaction = Factions.PIRATES; S.flagUp = Factions.PIRATES; int s0 = S.flagUp; in.flagKey = true; bt.frame(1.0 / 60, in); in.flagKey = false; bt.frame(1.0 / 60, in); chk("Y raises the next flag (" + Factions.name(S.flagUp) + ")", S.flagUp == (s0 + 1) % Factions.N);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
