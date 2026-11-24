import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** HamSweep : how many 4 px steps of floor along the bundled ships take a hammock / a bunk bed */
public class HamSweep { public static void main(String[] a) throws Exception {
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  for (int s = 0; s < r.get("ships").size; s++) { Design d = Design.from(r.get("ships").get(s).get("design")); Nav nv = new Nav(d); int h = 0, b = 0;
    for (double[] p : nv.nodes) { if (p[2] == Nav.K_STAIR || p[2] == Nav.K_TOP) continue; if (Nav.bedFits(d, p[0], p[1], true)) h++; if (Nav.bedFits(d, p[0], p[1], false)) b++; }
    System.out.println(r.get("ships").get(s).getString("name") + ": floor spots " + nv.nodes.size() + ", hammock fits " + h + ", bunk fits " + b); } } }
