import cp.*; import cp.app.*; import cp.draw.Art; import java.util.*;
public class FoodTest {
  static int bad = 0; static void ck(String m, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + m); if (!ok) bad++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster R = Roster.R; R.newGame();
    ck("the catalog has 128 foods", Food.all().size() == 128); ck("all have a picture rect and a price", Food.all().stream().allMatch(f -> f.w > 4 && f.h > 4 && f.price >= 1 || f.id.equals("tobacco")));
    Set<String> ids = new HashSet<>(); for (Food f : Food.all()) ids.add(f.id); ck("ids are unique", ids.size() == 128);
    Inventory inv = new Inventory(); List<Shop.Item> L = Shop.items(Shop.CONSUMABLES); ck("the shop lists the ration and every food (" + L.size() + ")", L.size() == 129);
    Shop.Item cab = null, cow = null, bis = null, lem = null; for (Shop.Item i : L) { if (i.id.equals("cabbage")) cab = i; if (i.id.equals("cow")) cow = i; if (i.id.equals("biscuit")) bis = i; if (i.id.equals("citrus")) lem = i; }
    R.food = 0; R.citrus = 0; R.larder.clear(); Shop.buy(cab, 40, inv); ck("buying puts units in the larder", Math.abs(R.stored("cabbage") - 40) < 1e-9 && Shop.owned(cab, inv) == 40); Shop.sell(cab, 5, inv); ck("selling takes them out", Math.abs(R.stored("cabbage") - 35) < 1e-9);
    Shop.buy(lem, 3, inv); ck("lemon juice adds bottles", R.citrus == 3);
    // a crew of 20 eats a cabbage unit each day; fresh food is used first and keeps scurvy away without juice
    R.newGame(); for (Roster.Sailor s : R.sailors) s.starveAt = 1000; R.food = 100; R.citrus = 0; R.larder.clear(); R.store("cabbage", 400); R.store("biscuit", 400);
    for (int i = 0; i < 100; i++) R.tick(0.1); ck("cabbage is eaten before biscuits (" + (int) R.stored("cabbage") + " cabbage, " + (int) R.stored("biscuit") + " biscuits)", R.stored("cabbage") < 250 && R.stored("biscuit") > 380);
    ck("cabbage cures scurvy: no scurvy after 10 days without juice", R.sailors.get(0).scurvy < 3);
    R.newGame(); R.food = 1e6; R.citrus = 0; R.larder.clear(); for (int i = 0; i < 300; i++) R.tick(0.1); ck("without cure scurvy grows", R.sailors.get(0).scurvy > 20 || R.aboardCount() < 20);
    // spoilage: fresh fish rots, tins keep
    R.newGame(); R.food = 0; R.citrus = 1e6; R.larder.clear(); R.store("herring", 100); R.store("bully", 100); for (Roster.Sailor s : R.sailors) s.aboard = false; for (int i = 0; i < 100; i++) R.tick(0.1);
    ck("in 10 days the herring spoils (" + (int) R.stored("herring") + ") and the tins hardly (" + (int) R.stored("bully") + ")", R.stored("herring") < 40 && R.stored("bully") > 98);
    // a cow feeds the crew for days
    R.newGame(); R.food = 0; R.citrus = 1e6; R.larder.clear(); R.store("cow", 1); ck("a cow is worth " + (int) R.foodDays() + " days for 20 sailors", R.foodDays() > 1 && R.foodDays() < 2);
    R.newGame(); R.day = 3; R.food = 12; R.larder.clear(); R.store("sheep", 2.5); R.store("lemon", 7); String js = R.toJson(); Roster R2 = new Roster(); R2.fromJson(js); ck("save keeps the larder", Math.abs(R2.stored("sheep") - 2.5) < 1e-9 && Math.abs(R2.stored("lemon") - 7) < 1e-9);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad);
  }
}
