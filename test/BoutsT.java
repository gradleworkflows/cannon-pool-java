import cp.*; import cp.app.*; import cp.draw.*;
/** BoutsT n: many bouts one after another (E pressed), the player walking in and fighting, random hard hits; reports any fighter or camera that leaves the ring or goes NaN */
public class BoutsT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; java.util.Random r = new java.util.Random(5);
    java.util.ArrayList<String> hist = new java.util.ArrayList<>(); boolean rep, spk; Double pvm, pvf; double maxDisp = 0; Double dm0 = null, df0 = null; int FM = 0, FF = 0, bad = 0, n = Integer.parseInt(a[0]);
    for (int b = 0; b < n; b++) {
      spk = false; pvm = null; pvf = null; rep = false; dm0 = null; df0 = null; in.use = true; d.frame(1 / 60.0, in, false); in.use = false;
      for (int f = 0; f < 60 * 12; f++) {
        in.walkR = f > 10 && f < 100 || r.nextInt(40) == 0; in.walkL = r.nextInt(50) == 0; in.jump = r.nextInt(90) == 0; in.down = r.nextInt(70) == 0; in.up = r.nextInt(90) == 0; in.run = r.nextInt(30) == 0; in.mouse = r.nextInt(25) == 0; in.rmouse = r.nextInt(30) == 0; in.fight = f == 20; in.cx = 760 + 120 * Math.sin(f / 15.0); in.cy = 330 + 40 * Math.cos(f / 11.0);
        d.frame(1 / 60.0, in, false); in.fight = false;
        if (a.length < 2 && f % 37 == 0 && r.nextInt(2) == 0) { Crew v = r.nextBoolean() ? d.me : d.foe; Crew o = v == d.me ? d.foe : d.me; if (!v.dead()) v.hurt(10 + r.nextInt(30), o); }
        for (Crew c : new Crew[] { d.me, d.foe }) { if (c.dead()) { if (c == d.me ? dm0 == null : df0 == null) { if (c == d.me) dm0 = c.x; else df0 = c.x; } else { double disp = Math.abs(c.x - (c == d.me ? dm0 : df0)); if (disp > maxDisp) { maxDisp = disp; } if (disp > 250 && !rep) { rep = true; for (int hi = 0; hi < hist.size(); hi += 2) System.out.println("   " + hist.get(hi)); Crew o = c == d.me ? d.foe : d.me; System.out.println("bout " + b + " f " + f + " corpse " + (c == d.me ? "me" : "foe") + " x " + (int) c.x + " from " + (int) (double) (c == d.me ? dm0 : df0) + " speed " + (int) (c.rd != null ? c.rd.speed() : -1) + " other x " + (int) o.x + " rd " + (o.rd != null) + " dead " + o.dead() + " weapon " + (c.wield() != null ? c.wield().name : "-") + " / " + (o.wield() != null ? o.wield().name : "-")); } } } }
        for (Crew c : new Crew[] { d.me, d.foe }) if (c.rd != null) { double sp = c.rd.speed(); Double pv = c == d.me ? pvm : pvf; if (pv != null && sp - pv > 700 && !spk) { spk = true; for (int hi = Math.max(0, hist.size() - 14); hi < hist.size(); hi++) System.out.println("   H " + hist.get(hi)); StringBuilder sb = new StringBuilder(); for (int i = 0; i < c.rd.x.length; i++) sb.append(String.format("(%.0f,%.0f) ", c.rd.x[i], c.rd.y[i])); Crew o = c == d.me ? d.foe : d.me; System.out.println("SPIKE bout " + b + " f " + f + " " + (c == d.me ? "me" : "foe") + " dead " + c.dead() + " speed " + (int) (double) pv + " -> " + (int) sp + " pts " + sb + " other x " + (int) o.x + " other rd " + (o.rd != null) + " other dead " + o.dead() + " mode " + c.mode); } if (c == d.me) pvm = sp; else pvf = sp; } else { if (c == d.me) pvm = null; else pvf = null; }
        hist.add("f " + f + " me.x " + (int) d.me.x + " y " + (int) d.me.y + " rd " + (d.me.rd != null) + " v " + (int) (d.me.rd != null ? d.me.rd.speed() : -1) + " dead " + d.me.dead() + " foe.x " + (int) d.foe.x + " foe.rd " + (d.foe.rd != null) + " foe.v " + (int) (d.foe.rd != null ? d.foe.rd.speed() : -1) + " foeAtk " + (d.foe.fightOn)); if (hist.size() > 60) hist.remove(0);
        Crew[] cs = { d.me, d.foe }; boolean sick = false; String why = "";
        for (Crew c : cs) { if (!(Math.abs(c.x) < 700) || !(Math.abs(c.y - d.P.duelFloor) < 120) || Double.isNaN(c.x + c.y)) { sick = true; why += " x=" + c.x + " y=" + c.y + " rd=" + (c.rd != null) + " hp=" + c.hp; } }
        if (f == 60 * 12 - 1) { FM += d.me.falls; FF += d.foe.falls; }
        if (sick) { System.out.println("bout " + b + " frame " + f + " BAD" + why); bad++; break; }
      }
    }
    for (int i = 0; i < 0; i++) {}
    System.out.println("max corpse displacement " + (int) maxDisp); System.out.println("falls me " + FM + " foe " + FF + " in " + n + " bouts");
    System.out.println("done bad " + bad + " of " + n);
  }
}
