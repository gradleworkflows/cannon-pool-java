import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
public class PokeTest {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.refresh(true); System.out.println("mounts after load " + y.count("mounts") + " (design had " + ((List<?>) sh.get(0).design.get("mounts")).size() + ")");
    y.sync(); Design d = y.td; int best = -1; double gap = 1e9; double bx = 0, by = 0;
    for (Design.Deck lo : d.decks) for (Design.Deck up : d.decks) { if (up == lo) continue; double x = (Math.max(lo.x0, up.x0) + Math.min(lo.x1, up.x1)) / 2; if (Math.min(lo.x1, up.x1) - Math.max(lo.x0, up.x0) < 40) continue; double g = Interior.dkTop(lo, x) - (Interior.dkTop(up, x) + Interior.dkT(up, x)); if (g > 4 && g < gap) { gap = g; bx = x; by = Interior.dkTop(lo, x); } }
    System.out.printf("tight spot x=%.0f deckTop=%.1f gap=%.1f%n", bx, by, gap);
    LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", bx); nm.put("y", by); nm.put("type", 4.0); y.list("mounts").add(nm); int before = y.count("mounts"); y.refresh(true); System.out.println("deck gun in a low room: mounts " + before + " -> " + y.count("mounts"));
    Method w = Class.forName("cp.yard.Poke").getDeclaredMethod("why", Design.class, Design.Mount.class); w.setAccessible(true);
    for (double lift : new double[] { 0, 30, 45, 55 }) { Design.Mount mm = new Design.Mount(); mm.x = bx; mm.y = by - lift; mm.type = 4; System.out.println("gun lifted " + lift + " -> " + w.invoke(null, d, mm)); }
    int n0 = d.mounts.size(), bad = 0; for (Design.Mount q : d.mounts) if (w.invoke(null, d, q) != null) bad++; System.out.println("galleon guns poking: " + bad + " of " + n0);
  }
}
