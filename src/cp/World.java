package cp;

import java.util.*;

/** The state of a battle (what the JS calls S) and the hooks the rest of the logic uses to show something. */
public final class World {
  public static int[] newGunAmmo() { int[] a = new int[Data.CANNONS.length]; java.util.Arrays.fill(a, -1); return a; }
  public static World S = new World();
  public final Water water = new Water();
  public final Weather weather = Weather.fair();             // the sky and the storms of this sea
  public double t;                                          // game clock
  public double coldMsgAt = -99;                            // when the crew's cold was last mentioned
  public ArrayList<Body> bodies = new ArrayList<>();
  /** the living sea (fish, sharks, whales, the Leviathan and the Colossus), the chart depth under the ship (m) and whether the ship is over Leviathan's Rest; foams, spouts and puffs are this frame's effects for the renderer: {x, y, size, vx}, {x, y, height}, {x, y, size, kind} */
  public final Creatures sea = new Creatures(); public double floorM = 2500; public boolean pit; public final ArrayList<double[]> foams = new ArrayList<>(), spouts = new ArrayList<>(), puffs = new ArrayList<>();
  public Sails.Wind wind = new Sails.Wind(1, 0.75); public double windBase = 0.8, windT, windNext = 50; public boolean chartWind; public double heading, windAng, windSp = 0.8; public boolean windFade, windInit; public double[] wph = new double[3]; public double nextSquall = 30, squallLeft, squallDur = 1, squallAmp, nextLull = 60, lullLeft, lullDur = 1; public double gustT, gustTo = 0.5;
  /** how fast the sails move: set by the crew hauling on the ropes (1 = a full gang) */ public double furlRate = 1;
  public boolean furled; /** how far the sails are gathered up, 0 set .. 1 furled: follows `furled` over a few seconds */ public double furlK; /** 0 sails set, 1 half furled (clewed up, as at sea), 2 fully furled (tight, as in port) */ public int furlLvl; public int anchorSt; public double anchorP; public boolean anchorDrag; public double anchorT;      // the anchor: AnchorPlay.STOWED / LOWERING / SET / HEAVING, how far down (0..1), dragging
  public Body player;
  public ArrayList<Fx> fxList = new ArrayList<>();
  public ArrayList<Splinter> spl = new ArrayList<>();
  /** a rope that came loose: a chain of points that hangs from what it is still tied to (a ship, or a fallen mast), or falls if it is tied to nothing */
  public static final class Anchor { public Body body; public Body.End end; public double lx, ly; public Body.Blk host; }
  public static final class Dangle { public double[] x, y, px, py; public int n; public double strain, len, seg, th, age, life = 1e9, free; public Anchor a0, a1; public boolean sunk; }
  public ArrayList<Dangle> dang = new ArrayList<>();
  /** a powder keg thrown overboard as a mine: it floats and goes off when a ship of another team touches it */
  public static final class Mine { public double x, y, vx, vy, rot, w, t; public int team; public boolean floating; public Body by; }
  public ArrayList<Mine> mines = new ArrayList<>();
  /** an iceberg (or a growler): x, surface y, half-width at the waterline, height above it, draft below it, drift; the most of it is under water */
  public static final class Berg {
    public double x, y, w, h, d, vx, t, seed, warn; public boolean growler;
    public double py, rot, rotV, rotT, scale = 1, hp = 1, chip, hitT, wash, rollSplash, toeSide, toeLen, toeD; public boolean placed, split;
    public double[][] poly, wp; public double pivot;             // the shape (local, y down), where it lies in the world now; the pivot is the point it turns around
    public void shape() { poly = Bergs.shapeOf(this); pivot = d * 0.3; }
    public double top() { double m = 1e9; if (wp != null) for (double[] q : wp) m = Math.min(m, q[1]); return m; }
  }
  public ArrayList<Berg> bergs = new ArrayList<>(); public boolean bergsInit;
  public ArrayList<String> log = new ArrayList<>();         // messages shown to the player (say)
  public String msg = ""; public double msgT;
  public double crewFrac = 1; public double[] jobQ = Jobs.neutral(); public double jobT; public boolean over; public String result; public double overT;
  public int score, wave = 1; public double gold, earned, spawnT = 6; public boolean grace = true; public double underT;
  public boolean vs; public double vsDist = 1600, vsMid = 1200, vsGap = 150, vsSpan; public ArrayList<Body> vsFoes, vsAllies; public Body vsEnemy;
  public int[] inv = new int[Data.AMMO_ITEMS.length]; public int ammo; /** the colours the player flies, his true power, what each power thinks of him: accidents (points), whether they are at war with him, whether they know his ship, the bounty on him */ public boolean factionsGiven; public int trueFaction = Factions.NONE, flagUp = Factions.NONE; public double[] pts = new double[Factions.N], bounty = new double[Factions.N]; public boolean[] hostile = new boolean[Factions.N], known = new boolean[Factions.N]; public boolean[] gunOff = new boolean[Data.CANNONS.length]; public boolean gunOn(Body.Gun c) { return !gunOff[c.type] && !c.off; } public int[] gunAmmo = newGunAmmo(); public double noAmmoT, aiBudget; public boolean hbDirty;
  /** boarding hooks: the two ships being hauled together, and for how long they hold */
  public Body grapA, grapB; public double grapT, grapCut, grapFade; public double[] grapEnds;   // grapCut: seconds until the enemy hands cut the hooks; grapFade: the cut ropes sink for this long; grapEnds: {ax, ay, bx, by} of the last frame
  public ArrayList<Flotsam> flotsam = new ArrayList<>(); public ArrayList<Salvage.Op> salv = new ArrayList<>(); public Flotsam salvSel; public ArrayList<Loot.Drop> lootGot = new ArrayList<>();      // barrels and crates afloat; what the ship has hauled aboard, waiting for the stores
  public ArrayList<Crew> swimmers = new ArrayList<>(), flyers = new ArrayList<>(); public boolean saved, crewDone;      // sailors in the water; saved = the battle ended before the doomed ones went under
  public ArrayList<Combat.Ball> balls = new ArrayList<>(); public ArrayList<double[]> muzzles = new ArrayList<>(), seaHits = new ArrayList<>();        public ArrayList<double[]> flames = new ArrayList<>();        // burning places to show this frame: {x, y, size, dt}        // muzzle blasts to show: {x, y, aimRad, cannonType, length}
  public ArrayList<Combat.Lost> lost = new ArrayList<>();
  public double catchUp = 1;      // when the game runs below 20 fps the physics step is cut short, but reloads and the power bar keep real time (up to 4 fps)
  public boolean charging, waitReload; public double charge, chargeT; public double camX = 520, camZ = 1; public int invCap; public double offT, battSpan;
  /** a visual effect request ("Boom" object in GDevelop) */
  public static final class Fx { public double x, y, scale, life, t; public String color; }
  public static final class Splinter { public double[][] poly; public double x, y, vx, vy, rot, w, sz, len, t, life, delay; public double[] col, edge; public double drag; public boolean hit; public double dmgK = 1; }

  public static void reset() { S = new World(); Waves.reset(); }
  public double surfaceY(double x) { return water.surfaceY(x); }
  public double surfaceYFast(double x) { return water.surfaceYFast(x); }
  public void splash(double x, double v, double r) { water.splash(x, v, r); }
  public void fx(double x, double y, double scale, double life, String color) { Fx f = new Fx(); f.x = x; f.y = y; f.scale = scale; f.life = life; f.color = color; fxList.add(f); }
  /** the player's dead are named one after the other (a big fight does not bury the other messages: the rest are counted) */
  public final java.util.ArrayDeque<String> mourn = new java.util.ArrayDeque<>(); public int mournMore;
  public void mourn(String name) { if (mourn.size() < 3) mourn.add(name + " died, may he rest"); else mournMore++; }
  public void pumpMourn() { if (msgT > 0) return; if (!mourn.isEmpty()) say(mourn.poll()); else if (mournMore > 0) { say(mournMore + " more sailors died, may they rest"); mournMore = 0; } }
  public void say(String m) { msg = m; msgT = 2.5; log.add(m); }
}
