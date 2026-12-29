import cp.*; import java.nio.file.*;
public class GunDeck { public static void main(String[] a) throws Exception {
  java.util.List<cp.yard.Dsg.Ship> sh = cp.yard.Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.orig.json"))), "b", new int[1]); Design d = Design.parse(cp.yard.Js.str(sh.get(0).design));
  for (int i = 0; i < d.mounts.size(); i += 4) { Design.Mount m = d.mounts.get(i); int k = Interior.gunDeck(d, m); double top = k < 0 ? Double.NaN : Interior.dkTop(d.decks.get(k), m.x);
    cp.Band bd = m.band >= 0 && m.band < d.bands.size() ? d.bands.get(m.band) : null; double[] gp = cp.yard.YardDraw.gunPose(d, m, bd);
    System.out.printf("gun %d x=%.0f y=%.1f band=%d deck=%d deckTop=%.1f diff=%.1f pose=%.2f,%.2f aim %.0f lift %.1f%n", i, m.x, m.y, m.band, k, top, top - m.y, gp[0], gp[1], gp[2], gp[3]); } } }
