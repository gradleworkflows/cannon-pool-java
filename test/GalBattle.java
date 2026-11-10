import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** every ship of a gallery file goes to sea against another (gallery -> Entry -> Battle) for some frames: no exceptions.  GalBattle gallery.json frames */
public class GalBattle {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true;
    Gallery g = new Gallery(); int bad = g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); int frames = Integer.parseInt(a[1]);
    ArrayList<Gallery.Entry> es = new ArrayList<>(); for (Dsg.Ship s : g.ships) es.add(Gallery.Entry.of(s));
    int ok = 0;
    for (int i = 0; i < es.size(); i++) {
      Gallery.Entry A = es.get(i), B = es.get((i + 1) % es.size()); Rng.seedM32(100 + i);
      Battle bt = new Battle(A.design, A.inv.clone(), A.cap, B.mirror, 1000, A.name, B.name); InputState in = new InputState();
      for (int f = 0; f < frames; f++) { in.right = (f / 200) % 2 == 0; in.mouse = (f % 90) < 30; in.cx = 900; in.cy = 300; in.digit = f % 120 == 0 ? (f / 120) % 4 : -1; bt.frame(1.0 / 60, in); }
      ok++;
    }
    System.out.println("PASS " + ok + " ships fought, " + bad + " skipped on import");
  }
}
