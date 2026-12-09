package cp.draw;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.*;

/** The atlas (res/art/atlas, made by tools/pack_atlas.py): the small clamp-mode pictures live together on 1024 x 1024 pages. Batch2 still records pictures by key with their own 0..1 coordinates; at upload time pack() moves
 *  the coordinates into the page and joins neighbouring runs that now share a page, so a crowd of sailors or a shelf of props is one draw call instead of one each. Nothing else in the game knows about it.
 *  No atlas on disk (not made yet): every picture is drawn bare, as before. */
public final class Atlas {
  private Atlas() {}
  public static final class Reg { public String page; public float u0, v0, u1, v1; }
  public static final HashMap<String, Reg> REG = new HashMap<>();
  public static boolean on() { return !REG.isEmpty(); }
  public static void load(String json) {
    JsonValue r = new JsonReader().parse(json); JsonValue pg = r.get("pages"); int n = pg.size; String[] name = new String[n]; int[] w = new int[n], h = new int[n]; int i = 0;
    for (JsonValue p = pg.child; p != null; p = p.next, i++) { name[i] = "atlas:" + p.getString("name"); w[i] = p.getInt("w"); h[i] = p.getInt("h"); Art.tex(name[i], p.getString("file"), w[i], h[i], Art.CLAMP); }
    for (JsonValue g = r.get("regions").child; g != null; g = g.next) {
      Reg q = new Reg(); int pi = g.getInt(0); double x = g.getDouble(1), y = g.getDouble(2), ww = g.getDouble(3), hh = g.getDouble(4);
      q.page = name[pi]; q.u0 = (float) (x / w[pi]); q.u1 = (float) ((x + ww) / w[pi]); q.v0 = (float) (y / h[pi]); q.v1 = (float) ((y + hh) / h[pi]); REG.put(g.name, q);
    }
  }
  /** a batch ready to upload: its vertices with the coordinates moved onto the pages, and its runs joined */
  public static final class Packed { public float[] v = new float[0]; public final ArrayList<Batch2.Run> runs = new ArrayList<>(); public int before, after, outside; public double maxOver; public final HashMap<String, Integer> outKeys = new HashMap<>(); }
  public static void pack(Batch2 b, Packed o) {
    int len = b.n * Batch2.STRIDE; if (o.v.length < len) o.v = new float[len + len / 4]; System.arraycopy(b.v, 0, o.v, 0, len); o.runs.clear(); o.before = 0; o.after = 0; o.outside = 0; o.outKeys.clear(); o.maxOver = 0; Batch2.Run last = null;
    for (Batch2.Run r : b.runs) {
      if (r.count == 0) continue; o.before++; Reg g = REG.get(r.tex); String key = r.tex;
      if (g != null) {
        key = g.page; float du = g.u1 - g.u0, dv = g.v1 - g.v0;
        for (int i = r.first; i < r.first + r.count; i++) { int s = i * Batch2.STRIDE; float u = o.v[s + 2], v = o.v[s + 3]; if (u < 0 || u > 1 || v < 0 || v > 1) { if (u < -1e-4f || u > 1.0001f || v < -1e-4f || v > 1.0001f) o.outside++; o.maxOver = Math.max(o.maxOver, Math.max(Math.max(-u, u - 1), Math.max(-v, v - 1)) * Math.max(Art.tex(r.tex).w, Art.tex(r.tex).h)); o.outKeys.merge(r.tex, 1, Integer::sum); u = u < 0 ? 0 : u > 1 ? 1 : u; v = v < 0 ? 0 : v > 1 ? 1 : v; } o.v[s + 2] = g.u0 + u * du; o.v[s + 3] = g.v0 + v * dv; }
      }
      if (last != null && last.tex.equals(key) && last.first + last.count == r.first && key.charAt(0) != '@') { last.count += r.count; continue; }
      Batch2.Run q = new Batch2.Run(); q.tex = key; q.first = r.first; q.count = r.count; o.runs.add(q); last = q;
    }
    o.after = o.runs.size();
  }
}
