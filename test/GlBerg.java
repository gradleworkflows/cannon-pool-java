import com.badlogic.gdx.*; import com.badlogic.gdx.backends.lwjgl3.*; import com.badlogic.gdx.graphics.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** real OpenGL shot of icebergs at sea (xvfb + mesa): GlBerg out.png ships.json zoom */
public class GlBerg extends ApplicationAdapter {
  static String[] A; int n = 0; GdxRenderer rr; Battle bt; InputState in = new InputState(); double zz;
  @Override public void create() {
    Art.reader = f -> Gdx.files.internal("art/" + f).readBytes(); Art.parse(Gdx.files.internal("art/index.json").readString("UTF-8")); rr = new GdxRenderer("art");
    Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); zz = Double.parseDouble(A[2]);
    try { Gallery g = new Gallery(); g.addText(new String(java.nio.file.Files.readAllBytes(Paths.get(A[1]))), "x.json"); Gallery.Entry E = Gallery.Entry.of(g.ships.get(0)); bt = new Battle(E.design, E.inv.clone(), E.cap, E.mirror, 3200, "A", "B"); } catch (Exception e) { throw new RuntimeException(e); }
    World S = World.S; Body p = S.player; S.weather.lat = 0.1; S.weather.force = 0; S.weather.begin(Weather.FAIR); S.weather.snow = 0.7; S.bergsInit = true; S.bergs.clear();
    S.bergs.add(Bergs.make(p.x + 900, 320, 220, 700, 4, false)); S.bergs.add(Bergs.make(p.x + 1700, 200, 130, 380, 13, false)); S.bergs.add(Bergs.make(p.x + 2200, 55, 22, 30, 22, true));
  }
  @Override public void render() {
    World S = World.S; Body p = S.player; n++; for (int i = 0; i < 2; i++) bt.frame(1 / 60.0, in); World.Berg b0 = S.bergs.get(0);
    bt.scene.update(S, 0, b0.x, b0.y + 40, 1280 / zz, 720 / zz, zz);
    Gdx.gl.glClearColor(0, 0, 0, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    if (n >= Integer.getInteger("frames", 12) - 1) rr.render(bt.scene, bt.ui, n * 0.03, 0, 0, 1280, 720);
    if (n == Integer.getInteger("frames", 12)) { Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, 1280, 720); PixmapIO.writePNG(Gdx.files.absolute(A[0]), pm); Gdx.app.exit(); }
  }
  public static void main(String[] a) { A = a; Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setWindowedMode(1280, 720); c.setForegroundFPS(0); c.useVsync(false); c.setInitialVisible(false); new Lwjgl3Application(new GlBerg(), c); }
}
