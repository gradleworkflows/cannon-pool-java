import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import java.util.*;
public class DecalTest {
  static final String SVG = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'><g transform='translate(0,0)'><circle cx='50' cy='50' r='40' fill='none' stroke='#000' stroke-width='8'/><path d='M50 18 L58 42 L82 42 L62 56 L70 80 L50 65 L30 80 L38 56 L18 42 L42 42 Z' fill='#000'/></g></svg>";
  public static void main(String[] a) throws Exception {
    Decal s = Decal.fromSvg(SVG, "crest"); if (s == null) throw new RuntimeException("svg failed"); System.out.println("svg rings " + s.rings.size() + " lines " + s.lines.size() + " asp " + s.asp);
    // an image: a dark ring and a bar on white
    int W = 120, H = 80; int[] px = new int[W * H]; Arrays.fill(px, 0xffffffff); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { double d = Math.hypot(x - 40, y - 40); if (d < 30 && d > 20) px[y * W + x] = 0xff202020; if (x > 70 && x < 110 && y > 30 && y < 50) px[y * W + x] = 0xff202020; }
    Decal im = Decal.fromImage(px, W, H, "traced"); if (im == null) throw new RuntimeException("trace failed"); System.out.println("image rings " + im.rings.size() + " asp " + im.asp);
    Decal rt = Decal.fromMap(cp.yard.Js.O(cp.yard.Js.parse(cp.yard.Js.str(s.toMap())))); System.out.println("roundtrip rings " + (rt == null ? -1 : rt.rings.size()));
    Art.load("res/art"); Forge.Gun g = Forge.template(0); double L = g.len();
    s.x = L * 0.35; s.w = 14; s.ang = 0; s.depth = 0.6; im.x = L * 0.62; im.w = 18; im.ang = -25; im.emboss = true; im.depth = 0.5; g.decals.add(s); g.decals.add(im);
    String[] mn = { "iron", "bronze" }; BufferedImage out = null; int y = 4;
    for (String id : mn) { g.metal = id; long t = System.nanoTime(); int[] r = Forge.render(g, Forge.metal(id)); System.out.println(id + " " + r[0] + "x" + r[1] + " " + (System.nanoTime() - t) / 1000000 + "ms");
      if (out == null) { out = new BufferedImage(r[0] + 8, 2 * r[1] + 12, BufferedImage.TYPE_INT_ARGB); java.awt.Graphics2D g2 = out.createGraphics(); g2.setColor(new java.awt.Color(40, 44, 54)); g2.fillRect(0, 0, out.getWidth(), out.getHeight()); }
      BufferedImage b = new BufferedImage(r[0], r[1], BufferedImage.TYPE_INT_ARGB); b.setRGB(0, 0, r[0], r[1], Arrays.copyOfRange(r, 4, r.length), 0, r[0]); out.createGraphics().drawImage(b, 4, y, null); y += r[1] + 4; }
    javax.imageio.ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
