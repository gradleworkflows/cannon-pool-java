import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** Prof: where the frame time goes (sampling profiler on a crewed duel). args: seconds of game to run (default 40) */
public class Prof {
  static Design withBeds(JsonValue j) { return withBeds(j, 0); }
  @SuppressWarnings("unchecked") static Design withBeds(JsonValue j, int guns) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m);
    if (guns > 0) { List<Object> ms = (List<Object>) m.get("mounts"); int n0 = ms.size(); for (int i = 0; ms.size() < guns; i++) { Map<String, Object> c = new LinkedHashMap<>((Map<String, Object>) ms.get(i % n0)); double k = 1 + i / n0; c.put("x", ((Number) c.get("x")).doubleValue() + (i % 2 == 0 ? 1 : -1) * 4 * k); ms.add(c); } }
    return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); int si = a.length > 1 ? Integer.parseInt(a[1]) : 0, gn = a.length > 2 ? Integer.parseInt(a[2]) : 0; JsonValue sa = r.get("ships").get(si), sb = r.get("ships").get(1);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design"), gn), inv, sa.getInt("invCap"), withBeds(sb.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int N = (a.length > 0 ? Integer.parseInt(a[0]) : 40) * 60; for (int f = 0; f < 900; f++) { in.mouse = (f / 90) % 2 == 0; bt.frame(1.0 / 60, in); }
    final Thread main = Thread.currentThread(); final HashMap<String, Integer> top = new HashMap<>(), incl = new HashMap<>(); final int[] n = { 0 }; final boolean[] run = { true }; final long[] fs0 = { 0 };
    Thread sm = new Thread(() -> { while (run[0]) { try { Thread.sleep(2); } catch (Exception e) { return; } StackTraceElement[] st = main.getStackTrace(); if (st.length == 0) continue; if (System.nanoTime() - fs0[0] < 10_000_000L) continue; n[0]++;
      String t = st[0].getClassName() + "." + st[0].getMethodName(); { String cpf = ""; for (StackTraceElement e : st) if (e.getClassName().startsWith("cp.")) { cpf = e.getClassName() + "." + e.getMethodName() + ":" + e.getLineNumber(); break; } t += "  <- " + cpf; } top.merge(t, 1, Integer::sum); HashSet<String> seen = new HashSet<>(); for (StackTraceElement e : st) if (e.getClassName().startsWith("cp.")) { String k = e.getClassName() + "." + e.getMethodName(); if (seen.add(k)) incl.merge(k, 1, Integer::sum); } } });
    sm.setDaemon(true); sm.start(); int slow = 0; ArrayList<String> sl = new ArrayList<>(); double sg = 0, ss = 0, worst = 0; long t0 = System.nanoTime(); int cnt = 0;
    for (int f = 0; f < N; f++) { in.mouse = (f / 90) % 2 == 0; long q = System.nanoTime(); fs0[0] = q; bt.frame(1.0 / 60, in); double ms = (System.nanoTime() - q) / 1e6; sg += bt.tGame; ss += bt.tScene; worst = Math.max(worst, ms); cnt++; if (ms > 16) { slow++; sl.add(f + ":" + (int) ms + "ms(g" + (int) bt.tGame + ",s" + (int) bt.tScene + ")"); } }
    run[0] = false; try { java.lang.reflect.Field fs = Battle.class.getDeclaredField("scene"); fs.setAccessible(true); SceneView sv = (SceneView) fs.get(bt); int runsT = 0, vT = 0;
      for (java.lang.reflect.Field f : SceneView.class.getFields()) if (f.getType() == Batch2.class) { Batch2 b2 = (Batch2) f.get(sv); HashSet<String> ks = new HashSet<>(); for (Batch2.Run ru : b2.runs) ks.add(ru.tex); System.out.println("batch " + f.getName() + ": " + b2.n + " verts, " + b2.runs.size() + " runs (draw calls), " + ks.size() + " distinct pictures"); runsT += b2.runs.size(); vT += b2.n; }
      for (SceneView.ShipDraw sd : sv.ships) for (Batch2 b2 : new Batch2[] { sd.v.stat, sd.v.dyn }) { HashSet<String> ks = new HashSet<>(); for (Batch2.Run ru : b2.runs) ks.add(ru.tex); System.out.println("ship batch: " + b2.n + " verts, " + b2.runs.size() + " runs, " + ks.size() + " pictures"); runsT += b2.runs.size(); vT += b2.n; }
      System.out.println("TOTAL " + vT + " verts, " + runsT + " draw calls"); } catch (Exception e) { System.out.println("no scene: " + e); } double tot = (System.nanoTime() - t0) / 1e6;
    System.out.printf("%d frames: %.2f ms avg (game %.2f, scene %.2f), worst %.1f ms%n", cnt, tot / cnt, sg / cnt, ss / cnt, worst);
    System.out.println("frames over 16 ms: " + slow + " " + sl.subList(0, Math.min(25, sl.size())));
    System.out.println("--- self time"); top.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(18).forEach(e -> System.out.printf("%5.1f%% %s%n", 100.0 * e.getValue() / n[0], e.getKey()));
    System.out.println("--- inclusive (cp.*)"); incl.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(34).forEach(e -> System.out.printf("%5.1f%% %s%n", 100.0 * e.getValue() / n[0], e.getKey()));
  }
}
