package cp.draw;

import cp.*;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonReader;
import java.util.*;

/** The side-view crew as a ragdoll: the same cut-out pieces the walking and fighting frames are baked from (head, torso, arm, thigh, boot; res/art/ragparts.json), hung on the points of the physical skeleton.
 *  The pieces face right (+x forward); the figure matrix mirrors them. The pieces are at twice the resolution of the baked frames. */
public final class RagSprite {
  private RagSprite() {}
  static final class Piece { String key; double w, h, pvx, pvy; }
  static final class Rig { final Map<String, Piece> p = new HashMap<>(); double[] hand; Map<String, double[][]> lay = new HashMap<>(); double h; }
  static final Map<String, Rig> rigs = new HashMap<>(); static boolean tried;
  static synchronized boolean ready() {
    if (!tried) { tried = true;
      try { JsonValue j = new JsonReader().parse(Art.text("ragparts.json"));
        for (JsonValue ch = j.child; ch != null; ch = ch.next) { Rig r = new Rig(); r.hand = ch.get("hand").asDoubleArray();
          for (JsonValue it = ch.get("parts").child; it != null; it = it.next) { Piece q = new Piece(); q.key = "rag:" + ch.name + "/" + it.name; q.w = it.getDouble("w"); q.h = it.getDouble("h"); q.pvx = it.getDouble("pvx"); q.pvy = it.getDouble("pvy"); r.p.put(it.name, q); }
          for (JsonValue it = ch.get("layout").child; it != null; it = it.next) { double[] pos = it.get("pos").asDoubleArray(), pv = it.get("pv").asDoubleArray(); r.lay.put(it.name, new double[][] { pos, pv }); }
          rigs.put(ch.name, r); }
      } catch (RuntimeException e) { rigs.clear(); } }
    return !rigs.isEmpty();
  }
  /** which rig a sailor is drawn from: the captain "cap", else one of the character rigs (the same choice as the baked frames) */
  public static String id(Crew c) { return id(c.fig, c.isCap()); }
  public static String id(int fig, boolean cap) {
    if (!ready()) return null; if (cap) return rigs.containsKey("cap") ? "cap" : null;
    List<String> ids = CaptainSprite.charIdsList(); if (ids.isEmpty()) return null; String k = ids.get(Math.floorMod(fig, ids.size())); return rigs.containsKey(k) ? k : null;
  }
  /** px of the screen per px of the piece pictures */
  static double scale(String id) { return Nav.CREW_PX * ("cap".equals(id) ? 1.12 : 1.0) / 334.0; }
  /** the bones in screen px: {head (neck to the middle of the head), torso, upper arm, forearm, thigh, shin} */
  public static double[] dims(String id) {
    Rig r = rigs.get(id); if (r == null) return null; double s = scale(id); double[][] lh = r.lay.get("head"), lt = r.lay.get("torso"), la = r.lay.get("armN"), tn = r.lay.get("thighN"), bn = r.lay.get("bootN"); Piece hd = r.p.get("head"), bo = r.p.get("boot_a");
    double hc = Math.hypot(lh[0][0] + hd.w / 2 - lh[1][0], lh[0][1] + hd.h / 2 - lh[1][1]), torso = Math.hypot(lh[1][0] - lt[1][0], lh[1][1] - lt[1][1]);
    double arm = Math.hypot(la[0][0] + r.hand[0] - la[1][0], la[0][1] + r.hand[1] - la[1][1]), thigh = Math.hypot(bn[1][0] - tn[1][0], bn[1][1] - tn[1][1]), shin = bo.h - bo.pvy - 6;
    return new double[] { hc * s, torso * s, arm * s / 2, arm * s / 2, thigh * s, shin * s };
  }
  static double phi(double x, double y) { return Math.atan2(x, -y); }
  /** a piece hung on `joint` (char space), turned so its rest direction (rx, ry) (picture px, from the pivot) points to `to` */
  static void piece(Painter dr, double[] W, Rig r, String id, String name, double[] joint, double[] to, double rx, double ry, double sc, CrewRig.Look lk, double extra) {
    Piece q = r.p.get(name); if (q == null) return; double rot = phi(to[0] - joint[0], to[1] - joint[1]) - phi(rx, ry) + extra;
    double[] M = CrewRig.mul(W, CrewRig.mul(CrewRig.T(joint[0], joint[1]), CrewRig.mul(CrewRig.R(rot), CrewRig.mul(CrewRig.S(sc, sc), CrewRig.T(-q.pvx, -q.pvy)))));
    double[][] P = { CrewRig.ap(M, 0, 0), CrewRig.ap(M, q.w, 0), CrewRig.ap(M, q.w, q.h), CrewRig.ap(M, 0, q.h) }; dr.tex(P, q.key, lk.tr, lk.tg, lk.tb, lk.alpha, M);
  }
  /** draws the ragdoll; F = the ship's frame (CrewDraw.frame). False when there are no pieces (the puppet draws it). */
  public static boolean draw(Painter dr, double[] F, Ragdoll rg, String id, CrewRig.Look lk) {
    if (id == null || !ready()) return false; Rig r = rigs.get(id); if (r == null) return false; double sc = scale(id);
    double[] W = CrewRig.mul(F, CrewRig.mul(CrewRig.T(rg.px(), rg.py()), CrewRig.S(rg.face, 1)));
    double[][] P = new double[CrewRig.NP][2]; for (int i = 0; i < CrewRig.NP; i++) { P[i][0] = rg.face * (rg.x[i] - rg.px()); P[i][1] = rg.y[i] - rg.py(); }
    double[][] lh = r.lay.get("head"), lt = r.lay.get("torso"), an = r.lay.get("armN"), af = r.lay.get("armF"), tn = r.lay.get("thighN"), tf = r.lay.get("thighF"), bn = r.lay.get("bootN"), bf = r.lay.get("bootF");
    double[] pel = P[CrewRig.P_PEL], neck = P[CrewRig.P_NECK];
    // the torso frame: the offsets of the shoulders and hips from the pelvis turn with the torso
    double tr = phi(neck[0] - pel[0], neck[1] - pel[1]) - phi(lh[1][0] - lt[1][0], lh[1][1] - lt[1][1]); double[] Rt = CrewRig.R(tr);
    double[] shN = off(Rt, pel, an[1], lt[1], sc), shF = off(Rt, pel, af[1], lt[1], sc), hpN = off(Rt, pel, tn[1], lt[1], sc), hpF = off(Rt, pel, tf[1], lt[1], sc);
    Piece hd = r.p.get("head"); double hrx = lh[0][0] + hd.w / 2 - lh[1][0], hry = lh[0][1] + hd.h / 2 - lh[1][1];
    Piece ar = r.p.get("arm"); double arx = r.hand[0] - ar.pvx, ary = r.hand[1] - ar.pvy;
    double[] thN = P[CrewRig.P_KNA], thF = P[CrewRig.P_KNB], ftN = P[CrewRig.P_FTA], ftF = P[CrewRig.P_FTB], hnN = P[CrewRig.P_HNA], hnF = P[CrewRig.P_HNB];
    // the far arm and leg first, then the near leg, the torso, the head, the near arm
    piece(dr, W, r, id, "arm", shF, hnF, arx, ary, sc, lk, 0);
    piece(dr, W, r, id, "thigh_b", hpF, thF, bf[1][0] - tf[1][0], bf[1][1] - tf[1][1], sc, lk, 0); piece(dr, W, r, id, "boot_b", thF, ftF, 0, 1, sc, lk, 0);
    piece(dr, W, r, id, "thigh_a", hpN, thN, bn[1][0] - tn[1][0], bn[1][1] - tn[1][1], sc, lk, 0); piece(dr, W, r, id, "boot_a", thN, ftN, 0, 1, sc, lk, 0);
    piece(dr, W, r, id, "torso", pel, neck, lh[1][0] - lt[1][0], lh[1][1] - lt[1][1], sc, lk, 0);
    piece(dr, W, r, id, "head", neck, P[CrewRig.P_HEAD], hrx, hry, sc, lk, 0);
    piece(dr, W, r, id, "arm", shN, hnN, arx, ary, sc, lk, 0);
    return true;
  }
  static double[] off(double[] Rt, double[] pel, double[] pv, double[] tpv, double sc) { double[] o = CrewRig.ap(Rt, (pv[0] - tpv[0]) * sc, (pv[1] - tpv[1]) * sc); return new double[] { pel[0] + o[0], pel[1] + o[1] }; }
}
