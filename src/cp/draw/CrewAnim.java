package cp.draw;

import cp.Weapon;
import java.util.*;

/** Crew poses. A pose is 13 numbers: 0 hip dx, 1 hip dy (fractions of the body height; +y down), 2 lean (+ = forward), 3 head tilt,
 *  4/5 back arm: direction from straight down (+ = forward, 180 deg = up) and elbow bend, 6/7 working arm, 8/9 back leg: angle (+ = foot forward) and knee bend, 10/11 front leg,
 *  12 the weapon's angle relative to the working forearm (0 = along the forearm; 180 = reversed grip, point toward the elbow).
 *  A two-handed weapon also pulls the back hand onto its second grip (the rig does that, two-bone IK), so those tables only describe the working arm and the weapon.
 *  Walking and climbing are made from the stride phase; fighting from keyframe tables, one Style for every weapon combination (bare hands, pistol, sabre, rapier and dagger, longsword, polearm...).
 *  A pose is a target: the puppet eases toward it (step), so every change of action blends smoothly. */
public final class CrewAnim {
  private CrewAnim() {}
  public static final int N = 13;
  /** the old four weapon states, kept as shortcuts */
  public static final int BARE = 0, SWORD = 1, SWORD_PISTOL = 2, PISTOL = 3;
  public static final int A_IDLE = 0, A_WALK = 1, A_RUN = 2, A_STAIR = 3, A_CLIMB = 4, A_JUMP = 5, A_GUARD = 6, A_ATTACK = 7, A_HIT = 8, A_DEAD = 9, A_RELOAD = 10, A_BLOCK = 11, A_HANG = 12, A_SIT = 13, A_GRAB = 14, A_CARRY = 15, A_LOAD = 16, A_FIRE = 17, A_HAUL = 18, A_COOK = 19, A_CHOP = 20,
    A_WORM = 21, A_SWAB = 22, A_VENT = 23, A_POWDER = 24, A_RAM = 25, A_WAD = 26, A_PRICK = 27, A_PRIME = 28, A_COVER = 29, A_AIM = 30, A_HOLD = 31, A_LIFT = 32,
    A_SLING = 33, A_CRANK = 34, A_PULL = 35, A_SHOVEL = 36, A_GETUP = 37, A_CRAWL = 38, A_CRAWLR = 39;   // the shell crane: hook the shell on its sling, crank the winch, haul the traverse line (placeholder poses, polish in the rig bench)   // the gun steps and holding a shot (placeholder poses until the rig bench frames are baked)
  static final double D = Math.PI / 180;

  /** one attack: how long, when it lands (fraction), melee (0) or shot (1), the ranges it suits (px at the 27 px sailor scale), damage, and the pose keyframes {t, joints, degrees} */
  public static final class Atk { public String name; public double dur, hit, minR, maxR, dmin, dmax, flashAt = -1; public int kind; public double[][] keys; public double acc = 1; }
  static Atk atk(String n, double dur, double hit, int kind, double minR, double maxR, double dmin, double dmax, double[][] keys) { Atk a = new Atk(); a.name = n; a.dur = dur; a.hit = hit; a.kind = kind; a.minR = minR; a.maxR = maxR; a.dmin = dmin; a.dmax = dmax; a.keys = keys; return a; }
  /** an attack of a weapon: durations follow its speed, ranges are fractions of its reach, damage a share of its damage */
  static Atk wa(Weapon w, String n, double dur, double hit, double nr, double mr, double dm, double[][] keys) {
    double R = w.reach() * 27; return atk(n, dur / w.speed, hit, 0, R * nr, R * mr, w.dmin * dm, w.dmax * dm, keys);
  }

  /** everything a weapon combination needs: the attacks, the ready pose, the distance it likes to fight at */
  public static final class Style { public Weapon main, off; public Atk[] atk; public double[] guard; public double want; public boolean gun, gunOnly; public String name; }

  //                       t    hx    hy  lean head   Bφ   Be   Aφ   Ae    tB   kB   tA   kA   wa
  static final double[] G_BARE = { 0, 0, .02, 9, -5, 72, 118, 108, 112, -24, 22, 30, 28 };
  static final double[] G_SWORD = { 0, 0, .02, 7, -3, -25, 25, 122, 42, -24, 20, 30, 24 };
  static final double[] G_SP = { 0, 0, .02, 7, -3, 88, 68, 122, 42, -24, 20, 30, 24 };
  static final double[] G_PISTOL = { 0, 0, .02, 5, -2, 68, 62, 100, 58, -22, 18, 28, 22 };
  /** rapier: en garde, arm out, point at the face, wide stance, free hand up behind for balance */
  static final double[] G_RAPIER = { 0, .01, .03, 8, -3, 160, 70, 78, 14, -34, 28, 40, 34, 8 };
  /** dagger: held forward along the forearm like the swords (the open hand of the sheet cannot wrap an icepick grip), point at the opponent, free hand up to catch */
  static final double[] G_DAGGER = { 0, 0, .02, 9, -3, 72, 70, 70, 40, -24, 22, 30, 26, 0 };
  /** longsword: the guard "Ochs" (ox): hands by the head, point at the opponent's face */
  static final double[] G_OCHS = { 0, 0, .02, 7, -3, 120, 60, 140, 20, -26, 20, 32, 26, -100 };
  /** two-hander: "vom Tag" (from the roof): the blade up over the shoulder, ready to fall */
  static final double[] G_TAG = { 0, 0, .02, 6, -2, 120, 60, 100, 70, -26, 20, 32, 26, 40 };
  /** spear and halberd: held forward at the hip, point at the opponent */
  static final double[] G_POLE = { 0, .01, .03, 8, -3, 70, 60, 60, 30, -30, 22, 32, 26, -8 };
  static double[] at(double t, double[] k) { double[] r = k.clone(); r[0] = t; return r; }
  static double[] row(double t, double... v) { double[] r = new double[v.length + 1]; r[0] = t; System.arraycopy(v, 0, r, 1, v.length); return r; }

  static final Atk[] BARE_ATK, PISTOL_ATK, LONG_ATK; static final Atk SHOOT_OFF;
  /** a long gun held across the body, muzzle up and forward */
  static final double[] G_LONG = { 0, 0, .02, 6, -2, 40, 50, 62, 60, -22, 18, 28, 22, 0 };
  static {
    Atk jab = atk("jab", .38, .5, 0, 0, 13, 5, 9, new double[][] { at(0, G_BARE),
      { .22, -.01, .03, 4, -3, 72, 120, 80, 132, -24, 22, 20, 36 }, { .45, .05, .02, 22, -8, 55, 120, 92, 4, -40, 20, 42, 6 }, { .62, .04, .02, 18, -6, 62, 118, 96, 20, -34, 20, 38, 12 }, at(1, G_BARE) });
    Atk cross = atk("cross", .46, .52, 0, 0, 13, 7, 12, new double[][] { at(0, G_BARE),
      { .25, -.02, .03, -6, 4, 55, 135, 108, 112, -30, 24, 20, 30 }, { .5, .05, .03, 26, -10, 95, 3, 90, 118, -44, 24, 46, 24 }, { .7, .04, .02, 20, -6, 80, 40, 100, 114, -36, 22, 38, 26 }, at(1, G_BARE) });
    Atk upper = atk("uppercut", .5, .55, 0, 0, 11, 8, 14, new double[][] { at(0, G_BARE),
      { .3, 0, .07, 6, 0, 72, 118, 34, 104, -26, 40, 22, 60 }, { .55, .03, -.01, 20, -12, 66, 118, 150, 52, -34, 24, 44, 30 }, { .7, .02, .0, 14, -8, 70, 118, 130, 70, -26, 22, 36, 30 }, at(1, G_BARE) });
    BARE_ATK = new Atk[] { jab, cross, upper };
    Atk shootB = atk("shoot (off hand)", .7, .42, 1, 22, 120, 24, 36, new double[][] { at(0, G_SP),
      { .22, 0, .02, 8, -4, 100, 8, 122, 42, -24, 20, 30, 24 }, { .42, 0, .02, 8, -4, 102, 3, 122, 42, -24, 20, 30, 24 }, { .5, -.01, .02, 3, -8, 128, 42, 122, 42, -24, 20, 30, 24 }, { .8, 0, .02, 6, -4, 100, 60, 122, 42, -24, 20, 30, 24 }, at(1, G_SP) });
    shootB.flashAt = .42; shootB.acc = .75; SHOOT_OFF = shootB;
    Atk shoot = atk("shoot", .75, .42, 1, 22, 130, 30, 40, new double[][] { at(0, G_PISTOL),
      { .22, 0, .02, 8, -3, 85, 22, 98, 3, -22, 18, 28, 22 }, { .42, 0, .02, 8, -3, 85, 22, 98, 3, -22, 18, 28, 22 }, { .52, -.01, .02, 2, -7, 100, 32, 132, 36, -22, 18, 28, 22 }, { .85, 0, .02, 6, -3, 72, 55, 100, 55, -22, 18, 28, 22 }, at(1, G_PISTOL) });
    shoot.flashAt = .42; shoot.acc = .8;
    Atk whip = atk("pistol whip", .5, .5, 0, 0, 12, 8, 14, new double[][] { at(0, G_PISTOL),
      { .28, -.02, .02, -6, 3, 68, 62, 172, 22, -22, 18, 28, 22 }, { .5, .05, .02, 22, -8, 66, 62, 70, -22, -34, 20, 44, 14 }, { .72, .04, .02, 18, -6, 66, 62, 56, -10, -30, 20, 40, 18 }, at(1, G_PISTOL) });
    PISTOL_ATK = new Atk[] { shoot, whip };
    // the long gun: brought up to the shoulder, aimed along the arm, fired, brought down; and the butt swung when someone is too close
    Atk aimL = atk("shoot", 1.0, .5, 1, 30, 400, 30, 40, new double[][] { at(0, G_LONG),
      { .25, 0, .02, 5, -3, 70, 30, 84, 14, -22, 18, 28, 22 }, { .5, 0, .02, 5, -3, 70, 30, 84, 14, -22, 18, 28, 22 }, { .58, -.015, .02, 1, -6, 76, 30, 90, 14, -22, 18, 28, 22 }, { .85, 0, .02, 5, -3, 60, 40, 70, 40, -22, 18, 28, 22 }, at(1, G_LONG) });
    aimL.flashAt = .5; aimL.acc = .8;
    Atk butt = atk("butt stroke", .7, .5, 0, 0, 26, 8, 16, new double[][] { at(0, G_LONG),
      { .3, -.02, .02, -4, 3, 60, 30, 50, 120, -22, 18, 28, 22 }, { .5, .05, .02, 20, -8, 70, 30, 100, 10, -34, 20, 44, 14 }, { .72, .04, .02, 16, -6, 66, 30, 90, 30, -30, 20, 40, 18 }, at(1, G_LONG) });
    LONG_ATK = new Atk[] { aimL, butt };
  }

  // ------------------------------------------------------------------ the weapon techniques (historical: Fiore / Liechtenauer longsword, Capo Ferro and Fabris rapier, Talhoffer dagger, medieval polearms)
  /** one-handed cutting swords (cutlass, backsword, sabre, arming sword): the overhead cut, the slash across, the thrust */
  static List<Atk> sabre(Weapon w, double[] g) {
    Atk over = wa(w, "overhead cut", .62, .5, 0, 1.0, 1.0, new double[][] { at(0, g),
      { .3, -.02, .02, -10, 4, -25, 25, 190, 26, -24, 20, 24, 30 }, { .5, .05, .02, 24, -10, 20, 40, 80, -4, -34, 20, 44, 14 }, { .7, .05, .02, 22, -8, 5, 30, 38, -12, -30, 20, 40, 18 }, at(1, g) });
    Atk slash = wa(w, "slash", .55, .5, 0, 1.0, .85, new double[][] { at(0, g),
      { .28, -.02, .02, -8, 3, -25, 25, -20, -62, -24, 20, 24, 30 }, { .52, .04, .02, 18, -8, 10, 30, 96, 0, -36, 20, 44, 14 }, { .75, .05, .02, 22, -8, 0, 25, 135, 38, -30, 20, 40, 16 }, at(1, g) });
    Atk thrust = wa(w, "thrust", .5, .55, 0, 1.08, 1.15, new double[][] { at(0, g),
      { .25, -.04, .02, -5, 2, -25, 25, 40, 55, -24, 20, 20, 36 }, { .5, .08, .0, 20, -8, 25, 30, 92, 3, -22, 30, 52, 14 }, { .7, .07, .0, 16, -6, 18, 30, 90, 8, -24, 24, 48, 18 }, at(1, g) });
    Atk back = wa(w, "backhand cut", .52, .5, 0, 1.0, .85, new double[][] { at(0, g),
      { .26, .0, .02, 6, -2, -25, 25, 150, 60, -24, 20, 24, 30 }, { .5, -.03, .02, -14, 6, -5, 30, 60, -8, -34, 20, 44, 14 }, { .75, -.04, .02, -10, 4, 0, 25, -15, -42, -30, 20, 40, 16 }, at(1, g) });
    Atk rise = wa(w, "rising cut", .56, .52, 0, 1.0, .95, new double[][] { at(0, g),
      { .28, -.02, .02, -8, 3, -25, 25, 10, -34, -24, 20, 24, 30 }, { .52, .05, .02, 22, -10, 10, 35, 120, -4, -34, 20, 44, 14 }, { .75, .05, .02, 22, -8, 0, 25, 172, 28, -30, 20, 40, 18 }, at(1, g) });
    Atk pommel = wa(w, "pommel strike", .6, .5, 0, .45, .55, new double[][] { at(0, g),
      { .25, -.01, .02, -2, 2, -25, 25, 70, 120, -24, 20, 24, 30 }, { .5, .05, .02, 18, -6, 20, 40, 95, 20, -34, 22, 44, 12 }, { .72, .04, .02, 14, -4, 5, 30, 70, 60, -26, 20, 36, 20 }, at(1, g) });
    return Arrays.asList(over, slash, thrust, back, rise, pommel);
  }
  /** rapier: the lunge (stoccata: the arm goes first, then the body), the cut (mandritto) and the downward thrust over the hand (imbroccata) */
  static List<Atk> rapier(Weapon w, double[] g, boolean parry) {
    double bA = parry ? g[5] : -35, bE = parry ? g[6] : 12;
    Atk lunge = wa(w, "lunge (stoccata)", .58, .55, .45, 1.45, 1.15, new double[][] { at(0, g),
      row(.2, .01, .03, 10, -4, g[5], g[6], 80, 12, -34, 28, 40, 34, 5), row(.36, .02, .03, 12, -4, g[5], g[6], 88, 5, -36, 30, 44, 38, 4),
      row(.55, .16, .11, 27, -10, bA, bE, 88, 4, -64, 0, 66, 54, 3), row(.75, .14, .10, 23, -8, bA, bE, 90, 6, -60, 2, 60, 50, 3), at(1, g) });
    Atk cut = wa(w, "cut (mandritto)", .42, .5, 0, 1.05, .8, new double[][] { at(0, g),
      row(.25, 0, .02, 2, -4, g[5], g[6], 150, 40, -34, 28, 40, 34, 10), row(.5, .06, .03, 16, -8, g[5], g[6], 85, 10, -44, 20, 52, 44, -25), row(.7, .05, .03, 14, -6, g[5], g[6], 60, 12, -40, 22, 48, 40, -30), at(1, g) });
    Atk imb = wa(w, "overhand thrust (imbroccata)", .52, .55, .3, 1.25, 1.0, new double[][] { at(0, g),
      row(.3, -.01, .02, -2, -4, g[5], g[6], 135, 35, -34, 28, 40, 34, -110), row(.55, .12, .06, 22, -8, bA, bE, 105, 8, -52, 12, 58, 50, -58), row(.74, .10, .05, 18, -6, bA, bE, 100, 10, -48, 14, 54, 46, -55), at(1, g) });
    return Arrays.asList(lunge, cut, imb);
  }
  /** dagger: the overhand stab (the fist rises, then the whole forearm drops forward), the straight thrust and a quick slash; the blade always follows the forearm */
  static List<Atk> dagger(Weapon w, double[] g) {
    Atk ice = wa(w, "overhand stab", .48, .52, 0, 1.0, 1.1, new double[][] { at(0, g),
      row(.28, -.02, .03, -6, 3, g[5], g[6], 130, 50, -26, 22, 28, 28, 0), row(.5, .06, .04, 22, -8, g[5], g[6], 60, 0, -36, 20, 46, 20, 0), row(.7, .05, .03, 18, -6, g[5], g[6], 55, 6, -30, 20, 40, 20, 0), at(1, g) });
    Atk thr = wa(w, "thrust", .4, .5, 0, 1.0, 1.0, new double[][] { at(0, g),
      row(.22, -.03, .02, -4, 2, g[5], g[6], 55, 25, -24, 20, 24, 30, 0), row(.46, .07, .02, 18, -6, g[5], g[6], 85, 6, -28, 22, 48, 40, 0), row(.64, .06, .02, 14, -5, g[5], g[6], 84, 8, -26, 20, 44, 36, 0), at(1, g) });
    Atk sl = wa(w, "slash", .36, .5, 0, .95, .8, new double[][] { at(0, g),
      row(.25, -.02, .02, -6, 3, g[5], g[6], 120, 70, -24, 20, 24, 30, 0), row(.5, .05, .02, 16, -6, g[5], g[6], 90, 10, -34, 20, 42, 20, 0), row(.7, .05, .02, 14, -6, g[5], g[6], 50, 5, -30, 20, 40, 20, 0), at(1, g) });
    return Arrays.asList(ice, thr, sl);
  }
  /** two-handed swords: the Zornhau (diagonal wrath cut from the roof guard), the rising Unterhau, and the long-point thrust from the plough */
  static List<Atk> twohand(Weapon w, double[] g) {
    double bA = 70, bE = 60;
    Atk zorn = wa(w, "slash: wrath cut (Zornhau)", .69, .5, 0, 1.0, 1.0, new double[][] { at(0, g),
      row(.3, -.03, .02, -10, 4, bA, bE, 115, 70, -24, 20, 24, 30, 45), row(.5, .05, .02, 24, -10, bA, bE, 70, 25, -34, 20, 44, 14, -40), row(.7, .05, .02, 22, -8, bA, bE, 40, 15, -30, 20, 40, 18, -35), at(1, g) });
    Atk unter = wa(w, "rising cut (Unterhau)", .6, .5, 0, .95, .85, new double[][] { at(0, g),
      row(.3, 0, .05, 14, 0, bA, bE, 25, 15, -26, 24, 30, 36, -75), row(.52, .04, .02, 18, -6, bA, bE, 80, 30, -34, 20, 44, 20, 20), row(.72, .05, .02, 14, -6, bA, bE, 120, 40, -30, 20, 40, 18, 25), at(1, g) });
    Atk thr = wa(w, "thrust (Stich)", .63, .55, .2, 1.15, 1.1, new double[][] { at(0, g),
      row(.28, -.03, .03, -4, 0, bA, bE, 55, 30, -24, 20, 20, 36, -20), row(.55, .10, .02, 21, -8, bA, bE, 85, 5, -24, 24, 52, 46, 0), row(.72, .09, .02, 17, -6, bA, bE, 85, 8, -24, 24, 48, 42, 0), at(1, g) });
    Atk back2 = wa(w, "backhand cut (Wechselhau)", .4, .5, 0, 1.0, .85, new double[][] { at(0, g),
      row(.3, 0, .02, 6, -2, bA, bE, 150, 60, -24, 20, 24, 30, 150), row(.55, -.03, .02, -14, 6, bA, bE, 60, -8, -34, 20, 44, 14, 60), row(.75, -.04, .02, -10, 4, bA, bE, -15, -42, -30, 20, 40, 16, 25), at(1, g) });
    Atk pom2 = wa(w, "pommel strike (Mordhau)", .5, .5, 0, .45, .55, new double[][] { at(0, g),
      row(.25, -.01, .02, -2, 2, bA, bE, 70, 120, -24, 20, 24, 30, 170), row(.5, .05, .02, 18, -6, bA, bE, 95, 20, -34, 22, 44, 12, 170), row(.72, .04, .02, 14, -4, bA, bE, 70, 60, -26, 20, 36, 20, 170), at(1, g) });
    Atk fin = wa(w, "finisher (Ort)", .8, .6, .2, 1.2, 1.4, new double[][] { at(0, g),
      row(.3, -.04, .03, -6, 0, bA, bE, 55, 30, -24, 20, 20, 36, -20), row(.6, .12, .02, 22, -8, bA, bE, 85, 5, -24, 24, 52, 46, 0), row(.78, .10, .02, 18, -6, bA, bE, 85, 8, -24, 24, 48, 42, 0), at(1, g) });
    return Arrays.asList(zorn, unter, thr, back2, pom2, fin);
  }
  /** polearms: the thrust (spear), the overhead chop (halberd, or a shaft strike with the spear) and the butt strike with the back end */
  static List<Atk> polearm(Weapon w, double[] g) {
    boolean spear = w.id.equals("spear"); double bA = 70, bE = 60;
    Atk thr = wa(w, spear ? "spear thrust" : "thrust", .56, .52, .2, 1.1, spear ? 1.25 : .8, new double[][] { at(0, g),
      row(.26, -.04, .03, -5, 0, bA, bE, 28, 55, -30, 24, 26, 36, 5), row(.5, .11, .03, 22, -8, bA, bE, 82, 6, -40, 8, 54, 48, 0), row(.72, .09, .03, 18, -6, bA, bE, 82, 8, -36, 10, 50, 44, 0), at(1, g) });
    Atk chop = wa(w, spear ? "overhead strike" : "overhead chop", .8, .5, .1, .95, spear ? .6 : 1.25, new double[][] { at(0, g),
      row(.3, -.02, .02, -8, 2, bA, bE, 120, 60, -24, 20, 26, 30, 10), row(.52, .05, .02, 22, -8, bA, bE, 60, 30, -34, 20, 44, 14, -45), row(.72, .05, .02, 20, -6, bA, bE, 40, 20, -30, 20, 40, 18, -50), at(1, g) });
    Atk butt = wa(w, "butt strike", .5, .5, 0, .5, .45, new double[][] { at(0, g),
      row(.28, -.02, .02, -6, 2, bA, bE, 60, 30, -24, 20, 26, 30, 90), row(.5, .05, .02, 20, -8, bA, bE, 70, 20, -30, 20, 40, 20, 180), row(.7, .04, .02, 16, -6, bA, bE, 66, 22, -28, 20, 36, 22, 150), at(1, g) });
    return Arrays.asList(thr, chop, butt);
  }
  /** one-handed blunt weapons: the overhead smash and the wide side swing */
  static List<Atk> blunt(Weapon w, double[] g) {
    Atk smash = wa(w, "overhead smash", .78, .52, 0, 1.0, 1.15, new double[][] { at(0, g),
      row(.34, -.03, .02, -12, 5, -25, 25, 190, 26, -24, 20, 24, 30, 15), row(.54, .06, .03, 26, -10, 20, 40, 80, -4, -36, 20, 46, 14, -10), row(.74, .06, .03, 24, -8, 5, 30, 38, -12, -30, 20, 42, 18, -8), at(1, g) });
    Atk swing = wa(w, "side swing", .7, .5, 0, 1.0, .9, new double[][] { at(0, g),
      row(.32, -.03, .02, -9, 4, -25, 25, -20, -62, -24, 20, 24, 30, -10), row(.54, .05, .02, 20, -8, 10, 30, 96, 0, -38, 20, 46, 14, 5), row(.78, .05, .02, 22, -8, 0, 25, 135, 38, -30, 20, 40, 16, 10), at(1, g) });
    return Arrays.asList(smash, swing);
  }

  static final HashMap<String, Style> CACHE = new HashMap<>();
  /** the style for a weapon in the working hand and one in the other hand (either may be null); a two-hander leaves no hand free */
  public static synchronized Style style(Weapon m, Weapon o) {
    if (m == null && o != null && o.family.equals("pistol")) { m = o; o = null; }
    if (m != null && m.hands == 2) o = null;
    String key = (m == null ? "-" : m.id) + "/" + (o == null ? "-" : o.id); Style s = CACHE.get(key);
    if (s == null) { s = build(m, o); CACHE.put(key, s); }
    return s;
  }
  public static Style legacy(int lo) {
    Weapon sw = Weapon.get("arming");
    return lo == SWORD ? style(sw, null) : lo == SWORD_PISTOL ? style(sw, Weapon.PISTOL) : lo == PISTOL ? style(Weapon.PISTOL, null) : style(null, null);
  }
  static Style build(Weapon m, Weapon o) {
    Style s = new Style(); s.main = m; s.off = o;
    boolean pOff = o != null && o.family.equals("pistol"), dOff = o != null && !pOff, pMain = m != null && m.family.equals("pistol"); s.gun = pOff || pMain; s.gunOnly = pMain;
    if (m == null) { s.atk = BARE_ATK; s.guard = G_BARE; s.want = 10; s.name = "bare hands"; return s; }
    if (m != null && m.family.equals("longgun")) { s.gun = true; s.gunOnly = true; s.atk = LONG_ATK; s.guard = G_LONG; s.want = 150; s.name = m.name; return s; }
    if (pMain) { s.atk = PISTOL_ATK; s.guard = G_PISTOL; s.want = 60; s.name = "pistol only"; return s; }
    String f = m.family; double[] g; List<Atk> L;
    switch (f) {
      case "rapier": g = G_RAPIER.clone(); break;
      case "dagger": g = G_DAGGER.clone(); break;
      case "twohand": g = (m.id.equals("longsword") || m.id.equals("longsword2")) ? G_OCHS : G_TAG; break;
      case "polearm": g = G_POLE; break;
      default: g = pOff ? G_SP : G_SWORD.clone();
    }
    if (pOff && (f.equals("rapier") || f.equals("dagger"))) { g = g.clone(); g[5] = 88; g[6] = 68; }
    if (dOff) { g = g.clone(); g[5] = 85; g[6] = 35; }
    switch (f) {
      case "rapier": L = rapier(m, g, dOff); break;
      case "dagger": L = dagger(m, g); break;
      case "twohand": L = twohand(m, g); break;
      case "polearm": L = polearm(m, g); break;
      case "blunt": L = blunt(m, g); break;
      default: L = sabre(m, g);
    }
    ArrayList<Atk> A = new ArrayList<>(L); double mx = 99; for (Atk a : A) mx = Math.min(mx, a.maxR);
    if (pOff) A.add(0, SHOOT_OFF);
    s.atk = A.toArray(new Atk[0]); s.guard = g; s.want = mx * 0.85; s.name = m.name + (o != null ? " + " + o.name : "");
    return s;
  }

  /** smooth interpolation through keyframe rows (time in column 0); writes the joints in radians (hx, hy as they are) */
  public static void sample(double[][] k, double t, double[] out) {
    int i = 0; while (i + 2 < k.length && t > k[i + 1][0]) i++;
    double t0 = k[i][0], t1 = k[i + 1][0], u = t1 > t0 ? Math.max(0, Math.min(1, (t - t0) / (t1 - t0))) : 1; u = u * u * (3 - 2 * u);
    for (int j = 0; j < N; j++) {
      double a = k[i].length > j + 1 ? k[i][j + 1] : 0, b = k[i + 1].length > j + 1 ? k[i + 1][j + 1] : 0, v = a + (b - a) * u;
      out[j] = j < 2 ? v : v * D * (j == 8 || j == 10 ? 0.62 : j == 9 || j == 11 ? 0.75 : 1);
    }
  }
  static void deg(double[] o, double... v) { for (int j = 0; j < 12; j++) o[j] = j < 2 ? v[j] : v[j] * D; o[12] = 0; }

  /** the target pose for an action. u = progress 0..1 inside an attack, a jump or a fall; ph = stride phase (radians); clock = seconds, for the breathing; run = speed 0..1 */
  public static void target(int act, Style st, Atk atk, double u, double ph, double run, double clock, double[] o) {
    double br = Math.sin(clock * 2.1); o[12] = 0;
    switch (act) {
      case A_IDLE: deg(o, 0, .004 * br, 1.5 + br, 1.5 * Math.sin(clock * 0.9), -7, 8, 9, 10, -3, 2, 3, 2); armed(o, st, false); break;
      case A_WALK: case A_STAIR: case A_RUN: case A_CARRY: case A_HAUL: {
        double A = act == A_RUN ? 36 : 25 + 6 * run, hv = act == A_HAUL ? 1 : 0, lift = act == A_RUN ? 70 : act == A_STAIR ? 62 : 38, s = Math.sin(ph), c = Math.cos(ph), lean = act == A_RUN ? 15 : 5 + 2 * run;
        double tA = A * s, tB = -A * s, kA = lift * Math.max(0, c), kB = lift * Math.max(0, -c), bob = (act == A_RUN ? .03 : .014) * Math.abs(s);
        deg(o, .01 * s, bob * -1 + .01, lean, -3 * c, tA * -.9 - 8, (act == A_RUN ? 70 : 12) + 10 * Math.max(0, -c), tB * -.9 + 8, (act == A_RUN ? 70 : 12) + 10 * Math.max(0, c), tB, kB, tA, kA);
        armed(o, st, true);
        if (act == A_CARRY) { o[2] = -8 * D; o[4] = 62 * D; o[5] = 88 * D; o[6] = 62 * D; o[7] = 88 * D; }                                        // a shot hugged to the chest, leaning back under it
        if (act == A_HAUL) { o[2] = 14 * D; o[4] = 96 * D; o[5] = 22 * D; o[6] = 96 * D; o[7] = 22 * D; }                                        // hauling in a sling: bent forward, arms down on the pole
        break; }
      case A_CLIMB: {   // hand over hand up a rope: one hand reaches high while the other pulls, the legs push in turn
        double s = Math.sin(ph), c = Math.cos(ph);
        deg(o, 0, -.005 * Math.abs(s), 2, 5 * s, 138 + 40 * s, 62 - 34 * s, 138 - 40 * s, 62 + 34 * s, 24 - 22 * c, 20 + 40 * Math.max(0, c), 24 + 22 * c, 20 + 40 * Math.max(0, -c)); break; }
      case A_HANG: {    // hanging by the hands: arms straight up on the grip, the body swings below, the free hand lets go and reaches when he moves along
        double s = Math.sin(ph), sw = Math.sin(clock * 1.6) * (1 + 1.4 * run);
        deg(o, .01 * sw, 0, -2, 4 * sw, 172 + 8 * s, 6 + 16 * Math.max(0, s), 172 - 8 * s, 6 + 16 * Math.max(0, -s), 10 + 16 * sw, 8 + 18 * Math.max(0, sw), 10 - 16 * sw, 8 + 18 * Math.max(0, -sw)); break; }
      case A_JUMP: {
        // crouch, spring, tuck in the air, stretch for the fall, land
        double[][] k = { { 0, 0, .02, 6, 0, -30, 20, 30, 15, 20, 15, 30, 20 }, { .16, 0, .07, 16, 0, -50, 25, -50, 25, 10, 55, 22, 60 }, { .3, 0, -.03, 4, 6, 150, 20, 150, 20, 10, 20, 20, 20 },
          { .55, 0, -.02, 8, 4, 110, 30, 120, 30, 28, 70, 50, 78 }, { .78, 0, 0, 2, 0, 60, 20, 70, 20, 14, 10, 18, 10 }, { .9, 0, .07, 14, 0, 20, 30, 24, 30, 16, 52, 24, 58 }, { 1, 0, .02, 4, 0, -7, 8, 9, 10, -3, 2, 3, 2 } };
        sample(k, u, o); break; }
      case A_GUARD: case A_BLOCK: {
        double[] g = st.guard; sample(new double[][] { g, g }, 0, o); o[1] += .006 * br; o[2] += 1.2 * D * br; o[0] += .006 * Math.sin(clock * 1.7);
        if (act == A_BLOCK) {
          o[2] -= 6 * D; Weapon m = st.main;
          if (m == null || m.family.equals("pistol")) { o[6] = 150 * D; o[7] = 40 * D; o[4] = 140 * D; o[5] = 60 * D; }
          else if (m.hands == 2) { o[6] = 100 * D; o[7] = 60 * D; o[12] = -70 * D; }                       // the weapon across the body
          else { o[6] = 135 * D; o[7] = 40 * D; o[12] = -15 * D; if (st.off != null && !st.off.family.equals("pistol")) { o[4] = 70 * D; o[5] = 50 * D; } }   // a dagger in the other hand takes the parry
        }
        break; }
      case A_ATTACK: sample(atk.keys, u, o); break;
      case A_RELOAD: {
        double w = Math.sin(clock * 9); if (st != null && st.main != null && st.main.family.equals("longgun")) { deg(o, 0, .02, 8, 12, 40, 50, 60 + 5 * w, 50 - 4 * w, -16, 14, 22, 20); o[12] = (70 - 3 * w) * D; } else deg(o, 0, .02, 10, 18, 40, 82, 36 + 4 * w, 86 - 6 * w, -18, 14, 22, 20); break; }
      case A_HOLD: case A_LIFT: case A_GRAB: {   // stoop to a rack or the floor and lift: u is not used, the clock rocks the body (placeholder, to be tuned)
        double w = Math.sin(clock * 3); deg(o, .02, .05, 52 + 4 * w, 8, 55, 14, 55, 14, 44, 70, 36, 64); break; }
      case A_WORM: case A_SWAB: case A_VENT: case A_POWDER: case A_RAM: case A_WAD: case A_PRICK: case A_PRIME: case A_COVER: case A_AIM: case A_LOAD: {   // ram the shot home: both arms push along the bore
        double w = Math.sin(clock * 5.5); deg(o, .03 + .02 * w, .02, 16 + 5 * w, 4, 78 + 12 * w, 18, 74 + 12 * w, 22, -14, 24, 24, 30); break; }
      case A_SLING: {   // reaching up to the crane hook and fitting the sling to the shell: both arms high, the head back, the hands fiddling
        double w = Math.sin(clock * 3.2), w2 = Math.cos(clock * 2.6); deg(o, .01, .0, 3, -10, 138 + 8 * w, 22 + 10 * w2, 126 - 8 * w, 30 - 10 * w2, -6, 6, 8, 8); break; }
      case A_CRANK: {   // turning the winch handle: the hands go round in front of the chest, the body rocks with each turn (the crank is the prop in his fist)
        double q = clock * 3.4, w = Math.sin(q), c2 = Math.cos(q); deg(o, .02 * c2, .01, 12 + 4 * w, 4, 62 + 30 * w, 38 + 26 * c2, 58 - 30 * w, 42 - 26 * c2, -12, 12, 10, 16); break; }
      case A_PULL: {   // hauling a rope hand over hand: leaning back, one arm reaches out while the other pulls in, the feet braced
        double q = clock * 2.2, w = Math.sin(q), c2 = Math.cos(q); deg(o, .03 * w, .02, -14 + 5 * c2, -4, 72 + 34 * w, 20 + 40 * Math.max(0, -w), 72 - 34 * w, 20 + 40 * Math.max(0, w), -20, 14, 22, 20); break; }
      case A_SHOVEL: {   // shovelling stones into the muzzle: bent forward, the arms scooping down and heaving forward, the head down on the load
        double q = clock * 2.6, w = Math.sin(q), c2 = Math.cos(q); deg(o, .03 * w, .04, 32 + 12 * w, 8, 60 + 30 * w, 46 + 20 * c2, 52 + 30 * w, 50 + 20 * c2, -10, 16, 18, 22); break; }
      case A_FIRE: {   // linstock held out at arm's length, the other arm shielding the face, head turned away
        deg(o, -.02, .01, -4, -12, 120, 12, 88, 8, -20, 12, 22, 40); break; }
      case A_COOK: {   // stirring a pot at the stove: one hand on the ladle going round, the other holding the rim (placeholder)
        double w = Math.sin(clock * 4), c2 = Math.cos(clock * 4); deg(o, .01, .01, 12, 6 * w, 50, 40, 62 + 14 * w, 30 + 16 * c2, -6, 8, 8, 6); break; }
      case A_CHOP: {   // chopping or kneading on the table: both hands going up and down
        double w = Math.abs(Math.sin(clock * 5)); deg(o, 0, .01, 18, 4, 60 + 40 * w, 30, 50, 40, -6, 8, 8, 6); break; }
      case A_HIT: deg(o, -.04, .02, -16, -12, 70, 60, 62, 70, -28, 20, 18, 30); break;
      case A_DEAD: {
        // topple backwards and lie flat; u = how far down
        double e = u * u * (3 - 2 * u); deg(o, -.1 * e, .02 + .31 * e, 12 - 98 * e - 20 * Math.sin(u * 3.14), -10 * e, -4 - 60 * e, 8 + 30 * e, 10 - 70 * e, 10 + 30 * e, -3 + 70 * e, 2 + 10 * e, 3 + 77 * e, 2 + 4 * e); break; }
      default: deg(o, 0, 0, 0, 0, -7, 8, 9, 10, -3, 2, 3, 2);
    }
  }
  /** a figure that carries a weapon holds it ready instead of letting that arm swing */
  static void armed(double[] o, Style st, boolean moving) {
    Weapon m = st.main, f = st.off; if (m == null && f == null) return;
    double[] g = st.guard;
    if (m == null || m.family.equals("pistol")) { o[6] = (moving ? 56 : 70) * D; o[7] = 72 * D; return; }
    if (m.hands == 2 || m.family.equals("rapier") || m.family.equals("dagger")) { o[6] = g[7] * D; o[7] = g[8] * D; if (g.length > 13) o[12] = g[13] * D; }
    else { o[6] = (moving ? 38 : 60) * D; o[7] = (moving ? 78 : 66) * D; }
    if (f != null) { if (f.family.equals("pistol")) { o[4] = 50 * D; o[5] = 85 * D; } else { o[4] = g[5] * D; o[5] = g[6] * D; } }
  }

  public static final class State { public final double[] cur = new double[N]; public boolean init; }
  /** eases the puppet toward the target: rate is per second (higher = snappier) */
  public static void step(State s, double[] tgt, double dt, double rate) {
    if (!s.init) { System.arraycopy(tgt, 0, s.cur, 0, N); s.init = true; return; }
    double k = 1 - Math.exp(-rate * dt); for (int i = 0; i < N; i++) s.cur[i] += (tgt[i] - s.cur[i]) * k;
  }
}
