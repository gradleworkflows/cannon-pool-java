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
    mat("stone", "Stone", 2.4, 120, 1.4, new double[] { 138, 134, 126 }, Integer.MIN_VALUE);          // the walls and towers of a fort
    mat("bedrock", "Bedrock", 2.6, 4000, 0, new double[] { 96, 92, 84 }, Integer.MIN_VALUE);              // the island itself: it does not break
    mat("void", "Tower air", 0.12, 4000, 0, new double[] { 20, 20, 24 }, Integer.MIN_VALUE);       // the empty inside of a tower: part of the hull to the crew's walking and the shells, never drawn
    mat("tile", "Roof tile", 1.9, 40, 1.0, new double[] { 170, 80, 54 }, Integer.MIN_VALUE);
    mat("gate", "Gate timber", 0.45, 90, 1.2, new double[] { 112, 78, 46 }, Integer.MIN_VALUE);
    mat("floor", "Floor boards", 0.30, 30, 0.8, new double[] { 130, 92, 56 }, Integer.MIN_VALUE);
    mat("turf", "Turf", 1.6, 4000, 0, new double[] { 78, 120, 52 }, Integer.MIN_VALUE);
    mat("darkstone", "Inner stone", 2.4, 100, 1.2, new double[] { 88, 84, 78 }, Integer.MIN_VALUE);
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
    public int mask = 0xFF;                 // which gun classes (C_SM, C_BO, C_MO, C_GI) may fire it (guns added after the first thirteen; the older ones keep their own rules)
    public String mat = "iron";             // what the shot is made of (iron, stone): sets the friction against the bore
    public String skin = null;              // the picture of this shot when it has one of its own (Art object 'Am_...'); the physics still goes by `obj`
    public int gun = -1;                    // >= 0: only this one gun may fire it (a shot made for a single historic gun)
    public int pellets = 0; public double cone = 0, fuse = 0, smoke = 0, light = 0; public Ammo pel; public String[] pelSkins; public int rig = 0;       // rig: the shot is several bodies joined (1 chain, 2 sliding bar, 3 scissor star); see Linked
        // scatter shot: pellets thrown in a cone of `cone` degrees, at the muzzle or (fuse > 0) after `fuse` seconds in the air; smoke / light: a cloud or a flare (1 smoke, 2 gas, 3 screen)
    public double rad = 0.06, kg = 5.4, area = 0.013, val = 2; public boolean ball = true;           // as a body in the hold: radius m, mass kg, stack area m2, price weight
    Ammo(String name, String obj, double spd, double dmg, double hull, double can, double reload) { this.name = name; this.obj = obj; this.spd = spd; this.dmg = dmg; this.hull = hull; this.can = can; this.reload = reload; }
  }
  public static final Ammo SHELL_MORTAR = new Ammo("Mortar bomb", "BallShell", 1.0, 20, 1.0, 1.0, 1.0), SHELL_RODMAN = new Ammo("Rodman shot", "BallRodman", 1.0, 170, 1.6, 1.2, 1.0),
    SHELL_JAIVANA = new Ammo("Jaivana shot", "BallJaivana", 1.15, 50, 1.4, 1.1, 1.0), SHELL_MALLET = new Ammo("Mallet shell", "BallMallet", 0.95, 40, 1.0, 1.0, 1.0),
    SHELL_CARCASS = new Ammo("Carcass shell", "BallShell", 1.0, 10, 0.5, 0.5, 1.0), AMMO_BAR = new Ammo("Bar shot", "BallBar", 0.95, 13, 0.4, 2.2, 1.4);
  public static final Ammo[] AMMO = { new Ammo("Round shot", "BallRound", 1.00, 22, 1.0, 1.0, 1.0), new Ammo("Heavy shot", "BallHeavy", 0.80, 40, 1.3, 1.0, 2.2),
    new Ammo("Chain shot", "BallChain", 1.05, 12, 0.4, 3.5, 1.3), new Ammo("Powder keg", "BallBarrel", 0.75, 15, 1.0, 1.0, 3.0) };
  public static final int C_SM = 1, C_BO = 2, C_MO = 4, C_GI = 8;                     // gun classes: field / naval smoothbores, bombards, mortars, giant smoothbores
  /** the shots added after the first ten (index 10 up). Order and indices are kept for saved games: only ever append */
  static final ArrayList<Ammo> LATER = new ArrayList<>();
  static Ammo A(String name, String obj, double spd, double dmg, double hull, double can, double reload, int mask, double rad, double kg, double area, double val) {
    Ammo a = new Ammo(name, obj, spd, dmg, hull, can, reload); a.mask = mask; a.rad = rad; a.kg = kg; a.area = area; a.val = val; LATER.add(a); return a; }
  /** scatter shot: `n` pellets of `pd` damage in a cone; fuse > 0 makes it burst in the air */
  static Ammo S(Ammo a, int n, double cone, double fuse, double pd) { a.pellets = n; a.cone = cone; a.fuse = fuse; a.ball = false; a.pel = new Ammo(a.name + " pellet", "BallSmall", 1, pd, 0.5, 0.5, 1); pelPhys(a, 7200); return a; }
  /** the pellets' own size from the load's mass and the density of what they are made of (iron 7200 kg/m3, stone 2500) */
  static void pelPhys(Ammo a, double rho) { a.pel.kg = a.kg / a.pellets; a.pel.rad = Math.cbrt(3 * a.pel.kg / (4 * Math.PI * rho)); }
  static {
    A("Stone ball", "BallHeavy", 0.70, 30, 1.2, 0.8, 1.6, C_BO | C_GI, 0.15, 60, 0.07, 3).mat = "stone";
    A("Chilled iron shot", "BallHeavy", 1.0, 38, 1.6, 1.5, 1.8, C_SM | C_GI, 0.09, 19, 0.028, 6);
    A("Steel-capped bolt", "BallHeavy", 1.0, 40, 1.8, 1.6, 2.0, C_SM | C_GI, 0.09, 22, 0.030, 8);
    A("Whitworth bolt", "BallRound", 1.25, 34, 1.5, 1.5, 1.6, C_SM, 0.05, 12, 0.018, 7);
    A("Sabot shot", "BallRound", 1.35, 20, 1.1, 1.0, 1.4, C_SM | C_GI, 0.05, 6, 0.014, 5);
    A("Studded shell", "BallShell", 1.0, 28, 1.0, 1.0, 1.6, C_SM | C_GI, 0.07, 14, 0.022, 6).blast = new double[] { 120, 55, 1.6 };
    A("Expanding-cup shell", "BallShell", 1.05, 30, 1.0, 1.0, 1.6, C_SM | C_GI, 0.07, 15, 0.022, 6).blast = new double[] { 125, 58, 1.7 };
    A("Hotchkiss shell", "BallShell", 1.02, 28, 1.0, 1.0, 1.6, C_SM | C_GI, 0.07, 14, 0.022, 6).blast = new double[] { 115, 52, 1.5 };
    A("Schenkl shell", "BallShell", 1.0, 26, 1.0, 1.0, 1.6, C_SM | C_GI, 0.07, 14, 0.022, 6).blast = new double[] { 120, 54, 1.6 };
    A("James projectile", "BallShell", 0.95, 27, 1.0, 1.0, 1.6, C_SM | C_GI, 0.07, 14, 0.022, 6).blast = new double[] { 110, 50, 1.5 };
    A("Winged shot", "BallHeavy", 0.9, 26, 1.0, 1.0, 1.4, C_SM | C_BO, 0.08, 14, 0.026, 3);
    A("Fin arrow", "BallRound", 1.3, 14, 0.9, 0.9, 1.2, C_SM, 0.04, 4, 0.012, 3);
    S(A("Canister", "BallSmall", 0.95, 8, 0.5, 0.5, 1.0, C_SM | C_BO | C_GI, 0.07, 9, 0.026, 3), 18, 11, 0, 8);
    S(A("Double canister", "BallSmall", 0.9, 9, 0.5, 0.5, 1.3, C_SM | C_BO | C_GI, 0.09, 16, 0.034, 4), 28, 13, 0, 9);
    S(A("Quilted grapeshot", "BallRound", 0.92, 16, 0.6, 0.6, 1.1, C_SM | C_BO, 0.08, 12, 0.030, 3), 9, 7, 0, 16);
    S(A("Caffin grapeshot", "BallRound", 0.92, 17, 0.6, 0.6, 1.1, C_SM | C_BO, 0.08, 13, 0.030, 3), 9, 6, 0, 17);
    S(A("Shrapnel shell", "BallShell", 1.0, 10, 0.5, 0.5, 1.5, C_SM | C_BO | C_MO | C_GI, 0.075, 12, 0.024, 6), 22, 26, 1.1, 9);
    S(A("Diaphragm shrapnel", "BallShell", 1.0, 10, 0.5, 0.5, 1.5, C_SM | C_BO | C_MO | C_GI, 0.075, 13, 0.024, 7), 24, 24, 1.1, 9);
    { Ammo a = S(A("Segment shell", "BallShell", 1.0, 14, 0.7, 0.7, 1.6, C_SM | C_GI, 0.075, 18, 0.026, 8), 18, 22, 1.0, 12); a.blast = new double[] { 70, 30, 1.0 }; }
    { Ammo a = S(A("Langrage", "BallSmall", 0.9, 7, 0.4, 0.4, 1.0, C_SM | C_BO, 0.07, 8, 0.024, 1), 14, 20, 0, 7); a.mast = 1.4; a.rope = 2.0; }
    S(A("Buck-and-ball canister", "BallSmall", 0.9, 8, 0.5, 0.5, 1.1, C_SM | C_BO, 0.08, 10, 0.028, 3), 40, 17, 0, 6);
    { Ammo a = A("Sliding bar shot", "BallBar", 0.95, 13, 0.4, 2.2, 1.5, C_SM | C_BO, 0.30, 12, 0.050, 3); a.mast = 2.3; a.rope = 2.3; a.ball = false; a.rig = 2; }
    { Ammo a = A("Star shot", "BallChain", 1.0, 11, 0.35, 3.0, 1.4, C_SM | C_BO, 0.07, 9, 0.024, 3); a.rope = 3.0; a.mast = 1.4; a.ball = false; a.rig = 3; }
    { Ammo a = A("Angel shot", "BallChain", 1.05, 12, 0.4, 3.2, 1.3, C_SM | C_BO, 0.07, 8, 0.022, 3); a.mast = 1.7; a.rope = 2.2; a.ball = false; a.rig = 1; }
    { Ammo a = A("Dismantling shot", "BallChain", 1.0, 12, 0.4, 3.4, 1.4, C_SM | C_BO, 0.08, 10, 0.026, 3); a.rope = 3.4; a.mast = 1.2; a.ball = false; a.rig = 1; }
    A("Common shell", "BallShell", 1.0, 30, 1.0, 1.0, 1.6, C_SM | C_BO | C_MO | C_GI, 0.075, 14, 0.024, 5).blast = new double[] { 150, 65, 2.0 };
    A("Blind shell", "BallShell", 1.0, 36, 1.2, 1.1, 1.4, C_SM | C_BO | C_MO | C_GI, 0.075, 14, 0.024, 3);
    { Ammo a = A("Hot shot", "BallHeavy", 0.95, 30, 1.0, 1.0, 2.4, C_SM | C_BO | C_GI, 0.065, 12, 0.026, 5); a.fire = new double[] { 12, 0.5, 60, 2.0 }; }
    { Ammo a = A("Molten iron shell", "BallShell", 1.0, 30, 1.0, 1.0, 2.4, C_SM | C_GI, 0.075, 18, 0.026, 8); a.blast = new double[] { 90, 40, 1.2 }; a.fire = new double[] { 14, 0.6, 70, 2.2 }; }
    { Ammo a = A("Greek fire shell", "BallShell", 0.95, 22, 0.7, 0.7, 2.2, C_SM | C_BO | C_MO | C_GI, 0.075, 16, 0.026, 8); a.blast = new double[] { 100, 35, 1.3 }; a.fire = new double[] { 22, 0.8, 110, 3.0 }; }
    { Ammo a = A("Stinkpot shell", "BallShell", 0.9, 8, 0.3, 0.3, 1.6, C_SM | C_BO | C_MO | C_GI, 0.075, 12, 0.024, 3); a.blast = new double[] { 80, 8, 0.5 }; a.smoke = 2; }
    { Ammo a = A("Quicklime shell", "BallShell", 0.9, 8, 0.3, 0.3, 1.6, C_SM | C_BO | C_MO | C_GI, 0.075, 12, 0.024, 4); a.blast = new double[] { 90, 12, 0.5 }; a.smoke = 2.5; }
    { Ammo a = A("Star shell", "BallShell", 0.85, 5, 0.2, 0.2, 1.4, C_BO | C_MO | C_GI, 0.09, 12, 0.030, 2); a.blast = new double[] { 40, 2, 0.1 }; a.light = 1; a.fuse = 1.3; }
    { Ammo a = A("Parachute light ball", "BallShell", 0.85, 5, 0.2, 0.2, 1.5, 0,       // retired: parachute flares are 1900s, no gun takes them (kept in the list so saved indexes stay valid)
       0.09, 14, 0.030, 3); a.blast = new double[] { 40, 2, 0.1 }; a.light = 2; a.fuse = 1.6; }
    { Ammo a = A("Smoke ball", "BallShell", 0.85, 4, 0.2, 0.2, 1.4, C_BO | C_MO | C_GI, 0.09, 12, 0.030, 2); a.blast = new double[] { 50, 2, 0.1 }; a.smoke = 3; a.fuse = 1.0; }
    { Ammo a = A("Dynamite shell", "BallShell", 0.9, 60, 1.2, 1.2, 2.4, C_MO | C_GI, 0.12, 120, 0.060, 14); a.blast = new double[] { 260, 200, 4.5 }; }
    A("Message shell", "BallShell", 0.9, 2, 0.1, 0.1, 1.2, C_SM | C_BO | C_MO | C_GI, 0.075, 8, 0.024, 1);
    // the Tsar Cannon's shot: it was built to throw about 800 kg of stone grapeshot (the old Russian "drobovik", hence the "Russian shotgun"); only the Tsar Cannon takes it
    { Ammo a = S(A("Stone grapeshot", "BallHeavy", 0.55, 26, 1.0, 1.0, 2.4, C_BO, 0.40, 800, 0.50, 12), 60, 17, 0, 26); a.gun = 29; pelPhys(a, 2500); a.mat = "stone"; a.pel.mat = "stone"; }
    // the Pumhart von Steyr's own ball: a dressed stone about 800 mm across, 690 kg (Vienna Museum of Military History); only that gun can take it
    { Ammo a = A("Pumhart stone ball", "BallHeavy", 0.70, 90, 1.4, 0.9, 2.2, C_BO, 0.40, 690, 0.50, 14); a.gun = 30; a.mat = "stone"; }
    // a powder charge with no shot, for salutes: it makes a great cloud and a push of air and harms nobody (the 1980 inspection of the Tsar found powder traces; the barrel may only ever have fired blank)
    { Ammo a = A("Blank charge", "BallShell", 0.9, 0, 0.0, 0.0, 1.0, C_SM | C_BO | C_MO | C_GI, 0.05, 4, 0.016, 1); a.fuse = 0.08; a.smoke = 4; a.blast = new double[] { 70, 0, 0.6 }; a.ball = false; }
    // the Dulle Griet's own ball: a dressed stone of about 640 mm, 330 kg (a 64 cm limestone sphere is 329 kg); its muzzle speed (about 150 m/s) is estimated, no powder charge is recorded; only that gun can take it
    { Ammo a = A("Dulle Griet stone ball", "BallHeavy", 0.80, 57, 1.4, 0.9, 2.2, C_BO, 0.315, 330, 0.312, 8); a.gun = 34; a.mat = "stone"; }
    // the Paixhans gun's own shell: a hollow cast-iron shell of the 80-pounder, about 23 kg (a 216 mm sphere with a 30 mm wall holds about 1.5 kg of powder); its speed (about 290 m/s) is estimated; only that gun takes it
    { Ammo a = A("Paixhans shell", "BallShell", 0.9, 36, 1.0, 1.0, 2.0, C_SM, 0.108, 23.1, 0.0367, 9); a.gun = 52; a.blast = new double[] { 190, 100, 2.8 }; }
    // the 20-inch Dahlgren's own shot: a solid iron sphere of 506 mm (a 506.5 mm iron sphere is 490 kg = 1,080 lb); its speed (about 270 m/s from 45 kg of powder) is estimated; only that gun takes it
    { Ammo a = A("Dahlgren 20-inch shot", "BallHeavy", 1.0, 75, 1.6, 1.2, 2.4, C_GI, 0.2535, 490, 0.2019, 12); a.gun = 43; }
    { Ammo a = A("Chilled head shot", "BallHeavy", 1.0, 62, 1.8, 1.0, 2.4, C_GI, 0.1, 81.6, 0.0314, 14); a.gun = 57; }
    { Ammo a = A("Long rifle shell", "BallShell", 1.0, 52, 1.1, 1.1, 2.0, C_GI, 0.1, 81.6, 0.0314, 12); a.gun = 57; a.blast = new double[] { 180, 95, 2.8 }; }
  }
  /** what each later shot is made of (friction against the bore; iron is the default): the studs, rings and cups of the shells, the sabot, the lead of the buck-and-ball, the steel of the bolts */
  static void shotMat(String name, String m) { for (Ammo a : LATER) if (a.name.equals(name)) { a.mat = m; if (a.pel != null) a.pel.mat = m; } }
  static {
    for (String n : new String[] { "Steel-capped bolt", "Whitworth bolt", "Fin arrow" }) shotMat(n, "steel");
    for (String n : new String[] { "Studded shell", "Hotchkiss shell", "James projectile", "Buck-and-ball canister", "Quilted grapeshot", "Caffin grapeshot" }) shotMat(n, "lead");
    shotMat("Expanding-cup shell", "copper"); shotMat("Sabot shot", "wood"); shotMat("Schenkl shell", "wood"); shotMat("Blank charge", "wood");
  }
  public static final Ammo[] AMMO_ITEMS;
  static {
    SHELL_MORTAR.blast = new double[] { 170, 70, 2.2 }; SHELL_MALLET.blast = new double[] { 300, 140, 4.0 }; AMMO[3].blast = new double[] { 130, 45, 1.6 };
    SHELL_CARCASS.fire = new double[] { 16, 0.55, 80, 2.2 }; AMMO_BAR.mast = 1.8; AMMO_BAR.rope = 1.8;
    for (Ammo a : LATER) { StringBuilder sb = new StringBuilder("Am_"); boolean up = true; for (char ch : a.name.toCharArray()) { if (!Character.isLetterOrDigit(ch)) { up = true; continue; } sb.append(up ? Character.toUpperCase(ch) : Character.toLowerCase(ch)); up = false; } a.skin = sb.toString(); }       // every later shot has its own picture
    for (Ammo a : LATER) if (a.pel != null && a.skin != null) { a.pelSkins = new String[4]; for (int k = 0; k < 4; k++) a.pelSkins[k] = a.skin + "_p" + k; }       // every scatter shot throws pellets drawn as 4 variations of one piece
    Ammo[] first = { AMMO[0], AMMO[1], AMMO[2], AMMO[3], SHELL_MORTAR, SHELL_CARCASS, AMMO_BAR, SHELL_RODMAN, SHELL_JAIVANA, SHELL_MALLET }; AMMO_ITEMS = new Ammo[first.length + LATER.size()]; System.arraycopy(first, 0, AMMO_ITEMS, 0, first.length); for (int i = 0; i < LATER.size(); i++) AMMO_ITEMS[first.length + i] = LATER.get(i);
    AMMO[0].mask = C_SM | C_BO; AMMO[1].mask = C_SM | C_BO | C_GI; AMMO[2].mask = C_SM | C_BO; AMMO_BAR.mask = C_SM | C_BO; SHELL_MORTAR.mask = C_MO; SHELL_CARCASS.mask = C_MO | C_BO;
    for (int i = 0; i < AMMO_ITEMS.length; i++) AMMO_ITEMS[i].index = i;
  }
  /** {size, val} of each ammo item (AMMO_META) */
  /** the projectiles as solid bodies: {radius m (bar: its length), mass kg, 2D stack area per piece m2 (circle = pi r2 / 0.906: hexagonal packing leaves 9.4% empty; chain and bar from their shape), loose-shot threat 0..1}.
   *  Same order as AMMO_ITEMS (the powder keg is not in the table: its old size of 3 round shots is kept). */
  static final double[][] SHOT_PHYS0 = { { 0.06, 5.4, 0.013 }, { 0.09, 19.0, 0.028 }, { 0.07, 8.0, 0.022 }, { 0.12, 20.0, 0.039 }, { 0.165, 90.0, 0.094 }, { 0.127, 45.0, 0.056 }, { 0.30, 11.0, 0.045 }, { 0.254, 450.0, 0.224 }, { 0.14, 165.0, 0.068 }, { 0.457, 1330.0, 0.724 } };
  public static final double[][] SHOT_PHYS = new double[AMMO_ITEMS.length][]; static { for (int i = 0; i < SHOT_PHYS.length; i++) SHOT_PHYS[i] = i < SHOT_PHYS0.length ? SHOT_PHYS0[i] : new double[] { AMMO_ITEMS[i].rad, AMMO_ITEMS[i].kg, AMMO_ITEMS[i].area }; }
  /** metres of a ship pixel: 26 px = 1 m */
  public static final double PX_PER_M = 26;
  /** the space one round shot takes (m2); the ammo "unit" of the game is one round shot */
  public static final double UNIT_M2 = SHOT_PHYS[0][2];
  /** how many pieces of item `i` a floor of `areaM2` holds: floor(area x 0.906 / (pi r2)) for balls, area / stack area for the irregular ones */
  public static int packCount(int i, double areaM2) { double[] p = SHOT_PHYS[i]; boolean ball = i < 10 ? (i == 0 || i == 1 || i == 4 || i == 5 || i == 7 || i == 8 || i == 9) : AMMO_ITEMS[i].ball; return (int) Math.floor((ball ? areaM2 * 0.906 / (Math.PI * p[0] * p[0]) : areaM2 / p[2]) + 1e-9); }
  /** {size, val} of each ammo item: size in units (1 unit = the stack area of a round shot), taken from SHOT_PHYS */
  static final double[][] AMMO_META0 = { { 1, 1 }, { Math.round(SHOT_PHYS[1][2] / UNIT_M2 * 10) / 10.0, 3 }, { Math.round(SHOT_PHYS[2][2] / UNIT_M2 * 10) / 10.0, 2 }, { 3, 4 }, { Math.round(SHOT_PHYS[4][2] / UNIT_M2 * 10) / 10.0, 6 }, { Math.round(SHOT_PHYS[5][2] / UNIT_M2 * 10) / 10.0, 7 }, { Math.round(SHOT_PHYS[6][2] / UNIT_M2 * 10) / 10.0, 2 }, { Math.round(SHOT_PHYS[7][2] / UNIT_M2 * 10) / 10.0, 9 }, { Math.round(SHOT_PHYS[8][2] / UNIT_M2 * 10) / 10.0, 8 }, { Math.round(SHOT_PHYS[9][2] / UNIT_M2 * 10) / 10.0, 10 } };
  public static final double[][] AMMO_META = new double[AMMO_ITEMS.length][]; static { for (int i = 0; i < AMMO_META.length; i++) AMMO_META[i] = i < AMMO_META0.length ? AMMO_META0[i] : new double[] { Math.max(0.1, Math.round(SHOT_PHYS[i][2] / UNIT_M2 * 10) / 10.0), AMMO_ITEMS[i].val }; }
  static final String[] AMMO_AB0 = { "ROUND", "HEAVY", "CHAIN", "KEG", "MORTAR", "CARCASS", "BAR", "RODMAN", "JAIVANA", "MALLET" };
  public static final String[] AMMO_AB = new String[AMMO_ITEMS.length]; static { for (int i = 0; i < AMMO_AB.length; i++) AMMO_AB[i] = i < AMMO_AB0.length ? AMMO_AB0[i] : AMMO_ITEMS[i].name.toUpperCase(); }

  /** a gun type. Numbers the JS leaves out are NaN. */
  /** which crane a gun's loading uses: the Mallet and the Rodman (a massive gun) have their own; any other gun whose ordinary ball is more than a team of eight can carry (GunCrew.MAX_TEAM x TEAM_EACH) is loaded with the lighter copy of the Mallet crane; null = the crew lifts the shot by hand */
  public static String craneKey(Cannon t) { if (t == null) return null; if ("mallet".equals(t.art) || "rodman".equals(t.art)) return t.art; if (t.byHand) return null; return t.ballKg > GunCrew.MAX_TEAM * GunCrew.TEAM_EACH ? "derrick" : null; }
  public static final class Cannon {
    public String name, look, art, art0, art2, art3, sideArt, blastName, wikiArt; public Ammo shell, alt;
    public double dr, mass, hp, len, wid, dmg, spd, reload, cost, cal, space, decks, rec = UNDEF, emin = UNDEF, emax = UNDEF, ph = UNDEF, trail = UNDEF, sk = UNDEF;
    public boolean byHand = false;                    // its heavy load is many small stones, shovelled and carried in by hand (never hoisted by a crane)
    public double ballKg = 0;                         // the real mass of the gun's ordinary ball in kg (0 = worked out from the calibre): the crew lifts and carries that
    public String metal = "cast iron";               // what the barrel is made of (bronze, cast iron, wrought iron, steel): friction against the shot decides how it spins on leaving
    public java.util.Set<String> only = null;           // a gun that takes only these shots (by name), whatever its class says: what its own age and crew could load
    public int cls = 0; public boolean limited = false;   // gun class for the later shots (C_SM, C_BO, C_MO, C_GI; 0 = a stock gun with its own rules); limited: the bore caps the shot mass
    public boolean sideSet = false, side = true, fwd = false, forged = false; public int index;
    public int allow = 0x7F;                         // forged guns: bit i = the gun is rated for AMMO_ITEMS[i] (the player chose)
    public double ratio, burst, bang = 1, bore, foul = 1, wind = 0.1, pk;   // forged guns: per-shot burst chance, size of the blast if it bursts, bore (px), how fouling the powder is, windage, peak pressure
    public String[] objs = new String[4];            // shot picture by ammo slot (objs: {0: "BallSmall"})
    public double recoil() { return tr(rec) ? rec : 1; }
    public double ph() { return tr(ph) ? ph : 9; }
    /** how the barrel is raised in real life: 0 = a screw or a yoke (any angle), otherwise the barrel moves in steps of this many degrees (quoin notches, ratchet teeth) */
    public double estep = 0;
    public boolean screw = false;           // raised by an elevating screw with a quoin driven under the breech to take the weight (the Mallet's way): a big lobbing gun on a fixed bed
    public double quoinStep = 5;            // the quoin is cut in steps of this many degrees; the crew drives the one a step bigger than the aim
    public double eMin() { return !def(emin) ? 5 : emin; }
    public double eMax() { return !def(emax) ? 90 : emax; }
    Cannon(String name, double dr, double mass, double hp, double len, double wid, double dmg, double spd, double reload, double cost, double cal, double space, double decks) {
      this.name = name; this.dr = dr; this.mass = mass; this.hp = hp; this.len = len; this.wid = wid; this.dmg = dmg; this.spd = spd; this.reload = reload; this.cost = cost; this.cal = cal; this.space = space; this.decks = decks; }
  }
  /** slot 7 was a lone "Basilisk"; basilisk is a kind of gun, not one gun, so the slot is empty and old saves get the Queen Elizabeth's Pocket Pistol (the first basilisk) instead */
  public static final int OLD_BASILISK = 7, POCKET_PISTOL = 28;
  public static final Cannon[] CANNONS = new Cannon[12 + 16 + 1 + 23 + 28];       // 0..11 the stock guns, 12..27 the guns cast in the artillery forge (Forge.java), 28.. stock guns added later (so saved ships with forged guns keep their numbers)
  static Cannon C(int i, String n, double dr, double mass, double hp, double len, double wid, double dmg, double spd, double reload, double cost, double cal, double space, double decks) { Cannon c = new Cannon(n, dr, mass, hp, len, wid, dmg, spd, reload, cost, cal, space, decks); c.index = i; CANNONS[i] = c; return c; }
  static {
    { Cannon c = C(0, "Swivel gun", 0.193, 0.001, 35, 28, 6, 0.85, 0.8, 0.75, 100, 0.7, 14, 1); c.objs[0] = "BallSmall"; c.sideArt = "gun_swivel"; }
    { Cannon c = C(1, "Culverin", 0.187, 0.025, 60, 38, 8, 1.00, 1.0, 1.00, 200, 1.0, 16, 1); c.art = "culverin"; c.sideArt = "gun_culverin"; }
    { Cannon c = C(2, "Long gun", 0.19, 0.035, 85, 50, 10, 1.30, 1.28, 1.50, 380, 1.2, 18, 1); c.sideArt = "gun_long"; }
    { Cannon c = C(3, "Carronade", 0.432, 0.02, 75, 26, 15, 1.90, 0.62, 0.90, 280, 1.5, 22, 1); c.rec = 1.2; c.objs[2] = "BallChain4"; c.blastName = "carronade"; c.sideArt = "gun_carronade"; c.sk = 1.5; }
    { Cannon c = C(4, "Bombard", 0.621, 0.09, 130, 42, 20, 2.70, 0.55, 2.60, 520, 1.9, 30, 1); c.rec = 1.8; c.emin = 5; c.emax = 60; c.blastName = "bombard"; c.sideArt = "gun_naval_bombard"; }
    { Cannon c = C(5, "36-pounder", 0.185, 0.04, 150, 70, 14, 2.40, 1.6, 2.20, 680, 1.55, 28, 1); c.rec = 1.6; c.emin = 0; c.emax = 50; c.sideArt = "gun_long"; c.sk = 1.08; }
    { Cannon c = C(6, "Mortar", 0.688, 0.036, 150, 30, 26, 1.00, 0.85, 3.50, 1100, 1.7, 44, 2); c.rec = 2.2; c.emin = 55; c.emax = 88; c.shell = SHELL_MORTAR; c.sideSet = true; c.side = false; }
    { Cannon c = C(8, "Carcass mortar", 0.632, 0.013, 140, 30, 26, 0.6, 0.85, 5.0, 1300, 1.5, 44, 2); c.rec = 2.0; c.emin = 55; c.emax = 88; c.shell = SHELL_CARCASS; c.sideSet = true; c.side = false; }
    { Cannon c = C(9, "Mallet's mortar", 0.864, 0.43, 520, 75, 44, 1.0, 0.9, 14, 7500, 1.8, 125, 3); c.rec = 3.0; c.emin = 45; c.emax = 85; c.shell = SHELL_MALLET; c.sideSet = true; c.side = false; c.look = "mallet"; c.ph = 29.6; c.art = "mallet"; c.art2 = "mallet_c"; c.fwd = true; c.blastName = "mallet"; }
    { Cannon c = C(10, "Jaivana", 0.199, 0.7, 480, 173.4, 22, 2.0, 2.6, 10, 6500, 1.3, 262, 2); c.rec = 7.0; c.emin = -4; c.emax = 12; c.shell = SHELL_JAIVANA; c.sideSet = true; c.side = false; c.look = "jaivana"; c.ph = 113.8; c.trail = 93; c.art = "jaivana"; c.art2 = "jaivana_c"; }
    { Cannon c = C(11, "20-inch Rodman Columbiad", 0.7, 0.82, 600, 170, 55, 2.4, 1.9, 16, 9500, 1.7, 225, 2); c.rec = 4.4; c.emin = 0; c.emax = 35; c.shell = SHELL_RODMAN; c.alt = AMMO[0]; c.sideSet = true; c.side = false; c.look = "rodman"; c.ph = 80; c.trail = 50; c.art0 = "rodman_s"; c.art = "rodman"; c.art2 = "rodman_c"; c.art3 = "rodman_k"; c.blastName = "rodman"; }
    { Cannon c = C(28, "Queen Elizabeth's Pocket Pistol", 0.19, 0.075, 260, 205.9, 12, 1.7, 1.44, 3.0, 3500, 1.1, 110, 1); c.rec = 2.0; c.emin = 0; c.emax = 15; c.estep = 2; c.sideSet = true; c.side = false; c.ph = 45.8; c.art0 = "pocketpistol_b"; c.art = "pocketpistol"; c.art2 = "pocketpistol_c"; }       // 1544 bronze basilisk, 24 ft, bore 4.75 in, 10-12 lb ball, trunnions at its centre of gravity; stats, weight (6 t barrel + about 1.5 t of oak carriage, on the Rodman scale: 82 t = 0.75) and elevation are first guesses
  }
  /** the 1868 Perm Tsar Cannon is a late-1800s gun; set to false to take it out of the game */
  public static final boolean PERM_TSAR = true;
  static {
    { Cannon c = C(29, "Tsar Cannon", 0.2, 0.393, 534, 150.6, 33.8, 2.61, 0.7, 14.6, 10262, 1.9, 177, 3); c.cls = C_BO; c.rec = 2.2; c.emin = 5; c.emax = 45; c.estep = 5; c.sideSet = true; c.side = false; c.ph = 130.9; c.art0 = "tsar_b"; c.art = "tsar"; c.art2 = "tsar_c"; }   // 1586, 890 mm, 39312 kg, ball 800 kg
    { Cannon c = C(30, "Pumhart von Steyr", 0.2, 0.08, 492, 73, 24.8, 2.55, 0.5, 20, 3670, 1.9, 52, 3); c.cls = C_BO; c.rec = 1.2; c.emin = 20; c.emax = 20; c.estep = 5; c.sideArt = "gun_bombard"; c.sideSet = true; c.side = false; c.ph = 23.9; c.art0 = "pumhart_b"; c.art = "pumhart"; c.art2 = "pumhart_c"; }   // 1410, 820 mm, 8000 kg, ball 690 kg
    { Cannon c = C(31, "Basilic", 0.2, 0.17, 447, 231.2, 21.4, 2.46, 0.7, 19.7, 5032, 1.9, 88, 3); c.cls = C_BO; c.rec = 1.5; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1453, 745 mm, 17000 kg, ball 544 kg
    { Cannon c = C(32, "Faule Mette", 0.2, 0.088, 441, 86, 27.1, 2.27, 0.91, 20, 2773, 1.9, 55, 3); c.cls = C_BO; c.rec = 1.3; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1411, 735 mm, 8750 kg, ball 341 kg
    { Cannon c = C(33, "Malik-i-Maidan", 0.2, 0.55, 420, 125.5, 42.3, 2.22, 0.7, 14.6, 11900, 1.9, 240, 3); c.cls = C_BO; c.rec = 2.7; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1549, 700 mm, 55000 kg, ball 300 kg
    { Cannon c = C(34, "Dulle Griet", 0.2, 0.125, 396, 140.4, 25.5, 2.27, 0.77, 19.5, 3470, 1.9, 69, 3); c.cls = C_BO; c.rec = 1.4; c.emin = 12; c.emax = 12; c.estep = 5; c.sideArt = "gun_bombard"; c.sideSet = true; c.side = false; c.ph = 40.3; c.art0 = "dulle_griet_b"; c.art = "dulle_griet"; c.art2 = "dulle_griet_c"; c.art3 = "dulle_griet_k"; }   // early 15th c. (1430), 640 mm, about 12500 kg (the quoted 16400 kg does not fit its dimensions), ball 330 kg
    { Cannon c = C(35, "Thanjavur Cannon", 0.2, 0.21, 441, 222.8, 27, 2.20, 0.75, 18.7, 5390, 1.69, 107, 3); c.cls = C_BO; c.rec = 1.6; c.emin = 5; c.emax = 45; c.estep = 5; c.sideArt = "gun_bombard"; c.sideSet = true; c.side = false; c.ph = 73.1; c.art0 = "thanjavur_b"; c.art = "thanjavur"; c.art3 = "thanjavur_k"; }   // 1620, ~480 mm bore (est.), ~21 t, ball ~290 kg (est.), v ~150 m/s (est.); stats scaled from the Dardanelles Gun by mass (x1.23): hp, reload, cost, space, wid; cal from the bore; set in an earth-and-brick rampart
    { Cannon c = C(36, "Dardanelles Gun", 0.2, 0.171, 381, 146.1, 29.6, 2.23, 0.74, 16.9, 4333, 1.9, 88, 3); c.cls = C_BO; c.rec = 1.5; c.emin = 5; c.emax = 5; c.estep = 5; c.sideArt = "gun_bombard"; c.sideSet = true; c.side = false; c.ph = 42.1; c.art0 = "dardanelles_b"; c.art = "dardanelles"; c.art2 = "dardanelles_c"; c.art3 = "dardanelles_k"; c.wikiArt = "dardanelles_w"; }   // 1464, 635 mm, 17069 kg, ball 306.6 kg
    { Cannon c = C(37, "Mortier monstre", 0.2, 0.077, 366, 37, 45, 2.42, 0.54, 14.6, 3050, 1.9, 51, 3); c.cls = C_MO; c.rec = 1.2; c.emin = 45; c.emax = 85; c.estep = 5; c.sideSet = true; c.side = false; }   // 1832, 610 mm, 7750 kg, ball 500 kg
    { Cannon c = C(38, "Galeazzesca Vittoriosa", 0.2, 0.087, 318, 84, 39, 2.08, 0.7, 16.9, 2367, 1.76, 54, 2); c.cls = C_BO; c.rec = 1.3; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1471, 530 mm, 8700 kg, ball 209 kg
    { Cannon c = C(39, "Faule Grete", 0.2, 0.043, 312, 70.5, 19.2, 2.0, 0.7, 19.5, 1370, 1.74, 40, 2); c.cls = C_BO; c.rec = 1.1; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1409, 520 mm, 4300 kg, ball 170 kg
    { Cannon c = C(40, "Grose Bochse", 0.2, 0.07, 312, 84.6, 19.2, 2.07, 0.7, 20, 2000, 1.74, 48, 2); c.cls = C_BO; c.rec = 1.2; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1408, 520 mm, 7000 kg, ball 200 kg
    { Cannon c = C(41, "Mons Meg", 0.2, 0.066, 312, 114.5, 13.5, 2.01, 0.94, 18.8, 1845, 1.74, 46, 2); c.cls = C_BO; c.rec = 1.2; c.emin = 15; c.emax = 15; c.estep = 5; c.sideArt = "gun_bombard"; c.sideSet = true; c.side = false; c.ph = 40.5; c.art = "basilisk"; c.art2 = "basilisk_c"; }   // 1449, 520 mm, 6600 kg, ball 175 kg
    { Cannon c = C(42, "Knights Hospitaller Bombard", 0.2, 0.033, 306, 96, 38, 2.17, 0.7, 16.9, 1445, 1.72, 40, 2); c.cls = C_BO; c.rec = 1.1; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1480, 510 mm, 3325 kg, ball 260 kg
    { Cannon c = C(43, "20-inch Dahlgren", 0.2, 0.454, 304, 88, 38, 2.42, 1.35, 7.9, 10541, 1.72, 201, 2); c.cls = C_GI; c.rec = 2.4; c.emin = -5; c.emax = 15; c.estep = 0; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Chilled iron shot", "Common shell", "Blind shell", "Blank charge", "Dahlgren 20-inch shot")); c.sideArt = "gun_long"; c.ph = 76.8; c.art = "dahlgren20"; c.art3 = "dahlgren20_k"; }   // 1864, 508 mm, 45359 kg, ball 490 kg
    if (PERM_TSAR) { Cannon c = C(44, "20-inch Perm Tsar Cannon", 0.2, 0.45, 304, 114, 38, 2.39, 1.88, 7.9, 10365, 1.72, 200, 2); c.cls = C_GI; c.rec = 2.4; c.emin = 0; c.emax = 30; c.estep = 0; c.sideArt = "gun_long"; }   // 1868, 508 mm, 45000 kg, ball 455 kg
    { Cannon c = C(45, "Roaring Meg", 0.2, 0.03, 234, 27, 29, 1.75, 0.7, 10.5, 900, 1.48, 40, 2); c.cls = C_MO; c.rec = 1.1; c.emin = 45; c.emax = 85; c.estep = 5; c.sideSet = true; c.side = false; }   // 1646, 390 mm, 800 kg, ball 90 kg
    { Cannon c = C(46, "Dal Madal Kaman", 0.2, 0.125, 171, 107.2, 20.3, 1.44, 0.7, 12.8, 2620, 1.27, 70, 1); c.cls = C_BO; c.rec = 1.4; c.emin = 40; c.emax = 40; c.estep = 5; c.sideArt = "gun_bombard"; }   // 1565, 286 mm, 12500 kg, ball 40 kg
    { Cannon c = C(47, "Kanone Greif", 0.2, 0.09, 168, 116, 21, 1.71, 1.6, 11.7, 2040, 1.26, 56, 1); c.cls = C_SM; c.rec = 1.3; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; }   // 1524, 280 mm, 9000 kg, ball 80 kg
    { Cannon c = C(48, "Zamzama", 0.2, 0.045, 144, 121.3, 16.9, 1.44, 1.99, 9.3, 1020, 1.18, 40, 1); c.cls = C_SM; c.rec = 1.1; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; }   // 1757, 240 mm, 4500 kg, ball 40 kg
    { Cannon c = C(49, "68-pounder", 0.2, 0.048, 123, 76, 15, 1.34, 2.2, 5.0, 1057, 1.11, 40, 1); c.cls = C_SM; c.rec = 1.1; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long";  }   // 1841, 206.2 mm, 4826 kg, ball 30.84 kg
    { Cannon c = C(50, "Jahan Kosha Cannon", 0.2, 0.075, 120, 150.3, 13.5, 0.97, 1.6, 11.7, 1536, 1.0, 50, 1); c.cls = C_SM; c.rec = 1.2; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; }   // 1637, 152 mm, 7500 kg, ball 12 kg
    { Cannon c = C(51, "Sebastopol Mortar", 0.2, 0.067, 252, 37, 31, 2.38, 0.7, 14.6, 2690, 1.54, 46, 2); c.cls = C_MO; c.rec = 1.2; c.emin = 45; c.emax = 85; c.estep = 5; c.sideSet = true; c.side = false; }   // 1868, 420 mm, 6700 kg, ball 450 kg
    { Cannon c = C(52, "Paixhans Gun", 0.2, 0.036, 132, 45, 16, 1.33, 1.6, 4.3, 900, 1.14, 40, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Round shot", "Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Quilted grapeshot", "Shrapnel shell", "Blank charge", "Paixhans shell")); c.rec = 1.1; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 28.2; c.art = "paixhans"; c.art3 = "paixhans_k"; }   // 1823, 220 mm, 3600 kg (sources 3400 to 3800), hollow shell 23 kg, solid shot 39 kg
    { Cannon c = C(53, "12-Pounder Napoleon", 0.2, 0.03, 120, 41, 10, 0.67, 2.2, 4.3, 900, 0.93, 40, 1); c.cls = C_SM; c.rec = 1.1; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; }   // 1857, 117 mm, 557 kg, shot 5.6 kg
    { Cannon c = C(54, "Armstrong 12-Pounder BL", 0.2, 0.03, 120, 45, 10, 0.62, 2.15, 3.3, 900, 0.85, 40, 1); c.cls = C_SM; c.rec = 1.1; c.emin = 0; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; }   // 1859, 76.2 mm, 406 kg, shot 4.85 kg
    { Cannon c = C(55, "32-pounder Shell Gun", 0.2, 0.0204, 100, 45, 14, 0.95, 1.85, 3.6, 700, 1.02, 30, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Round shot", "Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Quilted grapeshot", "Shrapnel shell", "Blank charge")); c.rec = 1.3; c.emin = -5; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 18.2; c.art = "dahlgren32"; c.art3 = "dahlgren32_k"; }   // 1850s, 6.4 in bore, 2041 kg (4500 lb), solid shot 14.75 kg, shell about 11 kg, ~370 m/s (est., fits 1756 yd at 5 deg)
    { Cannon c = C(56, "VIII-inch Dahlgren", 0.2, 0.0295, 125, 40, 15, 1.2, 1.4, 5.2, 1500, 1.11, 40, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 1.6; c.emin = -5; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 46.8; c.art = "dahlgren8"; c.art3 = "dahlgren8_k"; }   // 1850s, 8 in bore, 2948 kg (6500 lb), solid shot 29.5 kg (65 lb), shell 22.7 kg (50 lb), ~270 m/s (est., 7 lb charge)
    { Cannon c = C(57, "VIII-inch Dahlgren Rifle", 0.2, 0.0786, 220, 93.9, 20, 1.7, 1.8, 8.0, 4200, 1.11, 90, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Chilled head shot", "Long rifle shell", "Blank charge")); c.rec = 2.4; c.emin = -5; c.emax = 4; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 42.1; c.art = "dahlgren8r"; c.art3 = "dahlgren8r_k"; }   // 1876, XI-inch shell gun (1864) rebored and lined as an 8-inch rifle, 7861 kg (17,330 lb), 3.33 m, 180 lb (81.6 kg) projectile, 1200 ft/s at 20 lb of powder (measured)
    { Cannon c = C(58, "XI-inch Dahlgren", 0.2, 0.0712, 150, 115.3, 20, 1.55, 1.7, 7.0, 3200, 1.26, 85, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 2.0; c.emin = -5; c.emax = 14; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 41.1; c.art0 = "dahlgren11_s"; c.art = "dahlgren11"; c.art3 = "dahlgren11_k"; }   // 1856, 11 in bore, 7121 kg (15,700 lb), 4.09 m, solid shot 75.3 kg (166 lb), shell 60.6 kg, 20 lb charge, ~345 m/s (est., fits 3,650 yd at 15 deg)
    { Cannon c = C(59, "20-pounder Dahlgren Rifle", 0.2, 0.00608, 77, 32.7, 11, 0.89, 1.55, 3.4, 230, 0.87, 21, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge")); c.rec = 1.2; c.emin = -5; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 13.2; c.art = "dahlgren_r20"; c.art3 = "dahlgren_r20_k"; }   // 1860s, 4 in bore, 608 kg (1,340 lb), 20 lb shell, 2 lb charge, ~310 m/s (est., fits 1,960 yd at 6.5 deg)
    { Cannon c = C(60, "30-pounder Dahlgren Rifle", 0.2, 0.01452, 86, 66, 12, 1.0, 1.55, 4.0, 560, 0.89, 30, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge")); c.rec = 1.4; c.emin = -5; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 26.7; c.art = "dahlgren_r30"; c.art3 = "dahlgren_r30_k"; }   // 1860s, 4.2 in bore, 1452 kg (3,200 lb), 92 in, ~30 lb shell, ~3 lb charge (est.), ~310 m/s (est.)
    { Cannon c = C(61, "50-pounder Dahlgren Rifle", 0.2, 0.01631, 88, 76.7, 13, 1.16, 1.55, 4.6, 640, 0.94, 32, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge")); c.rec = 1.5; c.emin = -5; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 30.9; c.art0 = "dahlgren_r50_s"; c.art = "dahlgren_r50"; c.art3 = "dahlgren_r50_k"; }   // 1860s, 5.1 in bore, 1631 kg (3,596 lb), 107 in, ~50 lb shell, ~5 lb charge (est.), ~310 m/s (est.)
    { Cannon c = C(62, "80-pounder Dahlgren Rifle", 0.2, 0.03583, 109, 42.4, 16, 1.33, 1.34, 5.2, 1450, 1.0, 51, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge")); c.rec = 1.9; c.emin = -5; c.emax = 15; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 49.7; c.art0 = "dahlgren_r80_s"; c.art = "dahlgren_r80"; c.art3 = "dahlgren_r80_k"; }   // 1860s, 6 in bore, 3583 kg (7,900 lb, one account), 80 lb shot, 6 lb charge, ~268 m/s (est.)
    { Cannon c = C(63, "150-pounder Dahlgren Rifle", 0.2, 0.07257, 150, 100.4, 21, 1.6, 1.55, 6.1, 3040, 1.08, 86, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge", "Chilled iron shot")); c.rec = 2.4; c.emin = -5; c.emax = 12; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 35.8; c.art0 = "dahlgren_r150_s"; c.art = "dahlgren_r150"; c.art3 = "dahlgren_r150_k"; }   // 1860s, 7.5 in bore, ~7257 kg (about 16,000 lb), 140 in (est.), 150 lb shell, ~15 lb charge (est.), ~310 m/s (est.)
    { Cannon c = C(64, "XII-inch Dahlgren Rifle", 0.2, 0.20638, 297, 127.5, 36, 2.41, 1.32, 7.9, 9120, 1.31, 209, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge", "Chilled iron shot")); c.rec = 3.9; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 111.3; c.art = "dahlgren_r12in"; c.art3 = "dahlgren_r12in_k"; }   // 1864-67, 12 in bore, 20638 kg (45,500 lb), 178 in (est.), 619 lb Rodman shot, 35-55 lb charge, ~264 m/s (est.)
    { Cannon c = C(65, "12-pounder Dahlgren Howitzer (heavy)", 0.2, 0.0034, 74, 45.4, 10, 0.77, 1.44, 2.8, 150, 0.91, 18, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 1.06; c.emin = -5; c.emax = 20; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 54.1; c.art = "dahlgren_h12"; c.art3 = "dahlgren_h12_k"; c.art0 = "dahlgren_h12_s"; }   // 1849-60s, 4.62 in bore, 340 kg (750 lb), 63.5 in, 12 lb shell, 1 lb charge, ~288 m/s (est., fits 1,085 yd at 5 deg), 456 made
    { Cannon c = C(66, "12-pounder Dahlgren Howitzer (light)", 0.2, 0.00195, 72, 36.9, 10, 0.77, 1.13, 2.8, 150, 0.91, 16, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 0.99; c.emin = -5; c.emax = 20; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 44.3; c.art = "dahlgren_h12l"; c.art3 = "dahlgren_h12l_k"; }   // 1850s, 4.62 in bore, 195 kg (430 lb), 51.75 in, 10 oz charge, ~226 m/s (est.), 177 made
    { Cannon c = C(67, "12-pounder Dahlgren Howitzer (small)", 0.2, 0.00136, 71, 23.4, 9, 0.77, 0.88, 2.8, 150, 0.91, 16, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 0.95; c.emin = -5; c.emax = 20; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 29.5; c.art = "dahlgren_h12s"; c.art3 = "dahlgren_h12s_k"; }   // 1850s, 4.62 in bore, 136 kg (300 lb), 32.5 in, charge and ~176 m/s (est.), 23 made
    { Cannon c = C(68, "24-pounder Dahlgren Howitzer", 0.2, 0.0059, 76, 47.9, 11, 0.94, 1.04, 3.7, 218, 0.99, 21, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 1.16; c.emin = -5; c.emax = 20; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 57.2; c.art = "dahlgren_h24"; c.art3 = "dahlgren_h24_k"; c.art0 = "dahlgren_h24_s"; }   // 1849-60s, 5.82 in bore, 590 kg (1,300 lb), 67 in, 24 lb shell, 2 lb charge, ~209 m/s (est., fits 1,270 yd at 11 deg), 1,009 made; served on river gunboats
    { Cannon c = C(69, "12-pounder Dahlgren Boat Rifle", 0.2, 0.00399, 74, 45.4, 10, 0.73, 1.57, 2.5, 150, 0.84, 19, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Common shell", "Blind shell", "Shrapnel shell", "Canister", "Schenkl shell", "Hotchkiss shell", "Blank charge")); c.rec = 1.09; c.emin = -5; c.emax = 20; c.estep = 1.5; c.sideArt = "gun_long"; c.ph = 54.1; c.art = "dahlgren_h12r"; c.art3 = "dahlgren_h12r_k"; c.art0 = "dahlgren_h12r_s"; }   // 1860s, 3.4 in bore, 399 kg (880 lb), 63.5 in, ~4.5 kg shell (est.), 1 lb charge, ~314 m/s (est., fits 1,770 yd at 6 deg), 424 made
    { Cannon c = C(70, "X-inch Dahlgren", 0.2, 0.05443, 130, 104.6, 18, 1.51, 1.67, 6.4, 2240, 1.21, 69, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 2.0; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 49.1; c.art = "dahlgren10l"; c.art3 = "dahlgren10_k"; }   // 1855-64, 10 in bore, 5443 kg (12,000 lb), 146 in (est.), 124 lb (56.2 kg) solid shot or 101.5 lb shell, 12.5 lb charge, ~333 m/s with shot (est., fitted to 3,000 yd at 11 deg), 10 made
    { Cannon c = C(71, "X-inch Dahlgren (heavy)", 0.2, 0.07484, 152, 103.8, 21, 1.65, 2.0, 7.0, 3150, 1.21, 88, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Chilled iron shot", "Blank charge")); c.rec = 2.3; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 48.8; c.art = "dahlgren10"; c.art3 = "dahlgren10_k"; }   // 1862-65, 10 in bore, 7484 kg (16,500 lb), 145 in, 124 lb (56.2 kg) shot, 18 lb charge, ~400 m/s with shot (est.), 34 made; built to throw shot at armour
    { Cannon c = C(72, "IX-inch Dahlgren", 0.2, 0.04082, 115, 93.9, 16, 1.38, 1.76, 5.8, 1670, 1.16, 56, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 1.8; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 48.6; c.art = "dahlgren9"; c.art3 = "dahlgren10_k"; }   // 1855-64, 9 in bore, 4082 kg (9,000 lb), 131 in, 90 lb (40.8 kg) solid shot or 73.5 lb shell, 13 lb charge, ~352 m/s (est., fitted to 3,450 yd at 15 deg), 1,185 made
    // barrel metals (the museum record of each gun): the rest are cast iron
    for (int i : new int[] { 0, 1, 28, 29, 31, 32, 33, 36, 37, 38, 47, 48, 50, 53, 65, 66, 67, 68, 69 }) CANNONS[i].metal = "bronze";
    for (int i : new int[] { 9, 10, 30, 34, 35, 39, 40, 41, 42, 46 }) if (CANNONS[i] != null) CANNONS[i].metal = "wrought iron";
    CANNONS[54].metal = "steel";
    // the price follows the metal: a gun was bought by the tonne (cast iron about 150 per tonne, hooped wrought iron more for the smith's work, bronze about five times iron); one game mass unit is 100 tonnes.
    // The heavy guns are not weakened, they cost what their metal cost (a price is only ever raised to that floor)
    for (Cannon c : CANNONS) if (c != null && c.mass >= 0.05) { double perT = "bronze".equals(c.metal) ? 480 : "wrought iron".equals(c.metal) ? 220 : 150; c.cost = Math.max(c.cost, Math.round(c.mass * 100 * perT / 10) * 10); }
    { double[][] fast = { { 4, 2.0 }, { 29, 2.0 }, { 30, 2.33 }, { 31, 1.6 }, { 32, 1.26 }, { 33, 1.6 }, { 34, 1.65 }, { 35, 1.8 }, { 36, 2.0 }, { 37, 2.16 }, { 38, 1.6 }, { 39, 1.6 }, { 40, 1.6 }, { 41, 1.22 }, { 42, 1.6 }, { 45, 1.6 }, { 46, 1.6 }, { 51, 1.6 } };
      for (double[] f : fast) if (CANNONS[(int) f[0]] != null) CANNONS[(int) f[0]].spd *= f[1]; }       // the bombards and the old great guns reached only 800-1700 px (a ship is 1400 long): scaled so each carries about 4000 px, as far as a culverin or a long gun
    { double[][] bal = { { 3, 1.404 }, { 6, 1.181 }, { 8, 1.181 }, { 10, 0.463 }, { 11, 0.942 }, { 44, 0.845 }, { 48, 0.877 }, { 49, 0.793 }, { 53, 0.793 }, { 54, 0.812 }, { 55, 0.943 }, { 71, 0.873 }, { 72, 0.992 }, { 73, 0.843 } };
      for (double[] f : bal) if (CANNONS[(int) f[0]] != null) CANNONS[(int) f[0]].spd *= f[1]; }       // balance of reach: nothing carries past about 9000 px (the Jaivana reached 23000, the Napoleon 14000), and the carronade (1800) and the mortars (4000) are short but no longer hopeless
    { String[] stoneOnly = { "Stone ball", "Blank charge" }; int[] stoneGuns = { 30, 31, 32, 34, 35, 36, 38, 39, 40, 42 }, ironToo = { 33, 41, 46 };
      for (int i : stoneGuns) if (CANNONS[i] != null) CANNONS[i].only = new java.util.HashSet<>(java.util.Arrays.asList(stoneOnly));
      for (int i : ironToo) if (CANNONS[i] != null) CANNONS[i].only = new java.util.HashSet<>(java.util.Arrays.asList("Stone ball", "Round shot", "Blank charge"));
      Cannon r = CANNONS[11]; if (r != null) { r.cls = C_GI; r.shell = null; r.alt = null; SHELL_RODMAN.gun = 11; r.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Rodman shot", "Common shell", "Blind shell", "Shrapnel shell", "Canister", "Hot shot", "Blank charge")); } }       // the stone guns take stone (and the iron ones an iron ball too); the Rodman is a columbiad: solid shot and shell
    for (int i = 12; i < CANNONS.length; i++) { Cannon c = CANNONS[i]; if (c != null && !c.forged && c.emin == c.emax && c.emin < 45 && c.emin > 0) { double f = c.emin; c.screw = true; c.estep = 0; c.emin = 0; c.emax = f; } }       // the guns built at one fixed angle get an elevating screw with a quoin, so they can aim a little (the ones that already aim keep their own way)
    { Cannon th = CANNONS[35]; if (th != null) { th.screw = true; th.estep = 0; th.emin = 0; th.emax = 45; } }       // the Thanjavur lies in its bank: it starts flat (0) and is raised on the screw, never lower than the bank
    CANNONS[29].byHand = true;                       // the Tsar's stone grapeshot is shovelled in by hand
    for (Ammo a : LATER) { if (a.name.equals("Stone grapeshot")) CANNONS[29].shell = a; if (a.name.equals("Blank charge")) CANNONS[29].alt = a; }       // and it is the only thing the Tsar throws
    { Cannon c = C(73, "XIII-inch Dahlgren", 0.2, 0.1633, 250, 115.9, 31, 1.91, 2.07, 7.4, 7140, 1.37, 170, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Chilled iron shot", "Common shell", "Blind shell", "Hot shot", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 3.5; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 101.2; c.art = "dahlgren13"; c.art3 = "dahlgren13_k"; }   // 1861-62 experimental, 13 in bore, 16,329 kg (36,000 lb), 162 in (est.), 276 lb (125.2 kg) solid shot or 216.5 lb shell, 40 lb charge, ~415 m/s (est., energy scaled from the XV-inch)
    { Cannon c = C(74, "XV-inch Dahlgren", 0.2, 0.1905, 280, 115.9, 34, 2.18, 1.54, 8.1, 8400, 1.48, 195, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Chilled iron shot", "Common shell", "Blind shell", "Hot shot", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 3.7; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 101.2; c.art = "dahlgren15"; c.art3 = "dahlgren15_k"; }   // 1862-64, 15 in bore, 19,051 kg (42,000 lb), 162 in (est.), 440 lb (199.6 kg) solid shot or 352 lb shell, 35 lb charge, ~307 m/s (est., fitted to 2,100 yd at 7 deg), 34 made
    { Cannon c = C(75, "XV-inch Dahlgren (long)", 0.2, 0.195, 285, 127.5, 34.5, 2.18, 1.58, 8.1, 8600, 1.48, 200, 2); c.cls = C_GI; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Heavy shot", "Chilled iron shot", "Common shell", "Blind shell", "Hot shot", "Shrapnel shell", "Canister", "Blank charge")); c.rec = 3.8; c.emin = -5; c.emax = 15; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 111.3; c.art = "dahlgren15l"; c.art3 = "dahlgren15l_k"; }   // 1864-72, 43,000 lb, 178 in (est., 16 in longer than the Passaic gun so the muzzle clears the turret port), ~317 m/s (est.), 86 made
    { Cannon c = C(76, "Prussian 25-pounder Bomb Cannon", 0.2, 0.02676, 99, 76.1, 14.3, 1.35, 1.5, 5.0, 1060, 1.15, 42, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Round shot", "Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 1.7; c.emin = -5; c.emax = 12; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 78.2; c.art0 = "paix_prus_b"; c.art = "paix_prus"; c.art3 = "paix_prus_k"; }   // 223 mm bore (est.), 2676 kg and 2.70 m (est., from the engraving's proportions), hollow shell 23 kg, solid shot 39.6 kg, wheeled carriage with a long trail
    { Cannon c = C(77, "French 22 cm Bomb Cannon (stone mount)", 0.2, 0.036, 110, 75.3, 15.7, 1.36, 1.6, 5.4, 1455, 1.14, 51, 1); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Round shot", "Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 1.9; c.emin = -5; c.emax = 12; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 41.1; c.art = "paix_fr"; c.art3 = "paix_fr_k"; }   // 220 mm, ~3600 kg (as the Paixhans gun), 2.67 m (est.), hollow shell 23 kg, solid shot 38 kg, cast-iron A-frame on an iron slide turning on a front pivot
    { Cannon c = C(78, "Russian 3-pood Bomb Cannon", 0.2, 0.06388, 140, 107.2, 19.6, 1.63, 1.45, 6.1, 2670, 1.25, 78, 2); c.cls = C_SM; c.only = new java.util.HashSet<>(java.util.Arrays.asList("Round shot", "Heavy shot", "Common shell", "Blind shell", "Hot shot", "Canister", "Double canister", "Shrapnel shell", "Blank charge")); c.rec = 2.3; c.emin = -3; c.emax = 10; c.estep = 1.0; c.sideArt = "gun_long"; c.ph = 125.3; c.art = "paix_ru"; c.art3 = "paix_ru_k"; }   // 1864 fortress model: 273 mm (10.75 in) bore, 390 poods (6388 kg), shell 3 poods (49.1 kg), solid shot 72.6 kg; length ~3.8 m is solved from the weight; iron cheek-plate carriage on a front truck wheel and rear skid (hand-built)
    { Cannon c = C(79, "Bomb-vessel bombard", 0.2, 0.05, 200, 44, 26, 1.7, 0.85, 7.0, 2400, 1.6, 70, 2); c.cls = C_MO; c.rec = 1.6; c.emin = 45; c.emax = 75; c.estep = 5; c.sideSet = true; c.side = false; c.ph = 21.3; c.art = "bomb_vessel"; c.art2 = "bomb_vessel_c"; c.sideArt = "gun_bomb_vessel"; c.blastName = "bombard"; }   // the big naval bombard of the bomb ketches and galiots: a long mortar on a deck bed, too big for a port
    { double[][] kg = { { 11, 490 }, { 29, 800 }, { 30, 690 }, { 31, 544 }, { 32, 341 }, { 33, 300 }, { 34, 330 }, { 52, 39 }, { 55, 14.75 }, { 56, 29.5 }, { 57, 81.6 }, { 58, 75.3 }, { 59, 9.07 }, { 60, 13.6 }, { 61, 22.7 }, { 62, 36.3 }, { 63, 68 }, { 64, 281 }, { 65, 5.4 }, { 66, 5.4 }, { 67, 5.4 }, { 68, 10.9 }, { 69, 4.5 }, { 70, 56.2 }, { 71, 56.2 }, { 72, 40.8 }, { 73, 125.2 }, { 74, 199.6 }, { 75, 199.6 }, { 76, 39.6 }, { 77, 38.0 }, { 78, 72.6 }, { 35, 300 }, { 36, 306.6 }, { 37, 500 }, { 38, 209 }, { 39, 170 }, { 40, 200 }, { 41, 175 }, { 42, 260 }, { 43, 490 }, { 44, 455 }, { 45, 90 }, { 46, 40 }, { 47, 80 }, { 48, 40 }, { 49, 30.84 }, { 50, 12 }, { 51, 450 } };
      for (double[] r : kg) if (CANNONS[(int) r[0]] != null) CANNONS[(int) r[0]].ballKg = r[1]; }          // the real balls of the historic guns (the figures of the gun list), so the crew has the true weight to lift
    for (int i : new int[] { 0, 1, 2, 3, 5, 28 }) { Cannon c = CANNONS[i]; c.cls = C_SM; c.limited = true; }
    CANNONS[4].cls = C_BO; CANNONS[4].limited = true;
  }
  /** is the shot an explosive one (a shell, a carcass, a powder keg) */
  public static boolean explosive(Ammo a) { return a != null && (a.blast != null || a.fire != null); }
  /** may this gun fire this shot at all? Stock guns: explosives only from the bombard (the mortars have their own shells), heavy shot only from guns larger than a culverin.
   *  Forged guns: what the player rated them for in the forge. */
  /** the blast of a powder keg thrown overboard as a mine: {radius, damage, push} (a keg holds about 30 kg of powder) */
  public static final double[] MINE_BLAST = { 95, 150, 2.4 };
  public static final int KEG = 3;
  /** the shot a gun actually fires when `sel` is selected: a gun with one fixed shell fires it, except that a gun that also takes one ordinary shot (the Columbiad: round shot and shells) fires that when it is the one selected */
  public static Ammo shotFor(Cannon c, int sel) { return shotFor(c, sel >= 0 && sel < AMMO_ITEMS.length ? AMMO_ITEMS[sel] : AMMO_ITEMS[0]); }
  public static Ammo shotFor(Cannon c, Ammo a) { if (c.shell == null) return a; return c.alt != null && a == c.alt ? a : c.shell; }
  /** the guns that can fire a shot (the built-in ones and the forged designs) */
  public static List<Cannon> firedBy(Ammo a) { ArrayList<Cannon> l = new ArrayList<>(); for (Cannon c : CANNONS) if (c != null && accepts(c, a)) l.add(c); return l; }
  /** the shots a gun can fire, and the ones it cannot (the powder keg is a mine, not a shot, so it is in neither) */
  public static List<Ammo> shotsOf(Cannon c, boolean can) { ArrayList<Ammo> l = new ArrayList<>(); for (Ammo a : AMMO_ITEMS) { if (a == AMMO[KEG]) continue; if (accepts(c, a) == can) l.add(a); } return l; }
  public static boolean accepts(Cannon c, Ammo a) {
    if (a == AMMO[KEG]) return false;               // nobody shoots a powder keg from a gun: it is thrown overboard as a mine
    if (a.gun >= 0) return c.index == a.gun;          // a shot made for one gun
    if (c.only != null && !c.only.contains(a.name)) return false;
    if (c.shell != null) return a == c.shell || (c.alt != null && a == c.alt);
    if (c.forged) return a.index >= 0 && a.index < 7 && (c.allow >> a.index & 1) != 0;
    if (c.cls != 0 && (a.index >= 10 || !c.limited)) { if (a.index < 0 || (a.index >= 7 && a.index < 10)) return false; return (a.mask & c.cls) != 0 && (!c.limited || a.kg <= c.cal * c.cal * c.cal * 10); }      // the later guns and shots go by class; the shot's mass must fit the bore of the older guns
    if (a.index >= 7) return false; if (explosive(a)) return c.index == 4; if (a == AMMO[1]) return c.cal > 1.0001; return true;
  }
  /** historic elevation range and the way each gun is raised: {min, max, step} in degrees. Ship guns stand on quoins (about 1.5 deg a notch) and rise to 15 deg at most; mortars sit at 45 deg or above; screws raise the carronade and the Jaivana continuously; the Rodman's bar clicks over a ratchet */
  static final double[][] HIST = { { 0, 45, 0 }, { 0, 15, 1.5 }, { 0, 15, 1.5 }, { 0, 15, 0 }, { 5, 45, 5 }, { 0, 15, 1.5 }, { 45, 75, 5 }, { 0, 20, 2 }, { 45, 75, 5 }, { 40, 50, 5 }, { -4, 12, 0 }, { -6, 25, 0 } };
  static { for (int i = 0; i < HIST.length && i < CANNONS.length; i++) { Cannon c = CANNONS[i]; if (c == null || c.forged) continue; c.emin = HIST[i][0]; c.emax = HIST[i][1]; c.estep = HIST[i][2]; } }
  public static boolean fwdOnly(Cannon t, boolean hasBand) { return t.fwd || ("culverin".equals(t.art) && !hasBand) || "thanjavur".equals(t.art) || "dardanelles".equals(t.art) || t.name != null && t.name.startsWith("Mons Meg"); }      // guns that cannot be turned (no wheels: ramparts, carts, fixed frames) keep the direction they were set in the shipyard: the ship's bow

  /** the angle a gun rests at when nobody has aimed it: 45 deg for the old default, but a lobbing gun that can rise to 40+ deg rests lower (a third of the way up its arc) so it does not point at the sky */
  public static double restAim(Cannon t) { if (t.screw && Jx.def(t.emin)) return t.emin; return t.emax >= 40 && t.emin < 45 && Jx.def(t.emin) ? t.emin + 0.4 * (t.emax - t.emin) : 45; }
  public static double portSize(Cannon t) { return t.wid + 8; }
  public static double bandBarrel(Cannon t, double aimDeg) { return t.len * (0.3 + 0.7 * Math.abs(Math.cos(aimDeg * RAD))); }

  /** world aim angle (deg, up is negative) limited to the gun's elevation range */
  /** the same limits, but measured against the ship: a is a world angle, shipDeg the ship's own angle (heel), so a rolling ship cannot carry the barrel past its stops (into the deck or too high) */
  public static double clampAimRel(double a, Cannon t, double shipDeg) {
    boolean right = Math.cos(a * RAD) >= 0;      // the side of the gun comes from the world angle (a barrel pointing straight up must not be thrown to the other side by a little heel); the stops are measured from the footing
    double r = a - shipDeg; while (r > 180) r -= 360; while (r <= -180) r += 360;
    double e0 = right ? -r : 180 + r; if (e0 > 180) e0 -= 360; if (e0 < -180) e0 += 360; if (!right && e0 > 90) e0 -= 360;
    double e = Geo.clamp(e0, t.eMin(), t.eMax()); if (t.estep > 0) e = Geo.clamp(Math.round((e - t.eMin()) / t.estep) * t.estep + t.eMin(), t.eMin(), t.eMax());
    double out = (right ? -e : -(180 - e)) + shipDeg; while (out > 180) out -= 360; while (out <= -180) out += 360; return out;
  }
  public static double clampAim(double a, Cannon t) {
    boolean right = Math.cos(a * RAD) >= 0; double e0 = right ? -a : 180 + a;
    double e = Geo.clamp(e0, t.eMin(), t.eMax()); if (t.estep > 0) e = Geo.clamp(Math.round((e - t.eMin()) / t.estep) * t.estep + t.eMin(), t.eMin(), t.eMax());      // a stepped gun stops at a notch
    return right ? -e : -(180 - e);
  }
}
