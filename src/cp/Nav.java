package cp;

import java.util.*;
import static cp.Interior.*;

/** Where the crew can walk: the floors of a ship (the hull bottom, every deck, the weather deck on top) joined by stairs. Built from a Design, plain data;
 *  the shipyard uses it to check the quarters, the crew at sea use the same graph to find their way (A*). Units are game pixels, y grows downward. */
public final class Nav {
  public static double CREW_PX = 43; public static final double CREW_H = 48, BED_W = 66, BED_H = 71, HAM_W = 56, HAM_H = 50, HAM_ROPE = 120, HAM_END_MIN = 22, STEP = 6, MAX_SLOPE = 1.35, JOIN_DX = 14, JOIN_DY = 14, FLOOR_IN = 6, RIM = 6;
  public static int MAX_BEDS = 120, MAX_STAIRS = 24; public static final int BUNKS = 4, K_FLOOR = 0, K_DECK = 1, K_TOP = 2, K_STAIR = 3;

  public static final class Edge { public final int to; public final double cost; public final int stair; Edge(int to, double cost, int stair) { this.to = to; this.cost = cost; this.stair = stair; } }

  public final Design d;
  public final ArrayList<double[]> nodes = new ArrayList<>();          // {x, y, kind, level}
  public final ArrayList<ArrayList<Edge>> adj = new ArrayList<>();
  public final int[] bedNode, stairLo, stairHi;                          // per bed: its floor node (-1 = no floor under it); per stair: the node each end rests on (-1 = in the air)
  public final boolean[] bedOk, stairOk, reach; public String[] bedWhy;                          // bed can walk to the weather deck; stair rests on floors at both ends; node reachable from the weather deck
  public boolean anyTopStair; boolean[] mainTop; public boolean[] reachMain;

  // ------------------------------------------------------------------ the floors
  /** y of the underside of whatever is above the point (the nearest deck bottom above, else the hull top) */
  public static double ceilingAbove(Design d, double x, double y, double hullTop) {
    double best = hullTop;
    for (Design.Deck e : d.decks) if (deckAt(e, x)) { double bot = dkTop(e, x) + dkT(e, x); if (bot <= y - 1 && bot > best) best = bot; }
    return best;
  }
  /** headroom over a floor point */
  public static double headroom(Design d, double x, double y) {
    double[] col = hullColumn(d, x); if (col == null) return 0; return y - ceilingAbove(d, x, y, col[0]);
  }
  /** y of the hull floor at x (the planks' inner face), NaN when there is no hull */
  public static double floorY(Design d, double x) { double[] col = hullColumn(d, x); return col == null ? Double.NaN : col[1] - FLOOR_IN; }
  /** y of the weather deck (the highest surface of the hull) at x, NaN when none */
  public static double weatherY(Design d, double x) { double[] t = topAt(d, x); return t == null ? Double.NaN : t[0]; }
  /** the walkable floor (hull bottom or a deck, never the weather deck) nearest to y at x within tol, else NaN */
  public static double surfaceNear(Design d, double x, double y, double tol) {
    double best = Double.NaN, bd = tol + 1e-9; double fy = floorY(d, x);
    if (!Double.isNaN(fy) && Math.abs(fy - y) < bd) { bd = Math.abs(fy - y); best = fy; }
    for (Design.Deck e : d.decks) if (deckAt(e, x)) { double ty = dkTop(e, x); if (Math.abs(ty - y) < bd) { bd = Math.abs(ty - y); best = ty; } }
    for (double[] f : Interior.blockFloors(d, x)) if (Math.abs(f[0] - y) < bd) { bd = Math.abs(f[0] - y); best = f[0]; }
    return best;
  }
  /** the surface under a gun at (x, y): floor, deck, structure floor or the weather deck, whichever is nearest within 24 px, else NaN */
  static double footAt(Design d, double x, double y) {
    double r = surfaceNear(d, x, y, 24), w = weatherY(d, x); if (!Double.isNaN(w) && (Double.isNaN(r) || Math.abs(w - y) < Math.abs(r - y))) r = w; return !Double.isNaN(r) && Math.abs(r - y) <= 24 ? r : Double.NaN;
  }
  public static final double MAX_PLACE_SLOPE = 0.70;                      // a gun may be placed on a floor up to about 35 degrees: steeper, and it would slide off
  /** how a carriage of half-length hw rests on the floor: {slope, lift}. The carriage is a straight rail laid over the floor, so it rests on the highest points under it (lift <= 0 raises it): a long gun over a hollow or a bump no longer hovers at one end or sinks into the other */
  public static double[] footPose(Design d, double x, double y, double hw) {
    double h0 = footAt(d, x, y); if (Double.isNaN(h0)) return new double[] { 0, 0 };
    double a = footAt(d, x + hw, y), b = footAt(d, x - hw, y); double sl = Double.isNaN(a) || Double.isNaN(b) ? footSlope(d, x, y) : (a - b) / (2 * hw); sl = Math.max(-2, Math.min(2, sl));
    double c = h0; for (int i = -4; i <= 4; i++) { double xi = x + hw * i / 4.0, hi = footAt(d, xi, y); if (!Double.isNaN(hi)) c = Math.min(c, hi - sl * (xi - x)); }
    return new double[] { sl, c - h0 };
  }
  /** the slope (dy/dx) of the surface a gun stands on there; 0 when it stands on nothing */
  public static double footSlope(Design d, double x, double y) {
    double a = footAt(d, x + 10, y), b = footAt(d, x - 10, y); return Double.isNaN(a) || Double.isNaN(b) ? 0 : Math.max(-2, Math.min(2, (a - b) / 20));
  }
  /** a bunk bed stands here: floor under both ends and the middle (same height), room above it */
  /** a hammock's two rope ends: the points on the deck / roof above its ends that its ropes are tied to (y of the ceiling), {left, right} */
  public static double[] hamCeil(Design d, double x, double y) { double h = HAM_W / 2 - 3; return new double[] { y - headroom(d, x - h, y), y - headroom(d, x + h, y) }; }
  public static boolean bedFits(Design d, double x, double y) { return bedFits(d, x, y, false); }
  public static boolean bedFits(Design d, double x, double y, boolean ham) {
    final double BED_W = ham ? HAM_W : Nav.BED_W, BED_H = ham ? HAM_H : Nav.BED_H;
    double[] ys = new double[3]; double h = BED_W / 2;
    for (int i = 0; i < 3; i++) { double xx = x + (i - 1) * h; ys[i] = surfaceNear(d, xx, y, 5); if (Double.isNaN(ys[i])) return false; }
    if (Math.abs(ys[0] - ys[1]) > 4 || Math.abs(ys[2] - ys[1]) > 4) return false;
    for (int i = 0; i < 3; i++) if (headroom(d, x + (i - 1) * h, y) < (ham && i != 1 ? HAM_END_MIN : BED_H)) return false;     // a hammock needs its full height only in the middle: toward the ends a curved roof may come down
    if (ham) for (int i = 0; i < 3; i += 2) if (headroom(d, x + (i - 1) * h, y) > BED_H + HAM_ROPE * 1.5) return false;      // the ropes must reach a deck or the roof above each end (each end has its own rope, a slanted or curved roof is fine)
    for (int ix = 0; ix <= 4; ix++) for (int iy = 0; iy <= (ham ? 1 : 3); iy++) {                  // the whole bed lies inside the hull: nothing pokes through the planking (a hammock only its lower part: its top is the ropes, which follow the roof)
      double px = x - h + 1 + (BED_W - 2) * ix / 4.0, py = y - 1 - (BED_H - 2) * iy / 3.0; boolean in = false;
      for (Block bl : d.blocks) if (Geo.pointInPolyAny(bl.pts, px, py)) { in = true; break; }
      if (!in) return false;
    }
    for (Design.Deck e : d.decks) if (Math.abs(dkTop(e, x) - y) > 6 && deckAt(e, x)) { double bot = dkTop(e, x) + dkT(e, x); if (bot > y - BED_H && bot < y) return false; }
    for (int ix = 0; ix <= 6; ix++) for (int iy = 0; iy <= (ham ? 2 : 4); iy++) {                  // and clear of the wooden rim along the hull edge
      double px = x - h + BED_W * ix / 6.0, py = y - 1 - (BED_H - 2) * iy / 4.0;
      if (rimDist(d, px, py) < (iy == 0 ? RIM - 2.5 : RIM - 0.5)) return false;
    }
    return true;
  }
  static Design rimD; static List<Body.ExpPart> rimParts;
  /** distance from a point to the outer outline of the hull (internal joins between hull pieces do not count) */
  public static double rimDist(Design d, double px, double py) {
    if (rimD != d || rimParts == null) { rimD = d; rimParts = Body.expand(d.blocks); }
    double best = 1e9;
    for (Body.ExpPart bl : rimParts) for (int i = 0; i < bl.pts.length; i++) {
      if (bl.inner != null && i < bl.inner.length && bl.inner[i]) continue;
      double[] a = bl.pts[i], b = bl.pts[(i + 1) % bl.pts.length]; double dx = b[0] - a[0], dy = b[1] - a[1], l2 = dx * dx + dy * dy;
      double t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - a[0]) * dx + (py - a[1]) * dy) / l2));
      best = Math.min(best, Math.hypot(px - a[0] - dx * t, py - a[1] - dy * t));
    }
    return best;
  }
  /** index of the first bunk bed that a deck or a beam cuts through, else -1 (a deck may be the bed's own floor or lie above its 60 px) */
  public static int bedCut(Design d) { for (int i = 0; i < d.beds.size(); i++) if (bedCutAt(d, i)) return i; return -1; }
  /** does a deck or a wall cut through bed i? (a beam never does) (every bed is checked on its own, so none stays hidden behind the first one) */
  public static boolean bedCutAt(Design d, int i) {
    {
      Design.Bed b = d.beds.get(i); double x0 = b.x - b.w() / 2, x1 = b.x + b.w() / 2, y0 = b.y - b.h() + 1, y1 = b.y - 2;
      for (Design.Deck e : d.decks) for (double x = x0; x <= x1 + 0.01; x += 4) if (deckAt(e, x)) { double top = dkTop(e, x), bot = top + dkT(e, x); if (top < y1 && bot > y0) return true; }
      for (Design.Wall W : d.walls) {
        double len = W.len(); int k = (int) Math.max(1, Math.ceil(len / 3)); double r = W.t / 2;
        for (int j = 0; j <= k; j++) { double px = W.a[0] + (W.b[0] - W.a[0]) * j / k, py = W.a[1] + (W.b[1] - W.a[1]) * j / k; if (px > x0 - r && px < x1 + r && py > y0 - r && py < y1 + r) return true; }
      }
      // beams never cut a bed: a beam stands beside it in the ship's depth (the hull is deep), so a bed may stand in front of one
    }
    return false;
  }

  // ------------------------------------------------------------------ the graph
  /** distance between two segments */
  static double segDist(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy) {
    double r1 = bx - ax, r2 = by - ay, s1 = dx - cx, s2 = dy - cy, den = r1 * s2 - r2 * s1;
    if (Math.abs(den) > 1e-9) { double t = ((cx - ax) * s2 - (cy - ay) * s1) / den, u = ((cx - ax) * r2 - (cy - ay) * r1) / den; if (t >= 0 && t <= 1 && u >= 0 && u <= 1) return 0; }
    return Math.min(Math.min(Geo.distSeg(ax, ay, new double[] { cx, cy }, new double[] { dx, dy })[0], Geo.distSeg(bx, by, new double[] { cx, cy }, new double[] { dx, dy })[0]),
      Math.min(Geo.distSeg(cx, cy, new double[] { ax, ay }, new double[] { bx, by })[0], Geo.distSeg(dx, dy, new double[] { ax, ay }, new double[] { bx, by })[0]));
  }
  /** does a wooden wall stand between two points of the floor? (a sailor is as tall as CREW_H: a wall anywhere in that height stops him; beams never do) */
  public static boolean walled(Design d, double x0, double y0, double x1, double y1) {
    if (d.walls.isEmpty()) return false;
    for (Design.Wall W : d.walls) for (double[] s : W.solid()) { double ax = W.a[0] + (W.b[0] - W.a[0]) * s[0], ay = W.a[1] + (W.b[1] - W.a[1]) * s[0], bx = W.a[0] + (W.b[0] - W.a[0]) * s[1], by = W.a[1] + (W.b[1] - W.a[1]) * s[1];
      for (double h = 4; h < CREW_H; h += 20) if (segDist(x0, y0 - h, x1, y1 - h, ax, ay, bx, by) < W.t / 2 + 0.5) return true; }
    return false;
  }
  int add(double x, double y, int kind, int lvl) { nodes.add(new double[] { x, y, kind, lvl }); adj.add(new ArrayList<>()); return nodes.size() - 1; }
  void link(int a, int b, int stair) { double[] p = nodes.get(a), q = nodes.get(b); if (walled(d, p[0], p[1], q[0], q[1])) return; double c = Math.hypot(p[0] - q[0], p[1] - q[1]) * (stair >= 0 ? (stair < d.stairs.size() && d.stairs.get(stair).kind == 7 ? 2.6 : 1.25) : 1); adj.get(a).add(new Edge(b, c, stair)); adj.get(b).add(new Edge(a, c, stair)); }
  /** a stair's foot or head meets its floor: a wall of a room (a ward room's door wall, say) may stand right there, but a stair that leaves the room still counts, so these joins ignore the walls */
  void joinStair(int a, int b) { double[] p = nodes.get(a), q = nodes.get(b); double c = Math.hypot(p[0] - q[0], p[1] - q[1]); adj.get(a).add(new Edge(b, c, -1)); adj.get(b).add(new Edge(a, c, -1)); }
  int nearestWithin(double x, double y, double dx, double dy) {
    int best = -1; double bd = 1e18;
    for (int i = 0; i < nodes.size(); i++) { double[] p = nodes.get(i); if (p[2] == K_STAIR) continue; double ax = Math.abs(p[0] - x), ay = Math.abs(p[1] - y); if (ax > dx || ay > dy) continue; double dd = ax * ax + ay * ay; if (dd < bd) { bd = dd; best = i; } }
    return best;
  }
  /** the closest node of any kind within maxD (-1 if none) */
  public int nearest(double x, double y, double maxD) {
    if (gridN != nodes.size()) buildGrid();
    int best = -1; double bd = maxD * maxD;
    int cx0 = (int) Math.floor((x - maxD) / GC), cx1 = (int) Math.floor((x + maxD) / GC), cy0 = (int) Math.floor((y - maxD) / GC), cy1 = (int) Math.floor((y + maxD) / GC);
    if ((long) (cx1 - cx0 + 1) * (cy1 - cy0 + 1) > 400) { for (int i = 0; i < nodes.size(); i++) { double[] p = nodes.get(i); double dd = (p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y); if (dd < bd) { bd = dd; best = i; } } return best; }
    for (int cx = cx0; cx <= cx1; cx++) for (int cy = cy0; cy <= cy1; cy++) {
      int[] c = grid.get(((long) cx << 32) ^ (cy & 0xffffffffL)); if (c == null) continue;
      for (int i : c) { double[] p = nodes.get(i); double dd = (p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y); if (dd < bd || (dd == bd && best >= 0 && i < best)) { bd = dd; best = i; } }
    }
    return best;
  }
  static final double GC = 64;
  int gridN = -1; final HashMap<Long, int[]> grid = new HashMap<>();
  void buildGrid() {
    grid.clear(); HashMap<Long, ArrayList<Integer>> t = new HashMap<>();
    for (int i = 0; i < nodes.size(); i++) { double[] p = nodes.get(i); long k = ((long) (int) Math.floor(p[0] / GC) << 32) ^ ((int) Math.floor(p[1] / GC) & 0xffffffffL); t.computeIfAbsent(k, z -> new ArrayList<>()).add(i); }
    for (java.util.Map.Entry<Long, ArrayList<Integer>> e : t.entrySet()) { int[] a = new int[e.getValue().size()]; for (int i = 0; i < a.length; i++) a[i] = e.getValue().get(i); grid.put(e.getKey(), a); }
    gridN = nodes.size();
  }

  /** men that fit across the passage, one behind the other in depth (0 = nobody can walk through) */
  public final int lanes;
  public Nav(Design d) {
    this.d = d; this.lanes = Lanes.of(d); double mn = 1e9, mx = -1e9;
    for (Block bl : d.blocks) for (double[] p : bl.pts) { mn = Math.min(mn, p[0]); mx = Math.max(mx, p[0]); }
    if (mn > mx) { mn = 0; mx = -1; }
    // level 0: the hull floor, 1..n: the decks, n + 1: the weather deck
    int prev = -1; double px = 0;
    for (double x = mn; x <= mx; x += STEP) {
      double[] col = hullColumn(d, x); int n = -1;
      if (col != null) { double y = col[1] - FLOOR_IN; if (y - ceilingAbove(d, x, y, col[0]) >= CREW_H) n = add(x, y, K_FLOOR, 0); }
      if (n >= 0 && prev >= 0 && x - px < STEP * 1.5 && Math.abs(nodes.get(n)[1] - nodes.get(prev)[1]) <= MAX_SLOPE * STEP) link(prev, n, -1);
      prev = n; px = x;
    }
    for (int i = 0; i < d.decks.size(); i++) {
      Design.Deck D = d.decks.get(i); prev = -1; px = 0;
      for (double x = D.x0; x <= D.x1 + 0.01; x += STEP) {
        double xx = Math.min(x, D.x1); double[] col = hullColumn(d, xx); int n = -1;
        if (col != null) { double y = dkTop(D, xx); if (y - ceilingAbove(d, xx, y, col[0]) >= CREW_H && y > col[0]) n = add(xx, y, K_DECK, i + 1); }
        if (n >= 0 && prev >= 0 && xx - px < STEP * 1.5 && Math.abs(nodes.get(n)[1] - nodes.get(prev)[1]) <= MAX_SLOPE * STEP) link(prev, n, -1);
        prev = n; px = xx;
      }
    }
    for (int bi = 0; bi < d.blocks.size(); bi++) {                                               // the underside of a structure or an upper hull piece is a floor of its own
      prev = -1; px = 0;
      for (double x = mn; x <= mx; x += STEP) {
        int n = -1; for (double[] f : Interior.blockFloors(d, x)) if ((int) f[2] == bi) { double ce = Math.max(f[1], ceilingAbove(d, x, f[0], f[1])); if (f[0] - ce >= CREW_H) n = add(x, f[0], K_DECK, d.decks.size() + 2 + bi); }
        if (n >= 0 && prev >= 0 && x - px < STEP * 1.5 && Math.abs(nodes.get(n)[1] - nodes.get(prev)[1]) <= MAX_SLOPE * STEP) link(prev, n, -1);
        prev = n; px = x;
      }
    }
    for (int bi = 0; bi < d.blocks.size(); bi++) {                                               // the edges of a hull piece are deck at any angle: steep ones (no column floor can follow them) get nodes along the edge, so ladders reach them and crew walk on them
      double[][] P = d.blocks.get(bi).pts;
      for (int e = 0; e < P.length; e++) {
        double[] a = P[e], b = P[(e + 1) % P.length]; double dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy); if (len < STEP * 2 || Math.abs(dy) <= MAX_SLOPE * Math.abs(dx)) continue;
        int k = (int) Math.ceil(len / STEP), last = -1, first = -1;
        for (int j = 0; j <= k; j++) { double t = (double) j / k; double ex = a[0] + dx * t, ey = a[1] + dy * t; int n = add(ex, ey, K_DECK, d.decks.size() + 2 + bi); if (last >= 0) link(last, n, -1); else first = n; last = n; }
        for (int end : new int[] { first, last }) { double[] q = nodes.get(end); int m = -1; double bd = STEP + 4; for (int i = 0; i < first; i++) { double[] o = nodes.get(i); double dd = Math.hypot(o[0] - q[0], o[1] - q[1]); if (dd < bd && Math.abs(o[1] - q[1]) <= 8) { bd = dd; m = i; } } if (m >= 0) link(end, m, -1); }
      }
    }
    prev = -1; px = 0; int topLvl = d.decks.size() + 1;
    for (double x = mn; x <= mx; x += STEP) {
      double wy = weatherY(d, x); int n = Double.isNaN(wy) ? -1 : add(x, wy, K_TOP, topLvl);
      if (n >= 0 && prev >= 0 && x - px < STEP * 1.5 && Math.abs(nodes.get(n)[1] - nodes.get(prev)[1]) <= MAX_SLOPE * STEP) link(prev, n, -1);
      prev = n; px = x;
    }
    // stairs: a chain of nodes from the foot to the head, each end joined to the floor it rests on
    stairLo = new int[d.stairs.size()]; stairHi = new int[d.stairs.size()]; stairOk = new boolean[d.stairs.size()];
    for (int i = 0; i < d.stairs.size(); i++) {
      Design.Stair s = d.stairs.get(i); double len = Math.hypot(s.x1 - s.x0, s.y1 - s.y0); int k = (int) Math.max(1, Math.ceil(len / STEP)); int last = -1, first = -1;
      for (int j = 0; j <= k; j++) { double t = (double) j / k; int n = add(s.x0 + (s.x1 - s.x0) * t, s.y0 + (s.y1 - s.y0) * t, K_STAIR, -1 - i); if (last >= 0) link(last, n, i); else first = n; last = n; }
      stairLo[i] = nearestWithin(s.x0, s.y0, JOIN_DX, JOIN_DY); stairHi[i] = nearestWithin(s.x1, s.y1, JOIN_DX, JOIN_DY);
      if (stairLo[i] >= 0) joinStair(first, stairLo[i]); if (stairHi[i] >= 0) joinStair(last, stairHi[i]);
      // a stair that crosses a deck on its way is a landing there: crew can step off onto every floor it passes (nodes between its two ends)
      { int firstN = first, lastN = last; for (int n = firstN + 1; n < lastN; n++) { double[] sp = nodes.get(n); int m = nearestWithin(sp[0], sp[1], JOIN_DX, 3); if (m >= 0 && m != stairLo[i] && m != stairHi[i]) joinStair(n, m); } }
      stairOk[i] = stairLo[i] >= 0 && stairHi[i] >= 0 && nodes.get(stairLo[i])[3] != nodes.get(stairHi[i])[3];
      if (stairOk[i] && (nodes.get(stairHi[i])[2] == K_TOP || nodes.get(stairLo[i])[2] == K_TOP)) anyTopStair = true;
    }
    // what can walk to the weather deck
    reach = new boolean[nodes.size()]; ArrayDeque<Integer> q = new ArrayDeque<>();
    { int[] tc = new int[nodes.size()]; Arrays.fill(tc, -1); int nt = 0, bestC = -1, bestN = 0;       // the way to the top means the ship's main weather deck (its largest run of top nodes), not a castle roof that nobody can climb to
      for (int i = 0; i < nodes.size(); i++) { if (nodes.get(i)[2] != K_TOP || tc[i] >= 0) continue; int n = 0; ArrayDeque<Integer> tq = new ArrayDeque<>(); tq.add(i); tc[i] = nt;
        while (!tq.isEmpty()) { int a = tq.poll(); n++; for (Edge e : adj.get(a)) if (tc[e.to] < 0 && nodes.get(e.to)[2] == K_TOP) { tc[e.to] = nt; tq.add(e.to); } }
        if (n > bestN) { bestN = n; bestC = nt; } nt++; }
      // every open deck counts as a way to the top (the forecastle and the sterncastle roofs too); only the main deck may be left by any link, a castle roof is left by its stairs alone
      for (int i = 0; i < nodes.size(); i++) if (nodes.get(i)[2] == K_TOP) { reach[i] = true; q.add(i); }
      mainTop = new boolean[nodes.size()]; for (int i = 0; i < nodes.size(); i++) mainTop[i] = nodes.get(i)[2] == K_TOP && tc[i] == bestC; }
    while (!q.isEmpty()) { int a = q.poll(); boolean roof = nodes.get(a)[2] == K_TOP && !mainTop[a]; for (Edge e : adj.get(a)) if (!reach[e.to] && (!roof || nodes.get(e.to)[2] == K_TOP || nodes.get(e.to)[2] == K_STAIR)) { reach[e.to] = true; q.add(e.to); } }
    // the old, strict reading (only the main deck is the top): the automatic quarters use it to decide which parts still need a stair to the main deck
    reachMain = new boolean[nodes.size()]; { ArrayDeque<Integer> q2 = new ArrayDeque<>(); for (int i = 0; i < nodes.size(); i++) if (mainTop[i]) { reachMain[i] = true; q2.add(i); } while (!q2.isEmpty()) { int a = q2.poll(); for (Edge e : adj.get(a)) if (!reachMain[e.to]) { reachMain[e.to] = true; q2.add(e.to); } } }
    bedNode = new int[d.beds.size()]; bedOk = new boolean[d.beds.size()];
    bedWhy = new String[d.beds.size()];
    judgeBeds();
  }
  /** more nodes that can walk to the weather deck (the far end of a layer door that leads to a layer which can); the bunks are judged again */
  public boolean reachFrom(int seed) {
    if (reach[seed]) return false; ArrayDeque<Integer> q = new ArrayDeque<>(); reach[seed] = true; q.add(seed);
    while (!q.isEmpty()) { int a = q.poll(); for (Edge e : adj.get(a)) if (!reach[e.to]) { reach[e.to] = true; q.add(e.to); } }
    judgeBeds(); return true;
  }
  void judgeBeds() {
    for (int i = 0; i < d.beds.size(); i++) { Design.Bed b = d.beds.get(i); bedNode[i] = nearestWithin(b.x, b.y, STEP + 2, 5);
      String why = bedNode[i] < 0 ? "no floor under it" : !reach[bedNode[i]] ? "no way to the top deck" : !bedFits(d, b.x, b.y, b.hammock) ? "does not fit" : bedCutAt(d, i) ? "a deck or a wall cuts through it" : "";
      bedWhy[i] = why; bedOk[i] = why.isEmpty(); }
  }

  public int bunks() { return capacity(d); }
  /** how many sailors the beds hold: four to a bunk bed, one to a hammock */
  public static int capacity(Design d) { int n = 0; for (Design.Bed b : d.beds) n += b.cap(); return n; }
  /** crew number i sleeps in bed slot[0], tier slot[1] (null when there is none) */
  public static int[] slot(Design d, int i) { for (int k = 0; k < d.beds.size(); k++) { int c = d.beds.get(k).cap(); if (i < c) return new int[] { k, i }; i -= c; } return null; }
  /** the crew this ship carries: every bunk, or the limit chosen in the yard */
  public int crewCount() { int cap = bunks(); return d.crew >= 0 ? Math.min(d.crew, cap) : cap; }
  /** '' when the quarters are right, else what to fix (the yard will not let the ship sail) */
  public String problem() {
    if (d.stairs.isEmpty()) return "Crew need a staircase (Interior mode, Stairs tool): at least one up to the top deck.";
    for (int i = 0; i < stairOk.length; i++) if (!stairOk[i]) return "Staircase " + (i + 1) + " must stand on a floor at the bottom and reach a higher floor (or the top deck) at the top.";
    if (!anyTopStair && !reachesTop()) return "No staircase reaches the top deck.";
    int bad = 0; int[] why = new int[4]; String[] nm = { "no floor under it", "no way to the top deck", "does not fit", "a deck or a wall cuts through it" }; for (int i = 0; i < bedOk.length; i++) if (!bedOk[i]) { bad++; for (int k = 0; k < 4; k++) if (nm[k].equals(bedWhy[i])) why[k]++; }
    if (bad > 0) { StringBuilder sb = new StringBuilder(); for (int k = 0; k < 4; k++) if (why[k] > 0) sb.append(sb.length() > 0 ? "; " : "").append(why[k]).append(": ").append(nm[k]); return bad + " bed" + (bad == 1 ? " is" : "s are") + " red (" + sb + "). Move it, or add a stair / open the wall."; }
    return "";
  }
  boolean reachesTop() { for (int i = 0; i < nodes.size(); i++) if (nodes.get(i)[2] == K_STAIR && reach[i]) return true; return false; }

  // ------------------------------------------------------------------ the way
  /** cheapest path between two nodes (node indexes, both ends included), empty when there is none */
  /** nodes whose floor has been shot away (set by the squad; the way round them is found, none is walked onto) */
  public boolean[] hole;
  public int[] path(int from, int to) {
    if (from < 0 || to < 0) return new int[0]; if (from == to) return new int[] { from };
    int n = nodes.size(); double[] g = new double[n]; int[] par = new int[n]; Arrays.fill(g, 1e18); Arrays.fill(par, -1); g[from] = 0;
    double[] tp = nodes.get(to);
    PriorityQueue<double[]> pq = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0])); pq.add(new double[] { Math.hypot(nodes.get(from)[0] - tp[0], nodes.get(from)[1] - tp[1]), from });
    boolean[] done = new boolean[n];
    while (!pq.isEmpty()) {
      int a = (int) pq.poll()[1]; if (done[a]) continue; done[a] = true; if (a == to) break;
      for (Edge e : adj.get(a)) { if (hole != null && e.to < hole.length && hole[e.to]) continue; double ng = g[a] + e.cost; if (ng < g[e.to]) { g[e.to] = ng; par[e.to] = a; double[] p = nodes.get(e.to); pq.add(new double[] { ng + Math.hypot(p[0] - tp[0], p[1] - tp[1]), e.to }); } }
    }
    if (par[to] < 0) return new int[0];
    ArrayList<Integer> r = new ArrayList<>(); for (int a = to; a >= 0; a = par[a]) r.add(a); int[] out = new int[r.size()]; for (int i = 0; i < out.length; i++) out[i] = r.get(out.length - 1 - i); return out;
  }
}
