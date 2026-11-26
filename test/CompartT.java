import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** CompartT [hull] : the rooms of a stock hull (how many, how big), then a hole low in it flooding for 60 s: how much water each room takes */
public class CompartT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); int hull = a.length > 0 ? Integer.parseInt(a[0]) : 1;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.from(r.get("ships").get(hull).get("design"));
    Body b = Body.make(d, 0); b.placeBody(0, Data.SEA - 100 - 1000);
    System.out.println("decks=" + d.decks.size() + " walls=" + d.walls.size() + " stairs=" + d.stairs.size() + " idz=" + (b.idz != null));
    Compart c = Compart.of(b); System.out.println("rooms=" + c.n + " cells=" + java.util.Arrays.toString(c.cells).substring(0, Math.min(200, java.util.Arrays.toString(c.cells).length())));
    System.out.println("wres=" + b.wres);
  }
}
