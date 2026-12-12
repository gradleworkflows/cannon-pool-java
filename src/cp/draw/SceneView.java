package cp.draw;

import cp.*;
import cp.Body.*;
import java.util.*;
import static cp.Geo.clamp;
import static cp.draw.Gfx.*;

/** Everything of a battle that is drawn, as meshes, layer by layer: water back, ships, splinters + particles, added light, shots, puffs, water front. Renderer-independent (the libGDX renderer and the software rasterizer both draw this). */
public final class SceneView {
  public static final class ShipDraw { public ShipView v; public double alpha; }
  /** things behind the sea and the ships, in front of the sky (the harbour's far hills) */
  public final Batch2 back = new Batch2();
  /** a slice of the far layers of a port island that never changes while the light stays the same: the renderer draws it into a texture once and then only blits it. x0..x1, y0..y1 = the world area it is drawn for (with a margin), qx0..qx1 = the part that is shown; geo makes the geometry, and is only called when the picture of this tile is missing or stale */
  public static final class FarTile { public int id; public long ver; public boolean ahead; public double x0, x1, y0, y1, qx0, qx1; public java.util.function.Supplier<Batch2> geo; }
  public final java.util.ArrayList<FarTile> farTiles = new java.util.ArrayList<>();
  public final Lights lights = new Lights();
  public final Batch2 shade = new Batch2(), shadow = new Batch2(), waterBack = new Batch2(), waterFront = new Batch2(), top = new Batch2(), critters = new Batch2(), add = new Batch2(), shots = new Batch2(), puffs = new Batch2();
  public double waterMul = 1;                  // how much of the front water shows over the ships (less while the captain is below: the hull under the sea stays readable)
  public boolean sky;                          // draw the sky behind the sea (battles only)
  public double hour = 12; public int skyQ = 2; public Weather weather = Weather.fair();   // the storm and the clouds (World.S's)   // the time of day (0..24) and the sky quality 2 fancy .. 0 simple
  public final ArrayList<ShipDraw> ships = new ArrayList<>();
  public Map<Body, ShipView> viewsForTest() { return views; }
  final HashMap<Body, ShipView> views = new HashMap<>();
  public double camX, camY, viewW, viewH, zoom = 1;

  // ---------------------------------------------------------------- snow lying on the decks
  final HashMap<Body, Object[]> snowCache = new HashMap<>();
  /** the upward-facing, uncovered top edges of a hull (local coordinates), found again when blocks are lost */
  static double[][] snowEdges(Body b) {
    ArrayList<Blk> al = new ArrayList<>(); for (Blk k : b.blocks) if (k.alive) al.add(k); int n = al.size(); double[][][] pts = new double[n][][]; double[][] bb = new double[n][4];
    for (int i = 0; i < n; i++) { pts[i] = al.get(i).pts; double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (double[] q : pts[i]) { x0 = Math.min(x0, q[0]); y0 = Math.min(y0, q[1]); x1 = Math.max(x1, q[0]); y1 = Math.max(y1, q[1]); } bb[i] = new double[] { x0, y0, x1, y1 }; }
    ArrayList<double[]> out = new ArrayList<>(); double[] up = { 4, 30, 80, 160 };
    for (int i = 0; i < n; i++) { double[][] P = pts[i]; double cy = 0; for (double[] q : P) cy += q[1]; cy /= P.length;
      for (int e = 0; e < P.length; e++) { double[] p = P[e], q = P[(e + 1) % P.length]; double dx = q[0] - p[0], dy = q[1] - p[1], len = Math.hypot(dx, dy); if (len < 3 || Math.abs(dy) > 0.5 * len) continue; double my = (p[1] + q[1]) / 2; if (my > cy) { if (Math.abs(dx) > 0 && my < cy) continue; }
        if (my >= cy) continue; boolean free = true;
        for (int u = 0; u < up.length && free; u++) { double px = (p[0] + q[0]) / 2, py = my - up[u]; for (int j = 0; j < n; j++) { if (j == i || px < bb[j][0] || px > bb[j][2] || py < bb[j][1] || py > bb[j][3]) continue; if (Geo.pointInPolyAny(pts[j], px, py)) { free = false; break; } } }
        if (free) out.add(dx >= 0 ? new double[] { p[0], p[1], q[0], q[1] } : new double[] { q[0], q[1], p[0], p[1] }); } }
    return out.toArray(new double[0][]);
  }
  void deckSnow(World S) {
    double sd = S.weather != null ? S.weather.snow : 0; if (sd < 0.04) return; snowCache.keySet().retainAll(new HashSet<>(S.bodies));
    for (ShipDraw d : ships) { Body b = null; for (Map.Entry<Body, ShipView> en : views.entrySet()) if (en.getValue() == d.v) { b = en.getKey(); break; } if (b == null || b.debris || b.sunk) continue;
      int alive = 0; for (Blk k : b.blocks) if (k.alive) alive++; Object[] c = snowCache.get(b); if (c == null || (Integer) c[0] != alive) { c = new Object[] { alive, snowEdges(b) }; snowCache.put(b, c); }
      double T = 2 + 12 * sd, tn = 255 * (1 - 0.55 * Math.max(sky ? Lights.dark(hour) : 0, weather.darkness())); for (double[] E : (double[][]) c[1]) {
        double len = Math.hypot(E[2] - E[0], E[3] - E[1]); int m = Math.max(1, (int) (len / 8)); double[][] P = new double[2 * m + 2][];
        for (int k = 0; k <= m; k++) { double u = (double) k / m, lx = E[0] + (E[2] - E[0]) * u, ly = E[1] + (E[3] - E[1]) * u; double th = T * (0.55 + 0.7 * (0.5 + 0.5 * Math.sin(lx * 0.21) * Math.sin(lx * 0.083 + 1))) * Math.min(1, 0.4 + 3 * Math.min(u, 1 - u) * len / 30);
          double[] a = b.worldOf(lx, ly), t = b.worldOf(lx, ly - th); P[k] = t; P[2 * m + 1 - k] = new double[] { a[0], a[1] + 0.8 }; }
        if (Batch2.SNOW_SHADER) { double[][] UV = new double[P.length][]; double[] mv = new double[P.length]; double[][] lp = new double[P.length][];
          for (int k = 0; k <= m; k++) { double u = (double) k / m, lx = E[0] + (E[2] - E[0]) * u, ly = E[1] + (E[3] - E[1]) * u; UV[k] = new double[] { lx, ly }; UV[2 * m + 1 - k] = new double[] { lx, ly }; mv[k] = 1; }
          top.snow(P, UV, mv, tn, tn, tn, 255); }
        else top.fill(P, 244, 248, 253, 255);
      } }
  }
  /** build every mesh for this frame. cam = view centre, w x h = the view in world px */
  public void update(World S, double dt, double cx, double cy, double w, double h, double z) {
    weather = S.weather; camX = cx; camY = cy; viewW = w; viewH = h; zoom = z; GfxCloth.setView(cx, cy, w, h, z);
    WaterGfx.draw(waterBack, waterFront, S.water, cx, w, z, S.t);
    waterMul = 1; for (Body b : S.bodies) if (b.squad != null && b.squad.showInside && b.player) waterMul = 0.3;
    shadow.clear(); if (sky && weather.darkness() < 0.5) Shadows.ships(shadow, S.bodies, hour, Data.SEA, cx, w);
    ships.clear(); views.keySet().retainAll(new HashSet<>(S.bodies));
    for (Body b : S.bodies) {
      if (Math.abs(b.x - cx) > w / 2 + (b.rad != 0 ? b.rad : 300) + 200 || Math.abs(b.y - cy) > h / 2 + (b.rad != 0 ? b.rad : 300) + 200) continue;
      ShipView v = views.computeIfAbsent(b, k -> new ShipView()); v.updateStatic(b); v.updateDynamic(b, S); v.setModel(b);
      ShipDraw d = new ShipDraw(); d.v = v; d.alpha = b.debris ? Math.round(255 * clamp(b.life / 3, 0.2, 1)) : 255; ships.add(d);
    }
    shade.clear(); if (sky && weather.darkness() < 0.5) Shadows.shade(shade, S.bodies, views, hour, cx, w);
    top.clear(); critters.clear(); add.clear(); shots.clear(); puffs.clear();
    CreatureDraw.draw(top, critters, S, cx, w); AnchorPlay.draw(top, S); FlotsamDraw.draw(top, S.flotsam); cp.Salvage.draw(top, S); CrewDraw.drawSwimmers(top, S.swimmers, 255); CrewDraw.drawFlyers(top, S.flyers, 255);
    splinters(S); dangles(S); grapples(S); deckSnow(S);
    for (double[] m : S.muzzles) Fx.spawn(m[0], m[1], m[2], Data.CANNONS[(int) m[3]], m[4], S.t);
    if (Lights.ON) { for (double[] m : S.muzzles) lights.add(m[0], m[1], 150, 0.9, 255, 190, 90, 0.16); for (double[] fl : S.flames) lights.add(fl[0], fl[1], 95 + 25 * Math.random(), 0.5, 255, 140, 50, 0.07);
      for (World.Fx f : S.fxList) if (f.life > 0 && f.t < 0.4) lights.add(f.x, f.y, 70 * Math.min(2.5, f.scale + 0.5), 0.6, 255, 170, 80, 0.1); }
    S.muzzles.clear(); final double fxR = w / 2 + 700; for (double[] sh : S.seaHits) if (Math.abs(sh[0] - cx) < fxR) Fx.splash(sh[0], sh[1], sh[2], sh[3], sh[4], (int) sh[5], sh[6]);
    S.seaHits.clear(); for (double[] f : S.foams) if (Math.abs(f[0] - cx) < fxR) Fx.foam(f[0], f[1], f[2], f[3]); S.foams.clear(); for (double[] sp : S.spouts) Fx.spout(sp[0], sp[1], sp[2]); S.spouts.clear(); for (double[] pf : S.puffs) Fx.puff(pf[0], pf[1], pf[2], "#8a1414"); S.puffs.clear();
    for (double[] fl : S.flames) Fx.burn(fl[0], fl[1], fl[2], fl[3]); S.flames.clear(); Fx.step(dt); Fx.draw(top, add); if (sky) lights.draw(add, dt, Lights.dark(hour));
    for (Combat.Ball ball : S.balls) {
      if (ball.rig != null) { if (ball.rig.drawer() == ball) drawLinked(ball.rig, shots); continue; }
      double[] look = Combat.BALL_LOOK.get(ball.obj); String pic = ball.skin != null && Art.OBJ.get(ball.skin) != null ? ball.skin : ball.obj; Art.Obj o = Art.OBJ.get(pic); if (look == null || o == null) continue;
      if (ball.spin != 0 && !ball.hit) ball.drawAng = ball.a0 + ball.age * ball.spin;
      double s = ball.r / look[1] * look[0], th = ball.drawAng * Math.PI / 180, cs = Math.cos(th) * s, sn = Math.sin(th) * s;
      shots.tex(new double[][] { { ball.x + corner(cs, sn, -o.ox, -o.oy, 0), ball.y + corner(cs, sn, -o.ox, -o.oy, 1) }, { ball.x + corner(cs, sn, o.w - o.ox, -o.oy, 0), ball.y + corner(cs, sn, o.w - o.ox, -o.oy, 1) },
        { ball.x + corner(cs, sn, o.w - o.ox, o.h - o.oy, 0), ball.y + corner(cs, sn, o.w - o.ox, o.h - o.oy, 1) }, { ball.x + corner(cs, sn, -o.ox, o.h - o.oy, 0), ball.y + corner(cs, sn, -o.ox, o.h - o.oy, 1) } },
        "obj:" + pic, ball.tw > 0 ? 150 : 255, ball.tw > 0 ? 185 : 255, ball.tw > 0 ? 215 : 255, Math.round(255 * Math.min(1, Math.max(0, (10 - ball.tw) / 2))), new double[] { cs, sn, -sn, cs, ball.x - (cs * o.ox - sn * o.oy), ball.y - (sn * o.ox + cs * o.oy) });
    }
    { double[] look = Combat.BALL_LOOK.get("BallBarrel"); Art.Obj o = Art.OBJ.get("BallBarrel");
      if (look != null && o != null) for (World.Mine m : S.mines) { double s = 11 / look[1] * look[0], cs = Math.cos(m.rot) * s, sn = Math.sin(m.rot) * s;
        shots.tex(new double[][] { { m.x + corner(cs, sn, -o.ox, -o.oy, 0), m.y + corner(cs, sn, -o.ox, -o.oy, 1) }, { m.x + corner(cs, sn, o.w - o.ox, -o.oy, 0), m.y + corner(cs, sn, o.w - o.ox, -o.oy, 1) },
          { m.x + corner(cs, sn, o.w - o.ox, o.h - o.oy, 0), m.y + corner(cs, sn, o.w - o.ox, o.h - o.oy, 1) }, { m.x + corner(cs, sn, -o.ox, o.h - o.oy, 0), m.y + corner(cs, sn, -o.ox, o.h - o.oy, 1) } },
          "obj:BallBarrel", 255, 255, 255, 255, new double[] { cs, sn, -sn, cs, m.x - (cs * o.ox - sn * o.oy), m.y - (sn * o.ox + cs * o.oy) }); } }
    for (World.Berg g : S.bergs) BergDraw.draw(top, waterFront, g, S.surfaceY(g.x), S::surfaceY, Math.max(sky ? Lights.dark(hour) : 0, weather.darkness()) * 0.9);
    Art.Obj bo = Art.OBJ.get("Boom");
    if (bo != null) for (World.Fx e : S.fxList) {
      double k = e.t / e.life, s = e.scale * (0.4 + k), al = Math.round(255 * Math.max(0, 1 - k)); double[] col = e.color != null ? parseColor(e.color) : WHITE;
      double hw = bo.w * s / 2, hh = bo.h * s / 2;
      puffs.tex(new double[][] { { e.x - hw, e.y - hh }, { e.x + hw, e.y - hh }, { e.x + hw, e.y + hh }, { e.x - hw, e.y + hh } }, "obj:Boom", col[0], col[1], col[2], al, new double[] { s, 0, 0, s, e.x - hw, e.y - hh });
    }
  }
  /** a part of a joined shot: its picture "Am_<key>" with the joint at (x, y), turned by th, PX world px per picture px */
  public static void part(Batch2 shots, String key, double x, double y, double th, double sc) {
    Art.Obj o = Art.OBJ.get("Am_" + key); if (o == null) return; double cs = Math.cos(th) * sc, sn = Math.sin(th) * sc;
    shots.tex(new double[][] { { x + corner(cs, sn, -o.ox, -o.oy, 0), y + corner(cs, sn, -o.ox, -o.oy, 1) }, { x + corner(cs, sn, o.w - o.ox, -o.oy, 0), y + corner(cs, sn, o.w - o.ox, -o.oy, 1) },
      { x + corner(cs, sn, o.w - o.ox, o.h - o.oy, 0), y + corner(cs, sn, o.w - o.ox, o.h - o.oy, 1) }, { x + corner(cs, sn, -o.ox, o.h - o.oy, 0), y + corner(cs, sn, -o.ox, o.h - o.oy, 1) } },
      "obj:Am_" + key, 255, 255, 255, 255, new double[] { cs, sn, -sn, cs, x - (cs * o.ox - sn * o.oy), y - (sn * o.ox + cs * o.oy) });
  }
  public static void drawLinked(Linked k, Batch2 shots) { drawLinked(k, shots, 1, 0, 0); }
  /** z, ox, oy: draw at another scale and place (the tests lay several moments side by side) */
  public static void drawLinked(Linked k, Batch2 shots, double z, double ox, double oy) {
    double sc = k.sc * z; Combat.Ball a = k.n[0], b = k.n[1];
    if (k.kind == Linked.SCISSOR) {
      for (int bl = 0; bl < 2; bl++) { Combat.Ball t1 = k.n[1 + bl * 2], t2 = k.n[2 + bl * 2]; part(shots, "RigBlade", (t1.x + t2.x) / 2 * z + ox, (t1.y + t2.y) / 2 * z + oy, Math.atan2(t2.y - t1.y, t2.x - t1.x), sc); }
      part(shots, "RigHub", k.n[0].x * z + ox, k.n[0].y * z + oy, 0, sc); return;
    }
    double th = Math.atan2(b.y - a.y, b.x - a.x);
    if (k.kind == Linked.SLIDE) part(shots, "RigRod", (a.x + b.x) / 2 * z + ox, (a.y + b.y) / 2 * z + oy, th, sc);
    else for (int i = 0; i + 1 < k.cn; i++) { double mx = (k.cx[i] + k.cx[i + 1]) / 2 * z + ox, my = (k.cy[i] + k.cy[i + 1]) / 2 * z + oy, ang = Math.atan2(k.cy[i + 1] - k.cy[i], k.cx[i + 1] - k.cx[i]);
      if (k.spiked && i % 2 == 1) part(shots, "RigSpike", mx, my, ang, sc); part(shots, i % 2 == 0 ? "RigLinkF" : "RigLinkE", mx, my, ang, sc); }
    part(shots, "RigHalf", a.x * z + ox, a.y * z + oy, th, sc); part(shots, "RigHalf", b.x * z + ox, b.y * z + oy, th + Math.PI, sc);
  }
  static double corner(double cs, double sn, double u, double v, int axis) { return axis == 0 ? cs * u - sn * v : sn * u + cs * v; }
  static double[] parseColor(String s) { String[] p = s.split(";"); return new double[] { Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]) }; }

  /** the boarding hooks: three lines from the rail of one hull to the other, taut when the ships are hauled close, slack and swinging when far; after a cut they sink */
  void grapples(World S) {
    Body a = S.grapA, b = S.grapB; double fade = 1;
    if (a != null && b != null) { double[] A = Raid.bounds(a), B = Raid.bounds(b); boolean right = (B[0] + B[2]) > (A[0] + A[2]); double ax = right ? A[2] : A[0], bx = right ? B[0] : B[2], ay = Raid.deckY(a) + 2, by = Raid.deckY(b) + 2; S.grapEnds = new double[] { ax, ay, bx, by }; }
    else if (S.grapFade > 0 && S.grapEnds != null) fade = S.grapFade / 1.5; else return;
    double[] e = S.grapEnds; double span = Math.abs(e[2] - e[0]), slack = a != null ? clamp(span / 450, 0.02, 0.35) : 0.35; double drop = (1 - fade) * 60;
    for (int k = 0; k < 3; k++) {
      double oy = k * 5 - 5, sag = span * slack * (0.8 + 0.2 * k) + 3; double px = e[0], py = e[1] + oy;
      for (int i = 1; i <= 14; i++) { double u = i / 14.0, x = e[0] + (e[2] - e[0]) * u, y = e[1] + oy + (e[3] - e[1]) * u + Math.sin(Math.PI * u) * (sag + drop) + Math.sin(S.t * 1.7 + k + u * 5) * 1.2 * (1 - 2 * Math.abs(u - 0.5));
        if (!Gfx.rope(top, px, py, x, y, 2.4, new double[] { 190, 168, 128 }, 255, null, (i + k) % 3 * 0.33)) line(top, px, py, x, y, 2, new double[] { 168, 140, 96 }, 255, null); px = x; py = y; }
      line(top, e[0] - 3, e[1] + oy - 2, e[0] + 3, e[1] + oy + 2, 3, new double[] { 70, 70, 78 }, 255, null); line(top, e[2] - 3, e[3] + oy - 2, e[2] + 3, e[3] + oy + 2, 3, new double[] { 70, 70, 78 }, 255, null);    // the iron hooks
    }
  }
  void dangles(World S) {
    for (World.Dangle d : S.dang) {
      double al = d.age > d.life - 2 ? clamp((d.life - d.age) / 2, 0, 1) : 1; double ph = 0;
      for (int i = 0; i < d.n - 1; i++) {
        double L = Jx.hypot(d.x[i + 1] - d.x[i], d.y[i + 1] - d.y[i]);
        if (!Gfx.rope(top, d.x[i], d.y[i], d.x[i + 1], d.y[i + 1], d.th, new double[] { 205, 190, 170 }, Math.round(255 * al), null, ph % 1))
          line(top, d.x[i], d.y[i], d.x[i + 1], d.y[i + 1], d.th * 0.6, new double[] { 168, 140, 96 }, Math.round(255 * al), null);
        ph += L / 24;
      }
    }
  }
  void splinters(World S) {
    for (World.Splinter q : S.spl) {
      if (q.delay > 0) continue;
      double c = Math.cos(q.rot), s = Math.sin(q.rot), al = Math.round(255 * clamp(1 - q.t / q.life + 0.2, 0, 1));
      if (q.poly != null) {
        double[][] P = new double[q.poly.length][]; for (int i = 0; i < P.length; i++) P[i] = new double[] { q.x + q.poly[i][0] * c - q.poly[i][1] * s, q.y + q.poly[i][0] * s + q.poly[i][1] * c };
        poly(top, P, q.col, al, null);
        for (int i = 0; i < P.length; i++) { double[] r = P[(i + 1) % P.length]; line(top, P[i][0], P[i][1], r[0], r[1], 1, q.edge, al, null); }
        continue;
      }
      double hw = q.sz / 2, hl = q.len / 2;
      poly(top, new double[][] { { q.x - c * hl - s * hw, q.y - s * hl + c * hw }, { q.x + c * hl - s * hw * 0.3, q.y + s * hl + c * hw * 0.3 }, { q.x + c * hl + s * hw * 0.3, q.y + s * hl - c * hw * 0.3 }, { q.x - c * hl + s * hw, q.y - s * hl - c * hw } }, q.col, al, null);
    }
  }
}
