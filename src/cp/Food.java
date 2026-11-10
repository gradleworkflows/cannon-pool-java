package cp;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.draw.Art;
import java.util.*;

/** The foods of the shop (res/art/food.json, cut from the food sheet; the pictures are in FOOD_atlas.png).
 *  feed: sailor-days of food in one unit (a unit of a spice feeds almost nobody; a cow feeds a crew for weeks).
 *  price: gold for one unit. spoil: share lost per day at a normal cooper (fresh meat and fish go in days, tins and grain keep for months, live animals do not spoil).
 *  c: sailor-days of scurvy cure in one unit eaten (fresh fruit, cabbage and sauerkraut cure; a bottle of juice cures 7 days).
 *  The old ration (hard tack and salt meat) and the juice are the Roster's own stocks and are not in this catalog, except the two juices that add to the bottles. */
public final class Food {
  public String id, name, group; public double feed, price, spoil, c, x, y, w, h;
  public static final String ATLAS = "gui:food_atlas";
  static final ArrayList<Food> ALL = new ArrayList<>(); static final HashMap<String, Food> BY = new HashMap<>();
  public static synchronized void load() {
    if (!ALL.isEmpty()) return;
    JsonValue r = new JsonReader().parse(Art.text("food.json"));
    for (JsonValue j = r.get("items").child; j != null; j = j.next) {
      Food f = new Food(); f.id = j.getString("id"); f.name = j.getString("name"); f.group = j.getString("group"); f.feed = j.getDouble("feed"); f.price = j.getDouble("price"); f.spoil = j.getDouble("spoil"); f.c = j.getDouble("c");
      f.x = j.getDouble("x"); f.y = j.getDouble("y"); f.w = j.getDouble("w"); f.h = j.getDouble("h"); ALL.add(f); BY.put(f.id, f);
    }
  }
  public static List<Food> all() { load(); return ALL; }
  public static Food get(String id) { load(); return BY.get(id); }
  /** the two bottles that go to the juice stock */
  public static boolean isJuice(String id) { return id.equals("citrus") || id.equals("lime_juice"); }
  public boolean live() { return group.equals("live"); }
  /** the order the cook uses the stores: what spoils fastest first, live animals after the fresh, then what keeps */
  public double eatKey() { return live() ? 0.03 : spoil; }
  public static final String[] GROUPS = { "fresh", "veg", "fruit", "live", "dairy", "salted", "pickled", "canned", "dry", "sweet", "drink", "spice", "juice" };
  /** a line about how long it keeps */
  public String keeps() {
    if (live()) return "alive: it eats scraps and does not spoil"; if (spoil <= 0) return "keeps for ever"; double d = Math.log(2) / spoil;
    return d < 14 ? "spoils fast: half is gone in " + Math.max(1, Math.round(d)) + " days" : d < 365 ? "half is gone in about " + Math.round(d / 7) + " weeks" : "keeps for years";
  }
}
