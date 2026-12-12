import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** BellT: the smiths cast bells, the yard rule (a deck beneath, within reach, room to stand), the watch strikes, and a sailor who walks to the bell and rings it */
public class BellT {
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
    ShipBell.strikes = 0; ShipBell.hour = 3.4; for (int i = 0; i < 30; i++) q.update(1 / 60.0); ShipBell.hour = 3.52; boolean went = false, pulled = false;
    for (int i = 0; i < 60 * 14; i++) { q.update(1 / 60.0); if (qm.mode == Crew.M_COOK && "bell".equals(qm.cookAt)) { went = true; if (!qm.moving() && qm.act == CrewAnim.A_PULL) pulled = true; } }
    chk("the quartermaster went to the bell", went); chk("he pulled the rope (pull animation)", pulled); chk("seven strikes at 3:30 (" + ShipBell.strikes + ")", ShipBell.strikes == 7); chk("he is back to his watch", qm.mode != Crew.M_COOK);
    double[] sw = ShipBell.swing(p); chk("the bell rocked after a strike", sw != null);
    ShipBell.strikes = 0; ShipBell.hour = 4.02; for (int i = 0; i < 60 * 14; i++) q.update(1 / 60.0); chk("eight strikes at 4:00 (" + ShipBell.strikes + ")", ShipBell.strikes == 8);
    ShipBell.strikes = 0; q.alarm(true); for (int i = 0; i < 60 * 12; i++) q.update(1 / 60.0); chk("the alarm rings rapidly and then midships (" + ShipBell.strikes + " strikes)", ShipBell.strikes >= 20);
    // no bell, no ringing
    p.idz.bells.clear(); ShipBell.strikes = 0; q.alarm(false); ShipBell.hour = 5.02; for (int i = 0; i < 60 * 10; i++) q.update(1 / 60.0); chk("a ship without a bell rings nothing", ShipBell.strikes == 0);
    System.out.println(bad == 0 ? "ALL OK" : "FAIL " + bad);
  }
}
