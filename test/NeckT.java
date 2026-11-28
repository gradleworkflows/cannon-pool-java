import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a big piece hanging on a narrow neck must be set to break off; a wide joint must hold. NeckT */
public class NeckT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  static int hangs(double neckTotal) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Body b = Body.make(Design.from(r.get("ships").get(0).get("design")), 0); b.links = null; Break.buildLinks(b);
    double[] xs = new double[b.blocks.size()]; for (int i = 0; i < xs.length; i++) xs[i] = Geo.polyCentroid(b.blocks.get(i).pts)[0]; double[] sx = xs.clone(); Arrays.sort(sx); double cut = sx[sx.length / 2];
    double cross = 0; for (double[] l : b.links) if ((xs[(int) l[0]] < cut) != (xs[(int) l[1]] < cut)) cross += l[2];
    double[] big = null; for (double[] l : b.links) if ((xs[(int) l[0]] < cut) != (xs[(int) l[1]] < cut)) { if (big == null || l[2] > big[2]) big = l; } for (double[] l : b.links) if ((xs[(int) l[0]] < cut) != (xs[(int) l[1]] < cut)) l[2] = l == big ? neckTotal : 0;
    int nc = 0; for (double[] l : b.links) if ((xs[(int) l[0]] < cut) != (xs[(int) l[1]] < cut)) nc++; System.out.println("  cross links " + nc + " were " + cross + " blocks " + b.blocks.size()); int alive0 = 0; for (Body.Blk k : b.blocks) if (k.alive) alive0++; Break.integrity(b); int alive1 = 0; for (Body.Blk k : b.blocks) if (k.alive) alive1++; return (b.hang == null ? 0 : b.hang.size()) + (alive0 - alive1);
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    must(hangs(8) > 0, "a half ship on a neck of 8 px is set to break off");
    must(hangs(40) > 0, "a half ship on a neck of 40 px is set to break off (it used to stay)");
    must(hangs(1500) == 0, "a half ship on a wide joint holds");
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); for (int h = 0; h < r.get("ships").size; h++) { Body b = Body.make(Design.from(r.get("ships").get(h).get("design")), 0); int a0 = 0; for (Body.Blk k : b.blocks) if (k.alive) a0++; Break.integrity(b); int a1 = 0; for (Body.Blk k : b.blocks) if (k.alive) a1++; must(a0 == a1 && (b.hang == null || b.hang.isEmpty()), "an undamaged hull " + h + " keeps every piece (hangs " + (b.hang == null ? 0 : b.hang.size()) + ")"); }
    // the same joint (40 px) holds a small stub but not a big blob far out: weight and lever count
    for (int pass = 0; pass < 2; pass++) {
      Body b = Body.make(Design.from(r.get("ships").get(0).get("design")), 0); b.links = null; Break.buildLinks(b); int n = b.blocks.size(); double[] xs = new double[n]; for (int i = 0; i < n; i++) xs[i] = Geo.polyCentroid(b.blocks.get(i).pts)[0];
      Integer[] idx = new Integer[n]; for (int i = 0; i < n; i++) idx[i] = i; Arrays.sort(idx, (p, q) -> Double.compare(xs[q], xs[p])); HashSet<Integer> blob = new HashSet<>(); int want = pass == 0 ? 1 : n / 3; for (int i = 0; i < want; i++) blob.add(idx[i]);
      double[] one = null; for (double[] l : b.links) if (blob.contains((int) l[0]) != blob.contains((int) l[1])) { if (one == null || l[2] > one[2]) one = l; } for (double[] l : b.links) if (blob.contains((int) l[0]) != blob.contains((int) l[1])) l[2] = l == one ? 40 : 0;
      double ar = 0; for (int id : blob) ar += b.blocks.get(id).area; int a0 = 0; for (Body.Blk k : b.blocks) if (k.alive) a0++; Break.integrity(b); int a1 = 0; for (Body.Blk k : b.blocks) if (k.alive) a1++; int hung = (b.hang == null ? 0 : b.hang.size()) + (a0 - a1);
      System.out.println("  blob of " + want + " block(s), area " + Math.round(ar) + " on a 40 px joint: hangs/detached " + hung);
      if (pass == 0) must(hung == 0, "a small stub on a 40 px joint holds"); else must(hung > 0, "a big blob far out on a 40 px joint breaks off");
    }
    System.out.println("ALL OK");
  }
}
