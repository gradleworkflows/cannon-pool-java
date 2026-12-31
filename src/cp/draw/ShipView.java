package cp.draw;

import cp.*;
import cp.Body.*;
import java.util.*;
import static cp.Geo.clamp;
import static cp.draw.Gfx.*;

/** One ship's drawing as two meshes: the hull side (planking, bands, paint, windows, balustrades, what shows through holes) in ship-local coordinates, rebuilt only when the hull changes,
 *  and the moving side (masts, sails, ropes, guns) in world coordinates, rebuilt every frame. */
public final class ShipView {
  public final Batch2 stat = new Batch2(), dyn = new Batch2();
  long sig = Long.MIN_VALUE; public int rebuilds; final Bands.Cache bandCache = new Bands.Cache(); final GfxShip.BandMesh bandMesh = new GfxShip.BandMesh();
  /** ship-local -> world: x = a*lx + c*ly + tx ... as {a,b,c,d,tx,ty} */
  public double[] model = new double[6];

  static long mix(long h, long v) { return (h ^ v) * 0x100000001b3L; }
  static long hbits(double d) { return Double.doubleToLongBits(d); }
  /** a hash of everything the hull side shows */
  long signature(Body b) {
    long h = 1469598103934665603L;
    for (Blk bl : b.blocks) { h = mix(h, bl.alive ? 1 : 0); if (bl.alive) { h = mix(h, (long) Math.floor(16 * clamp(bl.hp / bl.maxHp, 0, 1))); h = mix(h, bl.pts.length); h = mix(h, hbits(bl.pts[0][0])); h = mix(h, hbits(bl.pts[0][1])); h = mix(h, System.identityHashCode(bl)); } }
    h = mix(h, b.voidVer); h = mix(h, b.silVer); h = mix(h, b.voids.size()); h = mix(h, b.paint.size()); h = mix(h, b.bands.size());
    for (PaintRt p : b.paint) h = mix(h, p.host == null || p.host.alive ? 1 : 0);
    for (WinRt w : b.windows) h = mix(h, w.host == null || w.host.alive ? 1 : 0);
    for (RailRt r : b.rails) for (PillarRt p : r.pillars) h = mix(h, p.host == null || p.host.alive ? 1 : 0);
    return h;
  }
  public void setModel(Body b) { double c = Math.cos(b.ang), s = Math.sin(b.ang); model[0] = c; model[1] = s; model[2] = -s; model[3] = c; model[4] = b.x - (b.cx * c - b.cy * s); model[5] = b.y - (b.cx * s + b.cy * c); }

  /** rebuild the hull mesh if it changed */
  public boolean updateStatic(Body b) {
    long s = signature(b); if (s == sig) return false; sig = s; rebuilds++; stat.clear();
    double a = 255; double[] m = IDM;
    { long k = 1469598103934665603L; for (Blk bl : b.blocks) { k = mix(k, bl.alive ? 1 : 0); if (bl.alive) for (double[] p : bl.pts) { k = mix(k, hbits(p[0])); k = mix(k, hbits(p[1])); } } bandMesh.key = mix(k, b.bands.size()); }   // the bands follow the outlines of the live blocks, not their wear
    Gfx.GROUND_SHADE = b.design != null ? b.design.groundShade : null;
    GfxShip.Layers L = new GfxShip.Layers();
    if (!b.voids.isEmpty()) L.add(-1, GfxShip.K_INNER, () -> GfxInside.innards(stat, b, null, a));
    for (Blk bl : b.blocks) if (bl.alive) L.add(GfxShip.dBlock(bl.d), GfxShip.K_BLOCK, () -> {
      if (bl.pic instanceof Combat.Pic) { Combat.Pic p = (Combat.Pic) bl.pic; if (Gfx.sprite(stat, p.key, p.x, p.y, p.dx, p.dy, false, p.s, null, a, null)) return; }
      Look lk = new Look(); lk.tex = Body.blockTex(bl); lk.cl = bl.cl == Integer.MIN_VALUE ? -1 : bl.cl; lk.tint = bl.tint; lk.m = m; lk.inner = bl.inner; lk.fresh = bl.fresh;
      Gfx.block(stat, bl.pts, bl.mat, Math.floor(16 * clamp(bl.hp / bl.maxHp, 0, 1)) / 16, null, a, lk);
    });
    GfxShip.addDecor(L, stat, b.paint, b.rails, b.windows, b.blocks, b.bands, null, 1, a, m, bandCache, bandMesh);
    Gfx.LIT = b.design != null ? HullLight.of(b.design) : null;
    try { L.run(); } finally { Gfx.GROUND_SHADE = null; Gfx.LIT = null; }
    return true;
  }
  /** the sail outlines of this frame, ship-local (for shadows) */
  public final ArrayList<double[][]> sails = new ArrayList<>();
  /** how often a mast's sails are re-cut (per second); the cloth moves slowly, the hull under it moves every frame. 0 = every frame */
  public static double SAIL_HZ = 20;
  static final class MastMesh { final Batch2 mesh = new Batch2(); final ArrayList<double[][]> sails = new ArrayList<>(); long bucket = Long.MIN_VALUE, sig; }
  final ArrayList<MastMesh> mm = new ArrayList<>(); final double mastOff = Math.random();
  /** the masts and sails: each mast is cut in ship-local coordinates only when something about it changed or a twentieth of a second has gone by (the masts take turns, so no frame carries them all), and put onto the ship as it is now */
  void masts(Body b, World S, Gfx.Tf tfm) {
    double fur = b.player ? Math.round(S.furlK * 50) / 50.0 : 0; long gs = mix(mix(1469598103934665603L, Math.round(fur * 50)), Math.round(Math.log(Math.max(1e-3, GfxCloth.VIEW.z)) * 6)); gs = mix(gs, b.facing > 0 ? 1 : 0); gs = mix(gs, SailLight.bucket);
    while (mm.size() < b.masts.size()) mm.add(new MastMesh());
    double[] w0 = tfm.at(0, 0), w1 = tfm.at(1, 0), w2 = tfm.at(0, 1); double[] xf = { w1[0] - w0[0], w1[1] - w0[1], w2[0] - w0[0], w2[1] - w0[1], w0[0], w0[1] };
    double det = xf[0] * xf[3] - xf[1] * xf[2], gLx = Math.abs(det) > 1e-12 ? -xf[2] / det : 0, gLy = Math.abs(det) > 1e-12 ? xf[0] / det : 1; { double gl = Math.hypot(gLx, gLy); if (gl > 1e-12) { gLx /= gl; gLy /= gl; } else { gLx = 0; gLy = 1; } }       // down in the world, in ship-local coordinates
    gs = mix(gs, Math.round(Math.atan2(gLx, gLy) * 57.3 / 1.5));       // the hanging parts are cut again when the ship has turned a degree or two
    sails.clear(); int nm = Math.max(1, b.masts.size());
    for (int i = 0; i < b.masts.size(); i++) {
      Mast k = b.masts.get(i); if (!k.alive) continue; MastMesh q = mm.get(i);
      long sg = mix(gs, k.sailGone ? 1 : 0); sg = mix(sg, k.fl.col + 3); sg = mix(sg, hbits(k.fl.hoist)); sg = mix(sg, k.fl.ver); sg = mix(sg, k.fl.gone ? 1 : 0); sg = mix(sg, Math.round(k.fl.app * 20)); sg = mix(sg, k.fl.ensign ? 1 : 0); sg = mix(sg, k.holes.size()); sg = mix(sg, hbits(k.tear)); sg = mix(sg, System.identityHashCode(k.sgone)); sg = mix(sg, System.identityHashCode(k.ccut)); sg = mix(sg, System.identityHashCode(k.ybr)); sg = mix(sg, k.pulls == null ? 0 : k.pulls.size()); sg = mix(sg, hbits(k.cutH));
      long bucket = SAIL_HZ <= 0 ? 1 + (long) (S.t * 1e6) : (long) Math.floor(S.t * SAIL_HZ + mastOff + (double) i / nm);
      if (bucket != q.bucket || sg != q.sig) {
        q.bucket = bucket; q.sig = sg; q.mesh.clear(); q.sails.clear(); GfxMast.SAILS = q.sails; boolean on = GfxCloth.VIEW.on; GfxCloth.VIEW.on = false; Gfx.Tf id = (x, y) -> new double[] { x, y };
        try { if (k.hin > 0) { ArrayList<double[][]> hl = new ArrayList<>(); for (Body.Blk bl : b.blocks) if (bl.pts != null && bl.pts.length > 2) hl.add(bl.pts); GfxMast.HULL = hl; } GfxMast.gravity(gLx, gLy); GfxMast.SUP = GfxMast.supports(b.masts, b.facing); GfxMast.BEL = b.idz != null ? b.idz.belays : null; GfxMast.mast(q.mesh, k, b.facing, id, S.t, S.wind, fur, k.tear, k.holes); } finally { GfxMast.gravity(0, 1); GfxMast.SUP = null; GfxMast.BEL = null; GfxMast.HULL = null; GfxMast.SAILS = null; GfxCloth.VIEW.on = on; }
      }
      sails.addAll(q.sails); dyn.pasteXf(q.mesh, xf);
    }
  }
  /** rebuild the moving parts (world coordinates) */
  public void updateDynamic(Body b, World S) {
    dyn.clear(); Tf tfm = (x, y) -> b.worldOf(x, y); double a = 255;
    if (b.squad != null && b.squad.showInside && b.idz != null) cutaway(b, tfm);
    if (b.idz != null && !b.idz.hdoors.isEmpty()) GfxInside.hullDoors(dyn, b.idz.hdoors, tfm, 255);
    masts(b, S, tfm);
    double[][] ratM = null; int[] ratAt = null; {
      java.util.ArrayList<double[]> rp0 = new java.util.ArrayList<>(), rq0 = new java.util.ArrayList<>(); java.util.ArrayList<Double> rw0 = new java.util.ArrayList<>(); ratAt = new int[b.ropes.size()]; java.util.Arrays.fill(ratAt, -1);
      for (int ri = 0; ri < b.ropes.size(); ri++) { RopeRt r = b.ropes.get(ri); if (!r.alive || !"rat".equals(r.t)) continue;
        if ((r.ea != null && !r.ea.h && !b.masts.get(r.ea.mi).alive) || (r.eb != null && !r.eb.h && !b.masts.get(r.eb.mi).alive)) continue;
        double[][] e = Rig.ropeLocalPts(b, r); ratAt[ri] = rp0.size(); rp0.add(tfm.at(e[0][0], e[0][1])); rq0.add(tfm.at(e[1][0], e[1][1])); rw0.add(Jx.tr(r.w) ? r.w : 12.0); }
      if (!rp0.isEmpty()) { double[] o0 = tfm.at(0, 0), o1 = tfm.at(1, 0); double[] wv = new double[rw0.size()]; for (int i = 0; i < wv.length; i++) wv[i] = rw0.get(i);
        ratM = GfxMast.ratMerge(rp0.toArray(new double[0][]), rq0.toArray(new double[0][]), wv, o1[0] - o0[0], o1[1] - o0[1]); }
    }
    for (int ri = 0; ri < b.ropes.size(); ri++) {
      RopeRt r = b.ropes.get(ri); if (!r.alive) continue;
      if ((r.ea != null && !r.ea.h && !b.masts.get(r.ea.mi).alive) || (r.eb != null && !r.eb.h && !b.masts.get(r.eb.mi).alive)) continue;
      double[][] e = Rig.ropeLocalPts(b, r); double[] p = tfm.at(e[0][0], e[0][1]), q = tfm.at(e[1][0], e[1][1]);
      double[] mid = null; if (r.snap > 0 && !"rat".equals(r.t)) { double pr = 1 - r.snap / Math.max(1e-6, r.snapT), len = Jx.hypot(e[1][0] - e[0][0], e[1][1] - e[0][1]), amt = Math.min(34, len * 0.3) * pr; mid = tfm.at(r.hx + r.px * amt, r.hy + r.py * amt); }
      if (!GfxCloth.inView(Math.min(p[0], q[0]) - 20, Math.min(p[1], q[1]) - 20, Math.max(p[0], q[0]) + 20, Math.max(p[1], q[1]) + 20)) continue;
      if ("rat".equals(r.t)) { { double[] o0 = tfm.at(0, 0), o1 = tfm.at(1, 0); double[][] mg = ratM != null && ratAt[ri] >= 0 ? ratM : null; double[] mq = mg != null ? mg[ratAt[ri]] : null; if (mg != null && mq == null) continue; if (mq != null) { p = new double[] { mq[0], mq[1] }; q = new double[] { mq[2], mq[3] }; } GfxMast.ladder(dyn, p, q, mq != null ? mq[4] : Jx.tr(r.w) ? r.w : 12, a, 1, o1[0] - o0[0], o1[1] - o0[1], r.ts, r.gc, r.gr, r.fe != 1); } continue; }
      double g = Rig.ropeGauge(b, r), f = clamp(r.T / (Sails.ROPE_T * g * g * (1 - Math.min(0.98, r.dmg))), 0, 1); boolean sh = "shroud".equals(r.t); double tar = sh ? 0.72 : 1;
      if (mid == null && r.dmg > 0.05) mid = tfm.at(r.hx + r.px * Math.min(9, Jx.hypot(e[1][0] - e[0][0], e[1][1] - e[0][1]) * 0.07) * Math.min(1, r.dmg), r.hy + r.py * Math.min(9, Jx.hypot(e[1][0] - e[0][0], e[1][1] - e[0][1]) * 0.07) * Math.min(1, r.dmg));      // worn by shot: a kink at the weak point
      double thin = mid != null ? (r.snap > 0 ? 1 - 0.45 * (1 - r.snap / Math.max(1e-6, r.snapT)) : 1 - 0.3 * Math.min(1, r.dmg)) : 1; double[][][] segs = mid == null ? new double[][][] { { p, q } } : new double[][][] { { p, mid }, { mid, q } };
      for (double[][] sg : segs) { double[] sp = sg[0], sq = sg[1];
      if (sh && mid == null && f < 0.05) { GfxMast.rp(dyn, sp[0], sp[1], sq[0], sq[1], 1, GfxMast.SH_T, a, (ri * 0.37) % 1); continue; }      // a shroud is drawn exactly like the other columns of the ratline grid
      if (!Gfx.rope(dyn, sp[0], sp[1], sq[0], sq[1], (2.0 + 0.8 * g) * thin, c(255 * tar, Math.round((255 - 150 * f) * tar), Math.round((255 - 170 * f) * tar)), a, null, (ri * 0.37) % 1))
        line(dyn, sp[0], sp[1], sq[0], sq[1], (1.2 + 0.5 * g) * (sh ? 1.2 : 1) * thin, c(Math.round((168 + 80 * f) * tar), Math.round((140 - 90 * f) * tar), Math.round((96 - 56 * f) * tar)), a, null);
      }
      if (mid == null && !sh) for (int sd = 0; sd < 2; sd++) { Body.End en = sd == 0 ? r.ea : r.eb; if (en != null && !en.h && "sail".equals(en.t)) SailEnds.fit(dyn, tfm, sails, e[sd], e[1 - sd], g, a); }
      if (mid == null && r.fe >= 3) { double[] o0 = tfm.at(0, 0), o1 = tfm.at(1, 0); GfxMast.endFit(dyn, p, q, r.fe, a, 1, o1[0] - o0[0], o1[1] - o0[1], r.ea == null || r.ea.h, r.eb == null || r.eb.h); }
      if (mid == null && (sh || r.fe == 2)) { double[] o0 = tfm.at(0, 0), o1 = tfm.at(1, 0); GfxMast.shroudFit(dyn, p, q, sh ? r.cn : 1, a, 1, o1[0] - o0[0], o1[1] - o0[1], r.ea == null || r.ea.h, r.eb == null || r.eb.h, r.fe == 2 || (sh && r.fe == 0), sh); }
    }
    double cs = Math.cos(b.ang), sn = Math.sin(b.ang); ArrayList<Object[]> sideG = new ArrayList<>();
    for (Gun cn : b.cannons) {
      if (!cn.alive) continue;
      double[] base = b.worldOf(cn.mx + (cn.band == Design.NOBAND ? cn.rx : 0), cn.my); if (!GfxCloth.inView(base[0] - 260, base[1] - 260, base[0] + 260, base[1] + 260)) continue;
      Band bd = cn.band != Design.NOBAND && cn.band >= 0 && cn.band < b.bands.size() ? b.bands.get(cn.band) : null;
      if (bd != null) { double bt = Bands.tAt(bd, cn.mx); double[] col = BAND_COLS[bd.c]; double[] up = cn.tilt ? bandUp(bd, cn.mx, cs, sn) : new double[] { sn, -cs }; sideG.add(new Object[] { cn, base, bt, col, up, bd }); if (!(b.squad != null && b.squad.showInside)) { portAnim(b, cn); GfxShip.cannon(dyn, base[0], base[1], shown(cn), cn.type, b.team, null, 1, up[0], up[1], new GfxShip.Bnd(bd, bt, 1)); portAnimOff(); } continue; }      // seen from inside there is no dark port: the carriage shows
      if (cn.ch != 0 && Data.CANNONS[cn.type] != null) { double bt = Data.portSize(Data.CANNONS[cn.type]) + 4; double[] col = BAND_COLS[0], up = { sn, -cs }; sideG.add(new Object[] { cn, base, bt, col, up }); if (!(b.squad != null && b.squad.showInside)) GfxShip.cannon(dyn, base[0], base[1], shown(cn), cn.type, b.team, null, 1, up[0], up[1], new GfxShip.Bnd(bt, col, 1)); continue; }
      
      double[] up = deckUp(b, cn, cs, sn); double sh0 = shown(cn); if (cn.kick > 0) sh0 -= Math.signum(Math.cos(Math.toRadians(sh0))) * cn.kick; GfxShip.RUST = cn.rust; GfxShip.RAIL = cn.rail; GfxShip.CRANE = cn.crane; GfxShip.CKEY = System.identityHashCode(cn) + ":"; GfxShip.SCREW = cn.type == 9 || Data.CANNONS[cn.type].screw ? GfxShip.screwStep(GfxShip.CKEY, !Double.isNaN(cn.want) && Math.abs(cn.aim - cn.want) > 0.05) : 0; GfxShip.cannon(dyn, base[0], base[1], sh0, cn.type, b.team, null, 1, up[0], up[1], null); GfxShip.RUST = 0;
    }
    if (b.squad != null && b.idz != null) { hatches(b, tfm); wheel(b, tfm); }
    if (b.squad != null) CrewDraw.drawSquad(dyn, b.squad, a);
    boolean inside = b.squad != null && b.squad.showInside;
    for (Object[] o : sideG) { Gun cn = (Gun) o[0]; double[] base = (double[]) o[1]; double[] up = (double[]) o[4]; double sh = shown(cn); GfxShip.FULL = inside; portAnim(b, cn); GfxShip.RUST = cn.rust; if (cn.outP < 1 && !inside) GfxShip.LEN = Math.max(0.2, Math.min(1, (cn.outP - 0.25) / 0.75)); GfxShip.cannon(dyn, base[0], base[1], sh, cn.type, b.team, null, 1, up[0], up[1], o.length > 5 ? new GfxShip.Bnd((Band) o[5], (Double) o[2], 2) : new GfxShip.Bnd((Double) o[2], (double[]) o[3], 2)); portAnimOff(); GfxShip.RUST = 0; }
  }

  /** the lid, the half-port boards and the sun of one gun port, from how far the gun is run out: the lid goes up first (0..30%), the gun runs out (25%..100%), the half-boards slot in at the end */
  static void portAnim(Body b, Gun cn) {
    double o = cn.outP; GfxShip.OPENP = Math.max(0, Math.min(1, o / 0.3)); GfxShip.HALFP = Math.max(0, Math.min(1, (o - 0.9) / 0.1));
    Design d = b.design; if (d != null) { double el = Math.toRadians(Math.max(8, Math.min(88, d.lightEl))), az = Math.toRadians(d.lightAz), lz = Math.sin(el); GfxShip.SUNX = -Math.cos(el) * Math.sin(az) / lz; GfxShip.SUNY = Math.cos(el) * Math.cos(az) / lz; } }
  static void portAnimOff() { GfxShip.OPENP = -1; GfxShip.HALFP = 0; GfxShip.STOW = false; }
  /** the ship seen from inside while the captain is below: the hull goes dark and see-through to its decks, beams, walls, furniture, bunks and stairs */
  void cutaway(Body b, Tf tf) {
    List<ExpPart> parts = Inside.silParts(b);
    double[] w0 = tf.at(0, 0), w1 = tf.at(1, 0), w2 = tf.at(0, 1); double[] hm = { w1[0] - w0[0], w1[1] - w0[1], w2[0] - w0[0], w2[1] - w0[1], w0[0], w0[1] };   // the grain follows the hull as it tilts
    if (b.fixed) parts = new java.util.ArrayList<>();      // a fort keeps its stone as it is: only the rooms inside the towers are drawn over it
    for (ExpPart pt : parts) {   // the same planks as the outside, lighter (wallpaper will go over this)
      double[] base = pt.tex >= 0 ? woodAvg(pt.tex, pt.tint) : pt.tint != null ? pt.tint : Data.MATS.get(pt.mat).col;
      if (pt.tex >= 0 && texPoly(dyn, pt.pts, pt.tex, pt.tint, 1.0, 255, hm, tf)) { poly(dyn, pt.pts, c(255, 236, 205), 92, tf); continue; }
      poly(dyn, pt.pts, c((int) Math.min(255, base[0] * 0.62 + 70), (int) Math.min(255, base[1] * 0.62 + 62), (int) Math.min(255, base[2] * 0.62 + 52)), 255, tf);
    }
    cp.Squad vq = b.squad.viewSq(); Design d0 = b.idz, d = vq.nav.d != null ? vq.nav.d : d0; GfxInside.papers(dyn, d.rooms, tf, 255); { java.util.ArrayList<double[]> cp0 = new java.util.ArrayList<>(); for (cp.Crew cw : b.squad.crew) cp0.add(new double[] { cw.x, cw.y }); GfxInside.crewPts = cp0; } GfxInside.interior(dyn, d.decks, d.beams, d.walls, tf, 255, parts, null); GfxInside.crewPts = null; GfxInside.furniture(dyn, d.furn, tf, 255, b.squad.loose); GfxInside.lighting(dyn, d, tf, cp.Squad.DARK, b.squad.loose);
    GfxInside.beds(dyn, d.beds, tf, 255, vq.nav.bedOk, d, b.squad.loose); GfxInside.bells(dyn, d.bells, tf, 255, cp.ShipBell.swing(b)); { cp.World SW = cp.World.S; for (int ci = 0; ci < d0.cranes.size(); ci++) SeaGearDraw.crane(dyn, tf, d0.cranes.get(ci), SeaGearDraw.dir(d0, d0.cranes.get(ci)), b == SW.player ? cp.Salvage.unfold(SW, ci) : 0, 255, 1); for (int bi = 0; bi < d0.boats.size(); bi++) if (b != SW.player || !cp.Salvage.boatOut(SW, bi)) SeaGearDraw.draw(dyn, tf, d0.boats.get(bi), 255, 0, 1); } GfxInside.stairs(dyn, d.stairs, tf, 255, vq.nav.stairOk); GfxInside.gunRopes(dyn, b, tf, b.squad.loose);
    carriages(b, tf);
  }
  /** a gun that is being turned round shows its barrel foreshortened: the barrel's real direction is (cos phi * cos e, up sin e) seen from the side. Returns the angle to draw it at and leaves the length share in GfxShip.LEN */
  static double shown(Gun cn) {
    if (cn.phi <= 0) { GfxShip.LEN = 1; return cn.aim; }
    boolean right = Math.cos(Math.toRadians(cn.aim)) >= 0; double e = Math.toRadians(right ? -cn.aim : 180 + cn.aim), s0 = right ? 1 : -1, dx = s0 * Math.cos(Math.toRadians(cn.phi)) * Math.cos(e), dy = -Math.sin(e);
    GfxShip.LEN = Math.hypot(dx, dy); return Math.toDegrees(Math.atan2(dy, dx));
  }
  /** the carriages of the broadside guns, seen from inside: built from the maths shapes in res/art/carriages.json (Carriage) with the wood and metal textures; the barrel is drawn over them by the guns pass */
  void carriages(Body b, Tf tf) {
    if (!Carriage.has("truck")) return; double[] w0 = tf.at(0, 0), w1 = tf.at(1, 0); double flip = w1[0] - w0[0] >= 0 ? 1 : -1;
    for (Gun cn : b.cannons) {
      if (!cn.alive || cn.band == Design.NOBAND) continue; Data.Cannon t = Data.CANNONS[cn.type]; if (t.sideArt == null) continue;
      double side = (Math.cos(Math.toRadians(cn.aim)) >= 0 ? 1 : -1) * flip * Math.cos(Math.toRadians(cn.phi));      // turning round: the carriage narrows sideways to a sliver and opens out the other way
      Carriage.drawGun(dyn, t, t.len, t.wid, cn.mx, cn.my, side, 0, -1, tf, 255, null);
    }
  }
  /** the top end of every stair that comes out on the weather deck: a slightly raised plank frame marks the opening (it is set in the shipyard with the stair) */
  void hatches(Body b, Tf tf) {
    Nav nav = b.squad.nav; if (!nav.anyTopStair) return;
    for (int i = 0; i < nav.stairHi.length; i++) {
      if (!nav.stairOk[i]) continue; int n = nav.stairHi[i] >= 0 && nav.nodes.get(nav.stairHi[i])[2] == Nav.K_TOP ? nav.stairHi[i] : nav.stairLo[i] >= 0 && nav.nodes.get(nav.stairLo[i])[2] == Nav.K_TOP ? nav.stairLo[i] : -1; if (n < 0) continue;
      double x = nav.nodes.get(n)[0], y = nav.nodes.get(n)[1]; if (!b.squad.solidAt(x, y)) continue;
      double sl = (b.squad.topY(x + 24) - b.squad.topY(x - 24)) / 48;                                      // the frame lies on the deck: every point of it follows the deck's slope
      poly(dyn, new double[][] { { x - 24, y - 4.5 - 24 * sl }, { x + 24, y - 4.5 + 24 * sl }, { x + 26, y + 1 + 26 * sl }, { x - 26, y + 1 - 26 * sl } }, c(112, 78, 48), 255, tf);
      poly(dyn, new double[][] { { x - 24, y - 4.5 - 24 * sl }, { x + 24, y - 4.5 + 24 * sl }, { x + 24, y - 3.2 + 24 * sl }, { x - 24, y - 3.2 - 24 * sl } }, c(176, 134, 84), 255, tf);
      for (int k = -2; k <= 2; k++) line(dyn, x + k * 9, y - 4 + k * 9 * sl, x + k * 9, y + 0.5 + k * 9 * sl, 0.8, c(60, 40, 24), 200, tf);
      poly(dyn, new double[][] { { x - 14, y - 4.5 - 14 * sl }, { x + 14, y - 4.5 + 14 * sl }, { x + 14, y - 3.7 + 14 * sl }, { x - 14, y - 3.7 - 14 * sl } }, c(26, 16, 10), 255, tf);
    }
  }
  /** a side gun's port follows the tilt of its band at that x (the hull's frame, then rotated into the world) */
  double[] bandUp(Band bd, double mx, double cs, double sn) {
    double tx = 20, ty = Bands.yAt(bd, mx + 10) - Bands.yAt(bd, mx - 10), l = Math.hypot(tx, ty); tx /= l; ty /= l; double ux = ty, uy = -tx;
    return new double[] { ux * cs - uy * sn, ux * sn + uy * cs };
  }
  /** the world 'up' of a gun's carriage: a gun standing on a floor (the weather deck, a gun deck, the hull's floor) tilts with that floor's slope, any other gun just follows the hull */
  double[] deckUp(Body b, Gun cn, double cs, double sn) {
    double[] dflt = { sn, -cs }; if (cn.band != Design.NOBAND || b.squad == null) return dflt; Squad q = b.squad; Design d = q.nav.d;
    double best = 30, slope = 0; boolean found = false, f1, f2;
    if (q != null && !q.top.isEmpty()) { double dd = Math.abs(cn.my - q.topY(cn.mx)); if (dd < best) { best = dd; slope = (q.topY(cn.mx + 20) - q.topY(cn.mx - 20)) / 40; found = true; } }
    for (Design.Deck e : d.decks) if (Interior.deckAt(e, cn.mx)) { double dd = Math.abs(cn.my - Interior.dkTop(e, cn.mx)); if (dd < best) { best = dd; slope = (Interior.dkTop(e, Math.min(e.x1, cn.mx + 20)) - Interior.dkTop(e, Math.max(e.x0, cn.mx - 20))) / (Math.min(e.x1, cn.mx + 20) - Math.max(e.x0, cn.mx - 20) + 1e-9); found = true; } }
    double fy = Nav.floorY(d, cn.mx), fa = Nav.floorY(d, cn.mx + 20), fb = Nav.floorY(d, cn.mx - 20);
    if (!Double.isNaN(fy) && Math.abs(cn.my - fy) < best && !Double.isNaN(fa) && !Double.isNaN(fb)) { slope = (fa - fb) / 40; found = true; }
    if (!found) return dflt;
    double l = Math.hypot(1, slope), tx = 1 / l, ty = slope / l, ux = ty, uy = -tx;                          // the floor's tangent in the hull's frame, and its up
    return new double[] { ux * cs - uy * sn, ux * sn + uy * cs };
  }
  /** the ship's wheel at the stern: a small level helm platform (the deck may slope) on legs, a post and a small spoked wheel at the captain's waist that turns with the steering */
  void wheel(Body b, Tf tf) {
    Squad sq = b.squad; if (sq.wheelNode < 0) return; double x = sq.nav.nodes.get(sq.wheelNode)[0], y = sq.helmY, R = 8.5, cy = y - 25; if (!sq.solidAt(x, y) || !sq.solidAt(x - 20, sq.helmDeckL) && !sq.solidAt(x + 20, sq.helmDeckR)) return;   // it breaks away with the deck
    for (int e = -1; e <= 1; e += 2) { double dk = e < 0 ? sq.helmDeckL : sq.helmDeckR; if (dk > y + 3.5) poly(dyn, new double[][] { { x + e * 22 - 2, y + 3.5 }, { x + e * 22 + 2, y + 3.5 }, { x + e * 22 + 2, dk + 1 }, { x + e * 22 - 2, dk + 1 } }, c(86, 60, 38), 255, tf); }
    poly(dyn, new double[][] { { x - 24, y }, { x + 24, y }, { x + 24, y + 3.5 }, { x - 24, y + 3.5 } }, c(112, 78, 48), 255, tf); poly(dyn, new double[][] { { x - 24, y }, { x + 24, y }, { x + 24, y + 1.2 }, { x - 24, y + 1.2 } }, c(176, 134, 84), 255, tf);
    line(dyn, x, y, x, cy + 3, 3, c(78, 54, 34), 255, tf);
    double[][] ring = new double[24][]; for (int i = 0; i < 24; i++) ring[i] = new double[] { x + Math.cos(i * Math.PI / 12) * (R + 1.6), cy + Math.sin(i * Math.PI / 12) * (R + 1.6) }; poly(dyn, ring, c(112, 76, 44), 255, tf);
    double[][] hole = new double[24][]; for (int i = 0; i < 24; i++) hole[i] = new double[] { x + Math.cos(i * Math.PI / 12) * (R - 1.2), cy + Math.sin(i * Math.PI / 12) * (R - 1.2) }; poly(dyn, hole, c(40, 28, 18), 190, tf);
    for (int k = 0; k < 8; k++) { double an = sq.wheelAng + k * Math.PI / 4, ca = Math.cos(an), sa = Math.sin(an); line(dyn, x, cy, x + ca * (R + 0.5), cy + sa * (R + 0.5), 1.4, c(188, 148, 92), 255, tf); line(dyn, x + ca * (R + 0.5), cy + sa * (R + 0.5), x + ca * (R + 4), cy + sa * (R + 4), 1.8, c(150, 112, 68), 255, tf); }
    double[][] hub = new double[12][]; for (int i = 0; i < 12; i++) hub[i] = new double[] { x + Math.cos(i * Math.PI / 6) * 2.4, cy + Math.sin(i * Math.PI / 6) * 2.4 }; poly(dyn, hub, c(214, 170, 66), 255, tf);
  }
}
