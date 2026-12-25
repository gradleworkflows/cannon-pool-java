package cp.draw;

import cp.Crew;
import cp.Nav;

/** The fencer as a jointed body, in real time (no baked poses): the painted pieces of the figure (head, torso, arm, thigh, boot; the same ones the ragdoll uses) hung on a skeleton with limits.
 *  - the sword hand is where the mouse/AI puts it (Crew.aimDesired); the arm is a two-bone chain with an elbow that bends one way only; the pieces are bent at the elbow and the ankle by skinning (no seam)
 *  - the feet are PLANTED in the world: a foot stays where it was put and the body moves over it; when a foot is too far from where the body wants it, it takes a step (lifted, in an arc)
 *  - the pelvis hangs between the feet at the height the legs allow (two-bone legs, knees forward); the torso leans into a lunge
 *  Everything is smooth: nothing is picked from a list of pictures. Switch off with -Dcp.nopuppet=true. */
public final class FightPuppet {
  private FightPuppet() {}
  static final boolean ON = !Boolean.getBoolean("cp.nopuppet");

  /** per fencer: where the feet stand (world x), and the step in progress */
  /** the game's own time (DuelRing adds each frame's dt), so the body moves the same in a fast test and on a slow machine */ public static double CLOCK, STEPLEN; static boolean fed;
  /** the game calls this once a frame with the frame's time; without it (a mode that forgot to) the body falls back to the wall clock rather than standing frozen */ public static void tick(double dt) { CLOCK += dt; fed = true; }
  public static int STEPS;
  static final class St { double[] aw = new double[2]; boolean awI; double pelW, turnT, fc; boolean fcI; double[] lax = new double[2], lay = new double[2]; boolean lgi; double pfx, pfy; boolean pfi; double hvx, hvy, fvx, fvy, wvv; double[] fw = new double[2], from = new double[2], to = new double[2], t = { -1, -1 }, dur = new double[2]; double lmax = 20, bx, vf, ph, rx, rv, hx, hv, balPrev = 1, balS = 1, agePrev = 9; long last; double lastN, lastC; boolean init; double fx, fy; boolean fi, hInit; double hx0, hy0, wa, pxS, pyS; boolean pI, fe; double ex, ey; }

  static double sm(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
  static double[] pm(double[] W, double[] j, double rot, double sc, double px, double py) { return CrewRig.mul(W, CrewRig.mul(CrewRig.T(j[0], j[1]), CrewRig.mul(CrewRig.R(rot), CrewRig.mul(CrewRig.S(sc, sc), CrewRig.T(-px, -py))))); }
  static double phi(double x, double y) { return Math.atan2(x, -y); }
  static double[] ap(double[] M, double x, double y) { return new double[] { M[0] * x + M[2] * y + M[4], M[1] * x + M[3] * y + M[5] }; }
  /** the blend of two transforms: the rotation (each column's direction) and the size are blended, not the six numbers: the plain blend of two transforms turned a hundred degrees apart collapses into spikes and slivers at a bent elbow */
  static double[] blend(double[] A, double[] B, double t) {
    double[] o = new double[6]; for (int k = 0; k < 2; k++) { double ax = A[2 * k], ay = A[2 * k + 1], bx = B[2 * k], by = B[2 * k + 1], la = Math.hypot(ax, ay), lb = Math.hypot(bx, by), aa = Math.atan2(ay, ax), ab = Math.atan2(by, bx), da = ab - aa; while (da > Math.PI) da -= 2 * Math.PI; while (da < -Math.PI) da += 2 * Math.PI; double l = la + (lb - la) * t, an = aa + da * t; o[2 * k] = l * Math.cos(an); o[2 * k + 1] = l * Math.sin(an); }
    o[4] = A[4] + (B[4] - A[4]) * t; o[5] = A[5] + (B[5] - A[5]) * t; return o; }

  /** one picture drawn as thin rows whose transform goes smoothly from M1 (above) to M2 (below) around the line v = vA, half-width bw (picture px) */
  static void skin(Painter dr, String key, double w, double h, double[] M1, double[] M2, double vA, double bw, CrewRig.Look lk) {
    double[] vs = new double[160]; int n = 0; vs[n++] = 0;
    for (double v = 0; v < h; ) { double st = Math.abs(v - vA) < bw + 3 ? 1 : 6; v = Math.min(h, v + st); vs[n++] = v; if (n >= vs.length - 1) { vs[n - 1] = h; break; } }
    double[][] E = new double[n][]; double[][] F = new double[n][];
    for (int i = 0; i < n; i++) { double[] M = M1 == M2 ? M1 : blend(M1, M2, sm((vs[i] - (vA - bw)) / (2 * bw))); E[i] = ap(M, 0, vs[i]); F[i] = ap(M, w, vs[i]); }
    for (int i = 0; i + 1 < n; i++) {
      double[] A = E[i], B = F[i], C = F[i + 1], D = E[i + 1]; double dv = vs[i + 1] - vs[i]; if (dv <= 0) continue;
      double ma = (B[0] - A[0]) / w, mb = (B[1] - A[1]) / w, mc = (D[0] - A[0]) / dv, md = (D[1] - A[1]) / dv; double[] m = { ma, mb, mc, md, A[0] - mc * vs[i], A[1] - md * vs[i] };
      dr.tex(new double[][] { A, B, C, D }, key, lk.tr, lk.tg, lk.tb, lk.alpha, m);
    }
  }
  static void whole(Painter dr, RagSprite.Piece q, double[] M, CrewRig.Look lk) { dr.tex(new double[][] { ap(M, 0, 0), ap(M, q.w, 0), ap(M, q.w, q.h), ap(M, 0, q.h) }, q.key, lk.tr, lk.tg, lk.tb, lk.alpha, M); }

  /** a two-bone chain from s to the target h (lengths l1, l2; may stretch by `st`); the middle joint bends toward side n (+1 / -1 of the perpendicular). Returns {jx, jy, ex, ey} (middle joint, end) */
  /** an arm: as ik, but the elbow never folds shut. The painted arm is skinned by turning its strips about the elbow, and past about 100 degrees of bend that makes a fan of spokes on the outside of the joint; a hand brought closer than that to its shoulder is held at the closest distance instead */
  /** critically damped follow (the same family as a spring, with a speed limit): returns {position, velocity}. No jump in speed, so no pops */
  static double[] damp(double cur, double tgt, double vel, double st, double maxV, double dt) {
    st = Math.max(1e-3, st); double om = 2 / st, x = om * dt, e = 1 / (1 + x + 0.48 * x * x + 0.235 * x * x * x), ch = cur - tgt, mx = maxV * st; double d = Math.max(-mx, Math.min(mx, ch)), t0 = tgt + (ch - d);
    double tmp = (vel + om * d) * dt; vel = (vel - om * tmp) * e; double o = t0 + (d + tmp) * e; if ((tgt - cur > 0) == (o > tgt)) { o = tgt; vel = (o - tgt) / Math.max(dt, 1e-6); } return new double[] { o, vel }; }
  static double[] ikArm(double sx, double sy, double hx, double hy, double l1, double l2, double st, int side, double fx, double fy) {
    double dmin = Math.sqrt(l1 * l1 + l2 * l2 - 2 * l1 * l2 * Math.cos(Math.toRadians(80))), dx = hx - sx, dy = hy - sy, d = Math.hypot(dx, dy);
    if (d < dmin) { if (d < 1e-3) { dx = fx; dy = fy; d = Math.hypot(dx, dy); } hx = sx + dx / d * dmin; hy = sy + dy / d * dmin; }
    return ik(sx, sy, hx, hy, l1, l2, st, side); }
  /** an arm fitted to the painted sleeve: the skinning turns the strips about the elbow by (bend of the arm minus the bend the picture already has), and past about 100 degrees of that the strips fan out like a feather. A hand that would need more is held farther from its shoulder until the turn is within it */
  static double[] ikArmFit(double sx, double sy, double hx, double hy, double l1, double l2, double st, int side, double fx, double fy, double d0) {
    double dmin = Math.sqrt(l1 * l1 + l2 * l2 - 2 * l1 * l2 * Math.cos(Math.toRadians(80))), top = 0.985 * (l1 + l2), dfit = top;      // the nearest the hand may come to the shoulder: a distance that depends only on the arm and the sleeve, so the hand is pushed out smoothly and never flips between two answers
    for (double d = dmin; d <= top; d += 0.02 * (l1 + l2)) { double[] A = ik(0, 0, d, 0, l1, l2, st, side); double bd = phi(A[2] - A[0], A[3] - A[1]) - phi(A[0], A[1]) - d0; while (bd > Math.PI) bd -= 2 * Math.PI; while (bd < -Math.PI) bd += 2 * Math.PI; if (Math.abs(bd) <= 1.75) { dfit = d; break; } }
    double dx = hx - sx, dy = hy - sy, d = Math.hypot(dx, dy); if (d < dfit) { if (d < 1e-3) { dx = fx; dy = fy; d = Math.hypot(dx, dy); } hx = sx + dx / d * dfit; hy = sy + dy / d * dfit; }
    return ikArm(sx, sy, hx, hy, l1, l2, st, side, fx, fy); }
  static double[] ik(double sx, double sy, double hx, double hy, double l1, double l2, double st, double side) {
    double dx = hx - sx, dy = hy - sy, d = Math.max(1e-6, Math.hypot(dx, dy)); double k = 1; double mx = (l1 + l2) * st; if (d > mx) { hx = sx + dx / d * mx; hy = sy + dy / d * mx; d = mx; }
    double L1 = l1, L2 = l2, lim = (Boolean.getBoolean("cp.oldik") ? 1.0 : 0.985) * (l1 + l2); if (d > lim) { k = d / lim; L1 *= k; L2 *= k; }      // never quite straight: at full stretch the bend (a sqrt of the distance) changes wildly for a hair of movement, and the knee popped
    d = Math.max(d, Math.abs(L1 - L2) + 1e-3); double ux = (hx - sx) / d, uy = (hy - sy) / d, a = (L1 * L1 - L2 * L2 + d * d) / (2 * d), hh = Math.sqrt(Math.max(0, L1 * L1 - a * a));
    double nx = side * -uy, ny = side * ux; return new double[] { sx + ux * a + nx * hh, sy + uy * a + ny * hh, hx, hy, k };
  }

  static boolean draw(Painter dr, double[] W, Crew c, CrewRig.Look lk, CaptainSprite.F f, double big) {
    String id = RagSprite.id(c); if (id == null) return false; RagSprite.Rig r = RagSprite.rigs.get(id); if (r == null) return false;
    double P = Nav.CREW_PX, sc = RagSprite.scale(id), face = c.face >= 0 ? 1 : -1;
    RagSprite.Piece hd = r.p.get("head"), to = r.p.get("torso"), ar = r.p.get("arm"), ta = r.p.get("thigh_a"), tb = r.p.get("thigh_b"), ba = r.p.get("boot_a"), bb = r.p.get("boot_b");
    double[][] lh = r.lay.get("head"), lt = r.lay.get("torso"), an = r.lay.get("armN"), af = r.lay.get("armF"), tn = r.lay.get("thighN"), tf = r.lay.get("thighF"), bn = r.lay.get("bootN"), bf = r.lay.get("bootF");
    if (hd == null || to == null || ar == null || ta == null || tb == null || ba == null || bb == null || lh == null || lt == null || an == null || af == null || tn == null || tf == null || bn == null || bf == null) return false;
    // ---- time
    St s = c.pup instanceof St ? (St) c.pup : null; if (s == null) { s = new St(); c.pup = s; }
    double now = CLOCK, wall = System.nanoTime() / 1e9; double dt = !s.init && s.last == 0 ? 0 : Math.max(0, Math.min(0.05, fed ? now - s.lastC : wall - s.lastN)); if (!(dt >= 0)) dt = 0; s.lastC = now; s.lastN = wall; s.last = 1;
    double base = c.x + c.stX, lsh = c.leanShiftX() * face, lean = Math.max(0, Math.min(1.2, lsh / (0.20 * P)));      // lean: 0 upright .. 1 full lunge; lsh = how far the figure's origin was moved forward
    if (!s.init || Math.abs(base - s.bx) > 3 * P) { s.init = true; s.hInit = s.pI = s.fi = s.fe = false; s.rx = s.rv = s.hx = s.hv = 0; s.hvx = s.hvy = s.fvx = s.fvy = s.wvv = 0; s.t[0] = s.t[1] = -1; s.fw[0] = base + face * 0.14 * P; s.fw[1] = base - face * 0.14 * P; s.bx = base; s.vf = 0; }
    if (dt > 0) { double v = (base - s.bx) / dt * face; s.vf += (v - s.vf) * Math.min(1, dt * 12); } s.bx = base;
    // ---- feet: where the body wants them (forward of the base, in body-forward units), and the steps
    double lead = 0.14 * P + 0.20 * P * lean, rear = -0.14 * P, vl = Math.max(-0.18 * P, Math.min(0.22 * P, s.vf * 0.20)); double[] ideal = { lead + vl, rear + vl * 0.8 }; double maxSep = 1.0 * s.lmax; if (ideal[0] - ideal[1] > 0.92 * maxSep) { double ex = ideal[0] - ideal[1] - 0.92 * maxSep; ideal[0] -= ex * 0.5; ideal[1] += ex * 0.5; }      // the feet never stand further apart than the legs can reach (the splits)
    double T0 = 0.30 * P; double[] thr = { T0, T0 * (1 + 0.9 * lean) };
    for (int k = 0; k < 2; k++) {
      if (s.t[k] >= 0) { s.t[k] += dt / s.dur[k]; if (s.t[k] >= 1) { s.t[k] = -1; s.fw[k] = s.to[k]; } else s.fw[k] = s.from[k] + (s.to[k] - s.from[k]) * sm(s.t[k]); }
    }
    for (int k = 0; k < 2; k++) {
      if (s.t[k] >= 0) continue; double u = (s.fw[k] - base) * face, err = ideal[k] - u; boolean other = s.t[1 - k] >= 0;
      if (Math.abs(err) > thr[k] && (!other || Math.abs(err) > 2.2 * thr[k])) { s.from[k] = s.fw[k]; { double uo = ((s.t[1 - k] >= 0 ? s.to[1 - k] : s.fw[1 - k]) - base) * face, ut = ideal[k] + Math.signum(err) * 0.45 * thr[k]; ut = Math.max(uo - maxSep, Math.min(uo + maxSep, ut)); s.to[k] = base + face * ut; } s.t[k] = 0; STEPS++; STEPLEN += Math.abs(s.to[k] - s.from[k]); s.dur[k] = Math.max(0.14, Math.min(0.30, 0.26 - 0.0015 * Math.abs(s.vf) - 0.04 * lean)); s.dur[k] = Math.max(s.dur[k], Math.min(0.5, Math.abs(s.to[k] - s.from[k]) / (P * (3.6 + 2.0 * lean))));      /* a long step takes longer: a foot has a top speed */ }
    }
    // ---- the body over the feet
    double[] bnS = { (bn[1][0] - tn[1][0]) * sc, (bn[1][1] - tn[1][1]) * sc };
    double thigh = Math.hypot(bnS[0], bnS[1]), ankN = ba.h * 0.745, ankF = bb.h * 0.745, shinA = (ankN - ba.pvy) * sc, shinB = (ankF - bb.pvy) * sc, footH = (ba.h - ankN) * sc * 0.92;
    double[] fl = new double[2]; for (int k = 0; k < 2; k++) fl[k] = (s.fw[k] - base) * face - lsh;      // feet in the figure's space (origin = W)
    CaptainSprite.Ground g = CaptainSprite.groundOf(c);
    double[] fy = new double[2]; for (int k = 0; k < 2; k++) fy[k] = -footH - (s.t[k] >= 0 ? 0.07 * P * Math.sin(Math.PI * s.t[k]) : 0) + (g == null ? 0 : g.off(fl[k]));
    double pxF = 0.40 * fl[0] + 0.60 * fl[1] + 0.10 * P * lean, pxI = 0.40 * ideal[0] + 0.60 * ideal[1] - lsh + 0.10 * P * lean, px = pxI + 0.7 * (pxF - pxI);      // the hips travel with the walker (smooth) and are only pulled a third of the way to the feet, which step in jumps: following the feet alone made the body surge and stall with every step double Lmax = Math.min(thigh + shinA, thigh + shinB); s.lmax = Lmax;
    double Lmax = Math.min(thigh + shinA, thigh + shinB);
    for (int k = 0; k < 2; k++) { double dx = fl[k] - px; if (Math.abs(dx) > 0.82 * Lmax) px = fl[k] - Math.signum(dx) * 0.82 * Lmax; }
    double gy = Math.max(fy[0], fy[1]), gu = c.getT > 0 ? sm(Math.min(1, c.getT / 1.6)) : 0, stand = 0.955 * Lmax * (1 - 0.10 * lean) * (1 - 0.62 * gu), hyMin = -1e9;
    for (int k = 0; k < 2; k++) { double dx = Math.abs(fl[k] - px), Lk = (k == 0 ? shinA : shinB) + thigh, hh = Math.sqrt(Math.max(1e-3, Lk * Lk * 0.972 - dx * dx)); hyMin = Math.max(hyMin, fy[k] - hh); }
    double py = Math.max(gy - stand, hyMin);
    double oxW = c.x + c.stX + c.leanShiftX();      // where the figure's origin is in the world
    if (!s.pI || dt <= 0) { s.pxS = px; s.pyS = py; s.pI = true; s.pelW = oxW + face * s.pxS; }
    else { if (s.fcI && s.fc != face) { s.pxS = face * (s.pelW - oxW); s.turnT = 0.18; }      // he turned about: the body is mirrored, but the hips stay where they were in the world and glide to their new place
      double k = Math.min(1, dt * (s.turnT > 0 ? 12 : 40)); s.turnT = Math.max(0, s.turnT - dt); s.pxS += (px - s.pxS) * k; s.pyS += (py - s.pyS) * k; s.pelW = oxW + face * s.pxS; }
    s.fc = face; s.fcI = true;      // the hips are a heavy part: they follow the feet a hair late, which takes the jitter out
    double[] pel = { s.pxS, s.pyS };
    // ---- torso, head
    { double age = c.sHitAge(), drop = Math.max(0, s.balPrev - c.bal); if (age < s.agePrev - 1e-9 || (age < 0.05 && s.agePrev > 0.2)) { double im = 2.2 + 9 * drop; s.rv += im; s.hv += im * 1.6; } s.agePrev = age; s.balPrev = c.bal;
      int sub = Math.max(1, (int) Math.ceil(dt / 0.008)); double h = dt / sub; for (int q = 0; q < sub; q++) { s.rv += (-240 * s.rx - 15 * s.rv) * h; s.rx += s.rv * h; s.hv += (-150 * s.hx - 9 * s.hv) * h; s.hx += s.hv * h; }
      s.rx = Math.max(-0.45, Math.min(0.45, s.rx)); s.hx = Math.max(-0.7, Math.min(0.7, s.hx)); }      // a blow sets the torso swaying back and the head whipping after it: damped springs, the body gives and returns
    s.balS += (c.bal - s.balS) * Math.min(1, dt * 8); double hitK = Math.min(1, c.sHitAge() / 0.07) * Math.max(0, 1 - c.sHitAge() / 0.35) * 0.5, tl = 0.12 + 0.34 * lean + 1.0 * gu - 0.30 * hitK - 0.9 * s.rx - 0.45 * Math.max(0, 1 - s.balS) * (1 - lean), d1 = Math.hypot(lh[1][0] - lt[1][0], lh[1][1] - lt[1][1]) * sc;
    double[] neck = { pel[0] + Math.sin(tl) * d1, pel[1] - Math.cos(tl) * d1 };
    double torsoRot = phi(neck[0] - pel[0], neck[1] - pel[1]) - phi(lh[1][0] - lt[1][0], lh[1][1] - lt[1][1]); double[] Rt = CrewRig.R(torsoRot);
    double hrx = lh[0][0] + hd.w / 2 - lh[1][0], hry = lh[0][1] + hd.h / 2 - lh[1][1], d0 = Math.hypot(hrx, hry) * sc, ht = tl * 0.45 - 0.10 * lean - 0.35 * hitK - 0.8 * s.hx;
    double[] hc = { neck[0] + Math.sin(ht) * d0, neck[1] - Math.cos(ht) * d0 };
    double[] shN = off(Rt, pel, an[1], lt[1], sc), shF = off(Rt, pel, af[1], lt[1], sc), hpN = off(Rt, pel, tn[1], lt[1], sc), hpF = off(Rt, pel, tf[1], lt[1], sc);
    // ---- the arms
    double[] ad = c.flailWeapon() ? c.flailAim() : c.aimDesired(); ad = new double[] { ad[0] - s.rx * 0.22 * P, ad[1], ad.length > 2 ? ad[2] : 0 }; double wang = Double.isNaN(lk.wangDeg) ? f.wang : lk.wangDeg;
    { double want = wang0(lk, f); if (!s.hInit) { s.hx0 = ad[0]; s.hy0 = ad[1]; s.wa = want; s.hInit = true; } else {
        double[] qx = damp(s.hx0, ad[0], s.hvx, 0.045, 14 * P, dt), qy = damp(s.hy0, ad[1], s.hvy, 0.045, 14 * P, dt); s.hx0 = qx[0]; s.hvx = qx[1]; s.hy0 = qy[0]; s.hvy = qy[1];      // the hand follows like a real arm: it speeds up and slows down smoothly, with a top speed
        double da = want - s.wa; while (da > 180) da -= 360; while (da < -180) da += 360; double[] qa = damp(0, da, s.wvv, 0.05, Math.toDegrees(30), dt); s.wa += qa[0]; s.wvv = qa[1]; }
      ad = new double[] { s.hx0, s.hy0, ad[2] }; wang = s.wa; }      // the hand and the blade turn at a speed a real arm could: a sudden change of the aim (a hit, a block) is followed, not jumped to
    double[] armS = { ar.pvx, ar.pvy }, elP = { ar.pvx - 2, 0.59 * ar.h }, hdP = r.hand; double l1p = Math.hypot(elP[0] - armS[0], elP[1] - armS[1]), l2p = Math.hypot(hdP[0] - elP[0], hdP[1] - elP[1]);
    { double reach = (l1p + l2p) * sc, dx = ad[0] - shN[0], dy = ad[1] - shN[1], dd = Math.hypot(dx, dy), ext = Math.min(1, c.swLean * 2.5 + (c.lungeT > 0 ? 0.6 : 0)), lim = reach * (0.88 + 0.12 * ext);
      if (dd > lim) { ad = new double[] { shN[0] + dx / dd * lim, shN[1] + dy / dd * lim, ad[2] }; } }      // a relaxed fencing arm keeps its elbow bent; it straightens only in the blow
    double armD0 = phi(hdP[0] - elP[0], hdP[1] - elP[1]) - phi(elP[0] - armS[0], elP[1] - armS[1]);
    double[] A1 = ikArmFit(shN[0], shN[1], ad[0], ad[1], l1p * sc, l2p * sc, 1.12, 1, 1, 0.3, armD0); A1 = fold(A1, shN[0], shN[1], A1[2], A1[3], l1p * sc, l2p * sc, P);
    double[] hand = { A1[2], A1[3] };
    double wr = Math.toRadians(wang), bx = Math.sin(wr), by = Math.cos(wr); boolean two = lk.main != null && lk.main.hands == 2;
    double g2 = two && lk.main.gripB > 0 ? (lk.main.gripB - lk.main.gripA) * lk.main.lenPx() : -0.11 * P; double[] rest = two ? new double[] { hand[0] + bx * g2, hand[1] + by * g2 } : new double[] { shF[0] - 0.24 * (l1p + l2p) * sc - 0.05 * P * lean - s.rx * 0.5 * P, shF[1] + 0.50 * (l1p + l2p) * sc + 0.04 * P * lean };      // the rear hand rests back and low, well away from the shoulder: close to it the elbow of a two-bone arm swings about wildly for a small move
    double[][] fsx = c.fists(); double[] ft = fsx.length > 0 ? new double[] { fsx[0][0], fsx[0][1] } : rest;      // the free hand goes where the game puts it: raised in the guard, or on the second grip of a two-hander
    { double l1s = l1p * sc, l2s = l2p * sc, dmF = 1.06 * Math.sqrt(l1s * l1s + l2s * l2s - 2 * l1s * l2s * Math.cos(Math.toRadians(80)));      // the free hand is followed in the shoulder's frame (a shift of the body carries it along) and is kept out of the shoulder's dead zone before it is smoothed
      double ox = ft[0] - shF[0], oy = ft[1] - shF[1], od = Math.hypot(ox, oy); if (od < dmF) { double ux = od > 1e-3 ? ox / od : 0.5, uy = od > 1e-3 ? oy / od : 0.85; if (od <= 1e-3) { double un = Math.hypot(ux, uy); ux /= un; uy /= un; } ox = ux * dmF; oy = uy * dmF; }
      if (!s.fi) { s.fx = ox; s.fy = oy; s.fvx = s.fvy = 0; s.fi = true; } else { double[] qx = damp(s.fx, ox, s.fvx, 0.08, 9 * P, dt), qy = damp(s.fy, oy, s.fvy, 0.08, 9 * P, dt); s.fx = qx[0]; s.fvx = qx[1]; s.fy = qy[0]; s.fvy = qy[1]; }
      ft = new double[] { shF[0] + s.fx, shF[1] + s.fy }; }
    double[] A2 = ikArmFit(shF[0], shF[1], ft[0], ft[1], l1p * sc, l2p * sc, 1.12, 1, 0.3, 1, armD0), A2b = ikArmFit(shF[0], shF[1], ft[0], ft[1], l1p * sc, l2p * sc, 1.12, -1, 0.3, 1, armD0);
    { double qx = shF[0] - 0.10 * P, qy = shF[1] + 0.9 * l1p * sc; double sa = Math.hypot(A2[0] - qx, A2[1] - qy), sb = Math.hypot(A2b[0] - qx, A2b[1] - qy); if (s.fe) { sa = Math.hypot(A2[0] - s.ex, A2[1] - s.ey) + 0.25 * sa; sb = Math.hypot(A2b[0] - s.ex, A2b[1] - s.ey) + 0.25 * sb; } if (sb < sa) A2 = A2b; if (Boolean.getBoolean("cp.dbgfe") && s.fe && Math.hypot(A2[0] - s.ex, A2[1] - s.ey) > 6) System.err.println("FE sh " + (int) shF[0] + "," + (int) shF[1] + " ft " + (int) ft[0] + "," + (int) ft[1] + " l " + (int) (l1p * sc) + " " + (int) (l2p * sc) + " A2 " + (int) A2[0] + "," + (int) A2[1] + " A2b " + (int) A2b[0] + "," + (int) A2b[1] + " prev " + (int) s.ex + "," + (int) s.ey + " dt " + dt + " two " + two); A2 = fold(A2, shF[0], shF[1], A2[2], A2[3], l1p * sc, l2p * sc, P); s.ex = A2[0]; s.ey = A2[1]; s.fe = true; }      // the rear elbow hangs down: of the two ways to bend the arm he takes the one nearer a point below the shoulder, so it does not flip over when the hand passes the shoulder
    // ---- legs
    double[][] L = new double[2][];
    if (s.turnT > 0) { double m = -1 + 2 * sm(Math.max(0, Math.min(1, 1 - s.turnT / 0.18))); hpN[0] = pel[0] + (hpN[0] - pel[0]) * m; hpF[0] = pel[0] + (hpF[0] - pel[0]) * m; }      // after a turn about the mirrored hips would hop across the pelvis and drag the knees: they start where they were in the world and slide round
    double kneeSide = -1; if (s.turnT > 0) kneeSide = 1 - 2 * sm(Math.max(0, Math.min(1, 1 - s.turnT / 0.18)));      // the knees swing round with the turn instead of flipping to the other side of the leg
    L[0] = ik(hpN[0], hpN[1], fl[0], fy[0], thigh, shinA, 1.0, kneeSide); L[1] = ik((hpF[0]), hpF[1], fl[1], fy[1], thigh, shinB, 1.0, kneeSide);
    if (!fin(hc) || !fin(neck) || !fin(pel) || !fin(A1) || !fin(A2) || !fin(L[0]) || !fin(L[1]) || !fin(ad) || !(sc > 0)) { c.pup = null; c.pupPts = null; return false; }      // a bad number anywhere (a degenerate pose): drop the body's memory and let the baked pose draw this frame, rather than a garbled picture
    { double fs = (ba.h - 6 - ankN) * sc; c.pupPts = new double[][] { hc, neck, pel, { A1[0], A1[1] }, { A1[2], A1[3] }, { A2[0], A2[1] }, { A2[2], A2[3] }, { L[0][0], L[0][1] }, { L[0][2], L[0][3] + fs }, { L[1][0], L[1][1] }, { L[1][2], L[1][3] + fs } }; c.pupOx = base + face * lsh + 0 * 0; c.pupOx = c.x + c.stX + c.leanShiftX(); c.pupOy = c.y; c.pupT = System.nanoTime(); c.pupFc = c.face >= 0 ? 1 : -1; }
    // ---- draw: far arm, far leg, near leg, torso, head, near arm
    arm(dr, W, ar, A2, shF, armS, elP, hdP, sc, lk); Wounds.draw(dr, W, c, c.pupPts, lk.alpha, 0x30);
    leg(dr, W, r, tb, bb, "thigh_b", hpF, L[1], tf, bf, ankF, sc, lk, s.t[1], fl[1]); Wounds.draw(dr, W, c, c.pupPts, lk.alpha, 0x300);
    leg(dr, W, r, ta, ba, "thigh_a", hpN, L[0], tn, bn, ankN, sc, lk, s.t[0], fl[0]); Wounds.draw(dr, W, c, c.pupPts, lk.alpha, 0xC0);
    whole(dr, to, pm(W, pel, torsoRot, sc, lt[1][0] - lt[0][0], lt[1][1] - lt[0][1]), lk); Wounds.draw(dr, W, c, c.pupPts, lk.alpha, 0x2);
    double hrot = phi(hc[0] - neck[0], hc[1] - neck[1]) - phi(hrx, hry); whole(dr, hd, pm(W, neck, hrot, sc, lh[1][0] - lh[0][0], lh[1][1] - lh[0][1]), lk);
    double[] hdat = (lk.hat != 0 || lk.beard != 0) && lk.charId >= 0 ? CaptainSprite.heads.get(f.key) : null;
    if (hdat != null) { double fs = Nav.CREW_PX * big / CaptainSprite.height, gx = (hdat[2] + hdat[3]) / 2, gyy = (hdat[1] + hdat[4]) / 2; double[] M = CrewRig.mul(W, CrewRig.mul(CrewRig.T(hc[0], hc[1]), CrewRig.mul(CrewRig.R(hrot), CrewRig.mul(CrewRig.S(fs, fs), CrewRig.T(-gx, -gyy))))); Gear.draw(dr, M, hdat, lk, lk.alpha); }
    Wounds.draw(dr, W, c, c.pupPts, lk.alpha, 0x1); arm(dr, W, ar, A1, shN, armS, elP, hdP, sc, lk); Wounds.draw(dr, W, c, c.pupPts, lk.alpha, 0xC);
    lk.handOut = hand; lk.anchor = -1; if (lk.main != null) CrewRig.weapon(dr, W, hand, wr, 0, lk);
    if (!two && lk.off != null && c.guardT > 0.3) { double ox = A2[2] - A2[0], oy = A2[3] - A2[1]; CrewRig.weapon(dr, W, new double[] { A2[2], A2[3] }, Math.atan2(ox, oy) + 0.0, 1, lk); }      // the dagger or buckler in the raised free hand
    c.pupDrew = true; return true;
  }
  /** a folded arm (the hand close to its own shoulder) has no well-defined elbow: the two-bone solution flips about for a hair of movement. Near the shoulder the elbow is eased onto a fixed place (hanging below it) and joins the real solution as the hand moves out */
  static double[] fold(double[] A, double sx, double sy, double hx, double hy, double l1, double l2, double P) {
    double R = l1 + l2, d = Math.hypot(hx - sx, hy - sy), w = Math.max(0, Math.min(1, (d - 0.12 * R) / (0.22 * R))); w = w * w * (3 - 2 * w); if (w >= 1) return A;
    double ex = sx - 0.12 * l1, ey = sy + 0.99 * l1; double n = Math.max(1e-6, Math.hypot(ex - sx, ey - sy)); ex = sx + (ex - sx) / n * l1; ey = sy + (ey - sy) / n * l1;
    return new double[] { ex + (A[0] - ex) * w, ey + (A[1] - ey) * w, A[2], A[3], A[4] };
  }
  static double wang0(CrewRig.Look lk, CaptainSprite.F f) { return Double.isNaN(lk.wangDeg) ? f.wang : lk.wangDeg; }
  static boolean fin(double[] a) { for (double v : a) if (Double.isNaN(v) || Double.isInfinite(v)) return false; return true; }
  static double[] off(double[] Rt, double[] pel, double[] pv, double[] tpv, double sc) { double[] o = CrewRig.ap(Rt, (pv[0] - tpv[0]) * sc, (pv[1] - tpv[1]) * sc); return new double[] { pel[0] + o[0], pel[1] + o[1] }; }

  /** the arm: upper part turned about the shoulder, forearm and hand about the elbow, the two skinned together at the elbow */
  static void arm(Painter dr, double[] W, RagSprite.Piece ar, double[] A, double[] sh, double[] armS, double[] elP, double[] hdP, double sc, CrewRig.Look lk) {
    double k = A[4], s2 = sc * k, ex = A[0], ey = A[1];
    double r1 = phi(ex - sh[0], ey - sh[1]) - phi(elP[0] - armS[0], elP[1] - armS[1]), r2 = phi(A[2] - ex, A[3] - ey) - phi(hdP[0] - elP[0], hdP[1] - elP[1]);
    if (Boolean.getBoolean("cp.dbgarm")) { double bd = r2 - r1; while (bd > Math.PI) bd -= 2 * Math.PI; while (bd < -Math.PI) bd += 2 * Math.PI; if (Math.abs(bd) > 1.9 || k > 1.2 || Double.isNaN(bd)) System.err.println("ARM bend " + Math.toDegrees(bd) + " k " + k + " sh " + (int) sh[0] + "," + (int) sh[1] + " el " + (int) ex + "," + (int) ey + " hand " + (int) A[2] + "," + (int) A[3]); }
    double[] M1 = pm(W, sh, r1, s2, armS[0], armS[1]), M2 = pm(W, new double[] { ex, ey }, r2, s2, elP[0], elP[1]); skin(dr, ar.key, ar.w, ar.h, M1, M2, elP[1] + 2, 17, lk);
  }
  /** a leg: the thigh from the hip to the knee, the boot's leg from the knee to the ankle and its foot kept flat on the ground (it tips only while it is lifted) */
  static void leg(Painter dr, double[] W, RagSprite.Rig r, RagSprite.Piece th, RagSprite.Piece bo, String thn, double[] hip, double[] L, double[][] tl, double[][] bl, double ankP, double sc, CrewRig.Look lk, double t, double footX) {
    double[] knee = { L[0], L[1] }, ank = { L[2], L[3] };
    double rt = phi(knee[0] - hip[0], knee[1] - hip[1]) - phi(bl[1][0] - tl[1][0], bl[1][1] - tl[1][1]); whole(dr, th, pm(W, hip, rt, sc, th.pvx, th.pvy), lk);
    double rs = phi(ank[0] - knee[0], ank[1] - knee[1]) - phi(0, 1), psi = t >= 0 ? 0.42 * Math.sin(Math.PI * t) * (1 - 2 * t) : 0;
    double[] M1 = pm(W, knee, rs, sc, bo.pvx, bo.pvy), M2 = pm(W, ank, psi, sc, bo.pvx, ankP); skin(dr, bo.key, bo.w, bo.h, M1, M2, ankP, 6, lk);
  }
}
