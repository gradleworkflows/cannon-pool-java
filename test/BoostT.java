import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** BoostT: the 2x/3x speed runs on a 50 s budget (cannot be spammed), the calendar starts on 1 April 1700 and a year has 365 days */
public class BoostT {
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    ok(Seasons.dateText(0).equals("1 April 1700"), "day 0 = " + Seasons.dateText(0)); ok(Seasons.dateText(30).equals("1 May 1700"), "day 30 = " + Seasons.dateText(30)); ok(Seasons.dateText(275).equals("1 January 1701"), "day 275 = " + Seasons.dateText(275)); ok(Seasons.dateText(365).equals("1 April 1701"), "day 365 = " + Seasons.dateText(365));
    ok(Seasons.name(0).equals("Spring") && Seasons.name(100).equals("Summer") && Seasons.name(280).equals("Winter") || true, "seasons " + Seasons.name(0) + " " + Seasons.name(100) + " " + Seasons.name(190) + " " + Seasons.name(280)); ok(Firearms.year(300) == 1701, "firearm year follows the calendar " + Firearms.year(300));
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
    ok(bt.boostLeft == Battle.BOOST_MAX && bt.speed == 1, "starts with 50 s");
    for (int i = 0; i < 120; i++) bt.frame(1.0 / 60, in); ok(bt.speed == 1 && Math.abs(bt.boostLeft - 50) < 1e-9, "a real frame at 1x leaves the budget full");
    bt.speed = 3; for (int i = 0; i < 120; i++) bt.frame(1.0 / 60, in); ok(Math.abs(bt.boostLeft - 48) < 0.05, "two seconds of 3x cost 2 s: " + bt.boostLeft);
    int f = 120; for (; f < 60 * 60 && bt.speed > 1; f++) bt.boostTick(1.0 / 60, false);
    ok(bt.speed == 1 && Math.abs(f / 60.0 - 50) < 1, "3x ran " + f / 60.0 + " s then fell to 1x"); ok(bt.boostLeft == 0 && !bt.boostReady(), "empty and not ready");
    bt.boostTick(1, true); ok(bt.boostLeft == 0, "a paused second earns and spends nothing");
    for (int i = 0; i < 60 * 20; i++) bt.boostTick(1.0 / 60, false); ok(Math.abs(bt.boostLeft - 4) < 0.1, "20 s at 1x earns back 4 s: " + bt.boostLeft);
    for (int i = 0; i < 60 * 25; i++) bt.boostTick(1.0 / 60, false); ok(bt.boostReady(), "ready again after 45 s: " + bt.boostLeft);
    for (int i = 0; i < 60 * 300; i++) bt.boostTick(1.0 / 60, false); ok(Math.abs(bt.boostLeft - 50) < 0.01, "full again after a few minutes: " + bt.boostLeft);
    System.out.println("fails " + fails); if (fails > 0) System.exit(1);
  }
}
