import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*;
public class PortDbg { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open("aurelia"); Island I = ps.isl;
  for (int z : new int[] { 5, 4, 3 }) { StringBuilder sb = new StringBuilder("z" + z + ": "); for (double x = 164000; x <= 164500; x += 40) sb.append((int) x + ":" + (int) I.height(x, z) + " "); System.out.println(sb); }
  StringBuilder sb = new StringBuilder("hz base: "); for (double x = 164000; x <= 164500; x += 40) sb.append((int) x + ":" + (int) ps.gen.height(x) + " "); System.out.println(sb);
}}
