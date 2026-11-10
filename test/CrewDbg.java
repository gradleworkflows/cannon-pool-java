import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*; import cp.draw.*;
public class CrewDbg { public static void main(String[] a) throws Exception {
  Art.load("res/art"); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
  Squad A = Squad.of(d, null, 0, 1); System.out.println("top nodes " + A.top.size() + " low " + A.low.size() + " crew " + A.crew.size());
  A.alarm(true); for (int i = 0; i < 60 * 12; i++) A.update(1 / 60.0);
  int[] md = new int[8]; int ontop = 0; for (Crew c : A.crew) { md[c.mode]++; if (c.onTop) ontop++; }
  System.out.println(Arrays.toString(md) + " onTop " + ontop);
  for (int i = 0; i < 6; i++) { Crew c = A.crew.get(i); int h = A.nav.nearest(c.x, c.y, 40); System.out.println("crew " + i + " mode " + c.mode + " pos " + c.x + "," + c.y + " here " + h + (h >= 0 ? " kind " + A.nav.nodes.get(h)[2] + " ny " + A.nav.nodes.get(h)[1] : "") + " path " + c.path.length + " pi " + c.pi + " dest " + c.dest); }
} }
