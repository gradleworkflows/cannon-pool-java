package cp;

import java.util.*;

/** The powers of the sea in the age of sail, what each thinks of the others, and the colours a ship flies. A ship has a true faction and flies a flag; the others judge it by the flag until they see through it. */
public final class Factions {
  public static final int NONE = -1, OSTRA = 0, VARN = 1, QADAR = 2, HESHI = 3, PIRATES = 4, VOODOO = 5, MERCHANT = 6, N = 7;
  /** the peoples of the chart (project/WORLD.md): the Ostrian crown, the Varn clans, the Qadari merchants, the Heshi atoll sailors, the free pirates of the Shrike Islands and Hollow Isle, the voodoo of the Oldwaters and Blackwater Hold, and the merchant guilds that sail for everyone */
  public static final String[] NAME = { "Ostra", "the Varn clans", "the Qadar Coast", "the Heshi Atolls", "the Free Brotherhood", "the Voodoo", "the Merchant Guilds" };
  public static final String[] ADJ = { "Ostrian", "Varn", "Qadari", "Heshi", "pirate", "voodoo", "merchant" };
  /** how each faction (row) regards the other (column): 2 allied, 1 friendly, 0 neutral, -1 hostile, -2 at war (a first draft: the owner of the world decides these) */
  static final int[][] REL = {
    /* OSTRA    */ { 2, -1, 1, 0, -2, -1, 1 },
    /* VARN     */ { -1, 2, -1, 0, 1, -1, -1 },
    /* QADAR    */ { 1, -1, 2, 1, -2, -1, 2 },
    /* HESHI    */ { 0, 0, 1, 2, -1, -1, 1 },
    /* PIRATES  */ { -2, 1, -2, -1, 1, 0, -1 },
    /* VOODOO   */ { -1, -1, -1, -1, 0, 2, -1 },
    /* MERCHANT */ { 1, -1, 2, 1, -2, -2, 1 } };
  /** the flag colours: base, and the mark on it */
  public static final double[][] BASE = { { 36, 66, 140 }, { 158, 30, 34 }, { 28, 112, 88 }, { 30, 120, 172 }, { 22, 22, 26 }, { 96, 40, 120 }, { 188, 150, 50 }, { 240, 240, 236 } };
  public static final double[][] MARK = { { 238, 192, 62 }, { 240, 238, 230 }, { 238, 192, 62 }, { 245, 245, 240 }, { 240, 238, 230 }, { 80, 220, 120 }, { 245, 245, 240 }, { 205, 205, 200 } };
  /** the third colour of each flag */
  public static final double[][] ACC = { { 245, 245, 240 }, { 24, 22, 24 }, { 245, 245, 240 }, { 24, 170, 170 }, { 176, 30, 30 }, { 20, 10, 28 }, { 30, 26, 24 }, { 160, 160, 156 } };
  /** what a ship that is not a sea power of the five (a fort, a wreck) flies: nothing */
  public static int rel(int a, int b) { return a < 0 || b < 0 ? 0 : REL[a][b]; }
  public static String name(int f) { return f < 0 ? "no colours" : NAME[f]; }

  /** the colours the ship flies (drawing only: set before a ship's masts are drawn) */
  public static int SHOWN = -1;
  /** where the ships are met (the sea's name on the chart, set by the battle) and the chart's holdings: each sea gives the factions a share of the ships met there, and ships of no faction at all (free captains, deserters, hulks); a port is held by none, one or several powers */
  public static String REGION = null; static final java.util.HashMap<String, double[]> SEAS = new java.util.HashMap<>(); static final java.util.HashMap<String, int[]> PORTS = new java.util.HashMap<>(); static boolean loaded;
  static final String[] KEY = { "ostra", "varn", "qadar", "heshi", "pirates", "voodoo", "merchant" };
  public static void load(String json) {
    if (loaded) return; loaded = true; try { com.badlogic.gdx.utils.JsonValue j = new com.badlogic.gdx.utils.JsonReader().parse(json);
      for (com.badlogic.gdx.utils.JsonValue s = j.get("seas").child; s != null; s = s.next) { double[] w = new double[N + 1]; for (int i = 0; i < N; i++) w[i] = s.getDouble(KEY[i], 0); w[N] = s.getDouble("none", 0); SEAS.put(s.name, w); }
      for (com.badlogic.gdx.utils.JsonValue s = j.get("ports").child; s != null; s = s.next) { int[] o = new int[s.size]; int k = 0; for (com.badlogic.gdx.utils.JsonValue v = s.child; v != null; v = v.next) for (int i = 0; i < N; i++) if (KEY[i].equals(v.asString())) o[k++] = i; PORTS.put(s.name, java.util.Arrays.copyOf(o, k)); }
    } catch (RuntimeException e) { SEAS.clear(); PORTS.clear(); }
  }
  /** a faction (or NONE) for a ship met in this sea; u is 0..1 */
  public static int pick(String sea, double u) {
    double[] w = SEAS.get(sea); if (w == null) return -2; double t = 0; for (double x : w) t += x; if (t <= 0) return -2; double a = u * t; for (int i = 0; i <= N; i++) { a -= w[i]; if (a < 0) return i == N ? NONE : i; } return NONE;
  }
  /** a sea two peoples both have a good share in: disputed waters (their ships meet there, and each calls the other the intruder) */
  public static boolean disputed(String sea) { double[] w = SEAS.get(sea); if (w == null) return false; int n = 0; for (int i = 0; i <= HESHI; i++) if (w[i] >= 0.25) n++; return n >= 2; }
  public static int[] owners(String port) { int[] o = PORTS.get(port); return o == null ? new int[0] : o; }
  public static boolean portDisputed(String port) { return owners(port).length >= 2; }
  public static boolean neutralPort(String port) { return PORTS.containsKey(port) && owners(port).length == 0; }
  public static int shown(World S, Body b) { return b.player ? S.flagUp : b.flag != -2 ? b.flag : b.faction; }

  /** a hostile enemy ship given to a faction by its name, so a battle has the five powers (the voodoo designs fly the voodoo flag) */
  public static void assign(World S) {
    int[] pool = { OSTRA, VARN, QADAR, HESHI, PIRATES, MERCHANT };
    for (Body b : S.bodies) { if (b.player || b.debris || b.faction >= 0) continue;
      String nm = b.label == null ? "" : b.label; int h = Math.abs(nm.hashCode());
      double u = ((h >> 3) & 0xFFFF) / 65536.0; int pk = REGION != null ? pick(REGION, u) : -2;
      b.faction = b.design != null && b.design.voodoo ? VOODOO : pk != -2 ? pk : pool[h % pool.length]; b.watch = 0.3 + 0.7 * (((h >> 5) % 100) / 100.0); }
  }
  /** what the player flies: his true faction until he raises another. Y cycles the flags (the true one last) */
  public static void raise(World S, int f) { S.flagUp = f; }
  public static void next(World S) { int f = S.flagUp + 1; if (f >= N) f = -1; raise(S, f); S.say(f == S.trueFaction ? "Your true colours go up: " + name(f) : "Colours changed: you fly the flag of " + name(f)); }

  /** would this ship leave you alone: it takes your flag for what it shows, and has not seen through it */
  public static boolean standsDown(World S, Body b, Body p) {
    if (b.faction < 0 || b.engaged || b.player || b.fixed && false) return false; int sh = S.flagUp; if (sh < 0 || sh == S.trueFaction || b.susp >= 1) return false;
    return rel(b.faction, sh) >= 0;
  }
  /** each frame: ships that are fooled watch you and come to see through the colours (nearer, keener and better acquainted: faster) */
  public static void watch(World S, Body p, double dt) {
    if (p == null || S.over || S.flagUp == S.trueFaction || S.flagUp < 0) return;
    for (Body b : S.bodies) { if (b.player || b.faction < 0 || b.engaged || b.debris || b.sunk || b.susp >= 1) continue;
      double d = Math.hypot(b.x - p.x, b.y - p.y); if (d > 2200) continue; double rate = (1 / 25.0) * (0.4 + 1.2 * b.watch) * (d < 700 ? 3 : d < 1400 ? 1.5 : 1) * (S.known[b.faction] ? 4 : 1);
      if (S.known[b.faction] && b.susp < 0.5) b.susp = 0.5;      // a ship that knows yours looks twice at once
      b.susp += rate * dt; if (b.susp >= 1) { b.susp = 1; if (d < 1800) S.say("The " + ADJ[b.faction] + " ship sees through your colours!"); } }
  }
  /** the player's guns hit this ship: it fights from now on, and under false colours the first shot shows who you are */
  public static void shotAt(World S, Body victim, boolean designated) {
    if (victim.faction < 0 || victim.player) return; if (standsDown(S, victim, S.player)) victim.stood = true; boolean first = !victim.engaged; victim.engaged = true; if (designated) victim.designated = true; victim.hitByPlayer = true;
    if (first && S.flagUp != S.trueFaction && S.flagUp >= 0) {
      S.flagUp = S.trueFaction; S.say("You run up your true colours and open fire!");
      for (Body b : S.bodies) if (!b.player && b.faction >= 0 && !b.debris && !b.sunk && Math.hypot(b.x - victim.x, b.y - victim.y) < 8000 && (b.faction == victim.faction || rel(b.faction, victim.faction) >= 2)) b.susp = 1; }
  }
  /** a ship of this faction was sunk by the player's guns. A sea power that was not at odds with him counts it: by accident it is forgiven up to 4 points (1 each; 2 for an influential ship, so two of those are enough); a ship he chose as his target and sank counts at once */
  public static final double LIMIT = 4;
  public static void sunk(World S, Body b) {
    if (b.faction < 0 || !b.hitByPlayer || b.player) return; int f = b.faction; int stance = S.hostile[f] ? -2 : S.trueFaction < 0 ? (b.stood ? 0 : -2) : rel(f, S.trueFaction);      // a captain of no flag: only a ship that stood down for his colours is wronged
    if (stance <= -1 || f == PIRATES || f == VOODOO || b.firedFirst) return;       // an enemy at war with him, or a ship that opened fire: no blame
    double w = b.fixed || b.cannons.size() >= 24 ? 2 : 1;
    if (b.designated) { S.hostile[f] = true; S.bounty[f] += 500 * w; S.say(name(f) + " will not forgive this: you chose that ship and sank her"); return; }
    S.pts[f] += w; S.say("A " + ADJ[f] + " ship went down in the fight by your guns: " + (int) S.pts[f] + " of " + (int) LIMIT + " accidents " + name(f) + " will overlook");
    if (S.pts[f] >= LIMIT) { S.hostile[f] = true; S.bounty[f] += 300; S.say(name(f) + " has had enough: they are at war with you now"); }
  }
  /** days pass: the accidents are forgotten slowly */
  public static void days(World S, double d) { for (int f = 0; f < N; f++) S.pts[f] = Math.max(0, S.pts[f] - 0.4 * d); }
}
