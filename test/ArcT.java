import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** the firing window: long guns bear from a minimum range out to their full flight, the short guns bear out to a limit. ArcT */
public class ArcT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Body sh = Body.make(Design.from(r.get("ships").get(0).get("design")), 0); System.out.printf("ship len %.0f%n", Combat.shipLen(sh));
    for (int i : new int[] { 0, 1, 2, 3, 4, 5, 6, 29, 30, 41, 44, 62 }) { Data.Cannon c = Data.CANNONS[i]; if (c != null) System.out.printf("%-26s long %-5s bears from %5.0f to %7.0f px%n", c.name, Combat.longGun(c), Combat.minRange(sh, c, false), Math.min(99999, Combat.arcReach(sh, c, false))); }
    Data.Cannon car = Data.CANNONS[3], bom = Data.CANNONS[4], lon = Data.CANNONS[2], swi = Data.CANNONS[0], cul = Data.CANNONS[1], tsar = Data.CANNONS[29];
    must(Combat.longGun(lon) && Combat.longGun(cul), "the long gun and the culverin are long guns"); must(!Combat.longGun(car) && !Combat.longGun(bom) && !Combat.longGun(tsar) && !Combat.longGun(swi), "carronade, bombard, Tsar and swivel are not");
    must(Combat.arcReach(sh, lon, false) > 1e8, "a long gun is not limited at long range"); must(Combat.minRange(sh, lon, false) > 300, "but it has a minimum range (" + Math.round(Combat.minRange(sh, lon, false)) + " px)");
    must(Combat.minRange(sh, car, false) == 0 && Combat.minRange(sh, tsar, false) == 0, "short guns have none"); must(Combat.arcReach(sh, swi, false) > Combat.arcReach(sh, car, false), "a pivot gun bears widest");
    must(Combat.minRange(sh, lon, true) == 0 && Combat.arcReach(sh, lon, true) > 1e8, "a chase gun is not limited");
    double g = Combat.ARC_K; Combat.ARC_K = 0; must(Combat.arcReach(sh, lon, false) > 1e8 && Combat.minRange(sh, lon, false) == 0, "ARC_K 0 switches the window off"); Combat.ARC_K = g;
    System.out.println("ALL OK");
  }
}
