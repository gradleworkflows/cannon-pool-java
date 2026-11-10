import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;

/** plays a scripted duel through the real Battle controller and saves screenshots (software render):  HitShot out_prefix shipA shipB frames... */
public class HitShot {
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); if (System.getenv("LOG") != null) Break.LOG = new java.util.ArrayList<>(); Fracture.ON = System.getenv("FRAC") != null; Break.REAL_PEN = System.getenv("FRAC") != null; Rng.seedM32(321);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    int a = Integer.parseInt(args[1]), b = Integer.parseInt(args[2]); JsonValue sa = r.get("ships").get(a), sb = r.get("ships").get(b);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.from(sa.get("design")), inv, sa.getInt("invCap"), Design.from(sb.get("mirror")), Double.parseDouble(System.getenv().getOrDefault("DIST","300")), sa.getString("name"), sb.getString("name"));
    HashSet<Integer> shots = new HashSet<>(); for (int i = 3; i < args.length; i++) shots.add(Integer.parseInt(args[i]));
    int last = java.util.Collections.max(shots); InputState in = new InputState(); double tot = 0, mx = 0; int n = 0;
    for (int f = 0; f <= last; f++) {
      World S = World.S; Body e = S.vsEnemy;
      in.right = (f / 300) % 3 == 0; in.left = false; int cyc = f % 260; in.mouse = cyc >= 20 && cyc < 60 + ((f / 260) % 4) * 25; in.digit = f % 260 == 0 ? (f / 260) % 10 : -1; in.furl = f >= 600 && f < 700;
      if (e != null) { in.cx = 640 + (e.x - bt.cam.cx) * bt.cam.z; in.cy = 360 + (e.y - 30 - (f % 200) * 0.3 - bt.cam.cy) * bt.cam.z; }
      if (f == 100) in.wheel = -300; else in.wheel = 0;
      boolean prof = System.getenv("PROF") != null && f == Integer.parseInt(System.getenv("PROF")); if (prof) Prof.start(Thread.currentThread()); long t0 = System.nanoTime(); bt.frame(1.0 / 60, in); if (prof) Prof.stop(); double ms = (System.nanoTime() - t0) / 1e6; if (ms > 80) System.out.println("slow frame " + f + ": " + (int) ms + " ms (game " + (int) bt.tGame + ", meshes " + (int) bt.tScene + ")"); if (f > 60) { tot += ms; mx = Math.max(mx, ms); n++; }
      if (shots.contains(f)) {
        if (e != null) { double zz = 0.9; bt.scene.update(World.S, 0, e.x, e.y - 40, 1280 / zz, 720 / zz, zz); }
        SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene;
        sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
        for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
        sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
        sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
        BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (Ui.Text t : bt.ui.texts) { g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, (int) t.size)); g.setColor(new Color((int) t.col[0], (int) t.col[1], (int) t.col[2])); int ly = 0; for (String line : t.s.split("\n")) { int w = g.getFontMetrics().stringWidth(line); g.drawString(line, (int) (t.center ? t.x - w / 2 : t.x), (int) (t.y + t.size + ly)); ly += (int) (t.size * 1.35); } }
        ImageIO.write(im, "png", new java.io.File(args[0] + "_" + f + ".png")); System.out.println("shot " + f + "  zoom " + sv.zoom);
      }
    }
    if (Break.LOG != null) for (double[] q : Break.LOG) System.out.printf("punch v=%.0f dmg=%.1f depth=%.0f through=%.0f bore=%.1f tough=%.2f%n", q[0], q[1], q[2], q[3], q[4], q[5]);
    System.out.println("Battle.frame: avg " + tot / n + " ms, max " + mx + " ms; result=" + World.S.result + " over=" + World.S.over);
  }
}
