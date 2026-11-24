import cp.*; import java.util.*;
/** BlockFloor : a hull piece's underside is a floor: synthetic upper structure + the bundled galleon */
public class BlockFloor {
  static int fails = 0; static void chk(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
  public static void main(String[] a) throws Exception {
    String js = "{\"blocks\":[{\"pts\":[[0,0],[200,0],[200,60],[0,60]],\"mat\":\"oak\"},{\"pts\":[[0,-100],[120,-100],[120,-20],[0,-20]],\"mat\":\"oak\"}],\"decks\":[],\"beams\":[],\"walls\":[],\"stairs\":[],\"beds\":[],\"guns\":[]}";
    Design d = Design.parse(js);
    List<double[]> f = Interior.blockFloors(d, 60);
    chk("upper piece floating above the hull has an own floor", f.size() == 1 && Math.abs(f.get(0)[0] - (-20 - Nav.FLOOR_IN)) < 0.01);
    chk("surfaceNear finds it", !Double.isNaN(Nav.surfaceNear(d, 60, -22, 8)));
    chk("none where no upper piece", Interior.blockFloors(d, 160).isEmpty());
    Design.Stair s = new Design.Stair(); s.x0 = 20; s.y0 = 60 - Nav.FLOOR_IN; s.x1 = 70; s.y1 = -20 - Nav.FLOOR_IN; d.stairs.add(s);
    Nav nv = new Nav(d); chk("a stair from the hull floor reaches the upper piece's floor", nv.stairOk.length == 1 && nv.stairOk[0]);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); 
  }
}
