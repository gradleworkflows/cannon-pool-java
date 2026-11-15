package cp.draw;

import com.badlogic.gdx.utils.*;
import java.nio.file.*;
import java.util.*;

/** The curtain layout tuned in tools/curtain_animator.html (saved as res/art/curtain_anim.json). The file is read again while the game runs when it changes on disk (checked once a second),
 *  so a tuned curtain shows up without restarting. Without the file the built-in layout is used.
 *  Every piece (the valance, six folds, two fillers) has its own OPEN and CLOSED rectangle, as shares of the room (x, y, width, height), a picture and an opacity for each pose; the game slides each from one to the other.
 *  Pieces are drawn in list order (back to front). (The crew animations are made in the rig bench Animator, tools/rig/rig_bench.html, and baked into the sprite frames.) */
public final class AnimCfg {
  private AnimCfg() {}
  public static final class Piece { public String id, img; public double[] open = new double[4], closed = new double[4]; public double aOpen = 1, aClosed = 1; public boolean flip;
    Piece(String id, String img, double[] o, double[] c, double ao, double ac) { this.id = id; this.img = img; open = o; closed = c; aOpen = ao; aClosed = ac; } }
  public static final class Curtain { public double speed = 0.9; public boolean video = true; public ArrayList<Piece> pieces = defaults(); }
  /** the built-in layout: the folds slide in from the sides, two filler folds fade in at the middle, the valance hangs over the tops of all of them */
  public static ArrayList<Piece> defaults() {
    ArrayList<Piece> P = new ArrayList<>(); double valanceH = .46, top = valanceH * .72, sh = 1 - top, wo = .09, wc = 1 / 6.0 * 2.0, mid = .5, w2 = 1 / 6.0 * 1.5; String[] K = { "l0", "l1", "l2", "r0", "r1", "r2" };
    for (int i : new int[] { 2, 3, 1, 4, 0, 5 }) { double wcl = i == 2 || i == 3 ? wc * 1.7 : wc, ox = i < 3 ? i * wo : 1 - (6 - i) * wo, cx = i == 2 ? mid - wcl * .85 : i == 3 ? mid - wcl * .15 : (1 - wc) * i / 5;
      P.add(new Piece(K[i], K[i], new double[] { ox, top, wo, sh }, new double[] { cx, top, wcl, sh }, 1, 1)); }
    P.add(new Piece("fillL", "l1", new double[] { mid - w2 * .97, top, w2, sh }, new double[] { mid - w2 * .97, top, w2, sh }, 0, 1)); P.add(new Piece("fillR", "r1", new double[] { mid - w2 * .03, top, w2, sh }, new double[] { mid - w2 * .03, top, w2, sh }, 0, 1));
    P.add(new Piece("valance", "top", new double[] { 0, 0, 1, valanceH }, new double[] { 0, 0, 1, valanceH }, 1, 1)); return P;
  }
  public static Curtain curtain = new Curtain(); static long stamp = -1, checked;
  static void poll() {
    long now = System.nanoTime(); if (checked != 0 && now - checked < 1_000_000_000L) return; checked = now;
    try { Path p = Paths.get(Art.dir, "curtain_anim.json"); if (!Files.exists(p)) { if (stamp > 0) curtain = new Curtain(); stamp = 0; return; } long m = Files.getLastModifiedTime(p).toMillis(); if (m == stamp) return; stamp = m; parse(new String(Files.readAllBytes(p), "UTF-8")); } catch (Exception e) { System.err.println("curtain cfg: " + e); }
  }
  public static void parse(String txt) {
    JsonValue r = new JsonReader().parse(txt); JsonValue q = r.has("curtain") ? r.get("curtain") : r; Curtain cu = new Curtain(); cu.speed = q.getDouble("speed", cu.speed); cu.video = q.getBoolean("video", true); JsonValue ps = q.get("pieces");
    if (ps != null && ps.size > 0) { ArrayList<Piece> l = new ArrayList<>(); for (JsonValue p = ps.child; p != null; p = p.next) { double[] o = new double[4], c = new double[4]; JsonValue jo = p.get("open"), jc = p.get("closed"), ja = p.get("alpha"); if (jo == null || jc == null || jo.size < 4 || jc.size < 4) continue;
        for (int i = 0; i < 4; i++) { o[i] = jo.getDouble(i); c[i] = jc.getDouble(i); } Piece pc = new Piece(p.getString("id", "piece"), p.getString("img", "top"), o, c, ja != null && ja.size > 1 ? ja.getDouble(0) : 1, ja != null && ja.size > 1 ? ja.getDouble(1) : 1); pc.flip = p.getBoolean("flip", false); l.add(pc); }
      if (!l.isEmpty()) cu.pieces = l; }
    curtain = cu;
  }
  public static Curtain curtain() { poll(); return curtain; }
}
