import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class SmallT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(9); int ty = Integer.parseInt(a[1]);
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry E = Gallery.Entry.of(g.ships.get(0));
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(2);
    int[] inv = new int[Data.AMMO_ITEMS.length]; Arrays.fill(inv, 50);
    Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, 2000, E.design, 3200, "A", "B"); InputState in = new InputState(); World S = World.S; Body p = S.player;
    for (int f = 0; f < 12; f++) bt.frame(1 / 60.0, in); Body en = S.vsEnemy; Body.Gun gn = p.cannons.get(0); gn.type = ty; Data.Cannon ct = Data.CANNONS[ty]; Data.Ammo am = Data.AMMO_ITEMS[0];
    int n0 = 0; double hp0 = 0; for (Body.Blk k : en.blocks) if (k.alive) { n0++; hp0 += k.hp; }
    int shots = 0; for (int i = 0; i < 10; i++) { gn.aim = -(8 + i * 0.7); double spd = am.spd * ct.spd * Data.VMUL * Ballistics.dragFor(ct, am)[1] * 1000; Combat.fire(p, gn, 0, spd, gn.aim); shots++; for (int f = 0; f < 15; f++) bt.frame(1 / 60.0, in); }
    for (int f = 0; f < 600; f++) bt.frame(1 / 60.0, in);
    int n1 = 0; double hp1 = 0; for (Body.Blk k : en.blocks) if (k.alive) { n1++; hp1 += k.hp; }
    System.out.println(ct.name + " cal " + ct.cal + " x" + shots + ": blocks " + n0 + " -> " + n1 + " hp lost " + (int) (100 * (hp0 - hp1) / hp0) + "%");
  }
}
