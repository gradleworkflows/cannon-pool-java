import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class GalleonHit {
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Design d = Design.from(r.get("ships").get(0).get("design")); Body b = Body.make(d, 0);
    double[] hp = new double[b.blocks.size()]; int i = 0, mastN = 0; double mastHp = 0; double tot = 0;
    for (Body.Blk bl : b.blocks) { hp[i++] = bl.maxHp; tot += bl.maxHp; }
    Arrays.sort(hp); System.out.printf("galleon: %d hull blocks, hp min %.0f median %.0f max %.0f, total %.0f%n", hp.length, hp[0], hp[hp.length / 2], hp[hp.length - 1], tot);
    for (Mast m : b.masts) { mastN++; mastHp += m.hp; } System.out.printf("%d masts, hp %.0f each avg; cannons hp: ", mastN, mastHp / Math.max(1, mastN));
    double ch = 0; int cn = 0; for (Body.Gun g : b.cannons) { ch += g.hp; cn++; } System.out.printf("%d guns avg hp %.0f%n", cn, ch / Math.max(1, cn));
    int[] ids = { 2, 5, 4, 41, 36, 35 }; Data.Ammo[] am = { Data.AMMO[0], Data.AMMO[1] };
    for (int id : ids) { Data.Cannon c = Data.CANNONS[id]; for (Data.Ammo m : am) { if ((m.mask & c.cls) == 0) continue; System.out.printf("%-26s %-11s per hit on hull %.0f  (at 650 px range; x%.2f at 1300 px)  on mast %.0f  on a gun %.0f%n", c.name, m.name, m.dmg * 1 * m.hull * c.dmg * Data.DMG_MUL, 2.0, m.dmg * 1.2 * (Double.isNaN(m.mast) ? 1 : m.mast) * c.dmg * Data.DMG_MUL, m.dmg * m.can * c.dmg * Data.DMG_MUL); } }
  }
}
