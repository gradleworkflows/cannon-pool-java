import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*;
public class PortDbg { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open("aurelia"); PortGen g = ps.gen;
  StringBuilder sb = new StringBuilder(); for (double x = 163400; x <= 165600; x += 100) sb.append((int) x + ":" + (int) g.height(x) + " "); System.out.println(sb);
  System.out.println("leftShore " + g.leftShore + " rightShore " + g.rightShore + " pier " + PortGen.PIER_H + " walk@164980 " + g.walk(164980) + " moor " + ps.moorX);
  for (cp.port.PortLayout.Piece p : ps.layout.pieces) if (p.type.equals("lighthouse")) System.out.println("lh " + p.x + " " + p.y + " " + p.w + " " + p.h + " " + p.key);
  int n=0; for (cp.port.PortLayout.Piece p : ps.layout.pieces) if (p.x > 163600) { n++; System.out.println(p.type + " L" + p.layer + " " + (int) p.x + " " + (int) p.y + " " + (int) p.w + "x" + (int) p.h + " " + p.key); if (n > 30) break; }
}}
