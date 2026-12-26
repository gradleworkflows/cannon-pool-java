package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Data.*;
import static cp.Cut.*;
import cp.Body.Blk;

/** break.js: hull integrity, holes carved into the hull, splinters. */
public final class Break {
  private Break() {}
  public static final double CRUMBLE_AREA = 1500, THIN_CUT = 4, THIN_HANG = 14; public static final int SPL_MAX = 240;
  /** the penetration depth of a ball follows its speed (kinetic energy) and bore; off = exactly the JavaScript game */
  public static boolean REAL_PEN = false; public static java.util.ArrayList<double[]> LOG; public static double lastDepth, lastChord, lastRE, lastLeft; public static boolean lastThrough;
  public static final Blk DEAD_HOST = new Blk(); static { DEAD_HOST.alive = false; }
  static final HashMap<String, Double> RESIST = new HashMap<>();
  static { RESIST.put("cork", 0.6); RESIST.put("oak", 1.0); RESIST.put("iron", 3.0); RESIST.put("ballast", 2.5); RESIST.put("wreck", 1.0); RESIST.put("cloth", 0.3); RESIST.put("metal", 3.0); }
  static World W() { return World.S; }
  public static int seamKey(Blk x) { return x.grp != Integer.MIN_VALUE ? x.grp : x.src; }

  public static double contactLen(double[][] A, double[][] B) {
    double tot = 0;
    for (int i = 0; i < A.length; i++) {
      double[] p = A[i], q = A[(i + 1) % A.length]; double ux = q[0] - p[0], uy = q[1] - p[1], L = Jx.hypot(ux, uy); if (L < 1e-6) continue; double nx = ux / L, ny = uy / L;
      for (int j = 0; j < B.length; j++) {
        double[] r = B[j], t = B[(j + 1) % B.length]; double vx = t[0] - r[0], vy = t[1] - r[1], M = Jx.hypot(vx, vy); if (M < 1e-6) continue;
        if (Math.abs((nx * vy - ny * vx) / M) > 0.15) continue;
        double d1 = Math.abs((r[0] - p[0]) * ny - (r[1] - p[1]) * nx), d2 = Math.abs((t[0] - p[0]) * ny - (t[1] - p[1]) * nx); if (d1 > 4 || d2 > 4) continue;
        double t1 = (r[0] - p[0]) * nx + (r[1] - p[1]) * ny, t2 = (t[0] - p[0]) * nx + (t[1] - p[1]) * ny, lo = Math.max(0, Math.min(t1, t2)), hi = Math.min(L, Math.max(t1, t2));
        if (hi > lo) tot += hi - lo;
      }
    }
    return tot;
  }
  public static ArrayList<double[]> buildLinks(Body b) {
    ArrayList<double[]> out = new ArrayList<>(); double[][] bb = new double[b.blocks.size()][]; for (int i = 0; i < bb.length; i++) bb[i] = Cut.bbOf(b.blocks.get(i).pts);
    for (int i = 0; i < b.blocks.size(); i++) for (int j = i + 1; j < b.blocks.size(); j++) {
      Blk A = b.blocks.get(i), B = b.blocks.get(j); double[] ba = bb[i], bq = bb[j]; if (Fracture.ON && (ba[0] - bq[2] > 3 || bq[0] - ba[2] > 3 || ba[1] - bq[3] > 3 || bq[1] - ba[3] > 3)) continue; double g = satGap(A.pts, B.pts); if (g > 3) continue;
      if (g < -3 && A.src != B.src) { out.add(new double[] { i, j, 1e9 }); continue; }
      if (A.shard != Integer.MIN_VALUE && B.shard != Integer.MIN_VALUE && Math.min(A.area, B.area) < 40) { out.add(new double[] { i, j, 1e9 }); continue; }        // a speck of a shard is carried by whatever it touches
      if (A.shard != Integer.MIN_VALUE && A.shard == B.shard) { out.add(new double[] { i, j, 1e9 }); continue; }                 // two convex pieces of one shard: it is one piece of timber
      out.add(new double[] { i, j, Math.max(0.5, contactLen(A.pts, B.pts)) });
    }
    b.links = out; return out;
  }
  public static final class Comp { public ArrayList<Blk> blocks = new ArrayList<>(); public ArrayList<Integer> ids = new ArrayList<>(); public double area; }
  static int find(int[] par, int i) { return par[i] == i ? i : (par[i] = find(par, par[i])); }
  public static ArrayList<Comp> hullComps(Body b, double minLen) {
    int n = b.blocks.size(); int[] par = new int[n]; for (int i = 0; i < n; i++) par[i] = i;
    for (double[] l : b.links) { int i = (int) l[0], j = (int) l[1]; if (l[2] >= minLen && b.blocks.get(i).alive && b.blocks.get(j).alive) par[find(par, i)] = find(par, j); }
    LinkedHashMap<Integer, Comp> m = new LinkedHashMap<>();
    for (int i = 0; i < n; i++) { Blk bl = b.blocks.get(i); if (!bl.alive) continue; int r = find(par, i); Comp c = m.get(r); if (c == null) { c = new Comp(); m.put(r, c); } c.blocks.add(bl); c.ids.add(i); c.area += bl.area; }
    return new ArrayList<>(m.values());
  }
  public static boolean edgeAlong(double[] a0, double[] a1, double[][] Q) {
    double dx = a1[0] - a0[0], dy = a1[1] - a0[1], L = Jx.hypot(dx, dy); if (L < 1e-6) return false; double nx = dx / L, ny = dy / L;
    for (int j = 0; j < Q.length; j++) {
      double[] r = Q[j], t = Q[(j + 1) % Q.length]; double vx = t[0] - r[0], vy = t[1] - r[1], M = Jx.hypot(vx, vy); if (M < 1e-6) continue;
      if (Math.abs((nx * vy - ny * vx) / M) > 0.15) continue;
      if (Math.abs((r[0] - a0[0]) * ny - (r[1] - a0[1]) * nx) > 4 || Math.abs((t[0] - a0[0]) * ny - (t[1] - a0[1]) * nx) > 4) continue;
      double t1 = (r[0] - a0[0]) * nx + (r[1] - a0[1]) * ny, t2 = (t[0] - a0[0]) * nx + (t[1] - a0[1]) * ny;
      if (Math.min(L, Math.max(t1, t2)) - Math.max(0, Math.min(t1, t2)) > 2) return true;
    }
    return false;
  }
  public static void markSeams(Body b, List<Blk> list) {
    ArrayList<Blk> all = new ArrayList<>(); for (Blk x : b.blocks) if (x.alive) all.add(x);
    for (Blk A : list) {
      if (!A.alive) continue;
      for (Blk B : all) {
        if (B == A || seamKey(B) != seamKey(A)) continue;
        for (int pass = 0; pass < 2; pass++) { Blk X = pass == 0 ? A : B, Y = pass == 0 ? B : A;
          for (int i = 0; i < X.pts.length; i++) {
            if ((X.fresh != null && i < X.fresh.length && X.fresh[i]) || (X.inner != null && i < X.inner.length && X.inner[i])) continue;
            if (edgeAlong(X.pts[i], X.pts[(i + 1) % X.pts.length], Y.pts)) { if (X.inner == null || X.inner.length != X.pts.length) X.inner = new boolean[X.pts.length]; X.inner[i] = true; }
          } }
      }
    }
  }
  public static void markFresh(Body b, List<Blk> dead) {
    for (Blk A : b.blocks) {
      if (!A.alive || dead.contains(A)) continue;
      for (int i = 0; i < A.pts.length; i++) {
        boolean isInner = A.inner != null && i < A.inner.length && A.inner[i];
        if (isInner && A.shard == Integer.MIN_VALUE) continue;
        double[] p = A.pts[i], q = A.pts[(i + 1) % A.pts.length]; boolean hit = false;
        for (Blk D : dead) if ((!isInner || D.shard != A.shard) && edgeAlong(p, q, D.pts)) { hit = true; break; }     // a crack between two shards becomes a torn edge when the other shard is gone
        if (hit) { if (isInner) { A.inner = A.inner.clone(); A.inner[i] = false; } if (A.fresh == null || A.fresh.length != A.pts.length) A.fresh = new boolean[A.pts.length]; A.fresh[i] = true; }
      }
    }
  }
  public static ArrayList<double[][]> tornSegs(Body b, List<Blk> dead) {
    ArrayList<double[][]> alive = new ArrayList<>(); for (Blk x : b.blocks) if (x.alive && !dead.contains(x)) alive.add(b.worldPts(x));
    ArrayList<double[][]> out = new ArrayList<>();
    for (Blk D : dead) { double[][] Wp = b.worldPts(D); for (int i = 0; i < Wp.length; i++) { double[] p = Wp[i], q = Wp[(i + 1) % Wp.length]; boolean t = D.fresh != null && i < D.fresh.length && D.fresh[i]; if (!t) for (double[][] Q : alive) if (edgeAlong(p, q, Q)) { t = true; break; } if (t) out.add(new double[][] { p, q }); } }
    return out;
  }
  public static Blk hostOver(List<Blk> blocks, double x, double y) { for (Blk bl : blocks) if (bl.alive && pointInPoly(bl.pts, x, y, 3)) return bl; return DEAD_HOST; }

  public static void paintCut(Body b, List<double[][]> Cs, List<Blk> removed) {
    if (b.paint.isEmpty() || b.paint.size() >= 500) return;
    HashSet<Blk> rm = new HashSet<>(removed == null ? new ArrayList<>() : removed); ArrayList<Body.PaintRt> np = b.paint;
    for (double[][] C : Cs) {
      ArrayList<Body.PaintRt> nx = new ArrayList<>();
      for (Body.PaintRt pn : np) {
        if (pn.host != null && rm.contains(pn.host)) { nx.add(pn); continue; }
        ArrayList<Piece> parts = new ArrayList<>(); for (Geo.Part c : convexPartsNC(pn.pts)) parts.add(new Piece(c.pts, c.inner, null));
        boolean any = false; for (Piece q : parts) if (satGap(q.pts, C) < -0.5) { any = true; break; }
        if (!any) { nx.add(pn); continue; }
        for (Piece q : carvePolys(parts, C, 6)) { double[] gg = polyCentroid(q.pts); nx.add(paintPiece(pn, q, hostOver(b.blocks, gg[0], gg[1]))); }
      }
      np = nx;
    }
    b.paint = np;
  }
  static Body.PaintRt paintPiece(Body.PaintRt pn, Piece q, Blk host) { Body.PaintRt r = new Body.PaintRt(); r.pts = q.pts; r.inner = q.inner; r.fresh = q.fresh; r.mat = pn.mat; r.tex = pn.tex; r.tint = pn.tint; r.z = pn.z; r.d = pn.d; r.host = host; return r; }

  public static void detachBlocks(Body b, List<Blk> list, double kick) {
    if (list.isEmpty()) return;
    ArrayList<Combat.DebPiece> pieces = new ArrayList<>(); ArrayList<double[][]> torn = tornSegs(b, list); markFresh(b, list);
    double tot = 0; for (Blk bl : list) { bl.alive = false; tot += bl.area; Combat.DebPiece p = new Combat.DebPiece(); p.pts = b.worldPts(bl); p.mat = bl.mat; p.wood = bl.wood; p.tex = Body.blockTex(bl); p.tint = bl.tint; pieces.add(p); }
    b.dirty = true; b.rigDirty = true; Inside.silDrop(b, list); ArrayList<double[][]> cl = new ArrayList<>(); for (Blk bl : list) cl.add(bl.pts); paintCut(b, cl, list);
    double[] c = polyCentroid(pieces.get(0).pts);
    if (tot < CRUMBLE_AREA) {
      for (Mast k : b.masts) if (k.alive && list.contains(k.host)) Combat.mastBreak(b, k);
      for (Body.Gun cn : b.cannons) if (cn.alive && list.contains(cn.host)) Combat.cannonBreak(b, cn);
      woodChips(pieces, c[0], c[1], 0, -1, 140, 0, 0.1, 0.5);
      return;
    }
    W().fx(c[0], c[1], 1.0, 0.4, "255;180;80");
    for (Mast k : b.masts) if (k.alive && list.contains(k.host)) Combat.mastBreak(b, k);
    for (Body.Gun cn : b.cannons) if (cn.alive && list.contains(cn.host)) Combat.cannonBreak(b, cn);
    for (int i = 0; i < pieces.size(); i++) { pieces.get(i).torn = torn; pieces.get(i).grp = seamKey(list.get(i)); }
    Combat.spawnDebris(b, pieces, c, 14, kick);
    if (b.player) W().say("The hull is breaking apart!");
    double f = Combat.hullFrac(b); boolean anyAlive = false; for (Blk k : b.blocks) if (k.alive) { anyAlive = true; break; }
    if (!b.sunk && !b.debris && (f < (b.team == 0 ? 0.2 : 0.35) || !anyAlive)) Combat.sinkBody(b);
  }
  /** the joint widths (px of shared edge) tried when looking for pieces that hang by a thread, and the width a piece of the given area needs */
  /** the joint width (px) a piece of this area needs when its weight sits `lever` px from the joint: the strip is a beam, its strength grows with the square of its width, the load with weight times lever */
  public static double neckAllowed(double area, double lever) { return 8 + 0.30 * Math.sqrt(Math.max(0, area) * (1 + Math.max(0, lever) / 150)); }
  /** the kick of a heavy gun tears at the plank that holds it: when that plank is badly damaged the gun can go through it (the heavier the gun and the weaker the wood, the likelier). true when it gave way */
  public static boolean recoilStress(Body b, Body.Gun c) {
    Blk h = c.host; if (h == null || !h.alive || b.debris) return false;
    double frac = clamp(h.hp / Math.max(1e-6, h.maxHp), 0, 1); if (frac >= RECOIL_FRAC) return false;
    double p = clamp(CANNONS[c.type].mass / 0.3, 0, 1.5) * (RECOIL_FRAC - frac) / RECOIL_FRAC * RECOIL_P;
    if (Rng.random() >= p) return false; Combat.destroyBlock(b, h, null); return true;
  }
  public static final double RECOIL_FRAC = 0.5, RECOIL_P = 0.5;
  public static void integrity(Body b) {
    if (b.debris || b.sunk) return;
    if (b.links == null) buildLinks(b);
    ArrayList<Comp> hard = hullComps(b, THIN_CUT); if (hard.isEmpty()) return;
    Comp main = hard.get(0); for (Comp c : hard) if (c.area > main.area) main = c;
    for (Comp c : hard) if (c != main) detachBlocks(b, c.blocks, 0.7);
    if (b.fixed) { b.hang = new ArrayList<>(); return; }       // a fort stands on the ground: no plank of it hangs by a joint to a root, only pieces cut loose from the ground fall
    // a piece hangs by a joint, and a joint carries by its width: how much weight, and how far out that weight sits (a long thin line that ends on a big blob breaks, the blob's weight times its distance bends it). The hull is taken as a tree of planks (the widest joints first), rooted in the main hull; every branch is a piece hanging on the joints that cross its boundary. A branch whose joints are narrower than neckAllowed(its area, its lever) breaks off, the biggest such branch first.
    ArrayList<Body.Hang> old = b.hang, list = new ArrayList<>(); HashSet<Blk> taken = new HashSet<>();
    ArrayList<Comp> oldC = new ArrayList<>(); for (Comp c : hullComps(b, THIN_HANG)) { boolean any = false; for (Blk x : c.blocks) if (x.alive) any = true; if (any) oldC.add(c); }
    if (oldC.isEmpty()) { b.hang = list; return; }
    Comp smain = oldC.get(0); for (Comp c : oldC) if (c.area > smain.area) smain = c;
    int nb = b.blocks.size(); double[][] cen = new double[nb][]; for (int i = 0; i < nb; i++) if (b.blocks.get(i).alive) cen[i] = polyCentroid(b.blocks.get(i).pts);
    int root = -1; for (int id : smain.ids) if (root < 0 || b.blocks.get(id).area > b.blocks.get(root).area) root = id;
    ArrayList<double[]> ls = new ArrayList<>(); for (double[] l : b.links) { int i = (int) l[0], j = (int) l[1]; if (l[2] > 0 && b.blocks.get(i).alive && b.blocks.get(j).alive) ls.add(l); }
    ls.sort((p, q) -> Double.compare(q[2], p[2]));
    int[] par = new int[nb]; for (int i = 0; i < nb; i++) par[i] = i; ArrayList<int[]> adj0 = new ArrayList<>(); ArrayList<ArrayList<Integer>> tadj = new ArrayList<>(); for (int i = 0; i < nb; i++) tadj.add(new ArrayList<>());
    for (double[] l : ls) { int i = (int) l[0], j = (int) l[1]; int ri = find(par, i), rj = find(par, j); if (ri == rj) continue; par[ri] = rj; tadj.get(i).add(j); tadj.get(j).add(i); }
    int[] tp = new int[nb]; Arrays.fill(tp, -2); int[] ord = new int[nb]; int no = 0; ArrayDeque<Integer> dq = new ArrayDeque<>(); tp[root] = -1; dq.add(root);
    while (!dq.isEmpty()) { int u = dq.poll(); ord[no++] = u; for (int v : tadj.get(u)) if (tp[v] == -2) { tp[v] = u; dq.add(v); } }
    // the guns count: a gun's weight is added to the plank that carries it, as the area of that plank's wood that weighs the same
    double[] gunEq = new double[nb], gunX = new double[nb], gunY = new double[nb];
    for (Body.Gun c : b.cannons) { if (!c.alive || c.host == null) continue; int hi = b.blocks.indexOf(c.host); if (hi < 0 || !c.host.alive) continue; double dens = Timbers.matOf(c.host.mat, c.host.wood).dens * Body.thickMass(b.thick); double eq = CANNONS[c.type].mass / Math.max(1e-6, A2M * dens); gunEq[hi] += eq; gunX[hi] += eq * c.mx; gunY[hi] += eq * c.my; }
    double[] sa = new double[nb], sx = new double[nb], sy = new double[nb]; for (int k = no - 1; k >= 0; k--) { int u = ord[k]; double ar = b.blocks.get(u).area; sa[u] += ar + gunEq[u]; sx[u] += ar * cen[u][0] + gunX[u]; sy[u] += ar * cen[u][1] + gunY[u]; if (tp[u] >= 0) { sa[tp[u]] += sa[u]; sx[tp[u]] += sx[u]; sy[tp[u]] += sy[u]; } }
    boolean[] bad = new boolean[nb];
    // the width of the joints that cut a branch loose (and where they sit) for every plank at once: each joint adds its width to both its planks and takes it twice off the plank where the two paths to the root meet, so the sum over a branch is the width that crosses its edge (it was a walk over all joints for every plank: a hitch when a big ship broke)
    int[] dep = new int[nb]; for (int k = 1; k < no; k++) dep[ord[k]] = dep[tp[ord[k]]] + 1;
    double[] vw = new double[nb], vx = new double[nb], vy = new double[nb];
    for (double[] l : ls) { int i = (int) l[0], j = (int) l[1]; boolean ri = tp[i] != -2, rj = tp[j] != -2; if (!ri && !rj) continue; double w = l[2], mx = w * (cen[i][0] + cen[j][0]) / 2, my = w * (cen[i][1] + cen[j][1]) / 2;
      if (ri) { vw[i] += w; vx[i] += mx; vy[i] += my; } if (rj) { vw[j] += w; vx[j] += mx; vy[j] += my; }
      if (ri && rj) { int x = i, y = j; while (x != y) { if (dep[x] >= dep[y]) x = tp[x]; else y = tp[y]; } vw[x] -= 2 * w; vx[x] -= 2 * mx; vy[x] -= 2 * my; } }
    for (int k = no - 1; k >= 1; k--) { int u = ord[k], pa = tp[u]; vw[pa] += vw[u]; vx[pa] += vx[u]; vy[pa] += vy[u]; }
    for (int k = 1; k < no; k++) {
      int u = ord[k]; double cw = vw[u], jx = vx[u], jy = vy[u];
      if (cw <= 1e-9) { bad[u] = true; continue; }
      double lever = Math.hypot(sx[u] / sa[u] - jx / cw, sy[u] / sa[u] - jy / cw); if (cw < neckAllowed(sa[u], lever)) bad[u] = true;
    }
    ArrayList<Comp> order = new ArrayList<>();
    for (int k = 1; k < no; k++) { int u = ord[k]; if (!bad[u]) continue; boolean up = false; for (int x = tp[u]; x >= 0; x = tp[x]) if (bad[x]) { up = true; break; } if (up) continue;       // the outermost weak branch only: what hangs from it falls with it
      Comp c = new Comp(); ArrayDeque<Integer> st = new ArrayDeque<>(); st.add(u); while (!st.isEmpty()) { int x = st.poll(); c.ids.add(x); c.blocks.add(b.blocks.get(x)); c.area += b.blocks.get(x).area; for (int v : tadj.get(x)) if (tp[v] == x) st.add(v); } order.add(c); }
    order.sort((p, q) -> Double.compare(q.area, p.area));
    for (Comp c : oldC) if (c != smain) { boolean inside = false; for (Comp g : order) if (g.ids.containsAll(c.ids)) inside = true; if (!inside) order.add(c); }
    for (Comp c : order) {
      if (taken.contains(c.blocks.get(0))) continue;
      double neck = 0; HashSet<Integer> ids = new HashSet<>(c.ids); for (double[] l : b.links) { int i = (int) l[0], j = (int) l[1]; if ((ids.contains(i) != ids.contains(j)) && b.blocks.get(i).alive && b.blocks.get(j).alive) neck += l[2]; }
      for (Blk x : c.blocks) taken.add(x);
      Body.Hang prev = null; if (old != null) for (Body.Hang h : old) if (h.blocks.get(0) == c.blocks.get(0)) { prev = h; break; }
      Body.Hang h = new Body.Hang(); h.blocks = c.blocks; h.neck = neck; h.t = prev != null ? prev.t : clamp(0.5 + neck * 0.18 - c.area / 20000, 0.25, 5); list.add(h);
    }
    b.hang = list;
  }
  public static void hangStep(Body b, double dt) {
    if (b.hang == null || b.hang.isEmpty()) return;
    for (Body.Hang h : new ArrayList<>(b.hang)) { h.t -= dt; if (h.t <= 0) { ArrayList<Blk> al = new ArrayList<>(); for (Blk x : h.blocks) if (x.alive) al.add(x); detachBlocks(b, al, 0.5); b.hang.remove(h); b.linkCheck = true; } }
  }
  public static void updateSplinters(double dt) {
    World S = W(); if (S.spl.isEmpty()) return;
    for (World.Splinter q : S.spl) {
      if (q.delay > 0) { q.delay -= dt; continue; }
      q.t += dt; if (q.drag > 0) { double f = Math.exp(-q.drag * dt); q.vx *= f; q.vy *= f; q.vy += PXG * 0.12 * dt; q.vx += Math.sin(q.t * 7 + q.w) * 40 * dt; } else q.vy += PXG * 0.5 * dt; q.x += q.vx * dt; q.y += q.vy * dt; q.rot += q.w * dt;
      if (!q.hit && q.t > 0.03) splinterHurt(S, q);
      if (q.y > S.surfaceY(q.x)) { q.t = 1e9; if (S.spl.size() < SPL_MAX - 20 && Rng.random() < 0.5) S.splash(q.x, 1, 1); }
    }
    S.spl.removeIf(q -> !(q.t < q.life));
  }

  /** how harmful this timber's splinters are, 1 = English oak: heavier and harder (Janka) wood hits harder; needle-like (spear) splinters pierce, stringy and crumbling woods hurt less */
  public static double woodHarm(Timbers.Timber t, boolean spear, boolean strings, boolean shatter, boolean compress) {
    if (t == null) return 1; Timbers.Timber o = Timbers.structOf(Timbers.OAK);
    double dens = o.dens > 0 ? t.kg / o.kg : 1, hard = o.janka > 0 ? t.janka / o.janka : 1;
    double k = Math.pow(Math.max(0.2, dens), 0.6) * Math.pow(Math.max(0.2, hard), 0.5);
    if (spear) k *= 1.6; if (strings) k *= 0.55; if (shatter) k *= 0.8; if (compress) k *= 0.6;
    return clamp(k, 0.2, 3);
  }
  /** splinters in flight cut the crew they strike: size (area) x speed squared; slow or tiny chips do nothing */
  static void splinterHurt(World S, World.Splinter q) {
    double sp = Math.hypot(q.vx, q.vy); if (sp < 130) return;
    double area = Math.abs(Geo.polyArea(q.poly)), r = Math.sqrt(Math.max(area, 1));
    double dmg = Math.min(70, 0.9 * Math.min(area, 400) / 20.0 * (sp / 300) * (sp / 300) + (area > 90 && sp > 400 ? 4 : 0)) * q.dmgK;      // three times what it was: the shards of a hull hit were scratching crew for 1 to 2 hp, but in a real fight splinters were the main killer
    if (dmg < 0.8) return;
    for (Body b : S.bodies) {
      Squad sq = b.squad; if (sq == null) continue;
      double[] l = b.localOf(q.x, q.y);
      ArrayList<Crew> all = new ArrayList<>(sq.crew); all.addAll(sq.guests); if (sq.captain != null) all.add(sq.captain);
      for (Crew c : all) {
        if (c.dead() || c.mode == Crew.M_WATER) continue; double[] hb = c.hitBox();
        if (Math.abs(l[0] - c.x) < hb[0] + r * 0.5 && Math.abs(l[1] - (c.y - hb[2])) < hb[1] + r * 0.5) { c.splinterHit(dmg); q.hit = true; q.vx *= 0.3; q.vy *= 0.3; return; }
      }
    }
  }
  /** cut convex shapes (world coordinates) out of the hull; returns the wood pieces that came out (world coordinates) */
  public static ArrayList<Combat.DebPiece> carveHull(Body b, List<double[][]> shapes, int want) {
    ArrayList<Combat.DebPiece> removed = new ArrayList<>();
    if (b.blocks.size() > 320) return removed;
    ArrayList<double[][]> Cs = new ArrayList<>(); for (double[][] sh : shapes) { double[][] C = new double[sh.length][]; for (int i = 0; i < sh.length; i++) C[i] = b.localOf(sh[i][0], sh[i][1]); Cs.add(C); }
    HashSet<Blk> gone = new HashSet<>(); ArrayList<Blk> fresh = new ArrayList<>();
    for (int ci = 0; ci < Cs.size(); ci++) {
      double[][] C = Cs.get(ci);
      if (b.blocks.size() > 360) continue;
      for (Blk bl : new ArrayList<>(b.blocks)) {
        if (!bl.alive || satGap(bl.pts, C) >= -0.5) continue;
        double[][] R = convexClip(bl.pts, C); boolean okR = R.length >= 3 && Math.abs(polyArea(R)) > 5;
        if (okR && b.voids != null) { b.voids.add(R); b.voidVer++; if (b.voids.size() > Inside.VOID_MAX) b.voids.remove(0); }
        if (want > 0 && ci < want && okR) { Combat.DebPiece p = new Combat.DebPiece(); p.pts = new double[R.length][]; for (int i = 0; i < R.length; i++) p.pts[i] = b.worldOf(R[i][0], R[i][1]); p.mat = bl.mat; p.wood = bl.wood; p.tex = bl.tex; p.tint = bl.tint; removed.add(p); }
        ArrayList<Piece> in = new ArrayList<>(); in.add(new Piece(bl.pts, bl.inner, null));
        List<Piece> pcs = carvePolys(in, C, 8);
        bl.alive = false; gone.add(bl); b.dirty = true; double kept = 0;
        for (Piece q : pcs) {
          double area = Math.abs(polyArea(q.pts)); double[] g = polyCentroid(q.pts); double mh = bl.maxHp * area / Math.max(1, bl.area);
          Blk nb = new Blk(); nb.pts = q.pts; nb.mat = bl.mat; nb.wood = bl.wood; nb.tex = bl.tex; nb.tint = bl.tint; nb.inner = q.inner; nb.fresh = q.fresh; nb.src = bl.src; nb.d = bl.d; nb.shard = bl.shard; nb.grp = bl.grp; nb.area = area; nb.gx = g[0]; nb.gy = g[1]; nb.io = polyInertiaO(q.pts);
          nb.hp = mh * clamp(bl.hp / bl.maxHp, 0, 1); nb.maxHp = mh; nb.alive = true; b.blocks.add(nb); fresh.add(nb); kept += mh;
        }
        b.maxHp -= Math.max(0, bl.maxHp - kept);
      }
    }
    if (gone.isEmpty()) return removed;
    java.util.function.BiPredicate<Double, Double> inC = (x, y) -> { for (double[][] C : Cs) if (pointInPolyAny(C, x, y)) return true; return false; };
    java.util.function.BiFunction<Double, Double, Blk> reh = (x, y) -> { Blk h = Body.hostBlock(b.blocks, x, y); return h != null ? h : DEAD_HOST; };
    for (Body.Gun cn : b.cannons) if (cn.alive && gone.contains(cn.host)) { if (inC.test(cn.mx, cn.my)) Combat.cannonBreak(b, cn); else cn.host = reh.apply(cn.mx, cn.my); }
    for (Mast k : b.masts) if (k.alive && gone.contains(k.host)) { if (inC.test(k.x, k.y)) Combat.mastBreak(b, k); else k.host = reh.apply(k.x, k.y); }
    for (Body.WinRt w : b.windows) if (gone.contains(w.host)) w.host = inC.test(w.x, w.y) ? DEAD_HOST : reh.apply(w.x, w.y);
    for (Body.RailRt r : b.rails) for (Body.PillarRt pl : r.pillars) if (gone.contains(pl.host)) pl.host = inC.test(pl.x, pl.y) ? DEAD_HOST : reh.apply(pl.x, pl.y);
    if (b.paint.size() < 500) {
      ArrayList<Body.PaintRt> np = b.paint;
      for (double[][] C : Cs) {
        ArrayList<Body.PaintRt> nx = new ArrayList<>();
        for (Body.PaintRt pn : np) {
          double[] g = polyCentroid(pn.pts); ArrayList<Piece> parts = new ArrayList<>(); for (Geo.Part c : convexPartsNC(pn.pts)) parts.add(new Piece(c.pts, c.inner, null));
          boolean any = false; for (Piece q : parts) if (satGap(q.pts, C) < -0.5) { any = true; break; }
          if (!any) { if (gone.contains(pn.host)) pn.host = reh.apply(g[0], g[1]); nx.add(pn); continue; }
          for (Piece q : carvePolys(parts, C, 6)) { double[] gg = polyCentroid(q.pts); nx.add(paintPiece(pn, q, reh.apply(gg[0], gg[1]))); }
        }
        np = nx;
      }
      b.paint = np;
    }
    if (b.idz != null) Inside.cutInterior(b, Cs);
    if (b.leaks != null) Inside.leakFromCut(b, Cs.get(0));
    if (!fresh.isEmpty()) markSeams(b, fresh);
    b.links = null; b.linkCheck = true; b.rigDirty = true; b.bpCache = new HashMap<>();
    double f = Combat.hullFrac(b); boolean anyAlive = false; for (Blk k : b.blocks) if (k.alive) { anyAlive = true; break; }
    if (!b.sunk && !b.debris && (f < (b.team == 0 ? 0.2 : 0.35) || !anyAlive)) Combat.sinkBody(b);
    return removed;
  }

  public static void woodChips(List<Combat.DebPiece> removed, double hx, double hy, double dx, double dy, double vl, double depth, double heavy, double fast) {
    World S = W(); double grain = Math.atan2(dy, dx), nx = -dy, ny = dx;
    for (Combat.DebPiece R : removed) {
      Timbers.Timber tw = "oak".equals(R.mat) ? Timbers.timberOf(R.wood) : null; HashMap<String, Double> fxw = tw != null ? tw.fx : Timbers.NO_FX; double sm = tw != null ? tw.sm : 0.8;
      double[] col = tw != null ? tw.col : (Data.MATS.get(R.mat) != null ? Data.MATS.get(R.mat) : Data.MATS.get("oak")).col;
      boolean compress = Timbers.fx(fxw, "compress") != 0, shatter = Timbers.fx(fxw, "shatter") != 0, strings = Timbers.fx(fxw, "strings") != 0, spear = Timbers.fx(fxw, "spear") != 0;
      double area = Math.abs(polyArea(R.pts)), cf = (0.25 + sm) / 1.05 * (compress ? 0.5 : 1) * (shatter ? 2.2 : 1) * (strings ? 1.6 : 1);
      double target = (10 + 80 * heavy) * (shatter ? 0.45 : strings ? 0.5 : 1);
      int nfr = (int) clamp(Math.round(area / target * clamp(fast, 0.3, 1.3) * cf), sm < 0.05 ? 0 : shatter ? 3 : strings ? 2 : 1, 18);
      List<double[][]> frags = fragmentPoly(R.pts, nfr, grain, spear ? 0.12 : strings ? 0.08 : shatter ? 0.9 : 0.5);
      for (double[][] f : frags) {
        if (S.spl.size() >= SPL_MAX) return;
        if (cf < 1 && Rng.random() > cf + 0.12) continue;
        double[] c = polyCentroid(f); double along = (c[0] - hx) * dx + (c[1] - hy) * dy, off = (c[0] - hx) * nx + (c[1] - hy) * ny, sg = off >= 0 ? 1 : -1;
        boolean out = depth > 0 && along > depth * 0.55;
        double sp = vl * (0.1 + 0.28 * Rng.random()) * (1 - 0.7 * heavy) * (shatter ? 1.5 : strings ? 0.5 : 1); if (Rng.random() < 0.1 + 0.2 * heavy) sp = Math.max(sp, vl * 0.3);
        sp = Math.min(sp, 650);
        double vx, vy;
        if (out) { vx = dx * 0.85 + nx * sg * 0.5 * Rng.random(); vy = dy * 0.85 + ny * sg * 0.5 * Rng.random(); }
        else { vx = -dx * 0.45 + nx * sg * (0.5 + Rng.random() * 0.7); vy = -dy * 0.45 + ny * sg * (0.5 + Rng.random() * 0.7); }
        double vm = Jx.hypot(vx, vy); if (vm == 0) vm = 1;
        World.Splinter q = new World.Splinter(); q.poly = new double[f.length][]; for (int i = 0; i < f.length; i++) q.poly[i] = new double[] { f[i][0] - c[0], f[i][1] - c[1] };
        q.x = c[0]; q.y = c[1]; q.vx = vx / vm * sp; q.vy = vy / vm * sp - 30; q.rot = 0; q.w = (Rng.random() - 0.5) * (10 - 7 * heavy); q.t = 0; q.life = 1.1 + Rng.random() * 1.2;
        q.dmgK = woodHarm(tw, spear, strings, shatter, compress);
        q.col = col; q.edge = new double[3]; for (int k = 0; k < 3; k++) q.edge[k] = Math.round(Math.min(255, col[k] * 1.45));
        q.delay = Math.max(0, along) / Math.max(200, vl); S.spl.add(q);
      }
    }
  }
  public static ArrayList<double[][]> lumpsAround(double cx, double cy, double rx, double ry, double ang, int n) {
    ArrayList<double[][]> out = new ArrayList<>(); double c = Math.cos(ang), s = Math.sin(ang);
    for (int i = 0; i < n; i++) {
      double t = Rng.random() * 6.2832, k = 0.7 + Rng.random() * 0.55;
      double r1 = Rng.random(), r2 = Rng.random(); double lr = Math.max(2.2, Math.min(rx, ry) * (0.14 + 0.3 * r1 * r2 * 1.6));
      double x = Math.cos(t) * rx * k, y = Math.sin(t) * ry * k;
      double a3 = lr * (1 + 0.5 * Rng.random()); double a5 = Rng.random() * 6.2832; int a6 = 5 + (int) (Rng.random() * 3);
      out.add(jaggedBlob(cx + x * c - y * s, cy + x * s + y * c, a3, lr, a5, a6, 0.32));
    }
    return out;
  }
  public static ArrayList<double[][]> raggedShapes(double cx, double cy, double rx, double ry, double ang, int nl) {
    ArrayList<double[][]> r = new ArrayList<>(); r.add(jaggedBlob(cx, cy, rx, ry, ang, 14, 0.16)); r.addAll(lumpsAround(cx, cy, rx, ry, ang, nl)); return r;
  }

  /** the ball tears a flared, ragged dent into the hull and, if it has force left, a tunnel to the other side */
  public static void punch(Body b, Blk bl, double px, double py, double ballR, double vbx, double vby, double dmg) {
    if (bl == null || !bl.alive) return;
    double bore = ballR != 0 ? ballR : 8, vl = Jx.hypot(vbx, vby); if (vl == 0) vl = 1; double dx = vbx / vl, dy = vby / vl, ang = Math.atan2(dy, dx);
    double heavy = clamp(dmg / 120 + (bore - 8) / 12, 0, 1), fast = clamp(vl / 1000, 0.15, 1.5);
    double tough = clamp(bl.maxHp / Math.max(1, bl.area / 1000 * (bl.mat.equals("oak") ? MATS.get("oak").hp : MATS.get(bl.mat).hp)), 0.5, 60); HashMap<String, Double> fxb = Timbers.woodFx(bl.mat, bl.wood);
    double nxr = -dy, nyr = dx, chord = 0;
    for (int sgi = 0; sgi < 2; sgi++) { int sg = sgi == 0 ? 1 : -1; for (double t = sg > 0 ? 0 : 3; t <= 420; t += 3) { double[] L = b.localOf(px + nxr * t * sg, py + nyr * t * sg); boolean in = false; for (Blk x : b.blocks) if (x.alive && pointInPolyAny(x.pts, L[0], L[1])) { in = true; break; } if (!in) break; chord += 3; } }
    chord = Math.max(chord, 16) * b.thick;
    double xd = dmg / 60, big = 0.12 * clamp(xd, 0, 2.5) + 0.4 * Math.sqrt(Math.max(0, xd - 2.5));
    double rE0 = bore * (0.72 + Math.min(big, 2.2)) * (1 + 0.15 * heavy) / Math.sqrt(tough) * (Timbers.fx(fxb, "compress") != 0 ? 0.85 : 1);
    double rE = rE0 * (0.7 + 3.0 * clamp(2 * rE0 / chord - 0.1, 0, 0.9));
    if (2 * rE > 0.7 * chord) rE = Math.max(rE, chord * 0.62);
    double crush = Timbers.fx(fxb, "crush"); double budget = dmg / 12 * 10 / tough / (crush != 0 ? crush : 1); double[] S0 = null; boolean inside = false, through = false; double depth = 0; double budget0;
    if (REAL_PEN) { double sat = clamp(vl / 650, 0.25, 2.6); budget *= 2.6 / sat * clamp((vl / 2000) * (vl / 2000), 0.02, 5) * clamp(10 / bore, 0.6, 1.6); }       // dmg stops growing with speed at 2.6x: the depth follows the impact energy (speed squared) instead, and a slimmer ball bores deeper
    budget0 = budget;
    for (double t = 0; t <= (REAL_PEN ? 640 : 260); t += 2) {
      double[] q = { px + dx * t, py + dy * t }, L = b.localOf(q[0], q[1]); Blk m = null; for (Blk x : b.blocks) if (x.alive && pointInPolyAny(x.pts, L[0], L[1])) { m = x; break; }
      if (m != null) { inside = true; S0 = q; depth = t; Double rs = RESIST.get(m.mat); budget -= 2 * (rs != null ? rs : 1); if (budget <= 0) break; }
      else if (inside) { through = true; break; }
      else if (t > 8) break;
    }
    lastDepth = depth; lastThrough = through; lastLeft = through ? clamp(budget / Math.max(1e-6, budget0), 0, 1) : 0; lastChord = chord; lastRE = rE; if (LOG != null) LOG.add(new double[] { vl, dmg, depth, through ? 1 : 0, bore, tough });
    double[] E = { px + dx * rE * 0.3, py + dy * rE * 0.3 };
    double[][] C = jaggedBlob(E[0], E[1], rE * 1.0, rE * 0.85, ang, 14, 0.12); double[] T2 = null; double rS2 = 0;
    if (S0 != null && depth > rE * 0.8) {
      double rS = through ? rE * 1.05 : Math.max(bore * 0.4, rE * 0.4); double[] T = through ? new double[] { S0[0] + dx * 3, S0[1] + dy * 3 } : S0;
      double[][] jb = jaggedBlob(T[0], T[1], rS * 1.1, rS, ang, 14, 0.18); double[][] all = new double[C.length + jb.length][]; System.arraycopy(C, 0, all, 0, C.length); System.arraycopy(jb, 0, all, C.length, jb.length);
      C = convexHull(all); T2 = T; rS2 = rS;
    }
    ArrayList<double[][]> shapes = new ArrayList<>(); shapes.add(C); double[] cc = polyCentroid(C); double crack = Timbers.fx(fxb, "crack"); if (crack == 0) crack = 1;
    int nL = b.blocks.size() < 150 ? (int) clamp(Math.round((5 + rE / 4) / Math.sqrt(Math.max(1, tough)) * crack), 3, 13) : 3;
    shapes.addAll(lumpsAround(E[0], E[1], rE * 1.0, rE * 0.85, ang, nL));
    if (T2 != null) {
      shapes.addAll(lumpsAround(T2[0], T2[1], rS2 * 1.1, rS2, ang, (int) Math.ceil(nL * 0.6)));
      int nT = (int) Math.ceil(nL * 0.5); double ppx = -dy, ppy = dx;
      for (int i = 0; i < nT; i++) {
        double t = Rng.random(), sg = Rng.random() < 0.5 ? -1 : 1, lr = Math.max(2.2, rS2 * (0.18 + 0.28 * Rng.random()));
        double a1 = E[0] + (T2[0] - E[0]) * t + ppx * sg * rS2 * (0.75 + 0.35 * Rng.random()); double a2 = E[1] + (T2[1] - E[1]) * t + ppy * sg * rS2 * (0.75 + 0.35 * Rng.random());
        double a5 = Rng.random() * 6.2832;
        shapes.add(jaggedBlob(a1, a2, lr * 1.3, lr, a5, 6, 0.3));
      }
    }
    int nLump = shapes.size();
    if (b.blocks.size() < 200) {
      int nN = (int) clamp(Math.round((1 + rE / 10) * (through ? 1.3 : 1) * (1 - 0.4 * heavy) / Math.sqrt(tough) * crack), 0, 4);
      for (int i = 0; i < nN; i++) {
        double a = Rng.random() * 6.2832, ux = Math.cos(a), uy = Math.sin(a); double[] best = C[0]; double bd = -1e9;
        for (double[] q : C) { double d = (q[0] - cc[0]) * ux + (q[1] - cc[1]) * uy; if (d > bd) { bd = d; best = q; } }
        double L = rE * (0.2 + 0.4 * Rng.random()), w = rE * (0.05 + 0.05 * Rng.random()), ppx = -uy, ppy = ux;
        shapes.add(new double[][] { { best[0] - ux * 0.2 * rE + ppx * w, best[1] - uy * 0.2 * rE + ppy * w }, { best[0] + ux * L, best[1] + uy * L }, { best[0] - ux * 0.2 * rE - ppx * w, best[1] - uy * 0.2 * rE - ppy * w } });
      }
    }
    ArrayList<Combat.DebPiece> removed = carveHull(b, shapes, nLump);
    woodChips(removed, px, py, dx, dy, vl, depth, heavy, fast);
  }
}
