package cp.app;

import com.badlogic.gdx.Input;
import cp.*;
import cp.draw.*;
import cp.port.*;
import java.util.function.IntPredicate;

/** A port you walk around: a side-on slice of the island (sea, pier with your ship, beach, hills, the town, a cliff with a lighthouse) drawn in 1280 x 720 units, with the captain walking
 *  left and right. The island comes from PortGen (a PortDef file), the buildings are walls / roofs / doors from the port art sheets. Standing at a door shows a prompt; E (or a click on it)
 *  returns an action word for Menus: "shop", "crew", "hold", "yard", "sail". No OpenGL in here. */
public final class PortScreen {
  static final double SEA = 590, W = 1280, CREAM_A = 255;
  static final double[] CREAM = Ui.CREAM, GOLD = { 255, 232, 156 }, DIM = { 214, 200, 160 }, GREY = { 90, 90, 90 };
  public PortDef def; public PortGen gen; public cp.port.Island isl; public int capZ; public double zCool; public double capX, capH, capVy, camX, t, face = 1, phase; public String near, nearAction; String nearText; double nearX;
  /** the harbour's own sea: your ship (the shipyard's current design) floats in the real battle world and is drawn by the battle's renderer; the captain is drawn here with the same figure and animation as aboard */
  public Design ship; public final SceneView scene = new SceneView(); public World world; Design built; public double Z = 2.1, hour = 14, shipHalf, shipDraft, shipUp, moorX, camMin;
  final CrewAnim.State rig = new CrewAnim.State(); final double[] J = new double[CrewAnim.N]; CrewAnim.Style style; boolean run;
  boolean moving; double lastNs; public Double dtOverride; Ui ui; double mx, my;
  /** 0..1: how much of a cobbled street runs in front of the houses here (the captain walks on it, a little lower than the house bases) */
  double lane(double wx) { return PortGen.ss((wx - def.townL) / 160) * PortGen.ss((def.townR - wx) / 160); }
  public PortLayout layout; public PortEditor editor;
  double dtLast; public PortScreen() { }
  public void open(PortDef d) { cp.Quests.arrive(d.name != null ? d.name : d.id); def = d; gen = new PortGen(d); isl = new cp.port.Island(gen); capZ = isl.hz; layout = loadLayout(d.id); if (editor != null) editor.reset(); world = null; capX = d.seaRight ? d.dockX - 300 : Math.max(d.dockX + 60, gen.leftShore + 280); capH = isl.walk(capX, capZ); camX = clampCam(capX - W / 2); t = 0; lastNs = 0; }
  /** the saved layout of a port: the player's own file first, then the one shipped with the game; null = the procedural town */
  public static String layoutFile(String id) { return System.getProperty("user.home") + java.io.File.separator + "CannonPool_port_" + id + ".json"; }
  static PortLayout loadLayout(String id) {
    try { java.io.File f = new java.io.File(layoutFile(id)); if (f.exists()) return PortLayout.parse(new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8")); } catch (Exception e) { }
    try { return PortLayout.parse(Art.text("ports/layout_" + id + ".json")); } catch (RuntimeException e) { return null; }
  }
  public void open(String id) { open(PortDef.load(id)); }
  double camMax = 1e18;
  double clampCam(double c) { return Math.max(camMin, Math.min(Math.min(camMax, def.width - W), c)); }
  /** the walking limits: the pier end on the sea side, the shore (or the cliff edge) on the other */
  public double minX() { return def.seaRight ? Math.max(60, gen.leftShore - 120) : def.dockX + 24; }
  public double maxX() { return def.seaRight ? def.dockX + def.dockLen - 24 : gen.rightShore - 150; }
  double sailX() { return def.seaRight ? def.dockX + def.dockLen - 40 : def.dockX + 40; }
  public double sx(double wx) { return wx - camX; }
  static double sy(double h) { return SEA - h; }

  // ---- logic: walking, the camera, what is in reach
  /** the steepest slope he climbs, and the tallest single step up or across to the next layer. The test looks a fixed distance ahead, so it does not depend on the frame rate (it used to allow a fixed rise per frame, which made slopes into walls on a slow machine and anything climbable on a fast one) */
  public static final double WALK_SLOPE = 2.6, WALK_STEP = 12, STEP_Z = 40;
  public boolean wall(double nx, double stepX) {
    double dir = Math.signum(nx - capX), look = Math.max(6, stepX); if (dir == 0) return false;
    if (isl.walk(nx, capZ) - capH > Math.max(WALK_STEP, WALK_SLOPE * stepX)) return true;                      // a sheer rise right in front of his feet
    return isl.walk(Math.max(minX(), Math.min(maxX(), capX + dir * look)), capZ) - capH > WALK_SLOPE * look;     // a slope steeper than he can climb, seen a little ahead
  }
  public void step(double dt, IntPredicate held) {
    if (def == null) return; dt = Math.min(dt, 0.05); t += dt;
    boolean l = held.test(Input.Keys.A) || held.test(Input.Keys.LEFT), r = held.test(Input.Keys.D) || held.test(Input.Keys.RIGHT), run = held.test(Input.Keys.SHIFT_LEFT) || held.test(Input.Keys.SHIFT_RIGHT);
    double v = (r ? 1 : 0) - (l ? 1 : 0); moving = v != 0; this.run = run; if (moving) { face = v; phase += dt * (run ? 13 : 9); }
    double nx = Math.max(minX(), Math.min(maxX(), capX + v * (run ? 330 : 190) * (1 - 0.42 * snowD()) * dt)), stepX = Math.abs(nx - capX);
    if (def != null && stepX > 0 && (wall(nx, stepX) || capZ != isl.hz && isl.walk(nx, capZ) < lvl() - cp.port.Island.KNEE && isl.walk(nx, capZ) <= capH)) { nx = capX; stepX = 0; moving = false; }                    // a wall or a cliff face: he does not walk up it, and the sea is not walked into
    capX = nx; zCool -= dt;
    boolean zi = held.test(Input.Keys.W) || held.test(Input.Keys.UP), zo = held.test(Input.Keys.S) || held.test(Input.Keys.DOWN);
    if ((zi || zo) && zCool <= 0) { int nz = capZ + (zi ? 1 : -1); zCool = 0.22; if (nz >= 0 && nz < isl.L) { double tg = isl.walk(capX, nz); if (tg >= lvl() - cp.port.Island.KNEE && Math.abs(tg - capH) <= STEP_Z) capZ = nz; } }   // one footstep in or out: onto land, not up a wall, not into deep water
    double g = isl.walk(capX, capZ);
    if (g >= capH || capH - g <= Nav.MAX_SLOPE * stepX + 1.5) { capH = g; capVy = 0; }                                                          // up a slope or a step, or down along the ground: his feet stay on it
    else { capVy += 1900 * dt; capH -= capVy * dt; if (capH <= g) { capH = g; capVy = 0; } }                                                     // the ground fell away (the pier end, a ledge): he falls, he never floats
    wadeFx(dt);
    camX += (clampCam(capX - W / 2 + face * 90) - camX) * Math.min(1, dt * 4);
    if (style == null) { Weapon sw = Weapon.get("arming"); style = CrewAnim.style(sw, null); }
    CrewAnim.target(moving ? (run ? CrewAnim.A_RUN : CrewAnim.A_WALK) : CrewAnim.A_IDLE, style, null, 0, phase, 1, t, J); CrewAnim.step(rig, J, dt, moving ? 18 : 12);
    near = null; nearAction = null; double best = 52;
    if (layout != null) { for (PortLayout.Piece p : layout.pieces) if (!p.action.isEmpty()) { double dx = p.x + p.w / 2, d = Math.abs(capX - dx); if (d < best) { best = d; nearAction = p.action; nearText = verb(p.action, p.label); near = p.label; nearX = dx; } } }
    else for (PortDef.Bld b : def.buildings) if (b.action != null) { double dx = b.x - b.w / 2 + b.w * b.door, d = Math.abs(capX - dx); if (d < best) { best = d; nearAction = b.action; nearText = verb(b); near = b.label == null ? b.type : b.label; nearX = dx; } }
    double dd = Math.abs(capX - sailX()); if (dd < best) { best = dd; nearAction = "sail"; nearText = "Set sail"; near = "Your ship"; nearX = sailX(); }
    if (capZ != isl.hz) { near = null; nearAction = null; }                                                                                            // the doors and the ship are on the harbour layer
  }
  static String verb(String action, String label) { switch (action) { case "shop": case "crew": case "yard": case "smith": return "Enter the " + label; case "hold": return "Open the " + label; default: return label; } }
  static String verb(PortDef.Bld b) { switch (b.action) { case "shop": case "smith": return "Enter the " + b.label; case "crew": return "Enter the " + b.label; case "hold": return "Open the " + b.label; case "yard": return "Enter the " + b.label; default: return b.label; } }

  /** one frame; returns an action word when the captain used a door, else null */
  public String frame(Ui ui, double mx, double my, boolean down, boolean pressed, int key, IntPredicate held) {
    this.ui = ui; this.mx = mx; this.my = my; if (def == null) return null;
    double now = System.nanoTime(), dt = dtOverride != null ? dtOverride : (lastNs == 0 ? 0 : (now - lastNs) / 1e9); lastNs = now; dtLast = dt; if (editor != null && editor.active) { harbour(dt); } else { step(dt, held); harbour(dt); }
    if (editor == null) editor = new PortEditor(this);
    if (!editor.active) ambushStep(Math.min(dt, 0.05), key == Input.Keys.F, held != null && held.test(Input.Keys.Q), key == Input.Keys.G);
    if (key == Input.Keys.F4 && !editor.active && cp.Forge.TEST_TOOLS) { editor.toggle(); key = -1; }
    if (editor.active) { t += Math.min(dt, 0.05); draw(); editor.frame(ui, mx, my, down, pressed, key, held); return null; }
    draw();
    String act = null;
    if (nearAction != null && nearAction.equals("sail") && (key == Input.Keys.E || key == Input.Keys.ENTER) && cp.Carry.count() > 0) { cp.Carry.deliver(cp.Roster.R); msg = "You hand the carried pieces to the crew."; msgT = 4; }
    if (nearAction != null) { double px = 640 - 120, py = 636; boolean hot = Ui.in(mx, my, px, py, 240, 40); drawPrompt(px, py, hot && down, hot); if ((key == Input.Keys.E || key == Input.Keys.ENTER || (hot && pressed)) ) act = nearAction; }
    return act;
  }
  void drawPrompt(double x, double y, boolean down, boolean hot) {
    ui.plate(x, y, 240, 40, GREY, false, hot, down); String s = "E   " + nearText + (near != null && !nearText.contains(near) ? "" : ""); double fs = ui.fit(s, 17, 240, 40); ui.text(x + 120, y + (40 - fs) / 2 - 1, fs, s, CREAM, true);
  }

  // ---- drawing
  /** a textured polygon, into the scene's back layer while the far layers are drawn */
  void texp(double[][] P, String key, double r, double g, double b, double a, double[] m) {
    if (!bk) { ui.rects.tex(P, key, r, g, b, a, m); return; }
    double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = sc(P[i][0], P[i][1]);
    bkb().tex(Q, key, r, g, b, a, new double[] { m[0] / Z, m[1] / Z, m[2] / Z, m[3] / Z, (m[4] + camX) / Z, Data.SEA + (m[5] - SEA) / Z });
  }
  void quadTex(String key, double x0, double y0, double x1, double y1, double k, double ax, double ay, double r, double g, double b, double a) {
    if (Art.tex(key) == null) { fill(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, r * 0.6, g * 0.6, b * 0.6, a); return; }
    texp(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, key, r, g, b, a, new double[] { k, 0, 0, k, ax, ay });
  }
  /** the far layers are drawn into tiles the renderer keeps as pictures (they do not move, only the light and haze change them): FAR_CACHE off draws them live every frame, as before */
  public static boolean FAR_CACHE = !"false".equals(System.getProperty("cp.farcache"));
  static final double FTILE = W, TPAD = 24; Batch2 farOut; double vw = W;
  Batch2 bkb() { return farOut != null ? farOut : scene.back; }
  int farDepth() { return Math.min(isl.L - 1 - capZ, Math.max(16, isl.castleZ - capZ)); }
  void farGhosts() {
    if (!FAR_CACHE) { ghosts(true); return; }
    hzCol = skyHaze(); isl.city(capZ); scene.farTiles.clear();
    long ver = java.util.Objects.hash(def.id, capZ, Z, (int) (hzCol[0] / 4), (int) (hzCol[1] / 4), (int) (hzCol[2] / 4), (int) (dark() * 40), (int) Math.round(lvl() / 2));
    int t0 = (int) Math.floor(camX / FTILE), t1 = (int) Math.floor((camX + W) / FTILE);
    for (int id = t0; id <= t1; id++) scene.farTiles.add(farTile(id, ver, false));
    if (moving) scene.farTiles.add(farTile(face >= 0 ? t1 + 1 : t0 - 1, ver, true));      // the next one is made early, so nothing pops in when he gets there
  }
  SceneView.FarTile farTile(int id, long ver, boolean ahead) {
    SceneView.FarTile f = new SceneView.FarTile(); f.id = id; f.ver = ver; f.ahead = ahead; double yc = Data.SEA - (SEA - 360) / Z;
    f.x0 = (id * FTILE - TPAD) / Z; f.x1 = ((id + 1) * FTILE + TPAD) / Z; f.qx0 = id * FTILE / Z; f.qx1 = (id + 1) * FTILE / Z; f.y0 = yc - 360 / Z; f.y1 = yc + 360 / Z; f.geo = () -> farGeo(id); return f;
  }
  public static int FAR_BUILDS;
  public int farTileWidth() { return (int) FTILE; }
  public Batch2 farGeo(int id) {
    FAR_BUILDS++; Batch2 g = new Batch2(); double sCam = camX, sVw = vw; boolean sBk = bk; Batch2 sOut = farOut;
    camX = id * FTILE - TPAD; vw = FTILE + 2 * TPAD; farOut = g; bk = true;
    try { for (int d = farDepth(); d >= 1; d--) ghost(capZ + d, d, true); } finally { camX = sCam; vw = sVw; farOut = sOut; bk = sBk; }
    return g;
  }
  boolean bk;      // true while the far layers are drawn: into the scene's back layer (behind the sea and the ship) instead of over everything
  void fill(double[][] P, double r, double g, double b, double a) {
    if (!bk) { ui.rects.fill(P, r, g, b, a); return; }
    double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = sc(P[i][0], P[i][1]); bkb().fill(Q, r, g, b, a);
  }
  void rect(double x0, double y0, double x1, double y1, double r, double g, double b, double a) { fill(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, r, g, b, a); }
  /** a picture standing on a point: bottom centre at (x, y), `h` tall, tinted */
  void pic(String id, double x, double y, double h, boolean flip, double tint, double a) {
    String key = "port:" + id; Art.Tex T = Art.tex(key); if (T == null) return; double w = h * T.w / T.h, x0 = x - w / 2, y0 = y - h, kx = w / T.w, ky = h / T.h;
    double[] m = flip ? new double[] { -kx, 0, 0, ky, x0 + w, y0 } : new double[] { kx, 0, 0, ky, x0, y0 };
    double[][] Pq = { { x0, y0 }, { x0 + w, y0 }, { x0 + w, y0 + h }, { x0, y0 + h } };
    if (bk) { for (int i = 0; i < 4; i++) Pq[i] = sc(Pq[i][0], Pq[i][1]); m = new double[] { m[0] / Z, m[1] / Z, m[2] / Z, m[3] / Z, (m[4] + camX) / Z, Data.SEA + (m[5] - SEA) / Z }; bkb().tex(Pq, key, 255 * tint, 255 * tint, 255 * tint, a, m); return; }
    ui.rects.tex(Pq, key, 255 * tint, 255 * tint, 255 * tint, a, m);
  }
  void disc(double x, double y, double r, double cr, double cg, double cb, double a) { ui.circle(x, y, r, new double[] { cr, cg, cb }, a); }

  void draw() {
    if (world != null && System.getProperty("cp.level") != null) world.water.level = Double.parseDouble(System.getProperty("cp.level"));      // test hook: pin the tide
    cp.draw.WaterGfx.LEVEL = lvl();
    scene.back.clear(); scene.farTiles.clear(); hzCol = skyHaze(); double mn = 1 - 0.6 * dark(); mountains(0.18, 150, 110, 0xA1, new double[] { mix(128 * mn, hzCol[0], 0.55), mix(150 * mn, hzCol[1], 0.55), mix(176 * mn, hzCol[2], 0.55) }); mountains(0.38, 90, 70, 0xB2, new double[] { mix(96 * mn, hzCol[0], 0.35), mix(128 * mn, hzCol[1], 0.35), mix(128 * mn, hzCol[2], 0.35) });
    // no painted town behind: what lies behind is the real island, the farther z-layers (ghosts)
    // the lighthouse stands IN the ground: drawn before it, so the earth and the grass cover its foot (which is sunk well below the surface)
    if (capZ != isl.hz) { } else if (layout != null) { for (PortLayout.Piece p : layout.pieces) if (p.type.equals("lighthouse")) piece(p); } else for (PortDef.Bld b : def.buildings) if (b.type.equals("lighthouse") && (vis(b.x - 400) || vis(b.x + 400))) building(b);
    if (capZ != isl.hz) { farGhosts(); for (cp.port.Island.B b : isl.city(capZ)) if (b.kind == 3 || b.kind == 4) realBldg(b, capZ); terrain(); for (cp.port.Island.B b : isl.city(capZ)) if (b.kind != 3 && b.kind != 4) realBldg(b, capZ);   // the castle and the fort stand in the ground: drawn before it
       for (PortGen.Prop p : isl.props(capZ)) if (vis(p.x)) prop(p); thugs(); folk(); captain(); ghosts(false); night(); if (editor == null || !editor.active) hud(); return; }
    farGhosts(); terrain(); pier();
    if (layout != null) { for (PortGen.Prop p : gen.props) if (!p.front && p.x < def.wildR && vis(p.x)) prop(p); for (int ly = 1; ly <= 2; ly++) for (PortLayout.Piece p : layout.pieces) if (p.layer == ly && !p.type.equals("lighthouse")) piece(p); captain(); for (PortGen.Prop p : gen.props) if (p.front && p.x < def.wildR && vis(p.x)) prop(p); for (PortLayout.Piece p : layout.pieces) if (p.layer >= 3 && !p.type.equals("lighthouse")) piece(p); }
    else {
    for (PortGen.Prop p : gen.props) if (!p.front && vis(p.x)) prop(p);
    for (PortDef.Bld b : def.buildings) if (!b.type.equals("lighthouse") && (vis(b.x - 400) || vis(b.x + 400))) building(b);
    thugs(); folk(); captain();
    for (PortGen.Prop p : gen.props) if (p.front && vis(p.x)) prop(p);
    }
    ghosts(false); night(); if (editor == null || !editor.active) hud();
  }
  /** the layers around the one he stands on, from the one shared terrain: farther ones (z above his) rise behind, smaller and hazier; nearer ones lie in front, faded so they never hide him */
  void ghosts(boolean far) {
    hzCol = skyHaze(); if (far) { isl.city(capZ); bk = true; for (int d = Math.min(isl.L - 1 - capZ, Math.max(16, isl.castleZ - capZ)); d >= 1; d--) ghost(capZ + d, d, true); bk = false; } else for (int d = Math.min(3, capZ); d >= 1; d--) ghost(capZ - d, d, false);
  }
  /** the colour distant things melt into: the horizon of the sky as it is now (hour, storm, lightning), 0..255 */
  double[] hzCol = { 150, 176, 206 };
  double[] skyHaze() { cp.draw.SkyState k = cp.draw.SkyState.at(hour); if (scene.weather != null) k = k.storm(scene.weather.darkness(), scene.weather.flash); double nt = 1 - 0.6 * dark(); return new double[] { k.hor[0] * 255 * nt, k.hor[1] * 255 * nt, k.hor[2] * 255 * nt }; }   // at night the distance fades into the dark, not into a milky glow
  static double mix(double a, double b, double t) { return a * (1 - t) + b * t; }
  /** how far a far layer's ground stands up on its perspective lift at column i: all of it inland, tapering to nothing over the last 200 px before the sea, so the layer ends in a long wedge at the waterline instead of a wall; only the shore moves, the houses and trees inland keep their footing */
  static double coastK(double[] h, int i) {
    int n = 10; for (int k = 0; k <= n; k++) { int a = i - k, b = i + k; if (a >= 0 && h[a] < 0 || b < h.length && h[b] < 0) return PortGen.ss(k * PortGen.STEP / 200.0); } return 1;
  }
  double[] hzSoft, hzSrc;
  /** seen from another footstep the harbour strip is a hazy hill: its quay face (a sheer drop of 85 px in 40) would show as a cliff of dirt standing in the sea, so the picture of it uses the heights smoothed over about 240 px */
  double[] softHarbour(double[] h) {
    if (hzSoft != null && hzSrc == h && hzSoft.length == h.length) return hzSoft; double[] o = new double[h.length]; int R = 6;
    for (int i = 0; i < h.length; i++) { double sum = 0; int n = 0; for (int k = -R; k <= R; k++) { int j = Math.max(0, Math.min(h.length - 1, i + k)); sum += h[j]; n++; } o[i] = sum / n; }
    hzSrc = h; return hzSoft = o;
  }
  void ghost(int z, int d, boolean far) {
    double[] h = z == isl.hz ? softHarbour(isl.layer(z)) : isl.layer(z), hc = isl.layer(capZ), hzc = hzCol; double S = PortGen.STEP, sc = far ? 1 / (1 + d * 0.05) : 1, lift = far ? d * 6 : -d * 12, haze = far ? Math.min(0.42, d * 0.035) : 0, a = far ? 255 : 100.0 / d, dk = dark();
    double[] grass = { mix(98, hzc[0], haze), mix(142, hzc[1], haze), mix(56, hzc[2], haze) }, earth = { mix(100, hzc[0], haze), mix(74, hzc[1], haze), mix(50, hzc[2], haze) };
    int i0 = Math.max(0, (int) ((camX - 16) / S)), i1 = Math.min(h.length - 2, (int) ((camX + vw + 16) / S));
    for (int i = i0; i <= i1; i++) {
      if (far && (h[i] >= 0) != (h[i + 1] >= 0)) { double xe = (i * S - camX) + S * h[i] / (h[i] - h[i + 1]), wd = (740 - SEA) * 2.2, dir = h[i] >= 0 ? 1 : -1;   // the shore: the land goes on under the water as a slope, not a wall
        for (int w = 0; w < 5; w++) { double ww = wd * (0.72 + 0.14 * w); double[][] Wd = { { xe, SEA }, { xe + dir * ww, 740 }, { xe, 740 } }; double aw = w == 0 ? 120 : 34;      // five slopes laid over each other: the underwater edge of the shelf is soft, not a ruled line
          if (Art.tex("port:S_ground_dirt") != null) { texp(Wd, "port:S_ground_dirt", 235, 228, 222, aw, new double[] { 0.7, 0, 0, 0.7, -camX, 0 }); if (haze > 0.01) fill(Wd, hzc[0], hzc[1], hzc[2], aw * haze); } else fill(Wd, earth[0], earth[1], earth[2], aw); } }
      if (h[i] < 0 && h[i + 1] < 0) continue; double fv = far ? 1 : PortGen.ss((Math.max(h[i], h[i + 1]) - 6) / 36) * PortGen.ss((Math.max(h[i], h[i + 1]) - d * 12 - Math.max(hc[i], hc[i + 1]) + 4) / 30) * (far ? 1 : PortGen.ss((Math.min(hc[i], hc[i + 1]) + 4) / 22)); if (fv < 0.02) continue; double ai = a * fv; double xa = i * S - camX, xb = xa + S, ya = SEA - Math.max(0, h[i]) * sc - (far ? lift * coastK(h, i) : lift), yb = SEA - Math.max(0, h[i + 1]) * sc - (far ? lift * coastK(h, i + 1) : lift), bot = far ? 740 : Math.max(ya, yb) + 34;
      double[][] E = { { xa, ya }, { xb, yb }, { xb, bot }, { xa, bot } }, G = { { xa, ya }, { xb, yb }, { xb, yb + 14 }, { xa, ya + 14 } };
      if (Art.tex("port:S_ground_dirt") != null) { texp(E, "port:S_ground_dirt", 235, 228, 222, ai, new double[] { 0.7, 0, 0, 0.7, -camX, 0 }); if (haze > 0.01) fill(E, hzc[0], hzc[1], hzc[2], ai * haze); texp(G, "port:S_ground_dirt", 120, 190, 80, ai, new double[] { 0.7, 0, 0, 0.7, -camX, 0 }); if (haze > 0.01) fill(G, hzc[0], hzc[1], hzc[2], ai * haze); }
      else { fill(E, earth[0], earth[1], earth[2], ai); fill(G, grass[0], grass[1], grass[2], ai); }
    }
    if (far) for (cp.port.Island.B b : isl.city(z)) { boolean big = b.kind == 3 || b.kind == 4; bldg(b, z, sc, lift + (big ? 300 * sc : 0), big ? Math.min(haze, 0.42) : haze, a); }                    // see-through houses stacked on each other look like mush: the faded near layers keep only ground and plants
    if (!far) return;                                                                                       // the faded near layers: only the ground strip, never trees showing through things
    if (haze > 0.4) return;                                                                                  // plants cannot melt into the haze (a picture can only be darkened): the far ones are left out, the houses and the ground carry the distance
    for (PortGen.Prop p : isl.props(z)) { if (!vis(p.x)) continue; Art.Tex T = Art.tex("port:" + p.key); if (T == null) continue; double k = p.key.contains("tree") ? 0.58 : p.key.contains("rock") ? 0.85 : 0.7;
      double py = SEA - p.h * sc - lift + 3;
      if (far && h != null) { double fi = Math.max(0, Math.min(h.length - 2, p.x / PortGen.STEP)); int ii = (int) fi; double gh = h[ii] + (h[ii + 1] - h[ii]) * (fi - ii); if (gh < 3) continue;      // a far layer's props stand on the ground that is actually drawn: none over water, and they follow the shore taper with it
        py = SEA - gh * sc - lift * coastK(h, (int) Math.round(fi)) + 3; }
      pic(p.key, sx(p.x), py, T.h * k * sc, p.flip, p.tint * (1 - 0.3 * haze), far ? 255 : a); }
  }
  /** one building of the city on a faded layer: plain shapes, tinted toward the haze the farther the layer is */
  void realBldg(cp.port.Island.B b, int z) {
    double xa = sx(b.x); if (xa + b.w < -60 || xa > W + 60) return;
    if (b.kind <= 1) {
      PortDef.Bld n = new PortDef.Bld(); n.type = b.ind ? "workshop" : "house"; n.floors = b.floors; n.wall = WALLK[b.wall % WALLK.length]; n.roof = ROOFK[b.roof % ROOFK.length]; n.x = b.x + b.w / 2; n.w = b.w; n.h = b.h; n.chimney = b.wall % 2 == 0; n.worn = b.gray; n.door = 0.3 + 0.4 * ((b.x * 0.013) % 1);
      double g = Math.max(isl.height(b.x, z), isl.height(b.x + b.w, z)) - 1; bBase = g; foundation(sx(b.x) - 4, sx(b.x + b.w) + 4, sy(g), z, 1, 0, 0); building(n); doorOverlay(b, g); bBase = Double.NaN;
      if (b.kind == 0 && !b.gray && (b.wall + b.roof) % 3 != 0) fence(b.x - 6, b.x + b.w + 6, g, (b.wall + b.roof) % 3 == 1 ? "N_iron_fence" : "N_fence_picket");     // a garden fence along the front
      return;
    }
    bldg(b, z, 1, 0, 0, 255);
  }
  /** a fenced crop field standing on the layer's ground: wheat, cabbages or vines in furrowed soil, with a wooden fence at both ends */
  void field(cp.port.Island.B b, int z, double sc, double lift, double haze, double xa) {
    int type = b.wall % 3; double[] c1 = type == 0 ? new double[] { 202, 170, 72 } : type == 1 ? new double[] { 78, 128, 58 } : new double[] { 96, 112, 54 };
    for (double dx = 0; dx < b.w; dx += 6) {
      double wx = b.x + dx, gy = isl.height(wx, z), yg = SEA - gy * sc - lift, hsh = Math.abs(Math.sin((b.x + dx) * 12.9898 + b.z * 78.233) * 43758.5453) % 1, x = xa + dx;
      tq(x, yg - 1, x + 7, yg + 9 * sc + 3, "port:S_ground_dirt", 0.5 * sc, haze, STONE); shade(x, yg + 5 * sc, x + 7, yg + 9 * sc + 3, 40 * (1 - haze), false);
      double hh = (type == 0 ? 58 : type == 1 ? 24 : 48) * sc * (0.75 + 0.5 * hsh), t = 0.85 + 0.3 * hsh;
      if (type == 1) polyC(new double[][] { { x + 1, yg }, { x + 3, yg - hh }, { x + 7, yg - hh * 0.9 }, { x + 9, yg } }, c1[0] * t, c1[1] * t, c1[2] * t, haze);
      else { for (int q = 0; q < 3; q++) polyC(new double[][] { { x + q * 2, yg }, { x + q * 2 + 1.5, yg - hh * (0.8 + 0.2 * q / 2.0) }, { x + q * 2 + 3, yg } }, c1[0] * t, c1[1] * t, c1[2] * t, haze); if (type == 2 && dx % 27 < 9) rectC(x + 3, yg - hh - 4 * sc, x + 5, yg, 84, 60, 40, haze); }
    }
    for (int e = 0; e < 2; e++) { double wx = e == 0 ? b.x : b.x + b.w - 3, yg = SEA - isl.height(wx, z) * sc - lift, x = xa + (e == 0 ? 0 : b.w - 3); rectC(x, yg - 36 * sc, x + 3, yg + 2, 92, 66, 44, haze); }
    double gy0 = SEA - isl.height(b.x, z) * sc - lift, gy1 = SEA - isl.height(b.x + b.w, z) * sc - lift; polyC(new double[][] { { xa, gy0 - 28 * sc }, { xa + b.w, gy1 - 28 * sc }, { xa + b.w, gy1 - 25 * sc }, { xa, gy0 - 25 * sc } }, 96, 70, 48, haze);
  }
  /** a run of fence panels standing on the ground from wx0 to wx1 */
  void fence(double wx0, double wx1, double ground, String id) { Art.Tex T = Art.tex("port:" + id); if (T == null) return; double h = id.contains("iron") ? 62 : 48, w = h * T.w / T.h; for (double x = wx0 + w / 2; x - w / 2 < wx1; x += w * 0.96) pic(id, sx(x), sy(ground) + 3, h, false, 1, 255); }
  /** trim from the texture catalog (wood or stone, darkened or lightened by the tint), for the edges, eaves, corners and caps; haze lays the sky colour over it on the far layers */
  void stripQ(double[][] Q, String key, double k, double r, double g, double b, double haze) {
    if (Art.tex("port:" + key) != null) { texp(Q, "port:" + key, r, g, b, 255, new double[] { k, 0, 0, k, Q[0][0], Q[0][1] }); if (haze > 0.01) fill(Q, hzCol[0], hzCol[1], hzCol[2], 255 * haze); }
    else fill(Q, mix(r * 0.4, hzCol[0], haze), mix(g * 0.4, hzCol[1], haze), mix(b * 0.4, hzCol[2], haze), 255);
  }
  static final String WOOD = "N_planks_dark_a", ROCK = "N_ashlar_grey";
  void stripR(double x0, double y0, double x1, double y1, String key, double r, double g, double b, double haze) { stripQ(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, key, 0.5, r, g, b, haze); }
  /** the roof's trim, neat: a board of thickness th lying on each slope (outside the shingles, mitred at the ridge), cut square at the eaves; xl..xr at height yBase, ridge at (cx, yApex) */
  public double snowStart = -1;      // tests: the depth of the snow the port starts with
  // ---- snow lying on roofs, the quay, the pier and the ground (depth: the weather's `snow`)
  double snowD() { return world != null && world.weather != null ? world.weather.snow : 0; }
  static double sn(double x, double s) { return 0.5 + 0.5 * Math.sin(x * 0.083 + s) * Math.sin(x * 0.0317 + s * 2.1); }
  /** the shader's snow: a drift polygon whose mix is 0 at its foot and 1 at its top; false if the shader is not there (the flat colours are then used) */
  boolean snowShade(double[][] P, double[] mix, double haze) {
    if (!Batch2.SNOW_SHADER) return false; int n = P.length; double[][] uv = new double[n][], Q = P; double[] tc = cl(255, 255, 255, haze);
    for (int i = 0; i < n; i++) uv[i] = new double[] { P[i][0] + camX, P[i][1] };
    if (bk) { Q = new double[n][]; for (int i = 0; i < n; i++) Q[i] = sc(P[i][0], P[i][1]); }
    (bk ? bkb() : ui.rects).snow(Q, uv, mix, tc[0], tc[1], tc[2], 255); return true;
  }
  /** a drift lying along the line a -> b (a roof slope), lumpy, thinner at the ends, shaded blue underneath */
  void snowSlope(double xa, double ya, double xb, double yb, double T, double seed, double haze) {
    if (T < 1.2) return; double len = Math.hypot(xb - xa, yb - ya); int n = Math.max(2, (int) (len / 9)); double[][] P = new double[2 * n + 2][], Q = new double[2 * n + 2][];
    for (int k = 0; k <= n; k++) { double u = (double) k / n, x = xa + (xb - xa) * u, y = ya + (yb - ya) * u, th = T * (0.55 + 0.7 * sn(x + camX, seed)) * Math.min(1, 0.3 + 3.2 * Math.min(u, 1 - u)); P[k] = new double[] { x, y - th }; P[2 * n + 1 - k] = new double[] { x, y + 1.5 }; Q[k] = new double[] { x, y - th * 0.45 }; Q[2 * n + 1 - k] = P[2 * n + 1 - k]; }
    { double[] mv = new double[P.length]; for (int k = 0; k <= n; k++) mv[k] = 1; if (snowShade(P, mv, haze)) return; }
    polyC(P, 244, 248, 253, haze); polyC(Q, 196, 212, 232, haze);
  }
  /** snow on level ground (pier deck, quay, street): a lumpy white bank from xa to xb along y, clipped to the screen */
  void snowFlat(double xa, double xb, double y, double T, double seed) {
    xa = Math.max(xa, -20); xb = Math.min(xb, W + 20); if (xb <= xa || T < 1.2) return; int n = Math.max(2, (int) ((xb - xa) / 12)); double[][] P = new double[2 * n + 2][];
    for (int k = 0; k <= n; k++) { double x = xa + (xb - xa) * k / n; P[k] = new double[] { x, y - T * (0.5 + 0.8 * sn(x + camX, seed)) }; P[2 * n + 1 - k] = new double[] { x, y + 2 }; }
    { double[] mv = new double[P.length]; for (int k = 0; k <= n; k++) mv[k] = 1; if (snowShade(P, mv, 0)) return; }
    fill(P, 244, 248, 253, 255); fill(new double[][] { { xa, y - 1 }, { xb, y - 1 }, { xb, y + 2 }, { xa, y + 2 } }, 196, 212, 232, 255);
  }
  void roofTrim(double xl, double xr, double yBase, double cx, double yApex, double th, String key, double r, double g, double b, double haze) {
    double v = th * Math.hypot(cx - xl, yBase - yApex) / Math.max(1e-6, cx - xl);
    stripQ(new double[][] { { xl, yBase }, { cx, yApex }, { cx, yApex - v }, { xl, yBase - v } }, key, 0.5, r, g, b, haze);
    stripQ(new double[][] { { cx, yApex }, { xr, yBase }, { xr, yBase - v }, { cx, yApex - v } }, key, 0.5, r, g, b, haze);
    double sd = snowD(); if (sd > 0.03) { double T = (6 + 24 * sd) * Math.max(0.5, Math.min(1.4, (xr - xl) / 170)); snowSlope(xl - 3, yBase - v, cx, yApex - v, T, xl * 0.01, haze); snowSlope(cx, yApex - v, xr + 3, yBase - v, T, xr * 0.01 + 3, haze); }
  }
  /** a tiled picture over a box, then (for far layers) the sky's colour laid over it: the fade is a colour, never a transparency */
  void tq(double x0, double y0, double x1, double y1, String key, double k, double haze, double[] flat) {
    if (Art.tex(key) != null) { quadTex(key, x0, y0, x1, y1, k, x0, y0, 235, 230, 224, 255); if (haze > 0.01) rect(x0, y0, x1, y1, hzCol[0], hzCol[1], hzCol[2], 255 * haze); }
    else rect(x0, y0, x1, y1, mix(flat[0], hzCol[0], haze), mix(flat[1], hzCol[1], haze), mix(flat[2], hzCol[2], haze), 255);
  }
  void tt(double[][] R, String key, double k, double haze, double[] flat) {
    if (Art.tex(key) != null) { texp(R, key, 235, 228, 222, 255, new double[] { k, 0, 0, k, R[0][0], R[1][1] }); if (haze > 0.01) fill(R, hzCol[0], hzCol[1], hzCol[2], 255 * haze); }
    else fill(R, mix(flat[0], hzCol[0], haze), mix(flat[1], hzCol[1], haze), mix(flat[2], hzCol[2], haze), 255);
  }
  static final double[] STONE = { 168, 160, 150 }, TILE = { 176, 84, 54 };
  /** one building of the city, from the real textures; the farther the layer, the more of the sky's colour lies over it (haze = 0 on the captain's own layer) */
  void bldg(cp.port.Island.B b, int z, double sc, double lift, double haze, double a) {
    double xa = sx(b.x), xb = xa + b.w; if (xb < -40 || xa > vw + 40) return;
    double g0 = isl.height(b.x, z), g1 = isl.height(b.x + b.w, z), gb = b.kind == 3 || b.kind == 4 ? maxGround(b, z) : Math.max(g0, g1) - (sc < 1 ? 5 : 1), yb = SEA - gb * sc - lift, hh = b.h * sc, yt = yb - hh, xm = (xa + xb) / 2, w = b.w;
    String wk = b.kind == 3 ? "port:N_ashlar_grey" : b.kind == 4 ? "port:N_rubble_wall" : b.kind == 2 ? "port:N_stone_rough_grey" : "port:" + WALLK[b.wall % WALLK.length], rk = b.kind >= 3 ? "port:N_slate_panel" : "port:" + ROOFK[b.roof % ROOFK.length];
    double ks = 0.42 * sc, kr = 0.5 * sc; double[] dk = { mix(52, hzCol[0], haze), mix(58, hzCol[1], haze), mix(76, hzCol[2], haze) }, fl = { mix(190, hzCol[0], haze), mix(50, hzCol[1], haze), mix(44, hzCol[2], haze) };
    if (b.kind <= 1) foundation(xa - 2, xb + 2, yb, z, sc, lift, haze);
    switch (b.kind) {
      case 5: field(b, z, sc, lift, haze, xa); break;
      case 0: case 1: {
        tq(xa, yt, xb, yb + 1, wk, ks, haze, STONE); if (b.gray) shade(xa, yt, xb, yb + 1, 100 * (1 - haze), false); tq(xa - 3, yb - 8 * sc, xb + 3, yb + 2, "port:N_ashlar_grey", ks, haze, STONE); tq(xa - 5, yt - 2, xb + 5, yt + 8 * sc + 2, "port:N_ashlar_light", ks, haze, STONE);
        tt(new double[][] { { xa - 10, yt + 6 }, { xm, yt - (w * 0.4 + 10) * sc }, { xb + 10, yt + 6 } }, rk, kr, haze, TILE);
        String rkn = rk.substring(5); roofTrim(xa - 10, xb + 10, yt + 6, xm, yt - (w * 0.4 + 10) * sc, 1.5 * sc + 0.5, rkn, 120, 108, 100, haze); stripR(xa - 10, yt + 6, xb + 10, yt + 6 + 1.5 * sc + 0.5, rkn, 130, 118, 110, haze);
        stripR(xa, yt + 2 * sc + 1, xa + 1.5 * sc + 0.5, yb + 1, "N_ashlar_light", 205, 196, 186, haze); stripR(xb - 1.5 * sc - 0.5, yt + 2 * sc + 1, xb, yb + 1, "N_ashlar_light", 205, 196, 186, haze);
        int rows = b.floors > 0 ? b.floors : Math.max(1, (int) (hh / (80 * sc + 1))), cols = w > 190 ? 3 : 2; for (int r = 0; r < rows; r++) for (int q = 0; q < cols; q++) { double wx = xa + w * (q + 0.5) / cols, wy = yt + (r + 0.5) * hh / rows; if (r == rows - 1 && q == cols / 2) continue;
          Art.Tex WT = Art.tex("port:P_window_shutters"); if (WT != null) { double wh = 64 * sc, ww = wh * WT.w / WT.h; houseWin(wx, wy + wh / 2, wh, sc, haze, b.gray ? -1 : b.wall); if (haze > 0.01) rect(wx - ww / 2, wy - wh / 2, wx + ww / 2, wy + wh / 2, hzCol[0], hzCol[1], hzCol[2], 255 * haze); }
          else { rect(wx - 12 * sc - 3, wy - 18 * sc - 3, wx + 12 * sc + 3, wy + 18 * sc + 3, 96, 84, 74, 255); rect(wx - 12 * sc, wy - 18 * sc, wx + 12 * sc, wy + 18 * sc, dk[0], dk[1], dk[2], 255); } }
        if (b.gray) { double gfh = (b.h - 30) / Math.max(1, b.floors) * sc, gdh = gfh - 14 * sc; roughDoor(xm, yb + 1, b.ind ? Math.min(104 * sc, gdh * 0.85) : gdh * 0.5, gdh, sc, haze, b.ind); break; }
        double ddh = (b.ind ? 130 : 110) * sc; Art.Tex DT = Art.tex(b.ind ? "port:P_door_double" : "port:P_door_arched"); if (DT != null) { double dww = ddh * DT.w / DT.h; pic(b.ind ? "P_door_double" : "P_door_arched", xm, yb + 1, ddh, false, 1, 255); if (haze > 0.01) rect(xm - dww / 2, yb + 1 - ddh, xm + dww / 2, yb + 1, hzCol[0], hzCol[1], hzCol[2], 255 * haze); } break; }
      case 2: {
        tq(xa, yt, xb, yb + 1, wk, ks, haze, STONE); for (int k = 0; k < 4; k++) tq(xa + k * w / 4, yt - 9 * sc - 2, xa + k * w / 4 + w / 8, yt, wk, ks, haze, STONE);
        tt(new double[][] { { xa + 2, yt - 9 * sc - 2 }, { xm, yt - 9 * sc - 2 - w * 1.1 * sc }, { xb - 2, yt - 9 * sc - 2 } }, rk, kr, haze, TILE); rect(xm - 3, yt + hh * 0.3, xm + 3, yt + hh * 0.3 + 20 * sc + 2, dk[0], dk[1], dk[2], 255); break; }
      case 3: castle(xa, yb, w, sc, haze, z, lift); break;
      default: fort(xa, yb, w, sc, haze, z, lift);
    }
  }
  double maxGround(cp.port.Island.B b, int z) { double m = -1e9; for (double x = b.x; x <= b.x + b.w; x += 60) m = Math.max(m, isl.height(x, z)); return m; }
  double[] cl(double r, double g, double b, double haze) { return new double[] { mix(r, hzCol[0], haze), mix(g, hzCol[1], haze), mix(b, hzCol[2], haze) }; }
  void rectC(double x0, double y0, double x1, double y1, double r, double g, double b, double haze) { double[] c = cl(r, g, b, haze); rect(x0, y0, x1, y1, c[0], c[1], c[2], 255); }
  void polyC(double[][] P, double r, double g, double b, double haze) { double[] c = cl(r, g, b, haze); fill(P, c[0], c[1], c[2], 255); }
  /** a rubble foundation from the wall base yb down to the ground, column by column, so a castle on a slope or an islet never floats and never reaches into the water */
  void foundation(double xa, double xb, double yb, int z, double sc, double lift, double haze) {
    for (double x = xa; x < xb; x += 14) { double wx = x - 0 + camX, h = Math.max(0, isl.height(wx, z)), yg = SEA - h * sc - lift; if (yg > yb - 4) tq(x, yb - 6 * sc, x + 15, yg + 2, "port:N_rubble_wall", 0.6 * sc, haze, STONE); else tq(x, yb - 6 * sc, x + 15, yb + 26, "port:N_rubble_wall", 0.6 * sc, haze, STONE); }
  }
  /** the sun's reflection on a pane: it follows the sun, so it slides and leans with its position across the sky, is warm and long when the sun is low, bright in clear sun, faint under cloud and gone at night */
  void glint(double x0, double y0, double x1, double y1, double haze) {
    cp.draw.SkyState k = cp.draw.SkyState.at(hour); if (scene.weather != null) k = k.storm(scene.weather.darkness(), scene.weather.flash);
    double v = k.sunV; if (v < 0.03 || y1 <= y0) return; double e = Math.max(0, Math.min(1, k.sunE / 0.56)), w = x1 - x0, hgt = y1 - y0;
    double lean = (0.5 - k.sunX) * 1.6 * w, pos = 0.5 - (0.5 - k.sunX) * 0.7;                       // sun on the left: the streak sits on the left and leans that way
    double sw = w * (0.16 + 0.12 * (1 - e)), cx = x0 + w * Math.max(0.2, Math.min(0.8, pos)), a = 150 * v * (0.35 + 0.65 * (1 - 0.6 * e)) * (1 - haze);
    double r = 255, g = 255 * (0.82 + 0.18 * e), b = 255 * (0.62 + 0.38 * e); if (a < 6) return;
    double xa = Math.max(x0, cx - sw / 2 - lean / 2), xb = Math.max(x0, cx + sw / 2 - lean / 2), xc = Math.min(x1, cx + sw / 2 + lean / 2), xd = Math.min(x1, cx - sw / 2 + lean / 2);
    fill(new double[][] { { xa, y1 }, { xb, y1 }, { xc, y0 }, { xd, y0 } }, r, g, b, a);
    fill(new double[][] { { xa + sw * 0.9, y1 }, { xb + sw * 1.3, y1 }, { xc + sw * 1.3, y0 }, { xd + sw * 0.9, y0 } }, r, g, b, a * 0.4);
  }
  /** a rough door for the gray village: crooked grey planks under a heavy timber frame and lintel, a Z-brace, rusty strap hinges and a latch bar, one plank split or missing, grime at the foot; dbl = a double door for the forge with an iron band */
  void roughDoor(double cx, double yb, double w, double h, double sc, double haze, boolean dbl) {
    double x0 = cx - w / 2, yt = yb - h; int n = Math.max(4, (int) (w / (11 * sc + 1))); double pw = w / n;
    rectC(x0 - 3 * sc - 1, yt - 4 * sc - 1, x0 + w + 3 * sc + 1, yb + 2, 28, 22, 18, haze);
    tq(x0 - 2.5 * sc - 1, yt - 3.5 * sc - 1, x0 + w + 2.5 * sc + 1, yt - 1, "port:N_planks_dark_a", 0.4 * sc, haze, STONE);
    tq(x0 - 2.5 * sc - 1, yt - 1, x0 - 1, yb + 2, "port:N_planks_dark_a", 0.4 * sc, haze, STONE); tq(x0 + w + 1, yt - 1, x0 + w + 2.5 * sc + 1, yb + 2, "port:N_planks_dark_a", 0.4 * sc, haze, STONE);
    shade(x0 - 2.5 * sc - 1, yt - 3.5 * sc - 1, x0 + w + 2.5 * sc + 1, yb + 2, 105 * (1 - haze), false);                 // the frame takes the same soot as the wall around it
    for (int q = 1; q <= 3; q++) shade(x0 - 2.5 * sc - 1 - q * 2, yt - 3.5 * sc - 1 - q * 2, x0 + w + 2.5 * sc + 1 + q * 2, yb + 2, 26 * (1 - haze), false);   // and a soft shadow blends it into the wall
    rectC(x0, yt, x0 + w, yb, 18, 14, 10, haze);
    for (int k = 0; k < n; k++) {
      double hv = Math.abs(Math.sin((cx + k * 31.7) * 12.9898) * 43758.5453) % 1, px = x0 + k * pw, top = yt + (k % 3 == 1 ? 2 * hv * sc : 0), bot = yb - (hv > 0.8 ? hv * 6 * sc : 0);
      double tn = 0.78 + 0.34 * hv; rectC(px, top, px + pw, bot, 98 * tn, 78 * tn, 56 * tn, haze); for (int q = 1; q < 4; q++) rectC(px + pw * q / 4.0, top, px + pw * q / 4.0 + 0.7, bot, 70 * tn, 54 * tn, 38 * tn, haze); if (hv > 0.5) rectC(px + pw * 0.3, top + (bot - top) * hv * 0.8, px + pw * 0.6, top + (bot - top) * hv * 0.8 + 3 * sc + 1, 52, 38, 26, haze);
      if (hv < 0.35) shade(px, top, px + pw, bot, 45 * (1 - haze), false);
      shade(px, top, px + 1, bot, 80 * (1 - haze), false);
      if (hv > 0.86) { rectC(px + pw * 0.25, yt + h * 0.55, px + pw * 0.75, yt + h * 0.85, 10, 8, 6, haze); }          // a split plank, you can see the dark inside
    }
    shade(x0, yt, x0 + w, yb, 30 * (1 - haze), false); shade(x0, yt, x0 + w, yt + 5 * sc + 2, 60 * (1 - haze), true);
    double bw = 3.5 * sc + 1;                                                                                              // Z-brace
    polyC(new double[][] { { x0 + 2, yt + h * 0.72 }, { x0 + 2 + bw, yt + h * 0.72 + 2 }, { x0 + w - 2, yt + h * 0.2 }, { x0 + w - 2 - bw, yt + h * 0.2 - 2 } }, 70, 58, 46, haze);
    rectC(x0, yt + h * 0.2 - 1.5 * sc, x0 + w, yt + h * 0.2 + 1.5 * sc + 1, 58, 48, 38, haze); rectC(x0, yt + h * 0.72 - 1.5 * sc, x0 + w, yt + h * 0.72 + 1.5 * sc + 1, 58, 48, 38, haze);
    if (dbl) { rectC(cx - 1.5, yt, cx + 1.5, yb, 10, 8, 6, haze); for (int b = 0; b < 2; b++) { double by = yt + h * (0.34 + 0.34 * b); rectC(x0, by, x0 + w, by + 3 * sc + 1, 52, 46, 44, haze); rectC(x0, by, x0 + w, by + 1, 96, 90, 86, haze); } rectC(cx - 8 * sc, yt + h * 0.5, cx - 3 * sc, yt + h * 0.5 + 3, 30, 28, 30, haze); rectC(cx + 3 * sc, yt + h * 0.5, cx + 8 * sc, yt + h * 0.5 + 3, 30, 28, 30, haze); }
    else { rectC(x0 + w - 12 * sc, yt + h * 0.52, x0 + w - 3, yt + h * 0.52 + 3, 30, 28, 30, haze); rectC(x0 + w - 7 * sc, yt + h * 0.52 - 2, x0 + w - 5 * sc, yt + h * 0.52 + 6, 30, 28, 30, haze); }
    for (int k = 0; k < (dbl ? 2 : 1); k++) for (int q = 0; q < 2; q++) { double hx = dbl ? (k == 0 ? x0 : cx + 1.5) : x0, hy = yt + h * (0.18 + 0.6 * q), hl = (dbl ? w / 2 - 2 : w * 0.55); rectC(hx, hy, hx + hl, hy + 2.5 * sc + 1, 86, 56, 38, haze); rectC(hx, hy, hx + hl, hy + 1, 140, 92, 60, haze); }
    shade(x0, yb - 20 * sc, x0 + w, yb, 70 * (1 - haze), true); rectC(x0 - 3 * sc - 1, yb, x0 + w + 3 * sc + 1, yb + 3, 70, 66, 62, haze);
  }
  /** a house window whose look follows the wall: bare stone gets oak frames and brown shutters, plaster gets a whitewashed frame and painted green shutters, brick gets dark wood and rust-red shutters; glass is warm and grey-green, not castle blue */
  void houseWin(double cx, double yb, double h, double sc, double haze, int wall) {
    boolean worn = wall < 0; int cls = worn ? 2 : (wall == 1 || wall == 7) ? 1 : (wall == 2 || wall == 4 || wall == 5 || wall == 6 || wall == 8 || wall == 11) ? 2 : 0;
    // an 1800s sash window: tall and narrow, six panes over six, thin painted frame, stone lintel and sill, slim panelled shutters
    h *= 0.9; double w = h * 0.4, x0 = cx - w / 2, yt = yb - h;
    double[] fr = cls == 1 ? new double[] { 226, 222, 212 } : cls == 2 ? new double[] { 214, 208, 196 } : new double[] { 222, 216, 200 };
    double[] sh = cls == 1 ? new double[] { 64, 92, 76 } : cls == 2 ? new double[] { 54, 70, 60 } : new double[] { 84, 62, 44 };
    double[] gl = cls == 1 ? new double[] { 60, 72, 80 } : cls == 2 ? new double[] { 66, 70, 74 } : new double[] { 58, 72, 86 };
    shade(x0 - 4, yt - 3, x0 + w + 4, yb + 5, 18 * (1 - haze), false);
    rectC(x0 - 2, yt - 2, x0 + w + 2, yb + 2, fr[0] * 0.5, fr[1] * 0.5, fr[2] * 0.5, haze); rectC(x0 - 1.5, yt - 1.5, x0 + w + 1.5, yb + 1.5, fr[0], fr[1], fr[2], haze);
    int n = 6; for (int k = 0; k < n; k++) { double f = k / (double) (n - 1); rectC(x0 + 1.2, yt + 1.2 + (h - 2.4) * k / n, x0 + w - 1.2, yt + 1.2 + (h - 2.4) * (k + 1) / n, gl[0] + 55 * (1 - f), gl[1] + 60 * (1 - f), gl[2] + 62 * (1 - f), haze); }
    glint(x0 + 1.2, yt + 1.2, x0 + w - 1.2, yb - 1.2, haze);
    for (int k = 1; k < 3; k++) rectC(x0 + w * k / 3.0 - 0.5, yt + 1, x0 + w * k / 3.0 + 0.5, yb - 1, fr[0], fr[1], fr[2], haze);
    for (int k = 1; k < 6; k++) { double yy = yt + h * k / 6.0; rectC(x0 + 1, yy - (k == 3 ? 1.1 : 0.5), x0 + w - 1, yy + (k == 3 ? 1.1 : 0.5), fr[0], fr[1], fr[2], haze); }
    shade(x0 + 1.2, yt + 1.2, x0 + w - 1.2, yt + 5 * sc + 1.5, 40 * (1 - haze), false);
    tq(x0 - 4, yt - 5 * sc - 2, x0 + w + 4, yt - 2, "port:N_ashlar_light", 0.4 * sc, haze, STONE); shade(x0 - 4, yt - 2, x0 + w + 4, yt + 1, 40 * (1 - haze), false);
    tq(x0 - 5, yb + 1.5, x0 + w + 5, yb + 4 * sc + 3, "port:N_ashlar_light", 0.4 * sc, haze, STONE); shade(x0 - 5, yb + 4 * sc + 3, x0 + w + 5, yb + 8 * sc + 3, 42 * (1 - haze), true);
    if (worn) { shade(x0 - 3, yt - 3, x0 + w + 3, yb + 3, 70, false); double[] bl = { 74, 58, 44 }; for (int q = 0; q < 2; q++) { double by = yt + h * (0.22 + 0.4 * q) + (q == 0 ? 0 : 4); tq(x0 - 5, by, x0 + w + 5, by + 8 * sc + 2, "port:N_planks_dark_a", 0.34 * sc, haze, STONE); shade(x0 - 5, by + 8 * sc + 2, x0 + w + 5, by + 10 * sc + 4, 50, false); rectC(x0 - 5, by, x0 + w + 5, by + 1, 20, 14, 10, haze); } if (((int) (cx * 7) & 3) == 0) shade(x0, yt, x0 + w, yb, 55, false); return; }
    for (int k = 0; k < 2; k++) { double sw = w * 0.34, sx0 = k == 0 ? x0 - 2.5 - sw : x0 + w + 2.5, sx1 = sx0 + sw;
      rectC(sx0, yt - 1, sx1, yb + 1, sh[0] * 0.5, sh[1] * 0.5, sh[2] * 0.5, haze); rectC(sx0 + 0.8, yt - 0.2, sx1 - 0.8, yb + 0.2, sh[0], sh[1], sh[2], haze);
      rectC(sx0 + 2, yt + 2, sx1 - 2, yt + h * 0.45, sh[0] * 0.78, sh[1] * 0.78, sh[2] * 0.78, haze); rectC(sx0 + 2, yt + h * 0.52, sx1 - 2, yb - 2, sh[0] * 0.78, sh[1] * 0.78, sh[2] * 0.78, haze);
      shade(k == 0 ? sx1 - 2 : sx0, yt - 1, k == 0 ? sx1 : sx0 + 2, yb + 1, 50 * (1 - haze), false); }
  }
  /** an arched window: stone frame with a keystone and a sill, dark glass with a sky glint, a cross of mullions and open wooden shutters either side (cx centre, yb bottom, h tall) */
  void win(double cx, double yb, double h, double sc, double haze) {
    double w = h * 0.5, x0 = cx - w / 2, yt = yb - h, r = w / 2, ys = yt + r;
    // soft contact shadow the frame throws on the wall, then the stone frame (textured, with a darker outer joint)
    shade(x0 - 7, yt - 5, x0 + w + 9, yb + 8, 22 * (1 - haze), false);
    polyC(arch(cx, ys, r + 8, yb + 1, 12), 52, 48, 44, haze); tt(arch(cx, ys, r + 7, yb + 5, 12), "port:N_ashlar_light", 0.5 * sc, haze, STONE);
    // glass: a sky reflection fading from pale at the top to deep blue at the sill, lead-came diamonds over it
    double[][] in = arch(cx, ys, r, yb, 12); polyC(in, 18, 26, 40, haze);
    int bands = 7; for (int k = 0; k < bands; k++) { double ya = yt + h * k / bands, yz = yt + h * (k + 1) / bands, f = 1 - k / (double) bands; rectCClip(x0 + 1.5, ya, x0 + w - 1.5, Math.min(yz, yb - 1), cx, ys, r - 1.5, 58 + 95 * f * f, 84 + 95 * f * f, 116 + 80 * f * f, haze); }
    glint(x0 + 1.5, ys, x0 + w - 1.5, yb - 1.5, haze);
    for (int k = -1; k <= 1; k += 2) rectC(cx + k * w * 0.25 - 0.5, ys + 2, cx + k * w * 0.25 + 0.5, yb - 2, 40, 36, 32, haze); for (int k = 1; k <= 2; k++) rectC(x0 + 1.5, yt + h * k / 3.0 - 0.7, x0 + w - 1.5, yt + h * k / 3.0 + 0.7, 40, 36, 32, haze);
    rectC(cx - 1.4, yt + 2, cx + 1.4, yb - 2, 44, 40, 36, haze); rectC(x0 + 1.5, ys + r * 0.5 - 1.4, x0 + w - 1.5, ys + r * 0.5 + 1.4, 44, 40, 36, haze);
    // the reveal: the wall's thickness shades the left and the top of the opening
    shade(x0 + 1.5, ys, x0 + 5, yb - 1, 70 * (1 - haze), false); shade(x0 + 1.5, ys - 2, x0 + w - 1.5, ys + 4, 55 * (1 - haze), false);
    // projecting sill with its shadow, and a keystone
    tq(x0 - 6, yb, x0 + w + 6, yb + 5 * sc + 2, "port:N_ashlar_light", 0.5 * sc, haze, STONE); shade(x0 - 6, yb + 5 * sc + 2, x0 + w + 6, yb + 10 * sc + 4, 50 * (1 - haze), true); rectC(x0 - 6, yb, x0 + w + 6, yb + 1.2, 235, 230, 220, haze);
    tt(new double[][] { { cx - 5, yt - 11 }, { cx + 5, yt - 11 }, { cx + 6, yt + 1 }, { cx - 6, yt + 1 } }, "port:N_ashlar_grey", 0.5 * sc, haze, STONE); rectC(cx - 5, yt - 11, cx + 5, yt - 10, 220, 215, 205, haze);
    // open shutters: planks with a cross-brace, hinges and a lit edge
    for (int k = 0; k < 2; k++) { double sw = w * 0.42, sx0 = k == 0 ? x0 - 7 - sw : x0 + w + 7, sx1 = sx0 + sw; tq(sx0, ys, sx1, yb, "port:N_planks_vertical", 0.34 * sc, haze, STONE); shade(k == 0 ? sx0 : sx0, ys, k == 0 ? sx0 + 3 : sx1, yb, 30 * (1 - haze), false);
      for (double y = ys + 8; y < yb; y += (yb - ys) / 3) rectC(sx0, y, sx1, y + 3 * sc + 1, 52, 36, 24, haze); polyC(new double[][] { { sx0, ys + 8 }, { sx1, yb - (yb - ys) / 3 }, { sx1, yb - (yb - ys) / 3 + 3 }, { sx0, ys + 11 } }, 52, 36, 24, haze);
      rectC(sx0, ys, sx1, ys + 1.2, 200, 170, 130, haze); rectC(k == 0 ? sx1 - 2 : sx0, ys, k == 0 ? sx1 : sx0 + 2, yb, 22, 16, 12, haze); for (int q = 0; q < 2; q++) { double hy = ys + 12 + q * (yb - ys - 28); rectC(k == 0 ? sx1 - 9 : sx0, hy, k == 0 ? sx1 : sx0 + 9, hy + 3, 30, 30, 34, haze); } }
  }
  /** a flat colour bar clipped to the round-topped window opening: only the part inside the arch's curve is drawn */
  void rectCClip(double xa, double ya, double xb, double yb, double cx, double ys, double r, double cr, double cg, double cb, double haze) {
    if (yb <= ya) return; double y0 = ya, y1 = yb; if (y0 < ys) { double dy = ys - y0; if (dy >= r) return; double hw = Math.sqrt(r * r - dy * dy); xa = Math.max(xa, cx - hw); xb = Math.min(xb, cx + hw); }
    if (xb > xa) rectC(xa, y0, xb, y1, cr, cg, cb, haze);
  }
  /** a round-headed arch polygon: centre cx, the curve's centre height ys, radius r, down to ybot */
  double[][] arch(double cx, double ys, double r, double ybot, int n) {
    double[][] P = new double[n + 3][]; P[0] = new double[] { cx - r, ybot }; for (int k = 0; k <= n; k++) { double a = Math.PI + Math.PI * k / n; P[k + 1] = new double[] { cx + Math.cos(a) * r, ys + Math.sin(a) * r }; } P[n + 2] = new double[] { cx + r, ybot }; return P;
  }
  /** a great double door: pointed-round stone surround, vertical planks split down the middle, three iron bands with studs, ring handles, a dark inner shadow under the arch (centre cx, bottom yb) */
  void gate(double cx, double yb, double w, double h, double sc, double haze) {
    double x0 = cx - w / 2, r = w / 2, ys = yb - h + r, st = 12 * sc + 4;
    polyC(arch(cx, ys, r + st + 3, yb + 2, 14), 36, 32, 30, haze); tt(arch(cx, ys, r + st, yb + 2, 14), "port:N_ashlar_light", 0.5 * sc, haze, STONE);
    for (int k = 0; k < 9; k++) { double a = Math.PI + Math.PI * (k + 0.5) / 9; double ox = Math.cos(a), oy = Math.sin(a); polyC(new double[][] { { cx + ox * (r + 1), ys + oy * (r + 1) }, { cx + ox * (r + st), ys + oy * (r + st) } , { cx + Math.cos(a + 0.02) * (r + st), ys + Math.sin(a + 0.02) * (r + st) }, { cx + Math.cos(a + 0.02) * (r + 1), ys + Math.sin(a + 0.02) * (r + 1) } }, 70, 64, 58, haze); }
    double[][] D = arch(cx, ys, r, yb + 2, 14); polyC(D, 70, 48, 30, haze); tt(D, "port:N_planks_vertical", 0.5 * sc, haze, STONE); shade(x0, yb - 26 * sc, x0 + w, yb + 2, 40 * (1 - haze), true);
    for (double x = x0 + 9 * sc; x < x0 + w - 4; x += 11 * sc) rectC(x, ys, x + 1, yb, 20, 14, 10, haze);
    rectC(cx - 2, ys - r + 2, cx + 2, yb + 2, 14, 10, 8, haze);
    for (int b = 0; b < 3; b++) { double by = yb - h * (0.18 + 0.27 * b); if (by < ys + 4) by = ys + 6; rectC(x0, by, x0 + w, by + 7 * sc + 1, 40, 40, 46, haze); rectC(x0, by, x0 + w, by + 1.5, 90, 90, 98, haze); for (double x = x0 + 6 * sc; x < x0 + w - 2; x += 14 * sc) rectC(x, by + 2.5 * sc, x + 3, by + 5.5 * sc, 120, 120, 128, haze); }
    for (int k = 0; k < 2; k++) { double hx = cx + (k == 0 ? -9 : 9) * sc; rectC(hx - 3, yb - h * 0.42, hx + 3, yb - h * 0.42 + 6, 30, 30, 34, haze); rectC(hx - 1.5, yb - h * 0.42 + 6, hx + 1.5, yb - h * 0.42 + 12 * sc + 6, 120, 120, 128, haze); }
    shade(x0, ys - r, x0 + w, ys + 14 * sc, 45 * (1 - haze), false);
    rectC(x0 - st, yb + 1, x0 + w + st, yb + 5, 120, 116, 108, haze);
  }
  /** shadow laid over stone only (never the sky): a flat dark rect, or a vertical gradient when grad is set */
  void shade(double x0, double y0, double x1, double y1, double a, boolean grad) {
    if (a < 1) return; if (!grad) { rect(x0, y0, x1, y1, 8, 10, 24, a); return; }
    int n = 6; for (int k = 0; k < n; k++) rect(x0, y0 + (y1 - y0) * k / n, x1, y0 + (y1 - y0) * (k + 1) / n, 8, 10, 24, a * (0.55 + 0.45 * k / (n - 1)) );
  }
  /** merlons along a wall top (y) from xa to xb */
  void crenels(double xa, double xb, double y, String key, double sc, double haze) { double mw = 26, gap = 17, mh = 22 * sc + 2; for (double x = xa; x + mw <= xb + 0.1; x += mw + gap) tq(x, y - mh, x + mw, y + 1, key, 0.55 * sc, haze, STONE); }
  /** a round-looking tower: body, a projecting band with crenels or a cone roof, arrow slits; cx centre, w wide, h tall above the ground yb */
  void tower(double cx, double w, double yb, double h, double sc, double haze, String roof, boolean cone, double depth) {
    double xl = cx - w / 2, yt = yb - h * sc, ks = 0.42 * sc;
    tq(xl, yt, xl + w, yb + depth, "port:N_ashlar_light", ks, haze, STONE); shade(xl + w * 0.62, yt, xl + w, yb + depth, 38 * (1 - haze), false); stripR(xl, yt, xl + 2, yb + depth, "N_ashlar_grey", 120, 115, 110, haze); stripR(xl + w - 2, yt, xl + w, yb + depth, "N_ashlar_grey", 120, 115, 110, haze);
    tq(xl - 9, yt - 2, xl + w + 9, yt + 24 * sc + 2, "port:N_ashlar_grey", ks, haze, STONE);
    for (double x = xl - 6; x < xl + w + 6; x += 16) rectC(x, yt + 24 * sc + 2, x + 8, yt + 36 * sc + 2, 90, 86, 80, haze);                     // the corbels under the band
    if (cone) { double ay = yt - 2 - w * 1.35 * sc - 20; tt(new double[][] { { xl - 12, yt - 2 }, { cx, ay }, { xl + w + 12, yt - 2 } }, "port:" + roof, (roof.contains("terracotta") ? 0.26 : 0.2) * sc, haze, TILE); double sd = snowD(); if (sd > 0.03) { double T = (5 + 16 * sd) * Math.max(0.5, sc); snowSlope(xl - 12, yt - 2, cx, ay, T, cx * 0.01, haze); snowSlope(cx, ay, xl + w + 12, yt - 2, T, cx * 0.01 + 3, haze); } } else crenels(xl - 9, xl + w + 9, yt - 2, "port:N_ashlar_grey", sc, haze);
  }
  void banner(double x, double y, double h, double r, double g, double b, double sc, double haze) {
    polyC(new double[][] { { x, y }, { x + 34 * sc + 4, y }, { x + 34 * sc + 4, y + h * sc }, { x + 17 * sc + 2, y + (h - 16) * sc }, { x, y + h * sc } }, r, g, b, haze); rectC(x - 3, y - 3, x + 34 * sc + 7, y + 2, 70, 56, 40, haze);
  }
  void flag(double x, double yTop, double sc, double haze) { rectC(x - 1.5, yTop, x + 1.5, yTop + 70 * sc, 50, 44, 38, haze); polyC(new double[][] { { x + 1.5, yTop }, { x + 52 * sc + 6, yTop + 11 * sc }, { x + 1.5, yTop + 24 * sc } }, 190, 50, 44, haze); }
  /** the king's castle: rock plinth, curtain wall with buttresses, four towers, a great keep with a spire, a gatehouse with its arch, portcullis and banners (w px wide, standing on yb) */
  void castle(double xa, double yb, double w, double sc, double haze, int z, double lift) {
    double xb = xa + w, ks = 0.42 * sc, wallH = 210 * sc, wt = yb - wallH;
    foundation(xa + w * 0.02, xb - w * 0.02, yb, z, sc, lift, haze);
    // the keep behind everything: tall, crenelled, windows in rows, a spire
    double kx = xa + w * 0.5, kw = 430, kh = 640 * sc, kt = yb - kh;
    tq(kx - kw / 2, kt, kx + kw / 2, yb, "port:N_ashlar_grey", ks, haze, STONE); tq(kx - kw / 2 - 10, kt - 2, kx + kw / 2 + 10, kt + 22 * sc + 2, "port:N_ashlar_light", ks, haze, STONE); crenels(kx - kw / 2 - 10, kx + kw / 2 + 10, kt - 2, "port:N_ashlar_light", sc, haze);
    for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) { double wx = kx - kw / 2 + kw * (c + 0.5) / 4, wy = kt + 70 * sc + r * 120 * sc; Art.Tex T = Art.tex("port:P_window_shutters"); if (T == null) { rectC(wx - 9, wy, wx + 9, wy + 46 * sc, 40, 44, 60, haze); continue; } double wh = 78 * sc, ww = wh * T.w / T.h; win(wx, wy + wh, wh, sc, haze); if (haze > 0.01) rect(wx - ww / 2, wy, wx + ww / 2, wy + wh, hzCol[0], hzCol[1], hzCol[2], 255 * haze); }
    shade(kx - kw / 2, kt, kx + kw / 2, yb, 70 * (1 - haze), true);                                          // the keep is the farthest: darkest
    for (int k = 0; k < 5; k++) { double px = kx - kw / 2 + kw * k / 4.0 - 11; tq(px, kt + 24 * sc, px + 22, yb, "port:N_ashlar_light", ks, haze, STONE); shade(px + 16, kt + 24 * sc, Math.min(px + 28, kx + kw / 2), yb, 60 * (1 - haze), false); }
    tower(kx, 120, kt - 4, 250, sc, haze, "N_slate_panel", true, 6); flag(kx, kt - (4 + 250) * sc - 120 * 1.35 * sc - 22, sc, haze);
    tower(kx - kw / 2 + 28, 70, kt - 4, 90, sc, haze, "N_slate_panel", true, 6); tower(kx + kw / 2 - 28, 70, kt - 4, 90, sc, haze, "N_slate_panel", true, 6);
    // curtain wall with buttresses and crenels
    tq(xa + w * 0.07, wt, xb - w * 0.07, yb + 26, "port:N_ashlar_grey", ks, haze, STONE); crenels(xa + w * 0.07, xb - w * 0.07, wt, "port:N_ashlar_light", sc, haze); stripR(xa + w * 0.07, wt + 28 * sc, xb - w * 0.07, wt + 32 * sc, "N_ashlar_light", 160, 152, 142, haze);
    for (double x = xa + w * 0.07 + 70; x < xb - w * 0.07 - 40; x += 150) { if (Math.abs(x - (xa + w * 0.5)) < 220) continue; tq(x, wt + 4 * sc, x + 18, yb + 26, "port:N_ashlar_light", ks, haze, STONE); }
    shade(xa + w * 0.07, wt, xb - w * 0.07, yb, 34 * (1 - haze), true); shade(xa + w * 0.07, yb - 34 * sc, xb - w * 0.07, yb + 4, 46 * (1 - haze), true);                                       // the wall is in the middle
    for (double x = xa + w * 0.07 + 10; x < xb - w * 0.07 - 60; x += 150) { double wy = wt + 62 * sc; Art.Tex WT = Art.tex("port:P_window_shutters"); if (WT != null && Math.abs(x + 30 - (xa + w * 0.5)) > 260) { win(x + 30, wy + 62 * sc, 62 * sc, sc, haze); if (haze > 0.01) rect(x + 30 - 30 * sc, wy, x + 30 + 30 * sc, wy + 62 * sc, hzCol[0], hzCol[1], hzCol[2], 255 * haze); } }
    // four towers
    double[] tc = { 0.07, 0.29, 0.71, 0.93 }, th = { 380, 470, 470, 380 }, tw = { 150, 160, 160, 150 }; for (int k = 0; k < 4; k++) tower(xa + w * tc[k], tw[k], yb, th[k], sc, haze, k % 2 == 0 ? "N_roof_terracotta_worn" : "N_slate_panel", true, 26);
    flag(xa + w * 0.29, yb - 470 * sc - 160 * 1.35 * sc - 22, sc, haze); flag(xa + w * 0.71, yb - 470 * sc - 160 * 1.35 * sc - 22, sc, haze);
    // the gatehouse in front
    double gx = xa + w * 0.5, gw = 300, gh = 330 * sc, gt = yb - gh;
    tq(gx - gw / 2, gt, gx + gw / 2, yb + 26, "port:N_ashlar_light", ks, haze, STONE); tq(gx - gw / 2 - 10, gt - 2, gx + gw / 2 + 10, gt + 24 * sc + 2, "port:N_ashlar_grey", ks, haze, STONE); crenels(gx - gw / 2 - 10, gx + gw / 2 + 10, gt - 2, "port:N_ashlar_grey", sc, haze);
    for (int k = 0; k < 2; k++) tower(gx + (k == 0 ? -gw / 2 - 10 : gw / 2 + 10), 70, yb, 410, sc, haze, "N_slate_panel", true, 26);
    double ah = 262 * sc;
    double dh = 175 * sc; gate(gx, yb + 3, 116 * sc, 215 * sc, sc, haze);
    for (int k = 0; k < 2; k++) { double px = gx + (k == 0 ? -96 : 74); tq(px, gt + 30 * sc, px + 22, yb + 26, "port:N_ashlar_light", ks, haze, STONE); tq(px - 5, gt + 30 * sc, px + 27, gt + 40 * sc, "port:N_ashlar_grey", ks, haze, STONE); tq(px - 5, yb - 8 * sc, px + 27, yb + 26, "port:N_ashlar_grey", ks, haze, STONE); shade(px + 18, gt + 40 * sc, px + 30, yb, 55 * (1 - haze), false); }
    shade(gx + gw / 2 + 10, wt, gx + gw / 2 + 60, yb, 55 * (1 - haze), false);                                  // the gatehouse throws its shadow on the wall behind
    shade(gx - gw / 2, gt + 24 * sc, gx + gw / 2, gt + 44 * sc, 70 * (1 - haze), false);                       // and the overhang on its own face
    banner(gx - gw / 2 + 18, gt + 40 * sc, 150, 150, 30, 30, sc, haze); banner(gx + gw / 2 - 52, gt + 40 * sc, 150, 40, 60, 130, sc, haze);
  }
  /** the fort on its islet: rock base, a thick low wall with crenels and gun ports, two bastions, a central tower with a cone roof and a flag, a gate */
  void fort(double xa, double yb, double w, double sc, double haze, int z, double lift) {
    double xb = xa + w, ks = 0.42 * sc, wallH = 110 * sc, wt = yb - wallH;
    foundation(xa + w * 0.02, xb - w * 0.02, yb, z, sc, lift, haze);
    tq(xa + w * 0.08, wt, xb - w * 0.08, yb + 26, "port:N_ashlar_grey", ks, haze, STONE); crenels(xa + w * 0.08, xb - w * 0.08, wt, "port:N_ashlar_light", sc, haze); stripR(xa + w * 0.08, wt + 24 * sc, xb - w * 0.08, wt + 27 * sc, "N_ashlar_light", 160, 152, 142, haze);
    for (int k = 0; k < 5; k++) { double gx = xa + w * (0.2 + 0.15 * k); if (Math.abs(gx - (xa + w * 0.5)) < 110) continue; rectC(gx - 14, wt + 44 * sc, gx + 14, wt + 66 * sc + 2, 22, 22, 26, haze); rectC(gx + 14, wt + 50 * sc, gx + 44, wt + 60 * sc + 2, 54, 54, 60, haze); }   // gun ports with a barrel poking out
    shade(xa + w * 0.08, wt, xb - w * 0.08, yb, 26 * (1 - haze), true);
    for (int k = 0; k < 2; k++) { double px = xa + w * (k == 0 ? 0.5 - 0.1 : 0.5 + 0.07); tq(px, wt + 8 * sc, px + 14, yb + 26, "port:N_ashlar_light", ks, haze, STONE); shade(px + 10, wt + 8 * sc, px + 18, yb, 50 * (1 - haze), false); }
    { Art.Tex WT = Art.tex("port:P_window_shutters"); if (WT != null) { double wy = yb - 48 * sc; win(xa + w * 0.5 - 70, wy, 46 * sc, sc, haze); win(xa + w * 0.5 + 70, wy, 46 * sc, sc, haze); } }
    tower(xa + w * 0.5, 190, yb, 340, sc, haze, "N_slate_panel", true, 26); flag(xa + w * 0.5, yb - 340 * sc - 190 * 1.35 * sc - 22, sc, haze);
    tower(xa + w * 0.09, 150, yb, 190, sc, haze, "N_roof_terracotta_worn", false, 26); tower(xa + w * 0.91, 150, yb, 190, sc, haze, "N_roof_terracotta_worn", false, 26);
    gate(xa + w * 0.34, yb + 3, 74 * sc, 108 * sc, sc, haze);
  }
  /** at night the harbour darkens and the windows light up: a tint over everything, then a warm glow and a lit pane per window (the lamps found while the houses were drawn) */
  void night() {
    double d = dark(); if (d > 0.15) {
      rect(0, 0, W, 720, 6, 10, 34, 140 * d);
      for (double[] l : lamps) { cp.draw.Lights.glow(ui.rects, l[0], l[1], 95, 255, 190, 100, 0.85 * d); rect(l[0] - 12, l[1] - 17, l[0] + 12, l[1] + 17, 255, 214, 130, 235 * d); rect(l[0] - 1, l[1] - 17, l[0] + 1, l[1] + 17, 90, 60, 30, 200 * d); rect(l[0] - 12, l[1] - 1, l[0] + 12, l[1] + 1, 90, 60, 30, 200 * d); }
    }
    lamps.clear();
  }
  /** a town climbing the hills behind the main street: houses, roofs, towers, hazier the farther they are (par = how fast the layer scrolls; lift = how high its feet are above the sea) */
  static final String[] WALLK = { "S_stone_wall_beige", "S_plaster_cracked", "S_brick_red", "S_stone_blocks_grey", "S_brick_herringbone", "N_brick_red_old", "N_brick_soot", "N_plaster_peeled", "N_brick_red_big", "N_rubble_wall", "N_ashlar_light", "N_brick_c" }, ROOFK = { "S_roof_tiles_terracotta", "S_slate_shingles", "S_thatch", "S_roof_tiles_terracotta", "N_roof_terracotta_worn", "N_slate_panel" };
  static final double[][] WALLS = { { 232, 214, 184 }, { 205, 176, 142 }, { 222, 200, 168 }, { 190, 170, 150 }, { 236, 226, 205 } }, ROOFS = { { 176, 84, 54 }, { 150, 70, 48 }, { 112, 100, 94 }, { 190, 110, 70 } };
  void distantTown(double par, double lift, double sc, double haze, int sd) {
    double uh = (gen.leftShore + 160) * par, u0 = (def.seaRight ? def.townL - 250 : gen.leftShore + 160) * par, u1 = (gen.rightShore - 100) * par; double[] hz = { 150, 176, 206 }; double d = dark();
    /* the samples sit on a grid fixed to the WORLD (not the screen), so hills and houses move rigidly with the layer when the camera moves (a screen-fixed grid made them shimmer like an earthquake) */
    final double cpar = camX * par, uh2 = uh, uu1 = u1, lift2 = lift; final int sd2 = sd;
    java.util.function.DoubleUnaryOperator ht = uw -> { double cu = Math.max(0, Math.min(1, (uw - uh2) / 500)) * Math.max(0, Math.min(1, (uu1 - uw) / 500)); return (lift2 + 30 * PortGen.fbm(def.seed + sd2, uw * 0.004) + 16 * PortGen.fbm(def.seed + sd2 + 3, uw * 0.013)) * cu + (1 - cu) * -400; };
    int k0 = (int) Math.floor((cpar - 40) / 20), G = (int) (W / 20) + 6; double[] ground = new double[G];
    for (int i = 0; i < G; i++) ground[i] = ht.applyAsDouble((k0 + i) * 20.0);
    double[][] H = new double[G + 2][]; for (int i = 0; i < G; i++) H[i] = new double[] { (k0 + i) * 20.0 - cpar, ground[i] < 12 ? 722 : sy(ground[i]) };
    H[G] = new double[] { H[G - 1][0], 722 }; H[G + 1] = new double[] { H[0][0], 722 }; double[] hc = mix(new double[] { 104, 128, 92 }, hz, haze); if (Art.tex("port:S_grass_a") != null) { ui.rects.tex(H, "port:S_grass_a", 235, 235, 235, 255, new double[] { 0.5 * sc, 0, 0, 0.5 * sc, -camX * par, 0 }); fill(H, hz[0], hz[1], hz[2], 255 * Math.min(0.85, haze * 1.4)); } else fill(H, hc[0], hc[1], hc[2], 255);
    long q = def.seed * 977 + sd; double u = Math.floor(u0 / 90) * 90;
    for (int k = 0; u < u1 + 400 && k < 600; k++) {
      double r1 = PortGen.fbm(q + 5, k * 3.17) * 0.5 + 0.5, r2 = PortGen.fbm(q + 9, k * 5.31) * 0.5 + 0.5, r3 = PortGen.fbm(q + 13, k * 1.77) * 0.5 + 0.5;
      double w = (70 + 70 * r1) * sc, floorsD = 1 + Math.floor(r2 * 2.99), hh = (46 + 6 * r3) * sc * floorsD; u += w * 0.5 + 4 + 26 * r3; double cx = u - camX * par; u += w * 0.5;
      if (u < u0 || u > u1 || cx < -140 || cx > W + 140) continue;
      double gy = sy(ht.applyAsDouble(cx + cpar)); double[] wl = WALLS[(int) (r1 * 4.99) % WALLS.length], rf = ROOFS[(int) (r2 * 3.99) % ROOFS.length];
      double[] wc = mix(wl, hz, haze), rc = mix(rf, hz, haze), dk = mix(new double[] { 70, 58, 50 }, hz, haze);
      if (k % 13 == 6) { double tw = 38 * sc, th = 150 * sc; quadTex("port:S_stone_wall_beige", cx - tw / 2, gy - th, cx + tw / 2, gy + 8, 0.34 * sc, cx - tw / 2, gy - th, 240, 236, 230, 255); rect(cx + tw * 0.15, gy - th, cx + tw / 2, gy + 8, 0, 0, 0, 38); rect(cx - tw / 2, gy - th, cx + tw / 2, gy + 8, hz[0], hz[1], hz[2], 255 * Math.min(0.85, haze * 1.5)); rect(cx - tw * 0.2, gy - th * 0.8, cx + tw * 0.2, gy - th * 0.66, dk[0], dk[1], dk[2], 255);
        double[][] SP = { { cx - tw / 2 - 3, gy - th }, { cx, gy - th - 44 * sc }, { cx + tw / 2 + 3, gy - th } }; String rk = ROOFK[(int) (r2 * 3.99) % ROOFK.length]; if (Art.tex("port:" + rk) != null) ui.rects.tex(SP, "port:" + rk, 236, 228, 222, 255, new double[] { 0.4 * sc, 0, 0, 0.4 * sc, cx, gy - th - 44 * sc }); else fill(SP, rc[0], rc[1], rc[2], 255); fill(SP, hz[0], hz[1], hz[2], 255 * Math.min(0.85, haze * 1.5)); continue; }
      if (k % 5 == 2) { String[] tk = def.trees.length > 0 ? def.trees : new String[] { "P_tree_cypress" }; for (int j = 0; j < 3; j++) { String key = tk[(int) (((r1 + j * 0.37 + k * 0.11) % 1) * tk.length)]; Art.Tex T = Art.tex("port:" + key); if (T == null) continue; double th = T.h * 0.62 * sc * 0.55 * (0.85 + 0.3 * ((j * 31 + k) % 5) / 4.0), tx = cx - 34 * sc + j * 34 * sc;
          pic(key, tx, gy + 8, th, (j + k) % 2 == 0, 1, 255); double w2 = th * T.w / T.h; double[][] Q = { { tx - w2 / 2, gy + 8 - th }, { tx + w2 / 2, gy + 8 - th }, { tx + w2 / 2, gy + 8 }, { tx - w2 / 2, gy + 8 } }; ui.rects.texMask(Q, "port:" + key, hz[0], hz[1], hz[2], 255 * Math.min(0.85, haze * 1.5), new double[] { w2 / T.w * ((j + k) % 2 == 0 ? -1 : 1), 0, 0, th / T.h, (j + k) % 2 == 0 ? tx + w2 / 2 : tx - w2 / 2, gy + 8 - th }); } continue; }
      int wi = (int) (r1 * 4.99) % WALLK.length, ri = (int) (r2 * 3.99) % ROOFK.length; double tk = 0.34 * sc, ha = 255 * Math.min(0.85, haze * 1.5);
      quadTex("port:" + WALLK[wi], cx - w / 2, gy - hh, cx + w / 2, gy + 6, tk, cx - w / 2, gy - hh, 240, 236, 230, 255); rect(cx + w * 0.3, gy - hh, cx + w / 2, gy + 6, 0, 0, 0, 38); rect(cx - w / 2, gy - hh, cx + w / 2, gy + 6, hz[0], hz[1], hz[2], ha);
      double[][] RF = { { cx - w / 2 - 6 * sc, gy - hh }, { cx - w * 0.28, gy - hh - w * 0.3 }, { cx + w * 0.28, gy - hh - w * 0.3 }, { cx + w / 2 + 6 * sc, gy - hh } };
      if (Art.tex("port:" + ROOFK[ri]) != null) ui.rects.tex(RF, "port:" + ROOFK[ri], 236, 228, 222, 255, new double[] { tk * 1.1, 0, 0, tk * 1.1, cx - w / 2, gy - hh - w * 0.3 }); else fill(RF, rc[0], rc[1], rc[2], 255); fill(RF, hz[0], hz[1], hz[2], ha);
      rect(cx - w / 2 - 6 * sc, gy - hh - 2, cx + w / 2 + 6 * sc, gy - hh + 3, dk[0], dk[1], dk[2], 255);
      int cols = Math.max(2, (int) (w / (26 * sc))); double fh = hh / floorsD;
      for (int f = 0; f < (int) floorsD; f++) for (int c = 0; c < cols; c++) { double wx = cx - w / 2 + (c + 0.5) * w / cols * 0.96 + w * 0.02, wy = gy - f * fh - fh * 0.5; if (f == 0 && c == cols / 2) { rect(wx - 5 * sc, wy - fh * 0.2, wx + 5 * sc, gy + 6, dk[0], dk[1], dk[2], 255); continue; }
        rect(wx - 3.5 * sc, wy - 8 * sc, wx + 3.5 * sc, wy + 8 * sc, dk[0] * 0.8 + 30, dk[1] * 0.8 + 34, dk[2] * 0.8 + 40, 235); if (d > 0.3) rect(wx - 3.5 * sc, wy - 8 * sc, wx + 3.5 * sc, wy + 8 * sc, 255, 205, 120, 235 * d); }
    }
  }
  static double[] mix(double[] a, double[] b, double t) { return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t }; }
  // ---- pieces (a PortLayout): one box each, in world pixels
  final java.util.IdentityHashMap<PortLayout.Piece, Integer> winWall = new java.util.IdentityHashMap<>();
  /** the wall texture behind a baked window: the layout patch that contains it, as an index into WALLK (0 when none) */
  int wallIdxAt(PortLayout.Piece w) {
    Integer c = winWall.get(w); if (c != null) return c; int r = 0; double cx = w.x + w.w / 2, cy = w.y + w.h / 2;
    for (PortLayout.Piece q : layout.pieces) if (q.type.equals("patch") && cx >= q.x && cx <= q.x + q.w && cy >= q.y && cy <= q.y + q.h) { int i = java.util.Arrays.asList(WALLK).indexOf(q.key); if (i >= 0) { r = i; break; } }
    winWall.put(w, r); return r;
  }
  public void piece(PortLayout.Piece p) {
    double X0 = sx(p.x), X1 = sx(p.x + p.w), YB = sy(p.y), YT = sy(p.y + p.h); if (X1 < -300 || X0 > W + 300) return; double[] c = p.col; double a = p.a;
    switch (p.type) {
      case "rect": if (a >= 254 && c[0] == 96 && c[1] == 84 && c[2] == 74) stripR(X0, YT, X1, YB, "N_ashlar_light", 205, 196, 186, 0);          // corner quoins
        else if (a >= 254 && c[0] == 70 && c[1] == 60 && c[2] == 54) stripR(X0, YT, X1, YB, ROCK, 150, 142, 134, 0);                  // chimney cap
        else if (a >= 254 && c[0] == 60 && c[1] == 46 && c[2] == 36) stripR(X0, YT, X1, YB, WOOD, 150, 130, 115, 0);                  // door lintel
        else rect(X0, YT, X1, YB, c[0], c[1], c[2], a); break;
      case "patch": case "pic": if (p.type.equals("pic") && "P_window_shutters".equals(p.key)) { houseWin((X0 + X1) / 2, YB, (YB - YT) * 1.1, 1, 0, wallIdxAt(p)); if (dark() > 0.15) lamps.add(new double[] { (X0 + X1) / 2, (YT + YB) / 2 }); break; } drawTexBox(p, X0, YT, X1, YB); if (p.key.contains("window") && dark() > 0.15) lamps.add(new double[] { (X0 + X1) / 2, (YT + YB) / 2 }); break;
      case "gable": { double cx = (X0 + X1) / 2; double[][] R = { { X0, YB }, { cx, YT }, { X1, YB } };
        if (Art.tex("port:" + p.key) != null) ui.rects.tex(R, "port:" + p.key, c[0] * 236 / 255, c[1] * 228 / 255, c[2] * 222 / 255, 255, new double[] { p.k, 0, 0, p.k, X0, YT }); else fill(R, 150, 70, 50, 255);
        fill(new double[][] { { cx, YT }, { X1, YB }, { X1 - 48, YB } }, 0, 0, 0, 30); roofTrim(X0, X1, YB, cx, YT, 2, p.key, 120, 108, 100, 0);      // the roof's own texture, darker
        stripR(X0, YB - 1, X1, YB + 1.5, p.key, 130, 118, 110, 0); rect(X0, YB + 4, X1, YB + 7, 0, 0, 0, 60); break; }
      case "label": rect(X0 - 2, YT - 2, X1 + 2, YB + 2, 30, 20, 14, 255); wood(X0, YT, X1, YB, false, 1.1); rect(X0, YT, X1, YT + 3, 255, 255, 255, 40); ui.text((X0 + X1) / 2, YT + 3, 15, p.label, GOLD, true); break;
      case "railing": railing(X0, YT, X1, YB); break;
      case "lighthouse": { PortDef.Bld b = new PortDef.Bld(); b.x = p.x + p.w / 2; b.w = p.w; b.h = Math.max(40, p.h - 80); b.wall = p.key.isEmpty() ? "S_stone_wall_beige" : p.key; lighthouse(b, p.y + 10); break; }
      case "smoke": for (int s = 0; s < 3; s++) { double u = (t * 0.35 + s / 3.0) % 1; disc(X0 + Math.sin(u * 6 + s) * 6 + u * 22, YB - u * p.h, 6 + u * 12, 220, 220, 220, 90 * (1 - u)); } break;
      case "stocks": stocks(null, X0 - 30, YB); break;
      default: break;
    }
  }
  /** a textured box: a tiled patch (no margins), or the picture stretched, or a 9-patch with the margins (texture px) kept at scale k; flip mirrors it */
  void drawTexBox(PortLayout.Piece p, double X0, double YT, double X1, double YB) {
    String key = "port:" + p.key; Art.Tex T = Art.tex(key); double[] c = p.col; if (T == null) { rect(X0, YT, X1, YB, c[0] * 0.6, c[1] * 0.6, c[2] * 0.6, p.a); return; }
    if (p.type.equals("patch") && !p.nine() && p.f > 0) { featherTex(key, X0, YT, X1, YB, p.f, c[0], c[1], c[2], new double[] { p.k, 0, 0, p.k, X0, YT }); return; }
    if (p.type.equals("patch") && !p.nine()) { ui.rects.tex(new double[][] { { X0, YT }, { X1, YT }, { X1, YB }, { X0, YB } }, key, c[0], c[1], c[2], p.a, new double[] { p.k, 0, 0, p.k, X0, YT }); return; }
    boolean nine = p.nine(); double l = nine ? p.l : 0, r = nine ? p.r : 0, tt = nine ? p.t : 0, bb = nine ? p.b : 0, sc = nine ? p.k : 1;
    double fit = Math.min(1, Math.min((X1 - X0) / Math.max(1e-6, (l + r) * sc), (YB - YT) / Math.max(1e-6, (tt + bb) * sc))); sc *= fit;
    double[] UL = { 0, l, T.w - r, T.w }, V = { 0, tt, T.h - bb, T.h };                                   // picture columns (left to right) and rows
    double sl = (p.flip ? r : l) * sc, sr = (p.flip ? l : r) * sc; double[] XS = { X0, X0 + sl, X1 - sr, X1 }, YS = { YT, YT + tt * sc, YB - bb * sc, YB };
    for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {
      int pi = p.flip ? 2 - i : i; double u0 = UL[pi], u1 = UL[pi + 1], v0 = V[j], v1 = V[j + 1], x0 = XS[i], x1 = XS[i + 1], y0 = YS[j], y1 = YS[j + 1];
      if (u1 - u0 <= 0 || v1 - v0 <= 0 || x1 - x0 <= 0 || y1 - y0 <= 0) continue; double kx = (x1 - x0) / (u1 - u0), ky = (y1 - y0) / (v1 - v0);
      double[] m = p.flip ? new double[] { -kx, 0, 0, ky, x1 + u0 * kx, y0 - v0 * ky } : new double[] { kx, 0, 0, ky, x0 - u0 * kx, y0 - v0 * ky };
      ui.rects.tex(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, key, c[0], c[1], c[2], p.a, m); }
  }
  boolean vis(double wx) { return wx > camX - 260 && wx < camX + vw + 260; }

  /** the far hills go into the scene (behind the sea and the ship's masts), in the scene's own coordinates */
  void mountains(double par, double top, double amp, int sd, double[] c) {
    /* samples on a grid fixed to the world: the ridge moves rigidly with the camera instead of rippling */
    double g = 32, cp = camX * par; int k0 = (int) Math.floor((cp - 40) / g), n = (int) ((W + 80) / g) + 3;
    double[][] crest = new double[n][]; for (int i = 0; i < n; i++) { double wx = (k0 + i) * g; double hh = top * 0.55 + amp * (0.5 + 0.5 * PortGen.fbm(def.seed + sd, wx * 0.0034)) + 0.12 * amp * PortGen.fbm(def.seed + sd + 7, wx * 0.011); crest[i] = new double[] { wx - cp, hh }; }
    double[][] P = new double[n + 2][]; int k = 0; P[k++] = sc(crest[0][0], SEA + 4);
    for (int i = 0; i < n; i++) P[k++] = sc(crest[i][0], SEA - crest[i][1]);
    P[k++] = sc(crest[n - 1][0], SEA + 4); scene.back.fill(P, c[0] * 0.92, c[1] * 0.92, c[2] * 0.95, 255);
    for (int j = 1; j <= 5; j++) {      // the foot of the range melts into the haze: the same ridge, lower and lighter, laid over it
      double[][] Q = new double[n + 2][]; int q = 0; Q[q++] = sc(crest[0][0], SEA + 4); for (int i = 0; i < n; i++) Q[q++] = sc(crest[i][0], SEA - crest[i][1] + j * top * 0.12); Q[q++] = sc(crest[n - 1][0], SEA + 4);
      scene.back.fill(Q, c[0] + 60, c[1] + 55, c[2] + 40, 34);
    }
    scene.back.fill(new double[][] { sc(crest[0][0], SEA - 40), sc(crest[n - 1][0], SEA - 40), sc(crest[n - 1][0], SEA + 4), sc(crest[0][0], SEA + 4) }, c[0] + 40, c[1] + 40, c[2] + 40, 60);   // a haze band at the foot so the sea line stays soft
  }
  /** a screen point (port px) in scene (world) coordinates */
  double[] sc(double x, double y) { return new double[] { (x + camX) / Z, Data.SEA + (y - SEA) / Z }; }
  final java.util.HashMap<Integer, double[]> hitSt = new java.util.HashMap<>();
  /** where the swell breaks on the harbour front: a wave arriving at a pile, the quay foot or the beach throws the battle's own splash (crown, drops, mist, foam) once, then lets the water settle */
  void waveHits(double dt) {
    if (world == null || def == null) return; double x0 = def.dockX, x1 = def.dockX + def.dockLen, ws = def.quay > 0 ? x0 + def.quay : x0; java.util.ArrayList<double[]> sites = new java.util.ArrayList<>();   // {x, strength, grazing}
    for (double x = ws + 36; x < x1 - 20; x += 76) if (gen.height(x) < 0) sites.add(new double[] { x, 1, 0 });
    if (def.quay > 0 && gen.height(ws) < 0) sites.add(new double[] { ws + 8, 1.5, 0 }); sites.add(new double[] { gen.leftShore, 0.8, 1 }); sites.add(new double[] { gen.rightShore, 0.8, 1 });
    for (double[] st : sites) { double px = st[0] - camX; if (px < -120 || px > W + 120) continue; int key = (int) st[0]; double[] h = hitSt.computeIfAbsent(key, k -> new double[] { Double.NaN, 0.6 + 2.5 * Math.abs(Math.sin(k * 12.9898)) });
      double wx = st[0] / Z, y = world.surfaceY(wx), rise = Double.isNaN(h[0]) ? 0 : (h[0] - y) / Math.max(dt, 1e-3); h[0] = y; h[1] -= dt;       // y runs down: a rising surface has y getting smaller
      if (h[1] <= 0 && rise > 9 && world.seaHits.size() < 40) { world.seaHits.add(new double[] { wx, y + 1, st[2] > 0 ? 260 : 0, st[2] > 0 ? 90 : 520 + 260 * Math.abs(Math.sin(st[0] * 7.7 + t)), 8 + st[1] * 3.5, 0, 0 }); h[1] = 1.6 + 3.2 * Math.abs(Math.sin(st[0] * 3.1 + t * 0.37)); } }
  }
  /** the harbour world: build it when the ship changed, float it, and aim the scene's camera so the sea line is at SEA on this screen */
  void harbour(double dt) {
    if (ship == null) { scene.ships.clear(); return; }
    if (world == null || World.S != world || built != ship) {
      Game.initPort(ship); world = World.S; built = ship; world.weather.setLat(Roster.R.lat); if (snowStart >= 0) world.weather.snow = snowStart; for (int i = 0; i < 100; i++) Game.portStep(0.05, 400);
      double[] hs = Game.hullSize(world.player); shipHalf = hs[0] * Z; shipDraft = hs[1] * Z; shipUp = hs[2] * Z; mooring();
    }
    world.camX = (camX + W / 2) / Z; world.camZ = Z; Game.portStep(dt, moorX / Z); waveHits(dt);
    scene.sky = true; scene.hour = hour; scene.skyQ = 2;
    world.weather.step(dt, hour);
    scene.update(world, dt, (camX + W / 2) / Z, Data.SEA - (SEA - 360) / Z, W / Z, 720 / Z, Z);
  }
  /** where the ship lies: left of the pier end, far enough out that the keel clears the sea bed and no hull is inside the island */
  void mooring() {
    if (def.seaRight) { moorX = def.dockX + def.dockLen + 30 + shipHalf; gen.extend(moorX + shipHalf + W + 400); def.width = Math.max(def.width, gen.h.length * PortGen.STEP); gen.dredge(def.dockX + def.dockLen, Math.max(1000, shipDraft * 2 + 300));   /* a big harbour: the water is deep, whatever monster comes in */ camMin = 0; camMax = Math.max(def.width - W, moorX + shipHalf + 80 - W); return; }
    gen.dredge(def.dockX, shipDraft + 14); isl.reset();                                    // the keel never meets the sea bed
    moorX = def.dockX - 30 - shipHalf; camMin = Math.min(0, moorX - shipHalf - 80);
  }
  /** the ground: every column from the surface down, sand / rock / earth chosen by height and slope, with a grass or sand cap and darker layers below */
  void terrain() {
    double S = PortGen.STEP; int i0 = Math.max(0, (int) ((camX - 16) / S)), i1 = Math.min(gen.h.length - 2, (int) ((camX + W + 16) / S));
    for (int i = i0; i <= i1; i++) {
      double[] hl = isl.layer(capZ); double xa = i * S - camX, xb = xa + S, ha = hl[i], hb = hl[i + 1], hm = (ha + hb) / 2, slope = Math.abs(hb - ha) / S, ya = sy(ha), yb = sy(hb);
      // earth under everything, darker with depth
      if (Art.tex("port:S_ground_dirt") != null) landLayers(xa, xb, ya, yb, hm, slope, smooth(hl, i), smooth(hl, i + 1));
      else {
      double[][] Q = { { xa, ya }, { xb, yb }, { xb, 722 }, { xa, 722 } }; double dep = hm < 0 ? Math.max(0.45, 1 + hm / 260) : 1;
      if (Art.tex("port:S_pebbles") != null) ui.rects.tex(Q, "port:S_pebbles", 128 * dep, 96 * dep, 66 * dep, 255, new double[] { 0.8, 0, 0, 0.8, -camX, 0 }); else fill(Q, 100 * dep, 74 * dep, 50 * dep, 255);
      fill(Q, 52, 34, 20, 70);
      fill(new double[][] { { xa, ya + 60 }, { xb, yb + 10 }, { xb, 722 }, { xa, 722 } }, 0, 0, 0, 50); fill(new double[][] { { xa, ya + 150 }, { xb, yb + 150 }, { xb, 722 }, { xa, 722 } }, 0, 0, 0, 70);
      }
      double ln = capZ < isl.hz ? 0 : lane((i + 0.5) * S); if (ln > 0.02 && hm > 4) { double sy0 = (ya + yb) / 2; String ck = "port:N_cobble_small"; double[][] C = { { xa, ya + 4 }, { xb, yb + 4 }, { xb, yb + 4 + 40 * ln }, { xa, ya + 4 + 40 * ln } };
        if (Art.tex(ck) != null) ui.rects.tex(C, ck, 175, 168, 160, 255, new double[] { 0.55, 0, 0, 0.55, -camX, 0 }); else fill(C, 130, 124, 116, 255); fill(new double[][] { { xa, yb + 4 + 40 * ln - 3 }, { xb, yb + 4 + 40 * ln - 3 }, { xb, yb + 4 + 40 * ln }, { xa, ya + 4 + 40 * ln } }, 0, 0, 0, 60); }
      // the surface layer
      String key = "port:S_pebbles"; double[] c; double th, k = 0.7;
      if (Art.tex("port:S_ground_dirt") != null && hm < -4) { c = null; th = 0; }
      else if (hm < -4) { double f = Math.max(0.4, 1 + hm / 200); c = new double[] { 196 * f, 176 * f, 132 * f }; th = 44; }
      else if (slope > 1.0 && hm > 6) { key = "port:S_quay_wall"; k = 0.62; c = new double[] { 235, 230, 222 }; th = 80; }
      else if (hm < 30 && Art.tex("port:S_ground_dirt") == null) { c = new double[] { 238, 218, 172 }; th = 34; }
      else { c = null; th = 0; }
      if (c != null) { double[][] C = { { xa, ya }, { xb, yb }, { xb, yb + th }, { xa, ya + th } }; if (Art.tex(key) != null) ui.rects.tex(C, key, c[0], c[1], c[2], 255, new double[] { k, 0, 0, k, -camX, 0 }); else fill(C, c[0], c[1], c[2], 255); fill(new double[][] { { xa, ya + th * 0.55 }, { xb, yb + th * 0.55 }, { xb, yb + th }, { xa, ya + th } }, 60, 40, 20, 40); }
      if (hm >= 6 && slope <= 1.0 && Art.tex("port:S_ground_dirt") == null) { double gth = hm < 30 ? 12 : 26; String gk = hm < 30 ? "port:S_grass_b" : "port:S_grass_a"; double[][] G = { { xa, ya }, { xb, yb }, { xb, yb + gth }, { xa, ya + gth } };
        if (Art.tex(gk) != null) { ui.rects.tex(G, gk, 205, 255, 185, 255, new double[] { 0.55, 0, 0, 0.55, -camX, ya }); fill(new double[][] { { xa, ya + gth - 8 }, { xb, yb + gth - 8 }, { xb, yb + gth }, { xa, ya + gth } }, 20, 40, 10, 70); fill(new double[][] { { xa, ya }, { xb, yb }, { xb, yb + 3 }, { xa, ya + 3 } }, 255, 255, 200, 40); }
        else { double[] gc = hm < 30 ? new double[] { 140, 160, 70 } : new double[] { 98, 142, 56 }; fill(G, gc[0], gc[1], gc[2], 255); } }
      { double sd = snowD(); if (sd > 0.03 && hm >= 4) { double fl = Math.max(0, 1 - slope * 0.6), T = (3 + 17 * sd) * fl; if (T > 1) { double[][] P = { { xa, ya - T * (0.5 + 0.8 * sn(i * S, 1)) }, { xb, yb - T * (0.5 + 0.8 * sn((i + 1) * S, 1)) }, { xb, yb + 3 }, { xa, ya + 3 } }; if (!snowShade(P, new double[] { 1, 1, 0, 0 }, 0)) { fill(P, 244, 248, 253, 255); fill(new double[][] { { xa, ya }, { xb, yb }, { xb, yb + 3 }, { xa, ya + 3 } }, 196, 212, 232, 255); } } } }
      // the sea bed is tinted by the ground shader itself (sea mix by height): a flat overlay here hid the sand under a grey slab
    }
  }
  void solidBand(String key, double xa, double xb, double ya, double yb, double d0, double d1, double unused, double a, double[] m) { ui.rects.tex(new double[][] { { xa, ya + d0 }, { xb, yb + d0 }, { xb, yb + d1 }, { xa, ya + d1 } }, key, a < 255 ? 255 : a, a < 255 ? 255 : a, a < 255 ? 255 : a, Math.min(255, a), m); }
  /** a texture box whose edges fade out over f px: the middle is solid, the rim melts into whatever is behind */
  void featherTex(String key, double X0, double YT, double X1, double YB, double f, double r, double g, double b, double[] m) {
    f = Math.min(f, Math.min((X1 - X0) / 2, (YB - YT) / 2) - 0.5); if (f < 1) { ui.rects.tex(new double[][] { { X0, YT }, { X1, YT }, { X1, YB }, { X0, YB } }, key, r, g, b, 255, m); return; }
    double[] xs = { X0, X0 + f, X1 - f, X1 }, ys = { YT, YT + f, YB - f, YB };
    for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) { double[] av = new double[4]; int[][] c = { { i, j }, { i + 1, j }, { i + 1, j + 1 }, { i, j + 1 } };
      for (int q = 0; q < 4; q++) av[q] = (c[q][0] == 1 || c[q][0] == 2) && (c[q][1] == 1 || c[q][1] == 2) ? 255 : 0;
      ui.rects.texFade(new double[][] { { xs[i], ys[j] }, { xs[i + 1], ys[j] }, { xs[i + 1], ys[j + 1] }, { xs[i], ys[j + 1] } }, key, r, g, b, av, m); }
  }
  /** the ground of the land as layers under the surface, like a cross-section: grass blades on top, then sand (the low beach) or dirt, rocky soil, stone, and darker stone below */
  /** the ground height at column i averaged over about 150 px each way: the layers are mixed by this, so a steep step never shows a hard sand/earth/rock seam */
  static double smooth(double[] h, int i) { double s = 0; int n = 0; for (int k = -9; k <= 9; k++) { int j = Math.max(0, Math.min(h.length - 1, i + k)); s += h[j]; n++; } return s / n; }
  void landLayers(double xa, double xb, double ya, double yb, double hm, double slope, double hsa, double hsb) {
    boolean beach = hm < 30; double k = 1.15, lh = 51 * k * 2.3; double m = (ya + yb) / 2; double[] mp = { k, 0, 0, k, -camX, 0 };
    ui.rects.ground(xa, ya, xb, yb, (SEA - ya), (SEA - yb), hsa, hsb, 722, camX);                                                                  // all the layers, blended per pixel by the ground shader
    if (!beach && slope <= 1.2) cp.draw.Gfx.grassFringe(ui.rects, xa, ya, xb, yb, xa + camX, 1.0);       // the same grass the forts use
  }
  /** wood: the plank texture in a box (vertical = grain runs up), a little shaded at one side; falls back to flat brown */
  void wood(double x0, double y0, double x1, double y1, boolean vertical, double shade) {
    String key = "port:L_wood_planks_dark"; if (Art.tex(key) == null) { rect(x0, y0, x1, y1, 100 * shade, 72 * shade, 46 * shade, 255); return; } double c = 255 * shade, k = 0.34;
    ui.rects.tex(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, key, c, c * 0.97, c * 0.94, 255, vertical ? new double[] { 0, k, -k, 0, x0, y0 } : new double[] { k, 0, 0, k, x0, y0 });
    rect(x0, y0, x0 + Math.min(2, (x1 - x0) / 3), y1, 255, 240, 210, 40); rect(x1 - Math.min(2, (x1 - x0) / 3), y0, x1, y1, 0, 0, 0, 55);
  }
  /** a wood bar from (x0, y0) to (x1, y1), w thick */
  void woodBar(double x0, double y0, double x1, double y1, double w, double shade) {
    double dx = x1 - x0, dy = y1 - y0, L = Math.hypot(dx, dy); if (L < 0.5) return; double nx = -dy / L * w / 2, ny = dx / L * w / 2; String key = "port:L_wood_planks_dark"; double c = 255 * shade; double[][] P = { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } };
    if (Art.tex(key) != null) { ui.rects.tex(P, key, c, c * 0.97, c * 0.94, 255, new double[] { 0.34, 0, 0, 0.34, -camX, 0 }); fill(P, 0, 0, 0, 30); } else fill(P, 120 * shade, 88 * shade, 56 * shade, 255);
  }
  /** wrought iron: a railing of spear-topped bars between a top and bottom rail with scroll rings, in the iron texture */
  void railing(double X0, double YT, double X1, double YB) {
    String key = "port:S_iron_wrought"; double[] m = { 0.5, 0, 0, 0.5, X0, YT }; boolean tx = Art.tex(key) != null; double rail = 5, h = YB - YT;
    java.util.function.BiConsumer<double[][], Double> ir = (P, sh) -> { if (tx) ui.rects.tex(P, key, 255 * sh, 255 * sh, 255 * sh, 255, m); else fill(P, 56 * sh, 56 * sh, 62 * sh, 255); };
    ir.accept(new double[][] { { X0, YT + 8 }, { X1, YT + 8 }, { X1, YT + 8 + rail }, { X0, YT + 8 + rail } }, 1.0); ir.accept(new double[][] { { X0, YB - rail }, { X1, YB - rail }, { X1, YB }, { X0, YB } }, 1.0);
    ir.accept(new double[][] { { X0, YT + h * 0.55 }, { X1, YT + h * 0.55 }, { X1, YT + h * 0.55 + 3 }, { X0, YT + h * 0.55 + 3 } }, 0.85);
    double sp = 11; int n = Math.max(2, (int) ((X1 - X0) / sp)); double st = (X1 - X0 - 3) / n;
    for (int i = 0; i <= n; i++) { double bx = X0 + i * st; ir.accept(new double[][] { { bx, YT + 8 }, { bx + 3, YT + 8 }, { bx + 3, YB - rail }, { bx, YB - rail } }, 0.95); ir.accept(new double[][] { { bx - 2, YT + 9 }, { bx + 1.5, YT }, { bx + 5, YT + 9 } }, 1.1);        // the spear point
      if (i < n && i % 2 == 0) { double cx = bx + st / 2 + 1.5, cy = YT + h * 0.55 + 2 + (YB - rail - YT - h * 0.55) / 2, rr = Math.min(st * 0.9, (YB - rail - YT - h * 0.55) * 0.4); for (int a = 0; a < 12; a++) { double a0 = a * Math.PI / 6, a1 = (a + 1) * Math.PI / 6; ui.line(cx + Math.cos(a0) * rr, cy + Math.sin(a0) * rr, cx + Math.cos(a1) * rr, cy + Math.sin(a1) * rr, 2, new double[] { 54, 54, 60 }, 255); } } }
    rect(X0, YT + 8, X1, YT + 9, 255, 255, 255, 50); rect(X0, YB, X1, YB + 3, 0, 0, 0, 50);
  }
  /** the harbour front: a stone quay at the land end (paved top, sheer face into the water, bollards), then a heavy wooden pier on braced piles with lamps, a crane and a mooring head */
  void pier() {
    double x0 = def.dockX, x1 = def.dockX + def.dockLen, qe = x0 + def.quay, top = sy(PortGen.PIER_H), dk = dark(); boolean quay = def.quay > 0;
    double pw = 13, step = 76, deckT = 20;
    // the quay: pavement on top, the face down to the sea bed, a darker, weedy foot in the water
    if (quay && vis(qe)) {
      double a = sx(x0), q = sx(qe);
      quadTex("port:N_cobble_small", a - 40, top - 1, q + 2, top + 22, 0.55, -camX, 0, 185, 178, 170, 255); rect(a - 40, top - 2, q + 2, top + 1, 255, 240, 205, 70); rect(a - 40, top + 20, q + 2, top + 24, 0, 0, 0, 80);
      quadTex("port:S_quay_wall", q - 16, top + 18, q + 40, 722, 0.62, 0, 0, 215, 208, 198, 255); rect(q - 16, top + 18, q - 12, 722, 255, 255, 255, 30); rect(q + 34, top + 18, q + 40, 722, 0, 0, 0, 90);
      rect(q - 20, top - 4, q + 44, top + 20, 0, 0, 0, 0);
      quadTex("port:S_quay_wall", q - 22, top, q + 44, top + 20, 0.62, 0, 0, 240, 235, 225, 255); rect(q - 22, top, q + 44, top + 2, 255, 245, 220, 90); rect(q - 22, top + 18, q + 44, top + 20, 0, 0, 0, 90);   // the coping
      fill(new double[][] { { q - 16, SEA - 2 }, { q + 40, SEA - 2 }, { q + 40, 722 }, { q - 16, 722 } }, 20, 70, 60, 60);
      for (double x = x0 + 60; x < qe - 30; x += 130) if (vis(x)) { double bx = sx(x); fill(new double[][] { { bx - 8, top }, { bx + 8, top }, { bx + 6, top - 16 }, { bx - 6, top - 16 } }, 38, 34, 32, 255); rect(bx - 9, top - 20, bx + 9, top - 15, 56, 50, 46, 255); rect(bx - 7, top - 19, bx - 3, top - 16, 255, 255, 255, 60); }   // bollards
    }
    // the wooden pier proper
    double ws = quay ? qe : x0;
    for (double x = ws + 36; x < x1 - 20; x += step) { if (!vis(x)) continue; double sxx = sx(x), bot = 722;
      wood(sxx - pw / 2, top + deckT - 2, sxx + pw / 2, bot, true, 0.62); rect(sxx - pw / 2 - 3, top + deckT - 4, sxx + pw / 2 + 3, top + deckT + 6, 30, 22, 14, 255);      // the pile and its cap
      for (int r = 0; r < 3; r++) rect(sxx - pw / 2, top + deckT + 40 + r * 3 + (x % 7), sxx + pw / 2, top + deckT + 42 + r * 3 + (x % 7), 150, 130, 90, 120);          // a rope wrap
      if (x + step < x1 - 20) { double nx = sx(x + step); woodBar(sxx, top + deckT + 8, nx, top + deckT + 130, 6, 0.55); woodBar(nx, top + deckT + 8, sxx, top + deckT + 130, 6, 0.55); } }         // the X braces
    rect(sx(ws), top + deckT - 2, sx(x1), top + deckT + 4, 24, 18, 12, 255);                                                                                                         // the long beam under the boards
    quadTex("port:S_planks_a", sx(ws), top, sx(x1), top + deckT - 2, 0.5, -camX, 0, 205, 190, 175, 255);
    for (double x = ws + 30; x < x1; x += 52) rect(sx(x), top, sx(x) + 1.5, top + deckT - 2, 0, 0, 0, 55);                                                                           // plank joints
    rect(sx(ws), top + deckT - 4, sx(x1), top + deckT - 1, 0, 0, 0, 90); rect(sx(ws), top, sx(x1), top + 2, 255, 235, 200, 70);
    { double sd = snowD(); if (sd > 0.03) { snowFlat(sx(ws), sx(x1), top, 2 + 9 * sd, 5); if (quay) snowFlat(sx(x0) - 40, sx(qe) + 2, top, 2 + 10 * sd, 9); } }
    // rail posts and rope, lamps, the crane, the mooring head
    for (double x = ws + 20; x < x1 - 10; x += step) wood(sx(x) - 3, top - 30, sx(x) + 3, top, true, 0.9);
    fill(new double[][] { { sx(ws + 20), top - 26 }, { sx(x1 - 14), top - 26 }, { sx(x1 - 14), top - 22 }, { sx(ws + 20), top - 22 } }, 150, 124, 84, 255);
    for (double x = ws + 200; x < x1 - 120; x += 300) if (vis(x)) lamp(sx(x), top, dk, x);
    double cx = ws + 330; if (cx < x1 - 300 && vis(cx)) { double c = sx(cx); wood(c - 26, top - 150, c - 18, top, true, 0.8); wood(c + 18, top - 150, c + 26, top, true, 0.8); woodBar(c - 22, top - 150, c + 22, top - 150, 10, 0.8); woodBar(c, top - 146, c + 120, top - 118, 9, 0.75); woodBar(c + 22, top - 20, c + 118, top - 120, 4, 0.7);
      rect(c + 118, top - 118, c + 120, top - 52, 150, 124, 84, 255); pic("P_crate", c + 119, top - 14, 52, false, 0.95, 255); }
    for (int e = 0; e < 2; e++) { double mx = sx(x1) - 14 - e * 40; wood(mx - 6, top - 46, mx + 6, top, true, 0.85); rect(mx - 9, top - 50, mx + 9, top - 44, 46, 34, 22, 255); }
  }
  static final double[] IRON = { 34, 31, 29 }, IRONHI = { 96, 90, 82 };
  void iline(double x0, double y0, double x1, double y1, double w) { ui.line(x0, y0, x1, y1, w, IRON, 255); }
  /** a cast-iron street lamp: stepped plinth, fluted pole with collars, two scrolled brackets, a glazed lantern with a flickering flame, a capped roof and finial; at night it lights a halo and a pool on the deck */
  void lamp(double lx, double top, double dk, double seed) {
    double fl = 0.82 + 0.18 * Math.sin(t * 9 + seed) * Math.sin(t * 5.3 + seed * 1.7), ly = top - 128;
    rect(lx - 10, top - 5, lx + 10, top, IRON[0], IRON[1], IRON[2], 255); rect(lx - 7, top - 12, lx + 7, top - 5, 44, 40, 37, 255); rect(lx - 9, top - 14, lx + 9, top - 12, 58, 53, 48, 255);       // plinth
    rect(lx - 3, top - 108, lx + 3, top - 14, IRON[0], IRON[1], IRON[2], 255); rect(lx - 2, top - 108, lx - 0.8, top - 14, IRONHI[0], IRONHI[1], IRONHI[2], 200);                             // pole and its highlight
    for (double cy : new double[] { 30, 62, 98 }) { rect(lx - 5, top - cy - 3, lx + 5, top - cy, 52, 48, 44, 255); rect(lx - 5, top - cy - 3, lx + 5, top - cy - 2, IRONHI[0], IRONHI[1], IRONHI[2], 220); }      // collars
    for (int sd = -1; sd <= 1; sd += 2) {                                                                                        // scrolled brackets: an arc out from the pole that ends in a curl
      double px = lx + sd * 3, py = top - 84; double[] prev = { px, py };
      for (int i = 1; i <= 8; i++) { double a = i / 8.0 * Math.PI * 1.15, r = 14 - 8 * (i / 8.0), qx = lx + sd * (3 + 13 * Math.sin(a) * (1 - i / 14.0)), qy = py - 14 * (1 - Math.cos(a)) * 0.9; iline(prev[0], prev[1], qx, qy, 2.2); prev = new double[] { qx, qy }; }
      disc(prev[0], prev[1] + 1, 2.2, IRON[0], IRON[1], IRON[2], 255); }
    rect(lx - 9, ly + 20, lx + 9, ly + 24, 44, 40, 37, 255); rect(lx - 7, ly + 24, lx + 7, ly + 27, IRON[0], IRON[1], IRON[2], 255);                                                      // lantern seat
    double wa = 150 + 105 * dk;                                                                                                // glass: warm, brighter at night
    fill(new double[][] { { lx - 9, ly + 20 }, { lx + 9, ly + 20 }, { lx + 12, ly + 2 }, { lx - 12, ly + 2 } }, 255, 226 - 24 * dk, 150 - 30 * dk, wa);
    fill(new double[][] { { lx - 4 * fl, ly + 19 }, { lx + 4 * fl, ly + 19 }, { lx + 2 * fl, ly + 9 }, { lx, ly + 3 + 3 * (1 - fl) }, { lx - 2 * fl, ly + 9 } }, 255, 170, 60, 150 + 105 * dk);          // flame
    fill(new double[][] { { lx - 2 * fl, ly + 18 }, { lx + 2 * fl, ly + 18 }, { lx + 1, ly + 11 }, { lx - 1, ly + 11 } }, 255, 248, 200, 255);
    iline(lx - 9, ly + 20, lx - 12, ly + 2, 1.8); iline(lx + 9, ly + 20, lx + 12, ly + 2, 1.8); iline(lx, ly + 20, lx, ly + 2, 1.2); iline(lx - 10.5, ly + 11, lx + 10.5, ly + 11, 1.2);       // frame bars
    fill(new double[][] { { lx - 15, ly + 2 }, { lx + 15, ly + 2 }, { lx + 12, ly - 1 }, { lx - 12, ly - 1 } }, 58, 53, 48, 255);                                                               // roof ledge
    fill(new double[][] { { lx - 12, ly - 1 }, { lx + 12, ly - 1 }, { lx + 2, ly - 12 }, { lx - 2, ly - 12 } }, IRON[0], IRON[1], IRON[2], 255);                                                  // cap
    fill(new double[][] { { lx - 12, ly - 1 }, { lx - 2, ly - 12 }, { lx - 1, ly - 12 }, { lx - 9, ly - 1 } }, IRONHI[0], IRONHI[1], IRONHI[2], 170);
    disc(lx, ly - 14, 2.6, 58, 53, 48, 255); iline(lx, ly - 16, lx, ly - 22, 1.6);                                                                                                           // finial
    if (dk > 0.1) lampLight(lx, ly + 11, top, dk * fl, seed);
  }
  /** a soft oval of light: alpha aC in the middle, nothing at the rim */
  void soft(double cx, double cy, double rx, double ry, double r, double g, double b, double aC) {
    if (aC <= 0.5) return; int n = 22; double[][] P = new double[n][]; double[] av = new double[n]; for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / n; P[i] = new double[] { cx + Math.cos(a) * rx, cy + Math.sin(a) * ry }; } ui.rects.fanSoft(P, r, g, b, aC, av);
  }
  /** what a lit lamp does at night: a hot core, wide warm bloom, a cone of light down to the deck, a pool where it lands, a small star flare, and a shimmering streak on the sea if it hangs over water */
  void lampLight(double lx, double ly, double top, double k, double seed) {
    soft(lx, ly, 150, 120, 255, 150, 60, 26 * k); soft(lx, ly, 110, 90, 255, 175, 80, 60 * k); soft(lx, ly, 52, 46, 255, 205, 120, 120 * k); soft(lx, ly, 20, 20, 255, 238, 190, 210 * k);          // bloom, brightest at the flame
    double cw = 74; double[][] cone = { { lx - 9, ly + 14 }, { lx + 9, ly + 14 }, { lx + cw, top - 1 }, { lx - cw, top - 1 } }; ui.rects.fanSoft(cone, 255, 200, 110, 22 * k, new double[] { 70 * k, 70 * k, 0, 0 });   // the cone, strongest at the lantern
    soft(lx, top - 3, 120, 11, 255, 205, 120, 75 * k); soft(lx, top - 3, 60, 6, 255, 228, 160, 90 * k);                                                  // pool of light on the planks
    double fa = 130 * k; fill(new double[][] { { lx - 34, ly }, { lx - 1.5, ly - 1.5 }, { lx, ly - 22 }, { lx + 1.5, ly - 1.5 }, { lx + 34, ly }, { lx + 1.5, ly + 1.5 }, { lx, ly + 22 }, { lx - 1.5, ly + 1.5 } }, 255, 232, 170, fa * 0.5);   // star flare
    if (gen.height(seed) < 0) { double wl = SEA - 10; for (int i = 0; i < 6; i++) { double wy = wl + 6 + i * 11, ww = (34 - i * 4) * (0.7 + 0.3 * Math.sin(t * 2.1 + i * 1.3 + seed)), jx = Math.sin(t * 1.6 + i * 0.9 + seed) * (3 + i); soft(lx + jx, wy, ww, 2.6, 255, 214, 140, (70 - i * 9) * k); } }   // reflection on the water
  }
  void prop(PortGen.Prop p) {
    double g = p.onDock ? PortGen.PIER_H : p.h; Art.Tex T = Art.tex("port:" + p.key); if (T == null) return; double th;
    String k = p.key; if (k.contains("tree")) th = T.h * (k.contains("cypress") ? 0.62 : 0.58) * (0.9 + 0.2 * ((p.x * 7.13) % 1)); else if (k.contains("rock")) th = T.h * 0.85; else if (k.contains("bush")) th = T.h * 0.7; else if (k.contains("grass")) th = T.h * 0.55; else th = T.h * 0.62;
    pic(p.key, sx(p.x), sy(g) + 3, th, p.flip, p.tint, 255);
  }
  /** the captain: the very figure and animation he has aboard (CrewRig + CrewAnim), scaled with the harbour (Z) so he and the ship are in proportion */
  final Object[] blend = new Object[1];
  /** the ground under his feet as the figure sees it (figure units, forward = the way he faces): each foot stands on the terrain under it; a drop of more than 40 px is an edge, not ground */
  /** the water level above (+) or below (-) the nominal sea line, world units: the moon's tide (and any surge), smoothed */
  public double lvl() { return world != null ? world.water.level : 0; }
  /** the captain's height above the real water surface (negative: his feet are under it) */
  double dpt() { return capH - lvl(); }
  static final double FOOT_REACH = 14;      // screen px a foot may stretch to meet the ground (before: 42)
  CaptainSprite.Ground footGround(double y0) {
    final double fx = capX, fy = capH, fc = face >= 0 ? 1 : -1;
    return xf -> { double h = isl.walk(fx + fc * xf * Z, capZ), dy = (sy(h) - sy(fy)) / Z; if (dy > FOOT_REACH * 2 / Z) return 0; return Math.max(-FOOT_REACH / Z, Math.min(FOOT_REACH / Z, dy)); };      // a foot reaches only so far: beyond FOOT_REACH px up or down the leg stops stretching (a drop of twice that is an edge, not ground)
  }
  void captain() { captain0(); silt(); wadeWater(); }      // silt after the figure: a fill drawn straight after the ground would be taken for ground by the batch
  /** the surface of the sea on this screen at screen x (the harbour world's own waves, so the waterline on his legs rides the swell and every splash he makes) */
  double surfAt(double sxp) { return world == null ? SEA : SEA + (world.surfaceY((sxp + camX) / Z) - Data.SEA) * Z; }
  /** the sea bed he stirs: sand kicked up by every foot that plants or leaves it. A puff rises slowly, drifts, spreads and fades over seconds, so a long wade leaves a cloud of murky water behind him
   *  (render-only: no effect on the simulation). Drawn as soft blobs of silt, only under the moving surface. */
  public static final class Silt { double x, h, vx, vy, r, age, life, a; boolean grain; }
  public final java.util.ArrayList<Silt> silts = new java.util.ArrayList<>(); final java.util.Random siltRnd = new java.util.Random(7);
  /** a foot hits or leaves the sand: grains are thrown up (more, higher and farther the faster he goes), hang, then sink back; a soft sandy cloud hangs where they were lifted */
  void kick(double gx, double n, double power) {
    double k = Math.min(2.2, power / 90);
    for (int i = 0; i < n * 5 && silts.size() < 900; i++) { Silt q = new Silt(); q.grain = true; q.x = gx + (siltRnd.nextDouble() - 0.5) * 14; q.h = 0.5 + siltRnd.nextDouble() * 2; q.vx = (siltRnd.nextDouble() - 0.5) * (26 + 22 * k) + (moving ? (face >= 0 ? 1 : -1) * power * 0.22 : 0); q.vy = 18 + siltRnd.nextDouble() * (34 + 26 * k); q.r = 0.45 + siltRnd.nextDouble() * 0.5; q.life = 2.5 + siltRnd.nextDouble() * 3.5; q.a = 0.55 + siltRnd.nextDouble() * 0.45; silts.add(q); }
    for (int i = 0; i < n * 3 && silts.size() < 900; i++) { Silt q = new Silt(); q.x = gx + (siltRnd.nextDouble() - 0.5) * 22; q.h = 1 + siltRnd.nextDouble() * 3; q.vx = (siltRnd.nextDouble() - 0.5) * 14 + (moving ? (face >= 0 ? 1 : -1) * power * 0.12 : 0); q.vy = 5 + siltRnd.nextDouble() * 9 + power * 0.03; q.r = 12 + siltRnd.nextDouble() * 10; q.life = 7 + siltRnd.nextDouble() * 7; q.a = 0.6 + siltRnd.nextDouble() * 0.4; silts.add(q); }
  }
  void siltStep(double dt) {
    for (int i = silts.size() - 1; i >= 0; i--) { Silt q = silts.get(i); q.age += dt; if (q.age > q.life) { silts.remove(i); continue; }
      if (q.grain) { q.vy -= 55 * dt; q.vy *= Math.exp(-1.1 * dt); q.vx *= Math.exp(-1.4 * dt); q.h += q.vy * dt; q.x += q.vx * dt; if (q.h < 0) silts.remove(i); }       // it is flung up, slowed by the water, then sinks back to the bed
      else { q.x += q.vx * dt; q.h += q.vy * dt; q.vx *= Math.exp(-0.9 * dt); q.vy *= Math.exp(-0.55 * dt); q.r += (46 - q.r) * 0.3 * dt; } }
  }
  void silt() {
    for (Silt q : silts) { double x = sx(q.x), bedY = sy(isl.walk(q.x, capZ)) + 26 * lane(q.x), top = surfAt(x), D = bedY - top; if (D < 3) continue;     // the water over the bed at that spot
      double u = q.age / q.life, dk = 1 - 0.5 * dark();
      if (q.grain) { double y = bedY - Math.min(q.h, D - 1), fade = Math.min(1, q.age / 0.1) * Math.min(1, (q.life - q.age) / 0.8); rect(x - q.r, y - q.r, x + q.r, y + q.r, 222 * dk, 200 * dk, 142 * dk, 215 * q.a * fade); continue; }
      double fade = Math.min(1, q.age / 0.5) * (1 - u) * (1 - u), y = bedY - Math.min(q.h, D * 0.85), ry = Math.max(2, Math.min(q.r * 0.8, y - top)), rx = q.r * 2.8, cy = y - ry * 0.55;
      for (int l = 0; l < 3; l++) { double sc = 1 - 0.3 * l, al = (30 + 10 * l) * q.a * fade; int n = 16; double[][] P = new double[n][];     // a cloud: three nested layers, dense in the middle and thin at the rim; the rim wobbles so it billows
        for (int i = 0; i < n; i++) { double an = i * 2 * Math.PI / n, w = 1 + 0.16 * Math.sin(an * 3 + q.age * 0.9 + q.x * 0.1); P[i] = new double[] { x + Math.cos(an) * rx * sc * w, Math.max(top + 1, cy + Math.sin(an) * ry * sc * w) }; }
        fill(P, 168 * dk, 148 * dk, 104 * dk, al); } }
  }
  /** the cast shadow of anything that stands on the ground (the captain, thugs, the townsfolk to come): the light is the sun by day and the moon by night. It lies on the ground away from the light, as long as the light is low
   *  (a low sun throws it a few body lengths, noon almost under the feet), follows the slope of the ground, stops where the ground goes under water, tapers and fades toward its tip, and is soft at the rim; dim light or a storm
   *  weakens it, a dark night leaves only a faint pool under the feet. wx: ground x; feetH: ground height there; hPx: how tall he stands on screen; wPx: how wide. */
  void castShadow(double wx, double feetH, double hPx, double wPx, java.util.function.Consumer<cp.draw.Painter> fig) {
    cp.draw.SkyState k0 = cp.draw.SkyState.at(hour); if (scene.weather != null) k0 = k0.storm(scene.weather.darkness(), scene.weather.flash);
    double mv = k0.moonV * 0.45 * (0.15 + 0.85 * k0.moonIll); boolean sun = k0.sunV >= mv; double v = sun ? k0.sunV : mv, lx = sun ? k0.sunX : k0.moonX, le = sun ? k0.sunE : k0.moonE, lv = lvl();
    double x0 = sx(wx), y0 = sy(feetH) + 26 * lane(wx) + 2;
    ui.ellipseShadow(x0, y0, wPx * 0.3);      // the pool of contact shadow right under the feet
    if (v < 0.05 || fig == null) return;
    double ang = Math.toRadians(8 + 64 * Math.max(0, Math.min(1, le / 0.56))), dir = Math.max(-1, Math.min(1, (0.5 - lx) / 0.15)), reach = Math.min(3.2, 1 / Math.tan(ang)) * dir;       // how many body heights it reaches along the ground, away from the light
    double sgn = Math.signum(dir); double lim = Math.abs(reach) * hPx; int N = 12, ok = 0;
    for (int i = 1; i <= N; i++) { double gx = wx + sgn * lim * i / N; if (isl.walk(gx, capZ) < lv - 0.5) break; ok = i; }      // it stops where the ground goes under water: shorter there, never over the sea
    double kk = reach * ok / N; if (ok == 0 && lim > 1) return;
    double tip = wx + sgn * Math.abs(kk) * hPx, gy0 = sy(feetH) + 26 * lane(wx), gy1 = sy(isl.walk(tip, capZ)) + 26 * lane(tip), slope = Math.abs(kk) * hPx > 4 ? (gy1 - gy0) / (sx(tip) - sx(wx)) : 0;
    double fade = Math.min(1, v * 1.3) * (1 - 0.35 * Math.min(1, Math.abs(kk) / 3)), dk = 1 - 0.5 * dark();
    fig.accept(new cp.draw.ShadowPainter(ui.rects, x0, y0, kk, 0.28, slope, 10 * dk, 9 * dk, 16 * dk, 150 * fade));
  }
  boolean wasWet; double wakeT, plantT; int stepIdx = -1, liftIdx = -1;
  /** wading: the sea closes over his shins. A veil of the water's colour from the surface down to the soles (it rides the swell, soft at both sides and at the soles) and a foam line where the water meets his legs.
   *  The splashes are not drawn here: wadeFx feeds them into the battle's own water (Splash.piece), which raises real waves, spray, crowns and foam sized and aimed by his speed */
  void wadeWater() {
    if (dpt() > -1.5) return; double x = sx(capX), bot = sy(capH) + 26 * lane(capX) + 4, w = 36, k = Math.min(1, (-dpt() - 1.5) / 8), cw = 3; int n = (int) (2 * w / cw);
    // the submerged part: a haze with soft sides (never a slab), thicker the deeper below the surface, and a bright line where the surface crosses him
    for (int c = 0; c < n; c++) { double x0 = x - w + c * cw, x1 = x0 + cw, xm = (x0 + x1) / 2, e = 1 - Math.abs(xm - x) / w, side = e * e * (3 - 2 * e), top = surfAt(xm);
      if (bot - top < 2) continue; double a = 96 * k * side, fy = Math.min(bot - top, 14);
      for (int j = 0; j < 5; j++) { double y0 = top + (bot - top) * j / 5, y1 = top + (bot - top) * (j + 1) / 5; rect(x0, y0, x1, y1, 40 - 6 * j, 128 - 8 * j, 168 - 6 * j, a * (0.45 + 0.55 * (j + 0.5) / 5)); }
      double t0 = surfAt(x0), t1 = surfAt(x1); fill(new double[][] { { x0, t0 - 1.2 }, { x1, t1 - 1.2 }, { x1, t1 + 1.2 }, { x0, t0 + 1.2 } }, 245, 250, 252, 200 * k * side); }
    // rings spreading from where he stands (the front half only; the back half is hidden behind him), faster when he moves
    double cy = surfAt(x) + 1.5, sp = moving ? (run ? 1.7 : 1.1) : 0.55;
    for (int r = 0; r < 3; r++) { double u = (t * sp + r / 3.0) % 1, rx = 12 + 30 * u, ry = 1.6 + 3.4 * u, al = 170 * (1 - u) * (1 - u) * k, th = 0.9 + 0.8 * (1 - u);
      for (int sgm = 0; sgm < 20; sgm++) { double a0 = Math.PI * sgm / 20, a1 = Math.PI * (sgm + 1) / 20; fill(new double[][] { { x + Math.cos(a0) * rx, cy + Math.sin(a0) * ry }, { x + Math.cos(a1) * rx, cy + Math.sin(a1) * ry }, { x + Math.cos(a1) * (rx + th), cy + Math.sin(a1) * (ry + th * 0.4) }, { x + Math.cos(a0) * (rx + th), cy + Math.sin(a0) * (ry + th * 0.4) } }, 236, 246, 250, al); } }
  }
  /** the sea he stirs: every footfall, every lift of a leg and the shin ploughing through the swell goes into Splash.piece, the same physics as a cannonball or a man overboard: the water columns are kicked (so waves
   *  really spread from him and rock the water he stands in), and the spray, crown, drops and foam lean the way he moves and grow with his speed. Running throws more, higher and farther than walking. */
  void wadeFx(double dt) {
    if (world == null || def == null) return; boolean wet = dpt() < -1.5; double fc = face >= 0 ? 1 : -1, sp = moving ? (run ? 330 : 190) * (1 - 0.42 * snowD()) / Z : 0, depth = Math.min(1, (-dpt() - 1.5) / 14), wx = capX / Z;
    if (wet && !wasWet) { cp.audio.Sfx.play("splash_big", 0.55, 0, 1.1); double ys = world.surfaceY(wx); Splash.piece(world, wx, ys, fc * Math.max(60, sp), 200 + 0.6 * sp, 11, 30, true); }
    siltStep(dt); wasWet = wet; if (!wet) return;
    boolean bed = dpt() < -3; double pw = moving ? sp : 0;
    if (moving) {
      int si = (int) Math.floor(phase / Math.PI), li = (int) Math.floor((phase + Math.PI * 0.5) / Math.PI);
      if (si != stepIdx) { stepIdx = si; cp.audio.Sfx.play("step_splash", 0.3 + 0.3 * depth + (run ? 0.15 : 0), 0, run ? 1.1 : 1); if (bed) kick(capX + fc * ((si & 1) == 0 ? 7 : -3) * Z, run ? 7 : 3, pw); double fx = wx + fc * ((si & 1) == 0 ? 7 : -3); Splash.piece(world, fx, world.surfaceY(fx), fc * sp * 0.9, 110 + 0.7 * sp, 8 + 5 * depth, 24, true); }       // the foot comes down
      if (li != liftIdx) { liftIdx = li; if (bed) kick(capX - fc * ((li & 1) == 0 ? 6 : -2) * Z, run ? 5 : 2, pw); double fx = wx - fc * ((li & 1) == 0 ? 6 : -2); Splash.piece(world, fx, world.surfaceY(fx), -fc * sp * 0.45, -(90 + 0.5 * sp), 7 + 4 * depth, 24, false); }   // the other leaves it, flinging water back
      wakeT -= dt; if (wakeT <= 0) { wakeT = run ? 0.07 : 0.14; double fx = wx + fc * 9; Splash.piece(world, fx, world.surfaceY(fx), fc * sp * 1.2, 40 + 12 * Math.sin(t * 9), 5 + 4 * depth, 30, true); }   // the shin ploughing forward: low, long spray
    } else { stepIdx = liftIdx = -1; }
  }
  void captain0() {
    double x = sx(capX), y = sy(capH) + 26 * lane(capX);
    if (atkT > 0) x += (face >= 0 ? 1 : -1) * 12 * Math.sin(atkT / 0.45 * Math.PI);
    CrewRig.load(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = Crew.CAPTAIN_FIG; lk.main = Weapon.get("arming"); lk.alpha = 255; if (hurtT > 0) lk.flash = 1;
    if (dpt() > -1.5) { final double fx = x, fy = y; castShadow(capX, capH, 66, 52, p -> CaptainSprite.walker(p, fx, fy, Z, face < 0, moving, run, phase, t, blend, 0, lk, null)); }
    if (CaptainSprite.walker(ui.rects, x, y, Z, face < 0, moving, run, phase, t, blend, Math.min(0.05, dtLast), lk, footGround(y))) return;
    if (!rig.init) return; CrewRig.draw(ui.rects, CrewRig.mul(CrewRig.T(x, y - 0.12 * Nav.CREW_PX * Z), CrewRig.S(face * Z, Z)), rig.cur, lk);
  }

  // ---- a building: stone footing, wall, windows, door, roof (with a chimney and smoke), awning, sign and name board
  final java.util.ArrayList<double[]> lamps = new java.util.ArrayList<>(); double darkAt = -99, darkV; public double dark() { if (darkAt != hour) { darkAt = hour; darkV = cp.draw.Lights.dark(hour); } return darkV; }
  double bBase = Double.NaN;      // set while a city building of another layer is drawn in full: the height its floor stands at
  void building(PortDef.Bld b) {
    double g = Double.isNaN(bBase) ? gen.height(b.x) : bBase, x0 = sx(b.x - b.w / 2), x1 = sx(b.x + b.w / 2), cx = (x0 + x1) / 2, base = sy(g), top = base - b.h;
    if (b.type.equals("lighthouse")) { lighthouse(b, g); return; }
    double roofH = b.roofH > 0 ? b.roofH : Math.min(b.w * 0.22, 100), rk = b.roof.contains("L_") ? 0.4 : 0.5;
    if (b.chimney) { double chx = cx + b.w * 0.2; quadTex("port:S_stone_blocks_grey", chx - 12, top - roofH - 8, chx + 12, top - roofH * 0.2, 0.4, chx, top, 190, 180, 170, 255); stripR(chx - 15, top - roofH - 12, chx + 15, top - roofH - 5, ROCK, 150, 142, 134, 0);
      for (int s = 0; s < 3; s++) { double u = (t * 0.35 + s / 3.0) % 1; disc(chx + Math.sin(u * 6 + s) * 6 + u * 22, top - roofH - 14 - u * 60, 6 + u * 12, 220, 220, 220, 90 * (1 - u)); } }
    quadTex("port:" + b.wall, x0, top, x1, base, 0.62, x0, top, 236, 232, 226, 255);
    if (b.worn) { rect(x0, top, x1, base, 18, 14, 10, 120); for (int k = 0; k < (int) (b.w / 38); k++) { double sx = x0 + 12 + ((k * 37 + (int) b.x) % 100) / 100.0 * (b.w - 24), sl = 40 + ((k * 53 + (int) b.x) % 90); for (int q = 0; q < 6; q++) rect(sx, top + 6 + sl * q / 6, sx + 5, top + 6 + sl * (q + 1) / 6, 10, 8, 6, 46 * (1 - q / 6.0)); } rect(x0, base - 46, x1, base, 14, 12, 8, 60); }
    rect(x0, top, x0 + 7, base, 0, 0, 0, 44); rect(x1 - 7, top, x1, base, 0, 0, 0, 30); rect(x0, base - 30, x1, base, 0, 0, 0, 26);
    quadTex("port:S_stone_blocks_grey", x0 - 4, base - 10, x1 + 4, base + 2, 0.55, x0, base, 190, 184, 176, 255); rect(x0 - 4, base - 10, x1 + 4, base - 7, 255, 255, 255, 40);
    for (int c = 0; c < 2; c++) stripR(c == 0 ? x0 : x1 - 2.5, top + 8, c == 0 ? x0 + 2.5 : x1, base, "N_ashlar_light", 205, 196, 186, 0);                                                         // corner quoins
    // storeys: a floor is about 125 px (the captain is 100 px), each with its row of windows; the stone string course is the floor slab between two floors
    int floors = b.floors > 0 ? b.floors : Math.max(1, (int) Math.round((b.h - 30) / 125.0)); double fh = (b.h - 30) / floors, dh = Math.min(140, fh * 0.9), dx = x0 + b.w * b.door, winH = Math.min(76, fh * 0.52);
    int cols = Math.max(2, (int) Math.floor((b.w - 60) / 135.0)); double colW = (b.w - 60) / cols;
    for (int f = 0; f < floors; f++) { double fy = base - f * fh, wy = fy - fh * 0.24;
      for (int c = 0; c < cols; c++) { double wx = x0 + 30 + (c + 0.5) * colW; if (f == 0 && Math.abs(wx - dx) < 80) continue;
        houseWin(wx, wy, winH * 1.15, 1, 0, b.worn ? -1 : Math.max(0, java.util.Arrays.asList(WALLK).indexOf(b.wall))); if (dark() > 0.15) lamps.add(new double[] { wx, wy - winH * 0.5 }); } }
    for (int f = 1; f < floors; f++) { double fy = base - f * fh; quadTex("port:S_stone_blocks_grey", x0 - 4, fy - 7, x1 + 4, fy + 6, 0.5, x0, fy, 215, 205, 192, 255); rect(x0 - 4, fy + 6, x1 + 4, fy + 11, 0, 0, 0, 60); rect(x0 - 4, fy - 7, x1 + 4, fy - 5, 255, 255, 255, 60); rect(x0 - 4, fy - 12, x1 + 4, fy - 7, 0, 0, 0, 22); }
    if (floors > 1 && !b.worn && b.label == null && !PortLayout.industrial(b.type) && Art.tex("port:N_baluster") != null) { double by = base - fh; quadTex("port:N_ashlar_light", dx - 76, by - 2, dx + 76, by + 8, 0.5, dx, by, 215, 205, 192, 255); pic("N_baluster", dx, by - 1, 50, false, 1, 255); }   // a balcony over the door
    quadTex("port:S_stone_blocks_grey", x0 - 7, top - 2, x1 + 7, top + 11, 0.5, x0, top, 215, 205, 192, 255); rect(x0 - 7, top + 11, x1 + 7, top + 16, 0, 0, 0, 55);   // cornice under the roof
    // door
    if (b.worn) { double wdh = fh - 14; roughDoor(dx, base + 1, PortLayout.industrial(b.type) ? Math.min(104, wdh * 0.85) : wdh * 0.5, wdh, 1, 0, PortLayout.industrial(b.type)); }
    else if (PortLayout.industrial(b.type)) pic("P_door_double", dx, base + 1, dh, false, 1, 255);      // shipyards, warehouses, workshops: the big double doors
    else pic("P_door_arched", dx, base + 1, Math.min(125, fh * 1.05), false, 1, 255);                  // houses, shops, taverns: a normal door
    if (b.awning) { double ay = base - dh - 10; fill(new double[][] { { dx - 70, ay }, { dx + 70, ay }, { dx + 82, ay + 34 }, { dx - 82, ay + 34 } }, 0, 0, 0, 0); if (Art.tex("port:L_awning_striped_blue") != null) ui.rects.tex(new double[][] { { dx - 70, ay }, { dx + 70, ay }, { dx + 82, ay + 34 }, { dx - 82, ay + 34 } }, "port:L_awning_striped_blue", 255, 255, 255, 255, new double[] { 0.4, 0, 0, 0.4, dx - 82, ay }); rect(dx - 82, ay + 32, dx + 82, ay + 36, 0, 0, 0, 70); }
    // roof
    double[][] R = { { x0 - 18, top + 6 }, { cx, top - roofH }, { x1 + 18, top + 6 } };
    if (Art.tex("port:" + b.roof) != null) ui.rects.tex(R, "port:" + b.roof, 236, 228, 222, 255, new double[] { rk, 0, 0, rk, x0, top }); else fill(R, 150, 70, 50, 255);
    fill(new double[][] { { cx, top - roofH }, { x1 + 18, top + 6 }, { x1 - 30, top + 6 } }, 0, 0, 0, 30);
    roofTrim(x0 - 18, x1 + 18, top + 6, cx, top - roofH, 2, b.roof, 120, 108, 100, 0); stripR(x0 - 18, top + 6, x1 + 18, top + 8, b.roof, 130, 118, 110, 0); rect(x0 - 18, top + 10, x1 + 18, top + 13, 0, 0, 0, 60);
    if (b.type.equals("shipyard")) stocks(b, x1, base);
    if (b.sign) pic("P_hanging_sign", x1 - 16, base - b.h * 0.42 + 60, 58, false, 1, 255);
    if (b.label != null) { double fs = 15, bw = Ui.textWidth(b.label, fs) + 24, by = base - dh - 34 - (b.awning ? 26 : 0); rect(dx - bw / 2 - 2, by - 2, dx + bw / 2 + 2, by + 22, 30, 20, 14, 255); wood(dx - bw / 2, by, dx + bw / 2, by + 20, false, 1.1); rect(dx - bw / 2, by, dx + bw / 2, by + 3, 255, 255, 255, 40); ui.text(dx, by + 3, fs, b.label, GOLD, true); }
  }
  /** a hull on the stocks beside the shipyard */
  void stocks(PortDef.Bld b, double x1, double base) {
    double sx = x1 + 30, len = 170; if (sx > W + 300) return; wood(sx, base - 8, sx + len, base - 3, false, 0.8);
    for (int r = 0; r <= 6; r++) { double u = r / 6.0, rx = sx + 12 + u * (len - 24), hgt = 20 + 40 * Math.sin(u * Math.PI) ; woodBar(rx, base - 8, rx - (u - 0.5) * 12, base - 8 - hgt, 5, 1.0); }
    woodBar(sx, base - 8, sx + len, base - 8, 5, 0.95); for (double px : new double[] { sx + 8, sx + len - 8 }) woodBar(px, base - 3, px, base + 8, 5, 0.75);
  }
  void lighthouse(PortDef.Bld b, double g) {
    double cx = sx(b.x), base = sy(g), hgt = b.h, w0 = b.w / 2, w1 = b.w / 2 * 0.62; if (cx < -200 || cx > W + 200) return;
    double[][] P = { { cx - w0 - 6, base + 70 }, { cx + w0 + 6, base + 70 }, { cx + w1, base - hgt }, { cx - w1, base - hgt } };
    ui.rects.tex(P, "port:" + b.wall, 235, 230, 224, 255, new double[] { 0.55, 0, 0, 0.55, cx - w0, base - hgt }); if (Art.tex("port:" + b.wall) == null) fill(P, 220, 214, 200, 255);
    for (int s = 0; s < 3; s++) { double u0 = 0.18 + s * 0.28, u1 = u0 + 0.12, a0 = w0 + (w1 - w0) * u0, a1 = w0 + (w1 - w0) * u1; fill(new double[][] { { cx - a0, base - hgt * u0 }, { cx + a0, base - hgt * u0 }, { cx + a1, base - hgt * u1 }, { cx - a1, base - hgt * u1 } }, 168, 52, 44, 235); }
    rect(cx - w1 - 8, base - hgt - 6, cx + w1 + 8, base - hgt + 2, 70, 56, 46, 255);
    rect(cx - w1 + 2, base - hgt - 40, cx + w1 - 2, base - hgt - 6, 255, 226, 140, 255); double pulse = 0.5 + 0.5 * Math.sin(t * 2); disc(cx, base - hgt - 23, 46, 255, 226, 140, 40 + 50 * pulse);
    fill(new double[][] { { cx - w1 - 6, base - hgt - 40 }, { cx, base - hgt - 70 }, { cx + w1 + 6, base - hgt - 40 } }, 62, 46, 40, 255); rect(cx - 3, base - hgt - 40, cx + 3, base - hgt - 6, 70, 56, 46, 255);
  }

  // ------------------------------------------------------------------ the gray village's men
  public static final class Thug { public double x, hp = 34, cd = 0.7, dead, hitT, phase, wind, blockT, hold, bold = 1, guardCd; public int fig, wpn; public CrewRig.Look dress; boolean left, flee, swung; final Object[] blend = new Object[1]; }
  final java.util.Random rnd = new java.util.Random(); public final java.util.ArrayList<Thug> thugs = new java.util.ArrayList<>(); public double capHp = 100, atkT, hurtT, msgT; public String msg = ""; public boolean ambushDone, spawned;
  boolean inGray(double x) { return !Double.isNaN(isl.grayX0) && x >= isl.grayX0 && x <= isl.grayX1; }
  /** the carried pieces tempt the men of the gray village: they come at you; F strikes (the arming sword); beat them off and keep the pieces, lose and they take them */
  /** per weapon: reach, windup, cooldown, damage min, damage spread, speed (bill: long and slow; sabre: even; dirk: short and quick) */
  static final double[][] TW = { { 62, 0.48, 1.25, 11, 5, 98 }, { 52, 0.36, 0.95, 8, 4, 108 }, { 36, 0.22, 0.6, 5, 3, 128 } };
  public void ambushStep(double dt, boolean strike) { ambushStep(dt, strike, false); }
  /** the captain's guard: hold Q to block. It drains while held and with every blow it takes; at zero the guard breaks and he is open for a moment. It refills only when he lowers it. */
  public double guard = 1, guardBreak, guardRest, capPush, raiseCd, raiseUp; public boolean blocking;
  static final double GUARD_DRAIN = 0.4, GUARD_REFILL = 0.35, BREAK_TIME = 1.0, RAISE_COST = 0.1, RAISE_TIME = 0.22, LOWER_CD = 0.45;
  public void ambushStep(double dt, boolean strike, boolean blockKey) { ambushStep(dt, strike, blockKey, false); }
  /** a riposte window after a perfect parry: the next blow lands for more and cannot be guarded */
  public double riposte;
  public void ambushStep(double dt, boolean strike, boolean blockKey, boolean thrustKey) {
    riposte = Math.max(0, riposte - dt); if (thrustKey) strike = true;
    guardBreak = Math.max(0, guardBreak - dt); guardRest = Math.max(0, guardRest - dt);
    boolean was = blocking; raiseCd = Math.max(0, raiseCd - dt);
    boolean up = blockKey && guardBreak <= 0 && guard > 0 && atkT <= 0 && !thugs.isEmpty();
    if (up && !was && raiseCd > 0) up = false;                                                        // lowered just now: he cannot snap it back up
    if (up && !was) { guard = Math.max(0, guard - RAISE_COST); raiseUp = RAISE_TIME; }                  // raising it costs wind, and it takes a moment to be set
    if (!up && was) raiseCd = LOWER_CD;
    raiseUp = Math.max(0, raiseUp - dt);
    blocking = up;
    if (blocking) { guard -= GUARD_DRAIN * dt; guardRest = 0.5; if (guard <= 0) { guard = 0; blocking = false; guardBreak = BREAK_TIME; hurtT = 0.2; msg = "Your guard broke!"; msgT = 1.2; } }
    else if (guardRest <= 0 && guard < 1) guard = Math.min(1, guard + GUARD_REFILL * dt);
    if (Math.abs(capPush) > 1) { capX += capPush * dt; capPush *= Math.pow(0.002, dt); } else capPush = 0;
    if (guardBreak > 0 || blocking) strike = false;                                                       // no swinging from behind the guard, nor while stunned
    if (isl == null) return; atkT = Math.max(0, atkT - dt); hurtT = Math.max(0, hurtT - dt); msgT = Math.max(0, msgT - dt);
    if (!Double.isNaN(isl.grayX0) && (capX < isl.grayX0 - 700 || capX > isl.grayX1 + 700)) { if (thugs.isEmpty()) { ambushDone = false; spawned = false; } }
    if (capHp < 100 && thugs.isEmpty()) capHp = Math.min(100, capHp + 6 * dt);
    boolean tempt = cp.Carry.value() >= cp.Carry.TEMPT;
    if (tempt && inGray(capX) && thugs.isEmpty() && !ambushDone) {
      for (int k = 0; k < 3; k++) { Thug th = new Thug(); th.x = capX + (k % 2 == 0 ? 1 : -1) * (360 + k * 110); { int n = CrewRig.count(), f; do f = rnd.nextInt(n); while (n > 1 && f == Crew.CAPTAIN_FIG); th.fig = f; th.wpn = rnd.nextInt(3); } th.left = th.x > capX; thugs.add(th); }
      spawned = true; msg = "Men step out of the doorways. They saw what you carry.  F  strike   Q  guard (tap in time to parry)   G  thrust"; msgT = 6;
    }
    if (strike && atkT <= 0 && capHp > 0) { cp.audio.Sfx.play("swing", 0.5, 0, thrustKey ? 1.2 : 1);
      boolean thrust = thrustKey; atkT = thrust ? 0.55 : 0.45; double reachC = thrust ? 108 : 85, dmgBase = thrust ? 15 : 22; Thug best = null; for (Thug th : thugs) if (th.dead <= 0 && !th.flee) { double d = (th.x - capX) * (face >= 0 ? 1 : -1); if (d > (thrust ? 0 : -20) && d < reachC && (best == null || d < (best.x - capX) * (face >= 0 ? 1 : -1))) best = th; }
      if (best != null) {
        double dmg = dmgBase + (thrust ? 5 : 8) * Math.random(); String tag = null;
        if (riposte > 0) { dmg *= 1.6; riposte = 0; tag = "Riposte!"; best.blockT = 0; best.guardCd = 9; }
        else if (best.wind > 0) { dmg *= 1.25; tag = "Stop-hit!"; }                                       // struck in the time of his swing: the swing is lost
        else if (best.swung && best.cd > 0.3) { dmg *= 1.2; tag = "Caught him recovering"; }
        if (tag != null) { msg = tag; msgT = 0.9; }
        if (tag == null && best.blockT <= 0 && best.guardCd <= 0 && Math.random() < 0.35) { best.blockT = 0.3; best.guardCd = 1.4; dmg *= 0.2; best.x += (face >= 0 ? 1 : -1) * 10; }   // he guards: little harm, no stagger
        else { best.hitT = 0.25; best.wind = 0; best.swung = false; best.x += (face >= 0 ? 1 : -1) * 28; best.cd = Math.max(best.cd, 0.45); }          // a clean hit breaks his swing
        cp.audio.Sfx.play(tag != null || best.blockT > 0 ? "clash" : "hit", 0.65, 0, 1); best.hp -= dmg; if (best.hp <= 0) { best.dead = 0.001; cp.audio.Sfx.play("thud", 0.5, 0, 0.9); }
        else if (best.hp < 12 && Math.random() < 0.6 * best.bold) best.flee = true;                                                                    // hurt badly: he loses his nerve
      } else folkStrike(dmgBase, reachC, thrust);
    }
    folkStep(dt); portSound(dt);
    for (int i = thugs.size() - 1; i >= 0; i--) {
      Thug th = thugs.get(i); th.hitT = Math.max(0, th.hitT - dt); th.cd -= dt;
      if (th.dead > 0) { th.dead += dt; if (th.dead > 0.9) thugs.remove(i); continue; }
      if (th.flee) { th.x += (th.left ? 1 : -1) * 150 * dt; th.phase += dt * 9; if (Math.abs(th.x - capX) > 1400) thugs.remove(i); continue; }
      double[] w = TW[th.wpn]; double d = capX - th.x, ad = Math.abs(d); th.left = d < 0; th.blockT = Math.max(0, th.blockT - dt); th.guardCd = Math.max(0, th.guardCd - dt);
      if (th.hitT > 0) continue;                                                                            // staggered
      // nerve: a mate down shakes him
      int down = 0, alive = 0; for (Thug o : thugs) { if (o.dead > 0) down++; else if (!o.flee) alive++; }
      if (down >= 2 && alive <= 1 && th.hp < 26 && Math.random() < 0.3 * dt * 4 * th.bold) { th.flee = true; continue; }
      if (th.wind > 0) {                                                                                    // the swing: a telegraphed windup, he cannot move
        th.wind -= dt;
        if (th.wind <= 0 && capHp > 0) { if (ad <= w[0] + 10) {
          double dmg = w[3] + w[4] * Math.random(), dir = Math.signum(capX - th.x); cp.audio.Sfx.play(blocking ? "clash" : "hit", 0.6, Math.max(-1, Math.min(1, (th.x - capX) / 400)), 1);
          if (blocking && raiseUp > 0 && Math.signum(th.x - capX) == (face >= 0 ? 1 : -1)) {                // a parry in time: no harm, his blade is beaten aside and he is open
            th.hitT = 0.75; th.cd = 1.0; th.x -= dir * 16; riposte = 0.9; guard = Math.min(1, guard + 0.1); msg = "Parried!  strike now"; msgT = 0.9;
          } else if (blocking && Math.signum(th.x - capX) == (face >= 0 ? 1 : -1)) {                              // met by the guard: little harm, he is shoved back, the guard wears down (heavy blades wear it more)
            capHp -= dmg * 0.15; capPush = dir * (th.wpn == 0 ? 170 : 110); th.x -= dir * 8; th.hitT = 0.18; guard -= 0.12 + (th.wpn == 0 ? 0.2 : 0.08);
            if (guard <= 0) { guard = 0; blocking = false; guardBreak = BREAK_TIME; msg = "Your guard broke!"; msgT = 1.2; }
          } else { capHp -= dmg; hurtT = 0.3; capPush = dir * 50; } } th.cd = w[2] * (0.8 + 0.5 * Math.random()); th.swung = true; if (Math.random() < 0.5) th.hold = 0.45; }
        continue;
      }
      // who else is on his side and closer: he waits and circles instead of stacking on the same spot
      boolean crowded = false; for (Thug o : thugs) if (o != th && o.dead <= 0 && !o.flee && Math.signum(capX - o.x) == Math.signum(d) && Math.abs(capX - o.x) < ad + 4 && Math.abs(o.x - th.x) < 44) crowded = true;
      double want = w[0] - 6;
      if (th.hold > 0) { th.hold -= dt; if (ad < want + 30) { th.x -= Math.signum(d) * 90 * dt; th.phase += dt * 8; } continue; }   // hit and withdraw: he steps out of measure after his blow
      if (crowded) { if (ad < want + 40) th.x -= Math.signum(d) * 40 * dt; th.phase += dt * 5; continue; }
      if (ad > want) { double sp = ad > 250 ? 150 : w[5]; th.x += Math.signum(d) * sp * dt; th.phase += dt * 9; }
      else if (th.cd <= 0 && capHp > 0) { th.wind = w[1]; th.swung = false; cp.audio.Sfx.play("swing", 0.4, Math.max(-1, Math.min(1, (th.x - capX) / 400)), 0.95); }
      else if (ad < want - 14) { th.x -= Math.signum(d) * 55 * dt; th.phase += dt * 6; }                   // too close for his weapon: back off a step
    }
    if (spawned && capHp <= 0 && cp.Carry.count() > 0) {
      msg = "They beat you down and took everything you carried."; msgT = 7; cp.Carry.clear(); capHp = 35; ambushDone = true; for (Thug th : thugs) if (th.dead <= 0) th.flee = true;
    } else if (capHp <= 0) {
      msg = "You are beaten senseless. They let you stagger away."; msgT = 6; capHp = 35; for (Thug th : thugs) if (th.dead <= 0) th.flee = true;
    } else if (spawned && !ambushDone) {
      boolean any = false; for (Thug th : thugs) if (th.dead <= 0) any = true;
      if (!any) { ambushDone = true; msg = "You beat them off. Get the pieces to your ship."; msgT = 6; }
    }
  }
  void thugs() {
    CrewRig.load(); for (Thug th : thugs) {
      double x = sx(th.x), y = sy(isl.walk(th.x, capZ)) + 26 * lane(th.x), a = th.dead > 0 ? 255 * Math.max(0, 1 - th.dead / 0.9) : 255;
      CrewRig.Look lk = new CrewRig.Look(); lk.fig = th.fig; lk.main = Weapon.get(new String[] { "boarding_bill", "sabre", "dirk" }[th.wpn]); if (lk.main == null) lk.main = Weapon.get("dirk"); if (th.wpn == 2) lk.off = Weapon.get("dirk"); lk.tr = 150; lk.tg = 135; lk.tb = 130; if (th.dress != null) { dressOn(lk, th.dress); lk.fig = th.fig; } lk.alpha = a; if (th.hitT > 0) lk.flash = 1; final double fx = th.x;
      final boolean mv = !th.flee && th.dead <= 0 && th.cd < 0.5 ? Math.abs(capX - th.x) > 52 : th.flee; final double sxx = x, syy = y; final CrewRig.Look lk2 = lk;
      if (th.dead < 0.6) castShadow(th.x, isl.walk(th.x, capZ), 66, 48, p -> CaptainSprite.walker(p, sxx, syy, Z, th.left, mv, th.flee, th.phase, t, th.blend, 0, lk2, null));
      CaptainSprite.walker(ui.rects, x, y, Z, th.left, !th.flee && th.dead <= 0 && th.cd < 0.5 ? Math.abs(capX - th.x) > 52 : th.flee, th.flee, th.phase, t, th.blend, Math.min(0.05, dtLast), lk, xf -> 0);
    }
  }
  // ------------------------------------------------------------------ townsfolk and villagers
  /** a person of the town: lives at a door, potters about near it by day, goes indoors at night. Strike one and he may run, or pull a knife (luck, and his nerve). */
  public static final class Folk { public double x, home, tx, wait, phase, hp = 40, hitT, dead, fleeT, presence = 1, bold; public int fig; public boolean left, gone; public long id, key; public int sFoot = -9; public boolean doorOn, moving; public double doorA, hold, wake = -1, doorH = 120, doorBase; public cp.port.Island.B bld; public CrewRig.Look look = new CrewRig.Look(); final Object[] blend = new Object[1]; }
  public final java.util.ArrayList<Folk> folk = new java.util.ArrayList<>(); public final java.util.HashSet<Long> folkGone = new java.util.HashSet<>(); cp.port.Island folkIsl; public int folkZ = -9;
  static final double[][] TINTS = { { 255, 255, 255 }, { 255, 238, 215 }, { 222, 236, 255 }, { 232, 255, 226 }, { 214, 200, 186 }, { 255, 218, 214 }, { 246, 246, 232 }, { 196, 206, 214 } };
  static final double[][] CLOTH = { { 205, 190, 165 }, { 160, 130, 95 }, { 120, 140, 110 }, { 150, 80, 70 }, { 90, 110, 150 }, { 190, 165, 90 }, { 215, 210, 200 }, { 110, 90, 80 } };
  static final double[][] HATS = { { 92, 66, 44 }, { 58, 52, 50 }, { 128, 92, 56 }, { 74, 82, 70 }, { 112, 40, 36 } };
  static final double[][] TROU = { { 120, 100, 80 }, { 90, 85, 80 }, { 140, 125, 100 }, { 70, 75, 95 }, { 110, 95, 70 } };
  static final double[][] HAIRC = { { 96, 68, 44 }, { 66, 48, 34 }, { 128, 92, 54 }, { 158, 156, 150 }, { 196, 194, 188 }, { 142, 74, 40 } };
  /** a villager's dress, from a hash: the gray village wears straw and rags, the town caps, felt and cleaner cloth */
  void dressUp(Folk f, boolean village) {
    long h = f.id; CrewRig.Look lk = f.look; lk.fig = f.fig; double r;
    r = PortGen.hash(h, 11); lk.shirt = CLOTH[(int) (r * CLOTH.length)].clone(); if (village) for (int i = 0; i < 3; i++) lk.shirt[i] *= 0.8;
    r = PortGen.hash(h, 12); lk.pants = TROU[(int) (r * TROU.length)].clone();
    r = PortGen.hash(h, 13); lk.hat = village ? (r < 0.5 ? 1 : r < 0.62 ? 3 : r < 0.74 ? 5 : r < 0.84 ? 2 : 0) : (r < 0.24 ? 2 : r < 0.42 ? 4 : r < 0.54 ? 1 : r < 0.64 ? 3 : r < 0.72 ? 5 : 0); lk.hatDeco = PortGen.hash(h, 19) < 0.4 ? 1 : 0;
    r = PortGen.hash(h, 14); lk.hatC = lk.hat == 1 ? new double[] { 214 - 28 * r, 182 - 24 * r, 104 - 10 * r } : lk.hat == 4 ? HATS[(int) (r * HATS.length)].clone() : CLOTH[(int) (PortGen.hash(h, 15) * CLOTH.length)].clone();
    r = PortGen.hash(h, 16); lk.beard = f.fig == 14 ? 3 : r < 0.3 ? 0 : r < 0.48 ? 1 : r < 0.68 ? 2 : r < 0.84 ? 4 : 3; lk.beardC = HAIRC[(int) (PortGen.hash(h, 17) * HAIRC.length)].clone();
    double[] tn = TINTS[(int) (PortGen.hash(h, 20) * TINTS.length)]; lk.tr = tn[0]; lk.tg = tn[1]; lk.tb = tn[2]; lk.bulk = 0.93 + 0.12 * PortGen.hash(h, 21); lk.charId = f.fig;
    f.bold = 0.08 + 0.5 * PortGen.hash(h, 18);
  }
  /** copies the dress onto a figure's look */
  static void dressOn(CrewRig.Look to, CrewRig.Look d) { to.charId = d.charId; to.hat = d.hat; to.hatDeco = d.hatDeco; to.beard = d.beard; to.hatC = d.hatC; to.beardC = d.beardC; to.tr = d.tr; to.tg = d.tg; to.tb = d.tb; to.bulk = d.bulk; }
  final java.util.HashSet<Long> folkSeen = new java.util.HashSet<>(); double folkTop;
  /** people live at the doors near the captain only (a layer has hundreds of houses): they appear as he comes within range and are dropped when he is far away */
  void folkSpawn() {
    folkIsl = isl; folkZ = capZ; folk.clear(); folkSeen.clear(); folkTop = 0;
  }
  void folkTopUp() {
    if (isl == null || capZ == isl.hz) return; java.util.List<cp.port.Island.B> bs = isl.city(capZ); long seed = def.id.hashCode() * 31L + capZ;
    for (int i = 0; i < bs.size(); i++) { cp.port.Island.B b = bs.get(i); if (b.kind > 2 || Math.abs(b.x - capX) > 1800) continue; long key = seed * 1000 + i; if (!folkSeen.add(key)) continue;
      double r = PortGen.hash(seed, i * 7 + 1); int n = r < 0.3 ? 0 : r < 0.8 ? 1 : 2; if (b.kind == 2) n = Math.min(n, 1);
      for (int k = 0; k < n; k++) { long id = key * 4 + k; if (folkGone.contains(id)) continue;
        Folk f = new Folk(); f.id = id; f.home = b.x + b.w * (0.3 + 0.4 * ((b.x * 0.013) % 1)); f.bld = b; f.doorBase = Math.max(isl.height(b.x, capZ), isl.height(b.x + b.w, capZ)) - 1; { int fl = b.floors > 0 ? b.floors : Math.max(1, (int) Math.round((b.h - 30) / 125.0)); f.doorH = Math.min(125, (b.h - 30) / fl * 1.05); } f.wake = PortGen.hash(id, 9) * 45; f.x = f.home + (PortGen.hash(id, 4) - 0.5) * 240; f.tx = f.x; f.wait = PortGen.hash(id, 5) * 4;
        f.fig = (int) (PortGen.hash(id, 6) * 7); f.left = PortGen.hash(id, 7) < 0.5; dressUp(f, b.gray); f.key = key; f.presence = folkNight() ? 0 : 1; if (!folkDry(f.x, isl.walk(f.home, capZ))) f.x = f.tx = f.home; folk.add(f); } }
    for (int i = folk.size() - 1; i >= 0; i--) { Folk f = folk.get(i); if (Math.abs(f.x - capX) > 3200) { folkSeen.remove(f.key); folk.remove(i); } }
  }
  final java.util.IdentityHashMap<cp.port.Island.B, double[]> doorOpen = new java.util.IdentityHashMap<>();
  /** an opened door over the closed one: a dark doorway (warm if lit inside at night) and the leaf swung back on its left hinge */
  void doorOverlay(cp.port.Island.B b, double g) {
    double[] d = doorOpen.get(b); if (d == null || d[0] < 0.02) return; double a = d[0], dx = sx(d[1]), base = sy(g) + 1, h = d[2], w = h * 0.5, dk = dark(), c = 0.5 * w;
    double[][] ap = { { dx - c, base }, { dx - c, base - h * 0.78 }, { dx - w * 0.35, base - h * 0.94 }, { dx, base - h }, { dx + w * 0.35, base - h * 0.94 }, { dx + c, base - h * 0.78 }, { dx + c, base } };
    ui.rects.fill(ap, 22, 15, 11, 250 * Math.min(1, a * 1.5)); double[][] lit = new double[ap.length][]; for (int i = 0; i < ap.length; i++) lit[i] = new double[] { dx + (ap[i][0] - dx) * 0.8, base + (ap[i][1] - base) * 0.9 }; ui.rects.fill(lit, 255, 178, 96, (50 + 120 * dk) * a);
    double lw = w * 0.38 * a; ui.rects.fill(new double[][] { { dx - c, base }, { dx - c + lw, base - 3 * a }, { dx - c + lw, base - h * 0.8 - 4 * a }, { dx - c, base - h * 0.78 } }, 96, 64, 40, 255 * Math.min(1, a * 1.5));
  }
  boolean folkNight() { return hour >= 20.5 || hour < 5.5; }
  boolean folkDry(double x, double fromH) { double h = isl.walk(x, capZ); return h > lvl() + 3 && Math.abs(h - fromH) < 14; }
  // ---- sound: the sea, wind, rain, the town murmur, gulls, footsteps, doors (all read from what the scene shows; nothing here touches the simulation)
  double gullT = 5; int sFoot = -9;
  /** the player's ship carries a bell (set on arrival): without one nobody rings the watch */
  public boolean shipBell;
  double bellHalf = -1;
  /** the ship's bell: one to eight strikes at each half hour, in pairs, eight ending each four-hour watch, with the dog watches split */
  static int bellCount(double x) { return cp.ShipBell.count(x); }
  static int bellCountOld(double x) { if (x >= 16.4 && x <= 18.1) return (int) Math.round((x - 16) * 2); if (x >= 18.4 && x <= 19.6) return (int) Math.round((x - 18) * 2); if (Math.abs(x - 20) < 0.01) return 8; double y = ((x - 0.25) % 4 + 4) % 4; return (int) Math.floor(y * 2) + 1; }
  void portSound(double dt) {
    if (def == null || isl == null) return; cp.audio.Sfx.start();
    double h = capH - lvl(), sea = Math.max(0, Math.min(1, 1 - h / 160)); int back = Math.max(0, capZ - isl.hz);
    { double half = Math.floor(hour * 2) / 2; if (bellHalf >= 0 && half != bellHalf) { double d = Math.abs(half - bellHalf); if ((d < 0.6 || d > 23.4) && sea > 0.2 && shipBell) cp.audio.Sfx.play("bell_watch" + bellCount(half <= 0 ? 24 : half), 0.35 * Math.max(0.3, sea), 0, 1); } bellHalf = half; }
    cp.audio.Sfx.ambient("waves", (0.10 + 0.55 * sea) * Math.max(0.35, 1 - 0.03 * back));
    double storm = scene.weather != null ? scene.weather.darkness() : 0, rain = scene.weather != null ? scene.weather.rain() : 0;
    cp.audio.Sfx.ambient("wind", 0.10 + 0.28 * storm + 0.12 * (1 - sea)); cp.audio.Sfx.ambient("rain", Math.min(1, rain * 1.3) * 0.7);
    double crowd = 0; for (Folk f : folk) if (f.presence > 0.5) crowd += Math.max(0, 1 - Math.abs(f.x - capX) / 700);
    cp.audio.Sfx.ambient("murmur", Math.min(0.5, 0.05 * crowd + (capZ == isl.hz ? 0.2 * lane(capX) : 0)) * (folkNight() ? 0.3 : 1));
    if ((gullT -= dt * (folkNight() ? 0.25 : 1)) <= 0) { gullT = 8 + 14 * Math.random(); if (sea > 0.2) cp.audio.Sfx.play("gull", 0.12 + 0.2 * sea, Math.random() * 1.6 - 0.8, 0.9 + 0.3 * Math.random()); }
    int fi = (int) Math.floor(phase / Math.PI); if (moving && fi != sFoot) { sFoot = fi; if (dpt() > -1.5 && Math.abs(capVy) < 1) cp.audio.Sfx.play(lane(capX) > 0.5 ? "step_cobble" : "step_dirt", run ? 0.5 : 0.32, 0, run ? 1.12 : 1); } if (!moving) sFoot = -9;
    for (Folk f : folk) { double dx = f.x - capX, v = cp.audio.Sfx.near(dx, 600);
      int k = (int) Math.floor(f.phase / Math.PI); if (f.moving && k != f.sFoot && v > 0.05 && f.presence > 0.5) { f.sFoot = k; cp.audio.Sfx.play(lane(f.x) > 0.5 ? "step_cobble" : "step_dirt", 0.2 * v, cp.audio.Sfx.pan(dx, 600), 1); } if (!f.moving) f.sFoot = -9;
      if (f.doorA > 0.3 && !f.doorOn) { f.doorOn = true; double d2 = cp.audio.Sfx.near(dx, 900); if (d2 > 0.02) cp.audio.Sfx.play("door_open", 0.4 * d2, cp.audio.Sfx.pan(dx, 900), 1); } else if (f.doorA < 0.04 && f.doorOn) { f.doorOn = false; double d2 = cp.audio.Sfx.near(dx, 900); if (d2 > 0.02) cp.audio.Sfx.play("door_close", 0.4 * d2, cp.audio.Sfx.pan(dx, 900), 1); } }
  }
  void folkStep(double dt) {
    if (isl == null || def == null) return; if (folkIsl != isl || folkZ != capZ) { if (folkIsl != isl) folkGone.clear(); folkSpawn(); }
    if ((folkTop -= dt) <= 0) { folkTop = 1; folkTopUp(); }
    boolean nt = folkNight(); if (nt) for (Folk q : folk) if (q.wake < 0) q.wake = 5 + 40 * Math.random();
    doorOpen.clear(); for (Folk q : folk) if (q.doorA > 0.02 && q.bld != null) { double[] cur = doorOpen.get(q.bld); if (cur == null || cur[0] < q.doorA) doorOpen.put(q.bld, new double[] { q.doorA, q.home, q.doorH }); }
    for (int i = folk.size() - 1; i >= 0; i--) {
      Folk f = folk.get(i); f.hitT = Math.max(0, f.hitT - dt);
      if (f.dead > 0) { f.dead += dt; if (f.dead > 0.9) folk.remove(i); continue; }
      if (f.hitT > 0) continue;
      double sp = 0, dir = 0; boolean home = Math.abs(f.x - f.home) <= 6; f.moving = false;
      if (f.fleeT > 0) { f.fleeT -= dt; dir = Math.signum(f.x - capX); if (dir == 0) dir = 1; sp = 130; f.presence = Math.min(1, f.presence + dt); f.hold = 0; }
      else if (nt) {
        if (!home) { dir = Math.signum(f.home - f.x); sp = 55; f.presence = Math.min(1, f.presence + dt); f.hold = 0; }
        else if (f.presence > 0) { f.hold += dt; if (f.hold > 0.55) f.presence = Math.max(0, f.presence - dt * 1.1); }      // at his door: it swings open, he steps in, it closes
      } else {
        if (f.presence <= 0 && f.wake >= 0) { f.wake -= dt; if (f.wake < 0) f.hold = 0.01; }                                  // in the morning they come out one by one
        if (f.hold > 0 || f.presence > 0) { f.hold += dt; if (f.doorA > 0.8 || f.presence > 0) f.presence = Math.min(1, f.presence + dt * 1.1); if (f.presence >= 1) f.hold = 0; }
        if (f.presence >= 1) {
          if (f.wait > 0) f.wait -= dt;
          else if (Math.abs(f.tx - f.x) < 4) { f.wait = 2 + 6 * Math.random(); f.tx = f.home + (Math.random() - 0.5) * 520; }
          else { dir = Math.signum(f.tx - f.x); sp = 45; }
        }
      }
      f.doorA += ((f.presence > 0.02 && f.presence < 0.98 || f.hold > 0 && f.hold < 3 && home ? 1 : 0) - f.doorA) * Math.min(1, dt * 7);
      if (f.presence < 0.05) continue;
      if (dir != 0) {
        double nx = f.x + dir * sp * dt, h0 = isl.walk(f.x, capZ);
        if (folkDry(nx, h0)) { f.x = nx; f.left = dir < 0; f.phase += dt * sp / 190 * 9; f.moving = true; } else { f.tx = f.x; f.wait = 1; if (f.fleeT > 0) f.fleeT = Math.min(f.fleeT, 0.3); }
      }
    }
  }
  /** the captain's blow lands on a townsman in reach (nearest, in front) */
  void folkStrike(double dmgBase, double reach, boolean thrust) {
    double fc = face >= 0 ? 1 : -1; Folk best = null, bd = null; double bdd = 1e9;
    for (Folk f : folk) if (f.dead <= 0 && f.presence > 0.3) { double d = (f.x - capX) * fc; if (d > (thrust ? 0 : -20) && d < reach && d < bdd) { bdd = d; best = f; } }
    if (best == null) return; Folk f = best; double dmg = dmgBase + (thrust ? 5 : 8) * Math.random();
    cp.audio.Sfx.play("hit", 0.6, 0, 1); f.hp -= dmg; f.hitT = 0.3; f.x += fc * 24; f.blend[0] = null;
    if (f.hp <= 0) { f.dead = 0.001; folkGone.add(f.id); msg = "You cut down a townsman. The street will remember."; msgT = 4; scare(f, true); return; }
    if (Math.random() < f.bold) { turnHostile(f); msg = "He snatches up a knife!"; msgT = 3; }
    else { f.fleeT = 8 + 6 * Math.random(); msg = "He runs for his life."; msgT = 2.5; }
    scare(f, false);
  }
  /** the people nearby saw it: most run; a bold one may come for you */
  void scare(Folk victim, boolean killed) {
    for (Folk o : folk) if (o != victim && o.dead <= 0 && o.presence > 0.3 && Math.abs(o.x - victim.x) < 520) {
      double r = Math.random(); if (killed && r < 0.3 * o.bold / 0.3 * 0.5) { turnHostile(o); msg = "Someone shouts and grabs a blade!"; msgT = 3; } else if (r < 0.85) o.fleeT = Math.max(o.fleeT, 6 + 4 * Math.random());
    }
    folk.removeIf(o -> o.gone);
  }
  void turnHostile(Folk f) {
    Thug th = new Thug(); th.x = f.x; th.hp = Math.max(10, f.hp); th.fig = f.fig; th.wpn = Math.random() < 0.7 ? 2 : 1; th.bold = 0.6; th.left = f.left; th.dress = f.look; thugs.add(th); f.gone = true; folkGone.add(f.id);
  }
  void folk() {
    CrewRig.load(); for (Folk f : folk) {
      if (f.presence < 0.05 || !vis(f.x)) continue; double h = isl.walk(f.x, capZ), x = sx(f.x), y = sy(h) + 26 * lane(f.x), a = 255 * f.presence * (f.dead > 0 ? Math.max(0, 1 - f.dead / 0.9) : 1);
      boolean mv = f.dead <= 0 && f.hitT <= 0 && (f.fleeT > 0 || f.presence >= 1 && !folkNight() && Math.abs(f.tx - f.x) > 4 && f.wait <= 0 || folkNight() && Math.abs(f.x - f.home) > 6), run = f.fleeT > 0;
      CrewRig.Look lk = new CrewRig.Look(); dressOn(lk, f.look); lk.alpha = a; if (f.hitT > 0) lk.flash = 1; final double sxx = x, syy = y, sc = Z * f.look.bulk; final boolean mv2 = mv; final CrewRig.Look lk2 = lk;
      if (f.dead < 0.6 && f.presence > 0.9) castShadow(f.x, h, 66, 48, p -> CaptainSprite.walker(p, sxx, syy, sc, f.left, mv2, run, f.phase, t, f.blend, 0, lk2, null));
      CaptainSprite.walker(ui.rects, x, y, sc, f.left, mv, run, f.phase, t, f.blend, Math.min(0.05, dtLast), lk, null);
    }
  }
  void ambushHud() {
    if (isl == null) return; double carried = cp.Carry.value();
    if (carried > 0) { boolean hot = carried >= cp.Carry.TEMPT && inGray(capX); ui.text(640, 92, 14, "Carrying " + cp.Carry.count() + " piece" + (cp.Carry.count() == 1 ? "" : "s") + " (worth " + Math.round(carried) + ")" + (hot ? "  -  they are watching" : ""), hot ? new double[] { 255, 150, 120 } : new double[] { 236, 228, 200 }, true); }
    if (!thugs.isEmpty() || capHp < 100) { ui.rects.fill(new double[][] { { 440, 112 }, { 840, 112 }, { 840, 122 }, { 440, 122 } }, 20, 14, 12, 220); double f = Math.max(0, capHp) / 100; ui.rects.fill(new double[][] { { 441, 113 }, { 441 + 398 * f, 113 }, { 441 + 398 * f, 121 }, { 441, 121 } }, 190, 50, 44, 255); }
    if (!thugs.isEmpty() || guard < 1) { double f = guardBreak > 0 ? 1 - guardBreak / BREAK_TIME : guard; ui.rects.fill(new double[][] { { 440, 125 }, { 840, 125 }, { 840, 131 }, { 440, 131 } }, 20, 14, 12, 220); ui.rects.fill(new double[][] { { 441, 126 }, { 441 + 398 * f, 126 }, { 441 + 398 * f, 130 }, { 441, 130 } }, guardBreak > 0 ? 120 : 200, guardBreak > 0 ? 120 : 190, guardBreak > 0 ? 120 : 90, 255); }
    if (msgT > 0 && !msg.isEmpty()) ui.text(640, 142, 17, msg, new double[] { 255, 236, 200 }, true);
  }
  void hud() {
    ambushHud();
    ui.panel(40, 12, 380, 70, 255); ui.text(230, 22, 24, def.name, GOLD, true); { String dt = Seasons.dateTime(Roster.R.day, hour); ui.text(230, 66, 11, dt, CREAM, true); } String sub = Ui.clip(def.tagline, 12, 320); ui.text(230, 54, 12, sub, DIM, true);
    ui.text(640, 698, 13, "A / D  walk     W / S  step in / out (" + (capZ + 1) + " of " + isl.L + ")     Shift  run     E  enter a door     Esc  leave the port", new double[] { 236, 228, 200 }, true);
  }
}
