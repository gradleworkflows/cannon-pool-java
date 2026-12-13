import cp.yard.*; import com.badlogic.gdx.*; import com.badlogic.gdx.backends.lwjgl3.*; import com.badlogic.gdx.graphics.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** the whole new feature set in a real OpenGL battle: boat + crane salvage (by the real key path), a shark biting the rowers, men overboard rescued, the bells (fog, the captain's own), the HUD. GlSalvage outPrefix -> outPrefix_<name>.png (upside down) and a story on stdout */
public class GlSalvage extends ApplicationAdapter {
  static String[] A; GdxRenderer rr; Battle bt; InputState in = new InputState(); int n = 0; World S; Body p; String lastMsg = ""; int phase = 0; double phT = 0; int bad = 0; Set<String> shot = new HashSet<>(); int lastState = -9;
  void chk(String s, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + s); if (!c) bad++; }
  void snap(String name) { if (!shot.add(name)) return; Gdx.gl.glClearColor(0, 0, 0, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); rr.render(bt.scene, bt.ui, World.S.t, 0, 0, 1280, 720); Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, 1280, 720); PixmapIO.writePNG(Gdx.files.absolute(A[0] + "_" + name + ".png"), pm); pm.dispose(); System.out.println("   [shot " + name + " at frame " + n + "]"); }
  @Override public void create() {
    Art.reader = f -> Gdx.files.internal("art/" + f).readBytes(); Art.parse(Gdx.files.internal("art/index.json").readString("UTF-8")); rr = new GdxRenderer("art"); Weapon.load(); Rng.seedM32(5); Roster.R.newGame(); Roster.R.gold = 100000;
    JsonValue r = new JsonReader().parse(Gdx.files.internal("ships.json").readString("UTF-8")); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design D = Design.parse(Js.str(m));
    Map<String, Object> m2 = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m2); Design E = Design.parse(Js.str(Sea.seaD(Dsg.mirrorDesign(m2))));
    bt = new Battle(D, inv, sa.getInt("invCap"), E, 60000, "Mine", "Foe"); bt.scene.sky = true; bt.scene.hour = 15; S = World.S; p = S.player; Squad.DARK = 0; in.mouse = false; in.cx = 640; in.cy = 300;
  }
  void setup() {
    Design d = p.idz != null ? p.idz : p.design; Squad q = p.squad; Design.Deck top = null; for (Design.Deck Dk : d.decks) if (top == null || Dk.y < top.y) top = Dk; double cx = (top.x0 + top.x1) / 2; for (double[] nd : q.nav.nodes) if (nd[2] == 1 && Math.abs(nd[1] - Interior.dkTop(top, nd[0])) < 3 && nd[0] > top.x0 + 10) { cx = nd[0] - 8; break; }
    Design.Gear c = new Design.Gear(); c.x = cx; c.y = Interior.seaFloor(d, cx); c.type = 1; d.cranes.add(c); Design.Gear b = new Design.Gear(); b.x = cx + 12; b.y = c.y; b.type = 4; d.boats.add(b);
    p.squad.alarm(false);
    { Design.Bell bl = new Design.Bell(); bl.type = 1; double bh = (Double) Smiths.BELLS[1][3]; for (double[] nd : q.nav.nodes) { if (nd[2] != 1 || Math.abs(nd[1] - Interior.dkTop(top, nd[0])) > 3 || nd[0] < top.x0 + 80 || nd[0] > top.x1 - 80 || bl.y != 0) continue; bl.x = nd[0]; for (double hh = 12; hh <= 60; hh += 4) { double yy = nd[1] - hh - bh / 2; if (Interior.bellWhy(d, bl.x, yy, 1) == null) { bl.y = yy; d.bells.add(bl); break; } } } System.out.println("bell hung: " + d.bells.size()); }
    System.out.println("crane at " + cx + ", the yard says: " + Interior.seaWhy(d, b.x, 4, -1));
  }
  Flotsam flo(double dx, boolean crate, int gold) { Flotsam f = new Flotsam(); f.crate = crate; f.floating = true; f.x = p.x + dx; f.y = S.surfaceY(f.x); f.drops.add(new Loot.Drop("gold", "", gold)); S.flotsam.add(f); return f; }
  @Override public void render() {
    n++; p.vx = 0; p.vy = 0; if (n == 1) { bt.frame(1 / 60.0, in); if (p.squad == null) System.out.println("no squad yet"); else setup(); return; }
    phT += 1 / 60.0;
    if (S.msg != null && !S.msg.equals(lastMsg) && S.msgT > 0) { lastMsg = S.msg; System.out.println("   [" + String.format("%5.1f", S.t) + "s] " + S.msg); }
    bt.frame(1 / 60.0, in); in.salvage = false; in.bell = false; in.bellFog = false; in.right = false; in.recentre = n == 3; in.zoomOut = n > 5 && n < Integer.getInteger("zo", 120); int st = S.salv.isEmpty() ? -1 : S.salv.get(0).state;
    switch (phase) {
      case 0: if (phT > 40) { phase = 1; phT = 0; Flotsam f = flo(140, false, 60); S.salvSel = f; System.out.println("== barrel afloat; the captain picks it and presses the salvage key"); snap("0_afloat"); in.salvage = true; { Squad q = p.squad; Design dd = p.idz != null ? p.idz : p.design; int node = q.nav.nearest(dd.cranes.get(0).x, dd.cranes.get(0).y, 60); int[] md = new int[20]; int same = 0; for (Crew cw : q.crew) { md[cw.mode]++; int h = cw.here(); if (h >= 0 && node >= 0 && q.comp[h] == q.comp[node]) same++; } System.out.println("   crew " + q.crew.size() + " modes " + Arrays.toString(md) + " in the crane's compartment " + same + " (node " + node + ")"); } } break;
      case 1: { if (st != lastState && st >= 0) { String[] nm = { "board", "unfold", "lower", "out", "load", "back", "hoist", "fold" }; System.out.println("   salvage state -> " + nm[st] + " (" + String.format("%.1f", S.t) + "s)"); lastState = st; }
        if (!S.salv.isEmpty()) { Salvage.Op o = S.salv.get(0); if (st == 1 && o.u > 0.5) snap("1_swinging_out"); if (st == 2 && o.drop > 0.5) snap("2_lowering"); if (st == 3 && phT > 25) snap("3_rowing"); if (st == 4) snap("4_loading"); if (st == 5 && o.t > 4) snap("5_rowing_back"); if (st == 6 && o.drop > 0.5) snap("6_hoisting"); }
        if (S.salv.isEmpty() && st == -1 && phT > 20 && lastState >= 0) { chk("the first trip finished", true); phase = 2; phT = 0; lastState = -9; System.out.println("== second barrel, and a shark"); Flotsam f = flo(150, true, 90); S.salvSel = f; in.salvage = true; }
        if (phT > 400) { chk("the first trip ended in time", false); phase = 9; } break; }
      case 2: { if (System.getenv("GL_FIRST") != null) { phase = 9; break; } if (!S.salv.isEmpty()) { Salvage.Op o = S.salv.get(0); if (o.state == Salvage.OUT && phT > 10 && !shot.contains("shark_spawned")) { shot.add("shark_spawned"); double sx = o.x + 60; S.sea.spawn(S, Creatures.find("shark2"), sx, S.surfaceY(sx) + 30); System.out.println("   a shark at 60 units from the boat"); }
          if (shot.contains("shark_spawned") && o.warned) snap("7_shark_warned"); }
        if (phT > 90 || (S.salv.isEmpty() && phT > 20)) { snap("8_after_shark"); phase = 3; phT = 0; for (int i = 0; i < 3; i++) { Crew cw = p.squad.crew.get(6 + i); cw.fall(S, p, 20 + 20 * i); } System.out.println("== three men overboard"); } break; }
      case 3: if (phT > 6) { snap("9_overboard"); phase = 4; phT = 0; in.salvage = true; System.out.println("== the captain presses the salvage key with nothing picked"); } break;
      case 4: { if (!S.salv.isEmpty()) { Salvage.Op o = S.salv.get(0); if (o.state == Salvage.OUT && o.rescue && phT > 6) snap("10_rescue_out"); if (o.pass.size() > 0) snap("11_rescued_aboard"); }
        if (phT > 200 || (S.salv.isEmpty() && phT > 20)) { int swimming = 0; for (Crew cw : S.swimmers) if (!cw.dead()) swimming++; System.out.println("   men still in the water " + swimming); phase = 5; phT = 0; S.weather.fogOv = 0.9; System.out.println("== thick fog: the crew should ring the fog signal; then the captain rings the hour with N"); } break; }
      case 5: if (phT > 3) { in.bell = true; phase = 6; phT = 0; } break;
      case 6: if (phT > 14) { snap("12_hud_end"); chk("the bell strokes were counted (" + ShipBell.strikes + ")", ShipBell.strikes > 0); phase = 9; } break;
    }
    if (phase >= 9) { System.out.println("GL_ERROR " + Gdx.gl.glGetError() + " frames " + n + " " + (bad == 0 ? "ALL OK" : bad + " FAILED")); Gdx.app.exit(); }
    if (n > 60 * 900) { System.out.println("TIMEOUT in phase " + phase); Gdx.app.exit(); }
  }
  public static void main(String[] a) { A = a; Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setWindowedMode(1280, 720); c.setForegroundFPS(0); c.useVsync(false); c.setInitialVisible(false); new Lwjgl3Application(new GlSalvage(), c); }
}
