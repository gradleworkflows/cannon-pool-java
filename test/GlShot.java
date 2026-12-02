import com.badlogic.gdx.*; import com.badlogic.gdx.backends.lwjgl3.*; import com.badlogic.gdx.graphics.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import cp.port.*; import java.util.*;
/** real OpenGL shot of a port (needs xvfb + mesa): GlShot out.png id x hour */
public class GlShot extends ApplicationAdapter {
  static String[] A; int n = 0; GdxRenderer rr; PortScreen ps; Ui ui = new Ui();
  @Override public void create() {
    Art.reader = f -> Gdx.files.internal("art/" + f).readBytes(); Art.parse(Gdx.files.internal("art/index.json").readString("UTF-8")); rr = new GdxRenderer("art");
    Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); ps = new PortScreen();
    try { com.badlogic.gdx.utils.JsonValue r = new JsonReader().parse(Gdx.files.internal("ships.json").readString("UTF-8")); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m)); } catch (Exception e) { throw new RuntimeException(e); }
    if (System.getenv("SNOW") != null) { ps.snowStart = Double.parseDouble(System.getenv("SNOW")); } if (System.getenv("LAT") != null) Roster.R.lat = Double.parseDouble(System.getenv("LAT"));
    ps.open(A[1]); double x = Double.parseDouble(A[2]); ps.hour = Double.parseDouble(A[3]); ps.capZ = ps.isl.hz; ps.capX = x; ps.camX = x - 640;
  }
  @Override public void render() {
    ps.dtOverride = 0.03; ui.clear(); ps.frame(ui, 0, 0, false, false, -1, k -> false); ps.camX = ps.capX - 640; n++;
    Gdx.gl.glClearColor(0, 0, 0, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    if (n >= Integer.getInteger("frames", 40) - 1 || n < 3) rr.render(ps.scene, ui, n * 0.03, 0, 0, 1280, 720);
    if (n == 3 && A.length > 4) { Weather w = World.S.weather; w.lat = Double.parseDouble(A[4]); if (A.length > 5) { w.force = Integer.parseInt(A[5]); w.begin(w.force == 0 ? Weather.FAIR : Weather.STORM); } }
    if (n == 2) { System.out.println("WEATHER fog=" + ps.scene.weather.fog + " dark=" + ps.scene.weather.darkness() + " phase=" + ps.scene.weather.phase); StringBuilder sb = new StringBuilder("H "); for (double xx = 13100; xx < 14700; xx += 100) sb.append((int) ps.gen.height(xx)).append(" "); System.out.println(sb + " shoreR " + ps.gen.rightShore + " SEA " + Data.SEA); }
    if (n == Integer.getInteger("frames", 40)) { Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, 1280, 720); PixmapIO.writePNG(Gdx.files.absolute(A[0]), pm); Gdx.app.exit(); }
  }
  public static void main(String[] a) { A = a; Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setWindowedMode(1280, 720); c.setForegroundFPS(0); c.useVsync(false); c.setInitialVisible(false); new Lwjgl3Application(new GlShot(), c); }
}
