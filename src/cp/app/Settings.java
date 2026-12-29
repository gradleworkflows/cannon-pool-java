package cp.app;

import com.badlogic.gdx.Input;
import cp.yard.Js;
import java.util.*;

/** The player's options and key bindings. Plain data (no libGDX needed to read it); the application loads and saves the JSON text. */
public final class Settings {
  // ---- video
  public static final String[] RES_NAMES = { "1280 x 720", "1600 x 900", "1920 x 1080", "Fullscreen" };
  public static final int[][] RES = { { 1280, 720 }, { 1600, 900 }, { 1920, 1080 }, { 0, 0 } };
  public int res = 0;
  public boolean smoothSea = true;                       // false = the original stepped bands (cheaper, for weak devices)
  public int sky = 0;                                    // 0 fancy, 1 mid, 2 simple (the skies are not made yet)
  public static final String[] SKY_NAMES = { "Fancy", "Mid", "Simple" };
  public int tod = 0;                                    // time of day a battle starts at: 0..4 (day, evening, morning, night, midnight), 5 = random
  public int wx = 0;                                     // the weather of an arena battle: 0 = automatic (the chart's danger in the campaign, fair in an arena), 1 = fair, 2..6 = storm level 1..5
  public static final String[] WX_NAMES = { "Automatic", "Fair", "1 Rain", "2 Lightning", "3 Big waves", "4 Heavy storm", "5 Tempest" };
  public boolean timeFlows = true;                       // the day moves on during a battle
  public int dayLen = 2;                                 // index into DAY_MINUTES: how long a whole day lasts in real minutes
  public static final double[] DAY_MINUTES = { 2, 4, 24, 16, 32 };
  public static final String[] TOD_NAMES = { "Day", "Evening", "Morning", "Night", "Midnight", "Random" };
  // ---- realism
  public boolean realPen = true, fracture = true;
  public boolean autoAim = true;                         // the crews pick their own targets and aim; off = they turn the barrels to the mouse, with errors by skill
  // ---- war
  public double fireMin = 0.10;                          // the power bar must reach this before a released shot fires (0..0.6)
  // ---- sensitivity (1 = as before)
  public double yardZoom = 1, yardPan = 1, seaZoom = 1, seaPan = 1, fightSens = 1;

  // ---- keys: action id -> libGDX key code
  public static final class Act { public final String id, label, group; public final int def; public final boolean letterOnly; Act(String id, String label, String group, int def, boolean letterOnly) { this.id = id; this.label = label; this.group = group; this.def = def; this.letterOnly = letterOnly; } }
  public static final Act[] ACTS = {
    new Act("sailL", "Sail left", "SAILING", Input.Keys.A, false), new Act("sailR", "Sail right", "SAILING", Input.Keys.D, false), new Act("furl", "Furl / set sails", "SAILING", Input.Keys.F, false), new Act("anchor", "Drop / heave anchor", "SAILING", Input.Keys.X, false), new Act("salvage", "Send the boat for the picked barrel / crate; with none picked, for men in the water; again to call it back", "SAILING", Input.Keys.B, false), new Act("battle", "Battle stations: run the guns out for a fight / pull them in (so they do not rust)", "SAILING", Input.Keys.O, false), new Act("bell", "Ring the ship's bell (the hour)", "SAILING", Input.Keys.N, false), new Act("bellFog", "Ring the fog signal", "SAILING", Input.Keys.V, false),
    new Act("walkL", "Walk left", "MOVEMENT", Input.Keys.A, false), new Act("walkR", "Walk right", "MOVEMENT", Input.Keys.D, false), new Act("walkUp", "Climb stairs / hatch (W + click: overhead)", "MOVEMENT", Input.Keys.W, false), new Act("walkDown", "Go down (S + click: thrust)", "MOVEMENT", Input.Keys.S, false), new Act("run", "Run", "MOVEMENT", Input.Keys.SHIFT_LEFT, false), new Act("jump", "Jump / let go / haul up (S + jump: grab low, or over the rail)", "MOVEMENT", Input.Keys.SPACE, false), new Act("helm", "Take / leave the helm", "MOVEMENT", Input.Keys.H, false),
    new Act("use", "Use (the chart table...)", "MOVEMENT", Input.Keys.G, false),
    new Act("fight", "Fight mode (the arm and blade follow the mouse)", "MOVEMENT", Input.Keys.Z, false),
    new Act("grip", "Change grip in fight mode (normal / half-sword / reversed)", "MOVEMENT", Input.Keys.TAB, false),
    new Act("atk0", "Overhead cut", "ATTACKS", Input.Keys.Q, false), new Act("atk1", "Slash", "ATTACKS", Input.Keys.E, false), new Act("atk2", "Thrust", "ATTACKS", Input.Keys.R, false), new Act("atk3", "Backhand cut", "ATTACKS", Input.Keys.T, false), new Act("atk4", "Rising cut", "ATTACKS", Input.Keys.F, false), new Act("atk5", "Pommel strike", "ATTACKS", Input.Keys.C, false),
    new Act("zoomIn", "Zoom in", "CAMERA", Input.Keys.E, false), new Act("zoomOut", "Zoom out", "CAMERA", Input.Keys.Q, false),
    new Act("panL", "Pan left", "CAMERA", Input.Keys.J, false), new Act("panR", "Pan right", "CAMERA", Input.Keys.L, false), new Act("panU", "Pan up", "CAMERA", Input.Keys.I, false), new Act("panD", "Pan down", "CAMERA", Input.Keys.K, false),
    new Act("recentre", "Recentre camera", "CAMERA", Input.Keys.HOME, false), new Act("flag", "Raise the next flag (the colours the ships take you for)", "SAILING", Input.Keys.Y, false), new Act("gunSel", "Select guns (at the helm: click guns, press again to set)", "SAILING", Input.Keys.C, false), new Act("restart", "Restart", "CAMERA", Input.Keys.R, false),
    new Act("hideGui", "Hide / show interface", "CAMERA", Input.Keys.F1, false),
    new Act("ammo1", "Ammo slot 1", "AMMO", Input.Keys.NUM_1, false), new Act("ammo2", "Ammo slot 2", "AMMO", Input.Keys.NUM_2, false), new Act("ammo3", "Ammo slot 3", "AMMO", Input.Keys.NUM_3, false), new Act("ammo4", "Ammo slot 4", "AMMO", Input.Keys.NUM_4, false), new Act("ammo5", "Ammo slot 5", "AMMO", Input.Keys.NUM_5, false),
    new Act("ammo6", "Ammo slot 6", "AMMO", Input.Keys.NUM_6, false), new Act("ammo7", "Ammo slot 7", "AMMO", Input.Keys.NUM_7, false), new Act("ammo8", "Ammo slot 8", "AMMO", Input.Keys.NUM_8, false), new Act("ammo9", "Ammo slot 9", "AMMO", Input.Keys.NUM_9, false), new Act("ammo10", "Ammo slot 10", "AMMO", Input.Keys.NUM_0, false),
    new Act("yUndo", "Undo", "SHIPYARD", Input.Keys.U, true), new Act("yDup", "Duplicate", "SHIPYARD", Input.Keys.D, true), new Act("yFit", "Fit ship in view", "SHIPYARD", Input.Keys.H, true), new Act("yMulti", "Multi-select on / off", "SHIPYARD", Input.Keys.M, true) };
  /** the keys work in separate worlds, so the same key may do one thing at the helm and another on foot: 0 = the ship (sailing, camera, ammo), 1 = on foot (the captain), 2 = the shipyard */
  public static int world(Act a) { return a.group.equals("SHIPYARD") ? 2 : a.group.equals("MOVEMENT") || a.group.equals("ATTACKS") ? 1 : 0; }
  public static final String[] WORLDS = { "At the helm (the ship)", "On foot (the captain)" };
  public final HashMap<String, Integer> keys = new HashMap<>();
  public Settings() { resetKeys(); }
  /** is this key one of the captain's own (so the ship's action on the same key is switched off while he walks) */
  public boolean footKey(int k) { for (Act a : ACTS) if (world(a) == 1 && key(a.id) == k) return true; return false; }
  public void resetKeys() { keys.clear(); for (Act a : ACTS) keys.put(a.id, a.def); }
  public int key(String id) { Integer k = keys.get(id); return k == null ? -1 : k; }
  /** the upper-case letter the shipyard's keyboard code uses for a shipyard action */
  public char yardChar(String id) { int k = key(id); return k >= Input.Keys.A && k <= Input.Keys.Z ? (char) ('A' + (k - Input.Keys.A)) : '?'; }
  /** names of the actions whose key is shared with another action of the same kind (sea keys / shipyard keys are separate groups) */
  public Set<String> clashes() {
    HashSet<String> out = new HashSet<>();
    for (Act a : ACTS) for (Act b : ACTS) if (a != b && key(a.id) == key(b.id) && world(a) == world(b)) out.add(a.id);
    return out;
  }
  public static String keyName(int k) { if (k < 0) return "NONE"; String s = Input.Keys.toString(k); return s == null ? "KEY " + k : s.toUpperCase(Locale.ROOT); }

  public String toJson() {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("res", (double) res); m.put("smoothSea", smoothSea); m.put("sky", (double) sky); m.put("realPen", realPen); m.put("fracture", fracture); m.put("autoAim", autoAim);
    m.put("yardZoom", yardZoom); m.put("yardPan", yardPan); m.put("seaZoom", seaZoom); m.put("seaPan", seaPan); m.put("fightSens", fightSens); m.put("fireMin", fireMin); m.put("tod", (double) tod); m.put("wx", (double) wx); m.put("timeFlows", timeFlows); m.put("dayLen", (double) dayLen);
    Map<String, Object> k = new LinkedHashMap<>(); for (Act a : ACTS) k.put(a.id, (double) key(a.id)); m.put("keys", k); return Js.str(m);
  }
  public void fromJson(String json) {
    try {
      Map<String, Object> m = Js.O(Js.parse(json)); if (m == null) return;
      res = (int) Math.max(0, Math.min(RES.length - 1, Js.n(m, "res", res))); smoothSea = m.get("smoothSea") == null ? smoothSea : Js.b(m, "smoothSea"); sky = (int) Math.max(0, Math.min(2, Js.n(m, "sky", sky)));
      realPen = m.get("realPen") == null ? realPen : Js.b(m, "realPen"); fracture = m.get("fracture") == null ? fracture : Js.b(m, "fracture"); autoAim = m.get("autoAim") == null ? autoAim : Js.b(m, "autoAim");
      tod = (int) Math.max(0, Math.min(5, Js.n(m, "tod", tod))); wx = (int) Math.max(0, Math.min(WX_NAMES.length - 1, Js.n(m, "wx", wx))); timeFlows = m.get("timeFlows") == null ? timeFlows : Js.b(m, "timeFlows"); dayLen = 2; /* fixed: the pace of time (and so of the seasons) is not an option, it would be a cheat */
      fireMin = Math.max(0, Math.min(0.6, Js.n(m, "fireMin", fireMin)));
      yardZoom = clamp(Js.n(m, "yardZoom", yardZoom)); yardPan = clamp(Js.n(m, "yardPan", yardPan)); seaZoom = clamp(Js.n(m, "seaZoom", seaZoom)); seaPan = clamp(Js.n(m, "seaPan", seaPan)); fightSens = clamp(Js.n(m, "fightSens", fightSens));
      Map<String, Object> k = Js.O(m.get("keys")); if (k != null) for (Act a : ACTS) if (k.get(a.id) != null) keys.put(a.id, (int) Js.n(k, a.id, a.def));
    } catch (RuntimeException e) { /* a bad file keeps the defaults */ }
  }
  static double clamp(double v) { return Math.max(0.25, Math.min(3, v)); }
}
