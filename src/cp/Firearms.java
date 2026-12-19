package cp;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.draw.Art;
import java.util.*;

/** The firearms of the weapon wiki as game data: the 66 museum guns (res/art/arms.json), the loads they fire, and the 20 gun shops
 *  (what each stocks, where, and the price in a given year and day). Plain data and rules, no drawing. Not yet wired to the crew or the shop screen. */
public final class Firearms {
  private Firearms() {}
  /** the calendar year of day 0; the game's own calendar is only days and seasons (Seasons.YEAR days a year) */
  public static int START_YEAR = 1700;
  public static int year(double day) { return Seasons.date(day)[0]; }

  public static final String[] REGIONS = { "ITALY", "IBERIA", "FRANCE", "BRITAIN", "NORTH", "OTTOMAN", "AMERICA", "EUROPE" };

  /** one museum gun, with the year it first existed and the region it was made in */
  public static final class Gun {
    public String id, name, lock, cls, set, date, origin, region; public int from; public double lenCm, barrelCm, bore, kg; public double rangeM, dmg, acc, reloadS, gapS, misfire, pw = 100, ph = 40; public int shots;
    /** the price in an ordinary market with no markup, before year and shop: weight of iron and wood, the bore, the range, and a big sum for a gun that fires several times */
    /** a gun that is never sold: an invention or a royal piece, got only by a quest (see QUESTS) */
    public boolean quest() { return QUEST_BY.containsKey(id); }
    public double base() { return Math.round(25 + 12 * kg + 1.6 * dmg + 0.9 * rangeM + 6 * acc + (shots > 1 ? 150 : 0) + ("wheellock".equals(lock) ? 60 : 0)); }
    /** the young gun costs more, the old one is out of fashion, the very old one is an antique */
    public double yearFactor(int y) { int age = y - from; return age < 20 ? 1 + 0.015 * (20 - age) : age < 100 ? 1 : age < 150 ? 1 - 0.003 * (age - 100) : 0.85 + 0.01 * Math.min(100, age - 150); }
  }
  /** what is rammed down the barrel. price is for 10 shots */
  public static final class Load {
    public final String id, name, note; public final double dmg, pellets, spread, range, reload, misfire, price; public final int from; public final Set<String> classes;
    Load(String id, String name, String note, double dmg, double pellets, double spread, double range, double reload, double misfire, double price, int from, String classes) {
      this.id = id; this.name = name; this.note = note; this.dmg = dmg; this.pellets = pellets; this.spread = spread; this.range = range; this.reload = reload; this.misfire = misfire; this.price = price; this.from = from; this.classes = new HashSet<>(Arrays.asList(classes.split(",")));
    }
  }
  /** damage is per pellet (x gun damage), spread in degrees, range / reload / misfire are multipliers */
  public static final Load[] LOADS = {
    new Load("ball", "Lead ball", "One ball: the honest shot.", 1, 1, 1.5, 1, 1, 1, 6, 0, "pistol,carbine,musket,fowling,rifle,revolver,blunderbuss"),
    new Load("buckball", "Buck and ball", "A ball with three buckshot: ugly and sure up close, wild at range.", 0.6, 4, 7, 0.55, 1.15, 1.1, 9, 1600, "pistol,carbine,musket,fowling,rifle"),
    new Load("scatter", "Scatter shot", "A handful of slugs or small shot, the load of the blunderbuss.", 0.22, 9, 16, 0.4, 1.1, 1, 8, 1600, "pistol,carbine,fowling,blunderbuss"),
    new Load("cartridge", "Paper cartridge", "Ball and powder in one paper: loads fast and misfires less.", 1, 1, 2, 1, 0.7, 0.8, 11, 1740, "pistol,carbine,musket,fowling,rifle"),
    new Load("patched", "Patched ball", "A ball wrapped in greased cloth to bite the rifling: slow to load, very true.", 1.05, 1, 0.6, 1.3, 1.5, 1, 12, 1600, "rifle"),
    new Load("minie", "Minie bullet", "A hollow-based conical bullet: fast to load, long range.", 1.25, 1, 0.9, 1.5, 0.9, 0.9, 16, 1849, "musket,rifle,carbine"),
  };
  public static Load load(String id) { for (Load l : LOADS) if (l.id.equals(id)) return l; return null; }
  public static boolean fits(Gun g, Load l, int year) { return l.classes.contains(g.cls) && year >= l.from && !("minie".equals(l.id) && !"percussion".equals(g.lock)); }
  public static List<Load> loadsFor(Gun g, int year) { ArrayList<Load> r = new ArrayList<>(); for (Load l : LOADS) if (fits(g, l, year)) r.add(l); return r; }

  /** what one trigger pull does with this gun and load */
  public static final class Shot { public double damage, pellets, spread, range, reloadS, misfire; }
  public static Shot shot(Gun g, Load l) {
    Shot s = new Shot(); s.damage = g.dmg * l.dmg; s.pellets = l.pellets; s.spread = l.spread * (9 - Math.min(8, g.acc)) / 5; s.range = g.rangeM * l.range;
    s.reloadS = g.reloadS * l.reload; s.misfire = Math.min(40, g.misfire * l.misfire); return s;
  }

  static List<Gun> ALL; static final HashMap<String, Gun> BY = new HashMap<>();
  public static synchronized List<Gun> all() {
    if (ALL != null) return ALL;
    ArrayList<Gun> r = new ArrayList<>(); JsonValue j = new JsonReader().parse(Art.text("arms.json")).get("items").child;
    for (; j != null; j = j.next) {
      Gun g = new Gun(); g.id = j.getString("id"); g.name = j.getString("name"); g.lock = j.getString("lock"); g.cls = j.getString("cls"); g.set = j.getString("set"); g.date = j.getString("date"); g.origin = j.getString("origin"); g.region = regionOf(g.origin); g.from = yearOf(g.date);
      g.lenCm = j.getDouble("lenCm"); g.barrelCm = j.getDouble("barrelCm"); g.bore = j.getDouble("bore"); g.kg = j.getDouble("kg"); g.rangeM = j.getDouble("rangeM"); g.dmg = j.getDouble("dmg"); g.acc = j.getDouble("acc"); g.reloadS = j.getDouble("reloadS"); g.gapS = j.getDouble("gapS"); g.misfire = j.getDouble("misfire"); g.shots = j.getInt("shots"); g.pw = j.getDouble("pw", 100); g.ph = j.getDouble("ph", 40);
      r.add(g); BY.put(g.id, g);
    }
    ALL = r; return r;
  }
  public static Gun get(String id) { all(); return BY.get(id); }

  /** the first year in a museum date: "1660-1685", "1600s", "late 1780s", "17th century", "mid-18th century" */
  public static int yearOf(String d) {
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})(s?)").matcher(d); if (m.find()) return Integer.parseInt(m.group(1)) + (m.group(2).isEmpty() ? 0 : 5);
    m = java.util.regex.Pattern.compile("(\\d{2})(?:st|nd|rd|th)").matcher(d); if (m.find()) { int c = (Integer.parseInt(m.group(1)) - 1) * 100; String l = d.toLowerCase(); return c + (l.contains("early") ? 10 : l.contains("late") ? 85 : l.contains("mid") ? 50 : 30); }
    return 1700;
  }
  public static String regionOf(String o) {
    String s = o.toLowerCase();
    if (s.contains("usa") || s.contains("pennsylvania") || s.contains("virginia")) return "AMERICA"; if (s.contains("brescia") || s.contains("italy")) return "ITALY"; if (s.contains("spain") || s.contains("catalonia")) return "IBERIA";
    if (s.contains("france") || s.contains("paris")) return "FRANCE"; if (s.contains("britain") || s.contains("london")) return "BRITAIN"; if (s.contains("ottoman")) return "OTTOMAN";
    if (s.contains("sweden") || s.contains("germany") || s.contains("austria") || s.contains("scandinavia")) return "NORTH"; return "EUROPE";
  }

  /** the way to get a gun that is not sold. Inventions do not exist before their year (a rumour comes three years before), and a royal piece is only ever one. kind: FETCH (bring what the maker needs),
   *  RECOVER (take it from a wreck or an enemy ship), PROVE (win a fight with the maker's help), COMMISSION (the maker builds it for gold and rare metal, and you solve what he cannot) */
  public static final class Quest {
    public final String gun, kind, port, title, brief; public final int cost;
    Quest(String gun, String kind, String port, String title, int cost, String brief) { this.gun = gun; this.kind = kind; this.port = port; this.title = title; this.cost = cost; this.brief = brief; }
    /** 0 = nothing yet, 1 = only a rumour, 2 = open (a maker has it), 3 = you have it */
    public int state(double day) { Gun g = get(gun); if (owned(gun)) return 3; int y = year(day); return y >= g.from ? 2 : y >= g.from - 3 ? 1 : 0; }
  }
  public static final Quest[] QUESTS = {
    new Quest("pistol_10", "COMMISSION", "San Corvane", "The magazine pistol", 900, "A gunsmith in San Corvane has made a pistol that fires six shots from a magazine of balls. He will build you one if you find the brass and the spring steel he cannot buy."),
    new Quest("pistol_11", "FETCH", "Port Aurelia", "The turning pistol", 1100, "A flintlock with a revolving cylinder. Its maker in Port Aurelia lost his only drawings. Bring him the cylinder he sold to a captain and he will make you another."),
    new Quest("pistol_25", "COMMISSION", "Port Aurelia", "The cap pistol", 800, "The new percussion lock needs fulminate caps, and only an arsenal makes them. Find a supplier before the gunsmith will begin."),
    new Quest("pistol_26", "PROVE", "Rook's Rest", "The Colt", 1500, "A five-shot revolver from over the sea. The trader will sell it only to someone who has won a duel with the pistol he lends you."),
    new Quest("pistol_27", "RECOVER", "Port Aurelia", "The exhibition pistol", 600, "A percussion pistol made for a show was lost with a ship. Find the wreck."),
    new Quest("long_gun_12", "PROVE", "Valdemar Quay", "The Ferguson rifle", 1800, "A rifle that loads from the breech and fires four times a minute. Its inventor will lend you one if you prove under fire that it works."),
    new Quest("long_gun_26", "COMMISSION", "Qasr Nahr", "The Hall rifle", 1400, "A breech-loading rifle with parts that fit any other. The arsenal needs a hundred days and a stock of good iron."),
    new Quest("long_gun_31", "FETCH", "Qasr Nahr", "The converted musket", 700, "Old flintlocks converted to percussion. Bring the armourer a musket of the old pattern and he will convert it."),
    new Quest("long_gun_33", "RECOVER", "Hollmgard", "The eleven-charge gun", 1200, "A snaphaunce gun that fires eleven shots in a row from one barrel. The last one is said to lie aboard a wreck."),
    new Quest("pistol_06", "RECOVER", "Hollmgard", "The king's pistol", 2500, "A pistol made for a king of the north. It was taken as spoil, and whoever holds it will not give it up for gold."),
    new Quest("long_gun_14", "RECOVER", "Castelrey", "The empress's sporting gun", 2500, "A sporting gun made for an empress, now in a collector's strongroom. It cannot be bought, only won."),
  };
  static final HashMap<String, Quest> QUEST_BY = new HashMap<>(); static { for (Quest q : QUESTS) QUEST_BY.put(q.gun, q); }
  public static Quest questFor(String gun) { return QUEST_BY.get(gun); }
  /** the quest guns the player has earned (saved with the inventory) */
  static final Set<String> OWNED = new HashSet<>();
  public static boolean owned(String id) { return OWNED.contains(id); }
  /** every gun the player has: bought ones in the ship's stores and quest guns won, sorted by id */
  public static List<Gun> ownedGuns() { TreeSet<String> ids = new TreeSet<>(OWNED); for (Map.Entry<String, Integer> e : Roster.R.stock.entrySet()) if (e.getValue() > 0) ids.add(e.getKey()); for (Gun l : Quests.loans()) ids.add(l.id); ArrayList<Gun> r = new ArrayList<>(); for (String i : ids) { Gun g = get(i); if (g != null && (g.cls.equals("pistol") || g.cls.equals("revolver"))) r.add(g); } return r; }
  /** the quest is done: this gun is the player's (not before its year) */
  public static boolean grant(String id, double day) { Quest q = QUEST_BY.get(id); if (q == null || q.state(day) < 2) return false; OWNED.add(id); if (Roster.R != null && !Roster.R.owns(id)) Roster.R.stock.merge(id, 1, Integer::sum); return true; }
  public static String ownedJson() { StringBuilder b = new StringBuilder(); for (String s : OWNED) b.append(s).append(';'); return b.toString(); }
  public static void loadOwned(String t) { OWNED.clear(); if (t != null) for (String p : t.split(";")) if (!p.isEmpty()) OWNED.add(p); }

  /** a gun shop in a port. region: what its smiths make and know; classes: its specialty (null = a bit of everything); breadth: the share of fitting guns it has; markup: its price level;
   *  odd: the chance that a gun from another region (an import) is on its shelves, always dearer; ammo: the loads it sells (null = all) */
  public static final class Shop {
    public final String port, title, region; public final Set<String> classes; public final double breadth, markup, odd; public final Set<String> ammo; final int salt;
    Shop(String port, String title, String region, String classes, double breadth, double markup, double odd, String ammo) {
      this.port = port; this.title = title; this.region = region; this.classes = classes == null ? null : new HashSet<>(Arrays.asList(classes.split(","))); this.breadth = breadth; this.markup = markup; this.odd = odd;
      this.ammo = ammo == null ? null : new HashSet<>(Arrays.asList(ammo.split(","))); this.salt = port.hashCode() * 31 + title.hashCode();
    }
    boolean has(Gun g, int year) {
      if (g.quest() || year < g.from) return false; if (classes != null && !classes.contains(g.cls)) return false;
      boolean home = g.region.equals(region) || g.region.equals("EUROPE") && !region.equals("OTTOMAN"); double chance = home ? breadth : odd * breadth;
      return unit(salt, g.id.hashCode(), year / 5) < chance;   // the stock turns over every five years
    }
    /** a gun's price here on a given day: list price x year x the shop's markup x 1.35 for an import x a slow drift of +-8%, which changes every ~12 days */
    /** made in the shop's own region (or a general European piece): not an import */
    public boolean home(Gun g) { return g.region.equals(region) || g.region.equals("EUROPE"); }
    public static final double IMPORT_MULT = 1.35;
    public double price(Gun g, double day) {
      boolean home = home(g); double drift = 1 + 0.16 * (noise(salt ^ g.id.hashCode(), day / 12) - 0.5);
      return Math.max(1, Math.round(g.base() * g.yearFactor(year(day)) * markup * (home ? 1 : IMPORT_MULT) * drift));
    }
    public double ammoPrice(Load l, double day) { return Math.max(1, Math.round(l.price * markup * (1 + 0.2 * (noise(salt ^ l.id.hashCode(), day / 12) - 0.5)) * (year(day) - l.from < 15 ? 1.2 : 1))); }
    public List<Gun> stock(double day) { int y = year(day); ArrayList<Gun> r = new ArrayList<>(); for (Gun g : all()) if (has(g, y)) r.add(g); return r; }
    public List<Load> loads(double day) { int y = year(day); ArrayList<Load> r = new ArrayList<>(); for (Load l : LOADS) if (y >= l.from && (ammo == null || ammo.contains(l.id))) r.add(l); return r; }
  }
  /** a number 0..1 from three integers, the same every time */
  static double unit(int a, int b, int c) { long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L; h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33; return (h >>> 11) / (double) (1L << 53); }
  /** smooth value noise 0..1 in t, per key */
  static double noise(int key, double t) { int i = (int) Math.floor(t); double f = t - i; f = f * f * (3 - 2 * f); return unit(key, i, 7) * (1 - f) + unit(key, i + 1, 7) * f; }

  public static final Shop[] SHOPS = {
    new Shop("Port Aurelia", "The Grand Armoury", "FRANCE", null, 0.8, 1.25, 0.35, null),
    new Shop("Castelrey", "Royal Arquebusiers", "IBERIA", null, 0.7, 1.15, 0.15, null),
    new Shop("Al-Mirsad", "The Sultan's Gunsmiths", "OTTOMAN", null, 0.75, 1.1, 0.12, null),
    new Shop("San Corvane", "The Brescian Bench", "ITALY", "pistol,carbine", 0.9, 1.2, 0.2, "ball,buckball,cartridge"),
    new Shop("Valdemar Quay", "Quayside Gunmakers", "BRITAIN", null, 0.7, 1.1, 0.25, null),
    new Shop("Marisol", "Sea-Pistols of Marisol", "IBERIA", "pistol", 0.95, 1.0, 0.25, "ball,buckball,scatter"),
    new Shop("Hollmgard", "Hollmgard Long Guns", "NORTH", "musket,fowling,carbine", 0.9, 0.95, 0.15, "ball,cartridge,minie"),
    new Shop("Dar Safina", "The Snaplock House", "OTTOMAN", "pistol,carbine,musket,rifle", 0.95, 0.95, 0.1, "ball,scatter,cartridge"),
    new Shop("Qasr Nahr", "Fort Armoury of Qasr Nahr", "OTTOMAN", "musket,rifle,fowling", 0.8, 1.0, 0.15, "ball,cartridge,patched"),
    new Shop("Cutlass Port", "No Questions Asked", "EUROPE", null, 0.45, 0.8, 0.9, null),
    new Shop("Skarholt", "Skarholt Powder and Shot", "NORTH", "none", 0, 0.9, 0, "ball,buckball,scatter,cartridge,patched,minie"),
    new Shop("Vindrake", "Vindrake Smithy", "NORTH", null, 0.55, 0.9, 0.3, "ball,buckball,cartridge"),
    new Shop("Ulfsund", "The Gunner's Stores", "NORTH", "pistol,musket,blunderbuss", 0.6, 1.0, 0.3, null),
    new Shop("Zahrat", "The Bazaar Row", "OTTOMAN", null, 0.5, 0.95, 0.6, "ball,buckball,scatter"),
    new Shop("Lantern Cay", "Cay Traders", "EUROPE", null, 0.5, 1.05, 0.7, null),
    new Shop("Rook's Rest", "Rook's Curiosities", "AMERICA", "revolver,pistol,rifle", 0.6, 1.5, 0.9, "ball,cartridge,patched,minie"),
    new Shop("Brannvik", "Brannvik Rifle Works", "NORTH", "rifle,musket", 1.0, 1.15, 0.2, "ball,patched,cartridge,minie"),
    new Shop("Scuttle Haven", "Scuttle's Bluntbox", "BRITAIN", "blunderbuss,pistol,fowling", 0.9, 0.75, 0.5, "scatter,ball,buckball"),
    new Shop("Madinat Rimal", "Rimal Powder Market", "OTTOMAN", "none", 0, 0.85, 0, "ball,buckball,scatter,cartridge"),
    new Shop("Tolu'ani", "The Island Trader", "EUROPE", null, 0.25, 1.6, 1.0, null),
  };
  public static Shop shop(String port) { for (Shop s : SHOPS) if (s.port.equals(port)) return s; return null; }
}
