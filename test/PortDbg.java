import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*;
public class PortDbg { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open("aurelia"); PortGen g = ps.gen;
  for (PortLayout.Piece p : ps.layout.pieces) if (p.type.equals("patch") && p.h >= 200) { double l = g.height(p.x + 4), r = g.height(p.x + p.w - 4), m = g.height(p.x + p.w / 2); double lo = Math.min(l, Math.min(r, m)), hi = Math.max(l, Math.max(r, m));
    if (p.y - lo > 20 || hi - p.y > 8) System.out.println("x " + (int) p.x + " w " + (int) p.w + " floorY " + (int) p.y + " ground l/m/r " + (int) l + "/" + (int) m + "/" + (int) r); }
}}
