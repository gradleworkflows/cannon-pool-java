package cp.app;

import cp.*;
import cp.draw.*;
import java.util.*;
import static cp.Data.*;
import static cp.Geo.clamp;

/** One battle with its controls: turns the player's input into Game.Input, runs the game, keeps the camera, and draws everything (meshes + HUD) for a renderer. */
public final class Battle {
  public static final double[] BLACK = { 0, 0, 0 }, WHITE = { 255, 255, 255 };
  static final String[] AB = { "ROUND", "HEAVY", "CHAIN", "KEG", "MORTAR", "CARCASS", "BAR", "RODMAN", "JAIVANA", "MALLET" };
  /** the short name on a hotbar slot: the first ten kinds have their own, the later ones show their name cut to fit */
  static Body.Gun firstOf(Body p, int t) { for (Body.Gun c : p.cannons) if (c.type == t) return c; return null; }
  static String abbr(int t) { if (t >= 0 && t < AB.length) return AB[t]; String n = t >= 0 && t < AMMO_ITEMS.length ? AMMO_ITEMS[t].name.toUpperCase(Locale.ROOT) : "?"; int sp = n.indexOf(' '); if (sp > 2 && sp <= 9) n = n.substring(0, sp); return n.length() > 9 ? n.substring(0, 9) : n; }
  static final double[][] AC = { { 170, 176, 184 }, { 107, 113, 124 }, { 207, 208, 230 }, { 201, 138, 58 }, { 224, 102, 74 }, { 255, 165, 48 }, { 201, 207, 224 }, { 176, 132, 90 }, { 160, 138, 112 }, { 212, 98, 58 } };

  public final SceneView scene = new SceneView(); public final Ui ui = new Ui(); public Cam cam;
  public String mineName = "", enemyName = "", action;               // action: "rematch" / "exit" asked by a button
  public boolean aimOn = true; final Aim aim = new Aim();      // the aim lines button
  public boolean hbOpen = true; boolean prevMouse, prevFurl, prevAnchor, exitArmed; double exitT; boolean overlay; double gpT; public List<Integer> gunTypes = new ArrayList<>();
  public boolean vs; public double tGame, tScene;      // milliseconds the last frame spent in the game and in building the meshes

  /** a duel against one mirrored enemy ship */
  public Battle(Design mine, int[] inv, int invCap, Design enemyMirrored, double dist, String mineName, String enemyName) {
    Game.initDuel(mine, inv, invCap, enemyMirrored, dist); vs = true; this.mineName = mineName; this.enemyName = enemyName; start();
    cam = new Cam(clamp(1000 / (dist + 500), Cam.ZMIN, 1)); cam.frame(World.S, World.S.player);
  }
  /** a fleet battle: two lines of ships */
  public Battle(List<Game.Slot> mine, List<Game.Slot> foes, double mid, double gap, int[] inv, int invCap) {
    Game.initFleet(mine, foes, mid, gap, inv, invCap); vs = true; fleet = true; start();
    for (Game.Slot e : mine) if (e.you) mineName = e.name; if (mineName.isEmpty()) mineName = mine.get(0).name;
    enemyName = foes.size() == 1 ? foes.get(0).name : "the enemy fleet"; World.S.msg = "FLEET BATTLE:  " + mine.size() + " against " + foes.size(); World.S.msgT = 4;
    cam = new Cam(clamp(1000 / (World.S.vsSpan + 500), Cam.ZMIN, 1)); cam.frame(World.S, World.S.player);
  }
  /** a fort battle: your fort on its island against enemy ships at the given distances */
  public Battle(cp.Fort fort, List<Game.Slot> foes, double[] dist, int[] inv, int invCap) {
    Game.initFort(fort.toDesign(), foes, dist, inv, invCap); vs = true; fleet = true; start(); mineName = "the fort"; enemyName = foes.size() == 1 ? foes.get(0).name : "the enemy ships";
    World.S.msg = "FORT BATTLE:  " + foes.size() + (foes.size() == 1 ? " ship attacks" : " ships attack"); World.S.msgT = 4; cam = new Cam(clamp(1000 / (World.S.vsSpan + 500), Cam.ZMIN, 1)); cam.frame(World.S, World.S.player);
  }
  public boolean fleet;
  /** the minimum power (0..1 of the power bar) a shot needs; releasing the button before that fires nothing */
  public static double FIRE_MIN = 0.10;
  boolean prevSalv, prevBell, prevBellFog, prevBattle; public Inventory invt = new Inventory(); int dragSlot = -1; public boolean holdOpen; double[] dragAt = new double[2];
  public boolean avail(int slot) { int t = invt.slots[slot]; return t >= 0 && t != Data.KEG && World.S.inv[t] > 0; }
  /** the endless mode: waves of enemies (Game.enemyByWave must be filled) */
  public Battle(Design mine, int[] inv, int invCap) { Game.initEndless(mine, inv, invCap); vs = false; start(); cam = new Cam(1); }
  void start() {
    World S = World.S; S.gunOff = new boolean[CANNONS.length]; S.gunAmmo = World.newGunAmmo(); gpOff = 0; gunTypes.clear();
    for (Body.Gun c : S.player.cannons) if (!gunTypes.contains(c.type)) gunTypes.add(c.type);
  }
  public World S() { return World.S; }

  // ---- layout of the buttons (virtual 1280 x 720)
  static final double EX_X = 1280 - 6 - 90, EX_Y = 6, EX_W = 90, EX_H = 26, AB_W = 100, AB_H = 22, AB_X = 640 - 50, AB_Y = 720 - 26;
  public static final double SL_W = 80, SL_H = 64, SL_G = 4, BAR_W = 10 * SL_W + 9 * SL_G + 10, BAR_X = 640 - BAR_W / 2, BAR_Y = 720 - 30 - SL_H - 10;
  public static final double GP_W = 300, GP_X = 1280 - 8 - GP_W, GP_Y = 40, GH = 24, AR = 28, GROW = 54, GP_MAXH = 400;
  InputState hudIn = new InputState(); public int gpOff;                                                                       // first gun kind shown (the wheel over the panel scrolls it)
  // the right-click list on a gun kind's blue chip: AUTO + every hotbar shot it can fire, scrollable
  public int popT = -1, popOff; public double popX, popY; boolean prevR; public static final int POP_ROWS = 7; public static final double POP_W = 230, POP_RH = 24;
  public java.util.List<Integer> popItems() { java.util.List<Integer> l = new java.util.ArrayList<>(); l.add(-1); l.addAll(gunShots(popT)); return l; }
  public int popVis() { return Math.min(POP_ROWS, popItems().size()); }
  public double popH() { return 8 + popVis() * POP_RH + 8; }
  void popClamp() { popOff = Math.max(0, Math.min(Math.max(0, popItems().size() - popVis()), popOff)); }
  boolean inPop(double x, double y) { return popT >= 0 && Ui.in(x, y, popX, popY, POP_W, popH()); }
  /** a click on the popup: pick the row (the scroll bar column only drags the list) and close it */
  void popTap(double x, double y) { int k = popOff + (int) Math.floor((y - popY - 8) / POP_RH); java.util.List<Integer> l = popItems(); if (k >= popOff && k < popOff + popVis() && k < l.size()) { World.S.gunAmmo[popT] = l.get(k); popT = -1; } }
  /** right click on a chip row of the guns panel opens the list for that gun kind */
  void popOpen(double x, double y) {
    if (!Ui.in(x, y, GP_X, GP_Y, GP_W, gpH())) { popT = -1; return; }
    double rr = y - GP_Y - 8 - GH - AR - 4; gpClamp(); int k = gpOff + (int) Math.floor(rr / GROW);
    if (rr >= 0 && k >= 0 && k < gunTypes.size() && k < gpOff + gpRows() && rr - (k - gpOff) * GROW >= 28 && hasAmmo(gunTypes.get(k))) { popT = gunTypes.get(k); popOff = 0; int sel = World.S.gunAmmo[popT], i = popItems().indexOf(sel); if (i >= 0) popOff = i; popClamp(); popX = Math.max(4, GP_X - POP_W - 6); popY = Math.max(4, Math.min(720 - popH() - 4, GP_Y + 8 + GH + AR + 4 + (k - gpOff) * GROW)); } else popT = -1;
  }
  double gpFull() { return 8 + GH + AR + 4 + gunTypes.size() * GROW + 8; }
  double gpH() { return Math.min(Math.min(GP_MAXH, gpFull()), Math.max(120, 690 - rpH - 8 - GP_Y)); }      // the gun list gives way (it scrolls) when the info panel under it grows
  public int gpRows() { return Math.max(1, (int) ((gpH() - 8 - GH - AR - 4 - 8) / GROW)); }
  void gpClamp() { gpOff = Math.max(0, Math.min(Math.max(0, gunTypes.size() - gpRows()), gpOff)); }
  /** the shots the hotbar holds that this kind of gun can fire */
  /** does the hold have any shot at all that this kind of gun can fire? (if not its row is shown disabled) */
  public boolean hasAmmo(int t) { for (int i = 0; i < AMMO_ITEMS.length; i++) if (i != Data.KEG && World.S.inv[i] > 0 && Data.accepts(CANNONS[t], AMMO_ITEMS[i])) return true; return false; }
  public java.util.List<Integer> gunShots(int t) { java.util.List<Integer> l = new java.util.ArrayList<>(); for (int k = 0; k < invt.slots.length; k++) { int a = invt.slots[k]; if (a >= 0 && a != Data.KEG && a < AMMO_ITEMS.length && World.S.inv[a] > 0 && Data.accepts(CANNONS[t], AMMO_ITEMS[a]) && !l.contains(a)) l.add(a); } return l; }
  /** the next shot for this kind of gun: auto (follows the selected hotbar shot), then each of the hotbar shots it can fire */
  public void cycleGunAmmo(int t, int dir) { World S = World.S; java.util.List<Integer> l = gunShots(t); int cur = S.gunAmmo[t], i = cur < 0 ? -1 : l.indexOf(cur); int n = l.size() + 1, k = ((i + 1 + dir) % n + n) % n; S.gunAmmo[t] = k == 0 ? -1 : l.get(k - 1); }
  static final double TR_X = 52, TR_Y = 6, TR_W = 96, TR_H = 22, SP_X = TR_X + TR_W + 6, SP_W = 70;
  /** time speed-up: 1x, 2x, 3x (the whole simulation: ships, crew, fire, shots, the clock of the day) */
  public int speed = 1;
  /** 2x and 3x run on a budget of real seconds so they cannot be held down: BOOST_MAX of them, spent while the speed is above 1x and not paused, earned back slowly at 1x;
   *  once empty the speed falls to 1x and stays there until BOOST_MIN seconds are back */
  public static final double BOOST_MAX = 50, BOOST_MIN = 8, BOOST_REGEN = 0.2;
  public double boostLeft = BOOST_MAX;
  /** the seconds of boost still allowed; also decides whether the button may go up */
  public boolean boostReady() { return boostLeft >= BOOST_MIN; }
  public void boostTick(double dt, boolean paused) {
    if (paused) return;
    if (speed > 1) { boostLeft = Math.max(0, boostLeft - dt); if (boostLeft <= 0) { speed = 1; World.S.say("Speed boost spent: back to 1x"); } }
    else boostLeft = Math.min(BOOST_MAX, boostLeft + dt * BOOST_REGEN);
  }
  static final double GUI_X = 6, GUI_Y = 6, GUI_W = 40, GUI_H = 22, FL_Y = 34, FL_W = 210; public boolean guiOff;
  double fleetH() { World S = World.S; int n = (S.vsAllies == null ? 0 : S.vsAllies.size()) + (S.vsFoes == null ? 0 : S.vsFoes.size()); return 10 + n * 20 + 4; }
  static final double LP_X = 8, LP_W = 200, LP_H = 162, RP_W = 200, RP_X = 1280 - 8 - 200; double rpH = 100;
  static final double HB_X = 640 - 50 - 110, CR_X = HB_X - 110, RD_X = CR_X - 110, OR_X = 640 - 50 + 110, HM_X = OR_X + 110, SE_X = HM_X + 110;
  /** the ORDERS panel: commands to the crew (powder-keg mines over the bow or stern, call all hands) */
  public boolean ordersOpen; static final double OP_W = 230, OP_H = 360, OP_X = 8, OP_Y = 528 - 8 - OP_H;       // above the hull / crew gauges, clear of the ammo belt
  static final String[] OP_BTN = { "KEG OVER THE BOW", "KEG OVER THE STERN", "CALL ALL HANDS", "CHECK AIM (gunners work out the enemy)", "BATTLE: START (aim at their big guns, fire in range)" };
  static final double[] SHARES = { 0.1, 0.25, 0.5, 0.75, 1.0 };
  /** y of order row k (0..3 buttons, 4 = gun crew share, 5 = best gunners) */
  static double opRow(int k) { return OP_Y + 34 + k * 34; }
  void ordersTap(double x, double y) {
    World S = World.S; Body p = S.player; if (p == null || p.squad == null) return; Squad q = p.squad;
    if (Ui.in(x, y, OP_X + OP_W - 24, OP_Y + 4, 20, 18)) { ordersOpen = false; return; }               // the little X: the panel is closed
    int k = (int) ((y - OP_Y - 34) / 34); if (k < 0 || k > 7) return; boolean left = x < OP_X + OP_W / 2;
    if (k == 2) { q.held = !q.held; q.alarm(q.held || q.alarm && !q.held && false); S.say(q.held ? "All hands on deck!" : "Stand down"); return; }
    if (k == 3) { q.checkAimT = 25; Body fo = Game.targetOf(S, p); if (fo == null) { S.say("Check aim: no target chosen (click the ship at the helm)"); return; }
      int can = 0, n = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { n++; double[] pv = p.cannonPos(g); double a = Math.atan2(fo.y - pv[1], fo.x - pv[0]) / Data.RAD, c = Data.clampAimRel(a, Data.CANNONS[g.type], g.base); if (Math.abs(((c - a + 540) % 360) - 180) < 12) can++; }
      S.say("Gunners check the aim: " + can + " of " + n + " guns can bear on the enemy"); return; }
    if (k == 4) { q.battle = !q.battle; S.say(q.battle ? "Battle! The gun crews lay on the enemy's big guns and fire when in range" : "Battle over: the guns are yours again"); return; }
    if (k == 5) { q.gunMode = (q.gunMode + 1) % 3; if (q.gunMode != 0) { q.battle = false; q.checkAimT = 0; } for (Body.Gun g : p.cannons) g.queued = -1; S.charging = false; S.charge = 0;
      S.say(q.gunMode == 0 ? "Guns: AT TARGET. The crews prepare and fire at will, at the ship you click; no target, no guns" : q.gunMode == 1 ? "Guns: HOLD. Nobody loads, lays or fires until you give the word" : "Guns: READY. The crews load and lay on the mouse; take the helm and fire with the mouse button"); return; }
    if (k == 6) { int i = 0; for (int m = 0; m < SHARES.length; m++) if (Math.abs(SHARES[m] - q.gunShare) < 0.01) i = m; i = Math.max(0, Math.min(SHARES.length - 1, i + (left ? -1 : 1))); q.gunShare = SHARES[i]; S.say("Gun crews: " + (int) Math.round(q.gunShare * 100) + "% of the crew"); return; }
    if (k == 7) { q.gunBest = Math.max(0, Math.min(q.crew.size(), q.gunBest + (left ? -1 : 1))); S.say(q.gunBest == 0 ? "Guns: any sailor" : "Guns: the " + q.gunBest + " best-skilled sailors first"); return; }
    String why = q.orderKeg(k == 0 ? p.facing : -p.facing); S.say(why == null ? "Keg ordered: " + (k == 0 ? "bow" : "stern") : why);
  }
  /** the sailors' names over their heads (when the view is near enough to read them); the captain's orders name them, so they must be seen */
  void drawCrewNames(World S, Body p) {
    if (p == null || p.squad == null || cam.z < 0.7) return;
    for (Crew c : p.squad.crew) { if (c.dead() || !c.visible() || c.sailor == null || c.sailor.name == null || p.squad.net != null && p.squad.showInside && c.layerNo() != p.squad.viewNo()) continue;
      double[] w = p.worldOf(c.x + c.stX, c.y - 36); double sx = 640 + (w[0] - cam.cx) * cam.z, sy = 360 + (w[1] - cam.cy) * cam.z; if (sx < -40 || sx > 1320 || sy < -20 || sy > 740) continue;
      String t = c.sailor.name + (c.layerNo() != p.squad.viewNo() ? " [layer " + (c.layerNo() + 1) + "]" : "") + (c.job != null && c.mode == Crew.M_GUN ? (c.job.aim ? " (aiming)" : " (gun)") : ""); ui.text(sx, sy, 9, t, Ui.CREAM, true); }
  }
  void drawOrders(World S, Body p) {
    ui.plate(OR_X, AB_Y, AB_W, AB_H, new double[] { 43, 95, 143 }, ordersOpen, false, false); ui.text(OR_X + AB_W / 2, AB_Y + 3, 13, "ORDERS", Ui.CREAM, true);
    if (!ordersOpen) return;
    ui.plate(OP_X, OP_Y, OP_W, OP_H, new double[] { 30, 40, 55 }, false, false, false);
    ui.text(OP_X + OP_W / 2, OP_Y + 6, 13, "ORDERS TO THE CREW", Ui.BRASS_HI, true);
    ui.plate(OP_X + OP_W - 24, OP_Y + 4, 20, 18, new double[] { 138, 58, 47 }, false, false, false); ui.text(OP_X + OP_W - 14, OP_Y + 6, 12, "X", Ui.CREAM, true);
    Squad sq = p != null ? p.squad : null; int q = sq != null ? sq.kegQ.size() : 0;
    ui.text(OP_X + OP_W / 2, OP_Y + 22, 10, "powder kegs in the hold: " + S.inv[Data.KEG] + (q > 0 ? "   (ordered " + q + ")" : ""), Ui.CREAM, true);
    for (int k = 0; k < 5; k++) { double by = opRow(k); boolean on = k == 2 && sq != null && sq.held || k == 3 && sq != null && sq.checkAimT > 0 || k == 4 && sq != null && sq.battle; ui.plate(OP_X + 10, by, OP_W - 20, 28, k == 2 ? new double[] { 138, 58, 47 } : new double[] { 43, 95, 143 }, on, false, false); ui.text(OP_X + OP_W / 2, by + 7, k >= 3 ? 10 : 12, k == 2 && on ? "STAND DOWN" : k == 3 && on ? "CHECKING AIM... " + (int) sq.checkAimT + " s" : k == 4 && on ? "BATTLE: END (crews stand down)" : OP_BTN[k], Ui.CREAM, true); }
    { double by = opRow(5); int gm = sq != null ? sq.gunMode : 0; ui.plate(OP_X + 10, by, OP_W - 20, 28, gm == 1 ? new double[] { 138, 58, 47 } : new double[] { 43, 95, 143 }, gm != 0, false, false);
      ui.text(OP_X + OP_W / 2, by + 8, 10, gm == 0 ? "GUNS: AT TARGET (click a ship)" : gm == 1 ? "GUNS: HOLD (nobody loads or fires)" : "GUNS: READY (you lay and fire)", Ui.CREAM, true); }
    for (int k = 6; k <= 7; k++) { double by = opRow(k); ui.plate(OP_X + 10, by, OP_W - 20, 28, new double[] { 70, 80, 60 }, false, false, false);
      String t = k == 6 ? "GUN CREWS   -  " + (sq == null ? 50 : (int) Math.round(sq.gunShare * 100)) + "%  +" : "BEST GUNNERS   -  " + (sq == null || sq.gunBest == 0 ? "any" : String.valueOf(sq.gunBest)) + "  +";
      ui.text(OP_X + OP_W / 2, by + 7, 12, t, Ui.CREAM, true); }
    ui.text(OP_X + OP_W / 2, OP_Y + OP_H - 12, 9, "left half of a row: less, right half: more", Ui.CREAM, true);
  }
  public final CrewScreen crewScr = new CrewScreen(); public boolean crewOpen, seaOpen; String seaDrag = null; boolean pressNow, openedNow;
  List<Integer> holdTypes() { ArrayList<Integer> l = new ArrayList<>(); for (int i = 0; i < World.S.inv.length; i++) if (World.S.inv[i] > 0) l.add(i); return l; }
  // ---- the ship's hold: a full-screen inventory (paused). Ammunition now; food, spices, goods and crew get their own tabs later.
  static final double HS_X = 230, HS_Y = 120, HS_W = 1010, HS_H = 500, HC_W = 480, HC_H = 64, HC_G = 12, CL_X = 540, CL_Y = 640, CL_W = 200, CL_H = 44;
  static final String[] HOLD_TABS = { "AMMUNITION", "GOODS", "CONSUMABLES", "HANDHELD ARMS", "HEAVY ARMAMENT", "EXPERIMENTAL", "EXOTIC" };
  static final String[] HOLD_NOTES = { "", "Trade goods and cargo will be kept here.", "Food, spices and every other consumable will be kept here.", "Swords, pistols and muskets to gear up the crew will be kept here (once crew exist).", "Spare cannons and any heavy armament you can place at the shipyard will be kept here.", "Prototype and test equipment will be kept here.", "Rare and unusual finds will be kept here." };
  public int holdTab, holdOff;      // holdOff: first card shown (the wheel pages through the kinds when more than ten are carried)
  static final int HOLD_PAGE = 10; InputState holdIn;
  double[] holdCard(int k) { return new double[] { HS_X + 20 + (k % 2) * (HC_W + HC_G + 6), HS_Y + 56 + (k / 2) * (HC_H + HC_G) }; }
  static final double HSL_W = 96, HSL_H = 36, HSL_Y = HS_Y + HS_H - 66;
  double[] holdSlot(int k) { return new double[] { HS_X + 20 + k * (HSL_W + 4), HSL_Y }; }
  /** puts the selected kind in hotbar slot k, any place you like (the kind that was there takes the old place of this one) */
  void placeInSlot(int k) { World S = World.S; int t = S.ammo, old = invt.slotOf(t); if (old == k) return; int prev = invt.slots[k]; if (old >= 0) invt.slots[old] = prev; invt.slots[k] = t; S.hbDirty = true; }
  void holdTap(double x, double y) {
    World S = World.S;
    if (Ui.in(x, y, CL_X, CL_Y, CL_W, CL_H)) { holdOpen = false; return; }
    for (int k = 0; k < HOLD_TABS.length; k++) if (Ui.in(x, y, 40, HS_Y + k * 52, 170, 44)) { holdTab = k; return; }
    if (holdTab != 0) return;
    for (int k = 0; k < 10; k++) { double[] c = holdSlot(k); if (Ui.in(x, y, c[0], c[1], HSL_W, HSL_H)) { placeInSlot(k); return; } }
    List<Integer> L = holdTypes();
    for (int k = holdOff; k < L.size() && k < holdOff + HOLD_PAGE; k++) { double[] c = holdCard(k - holdOff); if (Ui.in(x, y, c[0], c[1], HC_W, HC_H)) { S.ammo = L.get(k); S.hbDirty = true; return; } }
  }
  void drawHold(World S) { ui.grey = true; try { drawHold0(S); } finally { ui.grey = false; } }
  void drawHold0(World S) {
    ui.image("bg_hold", 0, 0, 1280, 720, 255); ui.rect(0, 0, 1280, 720, new double[] { 6, 4, 4 }, 120);
    ui.panel(40, 20, 1200, 84, 240); ui.text(640, 28, 28, "SHIP'S HOLD", GOLD, true);
    double used = 0; for (int i = 0; i < S.inv.length; i++) used += S.inv[i] * AMMO_META[i][0];
    ui.text(640, 66, 13, String.format(Locale.ROOT, "space used %.0f of %d units      -      the battle is paused while you look", used, S.invCap), Ui.CREAM, true);
    ui.gauge(340, 86, 600, 10, S.invCap > 0 ? Math.min(1, used / S.invCap) : 0, used > S.invCap * 0.9 ? new double[] { 190, 70, 50 } : new double[] { 200, 150, 60 }, new double[] { 20, 12, 6 }, Ui.BRASS, 1);
    for (int k = 0; k < HOLD_TABS.length; k++) {
      double ty = HS_Y + k * 52; boolean on = k == holdTab;
      ui.plate(40, ty, 170, 44, new double[] { 43, 95, 143 }, on, false, false); ui.text(125, ty + 15, 11.5, HOLD_TABS[k], on ? Ui.CREAM : new double[] { 215, 200, 165 }, true);
    }
    ui.panel(HS_X, HS_Y, HS_W, HS_H, 235); ui.text(HS_X + HS_W / 2, HS_Y + 14, 16, HOLD_TABS[holdTab] + (holdTab == 0 ? "   -   click a type to load it into the guns, then a slot below to put it there" : ""), GOLD, true);
    if (holdTab != 0) { ui.text(HS_X + HS_W / 2, HS_Y + 200, 18, "Nothing here yet.", new double[] { 255, 224, 150 }, true); ui.text(HS_X + HS_W / 2, HS_Y + 232, 14, HOLD_NOTES[holdTab], Ui.CREAM, true); ui.plate(CL_X, CL_Y, CL_W, CL_H, new double[] { 47, 122, 76 }, false, false, false); ui.text(CL_X + CL_W / 2, CL_Y + 12, 20, "CLOSE", Ui.CREAM, true); return; }
    List<Integer> L = holdTypes();
    if (L.isEmpty()) ui.text(HS_X + HS_W / 2, HS_Y + 200, 20, "The hold is empty.", new double[] { 255, 170, 150 }, true);
    if (L.size() > HOLD_PAGE) { holdOff = (int) Math.max(0, Math.min(L.size() - HOLD_PAGE, holdOff + Math.signum(holdIn.wheel) * 2)); holdOff -= holdOff % 2; ui.text(HS_X + HS_W / 2, HS_Y + HS_H - 18, 12, "wheel: more kinds  (" + (holdOff + 1) + "-" + Math.min(L.size(), holdOff + HOLD_PAGE) + " of " + L.size() + ")", new double[] { 220, 205, 160 }, true); } else holdOff = 0;
    for (int k = holdOff; k < L.size() && k < holdOff + HOLD_PAGE; k++) {
      int t = L.get(k); double[] c = holdCard(k - holdOff); int sl = invt.slotOf(t);
      ui.plate(c[0], c[1], HC_W, HC_H, new double[] { 43, 95, 143 }, t == S.ammo, false, false); ui.ammo(t, c[0] + 32, c[1] + HC_H / 2, 46);
      ui.text(c[0] + 56, c[1] + 10, 17, AMMO_ITEMS[t].name, Ui.CREAM, false); ui.text(c[0] + 56, c[1] + 36, 12, String.format(Locale.ROOT, "%.1f units%s", S.inv[t] * AMMO_META[t][0], sl >= 0 ? "      key " + ((sl + 1) % 10) : ""), new double[] { 220, 205, 160 }, false);
      ui.text(c[0] + HC_W - 120, c[1] + 18, 24, "x" + S.inv[t], new double[] { 255, 224, 150 }, false);
    }
    ui.text(HS_X + 20, HSL_Y - 10, 11, "hotbar (keys 1-0): click a slot to put the chosen kind there", new double[] { 220, 205, 160 }, false);
    for (int k = 0; k < 10; k++) { double[] c = holdSlot(k); int t = invt.slots[k]; boolean has = t >= 0 && t != Data.KEG && t < AMMO_ITEMS.length && S.inv[t] > 0;
      ui.plate(c[0], c[1], HSL_W, HSL_H, new double[] { 43, 95, 143 }, has && t == S.ammo, false, false); ui.text(c[0] + 10, c[1] + 4, 10, String.valueOf((k + 1) % 10), new double[] { 255, 224, 150 }, false);
      if (has) { ui.ammo(t, c[0] + 26, c[1] + HSL_H / 2, 24); ui.text(c[0] + 62, c[1] + 11, 12, abbr(t), Ui.CREAM, true); } }
    ui.plate(CL_X, CL_Y, CL_W, CL_H, new double[] { 47, 122, 76 }, false, false, false); ui.text(CL_X + CL_W / 2, CL_Y + 12, 20, "CLOSE", Ui.CREAM, true);
  }
  int slotAt(double x, double y) { if (!hbOpen || !Ui.in(x, y, BAR_X, BAR_Y, BAR_W, SL_H + 10)) return -1; int i = (int) ((x - BAR_X - 5) / (SL_W + SL_G)); return i >= 0 && i < 10 ? i : -1; }
  /** the BOARD button shows whenever an enemy is afloat and within boarding range and somebody can go */
  boolean raidOn() { World S = World.S; return !S.over && Raid.target(S, S.player) != null; }
  boolean overUi(double x, double y) {
    if (inPop(x, y)) return true;
    if (!guiOff && raidOn() && Ui.in(x, y, RD_X, AB_Y, AB_W, AB_H)) return true;
    if (!guiOff && (Ui.in(x, y, OR_X, AB_Y, AB_W, AB_H) || ordersOpen && Ui.in(x, y, OP_X, OP_Y, OP_W, OP_H))) return true;
    if (!guiOff && capSquad(World.S) != null && Ui.in(x, y, HM_X, AB_Y, AB_W, AB_H)) return true;
    if (!guiOff && !campaign && Ui.in(x, y, SE_X, AB_Y, AB_W, AB_H)) return true;      // the SEA tab (it was missing here, so a click on it never counted as a click on the interface)
    if (holdOpen || crewOpen || seaOpen) return true; if (!guiOff && (Ui.in(x, y, HB_X, AB_Y, AB_W, AB_H) || Ui.in(x, y, CR_X, AB_Y, AB_W, AB_H))) return true; if (dragSlot >= 0) return true;
    if (Ui.in(x, y, GUI_X, GUI_Y, GUI_W, GUI_H)) return true; if (guiOff) return false;
    if (Ui.in(x, y, TR_X, TR_Y, TR_W, TR_H) || Ui.in(x, y, SP_X, TR_Y, SP_W, TR_H)) return true;
    if (campaign && cartoRoom() == null && Ui.in(x, y, CH_X, TR_Y, CH_W, TR_H)) return true;
    if (campaign && Ui.in(x, y, CO_X, CO_Y, CO_W, CO_H)) return true;
    if (fleet && Ui.in(x, y, 8, FL_Y, FL_W, fleetH())) return true;
    if (Ui.in(x, y, LP_X, 690 - LP_H, LP_W, LP_H) || Ui.in(x, y, RP_X, 690 - rpH, RP_W, rpH)) return true;
    if (Ui.in(x, y, EX_X, EX_Y, EX_W, EX_H) || Ui.in(x, y, AB_X, AB_Y, AB_W, AB_H) || Ui.in(x, y, GP_X, GP_Y, GP_W, gpH())) return true;
    return hbOpen && Ui.in(x, y, BAR_X, BAR_Y, BAR_W, SL_H + 10);
  }

  /** one frame: input -> game -> camera -> meshes -> HUD */
  public void frame(double dt, InputState in) {
    Aim.step = Aim.step * 0.9 + 0.1 * Math.min(dt, 0.05);       // the aim lines follow the frame time of the machine
    World S = World.S; S.catchUp = dt > 0.05 ? Math.min(dt, 0.25) / 0.05 : 1; dt = Math.min(dt, 0.05); S.t += dt; cp.draw.FightPuppet.tick(dt); if (S.msgT > 0) S.msgT -= dt; S.pumpMourn();
    invt.arrange(S.inv); if (S.inv[S.ammo] <= 0) for (int k = 0; k < 10; k++) if (avail(k)) { S.ammo = invt.slots[k]; S.hbDirty = true; break; }
    boolean press = in.mouse && !prevMouse, rel = !in.mouse && prevMouse; prevMouse = in.mouse;
    if (dragSlot >= 0) { dragAt[0] = in.cx; dragAt[1] = in.cy; if (rel) { int j = slotAt(in.cx, in.cy); if (j >= 0 && j != dragSlot) { int t = invt.slots[dragSlot]; invt.slots[dragSlot] = invt.slots[j]; invt.slots[j] = t; } else if (j == dragSlot && avail(j)) { S.ammo = invt.slots[j]; S.hbDirty = true; } dragSlot = -1; } }
    if (S.over) { holdOpen = false; crewOpen = false; seaOpen = false; } pressNow = press && !openedNow; openedNow = false;
    if (in.hideGui) guiOff = !guiOff;
    boolean rpress = in.rmouse && !prevR; prevR = in.rmouse;
    if (holdOpen || crewOpen || S.over || guiOff) popT = -1;
    boolean hover = overUi(in.cx, in.cy);
    if (popT >= 0) { if (press) { if (inPop(in.cx, in.cy)) popTap(in.cx, in.cy); else popT = -1; press = false; } else if (rpress) popOpen(in.cx, in.cy); rpress = false; }
    else if (rpress && hover) popOpen(in.cx, in.cy);
    if (press && hover) tap(in.cx, in.cy);
    if (selMode) { if (S.over || S.player == null || S.player.squad == null) selMode = false; else { if (press && !hover) selClick(S, in.cx, in.cy); press = false; } }
    if (exitArmed && S.t - exitT > 2.5) exitArmed = false;
    boolean furlEdge = in.furl && !prevFurl; prevFurl = in.furl; boolean anchorEdge = in.anchor && !prevAnchor; prevAnchor = in.anchor; boolean salvEdge = in.salvage && !prevSalv; prevSalv = in.salvage;
    Game.Input gi = new Game.Input(); gi.dirIn = (in.right ? 1 : 0) - (in.left ? 1 : 0); gi.furlEdge = furlEdge; gi.anchorEdge = anchorEdge; gi.salvageEdge = salvEdge; gi.mouseDown = in.mouse && !selMode; gi.uiHover = hover;
    captainControls(S, in, gi, press, hover);
    gi.ammoKey = in.digit >= 0 && avail(in.digit) ? invt.slots[in.digit] : -1; gi.fireMin = FIRE_MIN; gi.aimX = cam.worldX(in.cx); gi.aimY = cam.worldY(in.cy); gi.noAim = in.cx == 0 && in.cy == 0;
    long q0 = System.nanoTime(); boolean paused = (holdOpen || crewOpen || seaOpen) && !S.over; boostTick(dt, paused || S.over); if (!paused) { Game.update(dt, gi); for (int sp = 1; sp < speed && !S.over; sp++) { S.t += dt; gi.furlEdge = false; gi.anchorEdge = false; gi.salvageEdge = false; Game.update(dt, gi); } } tGame = (System.nanoTime() - q0) / 1e6;
    if (campaign && camp != null && map != null && !paused && !S.over && S.player != null) {       // sailing by hand: the ship's run along the screen is a run along the compass heading on the chart
      if (in.headL ^ in.headR) { S.heading += (in.headR ? 1 : -1) * Voyage.TURN * dt; camp.heading = S.heading = (S.heading % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI); }
      { double vs = Math.abs(S.player.vx); if (vs > 20) camp.cruise = vs > camp.cruise ? vs : camp.cruise + (vs - camp.cruise) * Math.min(1, dt / 60); }       // what this ship really does under way (load, damage, wind in the sails)
      Waves.volcanoDist = Math.hypot(camp.x - 1650, camp.y - 1298);      // the Isle of Ashes
      map.ensureBathy(); S.floorM = map.bathy.at(camp.x, camp.y); S.pit = Math.hypot(camp.x - 2250, camp.y - 1480) < 190;      // what swims here depends on the depth under the ship, and Leviathan's Rest has its own
      double px = S.player.x; if (!Double.isNaN(lastPX)) { double d0 = px - lastPX; if (Math.abs(d0) < 400) voyAcc += d0; voyT += dt; if (voyT >= 1.0) { double d = voyAcc; voyAcc = 0; voyT = 0; voy.step(camp, map, S.heading, d); camp.hour = scene.hour;
        if (voy.blocked) { S.player.vx = 0; if (S.msgT <= 0 || S.t - landT > 3) { landT = S.t; S.say("Land ahead: the way along this heading is shoal water. Turn the heading with , and ."); } }
        if (voy.enteredSea) S.say(voy.note); if (voy.changedDanger) S.weather.place(camp.x, camp.y, map.cw, map.ch, voy.danger, map.coastAt(camp.x, camp.y), map.peakAt(camp.x, camp.y)); } } lastPX = px; }
    Squad.DARK = scene.sky ? cp.draw.Lights.dark(scene.hour) : 1; cp.draw.SailLight.setSun(scene.sky ? scene.hour : 12);
    if (campaign && camp != null && map != null && Climate.ON && Climate.WORLD == null && !S.over) { Climate cl = map.climate(7919, Roster.R.day); if (Roster.R.day > cl.t) { cl.t = Roster.R.day - 6; cl.advance(6); } }       // the chart's weather is made once, at the first sea
    if (campaign && camp != null && Climate.ON && Climate.WORLD != null && !paused && !S.over) {       // the chart's weather runs on; once a second the air over the ship is read into the local weather
      seaDay += dt * speed / Climate.DAY_SEC; simT += dt; if (simT >= 1) { simT = 0; Climate cl = Climate.WORLD; double want = Roster.R.day + seaDay; if (want > cl.t) cl.advance(want - cl.t); S.weather.feed(cl.at(camp.x, camp.y)); } }
    cp.ShipBell.hour = scene.sky ? scene.hour : -1; cp.ShipBell.fog = S.weather != null ? S.weather.fog : 0;
    Factions.load(cp.draw.Art.text("factions_map.json")); Factions.REGION = campaign && voy != null && voy.sea != null && !voy.sea.isEmpty() ? voy.sea : null;
    { boolean yE = in.flagKey && !prevFlagKey; prevFlagKey = in.flagKey; if (yE && !paused && S.player != null && !S.over) Factions.next(S); }
    { boolean gE = in.gunSel && !prevGunSel; prevGunSel = in.gunSel; if (gE && !paused && S.player != null && S.player.squad != null && !S.over) gunSelKey(S); }
    { boolean btE = in.battleKey && !prevBattle; prevBattle = in.battleKey; if (btE && !paused && S.player != null) { S.player.battle = !S.player.battle; S.say(S.player.battle ? "Battle stations! Run out the guns!" : "Stand down. Guns pulled in, lids shut."); } }
    { boolean bE = in.bell && !prevBell, fE = in.bellFog && !prevBellFog; prevBell = in.bell; prevBellFog = in.bellFog; if ((bE || fE) && !paused && S.player != null) ringKey(S, fE); }
    if (!S.lootGot.isEmpty()) { if (Roster.R != null) cp.Loot.award(new java.util.ArrayList<>(S.lootGot), invt); S.lootGot.clear(); }
    if (!paused) cp.audio.BattleAudio.step(S, cam.cx, 640 / Math.max(0.05, cam.z));
    if (!paused && !S.over) { for (int sp = 0; sp < speed; sp++) S.weather.step(dt, scene.hour); S.water.waveK = S.weather.waveK(); if (S.weather.fresh) { S.weather.fresh = false; if (S.weather.boltAge < 0.2) Lightning.resolve(S, S.weather, cam.cx, cam.z, S.weather.rnd); } }
    if (cam.update(dt, S.player, in, hover)) S.say("Camera recentred");
    { Body pb = S.player; Squad fq = pb == null ? null : pb.squad; boolean fg = fq != null && fq.capFight && fq.captain != null && !fq.captain.dead() && !fq.helm; double fx = 0, fy = 0, span = 120;
      if (fg) { Crew cp0 = fq.captain, nf = null; double bd = 1e18; if (fq.foe != null) for (Crew e : fq.foe.crew) { if (e.dead()) continue; double d = Math.abs(e.x - cp0.x); if (d < bd) { bd = d; nf = e; } }
        double[] a = pb.worldOf(cp0.x, cp0.y - 30); fx = a[0]; fy = a[1]; if (nf != null && bd < 400) { double[] b2 = pb.worldOf(nf.x, nf.y - 30); fx = (a[0] + b2[0]) / 2; fy = (a[1] + b2[1]) / 2; span = Math.hypot(a[0] - b2[0], a[1] - b2[1]); } }
      cam.fightView(dt, fg, pb, fx, fy, span); }
    if (S.sea.cinematic > 0 && !paused) cam.z += (Math.max(Cam.ZMIN, 0.1) - cam.z) * Math.min(1, dt * 0.9) * S.sea.cinematic;      // the Colossus rises: the camera pulls back to take it in
    S.camX = cam.cx; S.camZ = cam.z;
    q0 = System.nanoTime(); for (int sp = 0, n = paused || S.over ? 1 : speed; sp < n; sp++) scene.update(S, paused ? 0 : dt, cam.cx, cam.cy, 1280 / cam.z, 720 / cam.z, cam.z); tScene = (System.nanoTime() - q0) / 1e6;
    if (S.over) { S.overT += dt; if (S.overT > (("nofloat").equals(S.result) ? 0.3 : 1.2)) overlay = true; if (in.restart) action = "rematch"; }
    drawUi(in); if (seaOpen && !S.over) seaFrame(in, S, press);
  }
  // ---- the captain: at the helm the keys and mouse are the ship's (sail, furl, fire); away from it he walks (A D, W S on stairs, Shift runs) and the left button is his sword
  boolean prevHelmKey;
  // ---- the campaign at sea: the cartography room holds the chart table; an arrow leads the new captain there
  public Campaign camp; public MapScreen map; public final Voyage voy = new Voyage(); double lastPX = Double.NaN, landT = -9, voyAcc, voyT, seaDay, simT;
  public boolean campaign, arrowOn; boolean saidArrow; static final double CH_X = SP_X + SP_W + 6, CH_W = 84;
  public Design.Room cartoRoom() { Body p = World.S == null ? null : World.S.player; if (p == null || p.idz == null) return null; for (Design.Room r : p.idz.rooms) if ("cartography".equals(r.type)) return r; return null; }
  boolean inCarto(Squad sq) { Design.Room r = cartoRoom(); return r != null && sq != null && !sq.helm && (r.contains(sq.captain.x, sq.captain.y) || r.contains(sq.captain.x, sq.captain.y - 24)); }
  // the compass: the heading, the sea and the wind on the chart (click the arrows, or hold , and . to turn)
  static final double CO_X = CH_X + CH_W + 6, CO_Y = TR_Y, CO_W = 380, CO_H = TR_H;
  void compassHud(World S) {
    ui.plate(CO_X, CO_Y, CO_W, CO_H, new double[] { 43, 95, 143 }, false, false, false);
    ui.text(CO_X + 12, CO_Y + 3, 13, "<", Ui.CREAM, false); ui.text(CO_X + CO_W - 18, CO_Y + 3, 13, ">", Ui.CREAM, false);
    ui.text(CO_X + CO_W / 2, CO_Y + 4, 11, "HDG " + Voyage.degrees(S.heading) + " " + Voyage.name(S.heading) + "   " + (voy.sea.isEmpty() ? "" : voy.sea + " (" + voy.danger + ")   ") + "wind " + Game.compass(S.windAng), Ui.CREAM, true);
  }
  void campaignHud(World S) {
    if (!campaign) return; compassHud(S); Squad sq = capSquad(S); Design.Room r = cartoRoom();
    if (r == null) { ui.plate(CH_X, TR_Y, CH_W, TR_H, new double[] { 47, 122, 76 }, false, false, false); ui.text(CH_X + CH_W / 2, TR_Y + 4, 12, "CHART", Ui.CREAM, true); return; }
    if (!saidArrow && arrowOn) { saidArrow = true; S.say("Night at sea, no sail in sight. Go and see the cartographer: follow the arrow (leave the helm first)"); }
    if (inCarto(sq)) { ui.plate(520, 636, 240, 40, new double[] { 90, 90, 90 }, false, false, false); ui.text(640, 646, 17, Settings.keyName(useKey) + "   Study the chart", Ui.CREAM, true); return; }
    if (!arrowOn) return;
    double[] w = S.player.worldOf((r.x0 + r.x1) / 2, (r.y0 + r.y1) / 2); double sx = 640 + (w[0] - cam.cx) * cam.z, sy = 360 + (w[1] - cam.cy) * cam.z, bob = Math.sin(S.t * 5) * 6;
    double[] col = { 255, 214, 90 };
    if (sx > 60 && sx < 1220 && sy > 90 && sy < 640) { double ty = sy - 40 + bob; ui.rects.fill(new double[][] { { sx - 16, ty - 28 }, { sx + 16, ty - 28 }, { sx, ty } }, col[0], col[1], col[2], 255); ui.rect(sx - 6, ty - 56, 12, 30, col, 255); ui.text(sx, ty - 78, 15, "CARTOGRAPHY ROOM", col, true); }
    else { double a = Math.atan2(sy - 360, sx - 640), ex = 640 + Math.cos(a) * 540, ey = 360 + Math.sin(a) * 280, c = Math.cos(a), s = Math.sin(a);
      ui.rects.fill(new double[][] { { ex + c * 26, ey + s * 26 }, { ex - c * 14 - s * 18, ey - s * 14 + c * 18 }, { ex - c * 14 + s * 18, ey - s * 14 - c * 18 } }, col[0], col[1], col[2], 255); ui.text(ex - c * 60, ey - s * 40 - 8, 14, "CARTOGRAPHY ROOM", col, true); }
  }
  // ---- the weapon rack (optional furniture): the captain, standing at it, changes his weapon among the ones in the stores
  Design.Furn nearRack(Squad sq) {
    if (sq == null || sq.captain == null || sq.helm || sq.body == null || sq.body.idz == null) return null; Crew c = sq.captain;
    for (Design.Furn f : sq.body.idz.furn) if (f.t.equals("weapon_rack") && Math.abs(c.x - f.x) < 34 && Math.abs(c.y - f.y) < 24) return f; return null;
  }
  List<Weapon> rackChoices(Crew c) { ArrayList<Weapon> l = new ArrayList<>(); for (Weapon w : Weapon.all()) if (!w.prop && (Roster.R.stock(w.id) > 0 || w == c.main)) l.add(w); return l; }
  void rackCycle(Squad sq) {
    Crew c = sq.captain; List<Weapon> l = rackChoices(c); if (l.isEmpty()) { World.S.say("The rack is empty: no weapons in the stores"); return; }
    int i = l.indexOf(c.main), n = i + 1 >= l.size() ? -1 : i + 1; Weapon w = n < 0 ? null : l.get(n);
    if (c.main != null && Roster.R != null) Roster.R.stock.merge(c.main.id, 1, Integer::sum); if (w != null) Roster.R.stock.merge(w.id, -1, Integer::sum); Roster.R.dirty = true;
    c.arm(w, c.off); World.S.say(w == null ? "Bare hands" : "Weapon: " + w.name);
  }
  void rackHud(World S) {
    Squad sq = capSquad(S); if (nearRack(sq) == null || holdOpen || crewOpen) return; Weapon cur = sq.captain.main;
    ui.plate(500, 636, 280, 40, new double[] { 90, 90, 90 }, false, false, false); ui.text(640, 646, 16, Settings.keyName(useKey) + "   Weapon: " + (cur == null ? "bare hands" : cur.name) + "  (next)", Ui.CREAM, true);
  }
  public int useKey = com.badlogic.gdx.Input.Keys.G;
  /** the captain is alive and away from the wheel: the keys are his */
  public boolean walking() { World S = World.S; Squad q = S == null ? null : capSquad(S); return q != null && !q.helm; }
  /** attack key i -> the sword attack it throws (see Crew.startSwing): Q overhead, E slash, R thrust, T backhand, F rising, C pommel */
  static final int[] ATK_VARIANT = { 1, 0, 2, 3, 4, 5 };
  Squad capSquad(World S) { Body p = S.player; return p != null && p.squad != null && p.squad.captain != null && !p.squad.captain.dead() ? p.squad : null; }
  /** the wheel on the screen, or null */
  double[] wheelScreen(World S, Squad sq) { if (sq == null || sq.wheelNode < 0) return null; double[] n = sq.nav.nodes.get(sq.wheelNode), w = S.player.worldOf(n[0], n[1] - 40); return new double[] { 640 + (w[0] - cam.cx) * cam.z, 360 + (w[1] - cam.cy) * cam.z }; }
  public boolean nearWheel(Squad sq) { Crew c = sq.captain; if (c.sq != sq) return false; double[] n = sq.nav.nodes.get(sq.wheelNode); return Math.abs(c.x - n[0]) < 46 && Math.abs(c.y - n[1]) < 20; }
  void toggleHelm(World S, Squad sq) {
    if (S.over) return;
    if (sq.helm) { sq.helm = false; S.charging = false; S.charge = 0; if (S.player != null) for (Body.Gun qg : S.player.cannons) qg.queued = -1;      // leaving the helm cancels any volley still waiting for its guns to be aimed
         S.say("You leave the helm: walk, W S on stairs; left button = slash; Q E R T F C = sword attacks (remap in Controls)"); return; }
    if (!nearWheel(sq)) { S.say("Walk to the wheel to take the helm"); return; }
    sq.helm = true; sq.captain.helmLock = true; S.say("At the helm: the ship's controls are yours");
  }
  void captainControls(World S, InputState in, Game.Input gi, boolean press, boolean hover) {
    Squad sq = capSquad(S); if (sq == null) return;
    boolean edge = in.helm && !prevHelmKey; prevHelmKey = in.helm; if (edge && !holdOpen && !crewOpen) toggleHelm(S, sq);
    if (press && !hover && !sq.helm && !holdOpen && !crewOpen) { double[] w = wheelScreen(S, sq); if (w != null && Math.hypot(in.cx - w[0], in.cy - w[1]) < 26 * Math.max(0.7, cam.z) + 12) { toggleHelm(S, sq); press = false; } }
    sq.wheelTurn = gi.dirIn;
    if (in.use && !holdOpen && !crewOpen && !S.over && !sq.helm && sq.captain != null && !sq.captain.dead()) { if (sq.captain.sq != sq) { if (sq.captainBack()) in.use = false; } else if (raidOn() && sq.captainRaid(Raid.target(S, S.player))) in.use = false; }      // E at the rail: over to the enemy deck, and back
    if (campaign && in.use && !holdOpen && !crewOpen && !S.over) { if (inCarto(sq)) action = "map"; else if (cartoRoom() != null) S.say("The chart table is in the cartography room: leave the helm and walk there"); }
    if (in.use && !holdOpen && !crewOpen && !S.over && nearRack(sq) != null) rackCycle(sq);
    if (sq.helm) return;
    gi.dirIn = 0; gi.furlEdge = false; gi.mouseDown = false; sq.wheelTurn = 0;
    { Body pb = S.player; boolean ok = pb != null && !(in.cx == 0 && in.cy == 0); sq.capAimOn = ok; sq.capHold = in.mouse && !hover && !holdOpen && !crewOpen; if (ok) { double[] l = pb.localOf(cam.worldX(in.cx), cam.worldY(in.cy)); sq.capAimX = l[0]; sq.capAimY = l[1]; }
      if (in.fight && !hover && !holdOpen && !crewOpen) sq.capFight = !sq.capFight; if (in.grip && sq.capFight && sq.captain != null && !holdOpen && !crewOpen) sq.captain.cycleGrip(); if (sq.captain == null || sq.captain.dead() || sq.helm) sq.capFight = false; sq.capGuard = in.rmouse && sq.capFight && !hover && !holdOpen && !crewOpen;
      if (ok && sq.capFight && !Crew.CURSOR_LEAD) { double[] c = sq.captain.fightClamp(sq.capAimX, sq.capAimY); if (c[2] > 0) { sq.capAimX = c[0]; sq.capAimY = c[1]; double[] w = pb.worldOf(c[0], c[1]); in.warp = true; in.warpX = 640 + (w[0] - cam.cx) * cam.z; in.warpY = 360 + (w[1] - cam.cy) * cam.z; } } 
      if (!guiOff && sq.capFight && sq.captain != null) { ui.plate(540, 604, 200, 24, new double[] { 90, 60, 40 }, false, false, false); ui.text(640, 609, 14, "Fight: " + sq.captain.gripName() + "   stamina " + (int) Math.round(sq.captain.fStam * 100) + "%", Ui.CREAM, true); } }
    sq.capDx = (in.walkR ? 1 : 0) - (in.walkL ? 1 : 0); sq.capDy = (in.down ? 1 : 0) - (in.up ? 1 : 0); sq.capRun = in.run;
    if (in.jump && !holdOpen && !crewOpen) sq.capJump = true; if (in.use && !holdOpen && !crewOpen) sq.capUse = true;
    if (!holdOpen && !crewOpen) { for (int i = 0; i < 6; i++) if (in.atk[i]) sq.capAtk = ATK_VARIANT[i]; if (sq.capAtk < 0 && press && !hover) sq.capAtk = in.up ? 1 : in.down ? 2 : 0; }
  }
  /** a weapon changed on the crew screen: the sailors of the ship take it at once */
  void rearm() { Body p = World.S.player; if (p == null || p.squad == null) return; for (Crew c : p.squad.everyone()) if (c.sailor != null && !c.dead()) c.arm(c.sailor.mainW(), c.sailor.offW()); }
  public void tap(double x, double y) {
    World S = World.S;
    if (holdOpen) { holdTap(x, y); return; }
    if (crewOpen) return;
    if (Ui.in(x, y, GUI_X, GUI_Y, GUI_W, GUI_H)) { guiOff = !guiOff; return; }
    if (guiOff) return;
    if (Ui.in(x, y, TR_X, TR_Y, TR_W, TR_H)) { aimOn = !aimOn; return; }
    if (campaign && Ui.in(x, y, CO_X, CO_Y, CO_W, CO_H)) { if (x < CO_X + 40) camp.heading = World.S.heading = ((World.S.heading - Math.PI / 4) % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI); else if (x > CO_X + CO_W - 40) camp.heading = World.S.heading = (World.S.heading + Math.PI / 4) % (2 * Math.PI); return; }
    if (campaign && cartoRoom() == null && Ui.in(x, y, CH_X, TR_Y, CH_W, TR_H)) { action = "map"; return; }
    if (Ui.in(x, y, SP_X, TR_Y, SP_W, TR_H)) { if (speed == 3) speed = 1; else if (!boostReady()) { speed = 1; S.say(String.format(Locale.ROOT, "Speed boost recharging: %.0f s until it can be used", BOOST_MIN - boostLeft)); return; } else speed++; S.say("Speed " + speed + "x" + (speed > 1 ? String.format(Locale.ROOT, " (%.0f s of boost left)", boostLeft) : "")); return; }
    if (Ui.in(x, y, EX_X, EX_Y, EX_W, EX_H)) { if (!exitArmed) { exitArmed = true; exitT = S.t; } else action = "exit"; return; }
    if (Ui.in(x, y, AB_X, AB_Y, AB_W, AB_H)) { hbOpen = !hbOpen; return; }
    if (Ui.in(x, y, OR_X, AB_Y, AB_W, AB_H)) { ordersOpen = !ordersOpen; return; }
    { Squad cs = capSquad(S); if (cs != null && Ui.in(x, y, HM_X, AB_Y, AB_W, AB_H)) { toggleHelm(S, cs); return; } }
    if (ordersOpen && Ui.in(x, y, OP_X, OP_Y, OP_W, OP_H)) { ordersTap(x, y); return; }
    if (!campaign && Ui.in(x, y, SE_X, AB_Y, AB_W, AB_H)) { seaOpen = !seaOpen; seaDrag = null; return; }
    if (Ui.in(x, y, HB_X, AB_Y, AB_W, AB_H)) { holdOpen = !holdOpen; return; }
    if (raidOn() && Ui.in(x, y, RD_X, AB_Y, AB_W, AB_H)) { Squad rs = capSquad(World.S); if (rs != null && rs.boarders() > 0) Game.retreat(); else Game.raid(); return; }
    if (Ui.in(x, y, CR_X, AB_Y, AB_W, AB_H)) { crewOpen = true; openedNow = true; crewScr.atSea = true; crewScr.tab = 0; crewScr.sel = -1; Body pl = S.player; crewScr.cap = pl != null && pl.squad != null ? pl.squad.everyone().size() : 0; crewScr.changed = this::rearm; return; }
    if (hbOpen && Ui.in(x, y, BAR_X, BAR_Y, BAR_W, SL_H + 10)) { int i = slotAt(x, y); if (i >= 0 && avail(i)) dragSlot = i; else if (i >= 0) dragSlot = -1; return; }
    if (Ui.in(x, y, GP_X, GP_Y, GP_W, gpH())) {
      double ry = y - GP_Y - 8 - GH;
      if (ry >= 0 && ry < AR) { boolean anyOn = false; for (int t : gunTypes) if (!S.gunOff[t]) anyOn = true; for (int t : gunTypes) S.gunOff[t] = anyOn; return; }
      gpClamp(); double rr = ry - AR - 4; int k = gpOff + (int) Math.floor(rr / GROW);
      if (rr >= 0 && k >= 0 && k < gunTypes.size() && k < gpOff + gpRows()) { double sub = rr - (k - gpOff) * GROW; int t = gunTypes.get(k); if (sub >= 28) { if (hasAmmo(t)) cycleGunAmmo(t, 1); } else S.gunOff[t] ^= true; }
    }
  }
  /** the alive/total (+ ready) text of a gun row: it must fit its box, so a long one drops 'rdy' and then ends in ... */
  static String cnt(int alive, int all, int ready, boolean off) { String t = alive + "/" + all + (off || alive == 0 ? "" : " r" + ready); if (t.length() > 8) t = alive + "/" + all; if (t.length() > 8) t = t.substring(0, 5) + "..."; return t; }
  static String bar(double v, int n) { int k = (int) Math.round(clamp(v, 0, 1) * n); StringBuilder b = new StringBuilder(); for (int i = 0; i < n; i++) b.append(i < k ? '#' : '.'); return b.toString(); }
  /** the captain rings: the hour (its strikes) or the fog signal, by his own hand under a bell's rope, otherwise a sailor is sent */
  void ringKey(World S, boolean fogSig) {
    cp.Squad sq = S.player.squad; if (!cp.ShipBell.has(sq)) { S.say("This ship has no bell."); return; }
    double h = cp.ShipBell.hour; double half = h < 0 ? 4 : Math.floor(h * 2) / 2; int n = cp.ShipBell.count(half <= 0 ? 24 : half); if (n <= 0) n = 4; cp.ShipBell.Pat p = fogSig ? cp.ShipBell.fog() : cp.ShipBell.watch(n);
    S.say(cp.ShipBell.ringByHand(sq, p) ? (fogSig ? "You ring the fog signal." : "You ring " + n + " bells.") : (fogSig ? "A sailor is sent to ring the fog signal." : "A sailor is sent to ring " + n + " bells."));
  }
  public String hudText() {
    World S = World.S; Body p = S.player; StringBuilder h = new StringBuilder(); int guns = 0, on = 0, ready = 0; for (Body.Gun c : p.cannons) if (c.alive) { guns++; if (S.gunOn(c)) { on++; if (c.cd <= 0) ready++; } }
    h.append("FOOD  ").append((int) Roster.R.feedTotal()).append(" sailor-days (").append(CrewScreen.days(Roster.R.foodDays())).append(")   juice ").append((int) Roster.R.citrus).append("\n"); h.append("CREW  ").append(bar(S.crewFrac, 20)).append("  ").append(Math.round(S.crewFrac * 100)).append("%\n"); h.append("HULL  ").append(bar(Combat.hullFrac(p), 20)).append("  ").append(Math.round(Combat.hullFrac(p) * 100)).append("%   guns: ").append(guns); if (on != guns) h.append(" (").append(on).append(" on)"); h.append("\n");
    if (p.leaks != null && !p.leaks.isEmpty()) h.append("WATER ").append(bar(p.water / Math.max(0.01, p.wres), 20)).append("  ").append(Math.round(100 * p.water / Math.max(0.01, p.wres))).append("%   leaks: ").append(p.leaks.size()).append(p.wetLeaks != 0 ? " (" + p.wetLeaks + " under water!)" : "").append("\n");
    h.append("POWER ").append(bar(S.charge, 20)).append(S.charging && S.chargeT != 0 ? String.format(Locale.ROOT, " %.1fs", S.chargeT) : "").append("   firing now: ").append(ready).append(" ready of ").append(on).append(" on\n");
    h.append("AMMO  [").append(S.ammo + 1).append(":").append(AMMO_ITEMS[S.ammo].name).append("] x").append(S.inv[S.ammo]).append("   (keys 1-9 and 0, or the ammo bar below)\n");
    if (S.vsEnemy != null || vs) { Body e = S.vsEnemy; int eg = 0; if (e != null) for (Body.Gun c : e.cannons) if (c.alive) eg++; h.append("ENEMY ").append(bar(e != null ? Combat.hullFrac(e) : 0, 20)).append("  ").append(Math.round(100 * (e != null ? Combat.hullFrac(e) : 0))).append("%   guns: ").append(eg).append("\n"); }
    else h.append("SCORE ").append(S.score).append("   WAVE ").append(S.wave).append("   GOLD ").append(S.gold).append("\n");
    int masts = 0; for (Mast k : p.masts) if (k.alive) masts++;
    h.append("WIND  ").append(S.wind.dir > 0 ? ">>>" : "<<<").append(" ").append(String.format(Locale.ROOT, "%.1f", S.wind.speed)).append(S.windFade ? " (shifting)" : "").append("   sails: ").append(S.furlLvl == 2 ? "FURLED" : S.furlLvl == 1 ? "half furled" : "set").append("  masts: ").append(masts).append("\n");
    h.append("A/D sail (square sails need a following wind)  F furl  X anchor  wheel/Q/E zoom  IJKL or middle-drag pan  C recentre  hold mouse = charge, release = fire");
    if (S.grace && !S.over && !campaign) h.append("\nSea trial: your ship must stay afloat until the enemy arrives...");
    if (S.msgT > 0) h.append("\n").append(S.msg);
    return h.toString();
  }
  static final double[] PANEL = { 10, 24, 40 }, EDGE = { 127, 180, 230 }, SLOT = { 40, 60, 80 }, GOLD = { 255, 210, 122 }, SLOTB = { 68, 98, 127 };
  // ---- the heads-up display: power bar over the ammo inventory, hull / sinking / no-ammo on its left, the rest on its right
  static final double[] GOLDB = { 214, 168, 66 };
  void drawHud(World S, Body p) {
    if (p.squad != null && p.squad.net != null && p.squad.showInside) {      // which layer of the ship the captain is in, and the door he can take
      Squad sq = p.squad; int n = 0, at = 0; for (int i = 0; i < sq.net.count(); i++) if (sq.net.nav[i] != null) { if (i == sq.viewNo()) at = n; n++; }
      Crew cp = sq.captain; String door = cp != null && cp.nearLayerDoor() ? "   -  USE: through the door" : "";
      ui.text(640, 54, 11, "DECK LAYER " + (at + 1) + " OF " + n + door, Ui.BRASS_HI, true); }
    // power: a wide red bar with a golden border (like the XP bar), just above the ammo inventory
    double px = hbOpen ? BAR_X : LP_X, pw = hbOpen ? BAR_W : LP_W, py = hbOpen ? BAR_Y - 20 : 720 - 24;          // ammo bar hidden: the power bar sits in the bottom-left corner under the hull panel
    if (p.squad == null || p.squad.gunMode == 2) {      // a ship without a crew (or with the guns ordered READY) is fired by hand: the power bar. With a crew the guns fire themselves (the small bars over the guns say what each crew is doing)
    ui.gauge(px, py, pw, 12, S.charge, new double[] { 214, 48, 40 }, new double[] { 52, 14, 12 }, GOLDB, 2);
    ui.rect(px + pw * FIRE_MIN - 1, py - 2, 3, 16, new double[] { 255, 232, 156 }, 255);
    ui.text(px + pw / 2, py - 1, 12, "POWER" + (S.charging && S.waitReload ? "  reloading..." : "") + (S.charging && S.chargeT != 0 && !S.waitReload ? String.format(Locale.ROOT, "  %.1fs", S.chargeT) : ""), Ui.CREAM, true);
    }
    int guns = 0, on = 0, ready = 0; for (Body.Gun c : p.cannons) if (c.alive) { guns++; if (S.gunOn(c)) { on++; if (c.cd <= 0) ready++; } }
    // left of the inventory: hull health, sinking, no-ammo warning
    double lx = LP_X, ly = 690 - LP_H; ui.panel(lx, ly, LP_W, LP_H, 245);
    double hf = Combat.hullFrac(p); double[] hc = hf > 0.5 ? new double[] { 70, 170, 84 } : hf > 0.25 ? new double[] { 220, 170, 50 } : new double[] { 210, 60, 48 };
    ui.text(lx + 14, ly + 10, 13, "HULL", GOLD, false); ui.text(lx + LP_W - 22 - Ui.textWidth(Math.round(hf * 100) + "%", 13), ly + 10, 13, Math.round(hf * 100) + "%", Ui.CREAM, false);
    ui.gauge(lx + 14, ly + 28, LP_W - 28, 12, hf, hc, new double[] { 22, 30, 20 }, Ui.EDGE, 1);
    double cf = S.crewFrac; double[] cc = cf > 0.5 ? new double[] { 70, 170, 84 } : cf > 0.25 ? new double[] { 220, 170, 50 } : new double[] { 210, 60, 48 };
    ui.text(lx + 14, ly + 46, 13, "CREW", GOLD, false); ui.text(lx + LP_W - 22 - Ui.textWidth(Math.round(cf * 100) + "%", 13), ly + 46, 13, Math.round(cf * 100) + "%", Ui.CREAM, false);
    ui.gauge(lx + 14, ly + 64, LP_W - 28, 12, cf, cc, new double[] { 22, 30, 20 }, Ui.EDGE, 1);
    double sf = p.leaks != null && !p.leaks.isEmpty() ? clamp(p.water / Math.max(0.01, p.wres), 0, 1) : 0;
    ui.text(lx + 14, ly + 82, 13, "SINKING", new double[] { 120, 176, 255 }, false);
    ui.gauge(lx + 14, ly + 100, LP_W - 28 - 40, 12, sf, new double[] { 56, 132, 236 }, new double[] { 8, 20, 58 }, Ui.EDGE, 1);
    ui.text(lx + LP_W - 22 - Ui.textWidth(Math.round(sf * 100) + "%", 13), ly + 98, 13, Math.round(sf * 100) + "%", new double[] { 110, 170, 255 }, false);
    if (S.inv[S.ammo] <= 0) {
      boolean flash = ((int) (S.t * 3)) % 2 == 0;
      ui.plate(lx + 10, ly + 124, LP_W - 20, 28, new double[] { 138, 58, 47 }, flash, false, false);
      ui.text(lx + LP_W / 2, ly + 129, 14, Ui.clip("NO AMMO: " + AMMO_ITEMS[S.ammo].name, 14, LP_W - 28), Ui.CREAM, true);
    }
    // right of the inventory: everything else
    ArrayList<String> L = new ArrayList<>(); L.add("DATE  " + Seasons.dateTime(Roster.R.day, scene.hour) + "  (" + Seasons.name(Roster.R.day) + ")"); { Squad hs = capSquad(S); Crew hg = hs == null ? null : hs.captain; if (hg != null && hg.gun != null) L.add("HAND GUN  " + hg.gun.name + "  -  " + (hg.gunReloading() ? "loading" : hg.gunLoaded() ? "loaded" : hg.roundsLeft() > 0 ? "empty: click to load" : "empty, no rounds") + "  -  " + hg.roundsLeft() + " rounds"); } { Squad bs = capSquad(S); if (bs != null && !S.over) { Crew bc = bs.captain; Body bt2 = Raid.target(S, S.player); if (bc.sq != bs) L.add("ON THE ENEMY DECK  -  E at the rail to jump back" + (bs.boarders() > 0 ? "  -  " + bs.boarders() + " boarders with you" : "")); else if (bt2 != null && bs.captainAtRail(bt2)) L.add("AT THE RAIL  -  E to board the enemy ship"); else if (bs.boarders() > 0) L.add("BOARDERS  " + bs.boarders() + " on the enemy deck" + (bs.boardFailed ? "  (falling back)" : "")); } } L.add("GUNS  " + ready + " ready of " + on + " on" + (on != guns ? "  (" + guns + " alive)" : ""));
    L.add("AMMO  " + AMMO_ITEMS[S.ammo].name + "  x" + S.inv[S.ammo]);
    if (S.vsEnemy != null || vs) { Body e = S.vsEnemy; int eg = 0; if (e != null) for (Body.Gun c : e.cannons) if (c.alive) eg++; L.add("ENEMY  hull " + Math.round(100 * (e != null ? Combat.hullFrac(e) : 0)) + "%   guns " + eg); }
    else L.add("SCORE " + S.score + "   WAVE " + S.wave + "   GOLD " + S.gold);
    int masts = 0; for (Mast k : p.masts) if (k.alive) masts++;
    L.add("WIND  " + (S.wind.dir > 0 ? ">>>" : "<<<") + " " + String.format(Locale.ROOT, "%.1f", S.wind.speed) + (S.windFade ? " (shifting)" : ""));
    if (p.squad != null) { int alive = 0, tot = 0, inw = 0, away = 0; for (Crew c : p.squad.everyone()) { tot++; if (!c.dead()) alive++; if (c.inWater && !c.dead()) inw++; if (c.sq != c.home && !c.dead() || c.raid >= 2) away++; } L.add("CREW  " + alive + " of " + tot); if (inw > 0) L.add("   in the water: " + inw); if (away > 0) L.add("   boarding: " + away); }
    L.add("SAILS  " + (S.furlLvl == 2 ? "FURLED" : S.furlLvl == 1 ? "half furled" : "set") + "   masts " + masts);
    if (p.leaks != null && !p.leaks.isEmpty()) L.add("LEAKS  " + p.leaks.size() + (p.wetLeaks != 0 ? "  (" + p.wetLeaks + " under water!)" : ""));
    String boat = cp.Salvage.status(S, p); if (boat != null) L.add(boat);
    List<String> hint = Yui_wrap("A/D sail, F furl, X anchor, B boat (barrel or men overboard), N bell, V fog bell, wheel/Q/E zoom, IJKL pan, C recentre, hold mouse = charge, release = fire", RP_W - 40, 11);
    ArrayList<String> RL = new ArrayList<>(); for (String l : L) { List<String> w = Yui_wrap(l, RP_W - 46, 13); for (int i = 0; i < w.size(); i++) RL.add((i > 0 ? "    " : "") + w.get(i)); }     // nothing runs off the panel: a long line wraps
    double lh = 19; rpH = 12 + RL.size() * lh + 6 + hint.size() * 15 + 16; double rx = RP_X, ry = 690 - rpH; ui.panel(rx, ry, RP_W, rpH, 245);
    double ty = ry + 10; for (String l : RL) { ui.text(rx + 12, ty, 13, l, Ui.CREAM, false); ty += lh; }
    ty += 6; for (String l : hint) { ui.text(rx + 12, ty, 11, l, new double[] { 206, 196, 160 }, false); ty += 15; }
    // events: a banner at the top centre
    ArrayList<String> ev = new ArrayList<>(); if (S.grace && !S.over && !campaign) ev.add("Sea trial: your ship must stay afloat until the enemy arrives..."); if (S.msgT > 0 && S.msg != null) ev.add(S.msg);
    if (!ev.isEmpty()) { ArrayList<String> el = new ArrayList<>(); for (String l : ev) el.addAll(Yui_wrap(l, 880, 15)); double mw = 0; for (String l : el) mw = Math.max(mw, Ui.textWidth(l, 15)); double bw = Math.min(960, mw + 44), bh = 12 + el.size() * 20; ui.panel(640 - bw / 2, 8, bw, bh, 240); double by = 14; for (String l : el) { ui.text(640, by, 15, l, Ui.CREAM, true); by += 20; } }
  }
  static List<String> Yui_wrap(String s, double w, double size) { return cp.yard.Yui.wrap(s, w, size); }
  // ---- the sandbox's sea panel: the game stops while it is open; sliders for the sea, the storm, the lightning, the clouds and the sky
  static final double SP_PX = 24, SP_PY = 70, SP_PW = 400;
  /** one slider row: returns the new value when the mouse moved it (else NaN) */
  double seaSlider(InputState in, boolean press, String id, double y, String label, double v, double lo, double hi, double step, String shown) {
    double x = SP_PX + 14, w = SP_PW - 28, gh = 18; double f = Math.max(0, Math.min(1, (v - lo) / (hi - lo))); boolean hot = Ui.in(in.cx, in.cy, x, y + 16, w, gh);
    ui.text(x, y, 12, label, Ui.CREAM, false); ui.text(x + w, y, 12, shown, new double[] { 255, 214, 130 }, false);
    ui.inset(x, y + 16, w, gh, id.equals(seaDrag)); ui.rect(x + 3, y + 18, Math.max(0, (w - 6) * f), gh - 4, new double[] { 150, 100, 40 }, 170); ui.plate(x + 2 + (w - 14) * f, y + 16, 10, gh, OAK_P, id.equals(seaDrag), hot, id.equals(seaDrag));
    if (hot && press) seaDrag = id;
    if (id.equals(seaDrag) && in.mouse) { double nv = lo + (hi - lo) * Math.max(0, Math.min(1, (in.cx - x - 6) / (w - 12))); nv = Math.round(nv / step) * step; return nv; }
    return Double.NaN;
  }
  static final double[] OAK_P = { 110, 76, 44 };
  void seaFrame(InputState in, World S, boolean press) {
    Weather wx = S.weather; boolean ch = false; if (!in.mouse) seaDrag = null;
    double h = 560; ui.box(SP_PX, SP_PY, SP_PW, h, new double[] { 22, 18, 14 }, 235, new double[] { 190, 140, 60 }, 2);
    ui.text(SP_PX + SP_PW / 2, SP_PY + 8, 18, "SEA AND SKY", Ui.CREAM, true); ui.text(SP_PX + SP_PW / 2, SP_PY + 30, 11, "The game is stopped while this is open", new double[] { 200, 190, 170 }, true);
    double y = SP_PY + 52, dy = 50; double v;
    v = seaSlider(in, press, "rough", y, "Sea roughness (wave height)", wx.rough < 0 ? wx.waveK() : wx.rough, 0.2, 5, 0.05, String.format(Locale.ROOT, "x%.2f", wx.rough < 0 ? wx.waveK() : wx.rough) + (wx.rough < 0 ? " (auto)" : "")); if (!Double.isNaN(v)) { wx.rough = v; ch = true; } y += dy;
    v = seaSlider(in, press, "storm", y, "Storminess (rain, dark sky, wind)", wx.stormSev < 0 ? wx.sev : wx.stormSev, 0, 5, 0.1, String.format(Locale.ROOT, "%.1f", wx.stormSev < 0 ? wx.sev : wx.stormSev) + (wx.stormSev < 0 ? " (auto)" : "")); if (!Double.isNaN(v)) { wx.stormSev = v; wx.applyCustom(); ch = true; } y += dy;
    v = seaSlider(in, press, "light", y, "Lightning (strikes per minute)", wx.lightRate < 0 ? wx.lightningRate() : wx.lightRate, 0, 40, 1, String.format(Locale.ROOT, "%.0f", wx.lightRate < 0 ? wx.lightningRate() : wx.lightRate) + (wx.lightRate < 0 ? " (auto)" : "")); if (!Double.isNaN(v)) { wx.lightRate = v; ch = true; } y += dy;
    v = seaSlider(in, press, "fog", y, "Mist", wx.fogOv < 0 ? wx.fog : wx.fogOv, 0, 1, 0.05, String.format(Locale.ROOT, "%.0f%%", 100 * (wx.fogOv < 0 ? wx.fog : wx.fogOv))); if (!Double.isNaN(v)) { wx.fogOv = v; ch = true; } y += dy;
    v = seaSlider(in, press, "cloud", y, "Clouds (amount)", wx.cloudMul, 0, 2, 0.1, String.format(Locale.ROOT, "x%.1f", wx.cloudMul)); if (!Double.isNaN(v)) { wx.cloudMul = v; wx.applyCustom(); ch = true; } y += dy;
    v = seaSlider(in, press, "rare", y, "Chance of rare clouds turning up", wx.randomP, 0, 1, 0.05, String.format(Locale.ROOT, "%.0f%%", 100 * wx.randomP)); if (!Double.isNaN(v)) { wx.randomP = v; wx.applyCustom(); ch = true; } y += dy;
    ui.text(SP_PX + 14, y, 12, "Sky", Ui.CREAM, false); y += 18;
    for (int i = 0; i < Weather.SKIES.length; i++) { double bx = SP_PX + 14 + (i % 2) * 188, by = y + (i / 2) * 26, bw = 180; boolean on = wx.sky == i; boolean hot = Ui.in(in.cx, in.cy, bx, by, bw, 22);
      ui.plate(bx, by, bw, 22, new double[] { 43, 95, 143 }, on, hot, false); ui.text(bx + bw / 2, by + 3, 12, Weather.SKIES[i], Ui.CREAM, true); if (hot && press) { wx.sky = i; wx.applyCustom(); ch = true; } }
    y += 5 * 26 + 6;
    boolean h1 = Ui.in(in.cx, in.cy, SP_PX + 14, y, 180, 24), h2 = Ui.in(in.cx, in.cy, SP_PX + 206, y, 180, 24);
    ui.plate(SP_PX + 14, y, 180, 24, new double[] { 120, 70, 40 }, false, h1, false); ui.text(SP_PX + 104, y + 4, 13, "Back to automatic", Ui.CREAM, true);
    ui.plate(SP_PX + 206, y, 180, 24, new double[] { 70, 110, 60 }, false, h2, false); ui.text(SP_PX + 296, y + 4, 13, "Close", Ui.CREAM, true);
    if (h1 && press) { wx.rough = -1; wx.stormSev = -1; wx.lightRate = -1; wx.fogOv = -1; wx.cloudMul = 1; wx.randomP = 0; wx.sky = 0; wx.force = -1; wx.applyCustom(); ch = true; }
    if (h2 && press) seaOpen = false;
    if (ch) { wx.preview(); S.water.waveK = wx.waveK(); }
  }
  void drawUi(InputState in) {
    World S = World.S; ui.clear(); Body p = S.player; double y0 = 8; hudIn = in;
    if (holdOpen) { holdIn = in; drawHold(S); return; }
    if (crewOpen) { ui.grey = true; try { if (crewScr.frame(ui, in.cx, in.cy, in.mouse, pressNow, Math.signum(in.wheel))) crewOpen = false; } finally { ui.grey = false; } return; }
    if (guiOff) { ui.plate(GUI_X, GUI_Y, GUI_W, GUI_H, new double[] { 43, 95, 143 }, false, false, false); ui.text(GUI_X + GUI_W / 2, GUI_Y + 4, 12, "GUI", Ui.CREAM, true); drawOverlay(S); return; }
    ui.plate(GUI_X, GUI_Y, GUI_W, GUI_H, new double[] { 43, 95, 143 }, true, false, false); ui.text(GUI_X + GUI_W / 2, GUI_Y + 4, 12, "GUI", Ui.CREAM, true);
    if (aimOn) drawAim(S);
    drawGunBars(S); drawGunSel(S);
    campaignHud(S); rackHud(S);
    drawHud(S, p); if (fleet) drawFleet(S);
    ui.plate(SP_X, TR_Y, SP_W, TR_H, speed > 1 ? new double[] { 190, 120, 30 } : new double[] { 43, 95, 143 }, speed > 1, false, false); ui.text(SP_X + SP_W / 2, TR_Y + 4, 12, speed > 1 ? ">> " + speed + "x  " + (int) Math.ceil(boostLeft) + "s" : boostReady() ? ">> 1x" : ">> 1x  wait", Ui.CREAM, true);
    ui.plate(TR_X, TR_Y, TR_W, TR_H, new double[] { 43, 95, 143 }, aimOn, false, false); ui.text(TR_X + TR_W / 2, TR_Y + 4, 12, aimOn ? "AIM LINES ON" : "AIM LINES", Ui.CREAM, true);
    ui.plate(EX_X, EX_Y, EX_W, EX_H, new double[] { 138, 58, 47 }, exitArmed, false, false); ui.text(EX_X + EX_W / 2, EX_Y + 5, 13, exitArmed ? "EXIT? again" : "EXIT", Ui.CREAM, true);
    ui.plate(AB_X, AB_Y, AB_W, AB_H, new double[] { 43, 95, 143 }, hbOpen, false, false); ui.text(AB_X + AB_W / 2, AB_Y + 3, 13, hbOpen ? "AMMO v" : "AMMO ^", Ui.CREAM, true);
    ui.plate(HB_X, AB_Y, AB_W, AB_H, new double[] { 43, 95, 143 }, holdOpen, false, false); ui.text(HB_X + AB_W / 2, AB_Y + 3, 13, "HOLD", Ui.CREAM, true);
    ui.plate(CR_X, AB_Y, AB_W, AB_H, new double[] { 43, 95, 143 }, crewOpen, false, false); ui.text(CR_X + AB_W / 2, AB_Y + 3, 13, "CREW", Ui.CREAM, true);
    if (!campaign) { ui.plate(SE_X, AB_Y, AB_W, AB_H, new double[] { 43, 95, 143 }, seaOpen, false, false); ui.text(SE_X + AB_W / 2, AB_Y + 3, 13, "SEA", Ui.CREAM, true); }
    drawOrders(S, p); drawCrewNames(S, p);
    { Squad cs = capSquad(S); if (cs != null) { ui.plate(HM_X, AB_Y, AB_W, AB_H, cs.helm ? new double[] { 47, 122, 76 } : new double[] { 190, 120, 30 }, false, false, false); ui.text(HM_X + AB_W / 2, AB_Y + 3, 13, cs.helm ? "AT THE HELM" : "CAPTAIN", Ui.CREAM, true); } }
    if (raidOn()) { boolean pulse = Math.sin(S.t * 6) > 0; ui.plate(RD_X, AB_Y, AB_W, AB_H, pulse ? new double[] { 190, 52, 40 } : new double[] { 138, 58, 47 }, false, false, false); Squad rs = capSquad(S); ui.text(RD_X + AB_W / 2, AB_Y + 3, 13, rs != null && rs.boarders() > 0 ? "RETREAT" : "BOARD", Ui.CREAM, true); }
    if (hbOpen) {
      ui.panel(BAR_X, BAR_Y, BAR_W, SL_H + 10, 245);
      for (int k = 0; k < 10; k++) {
        double x = BAR_X + 5 + k * (SL_W + SL_G); int t = invt.slots[k];
        if (!avail(k)) { ui.inset(x, BAR_Y + 5, SL_W, SL_H, dragSlot >= 0 && slotAt(dragAt[0], dragAt[1]) == k); continue; }     // a type you do not have does not exist: just an empty slot
        ui.plate(x, BAR_Y + 5, SL_W, SL_H, new double[] { 43, 95, 143 }, t == S.ammo, false, false); if (k == dragSlot) ui.rect(x, BAR_Y + 5, SL_W, SL_H, new double[] { 0, 0, 0 }, 120);
        ui.circle(x + SL_W / 2, BAR_Y + 5 + 12, 8.5, new double[] { 20, 12, 6 }, 255); ui.ammo(t, x + SL_W / 2, BAR_Y + 5 + 14, 26); ui.text(x + SL_W / 2, BAR_Y + 5 + 24, 12, abbr(t), Ui.CREAM, true); ui.text(x + SL_W / 2, BAR_Y + 5 + 41, 16, String.valueOf(S.inv[t]), new double[] { 255, 224, 150 }, true);
      }
      for (int k = 0; k < 10; k++) ui.text(BAR_X + 5 + k * (SL_W + SL_G) + 8, BAR_Y + 7, 10, String.valueOf((k + 1) % 10), new double[] { 255, 224, 150 }, false);
    }
    double gh = gpH(); if (gpFull() > GP_MAXH && Ui.in(hudIn.cx, hudIn.cy, GP_X, GP_Y, GP_W, gh) && hudIn.wheel != 0) gpOff += (int) Math.signum(hudIn.wheel); gpClamp();
    ui.panel(GP_X, GP_Y, GP_W, gh, 245); ui.text(GP_X + GP_W / 2, GP_Y + 8, 14, gpFull() > GP_MAXH ? "GUNS  (click = on / off, wheel = scroll)" : "GUNS  (click = on / off)", GOLD, true);
    ui.plate(GP_X + 6, GP_Y + 8 + GH, GP_W - 12, AR - 2, new double[] { 43, 95, 143 }, false, false, false); ui.text(GP_X + GP_W / 2, GP_Y + 8 + GH + 6, 13, "ALL ON / OFF", Ui.CREAM, true);
    int vis = gpRows(); double rx = GP_W - 12 - (gpFull() > GP_MAXH ? 8 : 0);
    for (int k = gpOff; k < gunTypes.size() && k < gpOff + vis; k++) {
      int t = gunTypes.get(k); int all = 0, alive = 0, ready = 0; for (Body.Gun c : p.cannons) if (c.type == t) { all++; if (c.alive) { alive++; if (c.cd <= 0) ready++; } }
      boolean noAmmo = !hasAmmo(t), off = S.gunOff[t] || noAmmo; double ry = GP_Y + 8 + GH + AR + 4 + (k - gpOff) * GROW;
      ui.plate(GP_X + 6, ry, rx, GROW - 4, noAmmo ? new double[] { 84, 84, 88 } : off ? new double[] { 138, 58, 47 } : alive > 0 ? new double[] { 47, 122, 76 } : new double[] { 43, 95, 143 }, false, false, false); if (alive == 0) ui.rect(GP_X + 6, ry, rx, GROW - 4, new double[] { 0, 0, 0 }, 110);
      String nm = CANNONS[t].name; double room = GP_W - 12 - 44 - 112, sz = Math.min(14.5, room / (0.62 * Math.max(1, nm.length()))); if (sz < 10) { sz = 10; int mc = (int) (room / (0.62 * sz)); if (nm.length() > mc) nm = nm.substring(0, Math.max(1, mc - 1)) + "."; }   // long names shrink, then are cut: the counts stay readable
      ui.text(GP_X + 14, ry + 3, 13, noAmmo ? "--" : off ? "OFF" : "ON", noAmmo ? new double[] { 190, 190, 195 } : off ? new double[] { 255, 200, 190 } : new double[] { 200, 255, 215 }, false);
      ui.text(GP_X + 56, ry + 3 + (14.5 - sz) / 2, sz, nm, WHITE, false);
      ui.text(GP_X + GP_W - 14 - 70 - (gpFull() > GP_MAXH ? 8 : 0), ry + 4, 13, cnt(alive, all, ready, off), WHITE, false);
      // the shot this kind of gun fires: click to step through the hotbar shots it can take
      int sel = S.gunAmmo[t]; boolean auto = sel < 0 || S.inv[sel] <= 0; Body.Gun g0 = firstOf(p, t); int shown = auto ? (g0 != null ? Combat.pickAmmo(g0, S.ammo, S.inv) : S.ammo) : sel;
      if (noAmmo) { ui.plate(GP_X + 12, ry + 29, rx - 12, 19, new double[] { 60, 60, 64 }, false, false, false); ui.text(GP_X + 20, ry + 31, 11, "no shot for this gun in the hold", new double[] { 170, 170, 175 }, false); ui.rect(GP_X + 6, ry, rx, GROW - 4, new double[] { 0, 0, 0 }, 90); continue; }
      ui.plate(GP_X + 12, ry + 29, rx - 12, 19, new double[] { 30, 66, 100 }, !auto, false, false);
      ui.ammo(shown, GP_X + 26, ry + 38, 14); ui.text(GP_X + 40, ry + 31, 11, (auto ? "AUTO: " : "") + AMMO_ITEMS[shown].name + "  x" + S.inv[shown], Ui.CREAM, false);
    }
    if (gpFull() > GP_MAXH) { double tx = GP_X + GP_W - 14, ty = GP_Y + 8 + GH + AR + 4, th = vis * GROW - 4, n = gunTypes.size(); ui.rect(tx, ty, 6, th, new double[] { 20, 14, 12 }, 200); ui.rect(tx, ty + th * gpOff / n, 6, th * vis / n, new double[] { 200, 170, 110 }, 255); }
    if (popT >= 0) {
      java.util.List<Integer> l = popItems(); int vs = popVis(); if (l.size() > vs && inPop(hudIn.cx, hudIn.cy) && hudIn.wheel != 0) popOff += (int) Math.signum(hudIn.wheel); popClamp(); double ph = popH(); int cur = S.gunAmmo[popT];
      ui.panel(popX, popY, POP_W, ph, 250);
      for (int k = popOff; k < l.size() && k < popOff + vs; k++) { int a = l.get(k); double ry = popY + 8 + (k - popOff) * POP_RH; boolean hov = Ui.in(hudIn.cx, hudIn.cy, popX + 6, ry, POP_W - 12 - (l.size() > vs ? 10 : 0), POP_RH - 2);
        ui.plate(popX + 6, ry, POP_W - 12 - (l.size() > vs ? 10 : 0), POP_RH - 2, a == cur ? new double[] { 47, 122, 76 } : new double[] { 30, 66, 100 }, hov, false, false);
        if (a < 0) ui.text(popX + 14, ry + 5, 12, "AUTO  (follows the hotbar)", Ui.CREAM, false); else { ui.ammo(a, popX + 20, ry + 14, 14); ui.text(popX + 34, ry + 5, 12, AMMO_ITEMS[a].name + "  x" + S.inv[a], Ui.CREAM, false); } }
      if (l.size() > vs) { double tx = popX + POP_W - 14, ty = popY + 8, th = vs * POP_RH - 2, n = l.size(); ui.rect(tx, ty, 6, th, new double[] { 20, 14, 12 }, 200); ui.rect(tx, ty + th * popOff / n, 6, th * vs / n, new double[] { 200, 170, 110 }, 255); }
    }
    if (dragSlot >= 0 && avail(dragSlot)) { int t = invt.slots[dragSlot]; ui.plate(dragAt[0] - 30, dragAt[1] - 22, 60, 44, new double[] { 43, 95, 143 }, true, false, false); ui.ammo(t, dragAt[0], dragAt[1] - 8, 26); ui.text(dragAt[0], dragAt[1] + 4, 11, abbr(t), Ui.CREAM, true); }
    drawOverlay(S);
  }
  /** a small bar over every gun of a crewed ship: what its crew is doing: blue = loading (fills as the shot is fetched, carried and rammed), amber = cooling after a shot, green = loaded and ready to fire, red = waiting for hands / a shot */
  // ---- gun selection (C at the helm): click the guns to pick or drop them, C again sets them: only the picked guns are served, laid and fired. The green squares are only there while choosing
  public boolean selMode; boolean prevGunSel, prevFlagKey; final java.util.Set<Body.Gun> selSet = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
  public void gunSelKey(World S) {
    Body p = S.player;
    if (!selMode) { selMode = true; selSet.clear(); for (Body.Gun c : p.cannons) if (c.alive && S.gunOn(c)) selSet.add(c); S.charging = false; S.charge = 0; S.say("Select guns: click a gun to pick or drop it, C again to set them (" + selSet.size() + " picked)"); return; }
    if (selSet.isEmpty()) { selMode = false; int act = 0; for (Body.Gun c : p.cannons) if (c.alive && S.gunOn(c)) act++; S.say("No guns picked: nothing changed (" + act + " guns in action; the crews may use those)"); return; }      // C with nothing picked only shows which guns are in action
    int on = 0, all = 0; for (Body.Gun c : p.cannons) if (c.alive) { all++; c.off = !selSet.contains(c); if (!c.off) on++; if (c.off) c.queued = -1; }
    selMode = false; selSet.clear(); S.say("Guns set: " + on + " of " + all + " in action" + (on == 0 ? " (none: nobody will fire)" : ""));
  }
  public void selClick(World S, double sx, double sy) {
    Body p = S.player; double z = cam.z; Body.Gun best = null; double bd = 1e18;
    for (Body.Gun c : p.cannons) { if (!c.alive) continue; double[] pv = p.cannonPos(c); double gx = 640 + (pv[0] - cam.cx) * z, gy = 360 + (pv[1] - cam.cy) * z, r = Math.max(18, Data.CANNONS[c.type].len * 0.5 * z), d = Math.hypot(gx - sx, gy - sy); if (d < r && d < bd) { bd = d; best = c; } }
    if (best == null) return; if (!selSet.remove(best)) selSet.add(best); S.say(selSet.size() + " guns picked");
  }
  void drawGunSel(World S) {
    if (!selMode) return; Body p = S.player; if (p == null) return; double z = cam.z;
    for (Body.Gun c : p.cannons) { if (!c.alive) continue; double[] pv = p.cannonPos(c); double gx = 640 + (pv[0] - cam.cx) * z, gy = 360 + (pv[1] - cam.cy) * z; if (gx < -20 || gx > 1300 || gy < -20 || gy > 740) continue;
      boolean on = selSet.contains(c); ui.plate(gx - 8, gy - 8, 16, 16, on ? new double[] { 60, 190, 90 } : new double[] { 70, 75, 80 }, on, false, false); }
    ui.text(640, 30, 14, "SELECT GUNS: click to pick or drop (" + selSet.size() + " picked), C sets them", Ui.CREAM, true);
  }
  final java.util.IdentityHashMap<Body.Gun, Double> readyAt = new java.util.IdentityHashMap<>();
  void drawGunBars(World S) {
    Body p = S.player; if (p == null || S.over || p.squad == null || cam.z < 0.22) return; GunService gs = p.squad.guns; double z = cam.z;
    for (Body.Gun c : p.cannons) {
      if (!c.alive || !S.gunOn(c)) continue; double[] pv = p.cannonPos(c); double sx = 640 + (pv[0] - cam.cx) * z, sy = 360 + (pv[1] - cam.cy) * z - (46 + Data.CANNONS[c.type].wid * 0.6) * z;
      if (sx < -40 || sx > 1320 || sy < -20 || sy > 740) continue;
      double f; double[] col;
      if (c.svc && !c.loaded) { GunService.Job j = null; for (GunService.Job q : gs.jobs) if (q.gun == c && !q.aim) j = q; if (j == null) { f = 0; col = new double[] { 214, 70, 60 }; } else { f = Math.min(1, (j.step + (j.step == 3 ? Math.min(1, j.t / Math.max(0.1, j.actT())) : 0)) / 4.0); col = new double[] { 90, 160, 235 }; } }
      else if (c.cd > 0) { f = c.cdMax > 0 ? 1 - Math.min(1, c.cd / c.cdMax) : 0; col = new double[] { 240, 170, 60 }; }
      else { f = 1; col = new double[] { 90, 205, 110 }; }
      double w = clamp(30 * Math.sqrt(z), 14, 34), a;
      boolean ready = f >= 1 && col[1] > 200;
      if (ready) { Double t0 = readyAt.get(c); if (t0 == null) { t0 = S.t; readyAt.put(c, t0); } double age = S.t - t0; a = age < 0.6 ? 255 : Math.max(85, 255 - (age - 0.6) * 300); }
      else { readyAt.remove(c); a = col[0] > 200 && col[1] < 100 ? 150 : 235; }       // loading or cooling: a slim bar; just-ready: it glows green for a moment then settles to a faint ready line; waiting for hands: a dim red one
      ui.rect(sx - w / 2, sy, w, 3, new double[] { 12, 14, 18 }, a * 0.55); ui.rect(sx - w / 2, sy, w * f, 3, col, a); ui.rect(sx - w / 2, sy, w * f, 1, new double[] { 255, 255, 255 }, a * 0.22);
    }
  }
  /** the aim lines: a dashed line from every armed gun to the circle where its ball would land while the power bar is charging (all armed guns, at the power on the bar) or while a gun is reloading (that gun, at full power); a gun still reloading is fainter */
  static final double AIM_WMIN = 1.5, AIM_WMAX = 3.6; static final double[] AIM_GOLD = { 255, 210, 122 }, AIM_HIT = { 255, 140, 100 }, AIM_EDGE = { 150, 96, 30 }, AIM_CORE = { 255, 246, 214 }, AIM_OUT = { 150, 150, 165 };
  public final java.util.IdentityHashMap<Body.Gun, Double> aimA = new java.util.IdentityHashMap<>(); double aimT;
  void drawAim(World S) {
    if (S.player == null || S.over) return;
    boolean crewed = S.player.squad != null;      // the crews fire at will at full power: every armed gun shows where its crew is laying it (dim while it loads or cools)
    double dt = clamp(S.t - aimT, 0, 0.1); aimT = S.t;
    boolean anyReload = false; if (!S.charging && !crewed && aimA.isEmpty()) { for (Body.Gun c : S.player.cannons) if (c.alive && S.gunOn(c) && c.cd > 0) { anyReload = true; break; } if (!anyReload) return; }
    double power = S.charging ? Math.max(FIRE_MIN, S.charge) : 1; List<Aim.Path> L = aim.update(S, power);
    // each gun's line fades in quickly (not instantly) while the gun is doing something and out again when it stops. A crewed ship's gun shows its line while it loads, cools or is ready (the same states as its bar), not while it waits for hands or a shot; a hand-fired one while the power bar charges or it reloads
    java.util.IdentityHashMap<Body.Gun, Boolean> seen = new java.util.IdentityHashMap<>();
    for (Aim.Path q : L) { Body.Gun c = q.gun; if (c == null) continue; seen.put(c, Boolean.TRUE);
      boolean want; if (crewed) { want = true; if (c.svc && !c.loaded) { boolean job = false; for (GunService.Job j : S.player.squad.guns.jobs) if (j.gun == c && !j.aim) job = true; want = job; } } else want = S.charging || c.cd > 0;
      double a = aimA.getOrDefault(c, 0.0); a = want ? Math.min(1, a + dt / 0.28) : Math.max(0, a - dt / 0.18); if (a > 0) aimA.put(c, a); else aimA.remove(c); }
    aimA.keySet().removeIf(c -> !seen.containsKey(c));
    L.removeIf(q -> q.gun == null || !aimA.containsKey(q.gun));
    if (L.isEmpty()) return;
    int stride = Math.max(1, (int) Math.ceil(L.size() / 40.0));       // a ship with hundreds of guns: fewer points per line so the drawing stays light
    // gilt-trim look: a warm gold stroke with a pale highlight core. Width follows the zoom, clamped so it is not bloated up close nor a web of ropes from afar
    double z = cam.z, w = clamp(2.8 * Math.sqrt(z), AIM_WMIN, AIM_WMAX), far = clamp((0.55 - z) / 0.35, 0, 1);
    double dash = clamp(9 / Math.sqrt(z), 9, 46), gap = dash * 0.75;        // dashes and their spacing grow as the view zooms out, so they never blur into a solid line
    double zoomA = 1 - 0.3 * far;                                           // zoomed far out the lines lose a little opacity so the active broadside stays the focus
    boolean light = L.size() > 60;                                          // many guns: a single stroke per dash
    double[] sxs = new double[256], sys = new double[256];
    for (Aim.Path q : L) {
      double env = aimA.get(q.gun); env = env * env * (3 - 2 * env);
      double base = env * (crewed ? (q.ready ? 235 : 110) : (q.ready || !S.charging ? 235 : 100)) * zoomA; double[] col0 = q.hitShip ? AIM_HIT : AIM_GOLD, col = col0;
      int m = 0; for (int i = 0; i < q.n; i += stride) { if (i + stride >= q.n) i = q.n - 1; if (m == sxs.length) { sxs = java.util.Arrays.copyOf(sxs, m * 2); sys = java.util.Arrays.copyOf(sys, m * 2); } sxs[m] = 640 + (q.pts[2 * i] - cam.cx) * z; sys[m] = 360 + (q.pts[2 * i + 1] - cam.cy) * z; m++; }
      double tot = 0; for (int i = 1; i < m; i++) tot += Math.hypot(sxs[i] - sxs[i - 1], sys[i] - sys[i - 1]);
      double run = 0, period = dash + gap, nearLen = clamp(0.3 * S.player.rad * z, 110, 320);       // the lines fade out over the first stretch from the gun so the ship stays visible
      for (int i = 1; i < m; i++) {
        double x0 = sxs[i - 1], y0 = sys[i - 1], x1 = sxs[i], y1 = sys[i], l = Math.hypot(x1 - x0, y1 - y0);
        if (l < 1e-6 || Math.abs(x1) > 3000 || Math.abs(y1) > 3000) { run += l; continue; }
        double d = 0;                                                         // walk the segment, cutting it into dashes of the pattern
        while (d < l) {
          double ph = (run + d) % period, len = ph < dash ? dash - ph : period - ph; if (len < 0.5) len = 0.5; double e = Math.min(l, d + len);
          if (ph < dash) { double a0 = d / l, a1 = e / l, u = tot > 0 ? (run + (d + e) * 0.5) / tot : 0;
            double fade = Math.min(0.55 + 0.45 * Math.min(1, u / 0.08), 1 - 0.82 * Math.pow(Math.min(1, u), 1.4));      // faint at the gun, full along the flight, almost (not quite) gone at the landing
            double mxw = (x0 + (x1 - x0) * (a0 + a1) * 0.5 - 640) / z + cam.cx, dd = Math.abs(mxw - q.gx); boolean outW = dd < q.wmin || dd > q.wmax;       // outside the gun's effective window the line is grey and faint
            if (outW) fade *= 0.4; double dpx = run + (d + e) * 0.5, g0 = clamp((dpx - 24) / nearLen, 0, 1); g0 = g0 * g0 * (3 - 2 * g0); fade *= g0;
            double[] dcol = outW ? AIM_OUT : col0;
            double al = Math.max(26 * g0 * env, base * fade), ax = x0 + (x1 - x0) * a0, ay = y0 + (y1 - y0) * a0, bx = x0 + (x1 - x0) * a1, by = y0 + (y1 - y0) * a1;
            if (!light) ui.line(ax, ay, bx, by, w * 1.7, AIM_EDGE, al * 0.45);
            ui.line(ax, ay, bx, by, w, dcol, al);
            if (!light) ui.line(ax, ay, bx, by, w * 0.35, AIM_CORE, al * 0.9); }
          d = e;
        }
        run += l;
      }
      double ex = 640 + (q.ex - cam.cx) * z, ey = 360 + (q.ey - cam.cy) * z, ra = Math.max(40 * env, base * 0.55);
      if (Math.abs(ex) < 3000 && Math.abs(ey) < 3000) { double rr = 1.5 * w + 2;        // the splash ring is proportional to the line's width
        if (light) ui.circle(ex, ey, rr * 0.55, col, ra); else { ui.ring(ex, ey, rr, w * 0.8, col, ra); ui.circle(ex, ey, w * 0.5 + 0.6, AIM_CORE, ra); } }
    }
  }
  void drawFleet(World S) {
    double h = fleetH(); ui.panel(8, FL_Y, FL_W, h, 240); double y = FL_Y + 8;
    for (int k = 0; k < 2; k++) {
      List<Body> L = k == 0 ? S.vsAllies : S.vsFoes; if (L == null) continue;
      for (Body b : L) {
        boolean dead = b.sunk || b.dead; double f = dead ? 0 : Combat.hullFrac(b); String nm = String.valueOf(b.label == null ? "" : b.label); if (nm.length() > 11) nm = nm.substring(0, 11);
        ui.rect(14, y + 4, 8, 8, k == 0 ? new double[] { 70, 170, 84 } : new double[] { 210, 60, 48 }, 255); ui.text(28, y, 12, nm, dead ? new double[] { 150, 140, 120 } : Ui.CREAM, false);
        if (dead) ui.text(FL_W - 14, y, 12, "SUNK", new double[] { 150, 140, 120 }, false); else ui.gauge(120, y + 2, 78, 10, f, f > 0.5 ? new double[] { 70, 170, 84 } : f > 0.25 ? new double[] { 220, 170, 50 } : new double[] { 210, 60, 48 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1);
        y += 20;
      }
    }
  }
  void drawOverlay(World S) {
    if (overlay) {
      boolean fail = "nofloat".equals(S.result), won = "won".equals(S.result), crewGone = "crew".equals(S.result);
      ui.panel(425, 216, 430, 190, 250);
      ui.text(640, 230, 22, fail ? "NOT SEAWORTHY" : won ? "VICTORY!" : "fort".equals(S.result) ? "THE FORT HAS FALLEN" : "captain".equals(S.result) ? "THE CAPTAIN IS DEAD" : crewGone ? "YOUR CREW IS DEAD" : "YOUR SHIP SANK", fail ? new double[] { 255, 154, 138 } : GOLD, true);
      String msg = vs ? (won ? "'" + enemyName + "' went down." : fail ? "Your ship was underwater before the enemy came near." : "captain".equals(S.result) ? "The captain of '" + mineName + "' fell." : crewGone ? "Every sailor of '" + mineName + "' is dead." : "'" + mineName + "' went down.") + "\n" + mineName + "  vs  " + enemyName : (fail ? "Your ship was completely underwater before any enemy came near.\nThe run is void (no score, no gold)." : crewGone ? "Your whole crew is dead.\nShips sunk: " + S.score + "   Gold earned: " + S.earned : "Ships sunk: " + S.score + "   Gold earned: " + S.earned);
      ui.text(640, 268, 15, msg + "\n\nPress R (or tap the box) to play again.", WHITE, true);
    }
  }
  public boolean tapOverlay(double x, double y) { if (overlay && Ui.in(x, y, 425, 216, 430, 190)) { action = "rematch"; return true; } return false; }
}
