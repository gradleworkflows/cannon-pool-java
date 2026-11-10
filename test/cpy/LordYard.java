package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class LordYard {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Dsg.Ship s = g.ships.get(0); final String st = Js.str(s.design);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery gg) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    Yard y = new Yard(h); YIn in = new YIn(); y.in = in; Ui ui = new Ui(); for (int i = 0; i < 4; i++) { y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
    System.out.println("blocks " + y.count("blocks") + " mounts " + y.count("mounts") + " flash: " + y.flashMsg + " stairs " + y.count("stairs")); System.out.println("OK");
  }
}
