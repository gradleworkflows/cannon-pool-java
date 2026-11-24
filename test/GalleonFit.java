import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
public class GalleonFit {
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Design d = Design.from(r.get("ships").get(0).get("design"));
    Analysis.Stats st = Analysis.stats(d);
    System.out.printf("galleon: dry %.3f  buoyancy %.3f  reserve %.3f  cost %d%n", st.dry, st.disp, st.disp - st.dry, st.cost);
    int tn = 0; for (Design.Mount m : d.mounts) { tn++; }
    System.out.println("mounts " + tn);
    double mn = 1e9, mx = -1e9; for (Block b : d.blocks) for (double[] p : b.pts) { mn = Math.min(mn, p[0]); mx = Math.max(mx, p[0]); }
    System.out.printf("hull x %.0f..%.0f (length %.0f px)%n", mn, mx, mx - mn);
    int best = 0; double bd = 0, bx = 0; for (double x = mn; x <= mx; x += 10) { double h = Dsg.hullDepthAt(d, x); if (h > bd) { bd = h; bx = x; } }
    System.out.printf("deepest hull %.0f px at x %.0f (3 decks need %.0f)%n", bd, bx, 3 * Data.DECK_PX);
    int fit = 0; for (double x = mn; x <= mx; x += 10) if (Dsg.hullDepthAt(d, x) >= 3 * Data.DECK_PX) fit++;
    System.out.println("x samples (10 px) with 3 decks of depth: " + fit + " of " + (int) ((mx - mn) / 10 + 1));
    for (Design.Mount m : d.mounts) { Data.Cannon c = Data.CANNONS[m.type]; System.out.printf("  gun %s x %.0f mass %.3f space %.0f%n", c.name, m.x, c.mass, c.space); }
    Data.Cannon t = Data.CANNONS[35]; System.out.printf("Thanjavur: mass %.3f (%.0f%% of the reserve) space %.0f decks %.0f%n", t.mass, 100 * t.mass / (st.disp - st.dry), t.space, t.decks);
  }
}
