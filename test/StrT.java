import cp.*; import cp.app.*; import cp.draw.*;
/** StrT: strength curve, tiers, save/load round trip, and a bout with a trained captain vs an untrained one (hits, damage) */
public class StrT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    for (double b : new double[] { 0, 50, 150, 300, 600, 1000, 2000, 5000 }) System.out.printf("brawn %5.0f might %.2f mul %.2f tier %d%n", b, Roster.might(b), Roster.strMul(b), Roster.tierOf(b));
    Roster.R.captainBrawn = 123; Roster.R.sailors.get(0).brawn = 77; String js = Roster.R.toJson(); Roster.R.captainBrawn = 0; Roster.R.sailors.get(0).brawn = 0; Roster.R.fromJson(js);
    System.out.println("roundtrip captain " + Roster.R.captainBrawn + " sailor0 " + Roster.R.sailors.get(0).brawn);
    for (double brawn : new double[] { 0, 600, 5000 }) {
      double dmgSum = 0; int hits = 0; double kmax = 0; java.util.Random r = new java.util.Random(3);
      for (int b = 0; b < 6; b++) { Roster.R.captainBrawn = brawn; DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; in.use = true; d.frame(1 / 60.0, in, false); in.use = false; d.foe.hp = d.foe.maxHp = 100000; double h0 = d.foe.hp;
        for (int f = 0; f < 60 * 12; f++) { in.walkR = f > 10 && f < 100 || r.nextInt(40) == 0; in.mouse = r.nextInt(25) == 0; in.fight = f == 5; in.cx = 200 + r.nextInt(1000); in.cy = 100 + r.nextInt(500); d.frame(1 / 60.0, in, false); in.fight = false; if (d.foe.rd != null) kmax = Math.max(kmax, d.foe.rd.speed()); }
        dmgSum += h0 - d.foe.hp; }
      System.out.printf("captain brawn %5.0f str %.2f : foe damage taken %.0f over 6 bouts, max foe ragdoll speed %.0f%n", brawn, Roster.strMul(brawn), dmgSum, kmax);
    }
  }
}
