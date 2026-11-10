import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
import com.badlogic.gdx.utils.*;
public class MortProbe {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    double K = Double.parseDouble(System.getProperty("k", "4"));
    Forge.Gun fg = Forge.template(3); fg.metal = "steel"; for (double[] q : fg.prof) { q[0] *= K; q[1] *= K; } fg.bore *= K; fg.breech *= K; fg.trun *= K; fg.ball = -1; fg.cx0 = -1; fg.cx1 = -1; fg.bp.clear(); fg.fix(); fg.name = "Fat"; Forge.add(fg); Forge.rebuild(fg); Data.Cannon hc = Data.CANNONS[fg.slot];
    System.out.printf("FAT slot %d len %.0f wid %.0f ph %.0f mass %.2f weight %.0f recoil %.0f emin %.0f decks %.0f%n", fg.slot, hc.len, hc.wid, hc.ph, hc.mass, Interior.gunWeight(hc), Interior.gunRecoil(hc), hc.emin, hc.decks);
    Map<String, Object> d = Js.O(Js.parse(st)); List<Object> ms = Js.L(d.get("mounts")); System.out.println("starter mounts " + ms.size() + " beams " + Js.L(d.get("beams")).size() + " decks " + Js.L(d.get("decks")).size());
    for (int i = 0; i < ms.size(); i++) { Map<String, Object> m = Js.O(ms.get(i)); m.put("type", (double) fg.slot); }
    int iron = Timbers.STRUCT_MATS.size() - 1; double dtk = Double.parseDouble(System.getProperty("dt", "0")), btk = Double.parseDouble(System.getProperty("bt", "0"));
    if (dtk > 0) for (Object o : Js.L(d.get("decks"))) { Map<String, Object> k = Js.O(o); k.put("w", (double) iron); k.put("t", dtk); }
    if (btk > 0) for (Object o : Js.L(d.get("beams"))) { Map<String, Object> k = Js.O(o); k.put("w", (double) iron); k.put("t", btk); }
    if (System.getProperty("hull") != null) for (Object o : Js.L(d.get("blocks"))) Js.O(o).put("mat", System.getProperty("hull"));
    Design td = Design.parse(Js.str(d));
    { Struct.Model M = Struct.structOfDesign(td); Struct.Node nd = M.nodes.get(100); System.out.printf("node100 x %.0f y %.0f h %.1f t %.1f cap %.0f floor %s colCap %.0f ; floorCap(x) %.0f hullThick %.2f%n", nd.x, nd.y, nd.h, nd.t, nd.anc.cap, nd.anc.floor, nd.colCap, Interior.floorCap(td, nd.x), td.hullThick()); int c = 0; for (Struct.Mem m : M.mem) if (m.n0 == 100 || m.n1 == 100) System.out.println("  mem " + m.k + " t " + m.t); }
    for (int i = 0; i < Math.min(5, td.mounts.size()); i++) { Struct.Support s = Struct.gunSupport(td, i); System.out.printf("mount %d band %s: kind %s ratio %.2f static %.2f weak %s%n", i, td.mounts.get(i).band, s.kind, s.ratio, s.staticRatio, s.weak == null ? "-" : s.weak.k + "#" + s.weak.i); }
  }
}
