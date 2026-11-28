import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** the firing arc: how far along the track each gun class bears (ARC_GAP * tan(traverse)). ArcT */
public class ArcT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Body sh = Body.make(Design.from(r.get("ships").get(0).get("design")), 0); System.out.printf("ship length %.0f px, gap %.0f%n", Combat.shipLen(sh), Combat.ARC_K * Combat.shipLen(sh));
    for (int i : new int[] { 0, 1, 2, 3, 4, 5, 6, 30, 41, 62 }) { Data.Cannon c = Data.CANNONS[i]; if (c != null) System.out.printf("%-26s traverse %2.0f deg  bears to %5.0f px (chase: %s)%n", c.name, Combat.arcDeg(c), Combat.arcReach(sh, c, false), Combat.arcReach(sh, c, true) > 1e8 ? "unlimited" : "limited"); }
    Data.Cannon car = Data.CANNONS[3], bom = Data.CANNONS[4], lon = Data.CANNONS[2], swi = Data.CANNONS[0];
    must(Combat.arcReach(sh, car, false) > Combat.arcReach(sh, lon, false), "a carronade on its slide bears further along the track than a long gun");
    must(Combat.arcReach(sh, bom, false) > Combat.arcReach(sh, lon, false), "a bombard bears further than a long gun, so the short guns get their turn");
    must(Combat.arcReach(sh, swi, false) > Combat.arcReach(sh, car, false), "a pivot gun bears widest");
    must(Combat.arcReach(sh, lon, true) > 1e8, "a chase gun is not limited");
    double g = Combat.ARC_K; Combat.ARC_K = 0; must(Combat.arcReach(sh, lon, false) > 1e8, "ARC_K 0 switches the arc off"); Combat.ARC_K = g;
    System.out.println("ALL OK");
  }
}
