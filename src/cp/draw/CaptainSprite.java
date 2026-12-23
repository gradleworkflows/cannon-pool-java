package cp.draw;

import cp.*;
import java.util.*;

/** Characters drawn from frames baked from the cut-out rig (tools/rig): the captain (res/art/captain) and the crew characters (res/art/chars, one rig per character sheet).
 *  One picture per pose, feet anchored (hands anchored while hanging or climbing), the weapon put in the baked fist at the baked angle. Poses face right; the figure matrix mirrors them.
 *  The captain keeps his older painted poses for anything the rig has no frames for. */
public final class CaptainSprite {
  /** where the ground is under a point of the figure: x = forward distance from his feet (figure units), result = how far the ground is below his own ground line (y down) */
  public interface Ground { double off(double xf); }
  static final double LEG_MAX = 20;
  /** the ground under a crew member on a stair or a sloped floor: a straight line through his feet */
  static Ground groundOf(Crew c) { if (c == null) return null; final double s = c.slope() * (c.face >= 0 ? 1 : -1); return Math.abs(s) < 0.02 ? null : xf -> Math.max(-LEG_MAX, Math.min(LEG_MAX, s * xf)); }
  /** the ids of the crew character rigs, in the order the sailors' figures pick them */
  static List<String> charIdsList() { ready(); return charIds; }
  static final class F { String key; double w, h, ax, ay, hx, hy, wang, t = -1, wx; boolean grip; }   // t: the time (0..1) of an attack frame when the frames are not evenly spaced
  /** the frames of one character */
  static final class Set { Map<String, F> frames = new HashMap<>(); Map<String, Integer> counts = new HashMap<>(); Map<String, double[]> tm = new HashMap<>(); double rigHeight = 338; }
  static Set cap = new Set(); static Map<String, Set> chars = new LinkedHashMap<>(); static List<String> charIds = new ArrayList<>();
  static double height = 174; static boolean tried; static Map<String, double[]> heads = new HashMap<>();
  static synchronized boolean ready() {
    if (!tried) { tried = true;
      try { com.badlogic.gdx.utils.JsonValue j = new com.badlogic.gdx.utils.JsonReader().parse(Art.text("captain/captain.json")); height = j.getDouble("height", 174);
        for (com.badlogic.gdx.utils.JsonValue it = j.get("frames").child; it != null; it = it.next) cap.frames.put(it.name, frame("cap:" + it.name, it));
        if (j.has("rig")) { cap.rigHeight = j.get("rig").getDouble("height", 338); for (com.badlogic.gdx.utils.JsonValue it = j.get("rig").get("counts").child; it != null; it = it.next) cap.counts.put(it.name, it.asInt()); }
      } catch (RuntimeException e) { cap.frames.clear(); }
      try { com.badlogic.gdx.utils.JsonValue j = new com.badlogic.gdx.utils.JsonReader().parse(Art.text("chars/chars.json")); Map<String, Integer> cn = new HashMap<>();
        for (com.badlogic.gdx.utils.JsonValue it = j.get("counts").child; it != null; it = it.next) cn.put(it.name, it.asInt());
        for (com.badlogic.gdx.utils.JsonValue ch = j.get("chars").child; ch != null; ch = ch.next) { Set s = new Set(); s.rigHeight = ch.getDouble("height", 169); s.counts = cn;
          for (com.badlogic.gdx.utils.JsonValue it = ch.get("frames").child; it != null; it = it.next) s.frames.put(it.name, frame("chr:" + ch.name + "/" + it.name, it)); chars.put(ch.name, s); charIds.add(ch.name); }
      } catch (RuntimeException e) { chars.clear(); charIds.clear(); }
      try { for (com.badlogic.gdx.utils.JsonValue ch = new com.badlogic.gdx.utils.JsonReader().parse(Art.text("chars/heads.json")).child; ch != null; ch = ch.next) for (com.badlogic.gdx.utils.JsonValue it = ch.child; it != null; it = it.next) heads.put("chr:" + ch.name + "/" + it.name, it.asDoubleArray()); } catch (RuntimeException e) { heads.clear(); } }
    return cap.frames.containsKey("walk0") || cap.frames.containsKey("walk_00");
  }
  static F frame(String key, com.badlogic.gdx.utils.JsonValue it) { F f = new F(); f.key = key; f.w = it.getDouble("w"); f.h = it.getDouble("h"); f.ax = it.getDouble("ax"); f.ay = it.getDouble("ay"); f.hx = it.getDouble("hx"); f.hy = it.getDouble("hy"); f.wang = it.getDouble("wang"); f.grip = it.getInt("grip", 0) != 0 || key.startsWith("crawlrat_"); f.t = it.getDouble("t", -1); f.wx = it.getDouble("wx", 0); return f; }

  /** frame of a baked action: cycle position q (wraps) or attack / jump progress */
  /** tool jobs (ram, worm, swab, shovel, ...) were baked with both hands on the tool: baked as t_<name>; any sailor uses them */
  /** tests: a fixed clock for the baked clips (NaN = real time) */
  public static double CLOCK = Double.NaN; static double now() { return Double.isNaN(CLOCK) ? System.nanoTime() * 1e-9 : CLOCK; }
  static String al(Set s, String n) { return s.counts.containsKey(n) ? n : s.counts.containsKey("t_" + n) ? "t_" + n : n; }
  static String cyc(Set s, String n, double q) { n = al(s, n); int k = s.counts.get(n); q -= Math.floor(q); return n + "_" + String.format("%02d", Math.min(k - 1, (int) (q * k))); }
  /** the frame times of an attack baked with uneven spacing (more frames where it moves fast), or null when they are evenly spaced */
  static double[] times(Set s, String n) {
    double[] a = s.tm.get(n); if (a != null) return a.length == 0 ? null : a; Integer k = s.counts.get(n); boolean ok = k != null && k > 1; a = new double[ok ? k : 0];
    for (int i = 0; ok && i < k; i++) { F f = s.frames.get(n + "_" + String.format("%02d", i)); if (f == null || f.t < 0) ok = false; else a[i] = f.t; }
    if (!ok) a = new double[0]; s.tm.put(n, a); return ok ? a : null;
  }
  static String prog(Set s, String n, double u) {
    n = al(s, n); int k = s.counts.get(n); double[] t = times(s, n);
    if (t == null) return n + "_" + String.format("%02d", Math.max(0, Math.min(k - 1, (int) (u * k))));
    int b = 0; for (int i = 1; i < k; i++) if (Math.abs(t[i] - u) < Math.abs(t[b] - u)) b = i;   // the frame nearest in time
    return n + "_" + String.format("%02d", b);
  }
  /** a gun step: the special gun's own clip ("rodman_ram") when the bake has it, else the general one ("ram"), else the named fallback clip, else null (procedural pose) */
  static String step(Set s, Crew c, String stage, double clock, double dur, String fallback) {
    String k = c.gunKey; if (k != null && has(s, k + "_" + stage)) return cyc(s, k + "_" + stage, clock / dur);
    if (has(s, stage)) return cyc(s, stage, clock / dur); return fallback != null && has(s, fallback) ? cyc(s, fallback, clock / dur) : null;
  }
  static boolean has(Set s, String n) { n = al(s, n); return s.counts.containsKey(n) && s.frames.containsKey(n + "_00"); }
  /** the pose for what he is doing, from the baked rig frames; null when this set has none for it (dead, ...) */
  /** two-handed swords have their own baked frames (t_ prefix: both hands on the grip, far hand on the second grip); anything without one falls back to the one-handed frame */
  static Map<String, int[]> SKIN; static int[] skinOf(Crew c) {
    if (SKIN == null) { SKIN = new HashMap<>(); try { for (com.badlogic.gdx.utils.JsonValue it = new com.badlogic.gdx.utils.JsonReader().parse(Art.text("chars/skin.json")).child; it != null; it = it.next) SKIN.put(it.name, new int[] { it.getInt(0), it.getInt(1), it.getInt(2) }); } catch (RuntimeException e) { } }
    int[] r = charIds.isEmpty() ? null : SKIN.get(charIds.get(Math.floorMod(c.fig, charIds.size()))); return r != null ? r : new int[] { 150, 108, 82 };
  }
  static final String[] AIM1 = { "guard", "thrust", "slash", "overhead", "backhand", "rising", "pommel" }, AIM2 = { "t_guard", "t_guardO", "t_thrust", "t_slash", "t_rising", "t_backhand", "t_pommel", "t_finisher" };
  /** a fighter whose arm follows the mouse: of all the painted attack and guard frames, the one whose hand and blade are nearest to where the arm wants them */
  static String aimPick(Set s, Crew c) {
    double[] d = c.aimDesired(); Weapon w = c.wield(); boolean two = w != null && w.hands == 2; double sc = Nav.CREW_PX / s.rigHeight; final int K = 3; String[] kn = new String[K]; double[] ke = new double[K]; java.util.Arrays.fill(ke, 1e18);
    for (String fam : two ? AIM2 : AIM1) { if (!has(s, fam)) continue; int n = s.counts.get(fam);
      for (int i = 0; i < n; i++) { String nm = fam + "_" + String.format("%02d", i); F f = s.frames.get(nm); if (f == null) continue;
        double hx = (f.hx - f.ax) * sc, hy = (f.hy - f.ay) * sc, da = Math.toRadians(f.wang - d[2]); da = Math.atan2(Math.sin(da), Math.cos(da));
        double e = (hx - d[0]) * (hx - d[0]) + (hy - d[1]) * (hy - d[1]) + 100 * da * da;
        for (int k = 0; k < K; k++) if (e < ke[k]) { for (int m = K - 1; m > k; m--) { ke[m] = ke[m - 1]; kn[m] = kn[m - 1]; } ke[k] = e; kn[k] = nm; break; } } }
    if (kn[0] == null) return null;
    // the painted poses are sparse: the nearest few are mixed, each by how close it is (a weight that falls to nothing at the K-th, so the mix never jumps when the set changes)
    double[] wt = new double[K]; double sum = 0, e3 = ke[K - 1] >= 1e17 ? 1e17 : ke[K - 1]; for (int k = 0; k < K; k++) { if (kn[k] == null) continue; wt[k] = e3 >= 1e17 && k > 0 ? 0 : Math.max(0, 1 / (ke[k] + 4) - (e3 >= 1e17 ? 0 : 1 / (e3 + 4))); sum += wt[k]; }
    if (sum <= 1e-12) { wt[0] = 1; sum = 1; } c.mixN = kn; c.mixW = wt; for (int k = 0; k < K; k++) wt[k] /= sum;
    return kn[0];
  }
  static String rigPick(Set s, Crew c) {
    if (c.swordLiveNow()) { String n = aimPick(s, c); if (n != null) return n; }
    String r = rigPick1(s, c); if (r == null || c.main == null || !c.main.family.equals("twohand")) return r;
    boolean ochs = c.main.id.startsWith("longsword"); String t = (ochs && r.startsWith("guard_") ? "t_guardO_" + r.substring(6) : "t_" + r);
    return s.frames.containsKey(t) ? t : r;
  }
  /** tests: the frame a sailor would be drawn with now (null: none, the fallback takes over) */
  public static String debugPick(Crew c) { if (!ready() || charIds.isEmpty()) return null; return rigPick(chars.get(charIds.get(Math.floorMod(c.fig, charIds.size()))), c); }
  static String rigPick1(Set s, Crew c) {
    int a = c.sAct(); double ph = c.sPhase(), clock = now();
    switch (a) {
      case CrewAnim.A_WALK: case CrewAnim.A_RUN: case CrewAnim.A_STAIR: {
        // one stride cycle = 2*PI of phase; a run cycle covers more ground, so it plays slower per unit of phase (0.70 = game ground per cycle / the baked run stride)
        boolean run = a == CrewAnim.A_RUN && has(s, "run");
        if (!has(s, "walk")) return null;
        return cyc(s, run ? "run" : "walk", ph / (2 * Math.PI) * (run ? 0.70 : 1)); }
      case CrewAnim.A_IDLE: return has(s, "idle") ? cyc(s, "idle", clock / 2.99) : null;
      case CrewAnim.A_SIT: return has(s, "sit") ? cyc(s, "sit", clock / 5.0) : (has(s, "idle") ? cyc(s, "idle", clock / 2.99) : null);
      case CrewAnim.A_GUARD: return has(s, "guard") ? cyc(s, "guard", clock / 3.7) : null;
      case CrewAnim.A_BLOCK: return has(s, "block") ? prog(s, "block", Math.min(1, c.sBlockAge() / 0.35)) : null;
      case CrewAnim.A_HIT: return has(s, "hit") ? prog(s, "hit", Math.min(1, c.sHitAge() / 0.45)) : null;
      case CrewAnim.A_JUMP: { if (!has(s, "air")) return null; double t = (Math.max(-Crew.JUMP_V, Math.min(450, c.sVy())) + Crew.JUMP_V) / (450 + Crew.JUMP_V); int k = s.counts.get("air"); return "air_" + String.format("%02d", Math.max(0, Math.min(k - 1, (int) Math.round(t * (k - 1))))); }
      case CrewAnim.A_CLIMB: return has(s, "climb") ? cyc(s, "climb", ph / (2 * Math.PI)) : null;
      case CrewAnim.A_CRAWL: return has(s, "crawl") ? cyc(s, "crawl", ph / (2 * Math.PI)) : null;
      case CrewAnim.A_CRAWLR: return has(s, "crawlrat") ? cyc(s, "crawlrat", ph / (2 * Math.PI)) : null;
      case CrewAnim.A_HANG: return has(s, "hang") ? cyc(s, "hang", ph / (2 * Math.PI)) : null;
      // the crew jobs, baked from the Animator ("Plays as" grab / carry / haul / load / fire / cook / chop); until a bake exists the procedural pose is used
      case CrewAnim.A_CARRY: return has(s, "carry") ? cyc(s, "carry", ph / (2 * Math.PI)) : null;
      case CrewAnim.A_HAUL: return has(s, "haul") ? cyc(s, "haul", ph / (2 * Math.PI)) : null;
      case CrewAnim.A_GRAB: return has(s, "grab") ? cyc(s, "grab", clock / 1.2) : null;
      case CrewAnim.A_HOLD: return step(s, c, "hold", clock, 2.4, "grab");
      case CrewAnim.A_LIFT: return step(s, c, "lift", clock, 1.0, "grab");
      case CrewAnim.A_SLING: return step(s, c, "crane_sling", clock, 1.8, "grab");      // the shell crane's three duties (baked from tools/rig/anims/crane_v1.json)
      case CrewAnim.A_SHOVEL: return step(s, c, "shovel", clock, 1.3, null);        // shovelling the Tsar's stones in (procedural until a clip is baked)
      case CrewAnim.A_CRANK: return step(s, c, "crane_crank", clock, 1.2, "load");
      case CrewAnim.A_PULL: return step(s, c, "crane_pull", clock, 1.8, "haul");
      case CrewAnim.A_WORM: return step(s, c, "worm", clock, 1.4, "load");
      case CrewAnim.A_SWAB: return step(s, c, "swab", clock, 1.3, "load");
      case CrewAnim.A_VENT: return step(s, c, "vent", clock, 1.0, null);
      case CrewAnim.A_POWDER: return step(s, c, "powder", clock, 1.1, "load");
      case CrewAnim.A_RAM: return step(s, c, "ram", clock, 1.3, "load");
      case CrewAnim.A_LOAD: return step(s, c, "ram", clock, 1.4, "load");
      case CrewAnim.A_WAD: return step(s, c, "wad", clock, 1.1, "load");
      case CrewAnim.A_PRICK: return step(s, c, "prick", clock, 0.8, null);
      case CrewAnim.A_PRIME: return step(s, c, "prime", clock, 1.3, null);
      case CrewAnim.A_COVER: return step(s, c, "cover", clock, 0.7, null);
      case CrewAnim.A_AIM: { String st = "aim" + Math.min(c.gunRole, 2), k = c.gunKey; if (k != null) { if (has(s, k + "_" + st)) return cyc(s, k + "_" + st, clock / 1.4); if (has(s, k + "_aim")) return cyc(s, k + "_aim", clock / 1.4); } return has(s, st) ? cyc(s, st, clock / 1.4) : step(s, c, "aim", clock, 1.4, null); }
      case CrewAnim.A_FIRE: return step(s, c, "fire", clock, 1.7, null);
      case CrewAnim.A_GETUP: return has(s, "getup") ? prog(s, "getup", c.sU()) : null;
      case CrewAnim.A_RELOAD: { String k = c.mode == Crew.M_PLUG ? "plug" : c.mode == Crew.M_KEG ? "carry" : c.mode == Crew.M_FIRE ? "shovel" : "reload";
        if (!has(s, k)) return null; return k.equals("carry") ? cyc(s, k, clock / 0.9) : cyc(s, k, clock / (k.equals("plug") ? 0.7 : k.equals("shovel") ? 1.3 : 1.6)); }
      case CrewAnim.A_COOK: return has(s, "cook") ? cyc(s, "cook", clock / 1.6) : null;
      case CrewAnim.A_CHOP: return has(s, "chop") ? cyc(s, "chop", clock / 1.0) : null;
      case CrewAnim.A_ATTACK: {
        String n = c.sAtk(), k = n.contains("finisher") ? "finisher" : n.contains("overhead") ? "overhead" : n.contains("thrust") ? "thrust" : n.contains("backhand") ? "backhand" : n.contains("rising") ? "rising" : n.contains("pommel") ? "pommel" : "slash";
        if (k.equals("finisher")) k = has(s, "t_finisher") ? "t_finisher" : "thrust";
        return has(s, k) ? prog(s, k, c.sU()) : null; }
      default: return null;
    }
  }
  /** the captain's pose: the rig frames, else the older painted poses */
  static String pickCaptain(Crew c) {
    String rp = rigPick(cap, c); if (rp != null) return rp;
    int a = c.sAct(); double ph = c.sPhase(), s = Math.sin(ph);
    switch (a) {
      case CrewAnim.A_WALK: case CrewAnim.A_RUN: case CrewAnim.A_STAIR: return s >= 0 ? "walk0" : "walk1";
      case CrewAnim.A_JUMP: return c.sVy() < 0 ? "jump0" : "jump1";
      case CrewAnim.A_CLIMB: return s >= 0 ? "jump0" : "jump1";
      case CrewAnim.A_HANG: return "jump0";
      case CrewAnim.A_HIT: case CrewAnim.A_GUARD: case CrewAnim.A_BLOCK: return "lf1";
      case CrewAnim.A_ATTACK: {
        String n = c.sAtk(); double u = c.sU();
        if (n.contains("overhead")) return u < 0.4 ? "sd0" : "sd1";
        if (n.contains("thrust")) return u < 0.25 ? "lf1" : u < 0.6 ? "th0" : "th1";
        if (n.contains("backhand")) return u < 0.4 ? "su1" : "sd1";
        if (n.contains("rising")) return u < 0.4 ? "su0" : "su1";
        if (n.contains("pommel")) return u < 0.35 ? "lf1" : "th0";
        return u < 0.4 ? "lf0" : "lf1"; }
      case CrewAnim.A_DEAD: return null;
      default: return "walk0";
    }
  }
  /** the captain. W = the figure's matrix (feet at the origin, x forward, y down); false when he has no frame for this now (the puppet draws him) */
  public static boolean draw(Painter dr, double[] W, Crew c, CrewRig.Look lk) {
    if (!ready()) return false; String n = pickCaptain(c); if (n == null) n = fallback(cap, c); if (n == null) return false; F f = cap.frames.get(n); if (f == null) return false;
    return put(dr, W, c, lk, f, n.indexOf('_') > 0 ? cap.rigHeight : height, 1.12);
  }
  /** a crew character: figure id -> one of the character rigs (the sailor keeps its own look from the sheet); false = the puppet draws it */
  /** a job with no baked frames yet: the walking cycle while he moves, else the idle one (never invisible) */
  static String fallback(Set s, Crew c) {
    int a = c.sAct(); boolean mv = a == CrewAnim.A_WALK || a == CrewAnim.A_RUN || a == CrewAnim.A_STAIR || a == CrewAnim.A_CARRY || a == CrewAnim.A_HAUL;
    if (mv && has(s, "walk")) return cyc(s, "walk", c.sPhase() / (2 * Math.PI)); return has(s, "idle") ? cyc(s, "idle", now() / 2.99) : null;
  }
  /** a sailor in the water (only the head and chest show above the waves): the treading-water cycle */
  public static boolean drawSwimmer(Painter dr, double[] W, CrewRig.Look lk, Crew c) {
    if (!ready() || charIds.isEmpty()) return false; Set s = chars.get(charIds.get(Math.floorMod(c.fig, charIds.size())));
    double clock = now() + c.fig * 0.37; String n = has(s, "swim") ? cyc(s, "swim", clock / 1.6) : has(s, "idle") ? "idle_00" : null; if (n == null) return false;
    F f = s.frames.get(n); return f != null && putB(dr, W, null, 0, lk, f, s.rigHeight, 1.0, null);
  }
  public static boolean drawCrew(Painter dr, double[] W, Crew c, CrewRig.Look lk) {
    if (!ready() || charIds.isEmpty()) return false; Set s = chars.get(charIds.get(Math.floorMod(c.fig, charIds.size()))); String n = rigPick(s, c); if (n == null) n = fallback(s, c); if (n == null) return false; F f = s.frames.get(n); if (f == null) return false;
    return put(dr, W, c, lk, f, s.rigHeight, 1.0);
  }
  /** test / tool hook: draw one named frame of a character (id null = the captain) with its feet at W's origin */
  public static boolean drawFrame(Painter dr, double[] W, CrewRig.Look lk, String id, String frame) {
    if (!ready()) return false; Set s = id == null ? cap : chars.get(id); if (s == null) return false; F f = s.frames.get(frame); if (f == null) return false;
    return put(dr, W, null, lk, f, s.rigHeight, id == null ? 1.12 : 1.0);
  }
  /** the captain on a harbour street: feet at (x, y), `scale` px per world unit, facing left or right, walking / running / standing; blend = one holder per walker. False when the painted frames are not there. */
  public static boolean walker(Painter dr, double x, double y, double scale, boolean left, boolean moving, boolean run, double phase, double clock, Object[] blend, double dt, CrewRig.Look lk) { return walker(dr, x, y, scale, left, moving, run, phase, clock, blend, dt, lk, null); }
  public static boolean walker(Painter dr, double x, double y, double scale, boolean left, boolean moving, boolean run, double phase, double clock, Object[] blend, double dt, CrewRig.Look lk, Ground g) {
    if (!ready()) return false; String fam = moving ? (run && has(cap, "run") ? "run" : "walk") : "idle"; if (!has(cap, fam)) fam = has(cap, "idle") ? "idle" : "walk"; if (!has(cap, fam)) return false;
    double q = moving ? phase / (2 * Math.PI) * (fam.equals("run") ? 0.70 : 1) : clock / 2.99; String n = cyc(cap, fam, q);
    Set s = cap; double big = 1.12; if (lk.charId >= 0 && !charIds.isEmpty()) { s = chars.get(charIds.get(lk.charId % charIds.size())); big = 1.0; fam = moving ? (run && has(s, "run") ? "run" : "walk") : "idle"; if (!has(s, fam)) return false; q = moving ? phase / (2 * Math.PI) * (fam.equals("run") ? 0.70 : 1) : clock / 2.99; n = cyc(s, fam, q); }
    F f = s.frames.get(n); if (f == null) return false; if (blend[0] == null) blend[0] = new Blend();
    return putB(dr, new double[] { left ? -scale : scale, 0, 0, scale, x, y }, (Blend) blend[0], dt, lk, f, s.rigHeight, big, g);
  }
  public static List<String> charIds() { ready(); return charIds; }
  /** Changing from one clip to another (walk to attack, attack to idle) would jump between two unrelated poses. The old picture stays and the new one fades in over it (and the sword slides from the old grip to the new), so a change takes about a tenth of a second instead of one frame. One Blend per figure. */
  public static final class Blend { String fam; F cur, prev; double left, dur; long last; double[] prevHand; double prevWang; double[] curHand; double curWang; }
  public static double FADE = 0;
  static String fam(String key) { int u = key.lastIndexOf('_'); return u > 0 && u + 1 < key.length() && Character.isDigit(key.charAt(u + 1)) ? key.substring(0, u) : key; }
  static boolean put(Painter dr, double[] W, Crew c, CrewRig.Look lk, F f, double h, double big) {
    LEGF = null; if (c != null && c.swordLiveNow() && (c.sAct() == CrewAnim.A_WALK || c.sAct() == CrewAnim.A_RUN)) { Set ss = setOf(f); if (ss != null && has(ss, "walk")) { LEGF = ss.frames.get(cyc(ss, "walk", c.sPhase() / (2 * Math.PI))); LEGCUT = -0.47 * Nav.CREW_PX * big; } }
    if (FightPuppet.ON && c != null && c.swordLiveNow() && lk.prop == null && FightPuppet.draw(dr, W, c, lk, f, big)) return true;
    try { return put0(dr, W, c, lk, f, h, big); } finally { LEGF = null; }
  }
  static Set setOf(F f) { String k = f.key, nm = k.substring(Math.max(k.indexOf('/'), k.indexOf(':')) + 1); for (Set s : allSets()) { F x = s.frames.get(nm); if (x == f) return s; } return null; }
  static boolean put0(Painter dr, double[] W, Crew c, CrewRig.Look lk, F f, double h, double big) {
    if (c != null && c.mixN != null && c.swordLiveNow() && f.key.startsWith("chr:") | f.key.startsWith("cap:")) { boolean ok = putMix(dr, W, c, lk, f, h, big); c.mixN = null; if (ok) return true; }
    Blend b = null; if (c != null) { if (c.blend == null) c.blend = new Blend(); b = (Blend) c.blend; }
    double dt = 0; if (b != null) { long now = System.nanoTime(); dt = b.last == 0 ? 0 : Math.min(0.05, (now - b.last) / 1e9); b.last = now; }
    return putB(dr, W, b, dt, lk, f, h, big, groundOf(c));
  }
  /** one frame as a picture, its legs bent onto the ground: a mesh of small cells whose lower part (from the hip down) follows `g` so the front foot stands on the rise and the back foot on the fall */
  /** footwork: while a fencer steps, the legs are the walking cycle's (from the hip down) and the body is his fighting pose: set for the time of one draw */
  static F LEGF; static double LEGCUT;
  /** the rows of a picture above (legs = false) or below (legs = true) the line `cut` (feet at 0, up is negative): thin strips, each drawn as a quad */
  static void rows(Painter dr, double[] W, F f, double fax, double fay, double sc, double alpha, Ground g, double[] M, CrewRig.Look lk, double cut, boolean legs, double hip) {
    int NY = 48; double band = 0.04 * Nav.CREW_PX * 1.0; for (int j = 0; j < NY; j++) { double v0 = f.h * j / NY, v1 = f.h * (j + 1) / NY, lyc = ((v0 + v1) / 2 - fay) * sc, al = alpha;
      if (legs) { if (lyc < cut) continue; } else { if (lyc >= cut) continue; }      // the legs run up a little past the line and the body fades out over them: no hard seam at the waist
      if (g == null) { dr.tex(new double[][] { ap(M, 0, v0), ap(M, f.w, v0), ap(M, f.w, v1), ap(M, 0, v1) }, f.key, lk.tr, lk.tg, lk.tb, al, M); continue; }
      double[] A = pt(W, f, fax, fay, sc, g, hip, 0, v0), B = pt(W, f, fax, fay, sc, g, hip, f.w, v0), C = pt(W, f, fax, fay, sc, g, hip, f.w, v1), D = pt(W, f, fax, fay, sc, g, hip, 0, v1);
      double du = f.w, dv = v1 - v0, ma = (B[0] - A[0]) / du, mb = (B[1] - A[1]) / du, mc = (D[0] - A[0]) / dv, md = (D[1] - A[1]) / dv; double[] m = { ma, mb, mc, md, A[0] - mc * v0, A[1] - md * v0 };
      dr.tex(new double[][] { A, B, C, D }, f.key, lk.tr, lk.tg, lk.tb, al, m); }
  }
  static void picture(Painter dr, double[] W, F f, double fax, double fay, double sc, double big, CrewRig.Look lk, double alpha, Ground g, double[] M) {
    if (LEGF != null && f != LEGF) { double hip = -0.52 * Nav.CREW_PX * big; F lf = LEGF; double[] LM = CrewRig.mul(W, CrewRig.mul(CrewRig.T(-lf.ax * sc + (f.wx - lf.wx) * sc, -lf.ay * sc), CrewRig.S(sc, sc)));      // the legs are moved sideways so that their waist sits under the body's
      rows(dr, W, lf, lf.ax, lf.ay, sc, alpha, g, LM, lk, LEGCUT, true, hip); rows(dr, W, f, fax, fay, sc, alpha, g, M, lk, LEGCUT, false, hip); return; }
    double a0 = Math.abs(g == null ? 0 : g.off(-40)), a1 = Math.abs(g == null ? 0 : g.off(40));
    if (g == null || a0 + a1 < 1) { dr.tex(new double[][] { ap(M, 0, 0), ap(M, f.w, 0), ap(M, f.w, f.h), ap(M, 0, f.h) }, f.key, lk.tr, lk.tg, lk.tb, alpha, M); return; }
    int NX = 10, NY = 8; double figH = Nav.CREW_PX * big, hip = -0.52 * figH;
    for (int j = 0; j < NY; j++) for (int i = 0; i < NX; i++) {
      double u0 = f.w * i / NX, u1 = f.w * (i + 1) / NX, v0 = f.h * j / NY, v1 = f.h * (j + 1) / NY;
      double[] A = pt(W, f, fax, fay, sc, g, hip, u0, v0), B = pt(W, f, fax, fay, sc, g, hip, u1, v0), C = pt(W, f, fax, fay, sc, g, hip, u1, v1), D = pt(W, f, fax, fay, sc, g, hip, u0, v1);
      double du = u1 - u0, dv = v1 - v0, ma = (B[0] - A[0]) / du, mb = (B[1] - A[1]) / du, mc = (D[0] - A[0]) / dv, md = (D[1] - A[1]) / dv;
      double[] m = { ma, mb, mc, md, A[0] - ma * u0 - mc * v0, A[1] - mb * u0 - md * v0 };
      dr.tex(new double[][] { A, B, C, D }, f.key, lk.tr, lk.tg, lk.tb, alpha, m);
    }
  }
  static double[] pt(double[] W, F f, double fax, double fay, double sc, Ground g, double hip, double u, double v) {
    double lx = (u - fax) * sc, ly = (v - fay) * sc, w = ly >= 0 ? 1 : ly <= hip ? 0 : (ly - hip) / -hip; w = w * w * (3 - 2 * w);
    return ap(W, lx, ly + g.off(lx) * w);
  }
  static boolean putB(Painter dr, double[] W, Blend b, double dt, CrewRig.Look lk, F f, double h, double big) { return putB(dr, W, b, dt, lk, f, h, big, null); }
  static boolean putB(Painter dr, double[] W, Blend b, double dt, CrewRig.Look lk, F f, double h, double big, Ground g) {
    double sc = Nav.CREW_PX * big / h;
    double fax = f.ax, fay = f.ay; if (f.grip) { fax = f.hx; fay = f.hy + Crew.HAND_UP / sc; }   // hanging / climbing: the hands are on the rope, the feet dangle below
    double[] hand = { (f.hx - fax) * sc, (f.hy - fay) * sc }; double wang = Double.isNaN(lk.wangDeg) ? f.wang : lk.wangDeg;
    double u = 1;
    if (b != null) {
      String fm = fam(f.key);
      if (FADE > 0 && b.fam != null && !fm.equals(b.fam) && b.cur != null) { b.prev = b.cur; b.prevHand = b.curHand; b.prevWang = b.curWang; b.dur = FADE; b.left = FADE; }
      b.fam = fm; b.cur = f; b.curHand = hand; b.curWang = wang;
      if (b.left > 0 && b.prev != null) { b.left -= dt; if (b.left > 0) { u = 1 - b.left / b.dur; u = u * u * (3 - 2 * u); } else b.prev = null; }
    }
    if (u < 1 && b != null && b.prev != null) {
      F p = b.prev; double psc = sc * 1.0, pfax = p.ax, pfay = p.ay; if (p.grip) { pfax = p.hx; pfay = p.hy + Crew.HAND_UP / psc; }
      double[] PM = CrewRig.mul(W, CrewRig.mul(CrewRig.T(-pfax * psc, -pfay * psc), CrewRig.S(psc, psc)));
      picture(dr, W, p, pfax, pfay, psc, big, lk, lk.alpha, g, PM);
      hand = new double[] { b.prevHand[0] + (hand[0] - b.prevHand[0]) * u, b.prevHand[1] + (hand[1] - b.prevHand[1]) * u }; wang = b.prevWang + (wang - b.prevWang) * u;
    }
    boolean propBehind = lk.prop != null && Carriage.has(lk.prop);   // a held tool goes behind the body: the near hand and arm are drawn over the shaft, so it reads as gripped and never cuts across the face
    if (propBehind) CrewRig.prop(dr, W, hand, Math.toRadians(wang), lk);
    double[] M = CrewRig.mul(W, CrewRig.mul(CrewRig.T(-fax * sc, -fay * sc), CrewRig.S(sc, sc)));
    picture(dr, W, f, fax, fay, sc, big, lk, lk.alpha * u, g, M);
    if ((lk.hat != 0 || lk.beard != 0) && lk.charId >= 0) { double[] hd = heads.get(f.key); if (hd != null) Gear.draw(dr, M, hd, lk, lk.alpha * u); }
    lk.handOut = hand;
    if (propBehind) { }
    else if (lk.main != null) { lk.anchor = -1; CrewRig.weapon(dr, W, hand, Math.toRadians(wang), 0, lk); }
    return true;
  }
  /** a fighter with his sword live: the picture is a mix of the nearest painted poses (and so are the hand and the blade's pivot), so the body glides with the mouse instead of stepping from pose to pose */
  static boolean putMix(Painter dr, double[] W, Crew c, CrewRig.Look lk, F f0, double h, double big) {
    String[] mn = c.mixN; double[] mw = c.mixW; String pre = f0.key.substring(0, f0.key.lastIndexOf('_') > 0 ? f0.key.lastIndexOf('_') : f0.key.length()); int ix = f0.key.indexOf(':'), sl = f0.key.indexOf('/'); String base = f0.key.substring(0, sl > 0 ? sl + 1 : ix + 1);
    double sc = Nav.CREW_PX * big / h; int n = 0; F[] fr = new F[mn.length]; double[] w = new double[mn.length];
    for (int k = 0; k < mn.length; k++) { if (mn[k] == null || mw[k] <= 1e-4) continue; F f = null; for (Set s : allSets()) { f = s.frames.get(mn[k]); if (f != null && f.key.equals(base + mn[k])) break; f = null; } if (f == null) continue; fr[n] = f; w[n] = mw[k]; n++; }
    if (n <= 1) return false;
    double hx = 0, hy = 0, sx = 0, sy = 0, ws = 0; for (int k = 0; k < n; k++) { F f = fr[k]; hx += w[k] * (f.hx - f.ax) * sc; hy += w[k] * (f.hy - f.ay) * sc; double a = Math.toRadians(f.wang); sx += w[k] * Math.cos(a); sy += w[k] * Math.sin(a); ws += w[k]; }
    double[] hand = { hx / ws, hy / ws }; double wang = Math.toDegrees(Math.atan2(sy, sx)); if (!Double.isNaN(lk.wangDeg)) wang = lk.wangDeg;
    Integer[] ord = new Integer[n]; for (int k = 0; k < n; k++) ord[k] = k; java.util.Arrays.sort(ord, (a, b) -> Double.compare(w[a], w[b])); double cum = 0; Ground g = groundOf(c);
    F top0 = fr[ord[n - 1]]; double hxT = (top0.hx - top0.ax) * sc, hyT = (top0.hy - top0.ay) * sc, hxB = top0.ax, hyB = top0.ay;
    for (int q = 0; q < n; q++) { int k = ord[q]; F f = fr[k]; if (f != top0) continue;      // only poses that nearly agree are laid over one another: anything else would show as a second body
      cum += w[k]; double al = f == top0 && cum == w[k] ? 1 : w[k] / cum; double[] M = CrewRig.mul(W, CrewRig.mul(CrewRig.T(-f.ax * sc, -f.ay * sc), CrewRig.S(sc, sc))); picture(dr, W, f, f.ax, f.ay, sc, big, lk, lk.alpha * al, g, M); }
    F top = fr[ord[n - 1]]; double[] M = CrewRig.mul(W, CrewRig.mul(CrewRig.T(-top.ax * sc, -top.ay * sc), CrewRig.S(sc, sc))); double[] hd = heads.get(top.key); if ((lk.hat != 0 || lk.beard != 0) && lk.charId >= 0 && hd != null) Gear.draw(dr, M, hd, lk, lk.alpha);
    lk.handOut = hand; lk.anchor = -1; if (lk.main != null) CrewRig.weapon(dr, W, hand, Math.toRadians(wang), 0, lk); return true;
  }
  static java.util.List<Set> allSets() { java.util.ArrayList<Set> l = new java.util.ArrayList<>(chars.values()); l.add(cap); return l; }
  /** test hook: draw a frame through the blend with a given time step */
  public static boolean drawFrameBlend(Painter dr, double[] W, CrewRig.Look lk, String id, String frame, Object blendHolder[], double dt) {
    if (!ready()) return false; Set s = id == null ? cap : chars.get(id); if (s == null) return false; F f = s.frames.get(frame); if (f == null) return false;
    if (blendHolder[0] == null) blendHolder[0] = new Blend(); return putB(dr, W, (Blend) blendHolder[0], dt, lk, f, s.rigHeight, id == null ? 1.12 : 1.0);
  }
  static double[] ap(double[] m, double u, double v) { return new double[] { m[0] * u + m[2] * v + m[4], m[1] * u + m[3] * v + m[5] }; }
}
