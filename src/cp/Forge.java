package cp;

import cp.draw.Art;
import java.util.*;
import java.util.zip.*;

/** The artillery forge: the player draws a barrel profile, picks a metal, and the numbers of a gun come from the shape.
 *  A Gun (design) has a profile (x along the barrel from the breech, outer radius r, in game px), a bore, a breech thickness and a trunnion position.
 *  Stats: mass from the volume of metal, the safe pressure from the thinnest wall (Lame) against a pressure that falls along the bore, then shot speed, power, reload, strength, price and forge time.
 *  A finished design is registered as a gun type in Data.CANNONS (slots 12..) with a picture made by bending a metal texture around the profile. */
public final class Forge {
  private Forge() {}
  public static final int MAX_GUNS = 16, FIRST_SLOT = 12, MAX_PTS = 32, MAX_LEN = 340, MAX_WID = 110;

  /** a metal: density (cast iron = 1), tensile strength, gold per quintal, casting quality (flaws), time factor, colour of the procedural texture */
  public static final class Metal {
    public final String id, name, note; public final double dens, tens, price, castQ, time; public final double[] col; public final double shine;
    Metal(String id, String name, double dens, double tens, double price, double castQ, double time, double[] col, double shine, String note) { this.id = id; this.name = name; this.dens = dens; this.tens = tens; this.price = price; this.castQ = castQ; this.time = time; this.col = col; this.shine = shine; this.note = note; }
  }
  public static final Metal[] METALS = {
    new Metal("iron", "Cast iron", 1.00, 150, 4, 0.92, 1.0, new double[] { 70, 72, 78 }, 0.25, "cheap and heavy; brittle, casting flaws weaken it"),
    new Metal("bronze", "Gun bronze", 1.19, 240, 14, 0.97, 1.2, new double[] { 150, 104, 52 }, 0.55, "strong and sound; dear, and heavier"),
    new Metal("wrought", "Wrought iron", 1.07, 300, 10, 0.95, 1.5, new double[] { 96, 100, 112 }, 0.35, "hammered up in hoops: strong, slow to make"),
    new Metal("steel", "Crucible steel", 1.09, 520, 18, 0.93, 1.8, new double[] { 150, 156, 168 }, 0.75, "the strongest; very dear and slow") };
  public static Metal metal(String id) { for (Metal m : METALS) if (m.id.equals(id)) return m; return METALS[0]; }

  /** a gun design */
  public static final class Gun {
    public String id, name = "New gun", metal = "iron"; public double bore = 4.4, breech = 6, trun = 26;
    public final ArrayList<double[]> prof = new ArrayList<>();           // {x, r}, x from 0 (the breech end) to the muzzle
    public final ArrayList<Decal> decals = new ArrayList<>();            // pictures engraved into or raised from the barrel
    public final ArrayList<double[]> bp = new ArrayList<>();             // a bore that changes along the barrel: {x, diameter} from the breech face to the muzzle (empty: one diameter, `bore`, all along)
    /** bore diameter at x */
    public double bd(double x) {
      if (bp.isEmpty()) return bore; if (x <= bp.get(0)[0]) return bp.get(0)[1];
      for (int i = 1; i < bp.size(); i++) { double[] a = bp.get(i - 1), b = bp.get(i); if (x <= b[0]) { double d = b[0] - a[0]; return d < 1e-9 ? b[1] : a[1] + (b[1] - a[1]) * (x - a[0]) / d; } }
      return bp.get(bp.size() - 1)[1];
    }
    /** the narrowest bore between a and b, and the area of the bore (the integral of the diameter) between them */
    public double minBd(double a, double b) { double m = 1e9; for (double x = a; x <= b + 1e-9; x += 0.5) m = Math.min(m, bd(Math.min(x, b))); return Math.min(m, bd(b)); }
    /** the volume of the bore between a and b (a round bore: pi r^2 along the length) */
    public double volBd(double a, double b) { double v = 0; for (double x = a + 0.25; x < b; x += 0.5) { double r = bd(x) / 2; v += Math.PI * r * r * 0.5; } return Math.max(1e-6, v); }
    public double areaBd(double a, double b) { double v = 0; for (double x = a + 0.25; x < b; x += 0.5) v += bd(x) * 0.5; return Math.max(1e-6, v); }
    public double maxBd() { double m = bore; for (double[] q : bp) m = Math.max(m, q[1]); return m; }
    public int slot = -1, made, ver; public boolean locked;
    public String powder = "black"; public double cx0 = -1, cx1 = -1, fill = 0.6, ball = -1; public int allow = -1;     // the charge: which powder, where in the bore (from cx0 to cx1), how much of that space is powder; the shot's diameter; which shot the gun is rated for
    /** keep the charge inside the bore and the shot smaller than it; fill in what an old design lacks */
    public void fix() {
      double L = len();
      if (!bp.isEmpty()) { bp.sort((a, c) -> Double.compare(a[0], c[0])); bp.get(0)[0] = breech; if (bp.size() < 2) bp.add(new double[] { L, bp.get(0)[1] }); bp.get(bp.size() - 1)[0] = L; for (int i = bp.size() - 2; i > 0; i--) if (bp.get(i)[0] >= L - 0.2 || bp.get(i)[0] <= breech + 0.2) bp.remove(i); for (double[] q : bp) q[1] = Math.max(1, Math.min(MAX_WID - 2, q[1])); }
      if (cx0 < breech) cx0 = breech; if (cx1 < 0) cx1 = breech + 0.25 * (L - breech);
      cx1 = Math.max(cx0 + 0.5, Math.min(L - 4, cx1)); if (cx0 > cx1 - 0.5) cx0 = Math.max(breech, cx1 - 0.5);
      if (!bp.isEmpty()) bore = bd(cx1);
      fill = Math.max(0.05, Math.min(1, fill)); double gb = minBd(cx1, L); if (ball < 0) ball = Math.min(bore, gb) * 0.9; ball = Math.max(gb * 0.4, Math.min(gb * 0.99, ball));
      if (allow < 0) allow = defaultAllow(this); }
    public double len() { return prof.isEmpty() ? 0 : prof.get(prof.size() - 1)[0]; }
    public Gun copy() { Gun g = new Gun(); g.name = name; g.metal = metal; g.bore = bore; g.breech = breech; g.trun = trun; g.powder = powder; g.cx0 = cx0; g.cx1 = cx1; g.fill = fill; g.ball = ball; g.allow = allow; for (double[] p : prof) g.prof.add(p.clone()); for (double[] p : bp) g.bp.add(p.clone()); for (Decal d : decals) g.decals.add(d.copy()); return g; }
    /** outer radius at x (linear between the points) */
    public double r(double x) {
      if (prof.isEmpty()) return 0; if (x <= prof.get(0)[0]) return prof.get(0)[1];
      for (int i = 1; i < prof.size(); i++) { double[] a = prof.get(i - 1), b = prof.get(i); if (x <= b[0]) { double d = b[0] - a[0]; return d < 1e-9 ? b[1] : a[1] + (b[1] - a[1]) * (x - a[0]) / d; } }
      return prof.get(prof.size() - 1)[1];
    }
    public double maxR() { double m = 0; for (double[] p : prof) m = Math.max(m, p[1]); return m; }
  }

  /** a powder: strength per unit of charge (F, with its bulk density in), how sudden it is (brisance: a spike on the walls), how much it fouls the bore, price factor */
  public static final class Powder {
    public final String id, name, note; public final double F, brisance, foul, price; public final double[] col;
    Powder(String id, String name, double F, double brisance, double foul, double price, double[] col, String note) { this.id = id; this.name = name; this.F = F; this.brisance = brisance; this.foul = foul; this.price = price; this.col = col; this.note = note; }
  }
  public static final Powder[] POWDERS = {
    new Powder("black", "Gunpowder", 1.0, 0.0, 1.0, 1.0, new double[] { 150, 120, 84 }, "black powder: forgiving and slow-burning, but smoky and it fouls the bore"),
    new Powder("smokeless", "Smokeless", 2.4, 0.15, 0.25, 3.0, new double[] { 205, 190, 120 }, "2.4 times the strength, no fouling; it burns hot and fast"),
    new Powder("guncotton", "Guncotton", 3.0, 0.6, 0.1, 5.0, new double[] { 235, 235, 225 }, "the strongest; its sudden blow shatters weak barrels") };
  public static Powder powder(String id) { for (Powder p : POWDERS) if (p.id.equals(id)) return p; return POWDERS[0]; }
  /** the shots a forge gun can be rated for: the first seven of AMMO_ITEMS */
  public static final String[] SHOT = { "Round", "Heavy", "Chain", "Keg", "Bomb", "Carcass", "Bar" };
  public static int defaultAllow(Gun g) { int m = 1 | 4 | 64; if (g.ball / 3.96 > 1.0001) m |= 2; if (g.bore >= 7) m |= 8 | 16 | 32; return m; }
  /** how often a kind of shot jams in the bore (before the fit and the fouling) */
  static final double[] CLOG0 = { 0.004, 0.02, 0.03, 0.03, 0.04, 0.04, 0.03 };

  // ---- templates
  public static Gun template(int k) {
    Gun g = new Gun(); double[][] p;
    if (k == 1) { g.name = "Carronade"; g.bore = 6.6; g.breech = 6; g.trun = 12; p = new double[][] { { 0, 2.2 }, { 1.5, 4.6 }, { 6, 5.3 }, { 34, 5.3 }, { 36, 5.7 }, { 40, 5.7 } }; }
    else if (k == 2) { g.name = "Long gun"; g.bore = 5.4; g.breech = 7; g.trun = 40; p = new double[][] { { 0, 1.4 }, { 1.2, 3.0 }, { 3, 2.6 }, { 5, 5.2 }, { 40, 5.0 }, { 70, 4.1 }, { 94, 3.6 }, { 97, 4.2 }, { 100, 3.9 } }; }
    else if (k == 3) { g.name = "Mortar"; g.bore = 8.0; g.breech = 8; g.trun = 10; p = new double[][] { { 0, 4.5 }, { 3, 7.4 }, { 28, 7.6 }, { 30, 8.2 } }; }
    else { g.name = "Culverin"; g.bore = 4.4; g.breech = 6; g.trun = 26; p = new double[][] { { 0, 1.2 }, { 1, 2.6 }, { 2.5, 2.2 }, { 4, 3.9 }, { 20, 4.1 }, { 40, 3.6 }, { 56, 3.3 }, { 58, 3.7 }, { 62, 3.7 }, { 64, 3.4 } }; }
    for (double[] q : p) g.prof.add(q.clone()); g.fill = k == 1 ? 0.5 : k == 2 ? 0.65 : k == 3 ? 0.35 : 0.6; g.fix(); return g;
  }
  public static final String[] TEMPLATES = { "Culverin", "Carronade", "Long gun", "Mortar" };

  // ---- the numbers
  public static final class Stats {
    public double pk, ratio, burst, clog, bang, ballM, wind, charge, area, len, wid, mass, units, cal, dmg, spd, reload, hp, gold, labour, days, space, decks, rec, safeP, weakX, emin, emax, dr, ph;
    public boolean ok, mortar; public String problem = ""; public double[] margin;      // margin[i] = safe pressure of the wall at station i against what it must bear (1 = just enough)
  }
  static final double STEP = 1.0, SF = 1.5, PCAP = 150, MASS_REF_G = 0.025, BALL_REF = 3.96, MASS_EXP = 0.5, CAL_EXP = 0.55;
  static double volRef = -1, pRef = -1, lbRef = -1, KP = 1, eRef = 1, wfRef = 1;
  static double eOf(Gun g, Powder pw) { double L = g.len(); return pw.F * g.fill * g.volBd(g.cx0, g.cx1) * Math.log(Math.max(1.05, g.volBd(g.breech, L) / g.volBd(g.breech, g.cx1))); }      // the charge is a VOLUME: a gun twice as big carries eight times the powder, like its shot
  static double wf(Gun g) { double gb = g.minBd(g.cx1, g.len()), w = (gb - g.ball) / gb; return Math.max(0.25, 1 - 2.5 * w); }
  static void refs() {
    if (volRef >= 0) return; volRef = 0; Gun t = template(0); volRef = volume(t); Stats s = new Stats(); pRef = 1; double[] f = safe(t, metal("iron"), s); pRef = f[0]; lbRef = (t.len() - t.breech) / t.bore;
    double dl = t.fill * t.areaBd(t.cx0, t.cx1) / t.areaBd(t.breech, t.cx1); KP = 0.7 * f[0] / dl; eRef = eOf(t, POWDERS[0]); wfRef = wf(t);
  }
  static double volume(Gun g) {
    double v = 0, L = g.len();
    for (double x = STEP / 2; x < L; x += STEP) { double R = g.r(x), br = g.bd(x) / 2; v += Math.PI * R * R * STEP; if (x > g.breech) v -= Math.PI * br * br * STEP; }
    return Math.max(1, v);
  }
  /** {safe pressure, x of the weakest place}: the wall at each station (Lame) against the pressure shape: full over the chamber, falling toward the muzzle */
  static double[] safe(Gun g, Metal m, Stats st) {
    double L = g.len(), xc = g.cx1 > g.breech ? g.cx1 : g.breech + 0.25 * (L - g.breech), best = 1e9, bx = 0; int n = 0; double tens = m.tens * m.castQ;
    st.margin = new double[(int) Math.max(1, Math.floor(L / STEP))];
    for (double x = STEP / 2; x < L; x += STEP, n++) {
      double allow, shape;
      if (x > g.breech) { double R = g.r(x), br = g.bd(x) / 2; if (R <= br) { allow = 0; } else allow = tens * (R * R - br * br) / (R * R + br * br); shape = x < xc ? 1 : Math.pow(xc / x, 1.5); }
      else { double R = g.r(x); double b0 = g.bd(g.breech); allow = tens * Math.min(1.3, (g.breech - x + b0 * 0.5) / b0); shape = 1; }      // the solid breech: thick enough to take the blow
      double p = allow / shape; if (n < st.margin.length) st.margin[n] = p; if (p < best) { best = p; bx = x; }
    }
    return new double[] { best / SF, bx };
  }
  public static Stats stats(Gun g) {
    g.fix(); refs(); Stats s = new Stats(); Metal m = metal(g.metal); Powder pw = powder(g.powder); double L = g.len(); s.len = L - g.trun; s.wid = 2 * g.maxR(); s.problem = "";
    if (g.prof.size() < 2) { s.problem = "Draw at least two points."; return s; }
    double minWall = 1e9; for (double x = g.breech; x < L; x += 0.5) minWall = Math.min(minWall, g.r(x) - g.bd(x) / 2);
    double lin = volume(g) / volRef * m.dens; s.mass = MASS_REF_G * Math.pow(lin, MASS_EXP); s.units = MASS_REF_G * lin * 1000 * 1.12;         // the metal bought is the real amount; the weight in the game follows the stock guns (a Rodman is not 200 culverins)
    double br0 = g.ball / BALL_REF; s.cal = br0 <= 1.5 ? br0 : 1.5 * Math.pow(br0 / 1.5, CAL_EXP);
    double[] f = safe(g, m, s); s.safeP = f[0]; s.weakX = f[1]; double lb = (L - g.breech) / g.bore;
    double dl = g.fill * g.areaBd(g.cx0, g.cx1) / g.areaBd(g.breech, g.cx1); s.pk = KP * pw.F * dl * (1 + pw.brisance); s.ratio = s.pk / Math.max(1e-6, s.safeP);
    s.burst = burstP(s.ratio);
    double en = eOf(g, pw) / eRef; s.bang = Math.max(0.2, Math.min(4, en)); double gb = g.minBd(g.cx1, L); s.wind = (gb - g.ball) / gb; s.area = g.fill * g.areaBd(g.cx0, g.cx1); s.charge = pw.F * s.area / 100;
    s.ballM = Math.pow(g.ball / BALL_REF, 3); s.spd = Math.max(0.3, Math.min(3.2, Math.sqrt(en / s.ballM * wf(g) / wfRef) * Math.pow(s.ballM, 0.25)));      // bigger shot keeps its speed better: a scaled-up culverin matches a basilisk
    s.clog = clogP(g, 0);
    s.dmg = s.cal * s.cal; double rx = Math.pow(g.bore / 4.4, 1.5); if (rx > 16) rx = 16 * Math.pow(rx / 16, 0.35);      // loading grows more slowly past a Rodman (16): the biggest gun takes about twice as long
    s.reload = Math.min(32, Math.max(0.55, rx));      // the powder no longer slows the loading (a stronger charge is not harder to ram); never more than twice a Rodman s.hp = Math.round(40 + 740 * s.mass * Math.min(2.5, Math.pow(lin, 0.3))); s.rec = 0.8 + 0.2 * s.cal * s.cal * s.spd; { double rcap = 380 * Math.sqrt(s.cal / 1.7) * Math.sqrt(s.spd / 1.9) / (lb < 4.5 ? 1.5 : 1) / (30 * s.cal * s.cal); s.rec = Math.min(s.rec, Math.max(0.8, rcap)); s.rec = Math.max(0.5, s.rec * 0.6); }      // a cast gun is bedded on a heavy carriage with breeching: 40% less kick on the frame      // the kick grows with the shot, but a huge gun is built to take it: a bit over twice a Rodman at the very largest
    s.mortar = lb < 4.5; s.emin = s.mortar ? 50 : 0; s.emax = s.mortar ? 85 : Math.max(18, Math.min(60, 62 - L / 3)); s.dr = Math.max(0.15, Math.min(0.7, 0.19 + 0.3 * (s.cal - 1)));
    s.ph = Math.round(3 + s.wid * 0.6); s.space = Math.round(4 + 0.9 * Math.sqrt(L * s.wid)); s.decks = s.wid > 40 ? 3 : s.wid > 30 ? 2 : 1;
    s.labour = Math.round(30 + 0.8 * s.units); s.gold = Math.round(s.labour + s.units * m.price); s.days = Math.max(2, Math.min(365, Math.round((1.5 + 0.06 * s.units) * m.time)));
    if (L < 16) s.problem = "Too short (16 px at least)."; else if (L > MAX_LEN) s.problem = "Too long (" + MAX_LEN + " px at most: twice the 20-inch Rodman)."; else if (g.minBd(g.breech, L) < 1.5) s.problem = "The bore is too narrow (1.5 px at least).";
    else if (s.wid > MAX_WID) s.problem = "Too wide (" + MAX_WID + " px at most: twice the 20-inch Rodman)."; else if (g.breech < g.bd(g.breech) * 0.6) s.problem = "The breech is too thin: it would blow out.";
    else if (g.breech > L - 8) s.problem = "The breech leaves no room for a bore.";
    else if (minWall < 0.8) s.problem = String.format(Locale.ROOT, "The wall is too thin at %.0f px from the breech.", s.weakX);
    else if (g.trun < 1 || g.trun > L - 3) s.problem = "The trunnions must sit on the barrel.";
    else if (g.ball < gb * 0.4) s.problem = "The shot is too small for the bore."; else if (g.allow == 0) s.problem = "Rate the gun for at least one kind of shot.";
    else if (g.prof.size() > MAX_PTS) s.problem = "Too many points.";
    s.ok = s.problem.isEmpty(); return s;
  }

  /** the chance that a kind of shot (an index of AMMO_ITEMS) jams in the bore: how tight it fits, what fouls the bore, and the kind of shot */
  public static double clogP(Gun g, int ammo) { double gb = g.minBd(g.cx1, g.len()); return clogP((gb - g.ball) / gb, powder(g.powder).foul, ammo); }
  public static double clogP(double w, double foul, int ammo) {
    if (w <= 0.004) return 1; double tight = Math.max(0, Math.min(1.25, (0.08 - w) / 0.08));
    return Math.max(0, Math.min(1, CLOG0[Math.max(0, Math.min(6, ammo))] * foul * (0.6 + 5 * tight)));
  }
  /** the chance of a premature burst of a shell in the barrel: a hard blow on the fuse */
  /** the chance of a burst at a given load ratio (pressure against what the barrel takes) */
  public static double burstP(double ratio) { return ratio <= 0.8 ? 0 : ratio <= 1 ? 0.01 * (ratio - 0.8) / 0.2 : ratio >= SF ? 1 : 0.01 + 0.64 * (ratio - 1) / (SF - 1); }
  public static double shellP(double pk) { return Math.max(0, Math.min(0.6, (pk - 20) / 60)); }

  // ---- the registry: designs known to the game, and their gun types
  public static final ArrayList<Gun> GUNS = new ArrayList<>();
  public static void clear() { for (Gun g : GUNS) if (g.slot >= 0 && Data.CANNONS[g.slot] != null) Data.CANNONS[g.slot] = null; GUNS.clear(); }
  public static Gun bySlot(int slot) { for (Gun g : GUNS) if (g.slot == slot) return g; return null; }
  public static Gun byId(String id) { for (Gun g : GUNS) if (g.id.equals(id)) return g; return null; }
  public static int freeSlot() { for (int s = FIRST_SLOT; s < Data.CANNONS.length; s++) if (Data.CANNONS[s] == null && bySlot(s) == null) return s; return -1; }
  /** add a design to the game (gets a slot and a gun type); null when full */
  public static Gun add(Gun g) {
    if (GUNS.size() >= MAX_GUNS) return null; g.name = freshName(g.name); int s = freeSlot(); if (s < 0) return null; g.slot = s; if (g.id == null) g.id = "g" + s + "_" + Long.toString(System.nanoTime() % 100000, 36); GUNS.add(g); register(g); Roster.R.dirty = true; return g;
  }
  /** a name no stock gun and no other design has (the templates are named like the stock guns, which made them easy to mix up in the lists) */
  public static String freshName(String base) {
    String b = base.trim().isEmpty() ? "Gun" : base.trim(); boolean stock = false; for (Data.Cannon c : Data.CANNONS) if (c != null && !c.forged && c.name.equalsIgnoreCase(b)) stock = true;
    if (stock) b = "Custom " + b.substring(0, 1).toLowerCase() + b.substring(1); String nm = b; int k = 2;
    while (true) { boolean taken = false; for (Gun g : GUNS) if (g.name.equalsIgnoreCase(nm)) taken = true; for (Data.Cannon c : Data.CANNONS) if (c != null && !c.forged && c.name.equalsIgnoreCase(nm)) taken = true; if (!taken) return nm; nm = b + " " + k++; }
  }
  /** (re)make the gun type and the picture of a design */
  public static void register(Gun g) {
    Stats st = stats(g); Data.Cannon c = new Data.Cannon(g.name, st.dr, st.mass, st.hp, Math.max(4, st.len), Math.max(2, st.wid), st.dmg, st.spd, st.reload, Math.max(10, st.gold), st.cal, st.space, st.decks);
    c.index = g.slot; c.forged = true; c.allow = g.allow; c.burst = st.burst; c.ratio = st.ratio; c.bang = st.bang; c.bore = g.bore; c.foul = powder(g.powder).foul; c.wind = st.wind; c.pk = st.pk; c.rec = st.rec; c.emin = st.emin; c.emax = st.emax; c.ph = st.ph; if (st.wid >= 18 || st.mortar) { c.sideSet = true; c.side = false; }
    g.ver++; String key = "fg" + g.slot + "v" + g.ver; c.art = key; c.sideArt = key; if (st.ok || st.problem.length() > 0) sprite(g, key, st);
    Data.CANNONS[g.slot] = c;
  }
  public static void rename(Gun g, String n) { Roster.R.dirty = true; g.name = n; if (g.slot >= 0 && Data.CANNONS[g.slot] != null) Data.CANNONS[g.slot].name = n; }

  // ---- the picture: the metal texture bent around the profile (a surface of revolution, lit from above and the left)
  public static final int S = 4;                                      // sprite pixels per game px
  /** a user's metal texture {w, h, argb...} for a metal id, set by the application (null: the procedural one) */
  public static java.util.function.Function<String, int[]> loader;
  static final HashMap<String, int[]> TEXC = new HashMap<>();
  static int[] tex(Metal m) {
    int[] t = TEXC.get(m.id); if (t != null) return t;
    if (loader != null) { try { t = loader.apply(m.id); } catch (RuntimeException e) { t = null; } }
    if (t == null) t = procedural(m); TEXC.put(m.id, t); return t;
  }
  public static void reloadTextures() { TEXC.clear(); }
  static double hash(int x, int y, int s) { int h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h ^ (h >>> 13)) * 1274126177; h ^= h >>> 16; return (h & 0xffff) / 65535.0; }
  static double vnoise(double x, double y, int s) { int xi = (int) Math.floor(x), yi = (int) Math.floor(y); double fx = x - xi, fy = y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
    double a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s); return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy; }
  /** a tiling 128 x 128 metal texture when no picture file is given */
  static int[] procedural(Metal m) {
    int W = 128; int[] t = new int[2 + W * W]; t[0] = W; t[1] = W; int seed = m.id.hashCode();
    for (int y = 0; y < W; y++) for (int x = 0; x < W; x++) {
      double n = 0, amp = 0.5, fr = 4; for (int o = 0; o < 4; o++) { n += amp * wrapNoise(x / (double) W * fr, y / (double) W * fr, (int) fr, seed + o); amp *= 0.5; fr *= 2; }
      double streak = wrapNoise(x / (double) W * 3, y / (double) W * 24, 24, seed + 9);          // grain along the barrel
      double sp = hash(x, y, seed) > 0.985 ? 0.35 : 0; double k;
      if (m.id.equals("bronze")) k = 0.72 + 0.5 * n + 0.15 * (streak - 0.5) + (wrapNoise(x / (double) W * 6, y / (double) W * 6, 6, seed + 5) > 0.72 ? -0.18 : 0);
      else if (m.id.equals("wrought")) k = 0.7 + 0.35 * n + 0.45 * (streak - 0.5);
      else if (m.id.equals("steel")) k = 0.85 + 0.2 * n + 0.35 * (streak - 0.5) * 0.7;
      else k = 0.62 + 0.55 * n - sp * 0.5 + 0.1 * (streak - 0.5);
      double r = m.col[0] * k, g = m.col[1] * k, b = m.col[2] * k; if (m.id.equals("bronze") && wrapNoise(x / (double) W * 6, y / (double) W * 6, 6, seed + 5) > 0.78) { r *= 0.7; g *= 1.15; b *= 1.1; }       // green patina
      t[2 + y * W + x] = 0xff000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }
    return t;
  }
  static double wrapNoise(double x, double y, int period, int seed) { int p = Math.max(1, period); int xi = (int) Math.floor(x), yi = (int) Math.floor(y); double fx = x - xi, fy = y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
    double a = hash(Math.floorMod(xi, p), Math.floorMod(yi, p), seed), b = hash(Math.floorMod(xi + 1, p), Math.floorMod(yi, p), seed), c = hash(Math.floorMod(xi, p), Math.floorMod(yi + 1, p), seed), d = hash(Math.floorMod(xi + 1, p), Math.floorMod(yi + 1, p), seed);
    return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy; }
  static int clamp255(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
  static int sample(int[] t, double u, double v) {
    int w = t[0], h = t[1]; u = u - Math.floor(u / w) * w; v = v - Math.floor(v / h) * h; int x0 = (int) u, y0 = (int) v, x1 = (x0 + 1) % w, y1 = (y0 + 1) % h; double fx = u - x0, fy = v - y0; int out = 0;
    for (int sh = 16; sh >= 0; sh -= 8) { double a = (t[2 + y0 * w + x0] >> sh) & 255, b = (t[2 + y0 * w + x1] >> sh) & 255, c = (t[2 + y1 * w + x0] >> sh) & 255, d = (t[2 + y1 * w + x1] >> sh) & 255; double r = (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy; out |= clamp255(r) << sh; }
    return out;
  }
  /** the barrel as pixels: {w, h, padX, cy, argb...}; breech at the left, muzzle at the right, the axis on the row cy */
  public static int[] render(Gun g, Metal m) {
    double L = g.len(), R = Math.max(1, g.maxR()); int pad = 4, W = (int) Math.ceil(L * S) + 2 * pad, H = (int) Math.ceil(2 * R * S) + 2 * pad, cy = H / 2; int[] px = new int[W * H]; int[] T = tex(m);
    double lx = -0.25, ly = -0.6, lz = 0.76, ln = Math.sqrt(lx * lx + ly * ly + lz * lz); lx /= ln; ly /= ln; lz /= ln; double hx = lx, hy = ly, hz = lz + 1, hn = Math.sqrt(hx * hx + hy * hy + hz * hz); hx /= hn; hy /= hn; hz /= hn;
    double tsc = T[0] / 40.0; int seed = m.id.hashCode();
    // pass 1: the height of the surface in game px (casting grain, pitting, and the engraved or raised pictures), and the coverage of the barrel
    float[] ht = new float[W * H], dec = new float[W * H], sv = new float[W * H], cz0 = new float[W * H]; boolean[] in = new boolean[W * H]; double[] rr = new double[W];
    for (int i = 0; i < W; i++) { double x = (i - pad + 0.5) / S; rr[i] = x < 0 || x > L ? 0 : g.r(x); }
    ArrayList<float[]> dm = new ArrayList<>(); for (Decal d : g.decals) dm.add(d.mask(Math.max(64, Math.min(512, (int) (d.w * S * 1.6)))));
    double pitAmt = m.id.equals("bronze") ? 0.5 : m.id.equals("steel") ? 0.12 : 1.0;
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
      double r = rr[i]; if (r <= 0.05) continue; double x = (i - pad + 0.5) / S, y = (j - cy + 0.5) / S; if (Math.abs(y) > r + 0.5 / S) continue;
      double s = Math.max(-1, Math.min(1, y / r)), theta = Math.asin(s); in[j * W + i] = true; sv[j * W + i] = (float) s; cz0[j * W + i] = (float) Math.sqrt(1 - s * s);
      double u = x * tsc, v = theta * r * tsc + T[1] * 0.37; int c = sample(T, u, v); double lum = (0.3 * ((c >> 16) & 255) + 0.59 * ((c >> 8) & 255) + 0.11 * (c & 255)) / 255.0;
      double gx = x * 1.3, gy = theta * r * 1.3, n1 = vnoise(gx * 2.2, gy * 2.2, seed), n2 = vnoise(gx * 7, gy * 7, seed + 3), n3 = vnoise(gx * 19, gy * 19, seed + 5);
      double h = 0.10 * lum + 0.07 * (n1 - 0.5) + 0.05 * (n2 - 0.5) + 0.035 * (n3 - 0.5);
      double pit = vnoise(gx * 9, gy * 9, seed + 11); if (pit > 0.8) h -= (pit - 0.8) * 2.2 * pitAmt;               // casting pits
      double dh = 0;
      for (int k = 0; k < g.decals.size(); k++) { Decal d = g.decals.get(k); float[] mk = dm.get(k); double rd = Math.max(1.0, g.r(Math.max(0, Math.min(L, d.x)))), th0 = Math.toRadians(d.ang);
        double pdx = x - d.x, pa = (theta - th0) * (0.5 * (r + rd)), ca = Math.cos(Math.toRadians(-d.rot)), sa = Math.sin(Math.toRadians(-d.rot)), qx = pdx * ca - pa * sa, qa = pdx * sa + pa * ca, uu = qx / d.w + 0.5, vv = qa / (d.w * d.asp) + 0.5;
        if (uu < -0.01 || uu > 1.01 || vv < -0.01 || vv > 1.01) continue; double cv = d.at(mk, uu, vv); if (cv <= 0) continue; double amt = (0.18 + 1.5 * d.depth) * cv; dh += d.emboss ? amt : -amt; dec[j * W + i] = (float) Math.max(dec[j * W + i], cv); }
      ht[j * W + i] = (float) (h + dh);
    }
    // a soft edge on the pictures, so a cut has a bevel
    float[] hs = new float[W * H]; for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { if (!in[j * W + i]) continue; float sum = 0, k = 0; for (int dj = -1; dj <= 1; dj++) for (int di = -1; di <= 1; di++) { int x = i + di, y = j + dj; if (x < 0 || y < 0 || x >= W || y >= H || !in[y * W + x]) continue; float w = (di == 0 || dj == 0) ? 2 : 1; if (di == 0 && dj == 0) w = 4; sum += ht[y * W + x] * w; k += w; } hs[j * W + i] = dec[j * W + i] > 0 || true ? sum / k : ht[j * W + i]; }
    // pass 2: light it: the barrel's own round shape, with the height field bending the normal
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
      if (!in[j * W + i]) continue; double r = rr[i], x = (i - pad + 0.5) / S, y = (j - cy + 0.5) / S, s = sv[j * W + i], cz = cz0[j * W + i]; double a = Math.abs(y);
      double d1 = 0.8, dr = (g.r(Math.min(L, x + d1)) - g.r(Math.max(0, x - d1))) / (Math.min(L, x + d1) - Math.max(0, x - d1)); dr = Math.max(-3, Math.min(3, dr));
      double hl = i > 0 && in[j * W + i - 1] ? hs[j * W + i - 1] : hs[j * W + i], hr = i + 1 < W && in[j * W + i + 1] ? hs[j * W + i + 1] : hs[j * W + i], hu = j > 0 && in[(j - 1) * W + i] ? hs[(j - 1) * W + i] : hs[j * W + i], hd = j + 1 < H && in[(j + 1) * W + i] ? hs[(j + 1) * W + i] : hs[j * W + i];
      double gxh = (hr - hl) * S / 2 * 1.0, gyh = (hd - hu) * S / 2 * 1.0;      // slope of the height per game px
      double nx = -dr * cz - gxh * 1.6, ny = s - gyh * 1.6, nz = cz, nn = Math.sqrt(nx * nx + ny * ny + nz * nz); nx /= nn; ny /= nn; nz /= nn;
      double diff = Math.max(0, nx * lx + ny * ly + nz * lz), spec = Math.pow(Math.max(0, nx * hx + ny * hy + nz * hz), 14 + 46 * m.shine) * (0.2 + 0.9 * m.shine), rim = 0.5 + 0.5 * Math.pow(cz, 0.6);
      double theta = Math.asin(s), u = x * tsc, v = (theta * r) * tsc + T[1] * 0.37; int c = sample(T, u, v);
      // ambient occlusion: the height against its neighbourhood (cuts and pits go dark, ridges light)
      double mean = 0; int cn = 0; for (int dj = -3; dj <= 3; dj += 3) for (int di = -3; di <= 3; di += 3) { int xx = i + di, yy = j + dj; if (xx < 0 || yy < 0 || xx >= W || yy >= H || !in[yy * W + xx]) continue; mean += hs[yy * W + xx]; cn++; } mean = cn > 0 ? mean / cn : hs[j * W + i];
      double ao = Math.max(0.45, Math.min(1.25, 1 + (hs[j * W + i] - mean) * 1.7));
      double wear = Math.max(0, (hs[j * W + i] - mean)) * 2.2 * (m.shine + 0.3);                                 // bright worn edges
      double dd = dec[j * W + i], tint = 1 - (m.id.equals("bronze") ? 0.18 : 0.12) * dd * (hs[j * W + i] < mean ? 1 : 0);
      double k = (0.22 + 0.9 * diff) * rim * ao * tint, sky = 0.5 + 0.5 * (-ny) * m.shine * 0.5, ev = 1 + wear * 0.6;
      double cr = ((c >> 16) & 255) * k * (0.9 + sky * 0.2) * ev + 255 * spec * ao, cg = ((c >> 8) & 255) * k * (0.9 + sky * 0.2) * ev + 255 * spec * ao, cb = (c & 255) * k * (0.9 + sky * 0.2) * ev + 255 * spec * ao;
      double dust = vnoise(x * 0.9, theta * r * 0.9, seed + 21); if (m.id.equals("iron") || m.id.equals("wrought")) { double rust = Math.max(0, dust - 0.62) * 1.6 * (hs[j * W + i] < mean ? 1.5 : 0.6); cr += 60 * rust * k; cg += 22 * rust * k; cb -= 6 * rust * k; cr *= 1 - 0.25 * rust; cg *= 1 - 0.2 * rust; cb *= 1 - 0.35 * rust; }
      if (m.id.equals("bronze")) { double pat = Math.max(0, dust - 0.66) * 1.8 * (hs[j * W + i] < mean ? 1.6 : 0.5); cr = cr * (1 - 0.5 * pat) + 40 * pat * k; cg = cg * (1 + 0.1 * pat) + 70 * pat * k; cb = cb * (1 - 0.1 * pat) + 55 * pat * k; }
      double al = Math.max(0, Math.min(1, (r - a) * S + 0.5)); px[j * W + i] = ((int) Math.round(al * 255) << 24) | (clamp255(cr) << 16) | (clamp255(cg) << 8) | clamp255(cb);
    }
    // the trunnion: a lit disc on the side of the barrel
    double rt = Math.max(1.6, 0.5 * g.r(g.trun)); int tx = (int) Math.round(g.trun * S) + pad;
    for (int j = Math.max(0, cy - (int) (rt * S) - 2); j < Math.min(H, cy + (int) (rt * S) + 3); j++) for (int i = Math.max(0, tx - (int) (rt * S) - 2); i < Math.min(W, tx + (int) (rt * S) + 3); i++) {
      double dx = (i + 0.5 - tx) / S, dy = (j + 0.5 - cy) / S, dd = Math.sqrt(dx * dx + dy * dy); if (dd > rt) continue; double q = dd / rt, nz = Math.sqrt(1 - q * q * 0.9), nxl = dx / rt * 0.45, nyl = dy / rt * 0.45, diff = Math.max(0, nxl * lx + nyl * ly + nz * lz) * 0.9;
      int c = sample(T, dx * tsc + 60, dy * tsc + 33); double k = 0.35 + 0.8 * diff, ring = q > 0.82 ? 0.55 : q < 0.22 ? 0.6 : 1;
      int cr = clamp255(((c >> 16) & 255) * k * ring), cg = clamp255(((c >> 8) & 255) * k * ring), cb = clamp255((c & 255) * k * ring); px[j * W + i] = 0xff000000 | (cr << 16) | (cg << 8) | cb;
    }
    int[] out = new int[4 + px.length]; out[0] = W; out[1] = H; out[2] = pad; out[3] = cy; System.arraycopy(px, 0, out, 4, px.length); return out;
  }
  /** make the picture of a design and register it as an art entry (Art.CAN + a texture) under key */
  static void sprite(Gun g, String key, Stats st) {
    int[] r = render(g, metal(g.metal)); int W = r[0], H = r[1], pad = r[2], cy = r[3]; int[] argb = new int[W * H]; System.arraycopy(r, 4, argb, 0, argb.length);
    Art.Can c = new Art.Can(); c.w = W; c.h = H; c.px = g.trun * S + pad; c.py = cy; c.mx = g.len() * S + pad; c.my = cy; c.pu = c.px; c.cy = cy; c.th = Math.max(2, 2 * g.maxR() * S); c.bot = H;
    Art.CAN.put(key, c); Art.replace("can:" + key, png(W, H, argb), W, H);
  }
  /** the picture of a design for the decorating screen: {w, h, pad, cy}; the art entry is can:forgedec */
  public static int[] preview(Gun g) {
    int[] r = render(g, metal(g.metal)); int W = r[0], H = r[1]; int[] argb = new int[W * H]; System.arraycopy(r, 4, argb, 0, argb.length); Art.replace("can:forgedec", png(W, H, argb), W, H); return new int[] { W, H, r[2], r[3] };
  }
  public static void rebuild(Gun g) { if (g.slot >= 0) register(g); Roster.R.dirty = true; }

  // ---- a plain PNG writer (8-bit RGBA), so the picture works with any renderer
  static byte[] png(int w, int h, int[] argb) {
    try {
      java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); o.write(new byte[] { (byte) 137, 80, 78, 71, 13, 10, 26, 10 });
      java.io.ByteArrayOutputStream ih = new java.io.ByteArrayOutputStream(); java.io.DataOutputStream d = new java.io.DataOutputStream(ih); d.writeInt(w); d.writeInt(h); d.writeByte(8); d.writeByte(6); d.writeByte(0); d.writeByte(0); d.writeByte(0); chunk(o, "IHDR", ih.toByteArray());
      byte[] raw = new byte[h * (1 + 4 * w)]; int q = 0; for (int y = 0; y < h; y++) { raw[q++] = 0; for (int x = 0; x < w; x++) { int p = argb[y * w + x]; raw[q++] = (byte) (p >> 16); raw[q++] = (byte) (p >> 8); raw[q++] = (byte) p; raw[q++] = (byte) (p >>> 24); } }
      Deflater df = new Deflater(6); df.setInput(raw); df.finish(); java.io.ByteArrayOutputStream z = new java.io.ByteArrayOutputStream(); byte[] buf = new byte[8192]; while (!df.finished()) { int n = df.deflate(buf); z.write(buf, 0, n); } df.end();
      chunk(o, "IDAT", z.toByteArray()); chunk(o, "IEND", new byte[0]); return o.toByteArray();
    } catch (java.io.IOException e) { throw new RuntimeException(e); }
  }
  static void chunk(java.io.ByteArrayOutputStream o, String type, byte[] data) throws java.io.IOException {
    java.io.DataOutputStream d = new java.io.DataOutputStream(o); d.writeInt(data.length); byte[] t = type.getBytes("US-ASCII"); d.write(t); d.write(data); CRC32 c = new CRC32(); c.update(t); c.update(data); d.writeInt((int) c.getValue());
  }

  // ---- the job of casting
  public static final class Job { public int slot, n; public double days, total; }
  /** what a cast of n guns needs: {quintals of metal, gold} */
  /** what a cast of n guns needs: {quintals of metal, gold, quintals to buy, quintals taken from your stock}. Metal you already have is used up first, so only the shortfall is paid for (at the metal's price) on top of the labour. */
  public static double[] need(Gun g, int n) {
    Stats s = stats(g); double units = s.units * n, have = Roster.R.metalOf(g.metal), use = Math.min(have, units), buy = units - use;
    return new double[] { units, s.labour * n + buy * metal(g.metal).price, buy, use };
  }
  /** quintals of metal a cast gun gives back when it is melted down */
  public static final double MELT_YIELD = 0.9;
  public static double melt(Gun g) { return stats(g).units * MELT_YIELD; }
  public static double daysFor(Gun g, int n) { Stats s = stats(g); return s.days * (1 + 0.6 * (n - 1)); }

  // ---- saving
  /** one design as a JSON map (shared by the save file and the export) */
  static Map<String, Object> gunMap(Gun g) {
    Map<String, Object> o = new LinkedHashMap<>(); o.put("id", g.id); o.put("name", g.name); o.put("metal", g.metal); o.put("bore", g.bore); o.put("breech", g.breech); o.put("trun", g.trun); o.put("slot", (double) g.slot); o.put("made", (double) g.made); o.put("locked", g.locked); o.put("powder", g.powder); o.put("cx0", g.cx0); o.put("cx1", g.cx1); o.put("fill", g.fill); o.put("ball", g.ball); o.put("allow", (double) g.allow); ArrayList<Object> bl = new ArrayList<>(); for (double[] q : g.bp) { bl.add(q[0]); bl.add(q[1]); } o.put("bp", bl); if (!g.decals.isEmpty()) { ArrayList<Object> dl = new ArrayList<>(); for (Decal d : g.decals) dl.add(d.toMap()); o.put("decals", dl); }
      ArrayList<Object> p = new ArrayList<>(); for (double[] q : g.prof) { p.add(q[0]); p.add(q[1]); } o.put("prof", p); return o;
  }
  /** designs for sharing: a file {cannonPoolGun:1, guns:[...]}; the slot and the cast count stay behind */
  public static String exportText(List<Gun> gs) {
    ArrayList<Object> l = new ArrayList<>(); for (Gun g : gs) { Map<String, Object> o = gunMap(g); o.remove("id"); o.remove("slot"); o.remove("made"); o.remove("locked"); l.add(o); }
    LinkedHashMap<String, Object> r = new LinkedHashMap<>(); r.put("cannonPoolGun", 1.0); r.put("guns", l); return cp.yard.Js.str(r);
  }
  /** testing only: the export / import buttons of the forge (set to false for the finished game; the gun files are never part of a release) */
  public static final boolean TEST_TOOLS = true;
  public static int imported;       // designs added by the last imports (read and cleared by the shipyard)
  /** add the designs of an export file as new designs; the number added (0 for a file that is not one) */
  public static int importText(String txt) {
    int n = 0; try {
      Map<String, Object> m = cp.yard.Js.O(cp.yard.Js.parse(txt)); if (!TEST_TOOLS || m == null || m.get("cannonPoolGun") == null) return 0; List<Object> l = cp.yard.Js.L(m.get("guns")); if (l == null) return 0;
      ArrayList<Object> one = new ArrayList<>();
      for (Object o : l) { Map<String, Object> g = cp.yard.Js.O(o); if (g == null) continue; g.put("slot", (double) Data.CANNONS.length); one.add(g); }
      for (Object o : one) { int before = GUNS.size(); ArrayList<Object> single = new ArrayList<>(); single.add(o); Gun g = fromMap(cp.yard.Js.O(o)); if (g == null) continue; boolean dup = false; String nt = exportText(java.util.Arrays.asList(g)); for (Gun e : GUNS) if (e.name.equals(g.name) && exportText(java.util.Arrays.asList(e)).equals(nt)) dup = true; if (dup) continue; Gun a = add(g); if (a != null) { rebuild(a); n++; } }
    } catch (RuntimeException e) { return n; }
    imported += n; return n;
  }
  public static List<Object> toJson() {
    ArrayList<Object> l = new ArrayList<>();
    for (Gun g : GUNS) l.add(gunMap(g));
    return l;
  }
  /** a design from its JSON map (null if it has no outline) */
  static Gun fromMap(Map<String, Object> m) {
    Gun g = new Gun(); g.id = m.get("id") instanceof String ? (String) m.get("id") : null; g.name = m.get("name") instanceof String ? (String) m.get("name") : "Gun"; g.metal = m.get("metal") instanceof String ? (String) m.get("metal") : "iron";
      g.bore = cp.yard.Js.n(m, "bore", 4.4); g.breech = cp.yard.Js.n(m, "breech", 6); g.trun = cp.yard.Js.n(m, "trun", 20); g.slot = (int) cp.yard.Js.n(m, "slot", -1); g.made = (int) cp.yard.Js.n(m, "made", 0); g.powder = m.get("powder") instanceof String ? (String) m.get("powder") : "black"; g.cx0 = cp.yard.Js.n(m, "cx0", -1); g.cx1 = cp.yard.Js.n(m, "cx1", -1); g.fill = cp.yard.Js.n(m, "fill", 0.6); g.ball = cp.yard.Js.n(m, "ball", -1); g.allow = (int) cp.yard.Js.n(m, "allow", -1); List<Object> bpl = cp.yard.Js.L(m.get("bp")); if (bpl != null) for (int i = 0; i + 1 < bpl.size(); i += 2) g.bp.add(new double[] { cp.yard.Js.n(bpl.get(i), 0), cp.yard.Js.n(bpl.get(i + 1), 1) }); g.locked = Boolean.TRUE.equals(m.get("locked")); List<Object> dll = cp.yard.Js.L(m.get("decals")); if (dll != null) for (Object o : dll) { Decal d = Decal.fromMap(cp.yard.Js.O(o)); if (d != null && g.decals.size() < Decal.MAX_DECALS) g.decals.add(d); }
      List<Object> p = cp.yard.Js.L(m.get("prof")); if (p == null) return null; for (int i = 0; i + 1 < p.size(); i += 2) g.prof.add(new double[] { cp.yard.Js.n(p.get(i), 0), cp.yard.Js.n(p.get(i + 1), 0) });
    return g;
  }
  public static void fromJson(List<Object> l) {
    clear(); if (l == null) return;
    for (Object o : l) { Map<String, Object> m = cp.yard.Js.O(o); if (m == null || GUNS.size() >= MAX_GUNS) continue; Gun g = fromMap(m); if (g == null) continue;
      if (g.prof.size() < 2 || g.slot < FIRST_SLOT || g.slot >= Data.CANNONS.length || bySlot(g.slot) != null) continue; if (g.id == null) g.id = "g" + g.slot; GUNS.add(g); register(g); }
  }
}
