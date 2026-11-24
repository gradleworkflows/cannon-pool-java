import cp.*; import cp.draw.*; import cp.yard.*; import javax.imageio.ImageIO;
/** SlopeGun out.png [type] : the shipyard's pose of a gun on a sloping floor */
public class SlopeGun {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); int ty = a.length > 1 ? Integer.parseInt(a[1]) : 1;
    double drop = a.length > 2 ? Double.parseDouble(a[2]) : 150; Design d = Design.parse(("{\"blocks\":[{\"pts\":[[0,-60],[400,-60],[400,CHG],[0,100]],\"mat\":\"oak\"}],\"decks\":[],\"beams\":[],\"walls\":[],\"stairs\":[],\"beds\":[],\"mounts\":[]}").replace("CHG", String.valueOf(100 + drop)));
    Batch2 b = new Batch2(); for (Block bl : d.blocks) b.fill(bl.pts, 60, 44, 30, 255);
    for (int k = 0; k < 3; k++) { Design.Mount m = new Design.Mount(); m.type = ty; m.x = 80 + k * 120; m.y = Nav.floorY(d, m.x); d.mounts.add(m); double[] gp = YardDraw.gunPose(d, m, null); System.out.printf("x %.0f slope %.2f up (%.2f,%.2f) aim %.1f%n", m.x, Nav.footSlope(d, m.x, m.y), gp[0], gp[1], gp[2]); GfxShip.cannon(b, m.x, m.y + gp[3], gp[2], m.type, 0, (x, y) -> new double[] { x, y }, 1, gp[0], gp[1], null); }
    SoftRaster sr = new SoftRaster(900, 400); sr.clear(70, 100, 130); sr.view(a.length > 3 ? Double.parseDouble(a[3]) : 200, a.length > 4 ? Double.parseDouble(a[4]) : 40, a.length > 5 ? Double.parseDouble(a[5]) : 2.0); sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
