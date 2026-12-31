import cp.*; import java.nio.file.*; import java.util.*;
public class LayerBedT {
  public static void main(String[] a) throws Exception {
    cp.draw.Art.load("res/art"); Design d = Design.parse(new String(Files.readAllBytes(Paths.get(a[0])))); Squad s = Squad.of(d, null, 0, 5L); LayerNet n = s.net; System.out.println("layers " + s.layers.length + " links " + n.links.size());
    List<Crew> low = new ArrayList<>(); Design.Bed bd = new Design.Bed(); int id = 100;
    for (LayerNet.Link L : n.links) { if (L.la != n.centre) continue; double[] p = n.nav[L.lb].nodes.get(L.b); bd.x = p[0]; bd.y = p[1]; Crew c = new Crew(s, id++, L.b, bd, 0, null); c.bedLayer = L.lb; c.sq = s.layers[L.lb]; c.sq.crew.add(c); s.crew.add(c); c.settle(L.b); low.add(c); }
    for (Crew c : low) c.mode = Crew.M_STAND;
    double t = 0; int nan = 0; while (t < 120) { s.t += 0.05; t += 0.05; for (Crew c : low) { c.update(0.05); if (Double.isNaN(c.x)) nan++; } }
    int up = 0; for (Crew c : low) if (c.layerNo() == n.centre) up++; System.out.println("after wake: " + up + " of " + low.size() + " reached the main layer, nan " + nan);
    for (Crew c : low) { boolean ok = c.sendTo(c.bedLayer, 649); System.out.println(" sendTo " + ok + " xr " + (c.xr == null ? "null" : c.xr.length + "") + " layer " + c.layerNo() + " bedL " + c.bedLayer); c.goBed(); System.out.println("  after goBed xr " + (c.xr == null ? "null" : "set")); } t = 0; HashSet<Crew> down = new HashSet<>(); int slept = 0; while (t < 200) { s.t += 0.05; t += 0.05; for (Crew c : low) { c.update(0.05); if (c.layerNo() == c.bedLayer) down.add(c); if (c.mode == Crew.M_SLEEP && c.layerNo() == c.bedLayer) slept++; } } System.out.println("went down: " + down.size() + " slept frames " + slept);
    int dn = 0; for (Crew c : low) if (c.layerNo() == c.bedLayer) dn++; for (Crew c : low) System.out.println(" c layer " + c.layerNo() + " mode " + c.mode + " xr " + (c.xr == null ? "null" : c.xr.length + "") + " moving " + c.moving() + " xy " + c.x + "," + c.y + " here " + c.here());
    System.out.println("after goBed: " + dn + " of " + low.size() + " back in their bunk layer");
  }
}
