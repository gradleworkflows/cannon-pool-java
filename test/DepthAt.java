import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import cp.yard.*;
public class DepthAt { public static void main(String[] a) throws Exception { Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open(a[0]); int z = Integer.parseInt(a[1]); double best = 0, bx = 0;
  for (double x = 150000; x < ps.maxX(); x += 2) { double w = ps.isl.walk(x, z); if (w < best) { best = w; bx = x; } if (w <= -26.5) { System.out.println("x " + x + " h " + w); return; } } System.out.println("min " + best + " at " + bx); } }
