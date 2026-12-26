import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** frame-time spikes in a battle (simulation + scene update): HitchT [frames] [shipIndex]; prints the worst frames and where the time went in them */
public class HitchT {
  static volatile int cur = 0;
  public static void main(String[] a) throws Exception {
    int N = a.length > 0 ? Integer.parseInt(a[0]) : 3000; int si = a.length > 1 ? Integer.parseInt(a[1]) : 0;
    Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); String json = new String(Files.readAllBytes(Paths.get("res/ships.json")));
    Map<String, Object> root = Js.O(Js.parse(json)); Map<String, Object> d = Js.O(Js.O(Js.L(root.get("ships")).get(si)).get("design"));
    Dsg.Ship s = new Dsg.Ship(); s.name = "x"; s.design = d; s.saved = 0; Gallery.Entry e = Gallery.Entry.of(s);
    Rng.seedM32(5); Battle bt = new Battle(e.design, e.inv.clone(), e.cap, e.mirror, 1000, e.name, e.name); InputState in = new InputState();
    for (int f = 0; f < 120; f++) { in.cx = 900; in.cy = 300; bt.frame(1.0 / 60, in); }
    final Thread main = Thread.currentThread(); final ArrayList<Object[]> smp = new ArrayList<>(); final boolean[] go = { true };
    Thread sm = new Thread(() -> { while (go[0]) { try { Thread.sleep(1); } catch (Exception x) { return; } StackTraceElement[] st = main.getStackTrace(); StringBuilder k = new StringBuilder(); int c = 0; for (StackTraceElement q : st) if (q.getClassName().startsWith("cp.") && c++ < 4) k.append(q.getClassName().replace("cp.", "")).append('.').append(q.getMethodName()).append(':').append(q.getLineNumber()).append(" < "); synchronized (smp) { smp.add(new Object[] { cur, k.toString() }); } } }); sm.setDaemon(true); sm.start();
    double[] ms = new double[N]; long gc0 = 0; for (java.lang.management.GarbageCollectorMXBean g : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) gc0 += g.getCollectionTime();
    for (int f = 0; f < N; f++) { cur = f; in.mouse = f % 120 < 60; in.cx = 900 + 200 * Math.sin(f * 0.01); in.cy = 300; long t0 = System.nanoTime(); bt.frame(1.0 / 60, in); ms[f] = (System.nanoTime() - t0) / 1e6; }
    go[0] = false; long gc1 = 0; for (java.lang.management.GarbageCollectorMXBean g : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) gc1 += g.getCollectionTime();
    double[] so = ms.clone(); Arrays.sort(so); double sum = 0; for (double x : ms) sum += x;
    System.out.printf("frames %d avg %.2f ms p50 %.2f p99 %.2f p999 %.2f max %.2f; over 16.6: %d over 25: %d; gc %d ms%n", N, sum / N, so[N / 2], so[(int) (N * 0.99)], so[(int) (N * 0.999)], so[N - 1], Arrays.stream(ms).filter(x -> x > 16.6).count(), Arrays.stream(ms).filter(x -> x > 25).count(), gc1 - gc0);
    { HashMap<String, Integer> c = new HashMap<>(); int tot = 0; synchronized (smp) { for (Object[] o : smp) if ((Integer) o[0] >= 600) { tot++; String k = (String) o[1]; if (k.contains("Break.")) c.merge(k.split(" < ")[0], 1, Integer::sum); } }
      System.out.println("samples " + tot); c.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(8).forEach(en -> System.out.println("  " + en.getValue() + "  " + en.getKey())); }
    Integer[] idx = new Integer[N]; for (int i = 0; i < N; i++) idx[i] = i; Arrays.sort(idx, (x, y) -> Double.compare(y < 600 ? -1 : ms[y], x < 600 ? -1 : ms[x]));
    for (int r = 0; r < 12; r++) { int f = idx[r]; HashMap<String, Integer> c = new HashMap<>(); synchronized (smp) { for (Object[] o : smp) if ((Integer) o[0] == f) c.merge((String) o[1], 1, Integer::sum); }
      String best = ""; int bn = 0; for (Map.Entry<String, Integer> en : c.entrySet()) if (en.getValue() > bn) { bn = en.getValue(); best = en.getKey(); } System.out.printf("frame %d: %.1f ms  top: %s (%d samples)%n", f, ms[f], best, bn); }
  }
}
