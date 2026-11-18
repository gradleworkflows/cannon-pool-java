import java.awt.*; import java.awt.image.*; import java.io.*; import java.util.*;
/** bakes fonts into a libGDX bitmap font (no runtime dependency). The first font wins; a letter it lacks comes from the next one, scaled to the same capital height.
 *  java tools/MakeFont.java res/font/ui 48 <body font.ttf>   and   java tools/MakeFont.java res/font/title 48 tools/TidalWraithPolished.ttf (titles only) */
public class MakeFont { public static void main(String[] a) throws Exception {
  String out = a[0]; float px = Float.parseFloat(a[1]); int W = 1024, pad = 3;
  ArrayList<Font> fonts = new ArrayList<>(); for (int i = 2; i < a.length; i++) fonts.add(Font.createFont(Font.TRUETYPE_FONT, new File(a[i])).deriveFont(px));
  BufferedImage im = new BufferedImage(W, W, BufferedImage.TYPE_INT_ARGB); Graphics2D g = im.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON); g.setColor(Color.WHITE);
  java.awt.font.FontRenderContext frc = g.getFontRenderContext(); Font f0 = fonts.get(0); FontMetrics fm0 = g.getFontMetrics(f0); int asc = fm0.getAscent(), lh = fm0.getHeight();
  double cap0 = f0.createGlyphVector(frc, "x").getVisualBounds().getHeight(), capH0 = f0.createGlyphVector(frc, "H").getVisualBounds().getHeight();
  for (int i = 1; i < fonts.size(); i++) { double c = fonts.get(i).createGlyphVector(frc, "x").getVisualBounds().getHeight(), cH = fonts.get(i).createGlyphVector(frc, "H").getVisualBounds().getHeight(); fonts.set(i, fonts.get(i).deriveFont((float) (px * Math.sqrt(cap0 / c * capH0 / cH)))); /* between x-height and capital-height match */ }
  int x = pad, y = pad, rowH = 0; StringBuilder sb = new StringBuilder(); int n = 0;
  ArrayList<Integer> cps = new ArrayList<>(); for (int c = 32; c < 127; c++) cps.add(c); for (int c : new int[] { 0xB0, 0xD7, 0x2013, 0x2014, 0xB7, 0x2022, 0x2026, 0xE9, 0xF1, 0xA1, 0xBF, 0xB1 }) cps.add(c);
  for (int c : cps) { Font f = null; for (Font q : fonts) if (q.canDisplay(c)) { f = q; break; } if (f == null) continue;
    String s = new String(Character.toChars(c)); g.setFont(f); int adv = (int) Math.round(g.getFontMetrics().stringWidth(s)); Rectangle r = f.createGlyphVector(frc, s).getPixelBounds(null, 0, asc);
    int gw = Math.max(1, r.width + 2), gh = Math.max(1, r.height + 2); if (c == 32) { gw = 1; gh = 1; adv = (int) Math.round(px * 0.28); }
    if (x + gw + pad > W) { x = pad; y += rowH + pad; rowH = 0; } if (y + gh > W) throw new RuntimeException("atlas full");
    if (c != 32) g.drawString(s, x - r.x + 1, y - r.y + 1 + asc);
    sb.append(String.format("char id=%d x=%d y=%d width=%d height=%d xoffset=%d yoffset=%d xadvance=%d page=0 chnl=15\n", c, x, y, gw, gh, r.x - 1, r.y - 1, adv)); n++; x += gw + pad; rowH = Math.max(rowH, gh); }
  int H = 1; while (H < y + rowH + pad) H <<= 1; BufferedImage out2 = im.getSubimage(0, 0, W, H);
  javax.imageio.ImageIO.write(out2, "png", new File(out + ".png"));
  try (PrintWriter p = new PrintWriter(out + ".fnt")) { p.printf("info face=\"%s\" size=%d bold=0 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=0,0\n", f0.getName(), (int) px); p.printf("common lineHeight=%d base=%d scaleW=%d scaleH=%d pages=1 packed=0\n", lh, asc, W, H); p.printf("page id=0 file=\"%s\"\n", new File(out).getName() + ".png"); p.printf("chars count=%d\n%s", n, sb); }
  System.out.println("glyphs=" + n + " lineHeight=" + lh + " base=" + asc + " atlas " + W + "x" + H); } }
