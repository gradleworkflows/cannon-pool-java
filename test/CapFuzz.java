import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** CapFuzz [hull] [frames] [seed] : the captain driven by random keys (walk, run, jump, up, down) from random spots on the deck, the sides and the ratlines. Every time he gets from outside the hull to inside it with no door, breach, opening, stair or ladder at the crossing, it is printed */
public class CapFuzz {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static boolean onLegal(Crew c, Squad sq) { if (c.ea < 0) return false; double ka = sq.nav.nodes.get(c.ea)[2], kb = sq.nav.nodes.get(c.eb)[2]; return sq.stairEdge(c.ea, c.eb) || sq.stairEdge(c.eb, c.ea) || sq.ladderEdge(c.ea, c.eb) || sq.ladderEdge(c.eb, c.ea); }
  public static void main(String[] a) throws Exception {
    int hull = a.length > 0 ? Integer.parseInt(a[0]) : 0, frames = a.length > 1 ? Integer.parseInt(a[1]) : 20000; long seed = a.length > 2 ? Long.parseLong(a[2]) : 1;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(hull);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 6000, "A", "B"); InputState in = new InputState();
    for (int i = 0; i < 120; i++) bt.frame(1 / 60.0, in); World S = World.S; Squad sq = S.player.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    { int bad2 = 0, n2 = 0; for (Body.RopeRt rp : S.player.ropes) { if (!rp.alive || !"rat".equals(rp.t)) continue; n2++; for (double st : new double[] { 0.05, 0.5, 0.95 }) {
        c.lad = rp; c.ladS = st; c.pm = 1; c.climbing = true; c.jumping = false; c.ea = c.eb = -1; double[][] e = Rig.ropeLocalPts(S.player, rp); double[] lo = e[0][1] >= e[1][1] ? e[0] : e[1], hi = lo == e[0] ? e[1] : e[0]; c.x = lo[0] + (hi[0] - lo[0]) * st; c.y = lo[1] + (hi[1] - lo[1]) * st + 20;
        in.walkL = in.walkR = in.jump = in.up = false; in.down = true; for (int i = 0; i < 700; i++) bt.frame(1 / 60.0, in); in.down = false;
        boolean inside = c.inHull(c.x, c.y - 22) && c.y > sq.topY(c.x) + 8; if (inside && !c.wallGap(c.x, c.y - 22)) { bad2++; System.out.println(String.format("RATLINE foot -> inside the hull at (%.0f,%.0f) ea=%d from rope start %.2f", c.x, c.y, c.ea, st)); } } }
      System.out.println("ratlines " + n2 + ": ended inside the hull after climbing down: " + bad2); }
    Random rnd = new Random(seed); int bad = 0; boolean was = false; double px = c.x, py = c.y; String lastAct = "";
    double x0 = 1e9, x1 = -1e9; for (Block bl : sq.nav.d.blocks) for (double[] p : bl.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); }
    for (int f = 0; f < frames; f++) {
      if (f % 12 == 0) { in.walkL = in.walkR = in.jump = in.up = in.down = in.run = false; int k = rnd.nextInt(8); if (k == 0) in.walkL = true; else if (k == 1) in.walkR = true; else if (k == 2) { in.walkL = true; in.jump = true; } else if (k == 3) { in.walkR = true; in.jump = true; } else if (k == 4) in.up = true; else if (k == 5) in.down = true; else if (k == 6) { in.walkR = rnd.nextBoolean(); in.walkL = !in.walkR; in.run = true; } in.use = rnd.nextInt(6) == 0; }
      else in.jump = false;
      if (f % 900 == 0) { c.x = x0 + rnd.nextDouble() * (x1 - x0); c.y = sq.topY(c.x) - 1; c.vx = c.vy = 0; c.jumping = false; }      // back on the top deck at a random place
      if (f % 90 == 45) for (int tries = 0; tries < 40; tries++) { double tx = x0 - 80 + rnd.nextDouble() * (x1 - x0 + 160), ty = sq.topY(tx) - 260 + rnd.nextDouble() * 330; if (c.inHull(tx, ty - 22) || ty > sq.topY(tx) + 120 && Math.abs(tx - x0) > 20 && Math.abs(tx - x1) > 20) continue; c.x = tx; c.y = ty; c.vx = (rnd.nextDouble() - 0.5) * 400; c.vy = (rnd.nextDouble() - 0.3) * 300; c.jumping = true; c.pm = 0; c.climbing = false; c.ea = c.eb = -1; break; }   // thrown into the air outside the hull
      px = c.x; py = c.y; boolean wasIn = c.inHull(px, py - 22) && py > sq.topY(px) + 8;
      bt.frame(1 / 60.0, in);
      boolean now = c.inHull(c.x, c.y - 22) && c.y > sq.topY(c.x) + 8;
      if (now && !wasIn && !c.wallGap(c.x, c.y - 22) && !c.wallGap(px, py - 22) && !onLegal(c, sq)) { bad++; if (bad <= 12) System.out.println(String.format("IN f=%d from (%.0f,%.0f) to (%.0f,%.0f) top=%.0f pm=%d climbing=%b jumping=%b ea=%d kinds=%s", f, px, py, c.x, c.y, sq.topY(c.x), c.pm, c.climbing, c.jumping, c.ea, c.ea < 0 ? "-" : (int) sq.nav.nodes.get(c.ea)[2] + "/" + (int) sq.nav.nodes.get(c.eb)[2])); }
    }
    System.out.println("hull " + hull + " seed " + seed + ": illegal entries " + bad);
  }
}
