import cp.*; import cp.app.*; import cp.draw.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** OrdersShot ships.json out.png : the ORDERS panel of the battle HUD, opened and used by mouse clicks */
public class OrdersShot { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0)); int[] inv = A.inv.clone(); inv[3] = 5;
  Design d0 = A.design; double x0 = 1e9, x1 = -1e9, y1 = -1e9; for (Block bl : d0.blocks) for (double[] q : bl.pts) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y1 = Math.max(y1, q[1]); } double cx = (x0 + x1) / 2; Design.Batt b = new Design.Batt(); b.x0 = cx - 40; b.x1 = cx + 40; b.y1 = y1 - 8; b.y0 = y1 - 60; b.kind = "magazine"; d0.batts.add(b);
  Battle bt = new Battle(d0, inv, A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  System.out.println("aim lines on by default: " + bt.aimOn + ", ammo belt open by default: " + bt.hbOpen);
  double bx = 590 + 110 + 50, by = 694 + 11;
  in.cx = bx; in.cy = by; in.mouse = true; bt.frame(1 / 60.0, in); in.mouse = false; bt.frame(1 / 60.0, in);
  System.out.println("ORDERS panel open after a click: " + bt.ordersOpen);
  double px = 8 + 115, py = 528 - 8 - 150 + 34 + 14;
  in.cx = px; in.cy = py; in.mouse = true; bt.frame(1 / 60.0, in); in.mouse = false; bt.frame(1 / 60.0, in);
  System.out.println("keg ordered by clicking THROW KEG OVER THE BOW: queue " + World.S.player.squad.kegQ.size());
  Ui ui = bt.ui; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); BufferedImage im = sr.image(); Graphics2D gg = im.createGraphics();
  gg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(gg, t); ImageIO.write(im, "png", new java.io.File(a[1]));
} }
