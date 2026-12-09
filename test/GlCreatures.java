import cp.Game; import cp.yard.*; import com.badlogic.gdx.*; import com.badlogic.gdx.backends.lwjgl3.*; import com.badlogic.gdx.graphics.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** real OpenGL render of a sea battle with creatures (xvfb + mesa): GlCreatures out.png  — a whale blowing, a shark circling the deck, a school, through GdxRenderer (atlas if packed) */
public class GlCreatures extends ApplicationAdapter {
  static String[] A; GdxRenderer rr; World S; SceneView sc = new SceneView(); Ui ui = new Ui(); Game.Input in = new Game.Input(); int n = 0; Creatures.Animal whale;
  @Override public void create() {
    Art.reader = f -> Gdx.files.internal("art/" + f).readBytes(); Art.parse(Gdx.files.internal("art/index.json").readString("UTF-8")); rr = new GdxRenderer("art");
    Rng.seedM32(7); Weapon.load(); Roster.R.newGame(); Game.PEACE = true; Creatures.EVERYWHERE = true;
    JsonValue r = new JsonReader().parse(Gdx.files.internal("ships.json").readString("UTF-8")); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.getInt(i);
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design D = Design.parse(Js.str(m));
    Game.initEndless(D, inv, sa.getInt("invCap")); S = World.S; S.floorM = 2000; for (int i = 0; i < 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); } S.sea.animals.clear();
    double x = S.player.x; whale = S.sea.spawn(S, Creatures.find("humpback0"), x + 1700, 700); whale.st = Creatures.ST_BLOW; whale.stT = 60; whale.b.place(x + 1700, S.surfaceY(x + 1700) + 25, -1); whale.fade = 1; whale.cd = 0;
    Creatures.Animal t = S.sea.spawn(S, Creatures.find("tuna"), x - 500, S.surfaceY(x) + 150); t.fade = 1; Creatures.Animal sh = S.sea.spawn(S, Creatures.find("shark0"), x - 250, S.surfaceY(x) + 90); sh.fade = 1; sh.st = Creatures.ST_CIRCLE; sh.stT = 0;
  }
  @Override public void render() {
    S.t += 1 / 60.0; Game.update(1 / 60.0, in); double cx = S.player.x + 800; sc.update(S, 1 / 60.0, cx, 520, 1280 / 0.45, 720 / 0.45, 0.45); ui.clear(); n++;
    Gdx.gl.glClearColor(0, 0, 0, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); rr.render(sc, ui, n / 60.0, 0, 0, 1280, 720);
    if (n == Integer.getInteger("frames", 240)) { Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, 1280, 720); PixmapIO.writePNG(Gdx.files.absolute(A[0]), pm);
      System.out.println("whale x " + whale.b.x + " y " + whale.b.y + " surf " + S.surfaceY(whale.b.x) + " st " + whale.st + " fade " + whale.fade + " ship x " + S.player.x + " critters verts " + sc.critters.n + " top " + sc.top.n); for (Batch2.Run ru : sc.critters.runs) { float mnx = 1e9f, mxx = -1e9f, mny = 1e9f, mxy = -1e9f; for (int i = ru.first; i < ru.first + ru.count; i++) { float vx = sc.critters.v[i * Batch2.STRIDE], vy = sc.critters.v[i * Batch2.STRIDE + 1]; mnx = Math.min(mnx, vx); mxx = Math.max(mxx, vx); mny = Math.min(mny, vy); mxy = Math.max(mxy, vy); } System.out.println("run " + ru.tex + " n " + ru.count + " x " + mnx + ".." + mxx + " y " + mny + ".." + mxy); } System.out.println("animals " + S.sea.animals.size() + " blows " + S.sea.stats[4] + " splashes " + S.sea.stats[6] + " drawCalls " + rr.drawCalls + " GL_ERROR " + Gdx.gl.glGetError()); Gdx.app.exit(); }
  }
  public static void main(String[] a) { A = a; Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setWindowedMode(1280, 720); c.setForegroundFPS(0); c.useVsync(false); c.setInitialVisible(false); new Lwjgl3Application(new GlCreatures(), c); }
}
