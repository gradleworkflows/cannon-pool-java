import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class WearProbe { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Forge.importText(new String(Files.readAllBytes(Paths.get(a[1]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0)); Design z = A.design;
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 1000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  Body p = World.S.player; z = p.idz; int hi = -1; for (int i = 0; i < p.cannons.size(); i++) if (p.cannons.get(i).type == 12) hi = i;
  System.out.println("heavy idx " + hi + " beams " + z.beams.size());
  for (int shot = 1; shot <= 40; shot++) { Struct.Shot s = Struct.gunShot(z, hi, p.cannons.get(hi).aim); if (s.kind.equals("none")) { System.out.println("none"); break; }
    String mat = "?"; double wr = 0; if (s.weak != null && s.weak.k.equals("beam") && s.weak.i < z.beams.size()) { Design.Beam B = z.beams.get(s.weak.i); mat = "beam w" + B.w + " iron=" + Timbers.structOf(B.w).iron + " t=" + B.t; wr = B.wear; } else if (s.weak != null) mat = s.weak.k;
    System.out.printf("shot %d ratio %.3f weak %s wear %.3f%n", shot, s.ratio, mat, wr);
    if (s.ratio > 1) break; if (s.ratio > 0.8 && s.weak != null) { if (s.weak.k.equals("beam") && s.weak.i < z.beams.size()) { Design.Beam B = z.beams.get(s.weak.i); B.wear = Math.min(0.85, B.wear + (s.ratio - 0.8) * 0.12); } else if (s.weak.k.equals("deck") && s.weak.i < z.decks.size()) { Design.Deck D = z.decks.get(s.weak.i); D.wear = Math.min(0.85, D.wear + (s.ratio - 0.8) * 0.12); } } } } }
