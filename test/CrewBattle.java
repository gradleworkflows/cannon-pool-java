import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO; import cp.yard.*;
/** CrewBattle prefix [ship] : two squads on one ship: sleep, alarm, stairs, muster on the top deck, then a brawl with all four weapon states. Frames + checks. */
public class CrewBattle {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); int si = a.length > 1 ? Integer.parseInt(a[1]) : 0;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(si).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad A = Squad.of(d, null, 0, 1), B = Squad.of(d, null, 1, 2); A.foe = B; B.foe = A;
    int[] lo = { 0, 1, 2, 3 }; for (int i = 0; i < A.crew.size(); i++) A.crew.get(i).armLegacy(lo[i % 4]); for (int i = 0; i < B.crew.size(); i++) B.crew.get(i).armLegacy(lo[(i / 2 + 1) % 4]);
    boolean brawl = a.length > 2 && a[2].equals("brawl"); if (!brawl) { A.foe = null; B.foe = null; }
    if (brawl) for (Crew c : B.crew) { int n = B.top.get(B.rnd.nextInt(B.top.size())); c.stationTop(n); }
    int n0 = A.crew.size(), awake0 = A.awake(); System.out.println("crew " + n0 + " / " + B.crew.size() + ", awake at start " + awake0);
    ck("5% (at least 1) are awake on watch", awake0 >= 1 && awake0 <= Math.max(1, Math.round(n0 * 0.05)) + 1);
    double[] bb = { 1e9, 1e9, -1e9, -1e9 }; for (Block bl : d.blocks) for (double[] p : bl.pts) { bb[0] = Math.min(bb[0], p[0]); bb[1] = Math.min(bb[1], p[1]); bb[2] = Math.max(bb[2], p[0]); bb[3] = Math.max(bb[3], p[1]); }
    double[] times = brawl ? new double[] { 0.3, 8, 20, 35, 55, 90 } : new double[] { 0.3, 5, 12, 20, 30, 45 }; int W = 960, H = 380; BufferedImage out = new BufferedImage(W, H * times.length / 1 / 2 * 2 / 2 + 0 * H, BufferedImage.TYPE_INT_RGB);
    out = new BufferedImage(W * 2, H * 3, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics();
    double t = 0, dt = 1 / 60.0; int fi = 0; boolean alarmed = false; int maxTop = 0; double nanBad = 0; boolean sawStair = false, sawDeath = false, sawShot = false;
    ArrayList<BufferedImage> zf = new ArrayList<>(); Crew focus = null; double zNext = 24;
    HashMap<Integer, Integer> acts = new HashMap<>();
    while (t < 91) {
      if (t >= 1 && !alarmed) { alarmed = true; A.alarm(true); B.alarm(true); }
      A.update(dt); B.update(dt); t += dt;
      for (Squad s : new Squad[] { A, B }) for (Crew c : s.crew) { if (Double.isNaN(c.x + c.y)) nanBad++; acts.merge(c.act, 1, Integer::sum); if (c.act == CrewAnim.A_STAIR) sawStair = true; if (c.dead()) sawDeath = true; }
      for (double[] e : A.events) if (e[0] == 1) sawShot = true;
      int top = 0; for (Crew c : A.crew) if (c.onTop) top++; maxTop = Math.max(maxTop, top);
      if (brawl && t >= zNext && zf.size() < 8) {
        if (focus == null || focus.dead()) for (Crew c : A.crew) if (c.act == CrewAnim.A_ATTACK && !c.dead()) { focus = c; break; }
        if (focus != null) { Batch2 b = new Batch2(); A.showInside = B.showInside = true;
          for (Block bl : d.blocks) b.fill(bl.pts, 70, 52, 38, 255); CrewDraw.drawSquad(b, A, 255); CrewDraw.drawSquad(b, B, 255);
          SoftRaster sr = new SoftRaster(240, 170); sr.clear(60, 92, 120); sr.view(focus.x + 10, focus.y - 14, 4.2); sr.draw(b, null); zf.add(sr.image()); zNext = t + 0.2; }
      }
      if (fi < times.length && t >= times[fi]) {
        A.showInside = B.showInside = fi < 3;
        double z = 1.55; Batch2 b = new Batch2(); for (Block bl : d.blocks) { double[][] P = new double[bl.pts.length][]; for (int i = 0; i < P.length; i++) P[i] = bl.pts[i]; b.fill(P, 70, 52, 38, 255); }
        for (Design.Deck dk : d.decks) b.fill(Interior.dkStrip(dk, dk.x0, dk.x1, 40), 120, 90, 60, 255);
        for (Design.Stair st : d.stairs) { b.fill(new double[][] { { st.x0, st.y0 }, { st.x1, st.y1 }, { st.x1, st.y1 + 3 }, { st.x0, st.y0 + 3 } }, 150, 120, 80, 255); }
        for (Design.Bed bd : d.beds) b.fill(new double[][] { { bd.x - 28, bd.y - 60 }, { bd.x + 28, bd.y - 60 }, { bd.x + 28, bd.y }, { bd.x - 28, bd.y } }, 90, 70, 55, 255);
        CrewDraw.drawSquad(b, A, 255); CrewDraw.drawSquad(b, B, 255);
        SoftRaster sr = new SoftRaster(W, H); sr.clear(40, 70, 100); sr.view((bb[0] + bb[2]) / 2, bb[1] + (bb[3] - bb[1]) * 0.35, Math.min(1.6, (W - 20) / (bb[2] - bb[0])));
        sr.draw(b, null); g.drawImage(sr.image(), (fi % 2) * W, (fi / 2) * H, null); g.setColor(java.awt.Color.WHITE); g.drawString("t=" + (int) t + "s  alive A " + A.living() + " B " + B.living() + (A.showInside ? "  (interior shown)" : "  (game view)"), (fi % 2) * W + 6, (fi / 2) * H + 14); fi++;
      }
    }
    ImageIO.write(out, "png", new java.io.File(a[0] + (brawl ? "_brawl.png" : "_muster.png")));
    if (!zf.isEmpty()) { BufferedImage zo = new BufferedImage(240 * 4, 170 * 2, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D zg = zo.createGraphics(); for (int i = 0; i < zf.size() && i < 8; i++) zg.drawImage(zf.get(i), (i % 4) * 240, (i / 4) * 170, null); ImageIO.write(zo, "png", new java.io.File(a[0] + "_fight.png")); }
    System.out.println("max on the top deck " + maxTop + " of " + n0 + "; alive A " + A.living() + " B " + B.living() + "; act counts " + acts);
    ck("no NaN positions", nanBad == 0); ck("crew walked stairs", sawStair); if (!brawl) ck("most of the crew reached the top deck", maxTop >= n0 * 0.8);
    if (brawl) { ck("a pistol was fired", sawShot); ck("somebody died", sawDeath); }
    int off = 0; for (Crew c : A.crew) { int nn = A.nav.nearest(c.x, c.y, 40); if (nn < 0) off++; } ck("nobody left the walkable graph", off == 0);
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAIL");
  }
}
