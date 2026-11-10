import cp.yard.*;
import java.util.*;
import java.nio.file.*;

/** Gallery file -> Java seaD / mirror / ammo versus the JS game's own output (tools/export_ships.js). args: gallery.json ref.json */
public class YardTest {
  static int fails = 0, checks = 0;
  static void cmp(String path, Object a, Object b) {
    checks++;
    if (a instanceof Map || b instanceof Map) {
      Map<String, Object> A = Js.O(a), B = Js.O(b); if (A == null || B == null) { fail(path, a, b); return; }
      HashSet<String> ks = new HashSet<>(A.keySet()); ks.addAll(B.keySet());
      for (String k : ks) { Object x = A.get(k), y = B.get(k); if (x == null && y == null) continue; if (x == null || y == null) { if (isEmptyish(x == null ? y : x)) continue; fail(path + "." + k, x, y); continue; } cmp(path + "." + k, x, y); }
    } else if (a instanceof List || b instanceof List) {
      List<Object> A = Js.L(a), B = Js.L(b); if (A == null || B == null || A.size() != B.size()) { fail(path + "[len]", A == null ? a : A.size(), B == null ? b : B.size()); return; }
      for (int i = 0; i < A.size(); i++) cmp(path + "[" + i + "]", A.get(i), B.get(i));
    } else if (a instanceof Double && b instanceof Double) { double x = (Double) a, y = (Double) b; if (Math.abs(x - y) > 1e-6 * Math.max(1, Math.abs(y))) fail(path, a, b); }
    else if (!Objects.equals(a, b)) fail(path, a, b);
  }
  static boolean isEmptyish(Object o) { return false; }
  static void fail(String p, Object a, Object b) { fails++; if (fails < 25) System.out.println("FAIL " + p + " java=" + a + " js=" + b); }
  public static void main(String[] args) throws Exception {
    List<Dsg.Ship> ships = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get(args[0]))), "x.json", null);
    Map<String, Object> ref = Js.O(Js.parse(new String(Files.readAllBytes(Paths.get(args[1])))));
    List<Object> rs = Js.L(ref.get("ships"));
    cmp("count", (double) ships.size(), (double) rs.size());
    for (int i = 0; i < Math.min(ships.size(), rs.size()); i++) {
      Dsg.Ship s = ships.get(i); Map<String, Object> r = Js.O(rs.get(i));
      Map<String, Object> d = Sea.seaD(s.design);
      cmp(s.name + ".design", Js.parse(Js.str(d)), r.get("design"));
      cmp(s.name + ".mirror", Js.parse(Js.str(Sea.seaD(Dsg.mirrorDesign(s.design)))), r.get("mirror"));
      int[] inv = Dsg.ammoLoadout(s.design); List<Object> L = new ArrayList<>(); for (int v : inv) L.add((double) v);
      cmp(s.name + ".inv", L, r.get("inv")); cmp(s.name + ".invCap", (double) Dsg.ammoCapacity(s.design)[3], r.get("invCap"));
    }
    System.out.println((fails == 0 ? "PASS " : "FAIL ") + checks + " checks, " + fails + " failures");
  }
}
