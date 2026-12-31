package cp;

import java.util.*;

/** What the storage furniture of a layer holds. Casks, the pantry, the dresser and the sideboard hold food (sailor-days), the apothecary cabinet holds the surgeon's medicines. The cook takes what he cooks from the nearest of them; the pantry is the day's store and is refilled from the casks of the hold by idle hands;
 *  the surgeon takes a dose for every bad wound. The better a piece keeps (Furniture keep), the less of the ship's food spoils. One Stores per squad (layer); the fill at the start comes from the larder of the campaign. */
public final class Stores {
  public static int hauls, meds, noMed;
  public static final int NONE = 0, FOOD = 1, MED = 2;
  final Squad sq; public double[] held = new double[0]; Design dz; public static double fill = -1;     // fill: the share of the food capacity that is full (-1: from the roster, else 0.6)
  public Stores(Squad sq) { this.sq = sq; }
  public static int kind(Furniture.Type t) { if (t == null) return NONE; switch (t.id) { case "cask": case "pantry": case "galley_dresser": case "sideboard": case "buffet_cupboard": return FOOD; case "apothecary": return MED; default: return NONE; } }
  /** the design's furniture list may grow: new pieces start with a share of their capacity */
  void sync() {
    Design d = sq.dz(); if (d == null) return; dz = d; if (held.length == d.furn.size()) return; double[] h = Arrays.copyOf(held, d.furn.size());
    double fr = fill >= 0 ? fill : 0.6; for (int i = held.length; i < h.length; i++) { Furniture.Type t = Furniture.of(d.furn.get(i).t); int k = kind(t); if (k == FOOD) h[i] = t.storage * ("pantry".equals(t.id) ? fr * 0.4 : fr); else if (k == MED) h[i] = t.storage * 0.7; }
    held = h;
  }
  public double cap(int i) { Furniture.Type t = Furniture.of(dz.furn.get(i).t); return t == null ? 0 : t.storage; }
  public double total(int kind) { sync(); double s = 0; if (dz != null) for (int i = 0; i < held.length; i++) if (kind(Furniture.of(dz.furn.get(i).t)) == kind) s += held[i]; return s; }
  public boolean has(int kind) { sync(); if (dz != null) for (int i = 0; i < held.length; i++) if (kind(Furniture.of(dz.furn.get(i).t)) == kind) return true; return false; }
  int node(int i) { Design.Furn f = dz.furn.get(i); int n = sq.nav.nearestWithin(f.x, f.y, Nav.STEP + 2, 6); return n >= 0 && sq.nav.reach[n] ? n : -1; }
  Squad.CookSpot spot(int i, String what, double secs) { int n = node(i); if (n < 0) return null; Squad.CookSpot s = new Squad.CookSpot(); s.node = n; s.furn = i; s.what = what; s.secs = secs; s.fx = dz.furn.get(i).x; return s; }
  /** the nearest piece of this kind with at least `need` in it (the pantry and the dresser first when they are about as near: the day's stores are kept there) */
  public Squad.CookSpot nearest(Crew c, int kind, double need, String what, double secs) {
    sync(); if (dz == null) return null; Squad.CookSpot best = null; double bd = 1e18;
    for (int i = 0; i < held.length; i++) { Furniture.Type t = Furniture.of(dz.furn.get(i).t); if (kind(t) != kind || held[i] < need) continue; Squad.CookSpot s = spot(i, what, secs); if (s == null || sq.comp[s.node] != sq.comp[c.here() < 0 ? s.node : c.here()]) continue;
      double d = Math.abs(s.fx - c.x) + 2 * Math.abs(sq.nav.nodes.get(s.node)[1] - c.y) - ("pantry".equals(t.id) || "galley_dresser".equals(t.id) ? 120 : 0); if (d < bd) { bd = d; best = s; } }
    return best;
  }
  public boolean take(int i, double amt) { sync(); if (i < 0 || i >= held.length || held[i] < amt) return false; held[i] -= amt; return true; }
  /** a medicine dose from the nearest apothecary cabinet that has one; false: none left (or no cabinet) */
  public boolean takeMed() { sync(); if (dz == null) return false; for (int i = 0; i < held.length; i++) if (kind(Furniture.of(dz.furn.get(i).t)) == MED && held[i] >= 1) { held[i] -= 1; meds++; return true; } noMed++; return false; }
  /** pantries / dressers that are low, and a cask that can fill them: {the cask, the pantry} (furniture indices) or null */
  public int[] restock(Crew c) {
    sync(); if (dz == null) return null; int low = -1; double lr = 0.35;
    for (int i = 0; i < held.length; i++) { Furniture.Type t = Furniture.of(dz.furn.get(i).t); if (t == null || !("pantry".equals(t.id) || "galley_dresser".equals(t.id) || "sideboard".equals(t.id) || "buffet_cupboard".equals(t.id))) continue; double r = held[i] / Math.max(1, t.storage); if (r < lr && node(i) >= 0) { lr = r; low = i; } }
    if (low < 0) return null; int src = -1; double best = 0; for (int i = 0; i < held.length; i++) { Furniture.Type t = Furniture.of(dz.furn.get(i).t); if (t == null || !"cask".equals(t.id) || held[i] < 6 || node(i) < 0) continue; if (sq.comp[node(i)] != sq.comp[node(low)]) continue; if (held[i] > best) { best = held[i]; src = i; } }
    return src < 0 ? null : new int[] { src, low };
  }
  /** how well the ship's food keeps: the storage-weighted keep factor of its food furniture (1 = barrels only, lower = better pantries and chests) */
  public static double keepFactor(Design d) { double w = 0, s = 0; for (Design.Furn f : d.furn) { Furniture.Type t = Furniture.of(f.t); if (kind(t) != FOOD) continue; w += t.storage; s += t.storage * t.keep; } return w <= 0 ? 1 : s / w; }
}
