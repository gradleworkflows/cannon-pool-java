import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** how long one yard frame, and the info panel alone, take (the float test excluded: it runs on its own thread):  YardPerf [ship] */
public class YardPerf {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); int w = a.length > 0 ? Integer.parseInt(a[0]) : 0;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String st = r.get("ships").get(w).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    Yard y = new Yard(h); YIn in = new YIn(); Ui ui = new Ui(); y.in = in;
    for (int i = 0; i < 80; i++) { y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }          // warm up (and let the float test finish)
    Thread.sleep(1500);
    final Thread main = Thread.currentThread(); final java.util.Map<String, Integer> hot = new java.util.HashMap<>(); final boolean[] run = { true };
    Thread smp = new Thread(() -> { while (run[0]) { StackTraceElement[] stk = main.getStackTrace(); String top = null; for (StackTraceElement e : stk) if (e.getClassName().startsWith("cp.")) { top = e.getClassName() + "." + e.getMethodName(); break; } if (top != null) { if (top.equals("cp.Geo.ptNearPoly") || top.equals("cp.Design.parse") || top.equals("cp.yard.Js.w")) { StringBuilder pth = new StringBuilder(top); int c = 0; for (StackTraceElement e : stk) if (e.getClassName().startsWith("cp.") && c++ > 0 && c < 6) pth.append(" < ").append(e.getClassName().replace("cp.", "")).append(".").append(e.getMethodName()); top = pth.toString(); } hot.merge(top, 1, Integer::sum); } try { Thread.sleep(2); } catch (Exception ex) { } } }); smp.setDaemon(true); smp.start();
    long t0 = System.nanoTime(); int N = 200; for (int i = 0; i < N; i++) { y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); } long t1 = System.nanoTime();
    run[0] = false; hot.entrySet().stream().sorted((p1, p2) -> p2.getValue() - p1.getValue()).limit(12).forEach(e -> System.out.println("   " + e.getValue() + "  " + e.getKey()));
    long t2 = System.nanoTime(); for (int i = 0; i < N; i++) y.canSailNow(); long t3 = System.nanoTime();
    System.out.println("hit " + YardDraw.HIT + " miss " + YardDraw.MISS); System.out.printf("whole yard frame %.2f ms   info panel alone %.2f ms (per frame)%n", (t1 - t0) / 1e6 / N, (t3 - t2) / 1e6 / N);
  }
}
