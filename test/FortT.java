import cp.*;
import cp.draw.*;
import com.badlogic.gdx.utils.*;
import java.nio.file.*;
import java.util.*;

/** FortT : a fort on an island does not move or float away, its guns can fire at ships, ships can hit it */
public class FortT {
  static int bad = 0; static void ck(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) bad++; }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Weapon.load();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    Design foe = Design.from(sa.get("mirror")); int[] inv = new int[Data.AMMO_ITEMS.length]; Arrays.fill(inv, 200);
    Fort f = Fort.sample(); Design d = f.toDesign(); ck("a fort design is marked fixed with a garrison", d.fort && d.garrison == f.garrison && d.blocks.size() >= 1 + f.walls.size() + f.towers.size() && d.mounts.size() == f.guns.size());
    Game.PEACE = false; Creatures.EVERYWHERE = false; Game.initFort(d, Arrays.asList(new Game.Slot(foe, "Enemy", false)), new double[] { f.shoreX() + 300 }, inv, 1000);
    World S = World.S; Body p = S.player; double x0 = p.x, y0 = p.y, ang0 = p.ang; ck("the fort is the player's body and does not float", p.fixed && p.player && S.vsFoes.size() == 1);
    int hit0 = 0; Game.Input in = new Game.Input(); double hp0 = Game.fortStrength(p), foeHp0 = S.vsFoes.get(0).hullFrac();
    for (int i = 0; i < 60 * 90; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); }
    ck("the fort stays where it was put (" + String.format("%.2f %.2f %.4f", p.x - x0, p.y - y0, p.ang - ang0) + ")", Math.abs(p.x - x0) < 1e-6 && Math.abs(p.y - y0) < 1e-6 && Math.abs(p.ang - ang0) < 1e-6);
    ck("the enemy ship fired at the fort (walls " + String.format("%.3f", Game.fortStrength(p)) + ")", Game.fortStrength(p) < hp0 || S.vsFoes.get(0).sunk);
    ck("the fort's guns fired back (enemy hull " + String.format("%.3f", S.vsFoes.get(0).hullFrac()) + ")", S.vsFoes.get(0).hullFrac() < foeHp0 || S.vsFoes.get(0).sunk);
    System.out.println("fort crew system: squad " + (p.squad != null) + " beds " + (p.idz == null ? -1 : p.idz.beds.size()));
    Design foeL = Design.from(sa.get("design")); Game.Slot sl = new Game.Slot(foeL, "Left", false); sl.left = true; Game.initFort(f.toDesign(), Arrays.asList(sl), new double[] { f.shoreX() + 300 }, inv, 1000);
    S = World.S; p = S.player; Body lf = S.vsFoes.get(0); ck("a left-side enemy starts left of the fort (" + (int) (lf.x - p.x) + ")", lf.x < p.x - 1000); hp0 = Game.fortStrength(p); foeHp0 = lf.hullFrac();
    for (int i = 0; i < 60 * 90; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); }
    ck("the left enemy and the fort fought (walls " + String.format("%.3f hull %.3f", Game.fortStrength(p), lf.hullFrac()) + ")", Game.fortStrength(p) < hp0 || lf.hullFrac() < foeHp0 || lf.sunk);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
