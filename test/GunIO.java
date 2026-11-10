import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.util.*;
public class GunIO { static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    Forge.Gun g = Forge.template(3); g.name = "Fat mortar"; g.metal = "steel"; g.powder = "smokeless"; for (double[] p : g.prof) { p[0] *= 6; p[1] *= 6; } g.bore *= 6; g.breech *= 6; g.trun *= 6; g.ball = -1; g.cx0 = -1; g.cx1 = -1; g.bp.clear(); g.fix(); Forge.add(g); Forge.rebuild(g);
    Forge.Stats s0 = Forge.stats(g); String txt = Forge.exportText(Arrays.asList(g)); System.out.println("file: " + txt.length() + " bytes");
    check("the export is a gun file", txt.contains("cannonPoolGun") && !txt.contains("\"slot\""));
    check("importing the same design again adds nothing (it is already there)", Forge.importText(txt) == 0 && Forge.GUNS.size() == 1);
    Forge.clear(); int n = Forge.importText(txt); check("after clearing, it comes back: " + n, n == 1 && Forge.GUNS.size() == 1);
    Forge.Gun h = Forge.GUNS.get(0); Forge.Stats s1 = Forge.stats(h);
    check(String.format("same numbers: reload %.2f/%.2f recoil-rec %.2f/%.2f mass %.3f/%.3f", s0.reload, s1.reload, s0.rec, s1.rec, s0.mass, s1.mass), Math.abs(s0.reload - s1.reload) < 1e-9 && Math.abs(s0.rec - s1.rec) < 1e-9 && Math.abs(s0.mass - s1.mass) < 1e-9 && h.name.equals("Fat mortar") && h.slot >= Forge.FIRST_SLOT);
    check("not a gun file: nothing", Forge.importText("{\"ships\":[]}") == 0);
    System.out.printf("reload factor %.1f (%.0f s with round shot), bore %.0f%n", s1.reload, s1.reload, h.bore);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); } }
