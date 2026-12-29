package cp.app;

import com.badlogic.gdx.*;
import com.badlogic.gdx.utils.*;
import cp.*;
import cp.draw.*;
import cp.yard.*;
import java.util.*;

/** The libGDX application: a ship menu, then the battle. Assets (relative to the asset root): art/index.json + art/*.png, ships.json; timbers.json is a classpath resource. */
public class CannonPoolApp extends ApplicationAdapter {
  static final double[] INK = { 20, 30, 48 }, PAPER = { 236, 228, 206 }, GOLD = { 214, 160, 60 }, SEL = { 60, 110, 170 };
  GdxRenderer rr; JsonValue enemies; final ArrayList<Gallery.Entry> ships = new ArrayList<>(); Gallery gallery = new Gallery(); String note = ""; int rowOff; Battle battle; DuelRing duel; public boolean startInDuel; final Ui menu = new Ui(); final SceneView blank = new SceneView(); final InputState in = new InputState();
  Yard yard; final YIn yin = new YIn(); boolean yPrev, rPrev, mPrev; Gallery.Entry sailEntry; String starterJson;
  final Settings st = new Settings(); Menus menus; final Inventory invt = new Inventory(); static final String INV_FILE = "CannonPool_inventory.json", CREW_FILE = "CannonPool_crew.json"; Gallery.Entry yardShip; String yardThumbKey; volatile int rawKey = -1; static final String SET_FILE = "CannonPool_settings.json";
  int mine = 0, foe = 1, vx, vy, vw, vh; boolean prevPtr; double pinchD, pinchX, pinchY; double scroll; boolean escLatch;
  static final int ROW_H = 44, COL_W = 380, TOP = 120, ROWS = 10;

  @Override public void create() {
    Art.reader = f -> Gdx.files.internal("art/" + f).readBytes();          // first of all: the roster (weapons.json) and everything else read the art folder through this
    cp.Forge.loader = id -> {      // a metal texture the artist drew (art/METAL_<id>.png) is bent around the barrels instead of the procedural one
      com.badlogic.gdx.files.FileHandle fh = Gdx.files.internal("art/METAL_" + id + ".png"); if (!fh.exists()) return null;
      com.badlogic.gdx.graphics.Pixmap pm = new com.badlogic.gdx.graphics.Pixmap(fh); try { int w = pm.getWidth(), h = pm.getHeight(); int[] t = new int[2 + w * h]; t[0] = w; t[1] = h;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int p = pm.getPixel(x, y); t[2 + y * w + x] = 0xff000000 | ((p >>> 24) << 16) | (((p >> 16) & 255) << 8) | ((p >> 8) & 255); } return t; } finally { pm.dispose(); }
    };
    try { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(INV_FILE); if (f.exists()) invt.fromJson(f.readString("UTF-8")); } catch (RuntimeException e) { /* starting stock */ }
    try { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(CREW_FILE); if (f.exists()) Roster.R.fromJson(f.readString("UTF-8")); } catch (RuntimeException e) { /* the starting crew */ }
    try { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(SET_FILE); if (f.exists()) st.fromJson(f.readString("UTF-8")); } catch (RuntimeException e) { /* defaults */ }
    Art.parse(Gdx.files.internal("art/index.json").readString("UTF-8")); rr = new GdxRenderer("art"); cp.audio.Sfx.start();
    JsonValue r = new JsonReader().parse(Gdx.files.internal("ships.json").readString("UTF-8")); enemies = r.get("enemies");
    for (JsonValue c = r.get("ships").child; c != null; c = c.next) { Gallery.Entry e = new Gallery.Entry(); e.name = c.getString("name"); e.design = Design.from(c.get("design")); e.mirror = Design.from(c.get("mirror")); JsonValue iv = c.get("inv"); e.inv = new int[iv.size]; for (int i = 0; i < e.inv.length; i++) e.inv[i] = iv.get(i).asInt(); e.cap = c.getInt("invCap"); e.builtin = true; ships.add(e); }
    starterJson = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    menus = new Menus(st, menuHost); menus.held = com.badlogic.gdx.Gdx.input::isKeyPressed; loadGalleries(); loadCampaign(); applySettings(false); menus.fixTeams(all().size());
    blank.camX = 640; blank.camY = 360; blank.viewW = 1280; blank.viewH = 720; blank.zoom = 1;
    Gdx.input.setInputProcessor(new InputAdapter() {
      @Override public boolean scrolled(float ax, float ay) { scroll += ay * 100; return true; }
      @Override public boolean keyDown(int k) {
        rawKey = k;
        int c = k >= Input.Keys.A && k <= Input.Keys.Z ? 'A' + (k - Input.Keys.A) : k == Input.Keys.FORWARD_DEL ? 46 : k == Input.Keys.BACKSPACE ? 8 : k == Input.Keys.ESCAPE ? 27 : k == Input.Keys.ENTER ? 10 : -1;
        if (c >= 0) yin.edge.add(c);
        if (k == Input.Keys.V && (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT) || Gdx.input.isKeyPressed(Input.Keys.SYM))) {       // Ctrl+V: paste into the text box that has the keyboard
          try { String t = Gdx.app.getClipboard().getContents(); if (t != null) { StringBuilder b = new StringBuilder(); for (int i = 0; i < t.length() && b.length() < 300; i++) { char ch = t.charAt(i); if (ch >= 32 && ch < 127) b.append(ch); else if (ch == '\n' || ch == '\t') b.append(' '); } yin.typed.append(b); } } catch (RuntimeException e) { /* no clipboard here */ }
        }
        return false;
      }
      @Override public boolean keyTyped(char ch) { yin.typed.append(ch); return false; }
    });
    Gdx.input.setCatchKey(Input.Keys.BACK, true);
    if (startInDuel) duel = new DuelRing();      // ./duel.sh: straight into the duel ring
  }

  // ---- screen <-> virtual 1280 x 720 ----
  void layout() {
    int W = Gdx.graphics.getBackBufferWidth(), H = Gdx.graphics.getBackBufferHeight(); double s = Math.min(W / 1280.0, H / 720.0);
    vw = (int) Math.round(1280 * s); vh = (int) Math.round(720 * s); vx = (W - vw) / 2; vy = (H - vh) / 2;
  }
  double[] virt(int px, int py) {
    double k = (double) Gdx.graphics.getBackBufferWidth() / Gdx.graphics.getWidth(), X = px * k, Y = py * k, H = Gdx.graphics.getBackBufferHeight();
    return new double[] { (X - vx) / vw * 1280, (Y - (H - vy - vh)) / vh * 720 };
  }

  void readInput() {
    Input g = Gdx.input; in.left = g.isKeyPressed(st.key("sailL")) || g.isKeyPressed(Input.Keys.LEFT); in.right = g.isKeyPressed(st.key("sailR")) || g.isKeyPressed(Input.Keys.RIGHT);
    in.up = g.isKeyPressed(st.key("walkUp")); in.down = g.isKeyPressed(st.key("walkDown")); in.run = g.isKeyPressed(st.key("run")); in.helm = g.isKeyPressed(st.key("helm"));
    in.use = g.isKeyJustPressed(st.key("use")); in.fight = g.isKeyJustPressed(st.key("fight")); in.grip = g.isKeyJustPressed(st.key("grip")); in.jump = g.isKeyJustPressed(st.key("jump")); in.walkL = g.isKeyPressed(st.key("walkL")); in.walkR = g.isKeyPressed(st.key("walkR")); for (int i = 0; i < 6; i++) in.atk[i] = g.isKeyJustPressed(st.key("atk" + i));
    in.headL = g.isKeyPressed(Input.Keys.COMMA); in.headR = g.isKeyPressed(Input.Keys.PERIOD);
    in.furl = g.isKeyPressed(st.key("furl")); in.anchor = g.isKeyPressed(st.key("anchor")); in.salvage = g.isKeyPressed(st.key("salvage")); in.bell = g.isKeyPressed(st.key("bell")); in.battleKey = g.isKeyPressed(st.key("battle")); in.bellFog = g.isKeyPressed(st.key("bellFog")); in.gunSel = g.isKeyPressed(st.key("gunSel")); in.flagKey = g.isKeyPressed(st.key("flag")); in.zoomIn = g.isKeyPressed(st.key("zoomIn")); in.zoomOut = g.isKeyPressed(st.key("zoomOut"));
    in.panL = g.isKeyPressed(st.key("panL")); in.panR = g.isKeyPressed(st.key("panR")); in.panU = g.isKeyPressed(st.key("panU")); in.panD = g.isKeyPressed(st.key("panD"));
    in.hideGui = g.isKeyJustPressed(st.key("hideGui")); in.recentre = g.isKeyPressed(st.key("recentre")) && !(in.gunSel && st.key("recentre") == st.key("gunSel")); in.restart = g.isKeyPressed(st.key("restart"));
    if (battle != null && battle.walking()) {                                                    // on foot the captain's keys win: the ship's action on the same key is off
      if (st.footKey(st.key("sailL"))) in.left = false; if (st.footKey(st.key("sailR"))) in.right = false; if (st.footKey(st.key("furl"))) in.furl = false;
      if (st.footKey(st.key("zoomIn"))) in.zoomIn = false; if (st.footKey(st.key("zoomOut"))) in.zoomOut = false; if (st.footKey(st.key("recentre"))) in.recentre = false; if (st.footKey(st.key("gunSel"))) in.gunSel = false; if (st.footKey(st.key("restart"))) in.restart = false;
      if (st.footKey(st.key("panL"))) in.panL = false; if (st.footKey(st.key("panR"))) in.panR = false; if (st.footKey(st.key("panU"))) in.panU = false; if (st.footKey(st.key("panD"))) in.panD = false; if (st.footKey(st.key("hideGui"))) in.hideGui = false;
    }
    in.digit = -1; for (int d = 1; d <= 10; d++) if (g.isKeyJustPressed(st.key("ammo" + d))) in.digit = d - 1;
    in.wheel = scroll; scroll = 0;
    boolean touchDev = Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Android || Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.iOS;   // on a desktop isTouched() is true for ANY mouse button, so it is only trusted on touch screens
    boolean t0 = touchDev && g.isTouched(0), t1 = touchDev && g.isTouched(1);
    if (t0 && t1) {                                              // two fingers: pan with the middle, pinch to zoom
      double[] a = virt(g.getX(0), g.getY(0)), b = virt(g.getX(1), g.getY(1)); double d = Math.hypot(a[0] - b[0], a[1] - b[1]);
      in.cx = (a[0] + b[0]) / 2; in.cy = (a[1] + b[1]) / 2; in.mouse = false; in.mid = true;
      if (pinchD > 0 && d > 0) in.wheel += Math.log(d / pinchD) / Math.log(1.0015); pinchD = d;
    } else {
      pinchD = 0; in.mid = g.isButtonPressed(Input.Buttons.MIDDLE); in.rmouse = !touchDev && g.isButtonPressed(Input.Buttons.RIGHT);
      double[] p = virt(g.getX(), g.getY()); in.cx = p[0]; in.cy = p[1]; in.mouse = g.isButtonPressed(Input.Buttons.LEFT) || t0;
    }
  }

  /** ships saved by the JS game (CannonPool_save.json in the home folder), this app's own gallery file, and any gallery file dropped into <home>/CannonPool/ */
  static final String SHIPS_DIR = "CannonPool/ships", TOMB_FILE = "CannonPool/ships/_deleted.json";
  static final String GALLERY_FILE = "CannonPool_gallery.json", JS_SAVE = "CannonPool_save.json", DROP_DIR = "CannonPool";
  /** the file of a ship: its name made safe, plus a hash of the name so two names never share a file */
  static String shipFile(String name) { String lo = name.trim().toLowerCase(); String safe = lo.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", ""); if (safe.length() > 40) safe = safe.substring(0, 40); return (safe.isEmpty() ? "ship" : safe) + "_" + String.format("%08x", lo.hashCode()) + ".json"; }
  void loadGalleries() {
    Gallery g = new Gallery(); int bad = 0, files = 0;
    for (String tf : new String[] { GALLERY_FILE, TOMB_FILE }) try { com.badlogic.gdx.files.FileHandle own = Gdx.files.external(tf); if (own.exists()) g.readTomb(own.readString("UTF-8")); } catch (RuntimeException e) { /* no list of deleted ships */ }
    try {
      ArrayList<com.badlogic.gdx.files.FileHandle> fs = new ArrayList<>();
      fs.add(Gdx.files.external(JS_SAVE)); fs.add(Gdx.files.external(GALLERY_FILE));
      com.badlogic.gdx.files.FileHandle dir = Gdx.files.external(DROP_DIR); if (dir.exists() && dir.isDirectory()) for (com.badlogic.gdx.files.FileHandle f : dir.list(".json")) fs.add(f);
      com.badlogic.gdx.files.FileHandle sd = Gdx.files.external(SHIPS_DIR); if (sd.exists() && sd.isDirectory()) for (com.badlogic.gdx.files.FileHandle f : sd.list(".json")) if (!f.name().startsWith("_")) fs.add(f);
      for (com.badlogic.gdx.files.FileHandle f : fs) { if (!f.exists() || f.isDirectory()) continue; try { bad += g.addText(f.readString("UTF-8"), f.name()); files++; } catch (RuntimeException e) { bad++; } }
    } catch (RuntimeException e) { note = "could not read ship files: " + e.getMessage(); }
    ships.removeIf(e -> !e.builtin); refreshYardShip();
    gallery = g;
    for (Dsg.Ship s : g.ships) { try { Gallery.Entry e = Gallery.Entry.of(s); ships.add(e); } catch (RuntimeException ex) { bad++; } }
    note = g.ships.size() + " saved ship(s) from " + files + " file(s)" + (bad > 0 ? ", " + bad + " skipped" : "") + "   -   put gallery .json files in " + Gdx.files.external(DROP_DIR).path() + "/ and press RELOAD";
    menus.fixTeams(all().size());
  }
  /** the ship currently in the shipyard, first in the list so it can be sailed or fought without saving it to the gallery */
  void refreshYardShip() { refreshYardShipFrom(yardHost.starter()); }
  void refreshYardShipFrom(Map<String, Object> d) { try { Dsg.Ship sh = new Dsg.Ship(); sh.name = "Shipyard (current ship)"; sh.design = d; sh.saved = 0; yardShip = Gallery.Entry.of(sh); yardShip.name = "Shipyard (current ship)"; yardShip.thumbKey = yardThumbKey; } catch (RuntimeException e) { yardShip = null; if (yard != null) yard.flash("Cannot use this ship: " + e.getMessage()); } }
  List<Gallery.Entry> all() { ArrayList<Gallery.Entry> l = new ArrayList<>(); if (yardShip != null) l.add(yardShip); l.addAll(ships); return l; }

  // ---- the campaign: at sea at night with no enemy; the cartography room's chart table opens the map; ports are reached from the map
  Campaign camp; MapScreen mapScr; boolean mapOpen; static final String CAMP_FILE = "CannonPool_campaign.json";
  void loadCampaign() { try { if (Gdx.files.external(CAMP_FILE).exists()) camp = Campaign.fromJson(Gdx.files.external(CAMP_FILE).readString("UTF-8")); } catch (RuntimeException e) { camp = null; } }
  void saveCampaign() { try { if (camp != null) Gdx.files.external(CAMP_FILE).writeString(camp.toJson(), false, "UTF-8"); } catch (RuntimeException e) { /* best effort */ } }
  /** the campaign's ship: a saved ship called "Schooner" (the small one-decker), else the first ship there is */
  Gallery.Entry campaignShip() { List<Gallery.Entry> L = all(); for (Gallery.Entry e : L) if (e.name.toLowerCase(java.util.Locale.ROOT).contains("schooner")) return e; return L.isEmpty() ? null : L.get(0); }
  void startSea() {
    Gallery.Entry e = campaignShip(); if (e == null) return; seed(); cp.Game.enemyByWave.clear(); for (JsonValue j = enemies.child; j != null; j = j.next) cp.Game.enemyByWave.add(Design.from(j));
    cp.Game.PEACE = true; commitInventory(); battle = new Battle(e.design, loadHold(e), e.cap); battle.invt = invt; battle.campaign = true; battle.camp = camp; if (mapScr == null) mapScr = new MapScreen(); battle.map = mapScr; World.S.chartWind = true; World.S.heading = camp.heading; World.S.windAng = Math.random() * 6.283; battle.arrowOn = !camp.hasMap;
    battle.scene.sky = true; battle.scene.hour = camp.hour; lastStart = this::startSea; mapOpen = false; applyWeather();
    if (!e.name.toLowerCase(java.util.Locale.ROOT).contains("schooner")) note = "No ship called Schooner in the gallery: sailing " + e.name + " (build the schooner in the shipyard and save it as Schooner)";
  }
  void openMap() {
    if (mapScr == null) mapScr = new MapScreen();
    if (!camp.hasMap) { camp.hasMap = true; camp.fresh = false; battle.arrowOn = false; mapScr.banner = "The cartographer unrolls the chart of the safe waters and hands it to you"; } else mapScr.banner = "";
    camp.hour = battle.scene.hour; saveCampaign(); mapScr.icon = ShipIcon.make(battle.scene, World.S.player) || mapScr.icon; mapScr.camp = camp; mapScr.built.clear(); for (MapScreen.Port p : mapScr.ports) if (!p.id.isEmpty() && cp.port.PortDef.list().contains(p.id)) mapScr.built.add(p.id); mapScr.select(null); mapScr.viewInit = false; mapOpen = true;
  }
  void arriveAt(MapScreen.Port p) {      // the chart sailed the ship (days, hour and the discovered waters are already kept in camp)
    camp.where = p.name; camp.x = p.x; camp.y = p.y; camp.fresh = false; saveCampaign();
    commitInventory(); battle = null; mapOpen = false; cp.Game.PEACE = false; menus.portScr.def = null; menus.portScr.open(p.id); portSky = true; menus.portScr.hour = camp.hour; { Gallery.Entry ce = campaignShip(); menus.portScr.shipBell = ce != null && ce.design != null && !ce.design.bells.isEmpty(); } menus.go(Menus.Screen.PORT);
  }
  void leaveToMenu() { commitInventory(); if (battle != null && battle.campaign && camp != null) { camp.hour = battle.scene.hour; saveCampaign(); } cp.Game.PEACE = false; boolean c = battle != null && battle.campaign; battle = null; mapOpen = false; menus.go(c ? Menus.Screen.MAIN : Menus.Screen.PLAY); }
  void mapFrame(boolean esc) {
    menu.clear(); boolean dn = in.mouse; Input g = Gdx.input; mapScr.dt = Math.min(0.05, Gdx.graphics.getDeltaTime()); mapScr.wheel = in.wheel;
    mapScr.steerX = (g.isKeyPressed(Input.Keys.D) || g.isKeyPressed(Input.Keys.RIGHT) ? 1 : 0) - (g.isKeyPressed(Input.Keys.A) || g.isKeyPressed(Input.Keys.LEFT) ? 1 : 0);
    mapScr.steerY = (g.isKeyPressed(Input.Keys.S) || g.isKeyPressed(Input.Keys.DOWN) ? 1 : 0) - (g.isKeyPressed(Input.Keys.W) || g.isKeyPressed(Input.Keys.UP) ? 1 : 0);
    String a = mapScr.frame(menu, in.cx, in.cy, dn, dn && !mPrev, esc && !escLatch ? Input.Keys.ESCAPE : -1); mPrev = dn; escLatch = esc;
    if ("close".equals(a)) { mapOpen = false; if (battle != null) { battle.scene.hour = camp.hour; applyWeather(); } saveCampaign(); } else if (a != null && a.startsWith("arrive:")) { MapScreen.Port p = mapScr.at(a.substring(7)); if (p != null) arriveAt(p); }
    rr.render(blank, menu, 0, vx, vy, vw, vh);
  }
  Runnable lastStart; boolean portSky;
  void seed() { Rng.seedM32((int) System.nanoTime()); }
  void startEndless(int mi) {
    List<Gallery.Entry> L = all(); Gallery.Entry sa = L.get(Math.min(mi, L.size() - 1)); seed();
    cp.Game.PEACE = false; cp.Game.enemyByWave.clear(); for (JsonValue e = enemies.child; e != null; e = e.next) cp.Game.enemyByWave.add(Design.from(e));
    commitInventory(); battle = new Battle(sa.design, loadHold(sa), sa.cap); battle.invt = invt; rollSky(); lastStart = () -> startEndless(mi);
  }
  void startDuel(int mi, int fo, double dist) {
    List<Gallery.Entry> L = all(); Gallery.Entry sa = L.get(Math.min(mi, L.size() - 1)), sb = L.get(Math.min(fo, L.size() - 1)); seed();
    cp.Game.PEACE = false; commitInventory(); battle = new Battle(sa.design, loadHold(sa), sa.cap, sb.mirror, dist, sa.name, sb.name); battle.invt = invt; rollSky(); lastStart = () -> startDuel(mi, fo, dist);
  }
  /** a catalog source ("gallery:<name>" or "wave:<n>") -> the enemy design, mirrored and sea-ready, or null */
  Design foeDesign(String src) { return foeDesign(src, false); }
  Design foeDesign(String src, boolean left) {
    if (src.startsWith("gallery:")) { String nm = src.substring(8); for (Gallery.Entry e : all()) if (e.name.equalsIgnoreCase(nm)) return left ? e.design : e.mirror; return null; }
    if (src.startsWith("wave:") && enemies != null) { int n = 1; try { n = Integer.parseInt(src.substring(5)); } catch (NumberFormatException x) { /* the first */ } int k = 1; for (JsonValue e = enemies.child; e != null; e = e.next, k++) if (k == n) return Design.from(e); }
    return null;
  }
  void startFort(cp.Fort fort, List<String> srcs, double[] dists) {
    ArrayList<cp.Game.Slot> B = new ArrayList<>(); ArrayList<Double> D = new ArrayList<>();
    for (int i = 0; i < srcs.size(); i++) { boolean lf = fort.attack == 1 || (fort.attack == 2 && i % 2 == 1); Design d = foeDesign(srcs.get(i), lf); if (d != null) { cp.Game.Slot sl = new cp.Game.Slot(d, srcs.get(i).replaceFirst("^[a-z]+:", ""), false); sl.left = lf; B.add(sl); D.add(Math.max(i < dists.length ? dists[i] : 1500.0, fort.shoreX() + 300)); } }
    if (B.isEmpty()) return; double[] dd = new double[D.size()]; for (int i = 0; i < dd.length; i++) dd[i] = D.get(i);
    List<Gallery.Entry> L = all(); Gallery.Entry y = L.get(0); seed(); cp.Game.PEACE = false; commitInventory();
    battle = new Battle(fort, B, dd, loadHold(y), y.cap); battle.invt = invt; rollSky(); lastStart = () -> startFort(fort, srcs, dists);
  }
  void startFleet(List<Integer> a, List<Integer> b, int you, double mid, double gap) {
    List<Gallery.Entry> L = all(); ArrayList<cp.Game.Slot> A = new ArrayList<>(), B = new ArrayList<>();
    for (int k = 0; k < a.size(); k++) { Gallery.Entry e = L.get(Math.min(a.get(k), L.size() - 1)); A.add(new cp.Game.Slot(e.design, e.name, k == you)); }
    for (int i : b) { Gallery.Entry e = L.get(Math.min(i, L.size() - 1)); B.add(new cp.Game.Slot(e.mirror, e.name, false)); }
    Gallery.Entry y = L.get(Math.min(a.get(you), L.size() - 1)); seed();
    cp.Game.PEACE = false; commitInventory(); battle = new Battle(A, B, mid, gap, loadHold(y), y.cap); battle.invt = invt; rollSky(); lastStart = () -> startFleet(a, b, you, mid, gap);
  }

  // ---- the shipyard
  final Yard.Host yardHost = new Yard.Host() {
    /** every ship has its own file (<home>/CannonPool/ships/<name>_<hash>.json); a ship that is not in memory (it failed to load, say) is never touched, only an explicit delete removes its file */
    @Override public void saveGallery(String json) {
      try {
        Map<String, Object> o = cp.yard.Js.O(cp.yard.Js.parse(json)); List<Object> l = o == null ? null : cp.yard.Js.L(o.get("ships")); if (l == null) return;
        for (Object x : l) { Map<String, Object> m = cp.yard.Js.O(x); if (m == null || !(m.get("name") instanceof String)) continue; String body = cp.yard.Js.str(m);
          com.badlogic.gdx.files.FileHandle f = Gdx.files.external(SHIPS_DIR + "/" + shipFile((String) m.get("name")));
          if (f.exists() && body.equals(f.readString("UTF-8"))) continue;                          // unchanged
          com.badlogic.gdx.files.FileHandle tmp = Gdx.files.external(SHIPS_DIR + "/_tmp.part"); tmp.writeString(body, false, "UTF-8"); tmp.moveTo(f); }
        List<Object> dl = cp.yard.Js.L(o.get("deleted")); if (dl != null) { for (Object x : dl) { Map<String, Object> m = cp.yard.Js.O(x); if (m != null && m.get("name") instanceof String) { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(SHIPS_DIR + "/" + shipFile((String) m.get("name"))); if (f.exists()) f.delete(); } }
          LinkedHashMap<String, Object> t = new LinkedHashMap<>(); t.put("deleted", dl); Gdx.files.external(TOMB_FILE).writeString(cp.yard.Js.str(t), false, "UTF-8"); }
      } catch (RuntimeException e) { if (yard != null) yard.flash("Could not save the ships: " + e.getMessage()); }
    }
    @Override public void saveCurrent(String json) { try { Gdx.files.external(YARD_FILE).writeString(json, false, "UTF-8"); } catch (RuntimeException e) { /* best effort */ } }
    @Override public void sail(Map<String, Object> design) { refreshYardShipFrom(design); if (yardShip == null) return; yardThumbKey = Thumbs.register(yard.snapshot()); yardShip.thumbKey = yardThumbKey; yard = null; menus.useYardShip(); menus.go(Menus.Screen.PLAY); }
    @Override public void saveFort(String json) { try { Gdx.files.external(FortScreen.FILE).writeString(json, false, "UTF-8"); } catch (RuntimeException e) { /* best effort */ } }
    @Override public void fortDone() { if (yard != null) yard.leaveFort(); yard = null; menus.go(Menus.Screen.FORTFOES); }
    @Override public void exit() { if (yard != null) yard.leaveFort(); cp.YardProfile.cur = cp.YardProfile.SANDBOX; cp.yard.YardBase.limX = cp.yard.YardBase.LIM_X; cp.yard.YardBase.limY = cp.yard.YardBase.LIM_Y; if (yard != null) { String k = Thumbs.register(yard.snapshot()); if (k != null) yardThumbKey = k; } yard = null; loadGalleries(); menus.go(Menus.Screen.MAIN); }
    @Override public int importShips(Gallery into) {
      int before = into.ships.size(); ArrayList<com.badlogic.gdx.files.FileHandle> fs = new ArrayList<>(); fs.add(Gdx.files.external(JS_SAVE));
      com.badlogic.gdx.files.FileHandle dir = Gdx.files.external(DROP_DIR); if (dir.exists() && dir.isDirectory()) for (com.badlogic.gdx.files.FileHandle f : dir.list(".json")) fs.add(f);
      for (com.badlogic.gdx.files.FileHandle f : fs) { if (!f.exists() || f.isDirectory()) continue; try { into.addText(f.readString("UTF-8"), f.name()); } catch (RuntimeException e) { /* a bad file is skipped */ } }
      if (into.ships.size() != before) saveGallery(into.toJson()); return Math.max(0, into.ships.size() - before);
    }
    @Override public int importPaths(Gallery into, String[] paths) {
      int before = into.ships.size(); long stamp = 0; for (Dsg.Ship x : into.ships) stamp += (long) x.saved; int bad = 0;
      for (String p : paths) { try { com.badlogic.gdx.files.FileHandle f = Gdx.files.absolute(p); if (f.exists() && !f.isDirectory()) { String tx = f.readString("UTF-8"); if (tx.contains("cannonPoolGun")) { if (Forge.importText(tx) > 0) saveInventory(); } else bad += into.addText(tx, f.name()); } } catch (RuntimeException e) { bad++; } }
      long st2 = 0; for (Dsg.Ship x : into.ships) st2 += (long) x.saved; int n = Math.max(0, into.ships.size() - before) + (into.ships.size() == before && st2 != stamp ? 1 : 0);
      if (n > 0) saveGallery(into.toJson()); return n; }
    @Override public String exportText(String fileName, String text) { try { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(DROP_DIR + "/guns/" + fileName); f.writeString(text, false, "UTF-8"); return f.file().getAbsolutePath(); } catch (RuntimeException e) { return null; } }
    @Override public String decalFolder() { try { return Gdx.files.external(DROP_DIR + "/decals").file().getAbsolutePath(); } catch (RuntimeException e) { return null; } }
    @Override public String[] decalFiles() { ArrayList<String> l = new ArrayList<>(); try { com.badlogic.gdx.files.FileHandle dir = Gdx.files.external(DROP_DIR + "/decals"); if (!dir.exists()) dir.mkdirs(); if (dir.isDirectory()) for (com.badlogic.gdx.files.FileHandle f : dir.list()) { String n = f.name().toLowerCase(); if (n.endsWith(".svg") || n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif") || n.endsWith(".bmp")) l.add(f.name()); } } catch (RuntimeException e) { /* no folder */ } java.util.Collections.sort(l); return l.toArray(new String[0]); }
    @Override public String decalText(String file) { try { return Gdx.files.external(DROP_DIR + "/decals/" + file).readString("UTF-8"); } catch (RuntimeException e) { return null; } }
    @Override public int[] decalPixels(String file) { try { com.badlogic.gdx.graphics.Pixmap pm = new com.badlogic.gdx.graphics.Pixmap(Gdx.files.external(DROP_DIR + "/decals/" + file)); int w = pm.getWidth(), h = pm.getHeight(); int[] o = new int[2 + w * h]; o[0] = w; o[1] = h; for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) { int c = pm.getPixel(i, j); o[2 + j * w + i] = ((c & 255) << 24) | (c >>> 8); } pm.dispose(); return o; } catch (RuntimeException e) { return null; } }
    @Override public int importGuns() { int n = 0; try { com.badlogic.gdx.files.FileHandle dir = Gdx.files.external(DROP_DIR + "/guns"); if (dir.exists() && dir.isDirectory()) for (com.badlogic.gdx.files.FileHandle f : dir.list(".json")) { try { n += Forge.importText(f.readString("UTF-8")); } catch (RuntimeException e) { /* a bad file is skipped */ } } } catch (RuntimeException e) { /* no folder */ } if (n > 0) saveInventory(); return n; }
    @Override public void chooseImport() {
      Thread t = new Thread(() -> { try { java.awt.FileDialog d = new java.awt.FileDialog((java.awt.Frame) null, "Import ships (.json)", java.awt.FileDialog.LOAD); d.setMultipleMode(true); d.setFilenameFilter((dir, nm) -> nm.toLowerCase().endsWith(".json")); d.setDirectory(System.getProperty("user.home")); d.setVisible(true);
        java.io.File[] fs = d.getFiles(); if (fs != null && fs.length > 0) { String[] ps = new String[fs.length]; for (int i = 0; i < fs.length; i++) ps[i] = fs[i].getAbsolutePath(); dropFiles(ps); } } catch (Throwable e) { /* no file dialog on this machine: drop the files on the window instead */ } }, "import-chooser"); t.setDaemon(true); t.start(); }
    @Override public String[] takeImports() { synchronized (pendingLock) { String[] r = pending; pending = null; return r; } }
    @Override public String exportGallery(Gallery g) { try { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(DROP_DIR + "/CannonPool_export.json"); f.writeString(g.toJson(), false, "UTF-8"); return f.file().getAbsolutePath(); } catch (RuntimeException e) { return null; } }
    @Override public int cannonStock(int slot) { return slot >= 0 && slot < invt.cannons.length ? invt.cannons[slot] : 0; }
    @Override public void takeCannons(int slot, int n) { if (slot >= 0 && slot < invt.cannons.length) invt.cannons[slot] = Math.max(0, invt.cannons[slot] - n); Roster.R.dirty = true; saveInventory(); }
    @Override public Map<String, Object> starter() {
      try { com.badlogic.gdx.files.FileHandle f = Gdx.files.external(YARD_FILE); if (f.exists()) { Map<String, Object> m = Js.O(Js.parse(f.readString("UTF-8"))); if (m != null && Dsg.validDesign(m)) return m; } } catch (RuntimeException e) { /* fall back to the starter ship */ }
      return Js.O(Js.parse(starterJson));
    }
  };
  final Object pendingLock = new Object(); String[] pending;
  /** files dropped on the window (or picked in the chooser); the shipyard imports them as ships */
  public void dropFiles(String[] ps) { synchronized (pendingLock) { String[] old = pending; if (old == null) pending = ps; else { String[] m = java.util.Arrays.copyOf(old, old.length + ps.length); System.arraycopy(ps, 0, m, old.length, ps.length); pending = m; } } }
  static final String YARD_FILE = "CannonPool_yard.json";
  void openYard() { boolean port = camp != null && menus.screen == Menus.Screen.PORT && menus.portScr.def != null; cp.YardProfile.cur = port ? cp.YardProfile.forPort(menus.portScr.def.name != null ? menus.portScr.def.name : menus.portScr.def.id) : cp.YardProfile.SANDBOX; cp.yard.YardBase.limX = cp.YardProfile.cur.limX(); cp.yard.YardBase.limY = cp.YardProfile.cur.limY(); yard = new Yard(yardHost); if (port) yard.flash(cp.YardProfile.cur.title()); yard.gal = gallery; yin.edge.clear(); yin.typed.setLength(0); yPrev = false; }
  /** the shipyard's editor, for the fort saved last (or the sample fort) */
  void openFortYard() {
    cp.YardProfile.cur = cp.YardProfile.SANDBOX; yard = new Yard(yardHost); yard.gal = gallery; yin.edge.clear(); yin.typed.setLength(0); yPrev = false;
    cp.Fort f = null; try { com.badlogic.gdx.files.FileHandle fh = Gdx.files.external(FortScreen.FILE); if (fh.exists()) f = cp.Fort.fromJson(fh.readString("UTF-8")); } catch (RuntimeException e) { f = null; }
    yard.enterFort(f != null ? f : cp.Fort.sample());
  }
  void yardFrame(double dt) {
    Input g = Gdx.input; YIn y = yin; invt.refresh();
    boolean down = in.mouse; y.mx = in.cx; y.my = in.cy; y.pressed = down && !yPrev; y.released = !down && yPrev; y.down = down; yPrev = down; y.mid = in.mid; { boolean rd = g.isButtonPressed(Input.Buttons.RIGHT); y.rpressed = rd && !rPrev; rPrev = rd; }
    y.shift = g.isKeyPressed(Input.Keys.SHIFT_LEFT) || g.isKeyPressed(Input.Keys.SHIFT_RIGHT); y.ctrl = g.isKeyPressed(Input.Keys.CONTROL_LEFT) || g.isKeyPressed(Input.Keys.CONTROL_RIGHT); y.alt = g.isKeyPressed(Input.Keys.ALT_LEFT) || g.isKeyPressed(Input.Keys.ALT_RIGHT);
    y.space = g.isKeyPressed(Input.Keys.SPACE); y.left = g.isKeyPressed(Input.Keys.LEFT); y.right = g.isKeyPressed(Input.Keys.RIGHT); y.up = g.isKeyPressed(Input.Keys.UP); y.downKey = g.isKeyPressed(Input.Keys.DOWN);
    y.wheel = in.wheel; yard.in = y;
    yard.update(dt); menu.clear(); yard.draw(menu); y.endFrame();
  }

  boolean press() { return Gdx.input.justTouched(); }

  final Menus.Host menuHost = new Menus.Host() {
    @Override public List<String> shipNames() { ArrayList<String> n = new ArrayList<>(); for (Gallery.Entry e : all()) n.add(e.name); return n; }
    @Override public Inventory inventory() { return invt; }
    @Override public int crewCap() { List<Gallery.Entry> L = all(); if (L.isEmpty()) return 16; menus.fixTeams(L.size()); Design d = L.get(Math.min(menus.teamA.get(Math.min(menus.you, menus.teamA.size() - 1)), L.size() - 1)).design; int cap = Nav.capacity(d); return d.crew >= 0 ? Math.min(d.crew, cap) : cap; }
    @Override public int holdCap(int i) { List<Gallery.Entry> L = all(); return L.isEmpty() ? 0 : L.get(Math.min(Math.max(i, 0), L.size() - 1)).cap; }
    @Override public String thumbKey(int i) { List<Gallery.Entry> L = all(); return i >= 0 && i < L.size() ? L.get(i).thumbKey : null; }
    @Override public void duel(int m, int f, double dist) { startDuel(m, f, dist); }
    @Override public void fleet(List<Integer> a, List<Integer> b, int you, double mid, double gap) { startFleet(a, b, you, mid, gap); }
    @Override public void endless(int m) { startEndless(m); }
    @Override public void fortBattle(cp.Fort f, List<String> srcs, double[] d) { startFort(f, srcs, d); }
    @Override public String foeThumb(String src) { if (src.startsWith("gallery:")) for (Gallery.Entry e : all()) if (e.name.equalsIgnoreCase(src.substring(8))) return e.thumbKey; return null; }
    @Override public boolean hasCampaign() { return camp != null; }
    @Override public java.util.List<String[]> ports() { java.util.ArrayList<String[]> l = new java.util.ArrayList<>(); if (mapScr != null) for (MapScreen.Port p : mapScr.ports) l.add(new String[] { p.id, String.valueOf(mapScr.dangerAt(p.x, p.y)) }); return l; }
    @Override public int portDanger(String id) { if (mapScr != null) for (MapScreen.Port p : mapScr.ports) if (p.id.equals(id)) return mapScr.dangerAt(p.x, p.y); return 2; }
    @Override public void campaign(boolean fresh) { if (fresh || camp == null) { camp = new Campaign(); if (mapScr == null) mapScr = new MapScreen(); MapScreen.Port h = mapScr.at("Port Aurelia"); if (h != null) { camp.x = (h.gx + 0.5) * mapScr.cell; camp.y = (h.gy + 0.5) * mapScr.cell; camp.discover(camp.x, camp.y, 140); } } saveCampaign(); if (camp.atSea()) startSea(); else { if (mapScr == null) mapScr = new MapScreen(); MapScreen.Port p = mapScr.at(camp.where); if (p == null || p.id.isEmpty()) { camp.where = "sea"; startSea(); return; } menus.portScr.def = null; menus.portScr.open(p.id); portSky = true; menus.portScr.hour = camp.hour; menus.go(Menus.Screen.PORT); } }
    @Override public void campaignSail() { if (camp == null) { menus.go(Menus.Screen.MAIN); return; } if (mapScr == null) mapScr = new MapScreen(); MapScreen.Port p = mapScr.at(camp.where); if (p != null) { camp.x = (p.gx + 0.5) * mapScr.cell; camp.y = (p.gy + 0.5) * mapScr.cell; } camp.where = "sea"; camp.hour = menus.portScr.hour; saveCampaign(); startSea(); }
    @Override public void shipyard() { openYard(); }
    @Override public boolean fortYard() { openFortYard(); return true; }
    @Override public void reload() { loadGalleries(); }
    @Override public void quit() { Gdx.app.exit(); }
    @Override public void settingsChanged() { applySettings(true); }
    @Override public void keepShip(String name, String json) { try { Dsg.Ship sh = new Dsg.Ship(); sh.name = name; sh.design = cp.yard.Js.O(cp.yard.Js.parse(json)); sh.saved = System.currentTimeMillis(); gallery.ships.add(sh); ships.add(Gallery.Entry.of(sh)); Gdx.files.external(GALLERY_FILE).writeString(gallery.toJson(), false, "UTF-8"); } catch (RuntimeException e) { /* the prize stays in the shop */ } }
    @Override public String note() { return note; }
  };
  int appliedRes = -1;
  final java.util.Random skyRnd = new java.util.Random();
  void rollSky() { battle.scene.sky = true; battle.scene.hour = cp.draw.SkyState.PRESET_HOUR[st.tod >= 5 ? skyRnd.nextInt(5) : st.tod]; applyWeather(); }
  /** the weather of the battle: the chart's danger where the ship is (campaign), or the one chosen in the settings */
  void applyWeather() {
    if (battle == null) return; cp.Weather w = World.S.weather; w.rnd = new java.util.Random(System.nanoTime()); w.windSpeed = 1;
    if (battle.campaign && camp != null) { if (mapScr == null) mapScr = new MapScreen(); w.place(camp.x, camp.y, mapScr.cw, mapScr.ch, mapScr.dangerAt(camp.x, camp.y), mapScr.coastAt(camp.x, camp.y), mapScr.peakAt(camp.x, camp.y)); w.date = Roster.R.day; w.force = st.wx == 0 ? -1 : st.wx - 1; }
    else { w.place(1200, 900, 2400, 1600, 1, false); w.force = st.wx == 0 ? 0 : st.wx - 1; }
    w.hour = battle.scene.hour; w.clouds.clear(); w.begin();
  }
  void saveInventory() { try { if (Roster.R.dirty) { Gdx.files.external(CREW_FILE).writeString(Roster.R.toJson(), false, "UTF-8"); Roster.R.dirty = false; } } catch (RuntimeException e) { /* best effort */ }
    try { Gdx.files.external(INV_FILE).writeString(invt.toJson(), false, "UTF-8"); } catch (RuntimeException e) { /* best effort */ } }
  /** what is left in the hold when a battle ends stays in the hold */
  void commitInventory() { if (battle != null && World.S != null && World.S.inv != null) { cp.Game.settleCrew(); System.arraycopy(World.S.inv, 0, invt.hold, 0, Inventory.N); saveInventory(); } }
  int[] loadHold(Gallery.Entry e) { int[] h = invt.forBattle(e.cap, e.inv); if (invt.lastMoved > 0) note = invt.lastMoved + " item(s) did not fit in this ship's hold and went to the warehouse"; saveInventory(); return h; }
  /** push the options into the game: realism flags, sea shading, sensitivities, shipyard shortcut letters, window size; optionally save them */
  void applySettings(boolean save) {
    Break.REAL_PEN = st.realPen; Fracture.ON = st.fracture; cp.Game.AUTO_AIM = st.autoAim; WaterGfx.SMOOTH = st.smoothSea;
    Battle.FIRE_MIN = st.fireMin; Cam.ZOOMK = st.seaZoom; Cam.PANK = st.seaPan; Yard.ZOOMK = st.yardZoom; Yard.PANK = st.yardPan; Crew.FIGHT_SENS = st.fightSens;
    Yard.K_UNDO = st.yardChar("yUndo"); Yard.K_DUP = st.yardChar("yDup"); Yard.K_FIT = st.yardChar("yFit"); Yard.K_MULTI = st.yardChar("yMulti");
    if (st.res != appliedRes) { appliedRes = st.res; try { if (st.res == 3) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode()); else Gdx.graphics.setWindowedMode(Settings.RES[st.res][0], Settings.RES[st.res][1]); } catch (RuntimeException e) { /* headless */ } }
    if (save) { try { Gdx.files.external(SET_FILE).writeString(st.toJson(), false, "UTF-8"); } catch (RuntimeException e) { /* best effort */ } saveInventory(); }
  }

  double saveT; int newsSeen, lastSeason = -1, lastStorm = 0;
  /** the calendar ticks everywhere (menus, shipyard, battle): the rations are eaten, the hungry weaken, and those who cannot bear it any more die */
  void calendar(double dt) {
    Roster R = Roster.R; R.sheltered = battle == null; if (camp != null && mapScr != null && mapScr.ch > 0) R.lat = Math.max(0, Math.min(1, camp.y / mapScr.ch)); if (!mapOpen) R.tick(Math.min(dt, 0.1) / (Settings.DAY_MINUTES[st.dayLen] * 60.0), battle != null && !World.S.over ? World.S.jobQ : null);
    if (!R.ready.isEmpty()) { for (java.util.Map.Entry<Integer, Integer> e : R.ready.entrySet()) invt.cannons[e.getKey()] += e.getValue(); R.ready.clear(); R.dirty = true; saveInventory(); }
    if (camp != null) camp.days = R.day;
    if (World.S != null) { World.S.weather.date = R.day; World.S.weather.setLat(R.lat); } cp.draw.SkyState.daylight = Seasons.daylight(R.lat, R.day);
    int se = Seasons.index(R.day); if (se != lastSeason) { if (lastSeason >= 0 && battle != null) World.S.say("The season turns: " + Seasons.name(R.day) + " begins"); lastSeason = se; }
    if (World.S != null && battle != null) { cp.Weather ww = World.S.weather; int ph = ww.phase == cp.Weather.STORM ? 1 : 0; if (ph == 1 && lastStorm == 0) World.S.say(ww.precip() == 5 ? "Hail!" : ww.kind == cp.Weather.K_MONSOON ? "The monsoon downpour is on us" : ww.kind == cp.Weather.K_OROGRAPHIC ? "The mountain wrings the rain from the wind" : ww.kind == cp.Weather.K_DRIZZLE ? "A cold drizzle sets in" : ww.kind == cp.Weather.K_CONVECTIVE ? "A squall hits, short and violent" : "A front is passing, steady " + ww.precipName()); lastStorm = ph; }
    while (newsSeen < R.news.size()) { String n = R.news.get(newsSeen++); if (battle != null) World.S.say(n); }
    if (newsSeen > R.news.size()) newsSeen = R.news.size();
    saveT += dt; if (saveT > 5) { saveT = 0; saveInventory(); }
  }
  @Override public void render() {
    layout(); double dt = Gdx.graphics.getDeltaTime(); readInput();
    if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) rr.perf = !rr.perf;       // the frame-time overlay (also written to CannonPool_perf.txt)
    calendar(dt);
    if (yard != null || battle != null) rawKey = -1;
    PortScreen.SKY_Q = 2 - st.sky;
    if (yard != null) { yardFrame(dt); rr.render(blank, menu, 0, vx, vy, vw, vh); return; }
    if (duel != null) {      // the duel ring: one against one in a bare room, to try the fighting
      boolean esc = Gdx.input.isKeyPressed(Input.Keys.ESCAPE); in.warp = false; duel.frame(dt, in, esc && !escLatch); escLatch = esc; if (duel.quit) { duel = null; cp.Squad.DUEL = false; return; }
      if (in.warp) { double k = (double) Gdx.graphics.getBackBufferWidth() / Gdx.graphics.getWidth(), H = Gdx.graphics.getBackBufferHeight(); Gdx.input.setCursorPosition((int) Math.round((vx + in.warpX / 1280 * vw) / k), (int) Math.round((H - vy - vh + in.warpY / 720 * vh) / k)); }
      rr.render(duel.scene, duel.ui, duel.t, vx, vy, vw, vh); return;
    }
    if (battle == null) {
      menu.clear(); menu.text(640, 690, 14, "F2: Duel Ring (one against one, to try the fighting)", Ui.CREAM, true); if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) { duel = new DuelRing(); return; } int k = rawKey; rawKey = -1; boolean dn = in.mouse; boolean atPort = menus.screen == Menus.Screen.PORT;
      if (atPort) { List<Gallery.Entry> L = all(); Gallery.Entry ce = camp != null ? campaignShip() : null; menus.portScr.ship = ce != null ? ce.design : L.isEmpty() ? null : L.get(0).design; if (!portSky) { portSky = true; menus.portScr.hour = cp.draw.SkyState.PRESET_HOUR[st.tod >= 5 ? skyRnd.nextInt(5) : st.tod]; } else if (st.timeFlows) menus.portScr.hour = (menus.portScr.hour + Math.min(dt, 0.05) * 24.0 / (Settings.DAY_MINUTES[st.dayLen] * 60.0)) % 24.0; } else portSky = false;
      menus.frame(menu, in.cx, in.cy, dn, dn && !mPrev, Math.signum(in.wheel), k); mPrev = dn;
      if (atPort && menus.screen == Menus.Screen.PORT && menus.portScr.ship != null) rr.render(menus.portScr.scene, menu, World.S == null ? 0 : World.S.t, vx, vy, vw, vh); else rr.render(blank, menu, 0, vx, vy, vw, vh); return;
    }
    boolean esc = Gdx.input.isKeyPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyPressed(Input.Keys.BACK);
    if (mapOpen) { mapFrame(esc); return; }
    if (esc && !escLatch && battle.popT >= 0) { escLatch = true; battle.popT = -1; return; }
    if (esc && !escLatch) { escLatch = true; leaveToMenu(); return; } escLatch = esc;
    battle.useKey = st.key("use");
    in.warp = false; battle.frame(dt, in);
    if (in.warp) { double k = (double) Gdx.graphics.getBackBufferWidth() / Gdx.graphics.getWidth(), H = Gdx.graphics.getBackBufferHeight(); Gdx.input.setCursorPosition((int) Math.round((vx + in.warpX / 1280 * vw) / k), (int) Math.round((H - vy - vh + in.warpY / 720 * vh) / k)); }     // fight mode: the cursor may not leave the hand's reach
    if ("rematch".equals(battle.action)) { if (lastStart != null) lastStart.run(); return; }
    if ("map".equals(battle.action)) { battle.action = null; openMap(); return; }
    if ("exit".equals(battle.action)) { leaveToMenu(); return; }
    battle.scene.skyQ = 2 - st.sky;
    if (st.timeFlows && !battle.holdOpen && !World.S.over) battle.scene.hour = (battle.scene.hour + Math.min(dt, 0.05) * battle.speed * 24.0 / (Settings.DAY_MINUTES[st.dayLen] * 60.0)) % 24.0;
    rr.render(battle.scene, battle.ui, World.S.t, vx, vy, vw, vh);
  }

  @Override public void dispose() { commitInventory(); if (rr != null) rr.dispose(); }
}
