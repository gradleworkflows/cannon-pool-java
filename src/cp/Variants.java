package cp;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.*;

/** Ship variety: every enemy of a base type is rolled a little differently so no two ships are alike. dress() takes the base design and gives back a fresh copy with its own crew size and skill, wear,
 *  paint, sail tint, mast heights and sail sizes (within limits), and a few guns swapped from the type's own list; the roll also says what the captain is after (intent) and how rich the ship is.
 *  The limits live in res/art/variants.json ("default", then the ship's "class"), and a base ship can carry its own "variants" object in its JSON (same keys, plus gunPool / richPool: the cannon names it may use). */
public final class Variants {
  private Variants() {}
  /** off for the regression digest (-Dcp.novariants=true) */
  public static boolean ON = !Boolean.getBoolean("cp.novariants");
  /** what the captain is out for: most want your goods (robber: disables you and boards), some only want you dead (killer), and the very big ships are rich but seldom bother with small fry (grand) */
  public static final int ROBBER = 0, KILLER = 1, GRAND = 2;
  public static final String[] INTENT = { "robber", "killer", "grand" };

  public static final class Roll {
    public double crewFill = 1, skillLo = 0.05, skillHi = 0.6, wear, wealth = 1, mastK = 1, sailK = 1; public int intent = ROBBER; public boolean rich; public int swapped, richGuns; public String cls = "";
    @Override public String toString() { return INTENT[intent] + (rich ? " (rich)" : "") + " crew " + Math.round(crewFill * 100) + "% skill " + String.format(Locale.ROOT, "%.2f-%.2f", skillLo, skillHi) + " wear " + String.format(Locale.ROOT, "%.2f", wear) + " mast x" + String.format(Locale.ROOT, "%.2f", mastK) + " sails x" + String.format(Locale.ROOT, "%.2f", sailK) + " guns swapped " + swapped + (richGuns > 0 ? " heavy " + richGuns : ""); }
  }

  static JsonValue FILE; static boolean loaded;
  static void load() { if (loaded) return; loaded = true; try { FILE = new com.badlogic.gdx.utils.JsonReader().parse(cp.draw.Art.text("variants.json")); } catch (RuntimeException e) { FILE = null; } }
  /** a limit looked up in the ship's own "variants", then its class, then the defaults */
  static final class Cfg {
    final JsonValue[] src;
    Cfg(JsonValue own, JsonValue cls, JsonValue def) { src = new JsonValue[] { own, cls, def }; }
    JsonValue get(String k) { for (JsonValue s : src) if (s != null && s.has(k)) return s.get(k); return null; }
    double[] range(String k, double lo, double hi) { JsonValue v = get(k); if (v == null) return new double[] { lo, hi }; if (v.isArray() && v.size >= 2) return new double[] { v.getDouble(0), v.getDouble(1) }; if (v.isNumber()) return new double[] { v.asDouble(), v.asDouble() }; return new double[] { lo, hi }; }
    double num(String k, double d) { JsonValue v = get(k); return v != null && v.isNumber() ? v.asDouble() : d; }
    List<String> names(String k) { ArrayList<String> r = new ArrayList<>(); JsonValue v = get(k); if (v != null && v.isArray()) for (JsonValue q = v.child; q != null; q = q.next) r.add(q.asString()); return r; }
    double[] mix(String k, double... d) { JsonValue v = get(k); if (v == null || !v.isObject()) return d; double[] r = new double[INTENT.length]; for (int i = 0; i < r.length; i++) r[i] = v.getDouble(INTENT[i], 0); return r; }
  }
  static double in(Random r, double[] a) { return a[0] + (a[1] - a[0]) * r.nextDouble(); }
  static int cannonNamed(String n) { for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && Data.CANNONS[i].name.equalsIgnoreCase(n)) return i; return -1; }
  static int pickIntent(Random r, double[] w) { double t = 0; for (double x : w) t += x; double u = r.nextDouble() * t; for (int i = 0; i < w.length; i++) { u -= w[i]; if (u <= 0) return i; } return ROBBER; }

  /** a rolled copy of this enemy design (the original is not touched). Forts and ships without raw json come back as they are. facing = the way the body will face (Body.make) */
  public static Design dress(Design src, Random r, double facing) {
    if (!ON || src == null || src.raw == null || src.fort) return src;
    load(); String json = src.raw.toJson(JsonWriter.OutputType.json); Design d = Design.parse(json); d.raw = src.raw;
    String cls = src.raw.getString("class", ""); JsonValue root = FILE;
    Cfg c = new Cfg(src.raw.get("variants"), root != null && root.has("classes") && root.get("classes").has(cls) ? root.get("classes").get(cls) : null, root != null ? root.get("default") : null);
    Roll roll = new Roll(); roll.cls = cls;
    // the crew: how many bunks are filled, and how good the men are
    int bunks = new Nav(d).bunks(); if (bunks > 0) { roll.crewFill = in(r, c.range("crewFill", 0.6, 1)); d.crew = Math.max(Math.min(bunks, 4), (int) Math.round(bunks * roll.crewFill)); roll.crewFill = d.crew / (double) bunks; }
    double q = r.nextDouble(), sk[] = c.range("skill", 0.05, 0.6), spread = c.num("skillSpread", 0.3); roll.skillLo = sk[0] + (sk[1] - sk[0] - spread) * q; roll.skillHi = Math.min(0.95, roll.skillLo + spread);
    // condition: worn timbers, and a hull and sails that look it
    double[] wr = c.range("wear", 0, 0.3); roll.wear = in(r, wr) * (r.nextDouble() < c.num("shabbyChance", 0.25) ? 1 : 0.35);
    for (Design.Deck k : d.decks) k.wear = Math.min(1, k.wear + roll.wear * (0.6 + 0.8 * r.nextDouble())); for (Design.Beam k : d.beams) k.wear = Math.min(1, k.wear + roll.wear * (0.6 + 0.8 * r.nextDouble())); for (Design.Wall k : d.walls) k.wear = Math.min(1, k.wear + roll.wear * (0.6 + 0.8 * r.nextDouble()));
    // look: a shade over the whole hull, the paint a little different, the cloth dirtier or cleaner
    double ht = c.num("hullTint", 0.1), shade = 1 + (r.nextDouble() * 2 - 1) * ht - roll.wear * 0.25, hr = 1 + (r.nextDouble() * 2 - 1) * ht * 0.5, hb = 1 + (r.nextDouble() * 2 - 1) * ht * 0.5;
    for (Block b : d.blocks) b.tint = tinted(b.tint, shade * hr, shade, shade * hb);
    double pt = c.num("paintTint", 0.18); for (Design.Paint p : d.paint) p.tint = tinted(p.tint, 1 + (r.nextDouble() * 2 - 1) * pt, 1 + (r.nextDouble() * 2 - 1) * pt, 1 + (r.nextDouble() * 2 - 1) * pt);
    double[] sw = c.range("sailWhite", 0, 0.4); for (Mast m : d.masts) { int n = Sails.nSails(m); if (n < 1) continue; m.swh = new double[n]; for (int i = 0; i < n; i++) m.swh[i] = in(r, sw) * (1 - roll.wear * 0.8); }
    // the guns: mostly the type's basic ones, now and then another from its list; the rare rich corsair has a heavy piece or two
    List<String> pool = c.names("gunPool"), rich = c.names("richPool"); double swap = c.num("gunSwap", 0.12);
    if (!pool.isEmpty() && swap > 0) for (Design.Mount m : d.mounts) { if (r.nextDouble() >= swap) continue; int t = cannonNamed(pool.get(r.nextInt(pool.size()))); if (t >= 0 && t != m.type) { m.type = t; roll.swapped++; } }
    roll.rich = !rich.isEmpty() && r.nextDouble() < c.num("richChance", 0.06);
    if (roll.rich && !d.mounts.isEmpty()) { int n = 1 + r.nextInt((int) c.num("richGunsMax", 2)); ArrayList<Design.Mount> ms = new ArrayList<>(d.mounts); Collections.shuffle(ms, r); for (int i = 0; i < n && i < ms.size(); i++) { int t = cannonNamed(rich.get(r.nextInt(rich.size()))); if (t >= 0) { ms.get(i).type = t; roll.richGuns++; } } }
    // what the captain is after, and what the ship is worth
    int guns = d.mounts.size(); boolean big = guns >= c.num("grandGuns", 36);
    roll.intent = big ? pickIntent(r, c.mix("grandIntent", 0.2, 0.1, 0.7)) : pickIntent(r, c.mix("intent", 0.65, 0.35, 0));
    roll.wealth = (big ? 3 : 1) * (roll.rich ? 2 : 1) * (0.7 + 0.6 * r.nextDouble());
    // the masts and the sails: taller or shorter and bigger or smaller within the limits, the ropes tied to them moved along (undone where they would come untied)
    double[] mk = c.range("mastH", 0.94, 1.1), sc = c.range("sail", 0.95, 1.1); roll.mastK = in(r, mk); roll.sailK = in(r, sc); scaleRig(d, roll.mastK, roll.sailK, facing);
    d.roll = roll; return d;
  }
  static double[] tinted(double[] t, double r, double g, double b) { if (t == null || t.length < 3) t = new double[] { 255, 255, 255 }; return new double[] { Math.min(255, t[0] * r), Math.min(255, t[1] * g), Math.min(255, t[2] * b) }; }

  // ---- mast heights and sail sizes, with the rope ends that were tied to them carried along
  /** every point a rope can be tied to on a mast, in design space (the same set Rig looks at) */
  static ArrayList<double[]> points(Mast m, double f) {
    Mast k = m.copy(); k.pulls = null; k.slackS = null; Sails.Shape sh = Sails.mastShape(k, f, 0, null, false); ArrayList<double[]> r = new ArrayList<>();
    double[] tip = Sails.mastTip(k, f); r.add(tip); for (double[][] cc : sh.corners) for (double[] q : cc) r.add(q); for (double[][] vs : sh.verts) for (double[] q : vs) r.add(q); r.addAll(sh.rings);
    for (double[] y : sh.yards) { r.add(new double[] { y[0], y[1] }); r.add(new double[] { y[2], y[3] }); }
    for (Rig.XtPt x : Rig.xtPts(k)) { r.add(new double[] { x.x0, x.y }); r.add(new double[] { x.x1, x.y }); } return r;
  }
  /** the signature of how every rope is tied (what it is tied to, and the sail corners it holds): it must not change */
  public static String ties(Design d, double f) {
    Rig.RopeInfo ri = Rig.ropeInfo(d.blocks, d.masts, d.ropes, f); StringBuilder sb = new StringBuilder();
    for (Rig.IRope o : ri.ropes) { sb.append(o.kind).append(o.tieA ? 'a' : '-').append(o.tieB ? 'b' : '-').append(o.ca.t.charAt(0)).append(o.cb.t.charAt(0)); for (int[] q : o.corners) sb.append('[').append(q[0]).append(',').append(q[1]).append(',').append(q[2]).append(']'); sb.append(';'); }
    for (Mast m : ri.masts) for (Mast.SailRt s : m.sails) sb.append(Arrays.toString(s.att)); return sb.toString();
  }
  static void scaleRig(Design d, double hk, double sk, double f) {
    if (Math.abs(hk - 1) < 1e-3 && Math.abs(sk - 1) < 1e-3) return; if (d.masts.isEmpty()) return;
    String base = ties(d, f);
    for (int mi = 0; mi < d.masts.size(); mi++) {
      Mast m = d.masts.get(mi); if (Sails.isFixed(m) || Sails.isRopeSail(m)) continue;      // the bowsprits and the rope-hung sails stay as they are
      double h0 = m.h, my = m.y; double[] sx0 = m.sx, sv0 = m.sv; ArrayList<double[]> old = points(m, f); ArrayList<double[][]> ropes0 = new ArrayList<>(); for (Design.Rope r : d.ropes) ropes0.add(new double[][] { r.a.clone(), r.b.clone() });
      m.h = Math.round(h0 * hk); int n = Sails.nSails(m); if (n > 0 && Math.abs(sk - 1) > 1e-3) { m.sx = new double[n]; for (int i = 0; i < n; i++) m.sx[i] = (sx0 != null && i < sx0.length && !Double.isNaN(sx0[i]) ? sx0[i] : 1) * sk; }
      ArrayList<double[]> now = points(m, f); if (now.size() == old.size()) for (Design.Rope r : d.ropes) { move(r.a, old, now, m, hk); move(r.b, old, now, m, hk); }
      if (!ties(d, f).equals(base)) { m.h = h0; m.sx = sx0; m.sv = sv0; int k = 0; for (Design.Rope r : d.ropes) { r.a = ropes0.get(k)[0]; r.b = ropes0.get(k)[1]; k++; } }
    }
  }
  /** a rope end tied to one of the old points goes to where that point is now */
  static void move(double[] p, ArrayList<double[]> old, ArrayList<double[]> now, Mast m, double hk) {
    int bi = -1; double bd = Rig.CORNER_TOL; for (int i = 0; i < old.size(); i++) { double dd = Math.hypot(old.get(i)[0] - p[0], old.get(i)[1] - p[1]); if (dd <= bd) { bd = dd; bi = i; } }
    if (bi >= 0) { p[0] += now.get(bi)[0] - old.get(bi)[0]; p[1] += now.get(bi)[1] - old.get(bi)[1]; return; }
    double[] tip = old.get(0), r = Geo.distSeg(p[0], p[1], new double[] { m.x, m.y }, tip);      // a stay or a ratline tied part-way up the pole goes up or down with it
    if (r[0] <= 8) { double qx = r[1], qy = r[2]; p[0] += (m.x + (qx - m.x) * hk) - qx; p[1] += (m.y + (qy - m.y) * hk) - qy; }
  }
}
