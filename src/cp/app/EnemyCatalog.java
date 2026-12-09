package cp.app;

import cp.yard.Js;
import java.util.*;

/** The enemy ship types of the fort battle (res/art/enemies.json): a card with a name, class, era, a picture and a short history. The ships themselves are resolved by the application from `source`. */
public final class EnemyCatalog {
  private EnemyCatalog() {}
  public static final class Card { public String id, name, kind, era, source, history, image; public double w, h; }
  public static List<Card> load() {
    ArrayList<Card> r = new ArrayList<>();
    try {
      Map<String, Object> m = Js.O(Js.parse(cp.draw.Art.text("enemies.json"))); List<Object> L = Js.L(m.get("cards")); if (L == null) return r;
      for (Object o : L) { Map<String, Object> k = Js.O(o); if (k == null) continue; Card c = new Card(); c.id = s(k, "id"); c.name = s(k, "name"); c.kind = s(k, "class"); c.era = s(k, "era"); c.source = s(k, "source"); c.history = s(k, "history"); c.image = k.get("image") == null ? null : s(k, "image"); c.w = Js.n(k.get("w"), 0); c.h = Js.n(k.get("h"), 0); if (c.image != null && c.w > 0 && c.h > 0) cp.draw.Art.tex("enemy:" + c.id, "enemies/" + c.image, c.w, c.h, cp.draw.Art.CLAMP); if (!c.id.isEmpty() && !c.source.isEmpty()) r.add(c); }
    } catch (RuntimeException e) { /* no catalog: the picker is empty */ }
    return r;
  }
  static String s(Map<String, Object> k, String key) { Object v = k.get(key); return v == null ? "" : String.valueOf(v); }
  /** a text wrapped to a width (the font's own measure) */
  public static List<String> wrap(String text, double size, double width) {
    ArrayList<String> out = new ArrayList<>(); StringBuilder line = new StringBuilder();
    for (String w : text.split("\\s+")) { String t = line.length() == 0 ? w : line + " " + w; if (Ui.textWidth(t, size) > width && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(w); } else { line = new StringBuilder(t); } }
    if (line.length() > 0) out.add(line.toString()); return out;
  }
}
