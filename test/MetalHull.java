import cp.*; import cp.draw.*;
/** MetalHull : a hull block of a metal (mat iron + the metal's wood number) is textured with the metal tile, and its weight and cost come from the metal */
public class MetalHull { public static void main(String[] a) throws Exception {
  Art.load("res/art"); int fails = 0;
  for (int w = Timbers.TIMBER_COUNT; w < Timbers.TIMBER_COUNT + Timbers.METAL_COUNT; w++) {
    Timbers.MatInfo m = Timbers.matOf("iron", w); Timbers.Timber t = Timbers.structOf(w); boolean ok = m.name.equals(t.name) && m.cost == t.cost && m.dens == t.dens && Art.tex("stex:" + w) != null;
    System.out.printf("%s %-14s dens %.3f hp %.0f cost x%.2f tile %s%n", ok ? "ok  " : "FAIL", m.name, m.dens, m.hp, m.cost, Art.tex("stex:" + w) != null); if (!ok) fails++;
  }
  Timbers.MatInfo plain = Timbers.matOf("iron", -1); System.out.printf("%s plain iron unchanged: %s dens %.2f%n", plain.name.equals("Iron") ? "ok  " : "FAIL", plain.name, plain.dens); if (!plain.name.equals("Iron")) fails++;
  System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails); } }
