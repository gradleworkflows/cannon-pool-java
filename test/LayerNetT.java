import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
public class LayerNetT {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.refresh(true); System.out.println("mounts after load " + y.count("mounts") + " (design had " + ((List<?>) sh.get(0).design.get("mounts")).size() + ")");
    y.sync(); Map<String,Object> dm = y.d; Lay.make(dm, new double[] { 0, 39, 78 }); y.refresh(true); y.sync(); System.out.println("layers " + Lay.count(dm) + " depth " + Lanes.depthM(y.td) + " m, lanes " + Lanes.of(y.td));
    java.lang.reflect.Field fi = Yard.class.getDeclaredField("ig"); fi.setAccessible(true); Object ig = fi.get(y); Class<?> yi = ig.getClass(); java.lang.reflect.Method en = yi.getDeclaredMethod("enter"); en.setAccessible(true); en.invoke(ig); y.setTool("ldoor"); y.sync(); Design d = y.td; double[] bx = y.hullBox(); int ok = 0;
    java.lang.reflect.Method m2 = yi.getDeclaredMethod("addLDoor", Design.class, double[].class); m2.setAccessible(true);
    for (double x = bx[0] + 40; x < bx[1] - 40 && ok < 3; x += 60) { int b = y.count("ldoors"); for (double yy = bx[2]; yy < bx[3]; yy += 15) { y.sync(); m2.invoke(ig, y.td, new double[] { x, yy }); if (y.count("ldoors") > b) { ok++; break; } } }
    y.sync(); String json = y.snap(); Files.write(Paths.get("/tmp/layered.json"), json.getBytes("UTF-8")); Design full = Design.parse(json); LayerNet net = LayerNet.of(full);
    System.out.println("layers " + (net == null ? "none" : net.count() + " centre " + net.centre) + " links " + (net == null ? 0 : net.links.size()));
    if (net == null) return; for (int i = 0; i < net.count(); i++) System.out.println(" layer " + i + (net.nav[i] == null ? " (no walking)" : " nodes " + net.nav[i].nodes.size() + " doors " + net.lay[i].ldoors.size()));
    for (LayerNet.Link L : net.links) System.out.println(" link layer " + L.la + " node " + L.a + " <-> layer " + L.lb + " node " + L.b + " w " + L.w + " lanes " + L.lanes);
    // routes: from a centre-layer floor node to a node in every other walking layer
    int rok = 0, tot = 0; Nav cn = net.nav[net.centre];
    for (int lb = 0; lb < net.count(); lb++) { if (net.nav[lb] == null || lb == net.centre) continue; for (int tries = 0; tries < 6; tries++) { int na = (int) (Math.abs(Math.sin(tries * 7.1)) * (cn.nodes.size() - 1)), b = (int) (Math.abs(Math.cos(tries * 3.3)) * (net.nav[lb].nodes.size() - 1)); tot++; int[][] r = net.route(net.centre, na, lb, b); if (r != null) { rok++; int cr = 0; for (int s = 1; s < r.length; s++) if (r[s][0] != r[s - 1][0]) cr++; if (tries == 0) System.out.println(" route centre->" + lb + ": " + r.length + " steps, " + cr + " door crossing(s)"); } } }
    for (LayerNet.Link A : net.links) for (LayerNet.Link B : net.links) { int[][] r = net.route(A.la, A.a, B.lb, B.b); System.out.println(" link node " + A.a + " (layer " + A.la + ") -> link node " + B.b + " (layer " + B.lb + "): " + (r == null ? "NO WAY" : r.length + " steps")); }
    System.out.println("routes found " + rok + " of " + tot);
  }
}
