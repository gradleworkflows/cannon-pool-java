import cp.*; import com.badlogic.gdx.utils.*;
public class DoorTest {
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    Design d = new Design(); Design.Wall W = new Design.Wall(); W.a = new double[] { 100, 100 }; W.b = new double[] { 100, 200 }; W.t = 4; d.walls.add(W);
    ok(Nav.walled(d, 80, 195, 120, 195), "wall without a door stops a sailor");
    W.doors.add(new double[] { 0.42, 1.0 });   // foot at y=200 .. top at y=142
    ok(!Nav.walled(d, 80, 199, 120, 199), "he walks through the doorway at the floor");
    ok(Nav.walled(d, 80, 130, 120, 130), "above the lintel it is still wall");
    ok(Nav.walled(d, 80, 110, 120, 110), "upper part is wall");
    Design.Wall c = W.copy(); ok(c.doors.size() == 1, "copy keeps the doorway");
    System.out.println(fails == 0 ? "ALL OK" : "FAILED " + fails);
  }
}
