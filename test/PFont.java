import cp.app.Ui; import java.awt.*; import java.awt.image.*; import java.io.*; import java.util.*;
/** preview text drawing for the screenshots, from the baked atlas res/font/ui.fnt + ui.png (the same glyphs, advances and mip-less bilinear scaling the game uses), tinted by the text colour */
public class PFont {
  static BufferedImage atlas, atlasH; static final HashMap<Integer, int[]> G = new HashMap<>(), GH = new HashMap<>(); static int base, baseH;
  static void load() {
    if (atlas != null) return;
    try { atlas = javax.imageio.ImageIO.read(new File("res/font/ui.png")); atlasH = javax.imageio.ImageIO.read(new File("res/font/title.png")); base = read("ui", G); baseH = read("title", GH); } catch (IOException e) { throw new RuntimeException(e); } }
  static int read(String name, HashMap<Integer, int[]> G) throws IOException { int base = 0;
    { { for (String l : java.nio.file.Files.readAllLines(java.nio.file.Paths.get("res/font/" + name + ".fnt"))) {
        if (l.startsWith("common")) base = Integer.parseInt(l.replaceAll(".*base=(\\d+).*", "$1"));
        if (!l.startsWith("char ")) continue; HashMap<String, Integer> m = new HashMap<>(); for (String p : l.split("\\s+")) if (p.contains("=")) { String[] kv = p.split("="); try { m.put(kv[0], Integer.parseInt(kv[1])); } catch (NumberFormatException e) { } }
        G.put(m.get("id"), new int[] { m.get("x"), m.get("y"), m.get("width"), m.get("height"), m.get("xoffset"), m.get("yoffset"), m.get("xadvance") }); }
    } } return base; }
  static void draw(Graphics2D g, Ui.Text t) {
    load(); BufferedImage atlas = t.head ? atlasH : PFont.atlas; HashMap<Integer, int[]> G = t.head ? GH : PFont.G; int base = t.head ? baseH : PFont.base; double sc = t.size * 1.25 / 48.0; double ly = 0; g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    for (String line : t.s.split("\n", -1)) {
      double w = 0; for (char c : line.toCharArray()) { int[] q = G.get((int) c); if (q != null) w += q[6] * sc; }
      double x = t.center ? t.x - w / 2 : t.x, bl = t.y + ly + 0.70 * 48 * sc;
      for (char c : line.toCharArray()) { int[] q = G.get((int) c); if (q == null) continue;
        if (q[2] > 1) { BufferedImage sub = atlas.getSubimage(q[0], q[1], q[2], q[3]); BufferedImage tint = new BufferedImage(q[2], q[3], BufferedImage.TYPE_INT_ARGB); int cr = (int) t.col[0], cg = (int) t.col[1], cb = (int) t.col[2];
          for (int j = 0; j < q[3]; j++) for (int i = 0; i < q[2]; i++) { int a = (sub.getRGB(i, j) >>> 24); tint.setRGB(i, j, (a << 24) | (cr << 16) | (cg << 8) | cb); }
          g.drawImage(tint, (int) Math.round(x + q[4] * sc), (int) Math.round(bl - (base - q[5]) * sc), (int) Math.max(1, Math.round(q[2] * sc)), (int) Math.max(1, Math.round(q[3] * sc)), null); }
        x += q[6] * sc; }
      ly += t.size * 1.2;
    } }
}
