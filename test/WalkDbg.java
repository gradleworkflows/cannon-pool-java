import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class WalkDbg {
  static void at(Design d, double x) {
    double[] col = Interior.hullColumn(d, x); System.out.printf("  x %.0f hull top %s floor %s%n", x, col == null ? "-" : String.format("%.1f", col[0]), col == null ? "-" : String.format("%.1f", col[1]));
    if (col == null) return;
    double fy = col[1] - Nav.FLOOR_IN; System.out.printf("    floor y %.1f headroom %.1f%n", fy, fy - Nav.ceilingAbove(d, x, fy, col[0]));
    for (int i = 0; i < d.decks.size(); i++) { Design.Deck e = d.decks.get(i); if (!(Interior.deckAt(e, x) && x >= e.x0 && x <= e.x1)) continue; double ty = Interior.dkTop(e, x); System.out.printf("    deck %d top %.1f headroom %.1f (above hull top %b)%n", i, ty, ty - Nav.ceilingAbove(d, x, ty, col[0]), ty > col[0]); }
    System.out.printf("    weather %.1f%n", Nav.weatherY(d, x));
  }
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(Integer.parseInt(a[0])).get("design").toJson(JsonWriter.OutputType.json));
    for (int k = 1; k < a.length; k++) at(d, Double.parseDouble(a[k]));
  }
}
