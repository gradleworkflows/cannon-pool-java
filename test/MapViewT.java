import cp.app.*;
public class MapViewT {
  public static void main(String[] a) {
    MapScreen m = new MapScreen(); m.camp = new Campaign(); m.camp.x = 1200; m.camp.y = 800; m.dt = 0.016;
    Ui ui = new Ui(); String r = m.frame(ui, 600, 300, false, false, -1);
    System.out.println("zoom " + m.zoom + " vc " + m.vcx + "," + m.vcy);
    m.wheel = -100; r = m.frame(ui, 640, 360, false, false, -1); System.out.println("after wheel up zoom " + m.zoom);
    m.zoom = 6; for (int i = 0; i < 5; i++) { ui.clear(); m.frame(ui, 640, 360, true, i == 0, -1); } 
    // drag
    double x0 = m.vcx; m.frame(ui, 700, 300, true, true, -1); m.frame(ui, 760, 300, true, false, -1); m.frame(ui, 760, 300, false, false, -1);
    System.out.println("dragged vcx " + x0 + " -> " + m.vcx + " follow " + m.follow);
    System.out.println(m.zoom >= 1 && m.zoom <= 6 && m.vcx < x0 ? "ALL OK" : "FAIL");
  }
}
