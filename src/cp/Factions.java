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
  public static final double[][] BASE = { { 36, 66, 140 }, { 158, 30, 34 }, { 28, 112, 88 }, { 30, 120, 172 }, { 22, 22, 26 }, { 96, 40, 120 }, { 188, 150, 50 } };
  public static final double[][] MARK = { { 238, 192, 62 }, { 240, 238, 230 }, { 238, 192, 62 }, { 245, 245, 240 }, { 240, 238, 230 }, { 80, 220, 120 }, { 245, 245, 240 } };
  /** what a ship that is not a sea power of the five (a fort, a wreck) flies: nothing */
  public static int rel(int a, int b) { return a < 0 || b < 0 ? 0 : REL[a][b]; }
  public static String name(int f) { return f < 0 ? "no one" : NAME[f]; }

  /** the colours the ship flies (drawing only: set before a ship's masts are drawn) */
  public static int SHOWN = -1;
  public static int shown(World S, Body b) { return b.player ? S.flagUp : b.faction; }

  /** a hostile enemy ship given to a faction by its name, so a battle has the five powers (the voodoo designs fly the voodoo flag) */
  public static void assign(World S) {
    int[] pool = { OSTRA, VARN, QADAR, HESHI, PIRATES, MERCHANT };
    for (Body b : S.bodies) { if (b.player || b.debris || b.faction >= 0) continue;
      String nm = b.label == null ? "" : b.label; int h = Math.abs(nm.hashCode());
      b.faction = b.design != null && b.design.voodoo ? VOODOO : pool[h % pool.length]; b.watch = 0.3 + 0.7 * (((h >> 5) % 100) / 100.0); }
  }
  /** what the player flies: his true faction until he raises another. Y cycles the flags (the true one last) */
  public static void raise(World S, int f) { S.flagUp = f; }
  public static void next(World S) { int f = S.flagUp; f = (f + 1) % N; raise(S, f); S.say(f == S.trueFaction ? "Your true colours go up: " + name(f) : "Colours changed: you fly the flag of " + name(f)); }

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
    if (victim.faction < 0 || victim.player) return; boolean first = !victim.engaged; victim.engaged = true; if (designated) victim.designated = true; victim.hitByPlayer = true;
    if (first && S.flagUp != S.trueFaction && S.flagUp >= 0) {
      S.flagUp = S.trueFaction; S.say("You run up your true colours and open fire!");
      for (Body b : S.bodies) if (!b.player && b.faction >= 0 && !b.debris && !b.sunk && Math.hypot(b.x - victim.x, b.y - victim.y) < 8000 && (b.faction == victim.faction || rel(b.faction, victim.faction) >= 2)) b.susp = 1; }
  }
  /** a ship of this faction was sunk by the player's guns. A sea power that was not at odds with him counts it: by accident it is forgiven up to 4 points (1 each; 2 for an influential ship, so two of those are enough); a ship he chose as his target and sank counts at once */
  public static final double LIMIT = 4;
  public static void sunk(World S, Body b) {
    if (b.faction < 0 || !b.hitByPlayer || b.player) return; int f = b.faction; int stance = S.hostile[f] ? -2 : rel(f, S.trueFaction);
    if (stance <= -1 || f == PIRATES || f == VOODOO || b.firedFirst) return;       // an enemy at war with him, or a ship that opened fire: no blame
    double w = b.fixed || b.cannons.size() >= 24 ? 2 : 1;
    if (b.designated) { S.hostile[f] = true; S.bounty[f] += 500 * w; S.say(name(f) + " will not forgive this: you chose that ship and sank her"); return; }
    S.pts[f] += w; S.say("A " + ADJ[f] + " ship went down in the fight by your guns: " + (int) S.pts[f] + " of " + (int) LIMIT + " accidents " + name(f) + " will overlook");
    if (S.pts[f] >= LIMIT) { S.hostile[f] = true; S.bounty[f] += 300; S.say(name(f) + " has had enough: they are at war with you now"); }
  }
  /** days pass: the accidents are forgotten slowly */
  public static void days(World S, double d) { for (int f = 0; f < N; f++) S.pts[f] = Math.max(0, S.pts[f] - 0.4 * d); }
}
