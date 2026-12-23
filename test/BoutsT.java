import cp.*; import cp.app.*; import cp.draw.*;
/** BoutsT n: many bouts one after another (E pressed), the player walking in and fighting, random hard hits; reports any fighter or camera that leaves the ring or goes NaN */
public class BoutsT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; java.util.Random r = new java.util.Random(5);
    int bad = 0, n = Integer.parseInt(a[0]);
    for (int b = 0; b < n; b++) {
      in.use = true; d.frame(1 / 60.0, in, false); in.use = false;
      for (int f = 0; f < 60 * 12; f++) {
        in.walkR = f > 10 && f < 100 || r.nextInt(40) == 0; in.walkL = r.nextInt(50) == 0; in.jump = r.nextInt(90) == 0; in.down = r.nextInt(70) == 0; in.up = r.nextInt(90) == 0; in.run = r.nextInt(30) == 0; in.mouse = r.nextInt(25) == 0; in.rmouse = r.nextInt(30) == 0; in.fight = f == 20; in.cx = 760 + 120 * Math.sin(f / 15.0); in.cy = 330 + 40 * Math.cos(f / 11.0);
        d.frame(1 / 60.0, in, false); in.fight = false;
        if (f % 37 == 0 && r.nextInt(2) == 0) { Crew v = r.nextBoolean() ? d.me : d.foe; Crew o = v == d.me ? d.foe : d.me; if (!v.dead()) v.hurt(10 + r.nextInt(30), o); }
        Crew[] cs = { d.me, d.foe }; boolean sick = false; String why = "";
        for (Crew c : cs) { if (!(Math.abs(c.x) < 700) || !(Math.abs(c.y - d.P.duelFloor) < 120) || Double.isNaN(c.x + c.y)) { sick = true; why += " x=" + c.x + " y=" + c.y + " rd=" + (c.rd != null) + " hp=" + c.hp; } }
        if (sick) { System.out.println("bout " + b + " frame " + f + " BAD" + why); bad++; break; }
      }
    }
    System.out.println("done bad " + bad + " of " + n);
  }
}
