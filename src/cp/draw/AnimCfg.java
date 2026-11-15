package cp.draw;

import com.badlogic.gdx.utils.*;
import java.nio.file.*;
import java.util.*;

/** The animations tuned in tools/anim_studio.html (saved as res/art/anims.json). Whatever is in the file replaces the procedural placeholder of that action; the file is read again while the game runs
 *  when it changes on disk (checked once a second), so a tuned pose can be seen at once.
 *  crew: { "grab": { "dur": 1.2, "keys": [ [t, hx, hy, lean, head, Bphi, Be, Aphi, Ae, tB, kB, tA, kA], ... ] }, ... }   (t 0..1, looped; angles in degrees as in CrewAnim.sample)
 *  curtain: layout numbers, see Curtain below. */
public final class AnimCfg {
  private AnimCfg() {}
  public static final class Curtain { public double valanceH = 0.46, foldTop = 0.72, openW = 0.09, closedW = 2.0, midW = 1.7, extraW = 1.5, speed = 0.9; }
  public static final class Clip { public double dur = 1; public double[][] keys; }
  public static Curtain curtain = new Curtain(); public static final HashMap<String, Clip> CLIPS = new HashMap<>(); static long stamp = -1, checked; static boolean fileMode;
  static void poll() {
    long now = System.nanoTime(); if (stamp != -2 && now - checked < 1_000_000_000L && checked != 0) return; checked = now;
    try { Path p = Paths.get(Art.dir, "anims.json"); if (!Files.exists(p)) { if (stamp > 0) { CLIPS.clear(); curtain = new Curtain(); } stamp = 0; return; } long m = Files.getLastModifiedTime(p).toMillis(); if (m == stamp) return; stamp = m; parse(new String(Files.readAllBytes(p), "UTF-8")); } catch (Exception e) { stamp = -2 + 0; checked = now; }
  }
  public static void parse(String txt) {
    JsonValue r = new JsonReader().parse(txt); HashMap<String, Clip> n = new HashMap<>(); JsonValue c = r.get("crew");
    if (c != null) for (JsonValue a = c.child; a != null; a = a.next) { Clip k = new Clip(); k.dur = Math.max(0.05, a.getDouble("dur", 1)); JsonValue ks = a.get("keys"); if (ks == null || ks.size < 2) continue; k.keys = new double[ks.size][]; int i = 0; for (JsonValue row = ks.child; row != null; row = row.next, i++) { k.keys[i] = new double[row.size]; int j = 0; for (JsonValue v = row.child; v != null; v = v.next) k.keys[i][j++] = v.asDouble(); } n.put(a.name, k); }
    Curtain cu = new Curtain(); JsonValue q = r.get("curtain");
    if (q != null) { cu.valanceH = q.getDouble("valanceH", cu.valanceH); cu.foldTop = q.getDouble("foldTop", cu.foldTop); cu.openW = q.getDouble("openW", cu.openW); cu.closedW = q.getDouble("closedW", cu.closedW); cu.midW = q.getDouble("midW", cu.midW); cu.extraW = q.getDouble("extraW", cu.extraW); cu.speed = q.getDouble("speed", cu.speed); }
    CLIPS.clear(); CLIPS.putAll(n); curtain = cu;
  }
  /** the tuned clip of an action name (grab, carry, haul, load, fire, cook, chop, sit) or null: the procedural pose is used */
  public static Clip clip(String name) { poll(); return CLIPS.get(name); }
  public static Curtain curtain() { poll(); return curtain; }
}
