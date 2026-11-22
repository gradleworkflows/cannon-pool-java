import cp.*; import cp.draw.*; import cp.app.Ui; import java.awt.*; import java.nio.file.*;
public class GuiShot { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Ui ui = new Ui(); ui.rects.clear(); ui.rect(0, 0, 1280, 720, new double[] { 16, 40, 66 }, 255);
  ui.panel(60, 60, 520, 420, 255); double[][] roles = { { 43, 95, 143 }, { 47, 122, 76 }, { 138, 58, 47 }, { 58, 95, 138 }, { 122, 90, 47 }, { 138, 90, 26 }, { 100, 70, 130 } };
  for (int i = 0; i < roles.length; i++) { ui.plate(90, 90 + i * 32, 190, 24, roles[i], false, false, false); ui.text(185, 95 + i * 32, 11, "Button role " + i, Ui.CREAM, true); }
  String[] st = { "normal", "hover", "pressed", "selected" };
  for (int i = 0; i < 4; i++) { ui.plate(310, 90 + i * 32, 230, 24, roles[0], i == 3, i == 1, i == 2); ui.text(425, 95 + i * 32, 11, st[i], Ui.CREAM, true); }
  ui.inset(310, 230, 230, 22, false); ui.text(316, 235, 12, "text field", Ui.CREAM, false); ui.inset(310, 260, 230, 22, true); ui.text(316, 265, 12, "focused field", Ui.CREAM, false);
  ui.text(80, 340, 22, "SHIP GALLERY", new double[] { 255, 224, 150 }, false); ui.text(80, 372, 11, "Hull is in one piece. Cannons 49/700 Masts 3/10", new double[] { 218, 202, 170 }, false);
  ui.panel(640, 60, 560, 150, 250); ui.text(920, 80, 22, "VICTORY!", new double[] { 255, 224, 150 }, true);
  SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
  java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
  Font f = Font.createFont(Font.TRUETYPE_FONT, new java.io.File("tools/LibreBaskerville-Regular.ttf"));
  ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
  javax.imageio.ImageIO.write(im, "png", new java.io.File("/tmp/ys/gui.png")); } }
