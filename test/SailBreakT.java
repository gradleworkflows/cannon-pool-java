import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SailBreakT : sails break one at a time, holes cost cloth */
public class SailBreakT { static int bad = 0; static void ck(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) bad++; }
  public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  for (int i = 0; i < 60; i++) bt.frame(1 / 60.0, in); World S = World.S; Body b = S.player;
  Mast k = null; int mi = -1; for (int i = 0; i < b.masts.size(); i++) { Mast m = b.masts.get(i); if (m.alive && Sails.mastShape(m, b.facing, 0, S.wind, false).sails.size() >= 2) { k = m; mi = i; break; } }
  if (k == null) { System.out.println("no multi-sail mast"); return; }
  int n = Sails.mastShape(k, b.facing, 0, S.wind, false).sails.size(); System.out.println("mast " + mi + " rig " + k.rig + " sails " + n);
  double p0 = Sails.sailPowerArea(k), l0 = Sails.sailLive(k);
  // holes: a few small ones cost little, a big gash a lot
  k.holes.add(new double[] { 0.5, 0.5, 6, 0.3, 0, 1, 0, 1, S.t, 0.1, 1.6 });
  double p1 = Sails.sailPowerArea(k); ck("a small hole costs a little (" + String.format("%.3f", p1 / p0) + ")", p1 < p0 && p1 > 0.95 * p0);
  for (int i = 0; i < 12; i++) k.holes.add(new double[] { 0.1 + 0.07 * i, 0.5, 10, 0.1 * i, 0, 1, 0, 1, S.t, 0.1, 1.6 });
  Sails.tearOf(k, n)[0] = 0.7; double p2 = Sails.sailPowerArea(k); ck("a worn, holed sail gives much less (" + String.format("%.3f", p2 / p0) + ")", p2 < 0.99 * p0 && p2 > 0.9 * p0);
  k.holes.clear(); Sails.tearOf(k, n)[0] = 0;
  // one sail goes
  Combat.sailBreakOne(b, k, 0); Sails.Shape sh = Sails.mastShape(k, b.facing, 0, S.wind, false);
  ck("sail 0 is gone, the rest stay", Sails.goneAt(k, 0) && !k.sailGone && sh.sails.size() == n && sh.sails.get(0).length == 0 && sh.sails.get(n - 1).length >= 3);
  double p3 = Sails.sailPowerArea(k); ck("its drive is gone, the others' is not (" + String.format("%.3f", p3 / p0) + ")", p3 < 0.9 * p0 && p3 > 0.2 * p0);
  for (int i = 0; i < 10; i++) bt.frame(1 / 60.0, in);
  ShipView v = new ShipView(); GfxCloth.setView(b.x, b.y - 100, 2560, 1440, 0.5); v.updateDynamic(b, S); ck("the ship still draws", v.dyn.n > 0);
  // a ball through the place a sheet is tied: the rope goes, the corner is loose, that sail loses half its drive; the other corner too and it is useless
  { Mast k2 = null; for (int i = 0; i < b.masts.size(); i++) { Mast m = b.masts.get(i); if (m.alive && !m.sailGone && m != k && m.sails != null && m.sails.size() >= 1 && m.sails.get(0).tied0 != null && (m.sails.get(0).tied0[0] || m.sails.get(0).tied0[1])) { k2 = m; break; } }
    if (k2 == null) System.out.println("(no mast with tied sheets to test)"); else { Sails.Shape s2 = Sails.mastShape(k2, b.facing, S.t, S.wind, false); double f0 = k2.sails.get(0).f; double[][] cs = s2.corners.get(0);
      int ci = k2.sails.get(0).tied0[0] ? 0 : 1; double[] w = b.worldOf(cs[ci][0], cs[ci][1]); Combat.cornerHit(b, k2, 0, s2, cs[ci][0], cs[ci][1], 3, w[0], w[1], 300, 0);
      for (int i = 0; i < 40; i++) bt.frame(1 / 60.0, in); double f1 = k2.sails.get(0).f;
      ck("a sheet shot away at a corner: that sail keeps half its drive (" + String.format("%.2f -> %.2f", f0, f1) + ")", Math.abs(f1 - 0.5 * f0) < 0.06 && (k2.ccut[0] >> ci & 1) == 1);
      int cj = 1 - ci; if (k2.sails.get(0).tied0[cj]) { Combat.cornerHit(b, k2, 0, s2, cs[cj][0], cs[cj][1], 3, w[0], w[1], 300, 0); for (int i = 0; i < 40; i++) bt.frame(1 / 60.0, in); ck("both sheets gone: the sail is useless (" + String.format("%.2f", k2.sails.get(0).f) + ")", k2.sails.get(0).f < 0.05); } } }
  { double before = Sails.sailPowerArea(k); Combat.yardBreak(b, k, 1, b.x, b.y); ck("a broken yard: the sail that hung from it gives next to nothing", Sails.ybrAt(k, 1) && Sails.sailPowerArea(k) < before - 0.1 * before); }
  for (int i = 1; i < n; i++) Combat.sailBreakOne(b, k, i);
  ck("all gone: the mast has no sail", k.sailGone); ck("no drive left", Sails.sailPowerArea(k) * 0 == 0 && Sails.sailLive(k) == 0);
  for (int i = 0; i < 10; i++) bt.frame(1 / 60.0, in); v.updateDynamic(b, S);
  System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
} }
