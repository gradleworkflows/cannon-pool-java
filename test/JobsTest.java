import cp.*; import cp.app.*; import cp.draw.*; import java.awt.image.BufferedImage; import java.util.*;
/** JobsTest: jobs (assign, vacancy penalty, skill bonus), calendar and food (rations, hunger, starvation 2-4 weeks, scurvy, lime juice), the shop, saving */
public class JobsTest {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Roster R = new Roster(); Roster.R = R; Random rn = new Random(5);
    // ---- jobs
    int held = 0; for (int j = 0; j < Jobs.N; j++) held += Jobs.holders(R.aboard(), j).size(); ck("a new game fills every place of every job (" + held + " of 11)", held == 11);
    double[] q = Jobs.quality(R.aboard()); boolean all = true; for (double v : q) if (v < 0.6) all = false; ck("every job is done at least at a green hand's level", all);
    Roster.Sailor gun = Jobs.holders(R.aboard(), Jobs.GUN).get(0); double fullReload = Jobs.reload(q);
    gun.aboard = false; double[] q2 = Jobs.quality(R.aboard()); ck("the gunner leaves: nobody does it, quality 0, guns reload slower (x" + String.format("%.2f", Jobs.reload(q2)) + " vs x" + String.format("%.2f", fullReload) + ")", q2[Jobs.GUN] == 0 && Jobs.reload(q2) > 1.29 && Jobs.reload(q2) > fullReload);
    gun.aboard = true; gun.xp = 0; double lo = Jobs.reload(Jobs.quality(R.aboard())); gun.xp = 600; double hi = Jobs.reload(Jobs.quality(R.aboard())); ck("a skilled gunner reloads faster than a green one (" + String.format("%.2f", lo) + " -> " + String.format("%.2f", hi) + ")", hi < lo && hi >= 0.85);
    Roster.Sailor mate = Jobs.holders(R.aboard(), Jobs.MATE).get(0); mate.aboard = false; double wk = Jobs.wake(Jobs.quality(R.aboard())); mate.aboard = true; ck("one mate missing of two: the crew wakes slower than with both", wk > Jobs.wake(Jobs.quality(R.aboard())));
    Roster.Sailor n1 = R.aboard().get(25 % R.aboardCount()); Jobs.assign(R, n1, Jobs.CARP); ck("giving a job takes it from the old holder (one carpenter)", Jobs.holders(R.sailors, Jobs.CARP).size() == 1 && Jobs.holders(R.sailors, Jobs.CARP).get(0) == n1);
    Roster.Sailor n2 = R.aboard().get(1); Jobs.assign(R, n2, Jobs.MATE); Jobs.assign(R, R.aboard().get(2), Jobs.MATE); Jobs.assign(R, R.aboard().get(3), Jobs.MATE); ck("two places for the mates: a third relieves the first", Jobs.holders(R.sailors, Jobs.MATE).size() == 2);
    // ---- food and time
    R.newGame(); for (Roster.Sailor s : R.sailors) s.starveAt = 21; R.citrus = 1e9; R.food = 20 * 10; int n = R.aboardCount(); double day0 = R.day;
    for (int i = 0; i < 100; i++) R.tick(0.1); System.out.printf("   after 10 days: food %.1f of %d, day %.1f%n", R.food, 200, R.day - day0);
    ck("the crew eats a ration a day each (food went down, but a little spoiled too)", R.food < 30 && R.food >= 0); ck("the calendar advanced 10 days", Math.abs(R.day - day0 - 10) < 0.01);
    for (int i = 0; i < 200; i++) R.tick(0.1); double h = R.sailors.get(0).hunger; ck("no food: hunger grows day by day (" + String.format("%.1f", h) + " days after 20 without)", R.food == 0 && h > 12 && h < 15);
    ck("nobody has starved yet before his limit (21 days each) with juice in the hold (hunger x0.67)", R.aboardCount() == n);
    for (int i = 0; i < 400; i++) R.tick(0.1); ck("past the limit the hungry die: " + R.news.size() + " reports, crew " + R.aboardCount() + " of " + n, R.aboardCount() < n && !R.news.isEmpty()); System.out.println("   " + R.news.get(0));
    // limits 2..4 weeks without juice
    R.newGame(); R.citrus = 1e9; R.food = 0; double lim = 1e9, lim2 = 0; for (Roster.Sailor s : R.sailors) { lim = Math.min(lim, s.starveAt); lim2 = Math.max(lim2, s.starveAt); } System.out.printf("   tolerance of the crew: %.1f to %.1f days%n", lim, lim2);
    ck("every sailor bears between 2 and 4 weeks", lim >= 14 && lim2 <= 28.001);
    R.newGame(); R.citrus = 0; R.food = 1e9; for (Roster.Sailor s : R.sailors) s.starveAt = 1000; int c0 = R.aboardCount(); for (int i = 0; i < 6000 && R.aboardCount() == c0; i++) R.tick(0.05);
    ck("no lime juice: scurvy kills them in about " + Roster.SCURVY_FATAL + " days (day " + String.format("%.0f", R.day) + ")", R.day > 55 && R.day < 70 && R.news.get(0).contains("scurvy"));
    R.newGame(); R.food = 1e9; R.citrus = 1e9; for (int i = 0; i < 3000; i++) R.tick(0.05); ck("with juice and food nobody dies in 150 days", R.aboardCount() == 20 && R.sailors.get(0).scurvy == 0);
    R.newGame(); R.food = 0; R.citrus = 0; for (Roster.Sailor s : R.sailors) s.starveAt = 80; double[] qa = Jobs.quality(R.aboard()); for (int i = 0; i < 400; i++) R.tick(0.05, qa); double dNo = R.sailors.get(0).hunger;
    R.newGame(); R.food = 0; R.citrus = 1e9; for (Roster.Sailor s : R.sailors) s.starveAt = 80; for (int i = 0; i < 400; i++) R.tick(0.05, qa); ck("juice slows hunger (" + String.format("%.1f", dNo) + " days -> " + String.format("%.1f", R.sailors.get(0).hunger) + ")", R.sailors.get(0).hunger < dNo * 0.8);
    R.newGame(); R.citrus = 1e9; R.food = 1000; double[] bad = Jobs.quality(new ArrayList<>()), good = Jobs.neutral(); good[Jobs.COOPER] = 1; double f0 = R.food; for (int i = 0; i < 100; i++) R.tick(0.1, bad); double lostBad = 1 - R.food / f0;
    R.food = 1000; for (int i = 0; i < 100; i++) R.tick(0.1, good); double lostGood = 1 - R.food / 1000.0; ck("with no cooper the food spoils faster than with a master cooper (more is lost, eating included)", lostBad > lostGood);
    // ---- hunger weakens in battle
    Roster.Sailor w = R.sailors.get(0); w.hunger = w.starveAt / 2; w.scurvy = Roster.SCURVY_FATAL / 2; ck("a hungry, scurvy sailor fights at " + Math.round(w.vigor() * 100) + "% strength", w.vigor() < 0.8 && w.vigor() > 0.6);
    // ---- saving
    R.newGame(); R.day = 12.5; R.food = 100; R.citrus = 33; R.sailors.get(3).hunger = 4.5; R.sailors.get(3).scurvy = 9; Jobs.assign(R, R.sailors.get(4), Jobs.COOK); String js = R.toJson(); Roster R2 = new Roster(); R2.fromJson(js);
    ck("save keeps the day, the food, the juice, the jobs and the hunger", R2.day == 12.5 && R2.food == 100 && R2.citrus == 33 && R2.sailors.get(3).hunger == 4.5 && R2.sailors.get(3).scurvy == 9 && Jobs.index(R2.sailors.get(4).job) == Jobs.COOK);
    // ---- shop
    R = R2; Roster.R = R; R.food = 10; R.citrus = 5; Inventory inv = new Inventory(); Shop.Item rat = null, lim3 = null; for (Shop.Item it : Shop.items(Shop.CONSUMABLES)) { if (it.id.equals("ration")) rat = it; if (it.id.equals("citrus")) lim3 = it; }
    ck("the shop sells rations and lime juice", rat != null && lim3 != null); System.out.println("   " + Shop.buy(rat, 100, inv) + " " + Shop.buy(lim3, 10, inv)); ck("buying fills the hold", R.food == 110 && R.citrus == 15); Shop.sell(rat, 10, inv); ck("selling takes it out", R.food == 100);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
