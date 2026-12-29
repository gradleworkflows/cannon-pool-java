package cp.yard;

import java.util.*;

/** Advice on the layers of a ship, from real ship proportions. It never blocks anything: it only tells the player what looks strange.
 *  Level 0 = fine, 1 = a bit off, 2 = a problem. Sizes are in px (26 px = 1 m). */
public final class LayerAdvice {
  private LayerAdvice() {}
  public static final double PX = cp.Data.PX_PER_M;
  public static final double MIN_HAMMOCK = 0.45, MIN_WALK = 0.8, DECK_H = 1.9;
  public static final class Note { public final int level; public final String text; Note(int l, String t) { level = l; text = t; } }
  /** thickness (px) of every layer, whole ship: index = layer index; wall layers get 0. The centre counts both sides. */
  public static double[] thickness(Map<String, Object> d, double wallT) {
    int n = Lay.count(d); double[] t = new double[n]; if (n == 0) return t; List<Integer> in = new ArrayList<>();
    for (int i : Lay.order(d)) in.add(0, i);   // centre first, then outwards
    int wall = n >= 2 ? Lay.outer(d) : -1; in.remove((Integer) wall);
    for (int k = 0; k < in.size(); k++) { int i = in.get(k); double z = Lay.z(d, i);
      double lo = k == 0 ? -1 : (Lay.z(d, in.get(k - 1)) + z) / 2, hi = k + 1 < in.size() ? (z + Lay.z(d, in.get(k + 1))) / 2 : (wall >= 0 ? Lay.z(d, wall) - wallT : z + 4);
      t[i] = k == 0 ? 2 * hi : hi - lo; }
    return t;
  }
  public static List<Note> advise(Map<String, Object> d, double lenPx, double heightPx, double halfBeamPx, double wallT) {
    List<Note> r = new ArrayList<>(); double L = lenPx / PX, H = heightPx / PX, B = 2 * halfBeamPx / PX; if (L < 1 || H < 1 || B < 1) return r;
    if (L / B < 2.8) r.add(new Note(1, String.format(Locale.ROOT, "Short and fat: %.0f m long, %.0f m wide. Real sailing warships are about 3.5 to 4.5 times longer than wide. It will turn fast and sail slowly.", L, B)));
    else if (L / B > 5.5) r.add(new Note(1, String.format(Locale.ROOT, "Very long and thin: %.0f m by %.0f m. Real ships are about 3.5 to 4.5 times longer than wide. It is fast but rolls and breaks easily.", L, B)));
    if (B / H > 3.4) r.add(new Note(1, String.format(Locale.ROOT, "Very wide for its height (%.0f m wide, %.0f m tall). Real hulls are about 2 to 2.6 times wider than deep. It will be slow to roll back up.", B, H)));
    else if (B / H < 1.5) r.add(new Note(1, String.format(Locale.ROOT, "Narrow for its height (%.0f m wide, %.0f m tall). Real hulls are about 2 to 2.6 times wider than deep. It will be top-heavy and can capsize.", B, H)));
    if (!Lay.has(d) || Lay.count(d) < 2) { r.add(new Note(0, String.format(Locale.ROOT, "One layer only. For a %.0f m wide ship about %d layers (incl. the middle) would fit.", B, ideal(B))));  return r; }
    double[] t = thickness(d, wallT); int bad = 0, thin = 0, fat = 0;
    for (int i = 0; i < t.length; i++) { if (Lay.role(d, i).equals(Lay.WALL)) continue; double m = t[i] / PX; String nm = (i == Lay.center(d) ? "The middle layer" : "Layer at z " + Math.round(Lay.z(d, i)));
      if (m < MIN_HAMMOCK) { r.add(new Note(2, String.format(Locale.ROOT, "%s is only %.2f m thick. Too thin: nothing fits.", nm, m))); bad++; }
      else if (m < MIN_WALK) { r.add(new Note(1, String.format(Locale.ROOT, "%s is %.2f m thick. Hammocks only: the crew cannot walk through.", nm, m))); thin++; }
      else if (m > 2.5 * DECK_H + 0.5 && m > 0.8 * H) { r.add(new Note(2, String.format(Locale.ROOT, "%s is %.1f m thick but the ship is only %.1f m tall. Far too thick: add a layer.", nm, m, H))); fat++; }
      else if (m > 2.5 * DECK_H) { r.add(new Note(1, String.format(Locale.ROOT, "%s is %.1f m thick: a bit too thick for a ship %.1f m tall. A real deck is about %.1f m high and the beams carry about %.0f m. Add a layer.", nm, m, H, DECK_H, 2.5 * DECK_H))); fat++; } }
    int have = Lay.total(d, Lay.BASE), want = ideal(B);
    if (have > want + 2) r.add(new Note(1, String.format(Locale.ROOT, "%d base layers is a lot for %.0f m. Every layer adds weight: the ship sits lower and is slower.", have, B)));
    else if (have < want - 2 && fat == 0) r.add(new Note(0, String.format(Locale.ROOT, "%d base layers. About %d would fit this ship.", have, want)));
    if (bad + thin + fat == 0) r.add(new Note(0, "All layers have a good thickness."));
    double wz = Lay.z(d, Lay.outer(d)); if (Math.abs(wz - halfBeamPx) > 0.2 * halfBeamPx) r.add(new Note(1, String.format(Locale.ROOT, "The wall layer is at %.1f m from the middle, but the hull is %.1f m from the middle at its widest. Move the wall layer to the hull.", wz / PX, halfBeamPx / PX)));
    return r;
  }
  /** a good total number of base layers (odd: the middle one plus pairs) for a beam in m: every layer about 3 m, never thinner than a walking layer */
  public static int ideal(double beamM) { int n = (int) Math.round(Math.min(beamM / 3.0, beamM / MIN_WALK)); if (n < 1) n = 1; if (n % 2 == 0) n++; return n; }
}
