import cp.*; import java.nio.file.*; import java.util.*;
public class LayerWalkT {
  public static void main(String[] a) throws Exception {
    cp.draw.Art.load("res/art"); Design d = Design.parse(new String(Files.readAllBytes(Paths.get(a[0])))); Squad s = Squad.of(d, null, 0, 5L); System.out.println("crew " + s.crew.size() + " net " + (s.net != null) + " layers " + (s.layers == null ? 0 : s.layers.length));
    if (s.net == null) return; LayerNet n = s.net; int tot = 0, ok = 0, nan = 0;
    for (LayerNet.Link A : n.links) for (LayerNet.Link B : n.links) { if (A.lb == B.lb && A.b == B.b) continue; int[][] r = n.route(A.la, A.a, B.lb, B.b); if (r == null) continue; if (A.la != s.layerNo) continue;
      for (int cc = 0; cc < 1; cc++) { Crew c = new Crew(s, A.a); s.crew.add(c); c.settle(A.a); tot++; boolean go = c.sendTo(B.lb, B.b); if (!go) continue; double t = 0; while (t < 120 && (c.moving() || c.xr != null)) { s.t += 0.05; c.follow(0.05, true); t += 0.05; if (Double.isNaN(c.x)) { nan++; break; } } if (c.layerNo() == B.lb && Math.hypot(c.x - s.layers[B.lb].nav.nodes.get(B.b)[0], c.y - s.layers[B.lb].nav.nodes.get(B.b)[1]) < 2) ok++; else System.out.println(" fail from " + A.a + " to " + B.b + " layer " + c.layerNo() + " xy " + c.x + "," + c.y + " t " + t); s.layers[B.lb].crew.remove(c); s.crew.remove(c); break; } }
    int u = 0, ut = 0; for (LayerNet.Link L : n.links) { if (L.la != s.layerNo) continue; Crew c = new Crew(s, L.a); c.settle(L.a); ut++; c.useLayerDoor(); System.out.println(" door " + L.a + " layer after " + c.layerNo() + " t " + s.t + " next " + L.next); if (c.layerNo() == L.lb && Math.hypot(c.x - s.layers[L.lb].nav.nodes.get(L.b)[0], c.y - s.layers[L.lb].nav.nodes.get(L.b)[1]) < 1) u++; c.useLayerDoor(); if (c.layerNo() == L.la) u += 100; }
    System.out.println("use-door crossings " + u + " of " + ut + " (+100 each for the way back)");
    System.out.println("walks " + tot + " arrived " + ok + " nan " + nan);
  }
}
