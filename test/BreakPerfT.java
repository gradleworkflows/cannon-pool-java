import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** cost of Break.integrity while a ship is shot to pieces: BreakPerfT [shipIndex] [kills] */
public class BreakPerfT {
  public static void main(String[] a) throws Exception {
    int si = a.length > 0 ? Integer.parseInt(a[0]) : 0, K = a.length > 1 ? Integer.parseInt(a[1]) : 150;
    Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); String json = new String(Files.readAllBytes(Paths.get("res/ships.json")));
    Map<String, Object> root = Js.O(Js.parse(json)); Map<String, Object> d = Js.O(Js.O(Js.L(root.get("ships")).get(si)).get("design"));
    Dsg.Ship s = new Dsg.Ship(); s.name = "x"; s.design = d; s.saved = 0; Gallery.Entry e = Gallery.Entry.of(s);
    Rng.seedM32(5); Battle bt = new Battle(e.design, e.inv.clone(), e.cap, e.mirror, 1000, e.name, e.name); InputState in = new InputState();
    for (int f = 0; f < 200; f++) { in.cx = 900; in.cy = 300; bt.frame(1.0 / 60, in); }
    Body b = World.S.player; System.out.println("blocks " + b.blocks.size() + " links " + (b.links == null ? -1 : b.links.size()));
    Random r = new Random(3); double[] ms = new double[K]; long digest = 0;
    for (int k = 0; k < K; k++) { ArrayList<Body.Blk> al = new ArrayList<>(); for (Body.Blk x : b.blocks) if (x.alive) al.add(x); if (al.size() < 10) { ms = Arrays.copyOf(ms, k); break; }
      for (int j = 0; j < 3; j++) { Body.Blk x = al.get(r.nextInt(al.size())); Combat.destroyBlock(b, x, null); }
      b.linkCheck = false; long t0 = System.nanoTime(); Break.integrity(b); ms[k] = (System.nanoTime() - t0) / 1e6; digest = digest * 31 + (b.hang == null ? -1 : b.hang.size()); for (Body.Blk x : b.blocks) digest = digest * 31 + (x.alive ? 1 : 0); }
    double[] so = ms.clone(); Arrays.sort(so); double sum = 0; for (double x : ms) sum += x;
    System.out.printf("calls %d avg %.2f ms median %.2f max %.2f  digest %d%n", ms.length, sum / ms.length, so[so.length / 2], so[so.length - 1], digest);
  }
}
