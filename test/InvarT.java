import cp.*; import cp.app.*; import cp.draw.*;
/** InvarT n [seed]: random bouts with random knock-downs, hits and deaths; checks invariants every frame (lying man's position = ragdoll, no live blade when down or dead, no NaN, nobody frozen far from the fight) and counts the breaks by kind */
public class InvarT {
  static Object g(Object o, String n) throws Exception { Class<?> c = o.getClass(); while (c != null) { try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { c = c.getSuperclass(); } } throw new NoSuchFieldException(n); }
  static double num(Object o, String n) throws Exception { return ((Number) g(o, n)).doubleValue(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; int n = Integer.parseInt(a[0]); java.util.Random r = new java.util.Random(a.length > 1 ? Long.parseLong(a[1]) : 11);
    double maxSp = 0, maxFly = 0; java.util.TreeMap<String, Integer> cnt = new java.util.TreeMap<>(); java.util.HashMap<String, String> ex = new java.util.HashMap<>();
    for (int b = 0; b < n; b++) {
      in.use = true; d.frame(1 / 60.0, in, false); in.use = false; double fx0 = d.foe.x; int still = 0;
      for (int f = 0; f < 60 * 14; f++) {
        in.walkR = f > 10 && f < 100 || r.nextInt(40) == 0; in.walkL = r.nextInt(50) == 0; in.jump = r.nextInt(120) == 0; in.down = r.nextInt(70) == 0; in.up = r.nextInt(90) == 0; in.run = r.nextInt(30) == 0; in.mouse = r.nextInt(25) == 0; in.rmouse = r.nextInt(40) == 0; in.fight = f == 5; in.cx = 200 + r.nextInt(1000); in.cy = 100 + r.nextInt(500);
        if (f % 90 == 45 && r.nextInt(3) == 0) { Crew v = r.nextBoolean() ? d.me : d.foe; if (!v.dead() && v.rd == null) v.ragdollOn(r.nextBoolean() ? 200 : -200, -150 - r.nextInt(150), true); }
        if (f % 41 == 0 && r.nextInt(3) == 0) { Crew v = r.nextBoolean() ? d.me : d.foe; Crew o = v == d.me ? d.foe : d.me; if (!v.dead()) v.hurt(8 + r.nextInt(30), o); }
        try { d.frame(1 / 60.0, in, false); } catch (Throwable t) { String k = "EXCEPTION " + t; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f + " " + t.getStackTrace()[0]); break; } in.fight = false;
        for (Crew c : new Crew[] { d.me, d.foe }) { String w = c == d.me ? "me" : "foe";
          if (c.rd != null && !c.dead() && Math.abs(c.x - c.rd.px()) > 15) { String k = w + " lying: x differs from ragdoll"; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f + " x " + c.x + " rd " + c.rd.px()); }
          if (c.rd != null) { maxSp = Math.max(maxSp, c.rd.speed()); }
          { double[] bs = c.bladeSeg(); if (bs != null) { double pen = Math.max(bs[1], bs[3]) - (c.y - 1); if (pen > 6) { String k = w + " blade through the floor"; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f + " pen " + pen + " jumping " + c.jumping + " ground " + (c.y)); } } }
          if ((c.rd != null || c.dead()) && c.bladeSeg() != null) { String k = w + " down/dead but blade live"; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f + " rd " + (c.rd != null) + " dead " + c.dead()); }
          if (Double.isNaN(c.x + c.y + c.hp + num(c, "bal") + num(c, "fStam") + num(c, "swTipVx") + num(c, "swTipVy"))) { String k = w + " NaN state"; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f); }
          if (c.dead() && c.rd == null && Math.abs(c.y - d.P.duelFloor) > 150) { String k = w + " dead far from floor"; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f + " y " + c.y); }
        }
        if (d.foe.mode == Crew.M_FIGHT && !d.me.dead() && !d.foe.dead() && d.foe.rd == null && Math.abs(d.foe.x - d.me.x) > 130) { if (Math.abs(d.foe.x - fx0) < 0.3) still++; else still = 0; } else still = 0; fx0 = d.foe.x;
        if (still == 60 * 3) { String k = "foe frozen 3 s far from the target"; cnt.merge(k, 1, Integer::sum); ex.putIfAbsent(k, "bout " + b + " f " + f + " foe " + d.foe.x + " me " + d.me.x + " meRd " + (d.me.rd != null)); }
        if (d.me.dead() && d.foe.dead()) break;
      }
    }
    for (var e : cnt.entrySet()) System.out.println(e.getValue() + " x " + e.getKey() + "   first: " + ex.get(e.getKey())); System.out.println("max ragdoll speed " + (int) maxSp); System.out.println("done " + n + " bouts, kinds of break " + cnt.size());
  }
}
