import cp.*; import cp.app.*; import cp.draw.*;
/** DeadT: the player is killed by a blow in the middle of the ring; prints where the body goes */
public class DeadT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300;
    for (int f = 0; f < 60 * 8; f++) {
      in.walkR = f > 20 && f < 120; in.fight = f == 30; d.frame(1 / 60.0, in, false); in.fight = false;
      if (a.length > 2 && f == 200) d.me.hurt(40, d.foe);
      if (f == 200 + (a.length > 2 ? Integer.parseInt(a[2]) : 0)) { System.out.println("before: me.x " + d.me.x + " foe.x " + d.foe.x + " floor " + d.P.duelFloor); d.me.hurt(pick(a), d.foe); if (a.length > 1 && a[1].equals("both")) d.foe.hurt(pick(a), d.me); }
      if (f >= 262 && f <= 272 && d.me.rd != null) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < 11; i++) sb.append(String.format("%.0f,%.0f ", d.me.rd.x[i], d.me.rd.y[i])); System.out.println("F" + f + " v " + (int) d.me.rd.speed() + " " + sb); }
      if (f >= 200 && f % 15 == 0) System.out.println(f + " me.x " + (int) d.me.x + " y " + (int) d.me.y + " rd " + (d.me.rd != null) + (d.me.rd != null ? " v " + (int) d.me.rd.speed() : "") + " hp " + (int) d.me.hp + " | foe.x " + (int) d.foe.x + " y " + (int) d.foe.y + (d.foe.rd != null ? " v " + (int) d.foe.rd.speed() : ""));
    }
    for (Crew c : new Crew[] { d.me, d.foe }) { if (c.rd == null) continue; System.out.println((c == d.me ? "me" : "foe") + " joint angles: head " + ang(c.rd, 0, 1, 2) + " hipA " + ang(c.rd, 1, 2, 7) + " hipB " + ang(c.rd, 1, 2, 9) + " kneeA " + ang(c.rd, 2, 7, 8) + " kneeB " + ang(c.rd, 2, 9, 10) + " elbA " + ang(c.rd, 1, 3, 4) + " elbB " + ang(c.rd, 1, 5, 6) + " shA " + ang(c.rd, 2, 1, 3) + " shB " + ang(c.rd, 2, 1, 5)); }
  }
  static int ang(Ragdoll r, int a, int b, int c) { double ux = r.x[a] - r.x[b], uy = r.y[a] - r.y[b], vx = r.x[c] - r.x[b], vy = r.y[c] - r.y[b]; return (int) Math.round(Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (ux * vx + uy * vy) / (Math.hypot(ux, uy) * Math.hypot(vx, vy))))))); }
  static double pick(String[] a) { return a.length > 0 ? Double.parseDouble(a[0]) : 500; }
}
