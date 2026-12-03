import cp.*; import java.awt.*; import java.awt.geom.*; import java.awt.image.BufferedImage; import java.io.File; import javax.imageio.ImageIO;
/** contact sheet of the procedural animal skeletons: one row per animal, frames a quarter of a second apart */
public class BeastShot {
  static Color c(int r, int g, int b) { return new Color(r, g, b); }
  public static void main(String[] a) throws Exception {
    System.setProperty("java.awt.headless", "true");
    Beast[] bs = { Beast.fish(1.3), Beast.whale(0.38, 1.6), Beast.squid(0.7), Beast.seal(1.4), Beast.bear(1.1), Beast.cat(2.6), Beast.dog(2.0), Beast.serpent(0.2) };
    Color[][] pal = { { c(70, 120, 150), c(210, 225, 215), c(240, 170, 60) }, { c(52, 66, 86), c(200, 205, 210), c(40, 52, 70) }, { c(190, 70, 70), c(235, 160, 140), c(150, 50, 60) }, { c(130, 115, 100), c(205, 195, 175), c(100, 88, 78) }, { c(245, 240, 228), c(255, 252, 245), c(215, 208, 196) }, { c(200, 120, 50), c(245, 225, 195), c(170, 95, 40) }, { c(130, 90, 55), c(225, 200, 160), c(100, 68, 40) }, { c(60, 110, 90), c(200, 220, 150), c(40, 80, 66) } };
    int W = 5, CW = 230, CH = 120; BufferedImage im = new BufferedImage(W * CW, bs.length * CH, BufferedImage.TYPE_INT_RGB); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    for (int r = 0; r < bs.length; r++) {
      Beast b = bs[r]; boolean land = b.kind == Beast.BEAR || b.kind == Beast.CAT || b.kind == Beast.DOG || b.kind == Beast.SEAL; double sc = Math.min(1.0, 150.0 / (b.bodyLen * (b.kind == Beast.SQUID ? 1.9 : 1)));
      g.setColor(land ? c(120, 150, 178) : c(30, 70, 110)); g.fillRect(0, r * CH, W * CW, CH);
      b.place(0, 0, 1); if (land) b.groundY = 0; double t = 0, dt = 1 / 60.0;
      for (int f = 0; f < W; f++) {
        for (int i = 0; i < (f == 0 ? 60 * 3 : 15); i++) { t += dt; if (land) b.walk(dt, 1e6, b.bodyLen * 0.7); else { double h = 0.7 * Math.sin(t * 0.8); b.swim(dt, b.x + Math.cos(h) * 100, b.y + Math.sin(h) * 100, b.bodyLen * (b.kind == Beast.WHALE ? 0.25 : b.kind == Beast.SQUID ? 0.6 : 0.8)); } }
        double cx = 0, cy = 0; for (int i = 0; i < b.px.length; i++) { cx += b.px[i]; cy += b.py[i]; } cx /= b.px.length; cy /= b.px.length;
        AffineTransform old = g.getTransform(); g.clip(new Rectangle(f * CW, r * CH, CW, CH)); g.translate(f * CW + CW / 2.0, r * CH + CH / 2.0 + (land ? 18 : 0)); g.scale(sc, sc); g.translate(-cx, land ? 0 : -cy);
        if (land) { g.setColor(c(226, 234, 242)); g.fillRect(-400, 0, 800, 40); }
        draw(g, b, pal[r]); g.setTransform(old); g.setClip(null);
      } }
    g.dispose(); ImageIO.write(im, "png", new File("/tmp/beasts.png"));
    // a small jpg for the slow connection
    BufferedImage rgb = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_RGB); rgb.createGraphics().drawImage(im, 0, 0, null); javax.imageio.ImageWriter w = ImageIO.getImageWritersByFormatName("jpg").next(); javax.imageio.ImageWriteParam p = w.getDefaultWriteParam(); p.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(0.7f);
    try (javax.imageio.stream.ImageOutputStream o = ImageIO.createImageOutputStream(new File("/tmp/beasts.jpg"))) { w.setOutput(o); w.write(null, new javax.imageio.IIOImage(rgb, null, null), p); }
    System.out.println("done");
  }
  static Path2D body(Beast b, double off) { int n = b.px.length; double[][] L = new double[n][2], R = new double[n][2];
    for (int i = 0; i < n; i++) { int j = Math.min(n - 1, i + 1), k = Math.max(0, i - 1); double dx = b.px[k] - b.px[j], dy = b.py[k] - b.py[j], d = Math.hypot(dx, dy); if (d < 1e-6) { dx = 1; dy = 0; d = 1; } double nx = -dy / d, ny = dx / d, w = b.wid[i] * bodyW(b);
      L[i] = new double[] { b.px[i] + nx * w, b.py[i] + ny * w }; R[i] = new double[] { b.px[i] - nx * w, b.py[i] - ny * w }; }
    Path2D p = new Path2D.Double(); p.moveTo(L[0][0], L[0][1]); for (int i = 1; i < n; i++) p.lineTo(L[i][0], L[i][1]); for (int i = n - 1; i >= 0; i--) p.lineTo(R[i][0], R[i][1]); p.closePath(); return p; }
  static double bodyW(Beast b) { return b.bodyLen * (b.kind == Beast.SQUID ? 0.32 : b.kind == Beast.SERPENT ? 0.045 : b.kind == Beast.WHALE ? 0.13 : b.kind == Beast.FISH ? 0.2 : b.kind == Beast.SEAL ? 0.14 : 0.22) * (b.kind == Beast.SERPENT ? 1 : 1); }
  static void draw(Graphics2D g, Beast b, Color[] pal) {
    // legs behind (far side) and arms/tentacles
    for (int i = 0; i < b.legs.size(); i++) if ((i & 1) == 1) leg(g, b.legs.get(i), pal[2].darker());
    for (Beast.Tent t : b.tents) { g.setColor(b.kind == Beast.CAT || b.kind == Beast.DOG ? pal[0] : pal[2]); for (int i = 1; i < t.n; i++) { g.setStroke(new BasicStroke((float) (t.thick * (1 - 0.7 * i / t.n) + 0.6), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(t.x[i - 1], t.y[i - 1], t.x[i], t.y[i])); } }
    for (Beast.Fin f : b.fins) if (f.tail || f.side < 0) fin(g, b, f, pal[2]);
    Path2D body = body(b, 0); g.setColor(pal[0]); g.fill(body);
    Shape old = g.getClip(); g.clip(body); g.setColor(pal[1]); Path2D belly = new Path2D.Double(); int n = b.px.length; for (int i = 0; i < n; i++) { int j = Math.min(n - 1, i + 1), k = Math.max(0, i - 1); double dx = b.px[k] - b.px[j], dy = b.py[k] - b.py[j], d = Math.hypot(dx, dy); if (d < 1e-6) { dx = 1; dy = 0; d = 1; } double nx = -dy / d, ny = dx / d; double s = b.facing > 0 ? 1 : -1; double w = b.wid[i] * bodyW(b) * 0.25; double X = b.px[i] + nx * w * s * -1, Y = b.py[i] + ny * w * s * -1; if (i == 0) belly.moveTo(X, Y); else belly.lineTo(X, Y); }
    for (int i = n - 1; i >= 0; i--) { int j = Math.min(n - 1, i + 1), k = Math.max(0, i - 1); double dx = b.px[k] - b.px[j], dy = b.py[k] - b.py[j], d = Math.hypot(dx, dy); if (d < 1e-6) { dx = 1; dy = 0; d = 1; } double nx = -dy / d, ny = dx / d, s = b.facing > 0 ? 1 : -1, w = b.wid[i] * bodyW(b) * 1.2; belly.lineTo(b.px[i] - nx * w * s * -1, b.py[i] - ny * w * s * -1); } belly.closePath(); g.fill(belly); g.setClip(old);
    for (Beast.Fin f : b.fins) if (!f.tail && f.side > 0) fin(g, b, f, pal[2]);
    for (int i = 0; i < b.legs.size(); i++) if ((i & 1) == 0) leg(g, b.legs.get(i), pal[2]);
    // head details: eye
    double ex = b.px[0] + (b.px[0] - b.px[1]) * 0.9 * 0.5, ey = b.py[0] + (b.py[0] - b.py[1]) * 0.5 - b.wid[1] * bodyW(b) * 0.25; double er = Math.max(1.6, b.bodyLen * (b.kind == Beast.SQUID ? 0.045 : b.kind == Beast.WHALE ? 0.012 : 0.035)); g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(ex - er, ey - er, 2 * er, 2 * er)); g.setColor(c(15, 15, 20)); g.fill(new Ellipse2D.Double(ex - er * 0.55 + b.facing * er * 0.25, ey - er * 0.55, er * 1.1, er * 1.1));
    if (b.kind == Beast.BEAR || b.kind == Beast.CAT || b.kind == Beast.DOG) { g.setColor(pal[0]); double ax = b.px[0] - b.facing * b.bodyLen * 0.02, ay = b.py[0] - b.wid[0] * bodyW(b) - b.bodyLen * 0.03; g.fill(new Ellipse2D.Double(ax - b.bodyLen * 0.04, ay - b.bodyLen * 0.04, b.bodyLen * 0.08, b.bodyLen * 0.08)); }
  }
  static void leg(Graphics2D g, Beast.Leg l, Color col) { g.setColor(col); g.setStroke(new BasicStroke((float) Math.max(2.5, l.thigh * 0.28), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(l.hx, l.hy, l.kx, l.ky)); g.setStroke(new BasicStroke((float) Math.max(2, l.shin * 0.22), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(l.kx, l.ky, l.fx, l.fy)); }
  static void fin(Graphics2D g, Beast b, Beast.Fin f, Color col) {
    g.setColor(col); double ang = f.ang, nx = -Math.sin(ang), ny = Math.cos(ang), w = f.width * (f.tail ? f.sq : 1) * 0.5;
    Path2D p = new Path2D.Double(); if (f.tail) { double bx = f.root[0], by = f.root[1]; p.moveTo(bx, by); p.quadTo(bx + Math.cos(ang) * f.length * 0.5 + nx * w * 0.9, by + Math.sin(ang) * f.length * 0.5 + ny * w * 0.9, f.tip[0] + nx * w, f.tip[1] + ny * w); p.quadTo(f.tip[0] - Math.cos(ang) * f.length * 0.35, f.tip[1] - Math.sin(ang) * f.length * 0.35, f.tip[0] - nx * w, f.tip[1] - ny * w); p.quadTo(bx + Math.cos(ang) * f.length * 0.5 - nx * w * 0.9, by + Math.sin(ang) * f.length * 0.5 - ny * w * 0.9, bx, by); }
    else { p.moveTo(f.root[0] + nx * w * 0.5, f.root[1] + ny * w * 0.5); p.quadTo((f.root[0] + f.tip[0]) / 2 + nx * w, (f.root[1] + f.tip[1]) / 2 + ny * w, f.tip[0], f.tip[1]); p.quadTo((f.root[0] + f.tip[0]) / 2 - nx * w * 0.3, (f.root[1] + f.tip[1]) / 2 - ny * w * 0.3, f.root[0] - nx * w * 0.5, f.root[1] - ny * w * 0.5); p.closePath(); }
    g.fill(p); }
}
