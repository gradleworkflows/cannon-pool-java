import cp.yard.*; import com.badlogic.gdx.*; import com.badlogic.gdx.backends.lwjgl3.*; import com.badlogic.gdx.graphics.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** real OpenGL duel, galleon vs mirrored galleon, firing: GlBattle outPrefix  -> outPrefix_<frame>.png (upside down: framebuffer order) */
public class GlSails extends ApplicationAdapter {
  static String[] A; GdxRenderer rr; Battle bt; InputState in = new InputState(); int n = 0;
  @Override public void create() {
    Art.reader = f -> Gdx.files.internal("art/" + f).readBytes(); Art.parse(Gdx.files.internal("art/index.json").readString("UTF-8")); rr = new GdxRenderer("art"); rr.perf = Boolean.getBoolean("perf");
    Rng.seedM32(5); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(Gdx.files.internal("ships.json").readString("UTF-8")); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.getInt(i);
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); dress(m); Quarters.auto(m); Design D = Design.parse(Js.str(m));
    Map<String, Object> m2 = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m2); Design E = Design.parse(Js.str(Sea.seaD(Dsg.mirrorDesign(m2))));
    bt = new Battle(D, inv, sa.getInt("invCap"), E, Double.parseDouble(System.getProperty("dist","3000")), "Mine", "Foe"); bt.scene.sky = true; bt.scene.hour = 15;
  }
  static void dress(Map<String, Object> m) {
    String[][] plan = { null, { "trap", "trap", "trap" }, { "lateen" }, { "lug", "lug", "lug" } }; List<Object> ms = Js.L(m.get("masts"));
    for (int i = 1; i < plan.length && i < ms.size(); i++) { Map<String, Object> k = Js.O(ms.get(i)); ArrayList<Object> cs = new ArrayList<>(); for (String p : plan[i]) cs.add(YardRig.custPreset(p, Js.str(k.get("rig")))); k.put("cs", cs); }
  }
  @Override public void render() {
    n++; in.mouse = (n % 120) < 40; in.cx = 1000; in.cy = 330; in.digit = n % 300 == 1 ? 0 : -1; in.right = n < 200;
    bt.frame(1 / 60.0, in);
    boolean shot = false; for (String s : System.getProperty("shots", "120,500,800").split(",")) if (n == Integer.parseInt(s)) shot = true; if (!shot && !rr.perf) return;
    Gdx.gl.glClearColor(0, 0, 0, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); rr.render(bt.scene, bt.ui, World.S.t, 0, 0, 1280, 720);
    for (String s : System.getProperty("shots", "120,500,800").split(",")) if (n == Integer.parseInt(s)) { Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, 1280, 720); PixmapIO.writePNG(Gdx.files.absolute(A[0] + "_" + n + ".png"), pm); }
    if (n >= Integer.getInteger("last", 800)) { if (rr.perf) System.out.println(rr.perfTxt.replace("\n", " | ")); System.out.println("GL_ERROR " + Gdx.gl.glGetError() + " calls " + rr.drawCalls); Gdx.app.exit(); }
  }
  public static void main(String[] a) { A = a; Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setWindowedMode(1280, 720); c.setForegroundFPS(0); c.useVsync(false); c.setInitialVisible(false); new Lwjgl3Application(new GlSails(), c); }
}
