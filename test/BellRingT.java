import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** BellRingT (extra): the fog signal, the funeral, an arrival and the New Year are rung by the crew; BellT: the smiths cast bells, the yard rule (a deck beneath, within reach, room to stand), the watch strikes, and a sailor who walks to the bell and rings it */
public class BellRingT {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R; R.gold = 100000;
    int[] want = { 8, 1, 2, 3, 4, 5, 6, 7 }; // half hours 0.0 (=24), 0.5 ... checked below
    chk("0:30 one bell", ShipBell.count(0.5) == 1); chk("1:00 two", ShipBell.count(1.0) == 2); chk("3:30 seven", ShipBell.count(3.5) == 7); chk("4:00 eight", ShipBell.count(4.0) == 8); chk("midnight eight", ShipBell.count(24) == 8);
    chk("16:00 eight", ShipBell.count(16.0) == 8); chk("16:30 one (first dog watch)", ShipBell.count(16.5) == 1); chk("18:00 four", ShipBell.count(18.0) == 4); chk("18:30 one", ShipBell.count(18.5) == 1); chk("19:30 three", ShipBell.count(19.5) == 3); chk("20:00 eight", ShipBell.count(20.0) == 8);
    // the smiths
    int made = 0; for (Smiths.Smith s : Smiths.at("home", 2)) for (int i = 0; i < Smiths.BELLS.length; i++) if (Smiths.canMake(s, Smiths.bellKey(i)) && Smiths.trusted(s, Smiths.bellKey(i))) made++;
    chk("some smith can cast a bell", made > 0);
    String err = null; Smiths.Smith ms = null; for (Smiths.Smith s : Smiths.at("home", 2)) if (Smiths.canMake(s, Smiths.bellKey(0)) && Smiths.have(s, Smiths.bellKey(0), 0)) { ms = s; break; }
    if (ms != null) { err = Smiths.order(ms, Smiths.bellKey(0), 2, R, new cp.app.Inventory()); chk("ordering a hand bell works (" + err + ")", err.isEmpty()); chk("two bells in the stores", R.stock("bell:0") == 2); }
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); Body p = World.S.player; Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q;
    Crew qm = q.crew.get(0); qm.sailor.job = "quartermaster"; qm.mode = Crew.M_STAND; int nd = q.nav.nearest(qm.x, qm.y, 400); double[] np = q.nav.nodes.get(nd); qm.x = np[0]; qm.y = np[1];
    // the yard rule: np is a floor node on a deck (or the hull floor); find the deck under it
    Design.Bell b = new Design.Bell(); b.type = 1; b.x = np[0]; double h = (Double) Smiths.BELLS[1][3];
    int di = -1; for (int i = 0; i < p.idz.decks.size(); i++) if (Interior.deckAt(p.idz.decks.get(i), np[0]) && Math.abs(Interior.dkTop(p.idz.decks.get(i), np[0]) - np[1]) < 4) di = i; System.out.println("floor node y " + np[1] + " on deck " + di);
    double floor = np[1];
    b.y = floor - 30 - h / 2; String why = Interior.bellWhy(p.idz, b.x, b.y, 1); System.out.println("rim 30 above: " + why); chk("a bell with its rim 30 above the deck is fine", why == null || why.contains("room"));
    b.y = floor - 200 - h / 2; why = Interior.bellWhy(p.idz, b.x, b.y, 1); chk("a bell 200 above the deck is refused (" + why + ")", why != null); 
    b.y = floor - 2 - h / 2; why = Interior.bellWhy(p.idz, b.x, b.y, 1); chk("a bell touching the deck is too low", why != null && why.startsWith("Too low"));
    b.y = floor - (Interior.BELL_REACH - 2) - h / 2; why = Interior.bellWhy(p.idz, b.x, b.y, 1); chk("at the reach limit it is accepted or lacks only room (" + why + ")", why == null || why.contains("room") || why.contains("way"));
    b.y = floor - (Interior.BELL_REACH + 8) - h / 2; why = Interior.bellWhy(p.idz, b.x, b.y, 1); chk("just past the reach it is refused", why != null && why.startsWith("Too high"));
    // pick a spot that passes
    double fy = -1; for (double hh = 12; hh <= 60; hh += 4) { b.y = floor - hh - h / 2; if (Interior.bellWhy(p.idz, b.x, b.y, 1) == null) { fy = b.y; break; } }
    chk("some height in reach is accepted", fy > -1); if (fy < 0) { System.out.println("FAIL"); return; } b.y = fy; p.idz.bells.add(b);
    q.alarm(false); R.day = 10; ShipBell.hour = 10.0; for (int i = 0; i < 90; i++) q.update(1 / 60.0);
    ShipBell.strikes = 0; ShipBell.fog = 0.2; for (int i = 0; i < 60 * 20; i++) q.update(1 / 60.0); chk("thin mist: no fog signal (" + ShipBell.strikes + ")", ShipBell.strikes == 0);
    ShipBell.fog = 0.8; for (int i = 0; i < 60 * 20; i++) q.update(1 / 60.0); chk("thick fog: nine strokes of the fog signal (" + ShipBell.strikes + ")", ShipBell.strikes == 9); ShipBell.fog = 0;
    for (int i = 0; i < 60 * 8; i++) q.update(1 / 60.0);
    ShipBell.strikes = 0; ShipBell.request(q, ShipBell.arrive()); for (int i = 0; i < 60 * 14; i++) q.update(1 / 60.0); chk("an arrival: four strokes (" + ShipBell.strikes + ")", ShipBell.strikes == 4);
    ShipBell.strikes = 0; q.alarm(true); Crew dead = q.crew.get(7); dead.ballKill(); for (int i = 0; i < 60 * 20; i++) q.update(1 / 60.0); int during = ShipBell.strikes; q.alarm(false); for (int i = 0; i < 60 * 2; i++) q.update(1 / 60.0); ShipBell.strikes = 0; for (int i = 0; i < 60 * 40; i++) { q.update(1 / 60.0); }
    chk("a man died: the funeral waits for the fighting to end, then the bell tolls (" + ShipBell.strikes + " strokes; a new fight can break it off, as for any bell)", ShipBell.strikes >= 5 && ShipBell.strikes <= 8 && during >= 20);
    for (int i = 0; i < 60 * 8; i++) q.update(1 / 60.0); R.day = 364; ShipBell.hour = 23.8; for (int i = 0; i < 60; i++) q.update(1 / 60.0); ShipBell.strikes = 0; ShipBell.hour = 0.05; for (int i = 0; i < 60 * 25; i++) q.update(1 / 60.0);
    chk("the New Year's midnight: sixteen strokes (" + ShipBell.strikes + ")", ShipBell.strikes == 16);
    for (int i = 0; i < 60 * 10; i++) q.update(1 / 60.0); R.day = 10; ShipBell.hour = 23.8; for (int i = 0; i < 60 * 14; i++) q.update(1 / 60.0); ShipBell.strikes = 0; ShipBell.hour = 0.05; for (int i = 0; i < 60 * 25; i++) q.update(1 / 60.0);
    chk("an ordinary midnight: eight bells only (" + ShipBell.strikes + ")", ShipBell.strikes == 8);
    // by the captain's own hand: he stands under the rope and rings (no sailor goes)
    Crew cap = q.crew.get(3); q.captain = null; if (cap != null) { cap.mode = Crew.M_PLAYER; int bn = ShipBell.standNode(q, p.idz, b); double[] bq = q.nav.nodes.get(bn); cap.x = bq[0]; cap.y = bq[1]; ShipBell.strikes = 0; q.captain = cap; boolean byHand = ShipBell.ringByHand(q, ShipBell.watch(3)); q.captain = null; cap.mode = Crew.M_STAND; for (int i = 0; i < 60 * 8; i++) q.update(1 / 60.0); chk("the captain rings by hand (" + byHand + ", " + ShipBell.strikes + " strikes)", byHand && ShipBell.strikes == 3); cap.x = bq[0] + 400; ShipBell.strikes = 0; cap.mode = Crew.M_PLAYER; q.captain = cap; boolean far = ShipBell.ringByHand(q, ShipBell.watch(2)); q.captain = null; cap.mode = Crew.M_STAND; for (int i = 0; i < 60 * 14; i++) q.update(1 / 60.0); chk("away from a bell a sailor is sent instead (" + far + ", " + ShipBell.strikes + " strikes)", !far && ShipBell.strikes == 2); } else System.out.println("(no captain in this setup)");
    System.out.println(bad == 0 ? "ALL OK" : "FAIL " + bad);
  }
}
