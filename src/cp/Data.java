package cp;

import java.util.*;
import static cp.Jx.*;

/** The game's constant tables (core.js): world constants, materials, shots, cannons. */
public final class Data {
  private Data() {}
  public static final double PXG = 980, A2M = 1e-4, RHO = 1.0, SEA = 560, COL_W = 12;
  public static final double[][] WAVES = { { 10, 560, 60 }, { 3, 300, -100 } };
  public static final double W_TENS = 0.02, W_DAMP = 0.06, W_SPREAD = 0.12, W_MAXD = 22, SPLASH_V = 0.4, SPLASH_R = 0.5;
  public static final double BUOY_KV = 8, BUOY_KH = 0.7, BUOY_KHQ = 0.002, BUOY_WDAMP = 0.35, BUOY_STRIP = 8, BUOY_SUNK_LIFT = 0.05, BUOY_FLOOD = 0.5;
  public static final double VMUL = 1.8, DMG_MUL = 1.6, DECK_PX = 55;
  public static final double RAD = Math.PI / 180;
  public static final double WATER_BOTTOM = SEA + 12000;

  /** hull material */
  public static final class Mat { public final String key, name; public final double dens, hp, cost; public final double[] col; public final int tex;
    Mat(String key, String name, double dens, double hp, double cost, double[] col, int tex) { this.key = key; this.name = name; this.dens = dens; this.hp = hp; this.cost = cost; this.col = col; this.tex = tex; } }
  public static final LinkedHashMap<String, Mat> MATS = new LinkedHashMap<>();
  static void mat(String k, String n, double dens, double hp, double cost, double[] col, int tex) { MATS.put(k, new Mat(k, n, dens, hp, cost, col, tex)); }
  static {
    mat("cork", "Cork", 0.10, 24, 0.9, new double[] { 214, 184, 120 }, 4);
    mat("oak", "Oak", 0.26, 56, 1.0, new double[] { 146, 98, 56 }, 1);
    mat("iron", "Iron", 1.15, 136, 2.2, new double[] { 120, 134, 152 }, Integer.MIN_VALUE);
    mat("ballast", "Ballast", 2.6, 96, 1.5, new double[] { 70, 68, 78 }, Integer.MIN_VALUE);
    mat("wreck", "Wreckage", 1.5, 1, 0, new double[] { 104, 72, 42 }, Integer.MIN_VALUE);
    mat("cloth", "Sailcloth", 1.25, 1, 0, new double[] { 226, 218, 196 }, Integer.MIN_VALUE);
    mat("metal", "Gun metal", 3.0, 1, 0, new double[] { 74, 78, 88 }, Integer.MIN_VALUE);
  }
  public static final String[] MAT_LIST = { "cork", "oak", "iron", "ballast" };

  /** a kind of shot */
  public static final class Ammo {
    public String name, obj; public double spd, dmg, hull, can, reload, mast = UNDEF, rope = UNDEF;
    public double[] blast;          // {r, dmg, push} or null
    public double[] fire;           // {life, frac, spread, every} or null
    public int index = -1;
    Ammo(String name, String obj, double spd, double dmg, double hull, double can, double reload) { this.name = name; this.obj = obj; this.spd = spd; this.dmg = dmg; this.hull = hull; this.can = can; this.reload = reload; }
  }
  public static final Ammo SHELL_MORTAR = new Ammo("Mortar bomb", "BallShell", 1.0, 20, 1.0, 1.0, 1.0), SHELL_RODMAN = new Ammo("Rodman shot", "BallRodman", 1.0, 170, 1.6, 1.2, 1.0),
    SHELL_JAIVANA = new Ammo("Jaivana shot", "BallJaivana", 1.15, 50, 1.4, 1.1, 1.0), SHELL_MALLET = new Ammo("Mallet shell", "BallMallet", 0.95, 40, 1.0, 1.0, 1.0),
    SHELL_CARCASS = new Ammo("Carcass shell", "BallShell", 1.0, 10, 0.5, 0.5, 1.0), AMMO_BAR = new Ammo("Bar shot", "BallBar", 0.95, 13, 0.4, 2.2, 1.4);
  public static final Ammo[] AMMO = { new Ammo("Round shot", "BallRound", 1.00, 22, 1.0, 1.0, 1.0), new Ammo("Heavy shot", "BallHeavy", 0.80, 40, 1.3, 1.0, 2.2),
    new Ammo("Chain shot", "BallChain", 1.05, 12, 0.4, 3.5, 1.3), new Ammo("Powder keg", "BallBarrel", 0.75, 15, 1.0, 1.0, 3.0) };
  public static final Ammo[] AMMO_ITEMS;
  static {
    SHELL_MORTAR.blast = new double[] { 170, 70, 2.2 }; SHELL_MALLET.blast = new double[] { 300, 140, 4.0 }; AMMO[3].blast = new double[] { 130, 45, 1.6 };
    SHELL_CARCASS.fire = new double[] { 16, 0.55, 80, 2.2 }; AMMO_BAR.mast = 1.8; AMMO_BAR.rope = 1.8;
    AMMO_ITEMS = new Ammo[] { AMMO[0], AMMO[1], AMMO[2], AMMO[3], SHELL_MORTAR, SHELL_CARCASS, AMMO_BAR, SHELL_RODMAN, SHELL_JAIVANA, SHELL_MALLET };
    for (int i = 0; i < AMMO_ITEMS.length; i++) AMMO_ITEMS[i].index = i;
  }
  /** {size, val} of each ammo item (AMMO_META) */
  /** the projectiles as solid bodies: {radius m (bar: its length), mass kg, 2D stack area per piece m2 (circle = pi r2 / 0.906: hexagonal packing leaves 9.4% empty; chain and bar from their shape), loose-shot threat 0..1}.
   *  Same order as AMMO_ITEMS (the powder keg is not in the table: its old size of 3 round shots is kept). */
  public static final double[][] SHOT_PHYS = { { 0.06, 5.4, 0.013 }, { 0.09, 19.0, 0.028 }, { 0.07, 8.0, 0.022 }, { 0.12, 20.0, 0.039 }, { 0.165, 90.0, 0.094 }, { 0.127, 45.0, 0.056 }, { 0.30, 11.0, 0.045 }, { 0.254, 450.0, 0.224 }, { 0.14, 165.0, 0.068 }, { 0.457, 1330.0, 0.724 } };
  /** metres of a ship pixel: 26 px = 1 m */
  public static final double PX_PER_M = 26;
  /** the space one round shot takes (m2); the ammo "unit" of the game is one round shot */
  public static final double UNIT_M2 = SHOT_PHYS[0][2];
  /** how many pieces of item `i` a floor of `areaM2` holds: floor(area x 0.906 / (pi r2)) for balls, area / stack area for the irregular ones */
  public static int packCount(int i, double areaM2) { double[] p = SHOT_PHYS[i]; boolean ball = i == 0 || i == 1 || i == 4 || i == 5 || i == 7 || i == 8 || i == 9; return (int) Math.floor((ball ? areaM2 * 0.906 / (Math.PI * p[0] * p[0]) : areaM2 / p[2]) + 1e-9); }
  /** {size, val} of each ammo item: size in units (1 unit = the stack area of a round shot), taken from SHOT_PHYS */
  public static final double[][] AMMO_META = { { 1, 1 }, { Math.round(SHOT_PHYS[1][2] / UNIT_M2 * 10) / 10.0, 3 }, { Math.round(SHOT_PHYS[2][2] / UNIT_M2 * 10) / 10.0, 2 }, { 3, 4 }, { Math.round(SHOT_PHYS[4][2] / UNIT_M2 * 10) / 10.0, 6 }, { Math.round(SHOT_PHYS[5][2] / UNIT_M2 * 10) / 10.0, 7 }, { Math.round(SHOT_PHYS[6][2] / UNIT_M2 * 10) / 10.0, 2 }, { Math.round(SHOT_PHYS[7][2] / UNIT_M2 * 10) / 10.0, 9 }, { Math.round(SHOT_PHYS[8][2] / UNIT_M2 * 10) / 10.0, 8 }, { Math.round(SHOT_PHYS[9][2] / UNIT_M2 * 10) / 10.0, 10 } };
  public static final String[] AMMO_AB = { "ROUND", "HEAVY", "CHAIN", "KEG", "MORTAR", "CARCASS", "BAR", "RODMAN", "JAIVANA", "MALLET" };

  /** a gun type. Numbers the JS leaves out are NaN. */
  public static final class Cannon {
    public String name, look, art, art0, art2, art3, sideArt, blastName; public Ammo shell;
    public double dr, mass, hp, len, wid, dmg, spd, reload, cost, cal, space, decks, rec = UNDEF, emin = UNDEF, emax = UNDEF, ph = UNDEF, trail = UNDEF, sk = UNDEF;
    public boolean sideSet = false, side = true, fwd = false, forged = false; public int index;
    public int allow = 0x7F;                         // forged guns: bit i = the gun is rated for AMMO_ITEMS[i] (the player chose)
    public double ratio, burst, bang = 1, bore, foul = 1, wind = 0.1, pk;   // forged guns: per-shot burst chance, size of the blast if it bursts, bore (px), how fouling the powder is, windage, peak pressure
    public String[] objs = new String[4];            // shot picture by ammo slot (objs: {0: "BallSmall"})
    public double recoil() { return tr(rec) ? rec : 1; }
    public double ph() { return tr(ph) ? ph : 9; }
    /** how the barrel is raised in real life: 0 = a screw or a yoke (any angle), otherwise the barrel moves in steps of this many degrees (quoin notches, ratchet teeth) */
    public double estep = 0;
    public double eMin() { return !def(emin) ? 5 : emin; }
    public double eMax() { return !def(emax) ? 90 : emax; }
    Cannon(String name, double dr, double mass, double hp, double len, double wid, double dmg, double spd, double reload, double cost, double cal, double space, double decks) {
      this.name = name; this.dr = dr; this.mass = mass; this.hp = hp; this.len = len; this.wid = wid; this.dmg = dmg; this.spd = spd; this.reload = reload; this.cost = cost; this.cal = cal; this.space = space; this.decks = decks; }
  }
  public static final Cannon[] CANNONS = new Cannon[12 + 16 + 1];       // 0..11 the stock guns, 12..27 the guns cast in the artillery forge (Forge.java), 28.. stock guns added later (so saved ships with forged guns keep their numbers)
  static Cannon C(int i, String n, double dr, double mass, double hp, double len, double wid, double dmg, double spd, double reload, double cost, double cal, double space, double decks) { Cannon c = new Cannon(n, dr, mass, hp, len, wid, dmg, spd, reload, cost, cal, space, decks); c.index = i; CANNONS[i] = c; return c; }
  static {
    C(0, "Swivel gun", 0.193, 0.001, 35, 28, 6, 0.85, 0.8, 0.75, 100, 0.7, 14, 1).objs[0] = "BallSmall";
    { Cannon c = C(1, "Culverin", 0.187, 0.025, 60, 38, 8, 1.00, 1.0, 1.00, 200, 1.0, 16, 1); c.art = "culverin"; c.sideArt = "gun_culverin"; }
    { Cannon c = C(2, "Long gun", 0.19, 0.035, 85, 50, 10, 1.30, 1.28, 1.50, 380, 1.2, 18, 1); c.sideArt = "gun_long"; }
    { Cannon c = C(3, "Carronade", 0.432, 0.02, 75, 26, 15, 1.90, 0.62, 0.90, 280, 1.5, 22, 1); c.rec = 1.2; c.objs[2] = "BallChain4"; c.blastName = "carronade"; c.sideArt = "gun_carronade"; c.sk = 1.5; }
    { Cannon c = C(4, "Bombard", 0.621, 0.09, 130, 42, 20, 2.70, 0.55, 2.60, 520, 1.9, 30, 1); c.rec = 1.8; c.emin = 5; c.emax = 60; c.blastName = "bombard"; c.sideArt = "gun_bombard"; }
    { Cannon c = C(5, "36-pounder", 0.185, 0.04, 150, 70, 14, 2.40, 1.6, 2.20, 680, 1.55, 28, 1); c.rec = 1.6; c.emin = 0; c.emax = 50; c.sideArt = "gun_long"; c.sk = 1.08; }
    { Cannon c = C(6, "Mortar", 0.688, 0.036, 150, 30, 26, 1.00, 0.85, 3.50, 1100, 1.7, 44, 2); c.rec = 2.2; c.emin = 55; c.emax = 88; c.shell = SHELL_MORTAR; c.sideSet = true; c.side = false; }
    { Cannon c = C(7, "Basilisk", 0.264, 0.08, 230, 120, 22, 4.20, 2.1, 4.50, 1900, 2.1, 64, 1); c.rec = 3.0; c.emin = 0; c.emax = 25; c.sideSet = true; c.side = false; c.art0 = "basilisk_c"; c.art = "basilisk"; c.ph = 42; }
    { Cannon c = C(8, "Carcass mortar", 0.632, 0.013, 140, 30, 26, 0.6, 0.85, 5.0, 1300, 1.5, 44, 2); c.rec = 2.0; c.emin = 55; c.emax = 88; c.shell = SHELL_CARCASS; c.sideSet = true; c.side = false; }
    { Cannon c = C(9, "Mallet's mortar", 0.864, 0.43, 520, 75, 44, 1.0, 0.9, 14, 7500, 1.8, 125, 3); c.rec = 3.0; c.emin = 45; c.emax = 85; c.shell = SHELL_MALLET; c.sideSet = true; c.side = false; c.look = "mallet"; c.ph = 29.6; c.art = "mallet"; c.art2 = "mallet_c"; c.fwd = true; c.blastName = "mallet"; }
    { Cannon c = C(10, "Jaivana", 0.199, 0.7, 480, 91, 20, 2.0, 2.6, 10, 6500, 1.3, 262, 2); c.rec = 7.0; c.emin = -4; c.emax = 12; c.shell = SHELL_JAIVANA; c.sideSet = true; c.side = false; c.look = "jaivana"; c.ph = 60; c.trail = 93; c.art = "jaivana"; c.art2 = "jaivana_c"; }
    { Cannon c = C(11, "20-inch Rodman", 0.7, 0.82, 600, 170, 55, 2.4, 1.9, 16, 9500, 1.7, 225, 2); c.rec = 4.4; c.emin = 0; c.emax = 35; c.shell = SHELL_RODMAN; c.sideSet = true; c.side = false; c.look = "rodman"; c.ph = 80; c.trail = 50; c.art0 = "rodman_s"; c.art = "rodman"; c.art2 = "rodman_c"; c.art3 = "rodman_k"; c.blastName = "rodman"; }
    { Cannon c = C(28, "Queen Elizabeth's Pocket Pistol", 0.19, 0.075, 260, 123, 12, 1.7, 2.4, 3.0, 3500, 1.1, 110, 1); c.rec = 2.0; c.emin = -2; c.emax = 12; c.estep = 2; c.sideSet = true; c.side = false; c.ph = 27; c.art0 = "pocketpistol_b"; c.art = "pocketpistol"; c.art2 = "pocketpistol_c"; }       // 1544 bronze basilisk, 24 ft, bore 4.75 in, 10-12 lb ball, trunnions at its centre of gravity; stats, weight (6 t barrel + about 1.5 t of oak carriage, on the Rodman scale: 82 t = 0.75) and elevation are first guesses
  }
  /** is the shot an explosive one (a shell, a carcass, a powder keg) */
  public static boolean explosive(Ammo a) { return a != null && (a.blast != null || a.fire != null); }
  /** may this gun fire this shot at all? Stock guns: explosives only from the bombard (the mortars have their own shells), heavy shot only from guns larger than a culverin.
   *  Forged guns: what the player rated them for in the forge. */
  /** the blast of a powder keg thrown overboard as a mine: {radius, damage, push} (a keg holds about 30 kg of powder) */
  public static final double[] MINE_BLAST = { 95, 150, 2.4 };
  public static final int KEG = 3;
  public static boolean accepts(Cannon c, Ammo a) {
    if (a == AMMO[KEG]) return false;               // nobody shoots a powder keg from a gun: it is thrown overboard as a mine
    if (c.shell != null) return a == c.shell;
    if (c.forged) return a.index >= 0 && a.index < 7 && (c.allow >> a.index & 1) != 0;
    if (a.index >= 7) return false; if (explosive(a)) return c.index == 4; if (a == AMMO[1]) return c.cal > 1.0001; return true;
  }
  /** historic elevation range and the way each gun is raised: {min, max, step} in degrees. Ship guns stand on quoins (about 1.5 deg a notch) and rise to 15 deg at most; mortars sit at 45 deg or above; screws raise the carronade and the Jaivana continuously; the Rodman's bar clicks over a ratchet */
  static final double[][] HIST = { { 0, 45, 0 }, { 0, 15, 1.5 }, { 0, 15, 1.5 }, { 0, 15, 0 }, { 5, 45, 5 }, { 0, 15, 1.5 }, { 45, 75, 5 }, { 0, 20, 2 }, { 45, 75, 5 }, { 40, 50, 5 }, { -4, 12, 0 }, { -6, 25, 0 } };
  static { for (int i = 0; i < HIST.length && i < CANNONS.length; i++) { Cannon c = CANNONS[i]; if (c == null || c.forged) continue; c.emin = HIST[i][0]; c.emax = HIST[i][1]; c.estep = HIST[i][2]; } }
  public static boolean fwdOnly(Cannon t, boolean hasBand) { return t.fwd || ("culverin".equals(t.art) && !hasBand); }

  public static double portSize(Cannon t) { return t.wid + 8; }
  public static double bandBarrel(Cannon t, double aimDeg) { return t.len * (0.3 + 0.7 * Math.abs(Math.cos(aimDeg * RAD))); }

  /** world aim angle (deg, up is negative) limited to the gun's elevation range */
  public static double clampAim(double a, Cannon t) {
    boolean right = Math.cos(a * RAD) >= 0; double e0 = right ? -a : 180 + a;
    double e = Geo.clamp(e0, t.eMin(), t.eMax()); if (t.estep > 0) e = Geo.clamp(Math.round((e - t.eMin()) / t.estep) * t.estep + t.eMin(), t.eMin(), t.eMax());      // a stepped gun stops at a notch
    return right ? -e : -(180 - e);
  }
}
