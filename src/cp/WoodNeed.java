package cp;

import cp.yard.Analysis;
import java.util.*;

/** The rarest woods (Timbers.isUltra) are not stocked by any yard: the player buys them by the kilo at a few dangerous ports (or one day harvests them) and they lie in the hold like metal does,
 *  under the id "rw:" + the wood's slug. A design needs as many kilos of such a wood as its parts weigh (the game's mass unit is 100 tons). */
public final class WoodNeed {
  private WoodNeed() {}
  public static String id(Timbers.Timber t) { return "rw:" + t.name.toLowerCase().replaceAll("[^a-z]+", "-").replaceAll("^-|-$", ""); }
  public static double held(Timbers.Timber t) { return Roster.R == null ? 0 : Roster.R.metalOf(id(t)); }
  public static final double KG_PER_MASS = 1e5;
  /** wood number -> kilos this design needs of each rare wood it uses */
  public static Map<Integer, Double> of(Design d) {
    TreeMap<Integer, Double> r = new TreeMap<>(); double tm = Body.thickMass(d.hullThick());
    for (Block bl : d.blocks) if ("oak".equals(bl.mat) && Timbers.isUltra(bl.wood)) add(r, bl.wood, Math.abs(Geo.polyArea(bl.pts)) * Data.A2M * Timbers.structOf(bl.wood).dens * tm);
    for (Design.Deck D : d.decks) if (Timbers.isUltra(D.w)) add(r, D.w, Interior.deckArea(D) * Data.A2M * Timbers.structOf(D.w).dens);
    for (Design.Beam B : d.beams) if (Timbers.isUltra(B.w)) add(r, B.w, Interior.beamArea(B) * Data.A2M * Timbers.structOf(B.w).dens);
    for (Design.Wall W : d.walls) if (Timbers.isUltra(W.w)) add(r, W.w, W.len() * W.t * Data.A2M * Timbers.structOf(W.w).dens);
    for (Design.Stair S : d.stairs) if (Timbers.isUltra(S.w)) add(r, S.w, S.len() * 9 * Data.A2M * Timbers.structOf(S.w).dens);
    for (Mast k : d.masts) if (Timbers.isUltra(k.wood)) add(r, k.wood, Sails.mastMass(k));
    return r;
  }
  static void add(Map<Integer, Double> r, int w, double massUnits) { r.merge(w, massUnits * KG_PER_MASS, Double::sum); }
  /** null when the hold has enough of every rare wood the design uses, else what is short */
  public static String shortWhy(Design d) {
    StringBuilder sb = new StringBuilder();
    for (Map.Entry<Integer, Double> e : of(d).entrySet()) { Timbers.Timber t = Timbers.structOf(e.getKey()); double h = held(t); if (h + 1e-9 < e.getValue()) sb.append(sb.length() > 0 ? "; " : "").append(String.format(Locale.ROOT, "%s needs %.1f kg, the hold has %.1f", t.name, e.getValue(), h)); }
    return sb.length() == 0 ? null : sb.toString();
  }
  public static String need(Design d) {
    StringBuilder sb = new StringBuilder(); for (Map.Entry<Integer, Double> e : of(d).entrySet()) { Timbers.Timber t = Timbers.structOf(e.getKey()); sb.append(String.format(Locale.ROOT, "%s %.1f kg (hold %.1f)  ", t.name, e.getValue(), held(t))); }
    return sb.toString().trim();
  }
}
