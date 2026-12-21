package cp.app;

import com.badlogic.gdx.Input;
import java.util.*;

/** The lobby screens: main menu, ship choice, controls (rebinding, like Minecraft's) and settings. Immediate mode, drawn into a Ui in 1280 x 720 units; no OpenGL in here. */
public final class Menus {
  public interface Host {
    List<String> shipNames();                 // the ships to choose from (the first may be the shipyard's current ship)
    Inventory inventory(); int holdCap(int ship);
    String thumbKey(int ship);                // a texture key for the ship's picture, or null
    void duel(int mine, int foe, double dist); void fleet(List<Integer> mine, List<Integer> foes, int you, double mid, double gap); void endless(int mine);
    void shipyard(); void reload(); void quit();
    default boolean fortYard() { return false; }       // open the fort yard (the shipyard's editor for forts); false: the application has none
    default void fortBattle(cp.Fort fort, java.util.List<String> sources, double[] dists) {}      // the sandbox's fort battle: the enemy ships by their catalog source
    default String foeThumb(String source) { return null; }
    void settingsChanged();                   // apply and save
    default void keepShip(String name, String designJson) {}      // a prize ship goes into the shipyard's gallery
    String note();
    void campaign(boolean fresh); boolean hasCampaign(); void campaignSail();   // the campaign: start (or continue) it; sail out of the port it lies in
    default java.util.List<String[]> ports() { return java.util.Collections.emptyList(); }      // {port id, danger} of every port on the chart: rumours point to them
    default int portDanger(String portId) { return 2; }      // how dangerous the waters of a port are (1..5): the smiths who live there depend on it
    int crewCap();                            // the bunks of the ship you sail (how many sailors can go aboard)
  }
  public enum Screen { MAIN, MODE, SBMODE, FORT, FORTFOES, PLAY, CONTROLS, SETTINGS, HOLD, CREW, SHOP, SMITH, PORT }
  public Screen screen = Screen.MAIN; public final ArrayList<Integer> teamA = new ArrayList<>(), teamB = new ArrayList<>(); public int you; public double mid = 3000, gap = 150; public final Settings st; final Host host;
  int ctlTab; double scroll; public double listOff; String waiting, activeSlider; public String banner = "";
  static final double[] OAK = { 43, 95, 143 }, GREEN = { 47, 122, 76 }, RED = { 138, 58, 47 }, GOLD = { 255, 232, 156 }, SUB = { 236, 226, 186 }, DIM = { 190, 176, 140 };

  public Menus(Settings st, Host host) { this.st = st; this.host = host; }
  /** true while you came from a port: the doors you walk through come back to the port instead of the main menu */
  public boolean inPort; public java.util.function.IntPredicate held = k -> false; public final PortScreen portScr = new PortScreen();
  Screen home() { return inPort ? Screen.PORT : Screen.MAIN; }
  public void go(Screen s) { if (s == Screen.FORT) { if (host.fortYard()) return; s = Screen.FORTFOES; } if (s == Screen.FORTFOES) fortScr().load(false); if (s == Screen.MAIN) inPort = false; if (s == Screen.PORT) inPort = true; screen = s; scroll = 0; waiting = null; activeSlider = null; }

  // ---- one frame: handle the mouse / keys, then draw
  double mx, my, wheel; boolean down, pressed; int key; Ui ui;
  public void frame(Ui ui, double mx, double my, boolean down, boolean pressed, double wheel, int key) {
    this.ui = ui; this.mx = mx; this.my = my; this.down = down; this.pressed = pressed; this.wheel = wheel; this.key = key;
    if (!(screen == Screen.PORT && portScr.ship != null)) background();       // the port draws its own sky and sea through the scene: a full-screen menu picture here would cover them (it showed the controls background as the "sky")
    if (key == Input.Keys.ESCAPE && waiting == null) { if (screen != Screen.MAIN) { if (screen == Screen.SETTINGS || screen == Screen.CONTROLS) host.settingsChanged(); go(screen == Screen.PORT ? Screen.MAIN : home()); return; } }
    switch (screen) { case MAIN: main(); break; case MODE: mode(); break; case SBMODE: sbmode(); break; case FORT: go(Screen.FORTFOES); break; case FORTFOES: fortScr().picker(); break; case PORT: port(); break; case PLAY: play(); break; case CONTROLS: controls(); break; case HOLD: hold(); break; case CREW: crew(); break; case SHOP: shop(); break; case SMITH: smith(); break; default: settings(); }
  }

  /** the mockup main menu (full picture + plank cutouts) is parked: it did not match the other screens. Set true to bring it back. */
  static final boolean MOCKUP_MENU = false;
  void background() {
    ui.rect(0, 0, 1280, 720, new double[] { 12, 30, 52 }, 255);
    if (MOCKUP_MENU && screen == Screen.MAIN && cp.draw.Art.tex("gui:menu_full") != null) { ui.image("menu_full", 0, 0, 1280, 720, 255); return; }
    if (MOCKUP_MENU && screen == Screen.MAIN && cp.draw.Art.tex("gui:menu_bg") != null) { double px = -(mx - 640) / 640 * 14, py = -(my - 360) / 360 * 8; ui.image("menu_bg", -20 + px, -11 + py, 1320, 742, 255); ui.rect(0, 0, 1280, 720, new double[] { 6, 4, 4 }, 25); return; }
    ui.image(screen == Screen.MAIN || screen == Screen.MODE || screen == Screen.PLAY ? "bg_lobby" : "bg_settings", 0, 0, 1280, 720, 255); ui.rect(0, 0, 1280, 720, new double[] { 6, 4, 4 }, 55);
  }
  boolean over(double x, double y, double w, double h) { return Ui.in(mx, my, x, y, w, h); }
  /** a plank button; true when clicked */
  boolean btn(double x, double y, double w, double h, String label, double[] role, boolean on, double size) {
    boolean hot = over(x, y, w, h); ui.plate(x, y, w, h, role, on, hot, hot && down); double fs = ui.fit(label, size, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1 + (hot && down ? 1 : 0), fs, label, Ui.CREAM, true); return hot && pressed;
  }
  /** the framed plank of the main menu: tinted by role, brighter under the mouse, nudged when pressed */
  boolean pbtn(double x, double y, double w, double h, String label, double[] role, double size) {
    boolean hot = over(x, y, w, h); double dy = hot && down ? 1.5 : 0;
    double[] tint = role == GREEN ? new double[] { 150, 255, 175 } : role == RED ? new double[] { 255, 150, 140 } : new double[] { 255, 255, 255 };
    if (hot) tint = new double[] { Math.min(255, tint[0] * 1.0 + 0), Math.min(255, tint[1]), Math.min(255, tint[2]) };
    ui.imageTint("menu_plank", x, y + dy, w, h, tint, hot ? 255 : 225);
    if (hot) ui.rect(x + 14, y + 8 + dy, w - 28, h - 16, new double[] { 255, 226, 150 }, down ? 10 : 30);
    ui.text(x + w / 2, y + (h - size) / 2 - 1 + dy, size, label, hot ? GOLD : Ui.CREAM, true); return hot && pressed;
  }
  void title(String s, String sub) { ui.panel(260, 12, 760, 100, 255); ui.text(640, sub == null ? 46 : 31, sub == null ? 40 : 36, s, GOLD, true); if (sub != null) ui.text(640, 72, Ui.fitSize(sub, 13, 570), sub, SUB, true); }

  public final CrewScreen crewScr = new CrewScreen();
  void crew() { crewScr.atSea = false; crewScr.cap = host.crewCap(); if (crewScr.frame(ui, mx, my, down, pressed, Math.signum(wheel))) { host.settingsChanged(); go(home()); } }

  public final ShopScreen shopScr = new ShopScreen(); public final SmithScreen smithScr = new SmithScreen();
  void smith() { cp.Smiths.world = host.ports(); if (!cp.Smiths.world.isEmpty()) cp.Smiths.mainPort = cp.Smiths.world.get(0)[0]; String id = portScr.def != null ? portScr.def.id : "home"; smithScr.changed = host::settingsChanged; if (smithScr.frame(ui, mx, my, down, pressed, Math.signum(wheel), host.inventory(), id, host.portDanger(id))) { host.settingsChanged(); smithScr.fresh = true; go(home()); } }
  void shop() { cp.Shop.portName = portScr.def == null ? "" : portScr.def.name != null ? portScr.def.name : portScr.def.id; shopScr.changed = host::settingsChanged; shopScr.keep = host::keepShip; if (shopScr.frame(ui, mx, my, down, pressed, Math.signum(wheel), host.inventory())) { host.settingsChanged(); shopScr.fresh = true; go(Screen.MAIN); } }

  // ---- main menu
  /** the whole menu picture with the plank buttons cut out as separate pictures drawn on top: they rise a little under the mouse and sink, darker, when pressed */
  static final double[] HOT_Y = { 349, 413, 469, 523, 577, 631, 684, 742 }; static final double HOT_CX = 836;
  final double[] lift = { 1, 1, 1, 1, 1, 1, 1, 1 };
  boolean hot(int i) {
    double k = 1280.0 / 1672; String nm = "menu_btn_" + i; cp.draw.Art.Tex T = cp.draw.Art.tex("gui:" + nm); if (T == null) return false;
    double w = T.w * k, h = T.h * k, x = HOT_CX * k - w / 2, y = HOT_Y[i] * k - h / 2;
    boolean in = over(x, y + 2, w, h - 4);
    double target = in ? (down ? -1 : 1) : 1; lift[i] += (target - lift[i]) * 0.35;
    double dy = -lift[i] * 3.5 * (lift[i] > 0 ? 1 : 0.6); double c = in ? (down ? 170 : 220) : 255;
    ui.imageTint(nm, x, y + dy, w, h, new double[] { c, c, c }, 255);
    return in && pressed;
  }
  /** Play: the campaign (a story that starts at sea, at night) or the sandbox (the ship choice and the fights) */
  void mode() {
    title("Play", "the campaign begins at sea, at night, with no enemy   -   the sandbox is the old fight screen");
    double x = 340, w = 600, h = 84; boolean has = host.hasCampaign();
    if (btn(x, 170, w, h, has ? "Continue campaign" : "Campaign", GREEN, false, 28)) host.campaign(false);
    ui.text(640, 170 + h + 6, 14, has ? "pick up where you left the ship" : "you wake on a small schooner, at night, alone at sea; the cartographer has the chart", SUB, true);
    if (has && btn(x, 296, w, 48, "New campaign", RED, false, 20)) host.campaign(true);
    if (btn(x, 380, w, h, "Sandbox", OAK, false, 28)) go(Screen.SBMODE);
    ui.text(640, 380 + h + 6, 14, "sea battles and fort battles: choose your ships or build a fort and fight", SUB, true);
    if (btn(x, 540, w, 44, "Back", OAK, false, 20)) go(Screen.MAIN);
  }
  FortScreen fortScr; FortScreen fortScr() { if (fortScr == null) fortScr = new FortScreen(this); return fortScr; }
  void sbmode() {
    title("Sandbox", "two ways to fight");
    double x = 340, w = 600, h = 96;
    if (btn(x, 170, w, h, "Sea battle", OAK, false, 28)) go(Screen.PLAY);
    ui.text(640, 170 + h + 6, 14, "choose your ships and fight: duels, fleets and endless waves", SUB, true);
    if (btn(x, 330, w, h, "Fort battle", OAK, false, 28)) go(Screen.FORT);
    ui.text(640, 330 + h + 6, 14, "build a fort on a small island - towers, walls, guns, a garrison - and hold it against enemy ships", SUB, true);
    if (btn(x, 520, w, 44, "Back", OAK, false, 20)) go(Screen.MODE);
  }
  void port() {
    if (portScr.def == null) { java.util.List<String> ids = cp.port.PortDef.list(); if (ids.isEmpty()) { go(Screen.MAIN); return; } portScr.open(ids.get(0)); }
    String a = portScr.frame(ui, mx, my, down, pressed, key, held); if (a == null) return;
    switch (a) { case "shop": shopScr.fresh = true; go(Screen.SHOP); break; case "smith": smithScr.fresh = true; go(Screen.SMITH); break; case "crew": go(Screen.CREW); break; case "hold": go(Screen.HOLD); break; case "yard": host.shipyard(); break; default: host.campaignSail(); }
  }
  static final double[] BRASSL = { 236, 200, 116 };
  void main() {
    if (MOCKUP_MENU && cp.draw.Art.tex("gui:menu_full") != null) {
      if (hot(0)) go(Screen.MODE); if (hot(1)) host.shipyard(); if (hot(2)) { shopScr.fresh = true; go(Screen.SHOP); }
      if (hot(3)) go(Screen.HOLD); if (hot(4)) go(Screen.CREW); if (hot(5)) go(Screen.CONTROLS); if (hot(6)) go(Screen.SETTINGS); if (hot(7)) host.quit();
      ui.text(640, 700, 12, host.note(), DIM, true); return;
    }
    boolean art = MOCKUP_MENU && cp.draw.Art.tex("gui:menu_title") != null && cp.draw.Art.tex("gui:menu_plank") != null;
    if (art) {
      ui.image("menu_title", 270, 4, 740, 210, 255);
      double x = 475, w = 330, h = 50, y = 236, st = 52;
      if (pbtn(x, y, w, h, "Play", GREEN, 22)) go(Screen.MODE);
      if (pbtn(x, y + st, w, h, "Shipyard", OAK, 22)) host.shipyard();
      if (pbtn(x, y + 2 * st, w, h, "Shop", OAK, 22)) { shopScr.fresh = true; go(Screen.SHOP); }
      if (pbtn(x, y + 3 * st, w, h, "Hold & warehouse", OAK, 22)) go(Screen.HOLD);
      if (pbtn(x + w + 20, y + 2 * st, 150, h, "Blacksmith", OAK, 16)) { smithScr.fresh = true; go(Screen.SMITH); }
      if (pbtn(x, y + 4 * st, w, h, "Crew & tavern", OAK, 22)) go(Screen.CREW);
      if (pbtn(x, y + 5 * st, w, h, "Controls", OAK, 22)) go(Screen.CONTROLS);
      if (pbtn(x, y + 6 * st, w, h, "Settings", OAK, 22)) go(Screen.SETTINGS);
      if (pbtn(x, y + 7 * st + 8, w, h, "Quit game", RED, 22)) host.quit();
      ui.text(640, 696, 12, host.note(), DIM, true); return;
    }
    MenuArt hero = new MenuArt(); if (!hero.custom(ui, 450, 70, 790, 470)) hero.ship(ui, 850, 440, 0.54, System.nanoTime() / 1e9);
    MenuArt.spaced(ui, 62, 28, 58, "CANNON", GOLD, 0, 9); MenuArt.spaced(ui, 62, 92, 58, "POOL", GOLD, 0, 9);
    ui.line(62, 166, 390, 166, 1.2, BRASSL, 255); ui.line(62, 170, 390, 170, 0.6, BRASSL, 150); MenuArt.spaced(ui, 62, 178, 11, "CANNON COMBAT IN THE AGE OF SAIL", SUB, 0, 2.4);
    double x = 62, w = 328, y = 224, st = 42, bh = 34;
    if (sbtn(x, y, w, 46, "PLAY", GREEN, 19, 5)) go(Screen.MODE); ui.line(x, y - 4, x + w, y - 4, 1.5, BRASSL, 255); ui.line(x, y + 50, x + w, y + 50, 1.5, BRASSL, 255);
    y += 66;
    if (sbtn(x, y, w, bh, "SHIPYARD", OAK, 14, 3.5)) host.shipyard();
    if (sbtn(x, y + st, w, bh, "SHOP", OAK, 14, 3.5)) { shopScr.fresh = true; go(Screen.SHOP); }
    if (sbtn(x, y + 2 * st, w, bh, "HOLD & WAREHOUSE", OAK, 14, 3.5)) go(Screen.HOLD);
    if (sbtn(x, y + 3 * st, w, bh, "CREW & TAVERN", OAK, 14, 3.5)) go(Screen.CREW);
    if (sbtn(x, y + 4 * st, w, bh, "CONTROLS", OAK, 14, 3.5)) go(Screen.CONTROLS);
    if (sbtn(x, y + 5 * st, w, bh, "SETTINGS", OAK, 14, 3.5)) go(Screen.SETTINGS);
    if (sbtn(x, y + 6 * st + 10, w, bh, "QUIT GAME", RED, 14, 3.5)) host.quit();
    MenuArt.compass(ui, 1190, 560, 42); MenuArt.titleBlock(ui, 900, 640, 340, 56);
    ui.text(62, 696, 11, host.note(), DIM, false);
    MenuArt.vignette(ui);
  }
  /** a menu button with a letter-spaced capital label, tucked inside its plate */
  boolean sbtn(double x, double y, double w, double h, String label, double[] role, double size, double sp) {
    boolean hot = over(x, y, w, h); ui.plate(x, y, w, h, role, false, hot, hot && down);
    double fs = size; while (fs > 9 && labelW(label, fs, sp) > w - 24) fs -= 0.5;
    MenuArt.spaced(ui, x + w / 2, y + (h - fs) / 2 - 1 + (hot && down ? 1 : 0), fs, label, Ui.CREAM, 1, sp); return hot && pressed;
  }
  static double labelW(String s, double fs, double sp) { double w = 0; for (int i = 0; i < s.length(); i++) w += Ui.textWidth(s.substring(i, i + 1), fs) + sp; return w - sp; }

  // ---- ship choice: pick ships for your team and the enemy team, the distances, then fight
  public static final int TEAM_MAX = 5;
  static final double LX = 36, LY = 118, LW = 440, LH = 480, AX = 490, BX = 872, TW = 372, ROW = 58;
  /** the ship the yard just handed over: it becomes your only ship */
  public void useYardShip() { teamA.clear(); teamA.add(0); you = 0; if (teamB.isEmpty()) teamB.add(host.shipNames().size() > 1 ? 1 : 0); }
  public void fixTeams(int n) {
    teamA.removeIf(i -> i < 0 || i >= n); teamB.removeIf(i -> i < 0 || i >= n);
    if (teamA.isEmpty() && n > 0) { teamA.add(0); you = 0; } if (teamB.isEmpty() && n > 0) teamB.add(n > 1 ? 1 : 0); if (you >= teamA.size()) you = 0;
  }
  /** the ship's picture inside the plank's frame (it must stay between the gold rails); returns where the name starts */
  double shipRow(double x, double y, double w, double h, int ship, String name, boolean plate) {
    String key = host.thumbKey(ship); double ih = h * 0.66 - 4, tw = ih * 1.8, tx = x + h * 0.32 + 6, ty = y + h * 0.17 + 2;
    ui.rect(tx - 1, ty - 1, tw + 2, ih + 2, Ui.EDGE, 255); ui.rect(tx, ty, tw, ih, new double[] { 18, 52, 84 }, 255); if (key != null) ui.image(key, tx, ty, tw, ih, 255);
    return tx + tw + 8;
  }
  void play() {
    List<String> names = host.shipNames(); int n = names.size(); fixTeams(n);
    title("Choose your ships", "add ships to your team and to the enemy team   -   the front ship is the one nearest the middle");
    // --- the ship list (scrollable)
    ui.panel(LX, LY, LW, LH, 255); ui.text(LX + LW / 2, LY + 24, 15, "ALL SHIPS  (" + n + ")", Ui.BRASS_HI, true);
    double lt = LY + 52, lb = LY + LH - 22, vis = lb - lt; int rows = (int) (vis / ROW); double total = n * ROW, maxO = Math.max(0, total - vis);
    if (over(LX, LY, LW, LH)) listOff = listOff + Math.signum(wheel) * 46;
    if ("list".equals(activeSlider)) { if (!down) activeSlider = null; else listOff = (my - lt - 20) / Math.max(1, vis - 40) * maxO; }
    listOff = Math.max(0, Math.min(maxO, listOff));
    for (int i = 0; i < n; i++) {
      double y = lt + i * ROW - listOff; if (y < lt - 1 || y + ROW - 4 > lb + 1) continue;
      ui.plate(LX + 22, y, 262, ROW - 6, OAK, false, false, false); double nx = shipRow(LX + 22, y, 262, ROW - 6, i, names.get(i), true);
      String nm = names.get(i); if (nm.length() > 12) nm = nm.substring(0, 11) + ".."; ui.text(nx, y + (ROW - 6) / 2 - 8, 15, nm, Ui.CREAM, false);
      if (btn(LX + LW - 152, y + 9, 56, 34, "+ ally", GREEN, false, 12) && teamA.size() < TEAM_MAX) teamA.add(i);
      if (btn(LX + LW - 92, y + 9, 60, 34, "+ foe", RED, false, 12) && teamB.size() < TEAM_MAX) teamB.add(i);
    }
    if (maxO > 0) {
      double bh = Math.max(30, vis * vis / total), by = lt + (vis - bh) * (listOff / maxO); ui.rect(LX + LW - 32, lt, 8, vis, new double[] { 20, 12, 6 }, 170); ui.rect(LX + LW - 32, by, 8, bh, Ui.BRASS_HI, 240);
      if (pressed && over(LX + LW - 36, lt, 16, vis)) activeSlider = "list";
    }
    // --- the two teams
    teamPanel(AX, "YOUR TEAM", teamA, true); teamPanel(BX, "ENEMY TEAM", teamB, false);
    // --- distances
    double sy = LY + 348;
    if (distSlider("mid", AX, sy, TW * 2 + 12, "Between the teams", mid, 100, 18000, 100)) { /* dragged */ }
    if (distSlider("gap", AX, sy + 50, TW * 2 + 12, "Between ships of a team", gap, 0, 3000, 50)) { }
    boolean one = teamA.size() == 1 && teamB.size() == 1;
    ui.text(AX + TW + 6, sy + 106, 14, teamA.size() + " against " + teamB.size() + (one ? "   (a duel)" : "   (fleet battle)") + "   -   you sail: " + (you < teamA.size() ? names.get(teamA.get(you)) : "?"), SUB, true);
    ui.text(AX + TW + 6, sy + 128, 12, "keys 1-9: ammo   -   your ship is the one marked YOU", DIM, true);
    if (activeSlider != null && !down) activeSlider = null;
    double y = 622;
    if (btn(40, y, 230, 50, one ? "Duel" : "Fight!", GREEN, false, 22)) { if (one) host.duel(teamA.get(0), teamB.get(0), mid); else host.fleet(new ArrayList<>(teamA), new ArrayList<>(teamB), you, mid, gap); }
    if (btn(290, y, 230, 50, "Endless waves", GREEN, false, 20)) host.endless(teamA.get(you));
    if (btn(540, y, 230, 50, "Reload ships", OAK, false, 18)) host.reload();
    if (btn(790, y, 230, 50, "Back", RED, false, 20)) go(screen == Screen.PLAY && !inPort ? Screen.SBMODE : home());
    ui.text(640, 686, 11, host.note(), DIM, true);
  }
  void teamPanel(double x, String head, ArrayList<Integer> team, boolean mine) {
    List<String> names = host.shipNames();
    ui.panel(x, LY, TW, 330, 255); ui.text(x + TW / 2, LY + 24, 15, head + "  (" + team.size() + "/" + TEAM_MAX + ")", mine ? new double[] { 150, 230, 160 } : new double[] { 255, 160, 140 }, true);
    ui.text(x + TW / 2, LY + 42, 11, "the first ship is the front: nearest the middle", DIM, true);
    for (int k = 0; k < team.size(); k++) {
      double y = LY + 64 + k * 50; int ship = team.get(k); boolean isYou = mine && k == you;
      ui.plate(x + 22, y, 205, 46, isYou ? GREEN : OAK, false, false, false); double nx = shipRow(x + 22, y, 205, 46, ship, names.get(ship), true);
      String nm = names.get(ship); if (nm.length() > 11) nm = nm.substring(0, 10) + ".."; ui.text(nx, y + 15, 14, nm, Ui.CREAM, false);
      double bx = x + TW - 26;
      bx -= 28; if (btn(bx, y + 10, 26, 26, "x", RED, false, 14) && !(mine ? team.size() <= 1 : team.size() <= 1)) { team.remove(k); if (mine && (you >= team.size() || k < you)) you = Math.max(0, you - (k < you ? 1 : 0)); break; }
      bx -= 28; if (btn(bx, y + 10, 26, 26, "^", OAK, false, 14) && k > 0) { Collections.swap(team, k, k - 1); if (mine) { if (you == k) you = k - 1; else if (you == k - 1) you = k; } break; }
      if (mine) { bx -= 50; if (btn(bx, y + 10, 46, 26, "YOU", isYou ? GREEN : OAK, isYou, 12)) you = k; }
    }
  }
  boolean distSlider(String id, double x, double y, double w, String label, double v, double lo, double hi, double step) {
    double gh = 34, f = (v - lo) / (hi - lo); boolean hot = over(x, y, w, gh);
    ui.inset(x, y, w, gh, id.equals(activeSlider)); ui.rect(x + 3, y + 3, Math.max(0, (w - 6) * f), gh - 6, new double[] { 150, 100, 40 }, 150);
    ui.plate(x + 2 + (w - 14) * f, y, 10, gh, OAK, id.equals(activeSlider), hot, id.equals(activeSlider));
    ui.text(x + w / 2, y + 8, 16, label + ": " + (int) v + " px", Ui.CREAM, true);
    if (hot && pressed) activeSlider = id;
    if (id.equals(activeSlider) && down) { double nv = lo + (hi - lo) * Math.max(0, Math.min(1, (mx - x - 6) / (w - 12))); nv = Math.round(nv / step) * step; if (nv != v) { if (id.equals("mid")) mid = nv; else gap = nv; return true; } }
    return false;
  }

  // ---- controls
  void controls() {
    title("Controls", "click a key, then press the new key (Esc cancels)");
    double top = 164, bot = 590, lx = 372, kx = 610, kw = 220, rh = 38;
    String[] tabs = { "At the helm", "On foot", "Shipyard" }; String[] tipsT = { "the ship's controls: sail, guns, camera", "the captain away from the wheel: walk, sword", "the shipyard's letter keys" };
    for (int i = 0; i < 3; i++) if (btn(340 + i * 204, 116, 192, 36, tabs[i], i == ctlTab ? GREEN : OAK, false, 18)) { ctlTab = i; scroll = 0; waiting = null; }
    ui.panel(340, top - 8, 600, bot - top + 16, 255);
    ArrayList<Object[]> rows = new ArrayList<>(); String g = "";
    rows.add(new Object[] { "I", tipsT[ctlTab] });
    if (ctlTab == 0) { rows.add(new Object[] { "I", "Hold the left button to charge a shot, release to fire" }); rows.add(new Object[] { "I", "Middle drag / two fingers: pan  -  wheel / pinch: zoom" }); }
    if (ctlTab == 1) { rows.add(new Object[] { "I", "Left button = slash (W + click: overhead cut, S + click: thrust)" }); rows.add(new Object[] { "I", "W at the foot of a ratline climbs it, S climbs down; jump lets go; S + jump goes over the rail (hull wall, boarding bill)" }); rows.add(new Object[] { "I", "Falls over about 70 px hurt (a long fall can kill); on foot these keys win over the ship's keys on the same key" }); }
    for (Settings.Act a : Settings.ACTS) { if (Settings.world(a) != ctlTab) continue; if (!a.group.equals(g)) { g = a.group; rows.add(new Object[] { "H", g }); } rows.add(new Object[] { "A", a }); }
    double total = 0; for (Object[] r : rows) total += r[0].equals("A") ? rh : r[0].equals("H") ? 30 : 26;
    double maxS = Math.max(0, total - (bot - top)); if (over(340, top, 600, bot - top)) scroll = Math.max(0, Math.min(maxS, scroll + Math.signum(wheel) * 40));
    Set<String> clash = st.clashes(); double y = top - scroll;
    for (Object[] r : rows) {
      String t = (String) r[0]; double h = t.equals("A") ? rh : t.equals("H") ? 30 : 26; boolean vis = y >= top - 1 && y + h <= bot + 1;
      if (vis) {
        if (t.equals("H")) { ui.text(640, y + 8, 15, (String) r[1], Ui.BRASS_HI, true); ui.rect(366, y + 26, 548, 1, Ui.BRASS_LO, 255); }
        else if (t.equals("I")) ui.text(640, y + 5, 13, (String) r[1], SUB, true);
        else {
          Settings.Act a = (Settings.Act) r[1]; boolean wait = a.id.equals(waiting); boolean bad = clash.contains(a.id);
          ui.text(lx, y + 9, 16, a.label, SUB, false);
          String label = wait ? "> " + Settings.keyName(st.key(a.id)) + " <" : Settings.keyName(st.key(a.id));
          boolean hot = over(kx, y + 2, kw, h - 6); ui.plate(kx, y + 2, kw, h - 6, bad ? RED : OAK, wait, hot, hot && down);
          ui.text(kx + kw / 2, y + 8, 16, label, wait ? GOLD : bad ? new double[] { 255, 160, 140 } : Ui.CREAM, true);
          if (hot && pressed && !wait) { waiting = a.id; }
          else if (pressed && wait) waiting = null;
        }
      }
      y += h;
    }
    if (waiting != null && key >= 0 && key != Input.Keys.ESCAPE) {
      Settings.Act a = null; for (Settings.Act q : Settings.ACTS) if (q.id.equals(waiting)) a = q;
      if (a != null && (!a.letterOnly || (key >= Input.Keys.A && key <= Input.Keys.Z))) { st.keys.put(a.id, key); waiting = null; host.settingsChanged(); }
      else if (a != null) banner = "Shipyard keys must be letters";
    } else if (waiting != null && key == Input.Keys.ESCAPE) waiting = null;
    if (maxS > 0) { double bh = Math.max(24, (bot - top) * (bot - top) / total), by = top + (bot - top - bh) * (scroll / maxS); ui.rect(924, top, 4, bot - top, new double[] { 20, 12, 6 }, 170); ui.rect(924, by, 4, bh, Ui.BRASS_HI, 240); }
    if (btn(350, 620, 280, 50, "Reset to defaults", RED, false, 19)) { st.resetKeys(); host.settingsChanged(); }
    if (btn(650, 620, 280, 50, "Done", GREEN, false, 20)) { host.settingsChanged(); go(home()); }
    if (!banner.isEmpty()) ui.text(640, 596, 13, banner, new double[] { 255, 170, 150 }, true);
  }

  // ---- settings
  static final String[] ON_OFF = { "OFF", "ON" };
  void settings() {
    title("Settings", null);
    double top = 120, bot = 590, x = 340, w = 600, rh = 46;
    ui.panel(290, top - 8, 700, bot - top + 16, 255);
    ArrayList<String[]> rows = new ArrayList<>();
    String[][] def = { { "H", "VIDEO" }, { "res" }, { "smooth" }, { "sky" }, { "tod" }, { "wx" }, { "flow" }, { "H", "REALISM" }, { "pen" }, { "frac" }, { "H", "WAR" }, { "fmin" }, { "auto" }, { "H", "SENSITIVITY: SHIPYARD" }, { "yz" }, { "yp" }, { "H", "SENSITIVITY: AT SEA" }, { "sz" }, { "sp" }, { "fs" } };
    double total = 0; for (String[] r : def) total += r[0].equals("H") ? 34 : rh;
    double maxS = Math.max(0, total - (bot - top)); if (over(290, top, 700, bot - top)) scroll = Math.max(0, Math.min(maxS, scroll + Math.signum(wheel) * 40));
    double y = top - scroll; boolean changed = false;
    for (String[] r : def) {
      double h = r[0].equals("H") ? 34 : rh; boolean vis = y >= top - 1 && y + h <= bot + 1;
      if (vis) {
        switch (r[0]) {
          case "H": ui.text(640, y + 10, 16, r[1], Ui.BRASS_HI, true); ui.rect(320, y + 30, 640, 1, Ui.BRASS_LO, 255); break;
          case "res": if (btn(x, y + 2, w, h - 8, "Resolution: " + Settings.RES_NAMES[st.res], OAK, false, 18)) { st.res = (st.res + 1) % Settings.RES.length; changed = true; } break;
          case "smooth": if (btn(x, y + 2, w, h - 8, "Smooth sea darkness: " + ON_OFF[st.smoothSea ? 1 : 0] + (st.smoothSea ? "" : "  (low-power)"), st.smoothSea ? GREEN : OAK, false, 18)) { st.smoothSea = !st.smoothSea; changed = true; } break;
          case "sky": if (btn(x, y + 2, w, h - 8, "Sky quality: " + Settings.SKY_NAMES[st.sky], OAK, false, 18)) { st.sky = (st.sky + 1) % 3; changed = true; } break;
          case "wx": if (btn(x, y + 2, w, h - 8, "Weather: " + Settings.WX_NAMES[st.wx], OAK, false, 18)) { st.wx = (st.wx + 1) % Settings.WX_NAMES.length; changed = true; } break;
          case "tod": if (btn(x, y + 2, w, h - 8, "Battles start at: " + Settings.TOD_NAMES[st.tod], OAK, false, 18)) { st.tod = (st.tod + 1) % Settings.TOD_NAMES.length; changed = true; } break;
          case "flow": if (btn(x, y + 2, w, h - 8, "Time passes during a battle: " + ON_OFF[st.timeFlows ? 1 : 0], st.timeFlows ? GREEN : OAK, false, 18)) { st.timeFlows = !st.timeFlows; changed = true; } break;
          case "pen": if (btn(x, y + 2, w, h - 8, "Realistic penetration: " + ON_OFF[st.realPen ? 1 : 0], st.realPen ? GREEN : OAK, false, 18)) { st.realPen = !st.realPen; changed = true; } break;
          case "auto": if (btn(x, y + 2, w, h - 8, "Crew aim by themselves: " + ON_OFF[st.autoAim ? 1 : 0], st.autoAim ? GREEN : OAK, false, 18)) { st.autoAim = !st.autoAim; changed = true; } break;
          case "frac": if (btn(x, y + 2, w, h - 8, "Pre-fractured timber hulls: " + ON_OFF[st.fracture ? 1 : 0], st.fracture ? GREEN : OAK, false, 18)) { st.fracture = !st.fracture; changed = true; } break;
          case "fmin": if (pctSlider("fmin", x, y, w, h, "Minimum power to fire", st.fireMin)) changed = true; break;
          case "yz": if (slider("yz", x, y, w, h, "Zoom speed", st.yardZoom)) changed = true; break;
          case "yp": if (slider("yp", x, y, w, h, "Pan speed", st.yardPan)) changed = true; break;
          case "sz": if (slider("sz", x, y, w, h, "Zoom speed", st.seaZoom)) changed = true; break;
          case "fs": if (slider("fs", x, y, w, h, "Fight mode: how fast the arm follows the mouse", st.fightSens)) changed = true; break;
          default: if (slider("sp", x, y, w, h, "Pan speed", st.seaPan)) changed = true;
        }
      }
      y += h;
    }
    if (activeSlider != null && !down) { activeSlider = null; changed = true; }
    if (maxS > 0) { double bh = Math.max(24, (bot - top) * (bot - top) / total), by = top + (bot - top - bh) * (scroll / maxS); ui.rect(974, top, 4, bot - top, new double[] { 20, 12, 6 }, 170); ui.rect(974, by, 4, bh, Ui.BRASS_HI, 240); }
    if (changed) host.settingsChanged();
    if (btn(440, 620, 400, 50, "Done", GREEN, false, 20)) { host.settingsChanged(); go(home()); }
  }
  boolean slider(String id, double x, double y, double w, double h, String label, double v) {
    double gh = h - 8, f = (v - 0.25) / 2.75; boolean hot = over(x, y + 2, w, gh);
    ui.inset(x, y + 2, w, gh, id.equals(activeSlider));
    ui.rect(x + 3, y + 3, Math.max(0, (w - 6) * f), gh - 2, new double[] { 150, 100, 40 }, 150);
    ui.plate(x + 2 + (w - 14) * f, y + 2, 10, gh, OAK, id.equals(activeSlider), hot, id.equals(activeSlider));
    ui.text(x + w / 2, y + (gh - 18) / 2 + 1, 18, label + ": " + String.format(Locale.ROOT, "%.2f", v) + "x", Ui.CREAM, true);
    if (hot && pressed) activeSlider = id;
    if (id.equals(activeSlider) && down) { double nv = 0.25 + 2.75 * Math.max(0, Math.min(1, (mx - x - 6) / (w - 12))); nv = Math.round(nv * 20) / 20.0; double old = get(id); if (nv != old) { set(id, nv); return true; } }
    return false;
  }
  boolean pctSlider(String id, double x, double y, double w, double h, String label, double v) {
    double gh = h - 8, f = v / 0.6; boolean hot = over(x, y + 2, w, gh);
    ui.inset(x, y + 2, w, gh, id.equals(activeSlider)); ui.rect(x + 3, y + 3, Math.max(0, (w - 6) * f), gh - 2, new double[] { 150, 100, 40 }, 150);
    ui.plate(x + 2 + (w - 14) * f, y + 2, 10, gh, OAK, id.equals(activeSlider), hot, id.equals(activeSlider));
    ui.text(x + w / 2, y + (gh - 18) / 2 + 1, 18, label + ": " + Math.round(v * 100) + "%" + (v == 0 ? "  (off)" : "") + "   (a shorter click fires nothing)", Ui.CREAM, true);
    if (hot && pressed) activeSlider = id;
    if (id.equals(activeSlider) && down) { double nv = 0.6 * Math.max(0, Math.min(1, (mx - x - 6) / (w - 12))); nv = Math.round(nv * 100) / 100.0; if (nv != st.fireMin) { st.fireMin = nv; return true; } }
    return false;
  }
  // ---- hold & warehouse
  int hOff, hStep = 1, hHover = -1; double hFull;
  /** inventory style: two grids of slots (the warehouse, the hold), one slot per kind with its picture and count. A click moves the chosen amount across; the wheel scrolls the rows. */
  void hold() {
    title("Hold & warehouse", "the hold goes to sea with your ship and keeps what is left after a battle; the rest waits in the warehouse");
    Inventory inv = host.inventory(); List<String> names = host.shipNames(); int sh = teamA.isEmpty() ? 0 : teamA.get(Math.min(you, teamA.size() - 1)), cap = host.holdCap(sh);
    ui.panel(240, 120, 800, 470, 255);
    ui.text(640, 134, 15, "Ship: " + (sh < names.size() ? names.get(sh) : "?") + String.format(Locale.ROOT, "     hold space used %.0f of %d units", inv.used(), cap), Ui.BRASS_HI, true);
    ui.text(442, 160, 13, "WAREHOUSE  (click: send to the hold)", SUB, true); ui.text(842, 160, 13, "HOLD  (click: back to the warehouse)", SUB, true);
    final int COLS = 5, ROWS = 4, P = 72, S0 = 66; ArrayList<Integer> wh = new ArrayList<>(), hd = new ArrayList<>();
    inv.refresh(); for (int i = 0; i < Inventory.N; i++) { if (!cp.Known.ammo(i)) continue; if (inv.warehouse[i] > 0) wh.add(i); if (inv.hold[i] > 0) hd.add(i); }
    int most = Math.max(wh.size(), hd.size()), pages = Math.max(0, (most + COLS - 1) / COLS - ROWS); hOff = pages == 0 ? 0 : (int) Math.max(0, Math.min(pages, hOff + Math.signum(wheel)));
    hHover = -1; double[] gx = { 262, 662 };
    for (int g = 0; g < 2; g++) {
      ArrayList<Integer> L = g == 0 ? wh : hd;
      for (int r = 0; r < ROWS; r++) for (int c = 0; c < COLS; c++) {
        int k = (hOff + r) * COLS + c, i = k < L.size() ? L.get(k) : -1; double x = gx[g] + c * P, y = 180 + r * P; boolean hot = i >= 0 && over(x, y, S0, S0);
        ui.inset(x, y, S0, S0, hot);
        if (i < 0) continue; if (hot) hHover = i;
        ui.ammo(i, x + S0 / 2, y + S0 / 2 - 4, 44);
        int n = g == 0 ? inv.warehouse[i] : inv.hold[i]; { String ns = String.valueOf(n); double tw = Ui.textWidth(ns, 13) + 8; ui.rect(x + S0 - tw - 2, y + S0 - 19, tw, 16, new double[] { 20, 14, 8 }, 190); ui.text(x + S0 - 2 - tw / 2, y + S0 - 18, 13, ns, new double[] { 255, 224, 150 }, true); }
        if (hot && pressed) { int mv = g == 0 ? inv.move(i, hStep, cap) : inv.move(i, -hStep, cap); if (g == 0 && mv == 0) hFull = 1.2; host.settingsChanged(); }
      }
    }
    if (pages > 0) ui.text(640, 548, 12, "wheel: more rows", SUB, true);
    ui.text(410, 481, 13, "amount per click:", SUB, true);
    int[] steps = { 1, 10, 100, 100000 }; String[] sn = { "1", "10", "100", "All" };
    for (int k = 0; k < 4; k++) if (btn(540 + k * 62 - 40, 474, 56, 26, sn[k], steps[k] == hStep ? GREEN : OAK, false, 13)) hStep = steps[k];
    if (hFull > 0) { hFull -= 1.0 / 60; ui.text(640, 530, 14, "The hold is full: nothing more fits", new double[] { 255, 140, 120 }, true); }
    if (hHover >= 0) { cp.Data.Ammo am = cp.Data.AMMO_ITEMS[hHover]; ui.text(640, 512, 15, am.name + String.format(Locale.ROOT, "   -   %.1f unit%s each   -   warehouse %d   hold %d", cp.Data.AMMO_META[hHover][0], cp.Data.AMMO_META[hHover][0] == 1 ? "" : "s", inv.warehouse[hHover], inv.hold[hHover]), Ui.CREAM, true); }
    else ui.text(640, 512, 13, "point at a kind to see its size and counts", DIM, true);
    if (btn(250, 600, 230, 48, "Free restock (until the shop)", OAK, false, 14)) { inv.restock(); host.settingsChanged(); }
    if (btn(500, 600, 230, 48, "Done", GREEN, false, 20)) { host.settingsChanged(); go(home()); }
  }
  double get(String id) { switch (id) { case "yz": return st.yardZoom; case "yp": return st.yardPan; case "sz": return st.seaZoom; case "fs": return st.fightSens; default: return st.seaPan; } }
  void set(String id, double v) { switch (id) { case "yz": st.yardZoom = v; break; case "yp": st.yardPan = v; break; case "sz": st.seaZoom = v; break; case "fs": st.fightSens = v; break; default: st.seaPan = v; } }
}
