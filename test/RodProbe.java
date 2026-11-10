import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
import com.badlogic.gdx.utils.*;
public class RodProbe {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    int iron = Timbers.STRUCT_MATS.size() - 1; System.out.println("iron idx " + iron + " name " + Timbers.structOf(iron).name + " h " + Timbers.structOf(iron).h + " oak h " + Timbers.structOf(Timbers.OAK).h + " load " + Interior.intLoadMul(Timbers.OAK));
    final double K = Double.parseDouble(System.getProperty("k", "5")); Forge.Gun fg = Forge.template(Integer.getInteger("tpl", 0)); fg.metal = "steel"; for (double[] q : fg.prof) { q[0] *= K; q[1] *= K; } fg.bore *= K; fg.breech *= K; fg.trun *= K; fg.ball = -1; fg.cx0 = -1; fg.cx1 = -1; fg.bp.clear(); fg.fix(); fg.name = "Huge"; Forge.add(fg); Forge.rebuild(fg); Data.Cannon hc = Data.CANNONS[fg.slot]; System.out.printf("HUGE slot %d len %.0f wid %.0f mass %.2f weight %.0f recoil %.0f%n", fg.slot, hc.len, hc.wid, hc.mass, Interior.gunWeight(hc), Interior.gunRecoil(hc));
    for (int gun : new int[] { 11, fg.slot }) for (String hullMat : new String[] { "oak", "iron" }) for (int nb : new int[] { 0, 2, 6, 12 }) {
      Map<String, Object> d = Js.O(Js.parse(st)); List<Object> bl = Js.L(d.get("blocks")); for (Object o : bl) { Js.O(o).put("mat", hullMat); }
      Design td0 = Design.parse(Js.str(d)); double[] col = Interior.hullColumn(td0, 0); double x0 = 0; 
      double top = col[0], bot = col[1]; double dy = top + 30;
      List<Object> decks = new ArrayList<>(); Map<String, Object> dk = new LinkedHashMap<>(); dk.put("x0", -120.0); dk.put("x1", 120.0); dk.put("y", dy); dk.put("t", 12.0); dk.put("w", (double) iron); decks.add(dk); d.put("decks", decks);
      List<Object> bm = new ArrayList<>(); for (int i = 0; i < nb; i++) { double x = -100 + 200.0 * i / Math.max(1, nb - 1); if (nb == 1) x = 0; double[] c = Interior.hullColumn(td0, x); if (c == null) continue; Map<String, Object> b = new LinkedHashMap<>(); b.put("a", Js.pt(x, dy + 12)); b.put("b", Js.pt(x, c[1] - 1)); b.put("t", Double.parseDouble(System.getProperty("bt", "24"))); b.put("w", (double) iron); bm.add(b); } d.put("beams", bm);
      List<Object> ms = new ArrayList<>(); Map<String, Object> m = new LinkedHashMap<>(); m.put("x", 0.0); m.put("y", dy); m.put("type", (double) gun); ms.add(m); d.put("mounts", ms);
      Design td = Design.parse(Js.str(d)); if (td.mounts.isEmpty()) { System.out.println("no mount"); continue; }
      td.mounts.get(0).y = dy; Struct.Support s = Struct.gunSupport(td, 0);
      System.out.printf("gun %d hull %s beams %2d: kind %s ratio %.2f (static %.2f) load %.0f weak %s%n", gun, hullMat, nb, s.kind, s.ratio, s.staticRatio, s.load, s.weak == null ? "-" : s.weak.k);
    }
  }
}
