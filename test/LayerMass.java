import cp.*; import java.nio.file.*;
public class LayerMass { public static void main(String[] a) throws Exception {
  java.util.List<cp.yard.Dsg.Ship> sh = cp.yard.Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.orig.json"))), "b", new int[1]);
  java.util.Map<String,Object> m = sh.get(0).design; Design d0 = Design.parse(cp.yard.Js.str(m)); System.out.println("no layers: stats mass " + cp.yard.Analysis.stats(d0).dry + " cost " + cp.yard.Analysis.stats(d0).cost);
  cp.yard.Lay.make(m, new double[] { 160, 100, 0 }); Design d1 = Design.parse(cp.yard.Js.str(m)); System.out.println("with layers (" + ((java.util.List<?>) m.get("layers")).size() + "): mass " + cp.yard.Analysis.stats(d1).dry + " cost " + cp.yard.Analysis.stats(d1).cost);
} }
