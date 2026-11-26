import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** DeckWalk file.json|hullIndex [guns] : the captain walks the weather deck from end to end and back (walk, then run, then with a jump now and then): prints every time he is behind the hull's planking, and where he gets stuck */
public class DeckWalk {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design d; if (a[0].endsWith(".json")) { JsonValue j = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(a[0])))); d = withBeds(j.has("design") ? j.get("design") : j); } else d = withBeds(r.get("ships").get(Integer.parseInt(a[0])).get("design"));
    Battle bt = new Battle(d, inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 6000, "A", "B"); InputState in = new InputState();
    for (int i = 0; i < 120; i++) bt.frame(1 / 60.0, in); in.helm = true; for (int i = 0; i < 2; i++) bt.frame(1 / 60.0, in); in.helm = false; for (int i = 0; i < 4; i++) bt.frame(1 / 60.0, in); World S = World.S; Squad sq = S.player.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    double x0 = 1e9, x1 = -1e9; for (Block bl : sq.nav.d.blocks) for (double[] p : bl.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); }
    System.out.println("hull x " + (int) x0 + ".." + (int) x1 + " captain at (" + (int) c.x + "," + (int) c.y + ") top=" + (int) sq.topY(c.x));
    if (a.length > 1) { double sx = Double.parseDouble(a[1]), sy = Double.parseDouble(a[2]); c.x = sx; c.y = sy; c.ea = c.eb = -1; int n0 = sq.nav.nearest(sx, sy, 60); System.out.println("start near node " + n0 + (n0 >= 0 ? " at (" + (int) sq.nav.nodes.get(n0)[0] + "," + (int) sq.nav.nodes.get(n0)[1] + ")" : "")); if (n0 >= 0) c.settle(n0); System.out.println("captain now (" + (int) c.x + "," + (int) c.y + ")"); }
    int bad = 0; Random rnd = new Random(2);
    for (int pass = 0; pass < 4; pass++) { boolean right = pass % 2 == 0; in.run = pass >= 2; in.walkR = right; in.walkL = !right; double lastX = c.x; int still = 0;
      for (int f = 0; f < 60 * 70; f++) { in.jump = pass == 3 && f % 100 == 0; double px = c.x, py = c.y; bt.frame(1 / 60.0, in); if (pass == 3 && f > 0 && f < 70 && f % 3 == 0) System.out.println(String.format("   f=%d x=%.0f y=%.0f pm=%d onTop=%b covered=%b showInside=%b", f, c.x, c.y, c.pm, c.onTop, c.covered(), sq.showInside));
        if (c.y > sq.topY(c.x) + 8 && c.inHull(c.x, c.y - 22) && c.inHull(c.x - 7, c.y - 22) && c.inHull(c.x + 7, c.y - 22)) { bad++; if (bad <= 10) System.out.println(String.format("BEHIND PLANKING pass %d f=%d (%.0f,%.0f) top=%.0f pm=%d ea=%d", pass, f, c.x, c.y, sq.topY(c.x), c.pm, c.ea)); }
        if (Math.abs(c.x - px) < 0.01) still++; else still = 0; if (still == 120) { System.out.println(String.format("  stopped at x=%.0f y=%.0f top=%.0f (pass %d)", c.x, c.y, sq.topY(c.x), pass)); break; } }
      { double lim = c.y - 26; for (Block bl : sq.nav.d.blocks) { double[][] P = bl.pts; for (int i = 0; i < P.length; i++) { double[] p1 = P[i], p2 = P[(i + 1) % P.length]; if ((p1[0] - c.x) * (p2[0] - c.x) > 0 || p1[0] == p2[0]) continue; double yy = p1[1] + (p2[1] - p1[1]) * (c.x - p1[0]) / (p2[0] - p1[0]); if (yy < lim) System.out.println("   edge above: (" + (int) p1[0] + "," + (int) p1[1] + ")-(" + (int) p2[0] + "," + (int) p2[1] + ") at y=" + (int) yy); } } }
      System.out.println("pass " + pass + " pm=" + c.pm + " mode=" + c.mode + " helm=" + sq.helm + " covered=" + c.covered() + " onTop=" + c.onTop + " showInside=" + sq.showInside + " ends at x=" + (int) c.x + " y=" + (int) c.y); }
    { Random fz = new Random(11); int fb = 0; double sx = c.x, sy = c.y; for (int f = 0; f < 40000; f++) {
        if (f % 10 == 0) { in.walkL = in.walkR = in.jump = in.up = in.down = in.run = false; int k = fz.nextInt(9); if (k == 0) in.walkL = true; else if (k == 1) in.walkR = true; else if (k == 2) { in.walkL = true; in.jump = true; } else if (k == 3) { in.walkR = true; in.jump = true; } else if (k == 4) in.up = true; else if (k == 5) in.down = true; else if (k == 6) { in.walkR = fz.nextBoolean(); in.walkL = !in.walkR; in.run = true; } } else in.jump = false;
        if (f % 2500 == 1249 && a.length > 2) { c.x = sx; c.y = sy; c.vx = c.vy = 0; c.jumping = false; c.pm = 0; c.climbing = false; int n0 = sq.nav.nearest(sx, sy, 60); if (n0 >= 0) c.settle(n0); }
        bt.frame(1 / 60.0, in);
        if (c.y > sq.topY(c.x) + 8 && c.inHull(c.x, c.y - 22) && c.inHull(c.x - 7, c.y - 22) && c.inHull(c.x + 7, c.y - 22) && !(c.ea >= 0)) { fb++; if (fb <= 8) System.out.println(String.format("FUZZ deep in planking f=%d (%.0f,%.0f) pm=%d ea=%d jumping=%b climbing=%b", f, c.x, c.y, c.pm, c.ea, c.jumping, c.climbing)); } }
      System.out.println("fuzz frames deep in the planking: " + fb); }
    System.out.println("frames behind the planking: " + bad);
  }
}
