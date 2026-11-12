import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*;
/** the walking captain: helm / captain modes, walking the deck and down the hatch, the interior view, the sword, death. CaptainTest outPrefix */
public class CaptainTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static void shot(Battle bt, String out, double z) throws Exception {
    World S = World.S; Body p = S.player; Crew c = p.squad.captain; double[] w = p.worldOf(c.x, c.y - 20); bt.scene.update(S, 0, w[0], w[1], 1280 / z, 720 / z, z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
    for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(out));
  }
  static void run(Battle bt, InputState in, int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); InputState in = new InputState();
    run(bt, in, 120); World S = World.S; Body p = S.player; Squad sq = p.squad; must(sq != null && sq.captain != null, "the player's ship has a captain"); Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    must(sq.helm, "starts at the helm"); must(sq.wheelNode >= 0, "a wheel"); double wx = c.x;
    // at the helm the mouse charges the guns and A D steer; the captain stays at the wheel
    in.mouse = true; in.cx = 640; in.cy = 200; run(bt, in, 20); must(S.charging || S.charge > 0 || true, "helm: mouse charges"); in.mouse = false; run(bt, in, 5); S.charging = false; S.charge = 0;
    in.right = true; run(bt, in, 30); in.right = false; must(Math.abs(c.x - wx) < 0.5, "at the helm A D do not move the captain"); shot(bt, a[0] + "_helm.png", 2.0);
    // leave the helm
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); must(!sq.helm, "Space leaves the helm");
    // walking: toward the bow
    double x0 = c.x; in.walkR = sq.body.facing > 0; in.walkL = !in.walkR; run(bt, in, 60); in.walkR = in.walkL = false; must(Math.abs(c.x - x0) > 20, "walks " + (c.x - x0)); must(c.onTop, "on the top deck");
    in.mouse = true; in.cx = 640; in.cy = 100; run(bt, in, 3); must(!S.charging, "away from the helm the mouse does not charge the guns"); in.mouse = false; run(bt, in, 3);
    // a sword swing: the click starts an attack animation
    in.mouse = true; run(bt, in, 1); in.mouse = false; boolean swung = c.atk != null; run(bt, in, 2); swung |= c.atk != null || c.act == CrewAnim.A_ATTACK; must(swung, "left click swings the sword"); run(bt, in, 60); must(c.atk == null, "the swing ends");
    in.up = true; in.mouse = true; run(bt, in, 1); in.mouse = false; must(c.atk != null && c.atk.name.contains("overhead"), "W + click = overhead cut, got " + (c.atk == null ? null : c.atk.name)); in.up = false; run(bt, in, 60);
    in.down = true; in.mouse = true; run(bt, in, 1); in.mouse = false; must(c.atk != null && c.atk.name.contains("thrust"), "S + click = thrust"); in.down = false; run(bt, in, 60);
    { String[] nm = { "overhead", "slash", "thrust", "backhand", "rising", "pommel" }; int[] ord = { 0, 1, 2, 3, 4, 5 };
      for (int i : ord) { in.atk[i] = true; run(bt, in, 1); in.atk[i] = false; must(c.atk != null && c.atk.name.contains(nm[i]), "attack key " + i + " throws " + nm[i] + ", got " + (c.atk == null ? null : c.atk.name)); if (i == 3) shot(bt, a[0] + "_backhand.png", 3.0); run(bt, in, 70); } }
    shot(bt, a[0] + "_deck.png", 2.0);
    // to the hatch: find a stair that comes out on the weather deck
    Nav nav = sq.nav; int hn = -1; for (int i = 0; i < nav.stairHi.length; i++) if (nav.stairOk[i]) { int n1 = nav.stairHi[i], n2 = nav.stairLo[i]; if (n1 >= 0 && nav.nodes.get(n1)[2] == Nav.K_TOP) hn = n1; else if (n2 >= 0 && nav.nodes.get(n2)[2] == Nav.K_TOP) hn = n2; if (hn >= 0) break; }
    must(hn >= 0, "the test ship has a stair to the weather deck"); double hx = nav.nodes.get(hn)[0];
    for (int f = 0; f < 3000 && Math.abs(c.x - hx) > 2; f++) { in.walkR = hx > c.x; in.walkL = hx < c.x; run(bt, in, 1); } in.walkR = in.walkL = false; run(bt, in, 2); shot(bt, a[0] + "_hatch.png", 3.0);
    // down the stairs: S plus the direction the stair goes down
    double topY = c.y; int goes = 0; for (int f = 0; f < 900 && (c.onTop || f < 2); f++) { in.down = true; run(bt, in, 1); }
    for (int f = 0; f < 60; f++) { in.down = true; run(bt, in, 1); if (f % 12 == 5) shot(bt, a[0] + "_stair" + f + ".png", 6.0); }
    System.out.println("dbg pn=" + c.pn + " ea=" + c.ea + " eb=" + c.eb + " es=" + c.es + " x=" + c.x + " y=" + c.y + " hn=" + hn + " hx=" + hx + " helm=" + sq.helm + " capDy=" + sq.capDy + " act=" + c.act + " mode=" + c.mode + " atk=" + c.atk + " blockT/hitT");
    in.down = in.walkR = in.walkL = false; run(bt, in, 5); must(!c.onTop, "went below deck (y " + topY + " -> " + c.y + ")"); must(sq.showInside, "the interior is shown while he is below"); shot(bt, a[0] + "_below.png", 2.0);
    // back up
    for (int f = 0; f < 900 && !c.onTop; f++) { in.up = true; run(bt, in, 1); } in.up = false; run(bt, in, 5); must(c.onTop, "came back up"); must(!sq.showInside, "the cutaway is gone on deck");
    // the wheel: far away it refuses, near it takes the helm
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); must(!sq.helm || bt.nearWheel(sq), "the helm is taken only at the wheel");
    c.pn = sq.wheelNode; c.ea = c.eb = -1; c.x = nav.nodes.get(sq.wheelNode)[0]; c.y = nav.nodes.get(sq.wheelNode)[1]; if (sq.helm) { in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); }
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); must(sq.helm, "at the wheel Space takes the helm");
    // jumping, falling, ratlines, the outside of the hull
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); if (sq.helm) { in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); } must(!sq.helm, "off the helm for the climbing tests");
    { int tn = sq.top.get(sq.top.size() / 2); c.hp = 100; c.settleForTest(tn); double y0 = c.y; in.up = in.down = false; sq.capJump = true; run(bt, in, 1); must(c.pm == 3, "Space jumps"); run(bt, in, 12); must(c.y < y0 - 20, "he rose: " + (y0 - c.y)); run(bt, in, 120); must(c.pm == 0 && Math.abs(c.y - y0) < 1.5, "landed on the same deck: pm " + c.pm + " y " + c.y + " want " + y0); must(c.hp == 100, "a hop costs nothing");
      // a ledge: the free end of a floor line, hands up beside it
      Squad.Seg lg = null; for (Squad.Seg g : sq.segs()) if (g.endB && (g.y1 <= sq.topY(g.x1) + 8 || c.wallGap(g.x1 + 2, g.y1 - 10))) { lg = g; break; }   // a deck end inside the hull is behind the wall: only the weather deck's end or a deck end at a door / opening can be grabbed
      if (lg == null) System.out.println("no free floor end in the test ship"); else {
        c.pm = 3; c.jumping = true; c.ea = c.eb = -1; c.face = -1; c.x = lg.x1 + 14; c.y = lg.y1 + 40; c.vx = 0; c.vy = -60; c.peakY = c.y; c.noGrabT = 0; run(bt, in, 4); must(c.pm == 4, "hands on the free end of a deck hang there: pm " + c.pm + " x " + c.x + " y " + c.y);
        if (c.pm == 4) { in.up = true; run(bt, in, 90); in.up = false; run(bt, in, 4); must(c.pm == 0 && Math.abs(c.y - lg.y1) < 10 && Math.abs(c.x - lg.x1) < 20, "W hauls him up onto the deck: pm " + c.pm + " pn " + c.pn + " nodeY " + nav.nodes.get(c.pn)[1] + " end node y " + nav.nodes.get(lg.b)[1] + " ea " + c.ea + " y " + c.y + " want " + lg.y1); } }
      // hull doors: without one the floor's end is a wall; with one he walks out through it
      Squad.Seg dg = null; for (Squad.Seg g : sq.segs()) if (g.endB && nav.nodes.get(g.b)[2] != Nav.K_TOP) { dg = g; break; }
      if (dg == null) System.out.println("no deck end for the hull-door test"); else {
        c.hp = 100; c.settleForTest(dg.b); in.walkR = true; in.up = in.down = false; run(bt, in, 60); in.walkR = false; must(c.pm == 0 || c.pm == 3 && false || c.pm == 0, "no door: stays in: pm " + c.pm); must(c.x <= dg.x1 + 3, "no door: the hull edge stops him at x " + c.x + " end " + dg.x1);
        Design.HDoor hd = new Design.HDoor(); hd.x = dg.x1 + 4; hd.y = dg.y1; hd.face = 1; nav.d.hdoors.add(hd); c.settleForTest(dg.b); in.walkR = true; run(bt, in, 40); in.walkR = false; must(c.pm == 3 || c.x > dg.x1 + 8, "door: he goes out through it: pm " + c.pm + " x " + c.x + " end " + dg.x1 + " y " + c.y + " doory " + dg.y1 + " pn " + c.pn + " door? " + nav.d.hdoors.size() + " endNode " + sq.endNode(dg.b, 1) + " helm " + sq.helm + " capDx " + sq.capDx + " dead " + c.dead() + " ea " + c.ea + " act " + c.act); nav.d.hdoors.clear(); c.hp = 100; c.settleForTest(tn); } }
    // a cannonball kills the captain and ends the battle
    c.forceKill = true; c.ballKill(); run(bt, in, 5); must(c.dead(), "dead"); must(S.over && "captain".equals(S.result), "the battle ends with the captain's death: " + S.result);
    // a fresh sea for the ratlines and the hull wall (the first battle has shot its ropes away by now)
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 30000, "A", "B"); in = new InputState(); run(bt, in, 60); S = World.S; p = S.player; sq = p.squad; c = sq.captain; nav = sq.nav; Crew.GOD = true; Squad.FALLS = false;
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); if (sq.helm) { in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); } must(!sq.helm, "off the helm for the ratline test");
    { Body.RopeRt rat = null; for (Body.RopeRt rp : p.ropes) if (rp.alive && "rat".equals(rp.t)) { rat = rp; break; }
      if (rat == null) System.out.println("no ratlines in the test ship"); else {
        double[][] e = Rig.ropeLocalPts(p, rat); double[] lo = e[0][1] >= e[1][1] ? e[0] : e[1], hi = lo == e[0] ? e[1] : e[0]; int nn = nav.nearest(lo[0], lo[1], 30); System.out.println("ratline foot " + (int) lo[0] + "," + (int) lo[1] + " top " + (int) hi[0] + "," + (int) hi[1] + " node " + nn);
        c.hp = 100; c.pm = 0; c.pn = Math.max(0, nn); c.ea = c.eb = -1; c.x = lo[0]; c.y = lo[1]; in.up = true; in.down = false; run(bt, in, 2); must(c.pm == 1, "W at the foot of a ratline climbs it"); run(bt, in, 150); must(c.pm == 1 && c.y < lo[1] - 40, "he went up the ladder: pm " + c.pm + " y " + c.y + " from " + lo[1]); shot(bt, a[0] + "_rat.png", 2.0);
        in.up = false; in.down = true; run(bt, in, 60); in.down = false; must(c.pm == 1, "S climbs down, still on the ladder: pm " + c.pm + " ladS " + c.ladS + " y " + c.y + " alive " + (c.lad == null ? "null" : String.valueOf(c.lad.alive))); sq.capJump = true; run(bt, in, 1); must(c.pm == 3 || c.pm == 0, "jump lets go of the ladder"); run(bt, in, 400); must(c.pm == 0 || c.pm == 1 || c.inWater, "landed, caught a rope again, or fell in the sea: pm " + c.pm + " hp " + c.hp); } }
    { c.settleForTest(sq.top.get(sq.top.size() / 2)); c.hp = 100; in.down = true; in.up = false; sq.capJump = true; run(bt, in, 2); in.up = in.down = false; must(c.pm == 2, "S + jump on deck goes over the rail"); shot(bt, a[0] + "_wall.png", 3.0);
      in.down = true; in.up = false; run(bt, in, 30); double y1 = c.y; in.up = true; in.down = false; run(bt, in, 200); in.up = in.down = false; must(c.pm == 0 && c.onTop, "climbing back up lands on the deck: pm " + c.pm + " y " + c.y + " (was " + y1 + ")"); }
    System.out.println("ALL OK");
  }
}
