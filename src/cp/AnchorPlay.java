package cp;

import cp.draw.AnchorDraw;
import cp.draw.Painter;
import java.util.*;

/** The anchor in the sea: X lets it go (the cable runs out in a few seconds), X again heaves it home (the crew take their time: the heavier the anchor, the longer). Set, it holds the ship as long as the
 *  weather's pull is less than what the flukes can bite; past that it drags and the ship is carried downwind. Only anchors whose cable reaches the bottom count. */
public final class AnchorPlay {
  private AnchorPlay() {}
  public static final int STOWED = 0, LOWERING = 1, SET = 2, HEAVING = 3;
  public static final double LOWER_SEC = 5, REACH = 0.8, DRAG_PX_S = 45;

  public static double depthM(World S) { return S.chartWind ? S.floorM : 30; }
  /** the wind over the ship in m/s: the chart's weather where it feeds the game, else the sea's state */
  public static double windMs(World S) { return S.weather.sim != null ? S.weather.sim.wind : 6 + 3 * S.weather.sev; }
  public static double pull(World S) { return Anchors.pull(windMs(S), S.weather.sev); }
  /** the holding of the anchors that reach the bottom here */
  public static final double BURY_SEC = 40;
  /** the holding of the anchors that reach the bottom here (a mushroom grows from 0.6 to 1.8 of its strength as it digs in) */
  public static double capacity(World S, Body p) { double c = 0, d = depthM(S); for (Design.Anch a : p.design.anchors) { Anchors.Type t = Anchors.of(a.type); if (t.drogue() || t.cableM * REACH < d) continue; c += t.capacityAt(a.size) * (t.buries() ? 0.6 + 1.2 * Math.min(1, S.anchorT / BURY_SEC) : 1); } return c; }
  /** a sea anchor needs no bottom: it drags the water and slows the drift */
  public static boolean drogue(Body p) { for (Design.Anch a : p.design.anchors) if (Anchors.of(a.type).drogue()) return true; return false; }
  public static double kg(Body p) { double k = 0; for (Design.Anch a : p.design.anchors) k += Anchors.of(a.type).kgAt(a.size); return k; }
  public static double heaveSec(Body p) { double hands = p.squad != null && !p.squad.crew.isEmpty() ? p.squad.crew.size() : 2; return Math.min(90, 6 + kg(p) / (25 * hands)); }

  /** the anchor key */
  public static void press(World S, Body p) {
    if (p == null || p.design == null || p.design.anchors.isEmpty()) { S.say("This ship carries no anchor: hang one at the hawse in the shipyard."); return; }
    if (S.anchorSt == STOWED || S.anchorSt == HEAVING) {
      if (capacity(S, p) <= 0 && !drogue(p)) { double best = 0; for (Design.Anch a : p.design.anchors) best = Math.max(best, Anchors.of(a.type).cableM * REACH); S.say(String.format(Locale.ROOT, "The water is too deep for the cable: %.0f m here, the longest cable reaches %.0f m.", depthM(S), best)); return; }
      S.anchorSt = LOWERING; S.anchorDrag = false; S.anchorT = 0; S.say("Letting go the anchor...");
    } else { S.anchorSt = HEAVING; S.say(String.format(Locale.ROOT, "Heaving the anchor home (about %.0f s)...", heaveSec(p) * S.anchorP)); }
  }

  public static void step(World S, Body p, double dt) {
    if (p == null || p.design == null || p.design.anchors.isEmpty()) return; int st = S.anchorSt;
    if (st == LOWERING) { S.anchorP = Math.min(1, S.anchorP + dt / LOWER_SEC); if (S.anchorP >= 1) { S.anchorSt = SET; S.say(String.format(Locale.ROOT, "Anchor set: it holds %.1f against a pull of %.1f", capacity(S, p), pull(S))); } }
    else if (st == HEAVING) { S.anchorP = Math.max(0, S.anchorP - dt / heaveSec(p)); if (S.anchorP <= 0) { S.anchorSt = STOWED; S.anchorDrag = false; S.say("Anchor aweigh."); } }
    if (S.anchorSt != SET) return; S.anchorT += dt;
    double cap = capacity(S, p), pl = pull(S);
    if (cap <= 0 && drogue(p)) { double vt = S.wind.dir * 0.4 * DRAG_PX_S; p.vx += (vt - p.vx) * Math.min(1, dt * 1.2); return; }              // only a sea anchor out: it does not hold, it slows the drift
    if (cap >= pl) { if (S.anchorDrag) { S.anchorDrag = false; S.say("The anchor bites again."); } p.vx += (0 - p.vx) * Math.min(1, dt * 5); }
    else { if (!S.anchorDrag) { S.anchorDrag = true; S.say("The anchor is dragging!"); } double vt = S.wind.dir * (1 - cap / pl) * DRAG_PX_S * (drogue(p) ? 0.4 : 1); p.vx += (vt - p.vx) * Math.min(1, dt * 1.5); }
  }

  /** the anchors of the player's ship: stowed at the hawse, or hanging on the cable down to the bottom */
  public static void draw(Painter dr, World S) {
    Body p = S.player; if (p == null || p.design == null || p.design.anchors.isEmpty() || p.sunk || p.debris) return;
    double depthPx = Math.min(depthM(S), 400) * Data.PX_PER_M;
    for (Design.Anch a : p.design.anchors) {
      double[] w = p.worldOf(a.x, a.y); Anchors.Type t = Anchors.of(a.type);
      if (S.anchorSt == STOWED || S.anchorP <= 0) { AnchorDraw.draw(dr, w[0], w[1], p.ang, a.type, 255, 1, a.size); continue; }
      if (t.drogue()) { double dy = Math.min(depthPx, 18 * Data.PX_PER_M) * S.anchorP; AnchorDraw.cable(dr, w[0], w[1], w[0], w[1] + dy - 0.05 * t.px(), 0.15, 235); AnchorDraw.draw(dr, w[0], w[1] + dy, 0, a.type, 255, 0.85, a.size); continue; }
      boolean reach = t.cableM * REACH >= depthM(S); double k = S.anchorP, floorY = S.surfaceY(w[0]) + depthPx, ay = w[1] + (floorY - w[1]) * k, ax = w[0] - S.wind.dir * 0.35 * depthPx * k * (S.anchorDrag ? 0.5 : 1);
      if (!reach) { ay = w[1] + (t.cableM * REACH * Data.PX_PER_M) * k; }                         // too short: it hangs at the end of its cable and finds no bottom
      AnchorDraw.cable(dr, w[0], w[1], ax, ay - 0.1 * t.px(), S.anchorSt == SET && !S.anchorDrag ? 0.2 : 0.7, 235);
      AnchorDraw.draw(dr, ax, ay, 0, a.type, 255, 0.85, a.size);
    }
  }
}
