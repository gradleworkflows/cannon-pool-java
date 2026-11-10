import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.util.*;
public class BigGun {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    String[] metals = { "iron", "steel" };
    Forge.Gun t = Forge.template(0); Forge.Stats s0 = Forge.stats(t);
    System.out.printf("culverin tmpl: mass %.3f cal %.2f dmg %.2f spd %.2f rel %.2f hp %.0f burst %.3f ratio %.2f ball %.2f bore %.2f%n", s0.mass, s0.cal, s0.dmg, s0.spd, s0.reload, s0.hp, s0.burst, s0.ratio, t.ball, t.bore);
    for (double k : new double[] { 1, 1.5, 2, 2.75, 4 }) for (String mt : metals) for (String pw : new String[] { "black", "guncotton" }) {
      Forge.Gun g = Forge.template(0); g.metal = mt; g.powder = pw;
      for (double[] p : g.prof) { p[0] *= k; p[1] *= k; } g.bore *= k; g.breech *= k; g.trun *= k; g.ball = -1; g.cx0 = -1; g.cx1 = -1; g.bp.clear(); g.fix();
      Forge.Stats s = Forge.stats(g); 
      Forge.add(g); Forge.rebuild(g); Data.Cannon cc = Data.CANNONS[g.slot]; System.out.printf("recoil %.0f weight %.0f | ", Interior.gunRecoil(cc), Interior.gunWeight(cc)); System.out.printf("k=%.2f hp=%.0f %-5s %-9s len %.0f wid %.0f mass %.3f cal %.2f dmg %.2f spd %.2f rel %.2f burst %.3f ratio %.2f ok=%s %s%n", k, s.hp, mt, pw, s.len, s.wid, s.mass, s.cal, s.dmg, s.spd, s.reload, s.burst, s.ratio, s.ok, s.problem);
    }
    Data.Cannon b = Data.CANNONS[7]; System.out.printf("BASILISK: mass %.3f dmg %.2f spd %.2f rel %.2f cal %.2f len %.0f wid %.0f hp %.0f%n", b.mass, b.dmg, b.spd, b.reload, b.cal, b.len, b.wid, b.hp);
    Data.Cannon c = Data.CANNONS[1]; System.out.printf("CULVERIN: mass %.3f dmg %.2f spd %.2f rel %.2f cal %.2f len %.0f wid %.0f hp %.0f%n", c.mass, c.dmg, c.spd, c.reload, c.cal, c.len, c.wid, c.hp);
  }
}
