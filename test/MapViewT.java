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
    m.zoom = 2; m.follow = false; for (int i = 0; i < 40; i++) { m.frame(ui, 100 + i * 20, 300, true, i == 0, -1); } m.frame(ui, 900, 300, false, false, -1); m.vcx = -5000; m.vcy = 99999; m.zoomAt(640, 360, 1.0);
    double sc = m.scale(); boolean in = m.sx(0) <= 0 + 1e-6 + 21 && m.sx(2400) >= 1280 - 21 - 1e-6 && m.sy(0) <= 21 + 1e-6 && m.sy(1600) >= 720 - 21 - 1e-6;
    System.out.println("edges: left " + m.sx(0) + " right " + m.sx(2400) + " top " + m.sy(0) + " bottom " + m.sy(1600) + " covers " + in);
    System.out.println(in && m.zoom >= 1 && m.zoom <= 6 && m.vcx < x0 ? "ALL OK" : "FAIL");
  }
}
