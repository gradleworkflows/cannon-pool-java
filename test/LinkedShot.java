import cp.*; import cp.draw.*; import javax.imageio.ImageIO; import java.util.*;
/** LinkedShot out.png [zoom]: the four joined shots at a few moments after leaving the gun (no gun, ship or drag: just the joints, gravity and the picture) */
public class LinkedShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); double z = a.length > 1 ? Double.parseDouble(a[1]) : 4; String[] names = { "Sliding bar shot", "Angel shot", "Dismantling shot", "Star shot" }; double[] T = { 0, 0.03, 0.08, 0.2, 0.5, 1.0 };
    int W = 1500, H = 640; SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); int bad = 0;
    for (int row = 0; row < 4; row++) {
      Data.Ammo am = null; for (Data.Ammo q : Data.AMMO_ITEMS) if (q.name.equals(names[row])) am = q;
      Combat.Ball t = new Combat.Ball(); t.obj = am.obj; t.x = 0; t.y = 0; t.vx = 700; t.vy = -250; t.mass = 0.3; t.r = 9; t.k = 0; t.ammo = am; t.team = 0; t.dmul = 1;
      ArrayList<Combat.Ball> parts = new ArrayList<>(); Linked.launch(parts, t, am); Linked k = parts.get(0).rig; double now = 0; int ti = 0; double dt = 1.0 / 240, maxd = 0;
      while (ti < T.length) {
        if (now >= T[ti] - 1e-9) { double cx = 0, cy = 0; for (Combat.Ball q : parts) { cx += q.x; cy += q.y; } cx /= parts.size(); cy /= parts.size(); double ox = 120 + ti * 240 - cx * z, oy = 120 + row * 150 - cy * z;
          SceneView.drawLinked(k, b, z, ox, oy); ti++; continue; }
        for (Combat.Ball q : parts) { q.vy += 600 * dt; q.x += q.vx * dt; q.y += q.vy * dt; } k.step(dt); now += dt;
        double d = Math.hypot(parts.get(1).x - parts.get(0).x, parts.get(1).y - parts.get(0).y); maxd = Math.max(maxd, d);
      }
      System.out.printf("%-18s parts %d  max span %.1f%n", names[row], parts.size(), maxd);
    }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
