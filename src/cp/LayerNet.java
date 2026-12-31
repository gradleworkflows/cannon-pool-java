package cp;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.*;

/** The walkable network of a ship made of depth layers: every layer has its own Nav (its own decks, stairs, walls and beds), and the layer doors join them. A crew member is in one layer at a time; going to another layer means walking to a
 *  door, passing through it (as many men at once as the door has lanes) and walking on in the next layer. Ships without layers give null here and the old single Nav does all the work. */
public final class LayerNet {
  /** a door: node a of layer la joins node b of layer lb (both ways); w metres wide, lanes men abreast */
  public static final class Link { public final int la, a, lb, b, lanes; public final double w, x, y; public double next; public final ArrayList<Crew> q = new ArrayList<>();   /* the men waiting at the door, the first one goes next */ Link(int la, int a, int lb, int b, double w, int lanes, double x, double y) { this.la = la; this.a = a; this.lb = lb; this.b = b; this.w = w; this.lanes = lanes; this.x = x; this.y = y; } }
  public final Design[] lay; public final Nav[] nav; public final int centre; public final ArrayList<Link> links = new ArrayList<>();
  /** the layer's own design; null for the outer planked wall layer (nobody walks there) */
  public Design design(int i) { return lay[i]; }
  public int count() { return lay.length; }

  public static LayerNet of(Design d) { return of(d, null); }
  public static LayerNet of(Design d, Nav centreNav) {
    if (d == null || d.raw == null || !d.raw.has("layers")) return null; int n = 0; for (JsonValue l = d.raw.get("layers").child; l != null; l = l.next) n++; if (n < 2) return null;
    return new LayerNet(d, n, centreNav);
  }
  LayerNet(Design d, int n, Nav cn) {
    lay = new Design[n]; nav = new Nav[n]; int c = 0; double bz = 1e18, mz = -1e18; int outer = 0, k = 0;
    for (JsonValue l = d.raw.get("layers").child; l != null; l = l.next, k++) { double z = Math.abs(l.getDouble("z", 0)); if (z < bz) { bz = z; c = k; } if (z > mz) { mz = z; outer = k; } }
    centre = c;
    for (int i = 0; i < n; i++) { if (i == outer && i != c) continue; lay[i] = i == c ? d : layerDesign(d, i); nav[i] = i == c && cn != null ? cn : new Nav(lay[i]); }
    for (int i = 0; i < n; i++) { if (lay[i] == null) continue;
      for (Design.LDoor L : lay[i].ldoors) { int j = L.to; if (j < 0 || j >= n || lay[j] == null || j == i) continue; int a = nav[i].nearest(L.x, L.y, 26), b = nav[j].nearest(L.x, L.y, 26); if (a < 0 || b < 0) continue; links.add(new Link(i, a, j, b, L.w, L.lanes(), L.x, L.y)); } }
    spreadReach();
  }
  /** a bunk in a lower layer counts when its crew can walk up through the doors to a layer that reaches the weather deck */
  void spreadReach() {
    boolean ch = true; while (ch) { ch = false; for (Link L : links) { if (nav[L.la].reach[L.a] && nav[L.lb].reachFrom(L.b)) ch = true; if (nav[L.lb].reach[L.b] && nav[L.la].reachFrom(L.a)) ch = true; } }
  }
  /** the design as layer i sees it: its own decks, beams, walls, stairs, beds, furniture and doors in place of the centre's */
  static Design layerDesign(Design d, int i) {
    JsonValue root = new JsonReader().parse(d.raw.toJson(JsonWriter.OutputType.json)); JsonValue ls = root.get("layers"); JsonValue lay = ls.get(i); JsonValue it = lay == null ? null : lay.get("items");
    for (String k : new String[] { "decks", "beams", "walls", "beds", "stairs", "furn", "rooms", "anchors", "hdoors", "ldoors" }) { if (root.has(k)) root.remove(k); if (it != null && it.has(k)) { JsonValue v = it.remove(k); root.addChild(k, v); } }
    if (it != null && it.has("blocks")) { if (root.has("blocks")) root.remove("blocks"); root.addChild("blocks", it.remove("blocks")); }
    return Design.from(root);
  }

  /** the cheapest walk from (la, a) to (lb, b) through the layers: the steps as {layer, node} pairs, door crossings included (two steps with different layers in a row); null when there is no way */
  public int[][] route(int la, int a, int lb, int b) {
    if (lay[la] == null || lay[lb] == null) return null; int n = lay.length; int[] off = new int[n + 1]; for (int i = 0; i < n; i++) off[i + 1] = off[i] + (nav[i] == null ? 0 : nav[i].nodes.size()); int T = off[n];
    double[] dist = new double[T]; Arrays.fill(dist, 1e18); int[] prev = new int[T]; Arrays.fill(prev, -1); PriorityQueue<double[]> pq = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0])); int s = off[la] + a, t = off[lb] + b; dist[s] = 0; pq.add(new double[] { 0, s });
    HashMap<Integer, ArrayList<Link>> by = new HashMap<>(); for (Link L : links) { by.computeIfAbsent(off[L.la] + L.a, z -> new ArrayList<>()).add(L); by.computeIfAbsent(off[L.lb] + L.b, z -> new ArrayList<>()).add(L); }
    while (!pq.isEmpty()) { double[] cur = pq.poll(); int u = (int) cur[1]; if (cur[0] > dist[u]) continue; if (u == t) break; int ly = 0; while (off[ly + 1] <= u) ly++; int nd = u - off[ly];
      for (Nav.Edge e : nav[ly].adj.get(nd)) { int v = off[ly] + e.to; double c = dist[u] + e.cost; if (c < dist[v]) { dist[v] = c; prev[v] = u; pq.add(new double[] { c, v }); } }
      ArrayList<Link> ls = by.get(u); if (ls != null) for (Link L : ls) { int v = off[L.la] + L.a == u ? off[L.lb] + L.b : off[L.la] + L.a; double c = dist[u] + 12; if (c < dist[v]) { dist[v] = c; prev[v] = u; pq.add(new double[] { c, v }); } } }
    if (dist[t] >= 1e17) return null; ArrayList<int[]> r = new ArrayList<>(); for (int u = t; u >= 0; u = prev[u]) { int ly = 0; while (off[ly + 1] <= u) ly++; r.add(new int[] { ly, u - off[ly] }); } Collections.reverse(r); return r.toArray(new int[0][]);
  }
  /** the link a step from (la, a) to (lb, b) goes through, or null */
  public Link linkBetween(int la, int a, int lb, int b) { for (Link L : links) if ((L.la == la && L.a == a && L.lb == lb && L.b == b) || (L.lb == la && L.b == a && L.la == lb && L.a == b)) return L; return null; }
}
