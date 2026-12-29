import cp.*; import cp.yard.*; import java.util.*; import java.nio.file.*;
public class AdviceTest { public static void main(String[] a) throws Exception {
  Map<String,Object> d = (Map<String,Object>) ((Map<String,Object>) Js.parse(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.orig.json"))))).get("design");
  double hb = Double.parseDouble(a[0]); double len = 1382, h = 6.5*26;
  double[][] sets = { {0}, {0, 100, 160}, {0, 60, 130, 160}, {0, 20, 40, 160} };
  for (double[] zs : sets) { Lay.make(d, zs); System.out.println("layers " + Arrays.toString(zs));
    for (LayerAdvice.Note n : LayerAdvice.advise(d, len, h, hb, 4.5)) System.out.println("  " + n.level + " " + n.text); }
}}
