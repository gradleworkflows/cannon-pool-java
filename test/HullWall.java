import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*;
/** the hull rim is a wall: a sailor in the air cannot pass it except at a door. HullWall */
public class HullWall {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static void run(Battle bt, InputState in, int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); InputState in = new InputState();
    run(bt, in, 120); World S = World.S; Body p = S.player; Squad sq = p.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false; Design d = sq.nav.d;
    java.lang.reflect.Method as = Crew.class.getDeclaredMethod("airStep", double.class, double.class, double.class, boolean.class); as.setAccessible(true);
    java.lang.reflect.Field fvx = Crew.class.getDeclaredField("vx"), fvy = Crew.class.getDeclaredField("vy"); fvx.setAccessible(true); fvy.setAccessible(true);
    // a height well below the weather deck, then the first x (from the left) that is inside the hull
    double y0 = 0; double top = sq.topY(0); double fl = Nav.floorY(d, 0); y0 = (top + fl) / 2 + 10; double edge = Double.NaN; for (double x = -900; x < 900; x += 1) if (c.inHull(x, y0 - 22)) { edge = x; break; }
    must(!Double.isNaN(edge), "found the hull side at " + y0);
    d.hdoors.clear(); c.x = edge - 40; c.y = y0; fvx.setDouble(c, 0); fvy.setDouble(c, 0); boolean got = false;
    for (int f = 0; f < 22; f++) { as.invoke(c, 1 / 60.0, 1.0, 0.0, false); fvy.setDouble(c, 0); c.y = y0; if (c.inHull(c.x, c.y - 22)) got = true; }
    must(!got, "the hull side is a wall (x " + c.x + " edge " + edge + ")");
    // no ledge to grab at the end of a deck that lies inside the hull
    java.lang.reflect.Method tl = Crew.class.getDeclaredMethod("tryLedge"); tl.setAccessible(true); java.lang.reflect.Field fpm = Crew.class.getDeclaredField("pm"); fpm.setAccessible(true); int tested = 0, grabbed = 0;
    for (Squad.Seg g : sq.segs()) for (int e = 0; e < 2; e++) {
      boolean left = e == 0; if (left ? !g.endA : !g.endB) continue; double px = left ? g.x0 : g.x1, py = left ? g.y0 : g.y1; int side = left ? 1 : -1; if (py <= sq.topY(px) + 8) continue;
      c.face = side; c.x = px - side * 10; c.y = py + Crew.HAND_UP; fpm.setInt(c, 0); boolean ok = (Boolean) tl.invoke(c); tested++; if (ok) { grabbed++; System.out.println("grabbed at " + px + "," + py + " wallGap " + c.wallGap(px - side * 2, py - 10)); } }
    System.out.println("deck ends below the weather deck: " + tested + ", grabbed " + grabbed);
    // a breach (planking shot away) is a way through the rim
    { double y1 = sq.topY(edge) + 14, e1 = Double.NaN; for (double x = -900; x < 900; x += 1) if (c.inHull(x, y1 - 22)) { e1 = x; break; }
      must(!Double.isNaN(e1), "found the rim at the deck line");
      must(!c.wallGap(e1, y1 - 22), "an intact rim is no gap");
      p.voids.add(new double[][] { { e1 - 30, y1 - 60 }, { e1 + 30, y1 - 60 }, { e1 + 30, y1 + 10 }, { e1 - 30, y1 + 10 } });
      must(c.wallGap(e1, y1 - 22), "a carved hole is a wallGap");
      must(!c.wallGap(e1 + 200, y1 - 22), "far from the hole there is still no gap"); p.voids.clear(); }
    // splinters: a fast heavy one hurts, a slow or tiny one does not
    { Crew.GOD = false; c.hp = 100; double[] w = p.worldOf(c.x, c.y - c.hitBox()[2]);
      World.Splinter q = new World.Splinter(); q.poly = new double[][] { { -6, -4 }, { 6, -4 }, { 6, 4 }, { -6, 4 } }; q.x = w[0]; q.y = w[1]; q.vx = 20; q.vy = 0; q.life = 5; S.spl.add(q); Break.updateSplinters(0.05); Break.updateSplinters(0.05);
      must(c.hp == 100, "a slow splinter does not hurt (hp " + c.hp + ")");
      q.t = 0; q.hit = false; q.vx = 500; q.x = w[0] - 25; q.y = w[1]; Break.updateSplinters(0.05);
      must(c.hp < 100, "a fast splinter hurts (hp " + c.hp + ")"); System.out.println("fast splinter took " + (100 - c.hp) + " hp"); Crew.GOD = true; }
    { StringBuilder sb = new StringBuilder("splinter harm by timber:"); double lo = 9, hi = 0; for (int i = 0; i < Timbers.TIMBER_COUNT; i++) { Timbers.Timber t = Timbers.timberOf(i); java.util.HashMap<String, Double> f = t.fx; double k = Break.woodHarm(t, Timbers.fx(f, "spear") != 0, Timbers.fx(f, "strings") != 0, Timbers.fx(f, "shatter") != 0, Timbers.fx(f, "compress") != 0); lo = Math.min(lo, k); hi = Math.max(hi, k); sb.append(' ').append(t.name).append('=').append(String.format("%.2f", k)); }
      System.out.println(sb); must(hi > lo * 1.5, "timbers differ in splinter harm"); }
    System.out.println("ALL OK");
  }
}
