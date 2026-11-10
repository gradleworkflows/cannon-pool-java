package cp;
import java.util.*;
public class KProbe { public static void main(String[] a) throws Exception { Weapon.load();
  ArrayList<String> out = new ArrayList<>();
  for (int ci = 0; ci < Data.CANNONS.length; ci++) { Data.Cannon ct = Data.CANNONS[ci]; if (ct == null) continue;
    for (int ai = 0; ai < Data.AMMO_ITEMS.length; ai++) { Data.Ammo am = ct.shell != null ? ct.shell : Data.AMMO_ITEMS[ai]; if (!Data.accepts(ct, am)) continue;
      double r = Aim.ballRadius(ct, am, ai); String o = ct.objs[ai < ct.objs.length ? ai : 0] != null ? ct.objs[ai < ct.objs.length ? ai : 0] : am.obj; if (Combat.BALL_DENS.get(o) == null) continue;
      double m = Combat.ballMass(o, r), v = am.spd * ct.spd * Data.VMUL * Ballistics.dragFor(ct, am)[1] * 1000, K = 0.5 * m * v * v;
      out.add(String.format(Locale.ROOT, "%12.0f  %-18s %-14s r %.1f mass %.2f v %.0f dmg %.2f dm %.0f", K, ct.name, am.name, r, m, v, ct.dmg, am.dmg * 2.6 * ct.dmg * am.hull)); if (ct.shell != null) break; } }
  Collections.sort(out, Collections.reverseOrder()); for (int i = 0; i < Math.min(14, out.size()); i++) System.out.println(out.get(i)); } }
