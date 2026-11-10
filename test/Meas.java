import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class Meas { public static void main(String[] a) throws Exception {
  Art.load("res/art"); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  for (JsonValue s : r.get("ships")) { Design d = Design.from(s.get("design")); double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (Block b : d.blocks) for (double[] p : b.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
    System.out.printf("%s: hull %.0f long x %.0f tall, %d decks, thickness decks:", s.getString("name"), x1 - x0, y1 - y0, d.decks.size()); for (Design.Deck k : d.decks) System.out.printf(" %.0f", k.t); System.out.println(" | gun mounts " + d.mounts.size()); }
  for (String k : new String[] { "gun_long", "gun_carronade", "gun_culverin", "gun_bombard", "rodman" }) { Art.Can c = Art.can(k); if (c != null) System.out.println(k + " art " + c.w + " x " + c.h); }
  for (int i = 0; i < Data.CANNONS.length; i++) { Data.Cannon c = Data.CANNONS[i]; System.out.println(i + " " + c.name + " len " + c.len + " wid " + c.wid + " cal " + c.cal); }
} }
