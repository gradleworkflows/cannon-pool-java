package cp;

import cp.app.Inventory;
import java.util.*;

/** The shop's logic: what is for sale in each part (tab), the prices, buying and selling against the player's stores. The screen is app/ShopScreen.
 *  Gold is unlimited while testing (INFINITE); the purse is Roster.gold so loot can fill it later. */
public final class Shop {
  private Shop() {}
  public static final String[] TABS = { "AMMUNITION", "HANDHELD ARMS", "HEAVY ARMAMENT", "CREW", "GOODS", "CONSUMABLES", "EXPERIMENTAL", "EXOTIC", "FIREARMS", "PRIZES" };
  public static final String[] NOTES = { "", "", "", "", "Trade goods and cargo will be sold here.", "Food, spices and every other consumable will be sold here.", "Experimental devices will be sold here.", "Exotic wares will be sold here.", "" };
  public static boolean INFINITE = true;
  public static Market market = Market.PORT;
  /** the port the shop is open in (its name, as in res/art/yards.json): only a few dangerous ones sell the rarest woods by the kilo */
  public static String portName = "";
  public static final int PRIZES = 9, FIRE = 8, AMMO = 0, ARMS = 1, HEAVY = 2, CREW = 3, GOODS = 4, CONSUMABLES = 5;
  public static final String[] AMMO_NAMES_PUB = names();
  static String[] names() { String[] n = new String[Data.AMMO_ITEMS.length]; String[] f = { "Round shot", "Heavy shot", "Chain shot", "Powder keg", "Mortar bomb", "Carcass", "Bar shot", "Rodman shell", "Jaivana shell", "Mallet shell" }; for (int i = 0; i < n.length; i++) n[i] = i < f.length ? f[i] : Data.AMMO_ITEMS[i].name; return n; }
  static final String[] AMMO_NAMES = AMMO_NAMES_PUB;

  /** one line of the shop */
  public static final class Item {
    public final int tab; public final String id, name; public final double base; public long fixed = -1; public boolean imported; public long localPrice; public Firearms.Gun gun; public Firearms.Load load; public String line1, line2, line3, line4, rare; public Weapon weapon; public Food food; public int type = -1;
    Item(int tab, String id, String name, double base) { this.tab = tab; this.id = id; this.name = name; this.base = base; }
    public long price() { return fixed >= 0 ? fixed : Math.max(1, Math.round(base * market.priceMult(tab))); }
    public long sellPrice() { return Math.max(0, (long) Math.floor(price() * market.sell)); }
  }
  /** a sailor looking for work */
  public static final class Recruit { public final Roster.Sailor s; public final long price; Recruit(Roster.Sailor s, long price) { this.s = s; this.price = price; } }

  static final HashMap<Integer, List<Item>> CACHE = new HashMap<>();
  /** the items of a part that the current market stocks */
  /** false: the guns of the port's gunsmith; true: its shot and powder */
  public static boolean shot = false;
  /** the third page of the gunsmith: his jobs (see Quests) */
  public static boolean work = false;
  /** the gunsmith of the port the shop is open in (null: this port has none) */
  public static Firearms.Shop gunsmith() { return Firearms.shop(portName); }
  /** what the port's gunsmith sells on this day: the guns of the year (never a quest gun), or the loads of the year, at his prices. A load is sold in packs of 10 rounds. */
  static List<Item> firearms() {
    ArrayList<Item> l = new ArrayList<>(); Firearms.Shop f = gunsmith(); if (f == null || work) return l; double day = Roster.R.day; int y = Firearms.year(day);
    if (!shot) for (Firearms.Gun g : f.stock(day)) {
      Item it = new Item(FIRE, g.id, g.name, g.base()); it.gun = g; it.fixed = Math.round(f.price(g, day)); Firearms.Shot s = Firearms.shot(g, Firearms.load("ball"));
      it.line1 = g.cls + "  -  " + g.lock + "  -  " + g.date + ", " + g.origin; it.line2 = String.format(Locale.ROOT, "range %.0f m   damage %.0f   aim %.0f/10   reload %.0f s   %d shot%s", s.range, g.dmg, g.acc, g.reloadS, g.shots, g.shots == 1 ? "" : "s");
      it.line3 = String.format(Locale.ROOT, "%.0f cm long   barrel %.0f cm   %.1f kg   misfires %.0f%%", g.lenCm, g.barrelCm, g.kg, g.misfire); it.imported = !f.home(g); it.localPrice = it.imported ? Math.round(it.fixed / Firearms.Shop.IMPORT_MULT) : it.fixed;
      it.line4 = it.imported ? "IMPORT from " + g.origin + ": shipping and duty add " + Math.round((Firearms.Shop.IMPORT_MULT - 1) * 100) + "%. A gun made here would cost about " + it.localPrice + " gold." : "Made in this region: no import duty."; l.add(it);
    } else for (Firearms.Load ld : f.loads(day)) {
      Item it = new Item(FIRE, "ld:" + ld.id, ld.name + " (10 rounds)", ld.price); it.load = ld; it.fixed = Math.round(f.ammoPrice(ld, day));
      it.line1 = ld.note; it.line2 = String.format(Locale.ROOT, "damage x%.2f   pellets %.0f   reload x%.2f   range x%.2f   misfire x%.2f", ld.dmg, ld.pellets, ld.reload, ld.range, ld.misfire); it.line3 = "fits: " + String.join(", ", new TreeSet<>(ld.classes)); l.add(it);
    }
    return l;
  }
  public static List<Item> items(int tab) {
    if (tab == FIRE) return firearms();
    List<Item> all = CACHE.computeIfAbsent(tab, Shop::build); ArrayList<Item> l = new ArrayList<>(); for (Item i : all) if (market.offers(TABS[tab], i.id) && discovered(i) && (i.rare == null || YardProfile.sellsRareWood(portName, i.rare))) l.add(i); return l;
  }
  /** shot and guns are not on sale until a blacksmith has made one for the player (Smiths, Known) */
  static boolean discovered(Item i) { return i.type < 0 || (i.tab == AMMO ? Known.ammo(i.type) : i.tab == HEAVY ? Known.gun(i.type) : true); }
  /** which guns take this shot: not every gun can fire every shot */
  static String firedByLine(Data.Ammo a) {
    List<Data.Cannon> l = Data.firedBy(a); int total = 0; for (Data.Cannon c : Data.CANNONS) if (c != null) total++; if (l.size() >= total) return "Fired by every gun.";
    StringBuilder b = new StringBuilder("Not every gun fires it. Fired by " + l.size() + " of " + total + ": "); for (int i = 0; i < l.size(); i++) b.append(i > 0 ? ", " : "").append(l.get(i).name); return b.toString();
  }
  static List<Item> build(int tab) {
    ArrayList<Item> l = new ArrayList<>();
    if (tab == AMMO) for (int i = 0; i < Data.AMMO_ITEMS.length; i++) {
      Data.Ammo a = Data.AMMO_ITEMS[i]; Item it = new Item(tab, String.valueOf(i), AMMO_NAMES[i], Math.round(2 + Data.AMMO_META[i][1] * 2.5)); it.type = i;
      it.line4 = firedByLine(a);
      it.line1 = String.format(Locale.ROOT, "damage %.0f   speed x%.2f   reload x%.1f", a.dmg, a.spd, a.reload); it.line2 = String.format(Locale.ROOT, "hull x%.1f   against cannons x%.1f   takes %.1f hold units", a.hull, a.can, Data.AMMO_META[i][0]);
      it.line3 = (a.blast != null ? "explodes (radius " + (int) a.blast[0] + ")   " : "") + (a.fire != null ? "sets fires   " : "") + (a.pellets > 0 ? a.pellets + " pellets" + (a.fuse > 0 ? ", bursts in the air" : "") + "   " : "") + (a.smoke > 0 ? (a.smoke == 2 || a.smoke == 2.5 ? "gas cloud   " : "smoke   ") : "") + (a.light > 0 ? "flare" : ""); l.add(it);
    }
    if (tab == ARMS) for (Weapon w : Weapon.all()) { if (w.gunId != null) continue;
      if (w.prop) continue; double avg = (w.dmin + w.dmax) / 2; double base = w.family.equals("pistol") ? 90 : Math.round(10 + 2.4 * avg * w.speed * (1 + 0.25 * w.lenM) + (w.hands == 2 ? 14 : 0));
      Item it = new Item(tab, w.id, w.name, base); it.weapon = w;
      it.line1 = String.format(Locale.ROOT, "%s   -   %.2f m   -   %s", w.family, w.lenM, w.hands == 2 ? "two hands" : "one hand"); it.line2 = String.format(Locale.ROOT, "damage %.0f-%.0f   speed x%.2f", w.dmin, w.dmax, w.speed); it.line3 = "fits the crew screen's hands"; l.add(it);
    }
    if (tab == GOODS) for (Forge.Metal m : Forge.METALS) {
      Item it = new Item(tab, "m:" + m.id, m.name + " (a quintal)", m.price); it.line1 = "metal for the artillery forge: " + m.note; it.line2 = String.format(Locale.ROOT, "strength %.0f   weight x%.2f   casting quality %.0f%%", m.tens, m.dens, m.castQ * 100); it.line3 = "cast guns in the shipyard's ARTILLERY FORGE"; l.add(it);
    }
    if (tab == GOODS) for (Timbers.Timber t : Timbers.STRUCT_MATS) if (Timbers.isUltra(t.i)) {
      Item it = new Item(tab, "m:" + WoodNeed.id(t), t.name + " (1 kg)", rareWoodPrice(t)); it.line1 = "one of the rarest woods in the world, sold by the kilo only here"; it.line2 = t.note; it.line3 = "the shipyard weighs every part of it against what the hold has"; it.rare = t.name; l.add(it);
    }
    if (tab == GOODS) {
      Item w = new Item(tab, "m:wood", "Seasoned oak planks (a load)", 12); w.line1 = "for furniture and room fittings"; w.line2 = "used by the rooms mode of the shipyard"; l.add(w);
      Item sd = new Item(tab, "m:sand", "Sand (a barrel)", 4); sd.line1 = "wetted and thrown on a fire inside the ship"; sd.line2 = "the crew use one barrel for each fire put out in a room"; l.add(sd);
      Item c = new Item(tab, "m:ceramic", "Crockery and tile (a crate)", 18); c.line1 = "plates, jugs, bottles and tile for kitchens and dining rooms"; c.line2 = "used by the rooms mode of the shipyard"; l.add(c);
    }
    if (tab == HEAVY) for (int i = 0; i < Data.CANNONS.length; i++) {
      Data.Cannon c = Data.CANNONS[i]; if (c == null || c.forged) continue; Item it = new Item(tab, String.valueOf(i), c.name, Math.max(10, Math.round(c.cost))); it.type = i;
      it.line1 = String.format(Locale.ROOT, "damage x%.2f   shot speed x%.2f   reload %.1f s", c.dmg, c.spd, c.reload); it.line2 = String.format(Locale.ROOT, "barrel %.0f x %.0f   strength %.0f   takes %.0f deck space%s", c.len, c.wid, c.hp, c.space, c.decks > 1 ? " over " + (int) c.decks + " decks" : "");
      it.line3 = c.shell != null ? (c.alt != null ? "fires " + c.shell.name.toLowerCase() + " and " + c.alt.name.toLowerCase() : "fires only " + c.shell.name.toLowerCase()) : "kept in the warehouse until the shipyard mounts it"; l.add(it);
    }
    if (tab == CONSUMABLES) {
      Item it = new Item(tab, "ration", "Rations: hard tack and salt meat", 2);
      it.line1 = "one ration feeds one sailor for one day";
      it.line2 = "2 to 4 weeks without food kills a sailor";
      it.line3 = "barrels spoil some every day; a hungry crew fights weaker"; l.add(it);
      ArrayList<Food> fl = new ArrayList<>(Food.all()); fl.sort(Comparator.comparingInt(f -> Arrays.asList(Food.GROUPS).indexOf(f.group)));
      for (Food f : fl) {
        Item j = new Item(tab, f.id, f.name, f.price); j.food = f;
        if (f.group.equals("juice")) { j.line1 = "a sailor drinks a bottle a week; it cures scurvy"; j.line2 = "one bottle cures " + (int) f.c + " sailor-days; without juice or fresh food scurvy kills after " + (int) Roster.SCURVY_FATAL + " days"; j.line3 = "with it, hunger is borne a third longer"; }
        else { j.line1 = f.feed <= 0 ? "not food: a trade good" : f.feed >= 1 ? "feeds " + fmt(f.feed) + " sailor-days per unit" : "a little food: feeds " + fmt(f.feed) + " sailor-days per unit"; j.line2 = f.keeps(); j.line3 = f.c >= 0.5 ? "cures scurvy: " + fmt(f.c) + " sailor-days per unit" : f.c > 0 ? "a little vitamin C (" + fmt(f.c) + " sailor-days)" : ""; }
        l.add(j);
      }
    }
    return l;
  }

  static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", ""); }

  // ---- what the player has
  static double rareWoodPrice(Timbers.Timber t) { return Math.round(120 + t.janka / 10.0 * (t.name.startsWith("Agarwood") ? 5 : 1)); }
  public static int owned(Item it, Inventory inv) {
    if (it.tab == FIRE) return it.load != null ? Roster.R.rounds.getOrDefault(it.id.substring(3), 0) / 10 : Roster.R.stock.getOrDefault(it.id, 0); if (it.tab == AMMO) return inv.warehouse[it.type]; if (it.tab == ARMS) return Roster.R.stock(it.id); if (it.tab == HEAVY) return inv.cannons[it.type]; if (it.tab == GOODS) return (int) Math.floor(Roster.R.metalOf(it.id.substring(2))); if (it.tab == CONSUMABLES) return (int) Math.floor(Food.isJuice(it.id) ? Roster.R.citrus : it.food != null ? Roster.R.stored(it.id) : Roster.R.food); return 0;
  }
  public static String gold() { return INFINITE ? "unlimited" : String.valueOf((long) Roster.R.gold); }
  static boolean pay(long c) { if (INFINITE) return true; if (Roster.R.gold < c) return false; Roster.R.gold -= c; return true; }
  public static void earnPublic(long c) { earn(c); }
  static void earn(long c) { if (!INFINITE) Roster.R.gold += c; }
  /** buy n of an item into the stores; returns a message */
  public static String buy(Item it, int n, Inventory inv) {
    long cost = it.price() * n; if (!pay(cost)) return "Not enough gold (" + cost + " needed).";
    if (it.tab == FIRE) { if (it.load != null) Roster.R.rounds.merge(it.id.substring(3), 10 * n, Integer::sum); else Roster.R.stock.merge(it.id, n, Integer::sum); } else if (it.tab == AMMO) inv.warehouse[it.type] = Math.min(1000000, inv.warehouse[it.type] + n); else if (it.tab == ARMS) Roster.R.stock.merge(it.id, n, Integer::sum); else if (it.tab == HEAVY) inv.cannons[it.type] += n; else if (it.tab == GOODS) Roster.R.addMetal(it.id.substring(2), n); else if (it.tab == CONSUMABLES) { if (Food.isJuice(it.id)) Roster.R.citrus += n * 1.0; else if (it.food != null) Roster.R.store(it.id, n); else Roster.R.food += n; } else return "Not for sale.";
    Roster.R.dirty = true; return "Bought " + n + " x " + it.name + " for " + cost + " gold" + (INFINITE ? " (free while testing)" : "") + ".";
  }
  /** sell n back (only what is in the stores: weapons in a sailor's hand are not for sale) */
  public static String sell(Item it, int n, Inventory inv) {
    int have = owned(it, inv); if (have <= 0) return "You have none to sell."; n = Math.min(n, have); long got = it.sellPrice() * n;
    if (it.tab == FIRE) { if (it.load != null) Roster.R.rounds.merge(it.id.substring(3), -10 * n, Integer::sum); else Roster.R.stock.merge(it.id, -n, Integer::sum); } else if (it.tab == AMMO) inv.warehouse[it.type] -= n; else if (it.tab == ARMS) Roster.R.stock.merge(it.id, -n, Integer::sum); else if (it.tab == HEAVY) inv.cannons[it.type] -= n; else if (it.tab == GOODS) Roster.R.addMetal(it.id.substring(2), -n); else if (it.tab == CONSUMABLES) { if (Food.isJuice(it.id)) Roster.R.citrus -= n; else if (it.food != null) Roster.R.store(it.id, -n); else Roster.R.food -= n; } else return "Not for sale.";
    earn(got); Roster.R.dirty = true; return "Sold " + n + " x " + it.name + " for " + got + " gold" + (INFINITE ? " (no gold kept while testing)" : "") + ".";
  }

  // ---- recruits
  public static final ArrayList<Recruit> recruits = new ArrayList<>(); static int rollNo = 0;
  /** a fresh crowd of sailors looking for work: some green, a few seasoned (and dearer) */
  public static void refreshRecruits() {
    recruits.clear(); Random r = new Random(1000 + 31L * (rollNo++) + System.nanoTime() % 1000);
    for (int i = 0; i < 8; i++) {
      Roster.Sailor s = Roster.make(r, -1); double sk = Math.pow(r.nextDouble(), 1.6) * 0.7; s.xp = -Math.log(1 - sk) * Roster.XP_SCALE; s.aboard = false; recruits.add(new Recruit(s, Math.round(20 + 600 * sk * sk + 120 * sk)));
    }
  }
  public static String hire(Recruit c) {
    if (!pay(c.price)) return "Not enough gold (" + c.price + " needed).";
    Roster.Sailor s = c.s; s.id = Roster.R.nextId++; s.aboard = false; Roster.R.sailors.add(s); recruits.remove(c); Roster.R.dirty = true;
    return s.name + " (" + s.rank() + ") waits for you in the tavern" + (INFINITE ? " (free while testing)." : ".");
  }
}
