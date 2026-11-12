package cp.draw;

import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** A tiny software renderer for Batch2, only for looking at the result here (screenshots); the game draws with libGDX. 2x2 supersampled. */
public final class SoftRaster {
  public final int W, H, S = 2; final int w, h;
  final float[] pr, pg, pb;            // accumulated colour (not premultiplied), alpha-composited over background
  final HashMap<String, int[]> texData = new HashMap<>();
  final HashMap<String, int[]> texSize = new HashMap<>();
  /** world -> pixel:  px = (x - cx) * z + W/2 */
  public double cx, cy, z = 1; double amul = 1; boolean addBlend;

  public SoftRaster(int W, int H) { this.W = W; this.H = H; w = W * S; h = H * S; pr = new float[w * h]; pg = new float[w * h]; pb = new float[w * h]; }
  public void clear(int r, int g, int b) { Arrays.fill(pr, r); Arrays.fill(pg, g); Arrays.fill(pb, b); }
  public void view(double cx, double cy, double z) { this.cx = cx; this.cy = cy; this.z = z; }

  int[] tex(String key) {
    if (key.equals("white")) return null;
    int[] d = texData.get(key); if (d != null) return d;
    Art.Tex t = Art.tex(key); if (t == null) return null;
    try { BufferedImage im = t.png != null ? ImageIO.read(new java.io.ByteArrayInputStream(t.png)) : Art.reader != null ? ImageIO.read(new java.io.ByteArrayInputStream(Art.reader.apply(t.file))) : ImageIO.read(new File(Art.dir, t.file)); int iw = im.getWidth(), ih = im.getHeight(); d = new int[iw * ih]; im.getRGB(0, 0, iw, ih, d, 0, iw); texData.put(key, d); texSize.put(key, new int[] { iw, ih, t.wrap }); }
    catch (IOException e) { throw new RuntimeException(e); }
    return d;
  }

  /** draw all runs of b; model = {a,b,c,d,tx,ty} (batch space -> world), or null */
  public void draw(Batch2 b, double[] model) { draw(b, model, 1, false); }
  public void draw(Batch2 b, double[] model, double amul, boolean additive) {
    this.amul = amul; this.addBlend = additive;
    for (Batch2.Run r : b.runs) {
      int[] td = tex(r.tex); int[] sz = td == null ? null : texSize.get(r.tex);
      for (int i = r.first; i + 2 < r.first + r.count; i += 3) tri(b.v, i, td, sz, model);
    }
  }
  static float[] unpack(float f) { int c = Float.floatToRawIntBits(f); return new float[] { (c & 255), ((c >> 8) & 255), ((c >> 16) & 255), ((c >>> 24) & 255) }; }

  void tri(float[] v, int i0, int[] td, int[] sz, double[] M) {
    double[] X = new double[3], Y = new double[3], U = new double[3], V = new double[3]; float[][] C = new float[3][]; float mix = 0;
    for (int k = 0; k < 3; k++) {
      int o = (i0 + k) * Batch2.STRIDE; double x = v[o], y = v[o + 1];
      if (M != null) { double nx = M[0] * x + M[2] * y + M[4], ny = M[1] * x + M[3] * y + M[5]; x = nx; y = ny; }
      X[k] = ((x - cx) * z + W / 2.0) * S; Y[k] = ((y - cy) * z + H / 2.0) * S; U[k] = v[o + 2]; V[k] = v[o + 3]; C[k] = unpack(v[o + 4]); mix = v[o + 5];
    }
    double area = (X[1] - X[0]) * (Y[2] - Y[0]) - (X[2] - X[0]) * (Y[1] - Y[0]); if (Math.abs(area) < 1e-9) return;
    int x0 = Math.max(0, (int) Math.floor(Math.min(X[0], Math.min(X[1], X[2])))), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(X[0], Math.max(X[1], X[2]))));
    int y0 = Math.max(0, (int) Math.floor(Math.min(Y[0], Math.min(Y[1], Y[2])))), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(Y[0], Math.max(Y[1], Y[2]))));
    for (int py = y0; py <= y1; py++) for (int px = x0; px <= x1; px++) {
      double sx = px + 0.5, sy = py + 0.5;
      double l0 = ((X[1] - sx) * (Y[2] - sy) - (X[2] - sx) * (Y[1] - sy)) / area, l1 = ((X[2] - sx) * (Y[0] - sy) - (X[0] - sx) * (Y[2] - sy)) / area, l2 = 1 - l0 - l1;
      if (l0 < -1e-9 || l1 < -1e-9 || l2 < -1e-9) continue;
      double r = l0 * C[0][0] + l1 * C[1][0] + l2 * C[2][0], g = l0 * C[0][1] + l1 * C[1][1] + l2 * C[2][1], b = l0 * C[0][2] + l1 * C[1][2] + l2 * C[2][2], a = l0 * C[0][3] + l1 * C[1][3] + l2 * C[2][3];
      if (td != null && mix > 0.5) {
        double u = l0 * U[0] + l1 * U[1] + l2 * U[2], vv = l0 * V[0] + l1 * V[1] + l2 * V[2];
        int[] t = sample(td, sz, u, vv); a = a * t[3] / 255.0; if (mix < 1.5) { r = r * t[0] / 255.0; g = g * t[1] / 255.0; b = b * t[2] / 255.0; }
      }
      a = a / 255.0 * amul; int k = py * w + px;
      if (addBlend) { pr[k] = (float) Math.min(255, pr[k] + r * a); pg[k] = (float) Math.min(255, pg[k] + g * a); pb[k] = (float) Math.min(255, pb[k] + b * a); }
      else { pr[k] = (float) (pr[k] * (1 - a) + r * a); pg[k] = (float) (pg[k] * (1 - a) + g * a); pb[k] = (float) (pb[k] * (1 - a) + b * a); }
    }
  }
  static int[] sample(int[] td, int[] sz, double u, double v) {
    int iw = sz[0], ih = sz[1], wrap = sz[2]; double fx = u * iw - 0.5, fy = v * ih - 0.5; int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy); double ax = fx - ix, ay = fy - iy;
    int[] o = new int[4]; double[] acc = new double[4];
    for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) {
      int xx = wrapI(ix + dx, iw, wrap), yy = wrapI(iy + dy, ih, wrap), c = td[yy * iw + xx]; double wgt = (dx == 0 ? 1 - ax : ax) * (dy == 0 ? 1 - ay : ay);
      acc[0] += wgt * ((c >> 16) & 255); acc[1] += wgt * ((c >> 8) & 255); acc[2] += wgt * (c & 255); acc[3] += wgt * ((c >>> 24) & 255);
    }
    for (int i = 0; i < 4; i++) o[i] = (int) Math.round(acc[i]); return o;
  }
  static int wrapI(int i, int n, int wrap) {
    if (wrap == Art.REPEAT) return ((i % n) + n) % n;
    if (wrap == Art.MIRROR) { int p = ((i % (2 * n)) + 2 * n) % (2 * n); return p < n ? p : 2 * n - 1 - p; }
    return i < 0 ? 0 : i >= n ? n - 1 : i;
  }
  public void save(String path) { try { ImageIO.write(image(), "png", new File(path)); } catch (IOException e) { throw new RuntimeException(e); } }
  public BufferedImage image() {
    BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
      double r = 0, g = 0, b = 0; for (int sy = 0; sy < S; sy++) for (int sx = 0; sx < S; sx++) { int k = (y * S + sy) * w + x * S + sx; r += pr[k]; g += pg[k]; b += pb[k]; }
      int n = S * S; im.setRGB(x, y, (clamp(r / n) << 16) | (clamp(g / n) << 8) | clamp(b / n));
    }
    return im;
  }
  static int clamp(double d) { int i = (int) Math.round(d); return i < 0 ? 0 : i > 255 ? 255 : i; }
}
