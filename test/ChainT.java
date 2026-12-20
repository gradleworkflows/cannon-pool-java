import cp.draw.*; import cp.*;
/** a flail chain on a scripted swing: windup, overhead slash, stop. Prints how far the ball lags and the speeds; draws the frames: ChainT out.png */
public class ChainT { public static void main(String[] a) throws Exception {
    double mpx = 26, len = 0.5, ball = 0.095; Chain.State s = new Chain.State(); Batch2 b = new Batch2(); double dt = 1.0 / 60, handle = 1.25 * mpx; int cols = 8; double maxSpeed = 0, maxStretch = 0;
    for (int f = 0; f < 120; f++) {
      double t = f * dt; double ang = t < 0.5 ? -2.2 + 0.3 * Math.sin(t * 6) : t < 0.8 ? -2.0 + (t - 0.5) / 0.3 * 4.2 : 2.2 - Math.min(1, (t - 0.8) / 0.2) * 0.0;       // swing from behind to the front, then hold
      double hx = 100 + Math.sin(ang) * 0, hy = 120, tipx = hx + Math.sin(ang) * handle, tipy = hy - Math.cos(ang) * handle;                                   // the handle's far end
      double dx = Math.sin(ang), dy = -Math.cos(ang); Chain.step(s, tipx, tipy, dx, dy, mpx, len, dt);
      double sp = Math.hypot(s.bvx, s.bvy); maxSpeed = Math.max(maxSpeed, sp); double chainPx = 0; for (int i = 0; i + 1 < s.x.length; i++) chainPx += Math.hypot(s.x[i + 1] - s.x[i], s.y[i + 1] - s.y[i]); maxStretch = Math.max(maxStretch, chainPx / (len * mpx));
      if (f % 7 == 0 && f / 7 < 16) { int k = f / 7; double ox = 140 * (k % cols) - 0, oy = 200 * (k / cols);
        Batch2 bb = b; double[] ox_ = { ox, oy };
        // handle
        bb.fill(new double[][] { { hx + ox - 2.2 * Math.cos(ang), hy + oy - 2.2 * Math.sin(ang) }, { tipx + ox - 2.2 * Math.cos(ang), tipy + oy - 2.2 * Math.sin(ang) }, { tipx + ox + 2.2 * Math.cos(ang), tipy + oy + 2.2 * Math.sin(ang) }, { hx + ox + 2.2 * Math.cos(ang), hy + oy + 2.2 * Math.sin(ang) } }, 120, 90, 60, 255);
        Chain.State c = new Chain.State(); c.x = s.x.clone(); c.y = s.y.clone(); for (int i = 0; i < c.x.length; i++) { c.x[i] += ox; c.y[i] += oy; } Chain.paint(bb, c, mpx, ball, 255, 255, 255, 255); } }
    System.out.printf("max ball speed %.1f m/s, longest chain %.3f x rest length%n", maxSpeed, maxStretch);
    SoftRaster sr = new SoftRaster(cols * 140 + 40, 2 * 200 + 40); sr.clear(150, 200, 235); sr.view((cols * 140 + 40) / 2.0 - 20, (2 * 200 + 40) / 2.0 - 40, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
