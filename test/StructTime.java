import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class StructTime { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Forge.importText(new String(Files.readAllBytes(Paths.get(a[1])))); Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0)); Design d = A.design;
  for (int rep = 0; rep < 2; rep++) { long t0 = System.nanoTime(); Struct.Model M = Struct.structOfDesign(d); long t1 = System.nanoTime(); System.out.printf("model: %.0f ms (nodes %d, members %d, n %d)%n", (t1 - t0) / 1e6, M.nodes.size(), M.mem.size(), M.n);
    t0 = System.nanoTime(); for (int i = 0; i < d.mounts.size(); i++) Struct.gunSupport(d, i); t1 = System.nanoTime(); System.out.printf("all %d guns' supports: %.0f ms%n", d.mounts.size(), (t1 - t0) / 1e6); d.beams.get(0).wear += 0.2; }
} }
