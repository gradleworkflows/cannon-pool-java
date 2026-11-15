import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SurgeryTest: a wounded sailor is taken to the cockpit, the curtain closes, a bad wound needs a crate from the surgeon's room, the curtain opens when he is cured */
public class SurgeryTest {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  static Design.Room room(String type, double x0, double y0, double x1, double y1) { Design.Room r = new Design.Room(); r.type = type; r.pts = new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; r.box(); return r; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); Body p = World.S.player; Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q;
    Crew doc = q.crew.get(0), pat = q.crew.get(1); doc.sailor.job = "surgeon"; for (Crew c : q.crew) { c.mode = Crew.M_STAND; }
    int nd = q.nav.nearest(doc.x, doc.y, 400); double[] np = q.nav.nodes.get(nd); doc.x = np[0]; doc.y = np[1]; pat.x = np[0]; pat.y = np[1];
    for (int i = 0; i < 300; i++) q.update(1 / 60.0); pat.hp = pat.maxHp * 0.9; chk("no cockpit: the surgeon does not work", !q.surgery.on() && !q.surgery.busy());
    ArrayList<double[]> row = new ArrayList<>(); for (int i = 0; i < q.nav.nodes.size(); i++) { double[] n = q.nav.nodes.get(i); if (q.nav.reach[i] && Math.abs(n[1] - np[1]) < 1 && q.comp[i] == q.comp[nd]) row.add(n); }
    row.sort(Comparator.comparingDouble(n -> n[0])); double minX = row.get(0)[0], maxX = row.get(row.size() - 1)[0]; System.out.println("row of " + row.size() + " nodes " + minX + " .. " + maxX);
    double mid = (minX + maxX) / 2; p.idz.rooms.add(room("cockpit", mid - 80, np[1] - 60, mid, np[1] + 2)); p.idz.rooms.add(room("surgeon", mid + 20, np[1] - 60, mid + 100, np[1] + 2));
    chk("a cockpit and a surgeon make the surgery work", q.surgery.on());
    pat.hp = pat.maxHp * 0.2; boolean closed = false, crate = false, open = false, carried = false; double maxCur = 0;
    for (int i = 0; i < 60 * 120; i++) { q.update(1 / 60.0); maxCur = Math.max(maxCur, q.surgery.curtain); if (q.surgery.curtain > 0.99) closed = true; if (q.surgery.phase == 2 || q.surgery.phase == 3) crate = true; if (doc.carryKind == 100) carried = true; if (closed && q.surgery.phase < 0 && q.surgery.curtain < 0.01) { open = true; break; } }
    chk("the patient was brought and the curtain closed", closed); chk("a bad wound sent the surgeon for a crate", crate && Surgery.crates > 0); chk("he carried the crate", carried);
    chk("the patient is cured", pat.hp >= pat.maxHp * 0.9); chk("the curtain opened again and both are free", open && pat.mode != Crew.M_CARE && doc.mode != Crew.M_CARE);
    double dx0 = doc.x; chk("both stand upright when the curtain opens", doc.act != CrewAnim.A_SIT && pat.act != CrewAnim.A_SIT); double px0 = pat.x; double far = 0; boolean docStayed = true; for (int i = 0; i < 60 * 40; i++) { q.update(1 / 60.0); far = Math.max(far, Math.abs(pat.x - px0)); if (i < 60 * 12 && (Math.abs(doc.x - dx0) > 2 || !q.surgery.room("cockpit").contains(doc.x, doc.y - 8))) docStayed = false; }
    chk("the surgeon stays standing by the cockpit", docStayed); chk("the cured man goes back to his labours", far > 8 || pat.mode != Crew.M_STAND);
    for (int i = 0; i < 60 * 40; i++) q.update(1 / 60.0); chk("after a while the surgeon goes about his business again", doc.stay <= 0);
    System.out.println(bad == 0 ? "ALL OK" : "FAIL");
  }
}
