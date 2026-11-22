import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.awt.image.BufferedImage; import java.util.*; import javax.imageio.ImageIO;
/** JobsShot prefix: the crew screen with a sailor's job, the job board with a vacancy, and the shop's rations */
public class JobsShot {
  static void shot(Ui ui, String out) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); ImageIO.write(im, "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster R = Roster.R; R.newGame(); R.day = 40; R.food = 55; R.citrus = 20;
    Roster.Sailor g = Jobs.holders(R.aboard(), Jobs.GUN).get(0); g.hunger = 6.5; g.scurvy = 18;
    Roster.Sailor sg = Jobs.holders(R.aboard(), Jobs.SURG).get(0); sg.job = null;
    CrewScreen cs = new CrewScreen(); cs.cap = 20; cs.sel = 0; Ui ui = new Ui(); cs.frame(ui, 0, 0, false, false, 0);
    List<Roster.Sailor> L = R.aboard(); for (int i = 0; i < L.size(); i++) if (L.get(i) == g) cs.sel = i; ui = new Ui(); cs.frame(ui, 0, 0, false, false, 0); shot(ui, a[0] + "_job_sailor.png");
    cs.tab = 2; cs.jsel = Jobs.SURG; ui = new Ui(); cs.frame(ui, 0, 0, false, false, 0); shot(ui, a[0] + "_job_board.png");
    ShopScreen sh = new ShopScreen(); sh.tab = Shop.CONSUMABLES; Inventory inv = new Inventory(); ui = new Ui(); sh.frame(ui, 0, 0, false, false, 0, inv); sh.sel = 0; ui = new Ui(); sh.frame(ui, 0, 0, false, false, 0, inv); shot(ui, a[0] + "_shop_food.png");
    sh.sel = 1; ui = new Ui(); sh.frame(ui, 0, 0, false, false, 0, inv); shot(ui, a[0] + "_shop_juice.png");
  }
}
