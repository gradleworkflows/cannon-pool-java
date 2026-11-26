import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** HoleShot out.png mastIndex sailIndex u v [r [hit]] : (hit = run the corner-hit logic, yard = break that sail's yard, loose / loose1 [tear] = corners torn loose) a hole (u, v in the sail's box) in a sail, the ship drawn close up */
public class HoleShot { static double c0(Body b, Mast k, int si) { return b.x; } static double c1(Body b, Mast k, int si) { return b.y; } public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  for (int i = 0; i < 60; i++) bt.frame(1 / 60.0, in); World S = World.S; Body b = S.player; Mast k = b.masts.get(Integer.parseInt(a[1])); int si = Integer.parseInt(a[2]);
  double u = Double.parseDouble(a[3]), v = Double.parseDouble(a[4]), rad = a.length > 5 ? Double.parseDouble(a[5]) : 9;
  k.holes.add(new double[] { u, v, rad, 0.37, si, 1, 0, 1, S.t, 0, 1 });
  if (System.getenv("WIND") != null) { S.wind.speed = Double.parseDouble(System.getenv("WIND")); if (System.getenv("WDIR") != null) S.wind.dir = Double.parseDouble(System.getenv("WDIR")); }
  if (a.length > 6 && a[6].equals("yard")) Combat.yardBreak(b, k, si, c0(b, k, si), c1(b, k, si));
  else if (a.length > 6 && a[6].startsWith("loose")) { int n = Sails.mastShape(k, b.facing, S.t, S.wind, false).sails.size(); int[] cc = new int[n]; cc[si] = a[6].equals("loose1") ? 2 : 3; k.ccut = cc; if (a.length > 7) { double[] tr = Sails.tearOf(k, n); tr[si] = Double.parseDouble(a[7]); } }
  else if (a.length > 6) { Sails.Shape s0 = Sails.mastShape(k, b.facing, S.t, S.wind, false); double[] b0 = Cut.bbOf(s0.sails.get(si)); double lx = b0[0] + u * (b0[2] - b0[0]), ly = b0[1] + v * (b0[3] - b0[1]); double[] w = b.worldOf(lx, ly); Combat.cornerHit(b, k, si, s0, lx, ly, rad, w[0], w[1], 300, 0); }
  for (int i = 0; i < 40; i++) bt.frame(1 / 60.0, in);
  Sails.Shape sh = Sails.mastShape(k, b.facing, S.t, S.wind, false); double[][] s = sh.sails.get(si); double[] bb = Cut.bbOf(s); double[] c = b.worldOf(bb[0] + u * (bb[2] - bb[0]), bb[1] + v * (bb[3] - bb[1]));
  ShipView sv = new ShipView(); ShipView.SAIL_HZ = 0; int W = 900, H = 700; double z = System.getenv("Z") != null ? Double.parseDouble(System.getenv("Z")) : 2.2; GfxCloth.setView(c[0], c[1], W / z, H / z, z); sv.updateStatic(b); sv.updateDynamic(b, S); sv.setModel(b);
  SoftRaster sr = new SoftRaster(W, H); sr.clear(70, 120, 160); sr.view(c[0], c[1], z); sr.draw(sv.stat, sv.model, 1, false); sr.draw(sv.dyn, null, 1, false); sr.save(a[0]);
  System.out.println("ybr " + java.util.Arrays.toString(k.ybr) + " alive " + k.alive + " rig " + k.rig + " tiers " + k.tiers); System.out.println("sail bbox " + Arrays.toString(bb) + " hole at " + Arrays.toString(c));
} }
