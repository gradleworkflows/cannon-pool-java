import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class ProfT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(9); int frames = Integer.parseInt(a[1]);
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
    Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 3000, "A", "B"); InputState in = new InputState(); long t0 = System.nanoTime();
    for (int f = 0; f < frames; f++) { bt.frame(1 / 60.0, in); if (f % 100 == 99) { long t1 = System.nanoTime(); System.out.println("frames " + (f - 98) + ".." + (f + 1) + " avg ms " + String.format("%.1f", (t1 - t0) / 1e6 / 100)); t0 = t1; } }
  }
}
