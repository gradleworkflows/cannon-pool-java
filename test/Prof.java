import java.util.*;
/** a tiny sampling profiler: Prof.start(thread) ... Prof.stop() prints the busiest methods */
public class Prof {
  static volatile boolean on; static final HashMap<String, Integer> top = new HashMap<>(), incl = new HashMap<>(); static Thread t; static int samples;
  public static void start(Thread target) { on = true; samples = 0; top.clear(); incl.clear(); t = new Thread(() -> { while (on) { StackTraceElement[] st = target.getStackTrace(); if (st.length > 0) { samples++; String k = st[0].getClassName() + "." + st[0].getMethodName() + ":" + st[0].getLineNumber(); top.merge(k, 1, Integer::sum); HashSet<String> seen = new HashSet<>(); for (StackTraceElement e : st) if (e.getClassName().startsWith("cp.") && seen.add(e.getClassName() + "." + e.getMethodName())) incl.merge(e.getClassName() + "." + e.getMethodName(), 1, Integer::sum); } try { Thread.sleep(5); } catch (InterruptedException e) { return; } } }); t.setDaemon(true); t.start(); }
  public static void stop() { on = false; System.out.println("samples " + samples); top.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8).forEach(e -> System.out.println("  self " + e.getValue() + "  " + e.getKey())); incl.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(14).forEach(e -> System.out.println("  incl " + e.getValue() + "  " + e.getKey())); }
}
