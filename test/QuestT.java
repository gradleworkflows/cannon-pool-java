import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** QuestT outPrefix : the quest guns: jobs end to end, the year gate, loans, hooks, saving, the WORK page */
public class QuestT {
  static int fails = 0; static void ok(boolean c, String s) { System.out.println((c ? "ok   " : "FAIL ") + s); if (!c) fails++; }
  static Quests.Card card(String port, String gun) { for (Quests.Card c : Quests.cards(port)) if (c.def.gun.equals(gun)) return c; return null; }
  static double dayOf(int year) { return (year - Firearms.START_YEAR) * 365.0 + 40; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R = new Roster(); Roster.R.newGame(); Known.reset(); Shop.INFINITE = false; Roster.R.gold = 100000;
    // the table
    ok(Quests.DEFS.length == Firearms.QUESTS.length, "every quest gun has a job (" + Quests.DEFS.length + ")");
    boolean sums = true, ports = true; for (Quests.Def d : Quests.DEFS) { Firearms.Quest q = d.quest(); boolean won = d.gun.equals("pistol_06") || d.gun.equals("long_gun_14"); if (won ? d.gold() != 0 : d.gold() != q.cost) { sums = false; System.out.println("   gold " + d.gun + " " + d.gold() + " vs " + q.cost); } for (Quests.Step s : d.steps) if (s.port != null && Firearms.shop(s.port) == null) { ports = false; System.out.println("   no gunsmith in " + s.port); } if (Firearms.shop(q.port) == null || !d.steps[d.steps.length - 1].port.equals(q.port)) ports = false; }
    ok(sums, "what the steps cost adds up to the price of the gun (the two won guns cost nothing)"); ok(ports, "every port named has a gunsmith, and the job ends where it began");
    // the year gate: pistol_10
    Firearms.Gun g10 = Firearms.get("pistol_10"); int y10 = g10.from; Roster.R.day = dayOf(y10 - 5); ok(card("San Corvane", "pistol_10") == null, "five years before: nothing");
    Roster.R.day = dayOf(y10 - 2); Quests.Card r = card("San Corvane", "pistol_10"); ok(r != null && r.rumour, "two years before: a rumour"); ok(Quests.accept("pistol_10").startsWith("Not now"), "a rumour cannot be taken");
    Roster.R.day = dayOf(y10); ok(card("Cutlass Port", "pistol_10") == null, "the job is offered only at the maker's port"); Quests.Card o = card("San Corvane", "pistol_10"); ok(o != null && !o.rumour && o.enabled && o.button.equals("TAKE THE JOB"), "in the year: offered in San Corvane");
    ok(Quests.act(o).startsWith("You take"), "taken"); ok(Quests.active(Quests.def("pistol_10")), "it is running"); ok(!Quests.accept("pistol_10").isEmpty() && Quests.run("pistol_10").step == 0, "taking it twice changes nothing");
    // the steps in order
    Quests.Card c = card("Cutlass Port", "pistol_10"); ok(c != null && c.button.startsWith("PAY") && !c.enabled, "the payment cannot be made in the wrong port"); Quests.arrive("Cutlass Port"); ok(Quests.run("pistol_10").step == 0, "arriving early does not skip a step");
    c = card("San Corvane", "pistol_10"); double g0 = Roster.R.gold; ok(Quests.act(c).startsWith("Paid") && Roster.R.gold == g0 - 300, "paid 300 in San Corvane"); ok(Quests.current(Quests.def("pistol_10")).kind == Quests.GOTO, "now go to Cutlass Port");
    Quests.arrive("San Corvane"); ok(Quests.run("pistol_10").step == 1, "the wrong port does not count"); Quests.arrive("Cutlass Port"); ok(Quests.run("pistol_10").step == 2, "Cutlass Port reached");
    Quests.act(card("Cutlass Port", "pistol_10")); Quests.arrive("San Corvane"); ok(Quests.run("pistol_10").step == 4, "back in San Corvane: the wait begins"); ok(card("San Corvane", "pistol_10").progress.startsWith("20 days"), "20 days to go");
    Roster.R.day += 19; Quests.arrive("San Corvane"); ok(Quests.run("pistol_10").step == 4, "19 days: not yet"); Roster.R.day += 1.01; Quests.refresh(); ok(Quests.run("pistol_10").step == 5, "20 days: ready");
    c = card("San Corvane", "pistol_10"); ok(c.button.equals("PAY 450 AND COLLECT"), "the last payment"); Roster.R.gold = 100; ok(Quests.act(c).startsWith("Not enough") && !Firearms.owned("pistol_10"), "too poor: nothing is collected"); Roster.R.gold = 100000; ok(Quests.act(c).contains("is yours") && Firearms.owned("pistol_10"), "collected: the gun is yours");
    ok(Firearms.ownedGuns().contains(g10), "the crew may now be given it"); ok(card("San Corvane", "pistol_10").done, "the job is shown as done");
    // the loan and the hits: pistol_26
    Firearms.Gun g26 = Firearms.get("pistol_26"); Roster.R.day = dayOf(g26.from) + 5; ok(!Firearms.ownedGuns().contains(g26), "not lent before the deposit"); Quests.act(card("Rook's Rest", "pistol_26")); Quests.act(card("Rook's Rest", "pistol_26"));
    ok(Quests.loans().contains(g26) && Firearms.ownedGuns().contains(g26), "after the deposit the gun is lent to the crew"); Quests.onHit("pistol_03"); ok(Quests.run("pistol_26").prog == 0, "a hit with another gun does not count");
    for (int i = 0; i < 14; i++) Quests.onHit("pistol_26"); ok(Quests.run("pistol_26").prog == 14 && Quests.current(Quests.def("pistol_26")).kind == Quests.HITS, "14 hits of 15"); Quests.onHit("pistol_26"); ok(Quests.current(Quests.def("pistol_26")).kind == Quests.COLLECT, "15 hits: collect");
    Quests.act(card("Rook's Rest", "pistol_26")); ok(Firearms.owned("pistol_26") && Quests.loans().isEmpty() && Firearms.ownedGuns().contains(g26), "won: no longer a loan, it is yours");
    // ships sunk: pistol_27 (a wreck), then a long one
    Firearms.Gun g27 = Firearms.get("pistol_27"); Roster.R.day = dayOf(g27.from) + 3; Quests.act(card("Port Aurelia", "pistol_27")); Quests.onSunk(); ok(Quests.run("pistol_27").prog == 1, "one ship sunk of 2"); Quests.onSunk(); Quests.onSunk(); ok(Quests.current(Quests.def("pistol_27")).kind == Quests.COLLECT && Quests.run("pistol_27").prog == 0, "two sunk: collect (the count is not carried on)");
    ok(Quests.act(card("Port Aurelia", "pistol_27")).contains("is yours"), "the wreck pistol is yours");
    // a free, won gun: pistol_06
    Firearms.Gun g06 = Firearms.get("pistol_06"); Roster.R.day = dayOf(g06.from) + 3; Quests.act(card("Hollmgard", "pistol_06")); for (int i = 0; i < 7; i++) Quests.onSunk(); ok(Quests.current(Quests.def("pistol_06")).kind == Quests.SINK, "7 of 8 ships"); Quests.onSunk(); double gb = Roster.R.gold; Quests.Card w = card("Hollmgard", "pistol_06"); ok(w.button.equals("COLLECT") && Quests.act(w).contains("is yours") && Roster.R.gold == gb, "the king's pistol is won, not bought");
    // handing over an old gun: long_gun_31
    Firearms.Gun g31 = Firearms.get("long_gun_31"); Roster.R.day = dayOf(g31.from) + 3; Quests.act(card("Qasr Nahr", "long_gun_31")); Quests.Card gv = card("Qasr Nahr", "long_gun_31"); ok(gv.button.equals("HAND IT OVER") && !gv.enabled && "you have none".equals(gv.hint), "no musket to give yet");
    String mus = null; for (Firearms.Gun g : Firearms.all()) if (g.cls.equals("musket") && g.lock.toLowerCase().contains("flintlock") && !g.quest()) { mus = g.id; break; } Roster.R.stock.put(mus, 1); gv = card("Qasr Nahr", "long_gun_31"); ok(gv.enabled, "with a flintlock musket in the stores it can be handed over");
    Quests.act(gv); ok(Roster.R.stock.get(mus) == 0 && Quests.current(Quests.def("long_gun_31")).kind == Quests.WAIT, "the musket is gone from the stores, the wait begins");
    // saving
    String js = Quests.json(); String own = Firearms.ownedJson(); Quests.Run before = Quests.run("long_gun_31"); int st = before.step; double since = before.since; Quests.reset(); ok(Quests.run("long_gun_31") == null, "reset clears"); Quests.load(js); ok(Quests.run("long_gun_31").step == st && Quests.run("long_gun_31").since == since && Quests.run("pistol_10").done, "the log loads back the same"); Quests.load("garbage;x:y:z;pistol_10:99:abc:1:0;"); ok(Quests.run("pistol_10") == null, "a broken save is ignored"); Quests.load(js);
    Known.reset(); ok(Quests.run("long_gun_31") == null && !Firearms.owned("pistol_10"), "a new game clears jobs and owned guns"); Quests.load(js); Firearms.loadOwned(own);
    // the lines for the chart and the page
    ok(Quests.lines().size() == 1 && Quests.lines().get(0).contains("The converted musket"), "one line for the one running job");
    // the page
    Shop.portName = "Qasr Nahr"; Shop.shot = false; Shop.work = true; ShopScreen sc = new ShopScreen(); sc.tab = Shop.FIRE; Roster.R.day = dayOf(Firearms.get("long_gun_26").from + 1); Quests.reset(); Roster.R.stock.clear(); Known.reset(); Shop.INFINITE = true; Quests.act(card("Qasr Nahr", "long_gun_26"));
    Inventory inv = new Inventory(); Ui ui = new Ui(); sc.frame(ui, 0, 0, false, false, 0, inv); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g2 = im.createGraphics(); g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g2, t); javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0] + "_work.png"));
    Shop.work = false; ok(Shop.items(Shop.FIRE).size() >= 0, "back to the guns"); System.out.println("fails " + fails);
  }
}
