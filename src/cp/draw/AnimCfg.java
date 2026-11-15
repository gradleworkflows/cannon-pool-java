package cp.draw;

import com.badlogic.gdx.utils.*;
import java.nio.file.*;

/** The curtain layout tuned in tools/curtain_animator.html (saved as res/art/curtain_anim.json). The file is read again while the game runs when it changes on disk (checked once a second),
 *  so a tuned curtain shows up without restarting. Without the file these defaults are used.
 *  (The crew animations are not here: they are made in the rig bench Animator, tools/rig/rig_bench.html, and baked into the sprite frames.) */
public final class AnimCfg {
  private AnimCfg() {}
  /** valanceH: height of the valance as a share of the room; foldTop: where the folds start as a share of the valance (they hang behind it); openW: width of each fold when open (share of the room width);
   *  closedW: fold width when closed (x one sixth of the room); midW: the two middle folds are wider by this factor; extraW: the two filler folds (x one sixth); speed: 1 = a second to close */
  public static final class Curtain { public double valanceH = 0.46, foldTop = 0.72, openW = 0.09, closedW = 2.0, midW = 1.7, extraW = 1.5, speed = 0.9; }
  public static Curtain curtain = new Curtain(); static long stamp = -1, checked;
  static void poll() {
    long now = System.nanoTime(); if (checked != 0 && now - checked < 1_000_000_000L) return; checked = now;
    try { Path p = Paths.get(Art.dir, "curtain_anim.json"); if (!Files.exists(p)) { if (stamp > 0) curtain = new Curtain(); stamp = 0; return; } long m = Files.getLastModifiedTime(p).toMillis(); if (m == stamp) return; stamp = m; parse(new String(Files.readAllBytes(p), "UTF-8")); } catch (Exception e) { /* keep what we have */ }
  }
  public static void parse(String txt) {
    JsonValue r = new JsonReader().parse(txt); Curtain cu = new Curtain(); JsonValue q = r.has("curtain") ? r.get("curtain") : r;
    cu.valanceH = q.getDouble("valanceH", cu.valanceH); cu.foldTop = q.getDouble("foldTop", cu.foldTop); cu.openW = q.getDouble("openW", cu.openW); cu.closedW = q.getDouble("closedW", cu.closedW); cu.midW = q.getDouble("midW", cu.midW); cu.extraW = q.getDouble("extraW", cu.extraW); cu.speed = q.getDouble("speed", cu.speed);
    curtain = cu;
  }
  public static Curtain curtain() { poll(); return curtain; }
}
