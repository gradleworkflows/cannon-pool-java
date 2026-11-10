import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class FrameTime { public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
  Forge.importText(new String(Files.readAllBytes(Paths.get(a[1])))); Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 1000, "A", "B"); InputState in = new InputState(); in.cx = 900; in.cy = 300;
  for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in); World S = World.S; Arrays.fill(S.inv, 500);
  for (int round = 0; round < 4; round++) { in.mouse = round % 2 == 1; long t0 = System.nanoTime(); int n = 120; for (int f = 0; f < n; f++) bt.frame(1 / 60.0, in); double ms = (System.nanoTime() - t0) / 1e6 / n; System.out.printf("mouse %s: %.1f ms per frame (%.0f fps), game time %.1fs%n", in.mouse, ms, 1000 / ms, S.t); } } }
