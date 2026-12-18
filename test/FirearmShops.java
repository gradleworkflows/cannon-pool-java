import cp.*; import cp.draw.*; import java.util.*;

/** checks the firearm data, loads and the 20 shops (stock, year gating, price drift) and prints a summary:  FirearmShops */
public class FirearmShops {
  static int fails = 0;
  static void check(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  public static void main(String[] a) {
    Art.load("res/art");
    List<Firearms.Gun> all = Firearms.all(); check("66 guns " + all.size(), all.size() == 66);
    int bad = 0; for (Firearms.Gun g : all) if (g.from < 1500 || g.from > 1900) { bad++; System.out.println("  odd year " + g.id + " " + g.date + " -> " + g.from); } check("every gun has a sane first year", bad == 0);
    check("20 shops " + Firearms.SHOPS.length, Firearms.SHOPS.length == 20);
    for (double day : new double[] { 0, 48 * 60, 48 * 120 }) {
      System.out.println("--- year " + Firearms.year(day));
      int guns = 0; for (Firearms.Shop s : Firearms.SHOPS) { List<Firearms.Gun> st = s.stock(day); guns += st.size(); System.out.printf("%-14s %-26s guns %2d  loads %d%n", s.port, s.title, st.size(), s.loads(day).size()); }
      check("some shops stock guns in year " + Firearms.year(day) + " (" + guns + ")", guns > 20);
    }
    // year gating: no gun before its year
    for (double day = 0; day < 48 * 200; day += 48 * 10) for (Firearms.Shop s : Firearms.SHOPS) for (Firearms.Gun g : s.stock(day)) if (Firearms.year(day) < g.from) { check("gated " + g.id, false); }
    check("no gun is sold before it exists", true);
    // determinism and drift
    Firearms.Shop s = Firearms.SHOPS[0]; Firearms.Gun g = all.get(5);
    double lo = 1e9, hi = 0; for (double d = 0; d < 48 * 3; d += 1) { double p = s.price(g, d); lo = Math.min(lo, p); hi = Math.max(hi, p); } check(String.format("price drifts a little: %.0f..%.0f", lo, hi), hi > lo && hi / lo < 1.2);
    check("same shop and day, same price", s.price(g, 100) == s.price(g, 100));
    // shops differ
    Firearms.Gun p0 = all.get(0); Set<Double> pr = new HashSet<>(); for (Firearms.Shop x : Firearms.SHOPS) pr.add(x.price(p0, 100)); check("prices differ by shop (" + pr.size() + " distinct)", pr.size() > 10);
    // specialties
    for (Firearms.Shop x : Firearms.SHOPS) if (x.classes != null) for (Firearms.Gun q : x.stock(48 * 150)) if (!x.classes.contains(q.cls)) check("specialty " + x.port, false);
    // loads
    Firearms.Gun musket = null, blund = null, rifle = null; for (Firearms.Gun q : all) { if (musket == null && q.cls.equals("musket")) musket = q; if (blund == null && q.cls.equals("blunderbuss")) blund = q; if (rifle == null && q.cls.equals("rifle")) rifle = q; }
    for (Firearms.Gun q : new Firearms.Gun[] { musket, blund, rifle }) { StringBuilder b = new StringBuilder(q.name + " (" + q.cls + "): "); for (Firearms.Load l : Firearms.loadsFor(q, 1800)) { Firearms.Shot sh = Firearms.shot(q, l); b.append(String.format("%s dmg %.0fx%.0f spread %.1f range %.0f reload %.1f mis %.1f%% | ", l.id, sh.damage, sh.pellets, sh.spread, sh.range, sh.reloadS, sh.misfire)); } System.out.println(b); }
    check("blunderbuss can fire scatter but not minie", Firearms.fits(blund, Firearms.load("scatter"), 1800) && !Firearms.fits(blund, Firearms.load("minie"), 1900));
    check("minie not before 1849", !Firearms.fits(rifle, Firearms.load("minie"), 1800));
    double[] ps = new double[all.size()]; for (int i = 0; i < ps.length; i++) ps[i] = all.get(i).base(); Arrays.sort(ps); System.out.printf("base prices: min %.0f median %.0f max %.0f%n", ps[0], ps[ps.length / 2], ps[ps.length - 1]);
    System.out.println("fails " + fails); if (fails > 0) System.exit(1);
  }
}
