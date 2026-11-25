import cp.*; import java.util.*;
/** EdgeWalk : the steep edge of a hull piece is deck: a stair may end on it and it has walking nodes along it */
public class EdgeWalk {
  static int fails = 0; static void chk(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
  public static void main(String[] a) throws Exception {
    // a hull, and a tower on its right whose left side is a steep slanted edge from (260,-120) down to (200,0)
    String js = "{\"blocks\":[{\"pts\":[[0,0],[300,0],[300,60],[0,60]],\"mat\":\"oak\"},{\"pts\":[[200,0],[260,-120],[300,-120],[300,0]],\"mat\":\"oak\"}],\"decks\":[],\"beams\":[],\"walls\":[],\"stairs\":[],\"beds\":[],\"mounts\":[],\"masts\":[]}";
    Design d = Design.parse(js);
    Nav n0 = new Nav(d); int edgeNodes = 0; for (double[] nd : n0.nodes) { double dd = Geo.distSeg(nd[0], nd[1], new double[] { 200, 0 }, new double[] { 260, -120 })[0]; if (dd < 0.5) edgeNodes++; }
    chk("walking nodes lie along the steep edge (" + edgeNodes + ")", edgeNodes >= 10);
    int linked = 0; for (int i = 0; i < n0.nodes.size(); i++) { double[] nd = n0.nodes.get(i); if (Geo.distSeg(nd[0], nd[1], new double[] { 200, 0 }, new double[] { 260, -120 })[0] < 0.5) linked += n0.adj.get(i).size() > 0 ? 1 : 0; }
    System.out.println("linked " + linked + " of " + edgeNodes); chk("they are linked to each other", linked >= 20);
    Design.Stair s = new Design.Stair(); s.x0 = 100; s.y0 = 60 - Nav.FLOOR_IN; s.x1 = 230; s.y1 = -60; d.stairs.add(s);       // the head rests on the slanted edge at (230,-60)
    Nav nv = new Nav(d); chk("a stair whose head lies on the steep edge is joined to it", nv.stairHi[0] >= 0);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
