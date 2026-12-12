package cp.yard;

import cp.*;
import java.util.*;
import static cp.Data.*;

/** Port of designStats + analyzeDesign (core.js / body.js): cost and mass, then float a copy of the ship in calm water and look at where it settles; then a gust on the rig and full sail. */
public final class Analysis {
  public static final class Result {
    public long floatMs, totalMs;   // how long the calm-water test and the whole analysis took
    public int cost; public double mass, disp, reserve, tilt, freeboard, draft, sailArea, heel;
    public boolean floats, fully, capsized, capsizesUnderSail, empty;
    public ArrayList<Integer> unrigged = new ArrayList<>(); public ArrayList<double[]> slack = new ArrayList<>();
    public double[] rigLoad = new double[0]; public int[] snapped = new int[0], ropeN = new int[0]; public HashMap<Integer, Double> needRg = new HashMap<>();
  }
  public static final class Stats { public int cost; public double dry, disp; }

  public static Stats stats(Design d) {
    double cost = 0, dry = 0, disp = 0, tm = Body.thickMass(d.hullThick());
    for (Block bl : d.blocks) { double a = Math.abs(Geo.polyArea(bl.pts)); Timbers.MatInfo m = Timbers.matOf(bl); cost += (a / 1000) * m.cost * 10 * tm; dry += a * A2M * m.dens * tm; disp += a * A2M * RHO; }
    for (Design.Mount m : d.mounts) { cost += CANNONS[m.type].cost; dry += CANNONS[m.type].mass; }
    { double[] it = Interior.interiorStats(d); cost += it[1]; dry += it[0]; }
    for (Design.Anch a : d.anchors) { Anchors.Type t = Anchors.of(a.type); cost += t.costAt(a.size); dry += t.kgAt(a.size) / 1e5; }                // the anchors are solid iron
    for (Design.Gear g : d.cranes) cost += ((Double) Smiths.SEA[g.type][1]); for (Design.Gear g : d.boats) cost += ((Double) Smiths.SEA[g.type][1]);
    for (Design.Bell b : d.bells) cost += ((Double) Smiths.BELLS[b.type][1]);
    int nb = 0, nd = 0; for (Band k : d.bands) if (Jx.tr(k.dc)) nd++; else nb++;
    cost += 30 * nb + 3 * nd + 4 * d.windows.size() + 3 * d.paint.size() + 6 * (d.raw != null && d.raw.has("rails") ? d.raw.get("rails").size : 0);
    for (Design.Batt r : d.batts) cost += Body.battArea(r) / 200;
    for (Mast k : d.masts) { cost += Sails.mastCost(k); dry += Sails.mastMass(k); }
    if (!d.ropes.isEmpty()) {
      Rig.RopeInfo ri = Rig.ropeInfo(d.blocks, d.masts, d.ropes, 1);
      for (int i = 0; i < d.ropes.size(); i++) { Design.Rope r = d.ropes.get(i); double g = 1; for (int m : ri.ropes.get(i).mm) g = Math.max(g, d.masts.get(m).rg != 0 ? d.masts.get(m).rg : 1); cost += Math.max(1, Jx.hypot(r.b[0] - r.a[0], r.b[1] - r.a[1]) / 100 * 3 * g * g); }
    }
    Stats s = new Stats(); s.cost = (int) Math.floor(cost + 0.5); s.dry = dry; s.disp = disp; return s;
  }

  static final double RAD = Math.PI / 180;
  static double wrap(double deg) { double t = deg % 360; if (t > 180) t -= 360; if (t < -180) t += 360; return t; }
  static final Body.Surf CALM = x -> SEA;

  /** lets the caller watch (progress 0..1 and the name of the phase) and stop (cancelled) a running analysis */
  public interface Ctl { boolean cancelled(); void progress(double f, String phase); }
  public static Result analyze(Design d, boolean rig) { return analyze(d, rig, null); }
  static boolean stop(Ctl c) { return c != null && c.cancelled(); }
  static void prog(Ctl c, double f, String ph) { if (c != null) c.progress(f, ph); }
  /** null when it was cancelled */
  public static Result analyze(Design d, boolean rig, Ctl ctl) {
    long t0 = System.nanoTime(); prog(ctl, 0, "building the ship");
    Stats st = stats(d); Result res = new Result(); res.cost = st.cost; res.mass = st.dry; res.disp = st.disp; res.reserve = st.disp - st.dry;
    if (d.blocks.isEmpty()) { res.empty = true; return res; }
    Body b = Body.make(d, 0);
    double mn = 1e9, mx = -1e9; for (Body.Blk bl : b.blocks) for (double[] p : bl.pts) { mn = Math.min(mn, p[1]); mx = Math.max(mx, p[1]); }
    b.ang = 1.5 * RAD; b.placeBody(0, SEA - 0.5 * (mx + mn) - 10);
    prog(ctl, 0.05, "floating it in calm water");
    for (int i = 0, still = 0; i < 420; i++) {
      if (i % 8 == 0) { if (stop(ctl)) return null; prog(ctl, 0.05 + 0.35 * i / 420.0, "floating it in calm water"); }
      b.stepBodySub(1.0 / 60, CALM, 0, null);
      still = i > 120 && Math.abs(b.vx) + Math.abs(b.vy) < 0.05 && Math.abs(b.w) < 0.0005 ? still + 1 : 0;
      if (still >= 12) break;
    }
    double top = 1e9, bot = -1e9; for (Body.Blk bl : b.blocks) for (double[] p : b.worldPts(bl)) { top = Math.min(top, p[1]); bot = Math.max(bot, p[1]); }
    res.tilt = wrap(b.ang / RAD); res.freeboard = SEA - top; res.draft = bot - SEA; res.fully = top >= SEA - 0.5; res.capsized = Math.abs(res.tilt) > 90;
    res.floats = !res.fully && !res.capsized && Math.abs(b.vy) < 40;
    res.floatMs = (System.nanoTime() - t0) / 1000000; prog(ctl, 0.4, "gust on the rig");
    if (!rig || b.masts.isEmpty()) { prog(ctl, 1, "done"); return res; }
    res.rigLoad = new double[b.masts.size()];
    Sails.Wind[] gusts = { new Sails.Wind(1, 1.15), new Sails.Wind(-1, 1.15) };
    for (Sails.Wind w : gusts) {
      if (stop(ctl)) return null; prog(ctl, 0.4 + 0.2 * (w == gusts[0] ? 0 : 1), "gust on the rig");
      for (int i = 0; i < 100; i++) { Rig.rigStep(b, 1.0 / 60, w, false, (bb, k) -> k.alive = false, null); for (int j = 0; j < b.masts.size(); j++) res.rigLoad[j] = Math.max(res.rigLoad[j], b.masts.get(j).rigLoad); }
      for (Mast k : b.masts) if (k.alive) { k.phi = 0; k.om = 0; }
    }
    for (int i = 0; i < b.masts.size(); i++) { Mast k = b.masts.get(i); if (!k.alive) { res.unrigged.add(i); b.dirty = true; res.rigLoad[i] = 1; } else if (k.sailF < 0.999) res.slack.add(new double[] { i, k.sailF }); }
    res.snapped = new int[b.masts.size()]; res.ropeN = new int[b.masts.size()];
    for (Body.RopeRt r : b.ropes) if (!"rat".equals(r.t)) for (int i = 0; i < b.masts.size(); i++) if (r.mm.contains(i)) { res.ropeN[i]++; if (!r.alive) { res.snapped[i]++; res.rigLoad[i] = 1; } }
    if (!res.unrigged.isEmpty()) {                       // the thinnest rigging that would hold
      double[] steps = { 1, 1.5, 2, 3, 4, 6 }; int gi = 0;
      for (double g : steps) {
        if (stop(ctl)) return null; prog(ctl, 0.6 + 0.2 * (gi++) / steps.length, "finding rigging that holds");
        Design d2 = Design.parse(Js.str(Js.clone(rawOf(d)))); boolean any = false;
        for (int i : res.unrigged) if (g > (d2.masts.get(i).rg != 0 ? d2.masts.get(i).rg : 1)) { d2.masts.get(i).rg = g; any = true; }
        if (!any) continue;
        Body b2 = Body.make(d2, 0); b2.placeBody(0, SEA - 30); b2.ang = 0;
        for (Sails.Wind w : gusts) { for (int i = 0; i < 100; i++) Rig.rigStep(b2, 1.0 / 60, w, false, (bb, k) -> k.alive = false, null); for (Mast k : b2.masts) if (k.alive) { k.phi = 0; k.om = 0; } }
        ArrayList<Integer> still = new ArrayList<>(); for (int i : res.unrigged) if (!b2.masts.get(i).alive) still.add(i);
        for (int i : res.unrigged) if (!res.needRg.containsKey(i) && !still.contains(i)) res.needRg.put(i, g);
        if (still.isEmpty()) break;
      }
    }
    for (Mast k : b.masts) if (k.alive) res.sailArea += Sails.sailArea(k);
    prog(ctl, 0.8, "full sail");
    if (res.floats) for (Mast k : b.masts) if (k.alive) {                // how far full sail heels it
      Sails.Wind wnd = new Sails.Wind(1, 1.1); double m = 0, last = -1; int flat = 0;
      for (int i = 0; i < 720 && m < 90; i++) {
        if (i % 8 == 0) { if (stop(ctl)) return null; prog(ctl, 0.8 + 0.2 * i / 720.0, "full sail"); }
        b.stepBodySub(1.0 / 60, CALM, Sails.OARS, Rig.sailForces(b, 1, wnd, false)); m = Math.max(m, Math.abs(wrap(b.ang / RAD)));
        if (m - last < 0.02) flat++; else flat = 0; last = m; if (i > 180 && flat > 90) break;
      }
      res.heel = m; if (m > 55) res.capsizesUnderSail = true; break;
    }
    res.totalMs = (System.nanoTime() - t0) / 1000000; prog(ctl, 1, "done");
    return res;
  }
  static Map<String, Object> rawOf(Design d) { return Js.O(Js.parse(d.raw.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); }
}
