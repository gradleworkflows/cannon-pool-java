import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GunLoose : a gun is held by its rope and tackles; heavy ones with the yard's rope slip in a heel, thick ropes hold, a fired gun with no breeching rope kicks back, loose guns slide and go over the side */
public class GunLoose {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); int base = dA.mounts.size();
    int[] types = { 29, 1, 29, 1, 11, 11 }; double[] xs = { -60, -30, 0, 30, 60, 90 }; double[] rope = { 0, 0, 20, 0, 0, 0 }; boolean[] fr = { false, false, false, false, false, true };
    for (int k = 0; k < types.length; k++) { Design.Mount m = new Design.Mount(); m.type = types[k]; m.x = xs[k]; m.y = Nav.floorY(dA, xs[k]); m.rope = rope[k]; m.free = fr[k]; dA.mounts.add(m); }
    R.newGame(); Roster.R = R; Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 90000); World S = World.S; Body p = S.player; Game.Input gi = new Game.Input(); Game.update(1 / 60.0, gi);
    Design z = p.idz; Loose lo = new Loose(z); System.out.println("   mounts " + z.mounts.size() + " (+" + (z.mounts.size() - base) + " test guns), cannons " + p.cannons.size());
    for (int k = 0; k < types.length; k++) { Design.Mount m = z.mounts.get(base + k); Data.Cannon t = Data.CANNONS[m.type]; System.out.printf("   gun %d %s kg %.0f rope %.0f cm tackles hold sin %.2f%n", k, t.name, Interior.gunWeight(t), Loose.ropeD(m, t), Loose.holdsSin(m, t)); }
    ck("calm sea: nothing moves (but the unmounted gun)", step(lo, p, 0.0, 120) == 1);
    for (int k = 0; k < types.length; k++) ck("gun " + k + " lashed at rest (unless free)", lo.gLoose[base + k] == (k == 5) || k == 5);
    for (int q = 0; q < 6; q++) { step(lo, p, 0.7, 60); System.out.printf("   t%d gun0 loose %b mode %d gx %.1f vx %.1f tkoff %b brk %b%n", q, lo.gLoose[base], lo.gm[base], lo.gx[base], lo.gvx[base], lo.gTkOff[base], lo.gBrkOff[base]); } System.out.println("   after heel 0.7: " + java.util.stream.IntStream.range(0, types.length).filter(k -> lo.gLoose[base + k]).boxed().toList());
    System.out.println("   heel 0.7 rad: loose " + java.util.stream.IntStream.range(0, types.length).filter(k -> lo.gLoose[base + k]).boxed().toList());
    ck("Tsar Cannon with the yard rope (max 10 cm) slips in a heavy heel", lo.gLoose[base] && lo.gTkOff[base]);
    ck("the same gun with a 20 cm rope holds", !lo.gLoose[base + 2]);
    ck("a light culverin holds", !lo.gLoose[base + 1] && !lo.gLoose[base + 3]);
    System.out.printf("   gun0 gx %.1f gy %.1f vx %.1f mode %d brkOff %b%n", lo.gx[base], lo.gy[base], lo.gvx[base], lo.gm[base], lo.gBrkOff[base]); ck("a loose gun moves across the deck", Math.abs(lo.gx[base]) > 5 || lo.gm[base] == Loose.GONE);
    ck("a loose gun cannot fire", p.cannons.get(base).loose || !p.cannons.get(base).alive);
    ck("the player is told", !lo.news.isEmpty());
    // recoil with a thin rope
    Design.Mount mt = z.mounts.get(base + 3); mt.rope = 3; Loose l2 = new Loose(z); for (int s = 0; s < 40; s++) l2.fired(base + 3, -45, 1); System.out.println("   culverin 3 cm rope fired 40 times: broke " + l2.gBrkOff[base + 3]);
    Design.Mount m4 = z.mounts.get(base + 4); Loose l3 = new Loose(z); l3.fired(base + 4, -45, 1); System.out.println("   Rodman fired: loose " + l3.gLoose[base + 4] + " breech wear " + l3.gBrk[base + 4]);
    mt.rope = 0; Loose l4 = new Loose(z); l4.fired(base + 3, -45, 1); ck("a culverin with its own rope holds its recoil", !l4.gLoose[base + 3]);
    ck("a gun with no mounting at all kicks back when fired", kick(z, base + 5));
    // a leaning floor: the hull's bottom slopes, the ship is level
    for (double slope : new double[] { 0.25, 1.0 }) {
      String js = "{\"blocks\":[{\"pts\":[[0,-100],[300,-100],[300,%S],[0,100]],\"mat\":\"oak\"}],\"decks\":[],\"beams\":[],\"walls\":[],\"stairs\":[],\"beds\":[],\"mounts\":[]}".replace("%S", String.valueOf(100 + 300 * slope));
      Design sd = Design.parse(js); int[] ty = { 1, 29 }; for (int k = 0; k < 2; k++) { Design.Mount m = new Design.Mount(); m.type = ty[k]; m.x = 100 + k * 100; m.y = Nav.floorY(sd, m.x); sd.mounts.add(m); }
      Body fb = new Body(); for (Design.Mount m : sd.mounts) { Body.Gun g = new Body.Gun(); g.type = m.type; g.mx = m.x; g.my = m.y; fb.cannons.add(g); }
      Loose ls = new Loose(sd); for (int i = 0; i < 120; i++) ls.stepGuns(fb, 1 / 60.0, 0, 0, (x, y) -> true, 0);
      System.out.println("   floor slope " + slope + ": culverin loose " + ls.gLoose[0] + ", Tsar loose " + ls.gLoose[1]);
      { Body.Gun gg = fb.cannons.get(0); gg.aim = -45; ls.stepGuns(fb, 1 / 60.0, 0, 0, (x, y) -> true, 0); double rel = gg.aim - gg.base; while (rel > 180) rel -= 360; while (rel <= -180) rel += 360; double e = Math.cos(Math.toRadians(rel)) >= 0 ? -rel : 180 + rel; if (e > 180) e -= 360; Data.Cannon tt = Data.CANNONS[gg.type];
        ck("slope " + slope + ": the barrel's stops follow the floor under the gun (base " + Math.round(gg.base) + " deg, elevation on it " + Math.round(e) + ")", e >= tt.eMin() - 1e-6 && e <= tt.eMax() + 1e-6 && (slope < 1 || Math.abs(gg.base) > 30)); }
      ck("slope " + slope + ": the small gun is fine", !ls.gLoose[0]);
      if (slope >= 1) ck("a very steep floor frees the heavy gun", ls.gLoose[1]); else ck("a gentle slope is fine for the heavy gun too", !ls.gLoose[1]);
    }
    // the stops are relative to the ship, not to the world
    { Data.Cannon pp = Data.CANNONS[28]; boolean good = true; for (double h = -40; h <= 40; h += 10) for (double aim = -180; aim < 180; aim += 7) { double w = Data.clampAimRel(aim, pp, h), rel = w - h; while (rel > 180) rel -= 360; while (rel <= -180) rel += 360; double e = Math.cos(Math.toRadians(rel)) >= 0 ? -rel : 180 + rel; if (e > 180) e -= 360; if (e < pp.eMin() - 1e-6 || e > pp.eMax() + 1e-6) { if (good) System.out.println("   first bad: heel " + h + " aim " + aim + " -> world " + w + " rel " + rel + " e " + e); good = false; } }
      ck("the Pocket Pistol never leaves its stops (-2..12 deg) relative to the ship, whatever the heel", good);
      Body.Gun g0 = p.cannons.get(base + 1); Design.Mount mp = z.mounts.get(base + 1); Loose lq = new Loose(z); g0.aim = -45; double heelq = 0.5; lq.stepGuns(p, 1 / 60.0, heelq, 0, (x, y) -> true, 0);
      double relq = g0.aim - g0.base; ck("a gun on a ship heeled 29 deg is kept inside its own stops (culverin aim " + Math.round(g0.aim) + " world)", Data.clampAim(relq, Data.CANNONS[mp.type]) - relq < 1e-6 && relq >= -90 - 1e-6); }
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail);
  }
  static boolean kick(Design z, int i) { Loose l = new Loose(z); l.fired(i, -45, 1); return l.gLoose[i] && l.gvx[i] != 0; }
  static int step(Loose lo, Body p, double heel, int n) { int c = 0; for (int i = 0; i < n; i++) { lo.step(1 / 60.0, heel * Math.min(1, i / 60.0), 0, (x, y) -> true); lo.stepGuns(p, 1 / 60.0, heel * Math.min(1, i / 60.0), 0, (x, y) -> true, 0); } for (int k = 0; k < lo.ng; k++) if (lo.gLoose[k]) c++; return c; }
}
