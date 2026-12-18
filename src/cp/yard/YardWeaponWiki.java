package cp.yard;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.app.Ui;
import cp.draw.Art;
import java.util.ArrayList;
import java.util.List;

/** The weapon wiki: every museum firearm of the collection with its photograph, its real history and measurements (estimates marked), how it plays,
 *  and an animated loading and firing sequence by lock family. Same blueprint look as the sail wiki. Data: res/art/arms.json (made by tools/gen_arms.py). */
public final class YardWeaponWiki {
  final Yard y; public int shown = 0, first = 0, tab = 0; double scroll; public double clock; boolean play = true; int step = -1, lastShown = -1;
  static final double[] BG = { 14, 40, 78 }, OAK = { 34, 82, 138 }, DIM = { 130, 170, 215 }, INK = { 214, 236, 255 }, LINE = { 120, 180, 240 }, HEADC = { 255, 255, 255 }, WARN = { 255, 205, 120 };
  static final double IX = 20, IY = 70, IW = 560, IH = 506, FX = 600, FY = 70, FW = 660, FH = 506;

  public static final class Arm {
    public String id, name, lock, cls, set, date, origin, est, hist; public double lenCm, barrelCm, bore, kg, rangeM, dmg, acc, reloadS, gapS, misfire; public int shots, pw, ph; public double mzx, mzy, ckx, cky, pnx, pny, bb, bt;   // where the muzzle, cock tip, pan, barrel underside and half-thickness are on the picture (0..1)
    boolean est(char c) { return est.indexOf(c) >= 0; }
  }
  static ArrayList<Arm> ALL;
  public static synchronized List<Arm> all() {
    if (ALL != null) return ALL; ALL = new ArrayList<>();
    JsonValue r = new JsonReader().parse(Art.text("arms.json"));
    for (JsonValue j = r.get("items").child; j != null; j = j.next) {
      Arm a = new Arm(); a.id = j.getString("id"); a.name = j.getString("name"); a.lock = j.getString("lock"); a.cls = j.getString("cls"); a.set = j.getString("set"); a.date = j.getString("date"); a.origin = j.getString("origin"); a.est = j.getString("est"); a.hist = j.getString("hist");
      a.lenCm = j.getDouble("lenCm"); a.barrelCm = j.getDouble("barrelCm"); a.bore = j.getDouble("bore"); a.kg = j.getDouble("kg"); a.rangeM = j.getDouble("rangeM"); a.dmg = j.getDouble("dmg"); a.acc = j.getDouble("acc"); a.reloadS = j.getDouble("reloadS"); a.gapS = j.getDouble("gapS"); a.misfire = j.getDouble("misfire");
      a.shots = j.getInt("shots"); a.pw = j.getInt("pw"); a.ph = j.getInt("ph");
      JsonValue an = j.get("an"); a.mzx = an.get("mz").getDouble(0); a.mzy = an.get("mz").getDouble(1); a.ckx = an.get("ck").getDouble(0); a.cky = an.get("ck").getDouble(1); a.pnx = an.get("pn").getDouble(0); a.pny = an.get("pn").getDouble(1); a.bb = an.getDouble("bb"); a.bt = an.getDouble("bt"); ALL.add(a);
    }
    return ALL;
  }
  static final String[] TABS = { "ALL", "PISTOLS", "CARBINES", "MUSKETS", "RIFLES", "BLUNDERBUSS" };
  static boolean inTab(Arm a, int t) {
    switch (t) { case 1: return a.cls.equals("pistol") || a.cls.equals("revolver"); case 2: return a.cls.equals("carbine") || a.cls.equals("fowling"); case 3: return a.cls.equals("musket"); case 4: return a.cls.equals("rifle"); case 5: return a.cls.equals("blunderbuss"); default: return true; }
  }
  List<Arm> shownList() { ArrayList<Arm> l = new ArrayList<>(); for (Arm a : all()) if (inTab(a, tab)) l.add(a); return l; }

  public YardWeaponWiki(Yard y) { this.y = y; }
  public void enter() { if (shown < 0 || shown >= shownList().size()) shown = 0; }
  public void update(double dt) {
    YIn in = y.in; in.textFocus = false; if (in.key((char) 27)) y.weaponWikiOn = false; if (play) clock += dt;
  }
  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, boolean on, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, on, hot, hot && in.down); ui.text(x + w / 2, y0 + (h - size) / 2 - 1, size, label, Ui.CREAM, true); return hot && in.pressed;
  }

  // ---- the steps of every lock family: {title, what happens}, with the seconds the animation spends on each
  static final String[][][] STEPS = {
    /* flintlock_pistol */ { { "HALF-COCK", "Pull the cock back one notch. It is safe: the trigger cannot release it." }, { "PRIME THE PAN", "Open the frizzen and pour a pinch of fine powder into the pan. Snap the frizzen shut over it." }, { "CHARGE", "Tip one measured charge down the muzzle. Never pour from the flask: a spark would blow it up in your hand." }, { "BALL", "Drop the lead ball in, with a scrap of paper or a patch on top." }, { "RAM", "Pull the ramrod, push the ball home on the powder, return the rod." }, { "FULL COCK", "Pull the cock all the way back until it clicks." }, { "AIM AND FIRE", "Squeeze: the flint scrapes the frizzen, throws sparks, the frizzen flips up, the pan flashes and fires the charge." } },
    /* flintlock_musket */ { { "HALF-COCK", "Pull the cock back one notch: the safe position." }, { "BITE THE CARTRIDGE, PRIME", "Tear the paper cartridge with the teeth. A little powder goes into the pan; the frizzen is snapped shut." }, { "CHARGE", "Tip one measured charge down the barrel (measure or paper cartridge, never the flask)." }, { "BALL AND PAPER", "The ball and the paper wad go down on top." }, { "RAM", "Draw the ramrod, ram the ball home with a few strokes, return the rod." }, { "FULL COCK", "Cock it all the way." }, { "AIM AND FIRE", "Squeeze: sparks, flash in the pan, then the bang. About one shot in eight to ten fails." } },
    /* wheellock */ { { "SPAN THE WHEEL", "Wind the wheel up with the spanner (key). The spring tightens and the wheel locks." }, { "PRIME THE PAN", "Pour powder into the pan and close the sliding pan cover." }, { "CHARGE", "Pour the powder down the barrel." }, { "BALL", "The ball goes in with a patch." }, { "RAM", "Ram it home, return the rod." }, { "LOWER THE DOG", "Swing the cock (the 'dog') with its pyrite down against the wheel." }, { "AIM AND FIRE", "The trigger frees the wheel: it spins against the pyrite, throws sparks and fires the pan. No burning match is needed." } },
    /* snaplock */ { { "PRIME THE PAN", "Pour powder into the pan." }, { "CLOSE THE COVER", "Slide the pan cover shut." }, { "CHARGE", "Pour the main charge down the barrel." }, { "BALL", "Ball and wad go in." }, { "RAM", "Ram it home, return the rod." }, { "COCK", "Pull the cock with the flint back until it catches." }, { "AIM AND FIRE", "The trigger opens the pan cover and drops the cock: the flint strikes the steel and the pan flashes." } },
    /* percussion */ { { "HALF-COCK", "Pull the hammer to the first notch." }, { "CHARGE", "Pour the powder down the barrel." }, { "BALL", "The ball (or a paper cartridge) goes in." }, { "RAM", "Ram it home, return the rod." }, { "PLACE THE CAP", "Press a copper percussion cap onto the nipple." }, { "FULL COCK", "Cock the hammer." }, { "AIM AND FIRE", "The hammer falls on the cap: it explodes and fires the charge at once, with no flash pan and almost no delay." } },
    /* revolver */ { { "HALF-COCK", "Cock the hammer to half so the cylinder spins free." }, { "POWDER, EACH CHAMBER", "Pour powder into every chamber in turn." }, { "BALLS", "Seat a ball in each chamber." }, { "RAM THE BALLS", "Press every ball home with the loading lever under the barrel." }, { "CAPS", "Put a cap on each nipple at the back of the cylinder." }, { "COCK", "Cocking the hammer turns the cylinder to the next chamber and locks it." }, { "AIM AND FIRE", "Each pull fires one chamber; the gun is ready again at once." } },
    /* blunderbuss */ { { "HALF-COCK", "The cock goes back to the safe notch." }, { "PRIME THE PAN", "A pinch of powder in the pan, the frizzen closed." }, { "BIG CHARGE", "A large charge of powder goes down the wide throat." }, { "WAD AND SHOT", "A wad, then a handful of lead balls or small shot." }, { "RAM", "Ram it home gently; the bell mouth makes this easy." }, { "FULL COCK", "Cock it." }, { "FIRE", "A wide cloud of pellets leaves the bell mouth. Deadly across a boarding party, nearly useless beyond a few metres." } },
  };
  static final String[] SETN = { "flintlock_pistol", "flintlock_musket", "wheellock", "snaplock", "percussion", "revolver", "blunderbuss" };
  static final String[] SETTITLE = { "FLINTLOCK PISTOL", "FLINTLOCK MUSKET", "WHEELLOCK", "SNAPLOCK (SNAPHAUNCE, MIQUELET)", "PERCUSSION", "REVOLVER", "BLUNDERBUSS" };
  static final double[] DUR = { 1.4, 1.7, 1.5, 1.5, 1.8, 1.3, 2.8 };
  static int setIx(String s) { for (int i = 0; i < SETN.length; i++) if (SETN[i].equals(s)) return i; return 0; }

  /** false: the real photograph with the moving parts drawn over it; true: the older drawn diagram */
  public boolean schematic = false;
  static String f1(double d) { return String.format(java.util.Locale.ROOT, "%.1f", d); }
  static String lenS(double cm) { return f1(cm) + " cm  (" + f1(cm / 2.54) + " in)"; }
  static String boreS(double b) { return String.format(java.util.Locale.ROOT, "%.2f in  (%.1f mm)", b, b * 25.4); }
  static String kgS(double k) { return String.format(java.util.Locale.ROOT, "%.2f kg  (%.1f lb)", k, k * 2.2046); }
  static String lockName(String l) { switch (l) { case "snaphance": return "snaphaunce"; case "miquelet": return "miquelet"; case "wheellock": return "wheellock"; case "percussion": return "percussion cap"; case "revolver": return "revolver (percussion)"; default: return "flintlock"; } }
  static String clsName(String c) { switch (c) { case "pistol": return "pistol"; case "revolver": return "revolver"; case "carbine": return "carbine"; case "fowling": return "fowling / sporting gun"; case "musket": return "musket"; case "rifle": return "rifle"; default: return "blunderbuss"; } }

  String playsText(Arm a) {
    StringBuilder s = new StringBuilder();
    if (a.cls.equals("revolver")) s.append("A percussion revolver. "); else s.append("A ").append(clsName(a.cls)).append(" with a ").append(lockName(a.lock)).append(" lock. ");
    s.append("In the game one load takes about ").append((int) a.reloadS).append(" seconds with the crew doing the steps on the right in order. ");
    if (a.shots > 1) s.append("It holds ").append(a.shots).append(" shots, one every ").append(f1(a.gapS)).append(" seconds, then needs a full reload. ");
    s.append("About 1 shot in ").append((int) Math.round(100 / a.misfire)).append(" misfires: the flash does not light the charge or the flint fails, and the crew must re-prime. ");
    if (a.cls.equals("blunderbuss")) s.append("It throws a wide cone of pellets: very good at the boarding rail, but it falls off after about ").append((int) a.rangeM).append(" m. ");
    else if (a.cls.equals("rifle")) s.append("Rifling spins the ball, so it holds its line to about ").append((int) a.rangeM).append(" m. Loading is slow because the tight ball is forced down the grooves. ");
    else if (a.cls.equals("pistol") || a.cls.equals("revolver")) s.append("It is an officer's or a boarder's weapon: the first shot is for the man in front, then the sword or the club. ");
    else s.append("A smoothbore ball is no longer reliable on a man beyond about ").append((int) a.rangeM).append(" m. Volleys and short range are what make it work. ");
    s.append("Game values are scaled from the real figures; they are not museum data.");
    return s.toString();
  }

  public void draw(Ui ui) {
    List<Arm> L = shownList(); if (shown >= L.size()) shown = 0; Arm a = L.get(shown);
    ui.rect(0, 0, 1280, 720, BG, 255);
    for (double gx = 0; gx < 1280; gx += 40) ui.rect(gx, 0, 0.6, 720, LINE, 22); for (double gy = 0; gy < 720; gy += 40) ui.rect(0, gy, 1280, 0.6, LINE, 22);
    ui.heading(640, 22, 26, "WEAPON WIKI  -  PLATES", HEADC, true);
    if (btn(ui, 1112, 10, 160, 30, "BACK TO SHIPYARD", Yui.GREEN, false, 11.5)) { y.weaponWikiOn = false; return; }
    page(ui, a); sheet(ui, a); strip(ui, L);
  }
  void strip(Ui ui, List<Arm> L) {
    YIn in = y.in; double tw = 150, tx = 30; for (int t = 0; t < TABS.length; t++) { double w = t == 5 ? 130 : 110; if (btn(ui, tx, 584, w, 24, TABS[t], OAK, t == tab, 11)) { tab = t; shown = 0; first = 0; scroll = 0; clock = 0; } tx += w + 6; }
    int n = L.size(), vis = 7; double gap = 6, x0 = 76, w = (1280 - 2 * x0 - (vis - 1) * gap) / vis, h = 32, yy = 626;
    if (Ui.in(in.mx, in.my, 0, yy - 10, 1280, h + 20) && in.wheel != 0) { first += (int) Math.signum(in.wheel); in.wheel = 0; }
    if (shown != lastShown) { lastShown = shown; if (shown < first || shown >= first + vis) first = shown - 3; }
    first = Math.max(0, Math.min(Math.max(0, n - vis), first));
    if (btn(ui, 30, yy, 38, h, "<", OAK, false, 16) && first > 0) first--; if (btn(ui, 1212, yy, 38, h, ">", OAK, false, 16) && first < n - vis) first++;
    for (int k = 0; k < vis && first + k < n; k++) {
      int i = first + k; double x = x0 + k * (w + gap); boolean hot = Ui.in(in.mx, in.my, x, yy, w, h);
      ui.plate(x, yy, w, h, OAK, i == shown, hot, hot && in.down); if (hot && in.pressed) { shown = i; scroll = 0; clock = 0; }
      String nm = L.get(i).name; double sz = Ui.fitSize(nm, 11.5, w - 12); ui.text(x + w / 2, yy + (h - sz) / 2 - 1, sz, nm, Ui.CREAM, true);
    }
    ui.text(640, yy + h + 4, 10, (first + 1) + "-" + Math.min(n, first + vis) + " of " + n + " in this group   (arrows or the mouse wheel show the rest)", DIM, true);
  }

  // ---- the text sheet
  void page(Ui ui, Arm a) {
    YIn in = y.in; YardSailWiki.box(ui, IX, IY, IW, IH, 215);
    ui.heading(IX + IW / 2, IY + 12, Ui.fitSize(a.name, 21, IW - 30) , a.name, HEADC, true);
    ui.text(IX + IW / 2, IY + 42, 11, (a.date + "  -  " + a.origin).toUpperCase(), DIM, true);
    ui.rect(IX + 16, IY + 62, IW - 32, 1, LINE, 140);
    double x0 = IX + 20, top = IY + 70, bot = IY + IH - 10, tw = IW - 40, size = 12;
    List<Object[]> ls = new ArrayList<>();   // {text, colour, gap before, value}
    ls.add(new Object[] { "THE WEAPON", LINE, 0, null }); for (String l : Yui.wrap(a.hist, tw, size)) ls.add(new Object[] { l, INK, 0, null });
    ls.add(new Object[] { "MEASUREMENTS  (a mark ~ means an estimate)", LINE, 10, null });
    String[][] spec = { { "LOCK", lockName(a.lock), null }, { "TYPE", clsName(a.cls), null }, { "LENGTH", lenS(a.lenCm), "L" }, { "BARREL", lenS(a.barrelCm), "B" }, { "BORE", boreS(a.bore), "C" }, { "WEIGHT", kgS(a.kg), "W" } };
    for (String[] r : spec) ls.add(new Object[] { r[0], DIM, 0, (r[2] != null && a.est(r[2].charAt(0)) ? "~ " : "") + r[1] });
    ls.add(new Object[] { "IN THE GAME", LINE, 10, null });
    String[][] g = { { "EFFECTIVE RANGE", (int) a.rangeM + " m" }, { "DAMAGE", "" + (int) a.dmg }, { "ACCURACY", (int) a.acc + " / 10" }, { "RELOAD", (int) a.reloadS + " s" }, { "SHOTS", a.shots + (a.shots > 1 ? "  (every " + f1(a.gapS) + " s)" : "") }, { "MISFIRE", "about 1 in " + (int) Math.round(100 / a.misfire) }, { "ANIMATION SET", SETTITLE[setIx(a.set)] } };
    for (String[] r : g) ls.add(new Object[] { r[0], DIM, 0, r[1] });
    { cp.Firearms.Gun fg = cp.Firearms.get(a.id); if (fg != null) {
      ls.add(new Object[] { "HOW TO GET IT", LINE, 10, null });
      cp.Firearms.Quest q = cp.Firearms.questFor(a.id);
      if (q == null) for (String l : Yui.wrap("Sold in gun shops from about " + fg.from + ", mostly where " + fg.region.toLowerCase() + " guns are made; elsewhere it is an import and costs more.", tw, size)) ls.add(new Object[] { l, INK, 0, null });
      else { ls.add(new Object[] { "NOT FOR SALE", DIM, 0, "quest: " + q.title }); ls.add(new Object[] { "EXISTS FROM", DIM, 0, "" + fg.from + " (rumours three years before)" }); ls.add(new Object[] { "FIND IT AT", DIM, 0, q.port + "   (" + q.kind.toLowerCase() + ", about " + q.cost + " gold)" });
        for (String l : Yui.wrap(q.brief, tw, size)) ls.add(new Object[] { l, INK, 0, null }); }
    } }
    ls.add(new Object[] { "HOW IT PLAYS", LINE, 10, null }); for (String l : Yui.wrap(playsText(a), tw, size)) ls.add(new Object[] { l, INK, 0, null });
    double total = 0; for (Object[] o : ls) total += 16 + (int) o[2]; double maxS = Math.max(0, total - (bot - top));
    if (Ui.in(in.mx, in.my, IX, IY, IW, IH) && in.wheel != 0) { scroll -= Math.signum(in.wheel) * 36; in.wheel = 0; } scroll = Math.max(0, Math.min(maxS, scroll));
    double cy = top - scroll;
    for (Object[] o : ls) {
      cy += (int) o[2];
      if (cy >= top - 2 && cy + 14 <= bot) { boolean hd = o[1] == LINE; ui.text(x0, cy, hd ? 11 : o[3] != null ? 11.5 : size, (String) o[0], (double[]) o[1], false); if (o[3] != null) { String v = (String) o[3]; ui.text(x0 + 150, cy, 11.5, v, v.startsWith("~") ? WARN : INK, false); } }
      cy += 16;
    }
    if (maxS > 0) ui.text(IX + IW - 16, IY + IH - 16, 10, "wheel scrolls", DIM, false);
  }

  // ---- the drawing sheet: the photograph on top, the animated load and fire below
  void sheet(Ui ui, Arm a) {
    YardSailWiki.box(ui, FX, FY, FW, FH, 200); YardSailWiki.grid(ui, FX, FY, FW, FH);
    double px = FX + 14, pyy = FY + 12, pw = FW - 28, ph = schematic ? 150 : 0;
    if (schematic) { double sc = Math.min(pw / a.pw, ph / a.ph) * 0.96, w = a.pw * sc, h = a.ph * sc;
      ui.image("arm_" + a.id, px + (pw - w) / 2, pyy + (ph - h) / 2, w, h, 255);
      ui.text(px + 4, pyy + 2, 10, "PHOTOGRAPH OF A MUSEUM PIECE (cut out)", DIM, false); ui.text(px + pw - 250, pyy + ph - 14, 10, "stock left, muzzle right   " + lenS(a.lenCm), DIM, false);
      ui.rect(px, pyy + ph + 4, pw, 1, LINE, 120); }
    int si = setIx(a.set); String[][] st = STEPS[si]; double cycle = 0; for (int i = 0; i < st.length; i++) cycle += i == st.length - 1 ? DUR[si] + 1.8 : DUR[si]; // the last step lasts longer: fire + smoke
    double t = clock % (cycle + 0.8), acc = 0; int cur = st.length - 1; double u = 1;
    for (int i = 0; i < st.length; i++) { double d = i == st.length - 1 ? DUR[si] + 1.8 : DUR[si]; if (t < acc + d || i == st.length - 1) { cur = i; u = Math.min(1, (t - acc) / d); break; } acc += d; }
    if (step >= 0) { cur = step; u = Math.min(1, (clock % 3.0) / 3.0); }
    double ay = schematic ? pyy + ph + 8 : pyy, ah = schematic ? 188 : 338; if (schematic) demo(ui, a, si, cur, u, px, ay, pw, ah); else photoDemo(ui, a, si, cur, u, px, ay, pw, ah);
    // step list
    double ly = ay + ah + 6; ui.text(px, ly, 10.5, SETTITLE[si] + "  -  LOAD AND FIRE", LINE, false);
    double cw = pw / 2 - 4; for (int i = 0; i < st.length; i++) { int col = i < 4 ? 0 : 1, row = i < 4 ? i : i - 4; double sx = px + col * (cw + 8), sy = ly + 16 + row * 18; boolean on = i == cur;
      if (Ui.in(y.in.mx, y.in.my, sx, sy - 1, cw, 17) && y.in.pressed) { step = step == i ? -1 : i; clock = 0; }
      if (on) ui.rect(sx - 2, sy - 1, cw, 17, OAK, 160); ui.text(sx + 2, sy, 10.5, (i + 1) + ". " + st[i][0], on ? HEADC : DIM, false); }
    ui.text(px + cw + 10, ly + 16 + 3 * 18, 10, Ui.clip(st[cur][1], 10, cw), INK, false);
    String ex = Ui.clip(st[cur][1], 10.5, pw); ui.rect(px, FY + FH - 56, pw, 1, LINE, 100);
    double ty = FY + FH - 50; List<String> wl = Yui.wrap(st[cur][1], pw - 150, 11); for (int i = 0; i < Math.min(2, wl.size()); i++) ui.text(px, ty + i * 14, 11, wl.get(i), INK, false);
    if (btn(ui, FX + FW - 140, FY + FH - 46, 60, 22, play ? "PAUSE" : "PLAY", OAK, false, 10.5)) { play = !play; }
    if (btn(ui, FX + FW - 76, FY + FH - 46, 62, 22, step >= 0 ? "AUTO" : "LOOP", OAK, step >= 0, 10.5)) { step = -1; clock = 0; play = true; }
  }

  static double clamp01(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
  static double smooth(double v) { v = clamp01(v); return v * v * (3 - 2 * v); }
  static final double[] WOOD = { 120, 80, 46 }, WOOD2 = { 150, 104, 62 }, STEEL = { 190, 205, 220 }, DARK = { 60, 66, 76 }, POWD = { 40, 40, 40 }, BALL = { 150, 150, 160 }, FIRE = { 255, 190, 70 }, SMK = { 200, 200, 205 }, BRASS = { 214, 170, 70 };

  Ui U; double K = 1.55, AX, AY, CR;   // the drawing is scaled by K about (AX, AY); nothing is drawn past CR on the right
  void ln(double x0, double y0, double x1, double y1, double w, double[] c, double a) { double X0 = AX + (x0 - AX) * K, X1 = AX + (x1 - AX) * K; if (X0 > CR && X1 > CR) return; U.line(X0, AY + (y0 - AY) * K, X1, AY + (y1 - AY) * K, w * K, c, a); }
  void ci(double x0, double y0, double r, double[] c, double a) { double X = AX + (x0 - AX) * K; if (X + r * K > CR) return; U.circle(X, AY + (y0 - AY) * K, r * K, c, a); }
  void rc(double x0, double y0, double w, double h, double[] c, double a) { double X = AX + (x0 - AX) * K; if (X + w * K > CR) return; U.rect(X, AY + (y0 - AY) * K, w * K, h * K, c, a); }
  void tt(double x0, double y0, double sz, String s2, double[] c, boolean cen) { double X = AX + (x0 - AX) * K; if (X > CR - 40) return; U.text(X, AY + (y0 - AY) * K, sz, s2, c, cen); }

  // ---- the photograph, enlarged, with the moving parts drawn over it: where they are comes from the picture itself (muzzle, cock, pan, underside of the barrel)
  static final double[] PWD = { 30, 28, 26 }, LEAD = { 170, 176, 190 }, COPPER = { 220, 130, 70 }, ROD = { 230, 190, 120 }, HILITE = { 255, 220, 120 };
  /** which effects each step of each lock family shows: K cock, P powder in the pan, F frizzen or cover, C charge poured in the muzzle, B ball dropped in, R ramrod, X cap, W wheel key, Y cylinder, S spark and shot */
  static final String[][] EFF = {
    /* flintlock_pistol */ { "K", "PF", "C", "B", "R", "K", "S" }, /* flintlock_musket */ { "K", "PF", "C", "B", "R", "K", "S" }, /* wheellock */ { "W", "P", "C", "B", "R", "K", "S" },
    /* snaplock */ { "P", "F", "C", "B", "R", "K", "S" }, /* percussion */ { "K", "C", "B", "R", "X", "K", "S" }, /* revolver */ { "K", "Cy", "By", "Ry", "Xy", "K", "S" }, /* blunderbuss */ { "K", "PF", "C", "B", "R", "K", "S" } };
  static final String[][] CAP = {
    { "cock to half", "powder in the pan", "powder down the muzzle", "ball", "ramrod", "cock to full", "fire" }, { "cock to half", "prime the pan", "powder down the barrel", "ball and paper", "ramrod", "cock to full", "fire" },
    { "span the wheel", "powder in the pan", "powder down the muzzle", "ball", "ramrod", "lower the dog", "fire" }, { "powder in the pan", "slide the cover shut", "powder down the muzzle", "ball", "ramrod", "cock", "fire" },
    { "cock to half", "powder down the barrel", "ball", "ramrod", "copper cap", "cock to full", "fire" }, { "cock to half", "powder in each chamber", "a ball in each", "lever rams the balls", "caps on the nipples", "cock turns the cylinder", "fire" },
    { "cock to half", "powder in the pan", "big charge", "wad and shot", "ramrod", "cock to full", "fire" } };
  static double[] xf(double qx, double qy, double bpx, double bpy, double pvx, double pvy, double k, double c, double sn) { double dx = qx - bpx, dy = qy - bpy; return new double[] { pvx + k * (c * dx - sn * dy), pvy + k * (sn * dx + c * dy) }; }
  void photoDemo(Ui ui, Arm a, int si, int cur, double u, double x, double y0, double w, double h) {
    ui.rect(x, y0, w, h, new double[] { 8, 24, 52 }, 150); ui.rect(x, y0, w, 1, LINE, 120); ui.rect(x, y0 + h - 1, w, 1, LINE, 120);
    boolean fire = cur == STEPS[si].length - 1, longGun = a.pw > 3.2 * a.ph;
    double sc = Math.min(w * (longGun ? 0.80 : 0.74) / a.pw, h * 0.66 / a.ph), dw = a.pw * sc, dh = a.ph * sc;
    double rec = fire && u < 0.5 ? Math.max(0, 16 * Math.exp(-u * 9)) * (u > 0.12 ? 1 : u / 0.12) : 0, ox = x + 16 - rec, oy = y0 + h * 0.30 + (h * 0.66 - dh) / 2 - rec * 0.25;
    // the pose: the gun is turned in the hands. Loading from the muzzle (powder, ball, ramrod) is done with the muzzle up, the butt down; everything else with the gun level.
    // pose = {turn, scale, where the butt (pivot) goes}; it is blended from the last step's pose to this step's at the start of each step
    double bpx = ox + 0.10 * dw, bpy = oy + 0.80 * dh;   // the pivot: the butt or the heel of the grip, on the picture
    double Lm = Math.hypot((a.mzx - 0.10) * dw, (a.mzy - 0.80) * dh), kUp = Math.min(1, (h * 0.60) / Math.max(1, Lm)), upX = x + w * 0.40, upY = y0 + h - 22;
    String codeNow = EFF[si][cur], codePrev = EFF[si][(cur + STEPS[si].length - 1) % STEPS[si].length];
    double b = smooth(Math.min(1, u / 0.25)); boolean upNow = codeNow.matches("[CBR].*"), upPrev = codePrev.matches("[CBR].*") && cur > 0;
    double tn = upNow ? 1 : 0, tp = upPrev ? 1 : 0, up = tp + (tn - tp) * b;
    double turn = -1.45 * up, kk = 1 + (kUp - 1) * up, pvx2 = bpx + (upX - bpx) * up, pvy2 = bpy + (upY - bpy) * up;
    if (fire && u < 0.5) turn -= 0.10 * Math.max(0, Math.exp(-u * 9)) * (u > 0.12 ? 1 : u / 0.12);   // the muzzle kicks up
    final double ct = Math.cos(turn), st = Math.sin(turn);
    double cX = ox + dw / 2, cY = oy + dh / 2, tcx = pvx2 + kk * (ct * (cX - bpx) - st * (cY - bpy)), tcy = pvy2 + kk * (st * (cX - bpx) + ct * (cY - bpy));
    ui.imageRot("arm_" + a.id, tcx, tcy, dw * kk, dh * kk, turn, 255, null);
    double[] mP = xf(ox + a.mzx * dw, oy + a.mzy * dh, bpx, bpy, pvx2, pvy2, kk, ct, st), cP = xf(ox + a.ckx * dw, oy + a.cky * dh, bpx, bpy, pvx2, pvy2, kk, ct, st), pP = xf(ox + a.pnx * dw, oy + a.pny * dh, bpx, bpy, pvx2, pvy2, kk, ct, st);
    double mx = mP[0], my = mP[1], cx = cP[0], cy = cP[1], px = pP[0], py = pP[1], th = Math.max(3, a.bt * dh * kk);
    double ax = px, ay = py + th, ddx = mx - ax, ddy = my - ay, dl = Math.max(1, Math.hypot(ddx, ddy)); double nx = Math.cos(Math.atan2(a.mzy * dh - (a.pny + a.bt) * dh, (a.mzx - a.pnx) * dw) + turn), ny = Math.sin(Math.atan2(a.mzy * dh - (a.pny + a.bt) * dh, (a.mzx - a.pnx) * dw) + turn), bang = Math.atan2(ny, nx);   // the barrel's axis towards the muzzle
    boolean settled = Math.abs(turn) < 0.06 && !(fire && u < 0.5);
    String code = EFF[si][cur], key = "arm_" + a.id; double e = u; boolean cyl = code.contains("y");
    // what is being worked is lit with a soft glow and named
    double fx = code.contains("C") || code.contains("B") || code.contains("R") ? mx : code.contains("K") || code.contains("X") ? cx : px, fy = code.contains("C") || code.contains("B") || code.contains("R") ? my : code.contains("K") || code.contains("X") ? cy : py;
    if (cyl) { fx = x + w * 0.80; fy = y0 + h * 0.38; }
    if (!fire) { double pulse = 0.5 + 0.5 * Math.sin(clock * 6); ui.imageRot("fx_glow", fx, fy, 46 + 10 * pulse, 46 + 10 * pulse, 0, 255, null);
      double tx = Math.max(x + 70, Math.min(x + w - 70, fx - (upNow ? 110 : 0))), ty = Math.max(y0 + 16, Math.min(fy - (upNow ? 6 : 52), y0 + h - 30)); if (upNow) ui.line(tx + 50, ty + 6, fx - 12, fy, 1, HILITE, 150); else ui.line(tx, ty + 12, fx, fy - 10, 1, HILITE, 150); ui.text(tx, ty, 11, CAP[si][cur], HILITE, true); }
    // K: the cock is echoed at the angles it passes through, over the photograph: a trail from where it stands to where it goes
    if (code.contains("K") && !fire && settled) { double pvx = cx + 4, pvy = cy + 22; int n = 4; for (int k = 1; k <= n; k++) { double t = smooth(e) * k / n; ui.imageGhost(key, ox, oy, sc, cx - 22, cy - 8, 44, 40, pvx, pvy, -1.05 * t, 70 + 20 * k); } }
    // F: the frizzen or cover swings shut over the pan
    if (code.contains("F") && !fire && settled) { double pvx = px + 9, pvy = py - 1; for (int k = 1; k <= 3; k++) { double t = (1 - smooth(Math.min(1, e * 1.3))) * (1 - 0.25 * k); ui.imageGhost(key, ox, oy, sc, px - 2, py - 30, 30, 32, pvx, pvy, 1.3 * t, 80 + 40 * k); } }
    // P: powder falls into the pan from the flask
    if (code.contains("P") && !fire) { for (int k = 0; k < 10; k++) { double t = (e * 1.5 + k * 0.1) % 1, gx = px + 4 + (k % 4 - 1.5) * 1.6 - 3 * (1 - t), gy = py - 17 + 15 * t; ui.imageRot("fx_grain", gx, gy, 9, 9, k, t < .92 ? 255 : 0, null); }
      ui.imageRot("fx_horn", px + 25.5, py - 28.7, 52, 22, -0.6, 255, null); }   // the narrow spout (left end of the picture) touches the pan
    // C: powder poured into the muzzle from the horn
    if (code.contains("C") && !cyl && !fire) { double hx = mx + 3, hy = my - 13; ui.imageRot("fx_horn", hx + 14, hy - 10, 34, 14, -0.6, 255, null);   // a small measure, not the flask: loose powder next to a lit match is how hands get lost
      for (int k = 0; k < 12; k++) { double t = (e * 1.8 + k * 0.083) % 1; ui.imageRot("fx_grain", hx + (k % 3 - 1) * 1.2, hy + (my - 2 - hy) * t, 8, 8, k * 1.7, 255, null); } }
    // B: the ball (and the wad, or a handful of shot) drops into the muzzle
    if (code.contains("B") && !cyl && !fire) { double t = smooth(e), bs = Math.max(8, th * 1.5), bx = mx - 2, by = my - 46 + 44 * t, al = e < .95 ? 255 : 0; ui.imageRot("fx_ball", bx, by, bs, bs, 0, al, null);
      if (si == 6) for (int k = 1; k < 5; k++) ui.imageRot("fx_ball", bx - 14 + k * 6, by - 4 - k * 3 + (k % 2) * 8, bs * 0.5, bs * 0.5, 0, al, null); }
    // R: the ramrod is drawn out from under the barrel, turned to the muzzle, rammed in and put back
    if (code.contains("R") && !cyl && !fire) {
      double len = Math.min(dl * 0.88, 300), qx = -ny, qy = nx; double out = 0, inside = 0, depth = 0;
      if (e < .2) { out = smooth(e / .2); } else if (e < .3) { out = 1; inside = smooth((e - .2) / .1); } else if (e < .8) { inside = 1; depth = 0.5 + 0.5 * Math.abs(Math.sin((e - .3) / .5 * Math.PI * 3)); }
      else if (e < .9) { inside = 1 - smooth((e - .8) / .1); } else { out = 1 - smooth((e - .9) / .1); }
      double off = th * 2.4 * (1 - inside), adv = 38 * out * (1 - inside) - 16 * depth * inside; double tipx = mx + nx * adv + qx * off, tipy = my + ny * adv + qy * off;
      ui.imageRot("fx_rod", tipx - nx * len / 2, tipy - ny * len / 2, len, Math.max(4, Math.min(6, th * 0.45)), bang + Math.PI, 255, null); }
    // X: a copper cap goes onto the nipple
    if (code.contains("X") && !cyl && !fire) { double t = smooth(e); ui.imageRot("fx_cap", cx + 6, cy - 34 + 30 * t, 11, 11, 0, 255, null); }
    // W: the spanner winds the wheel
    if (code.contains("W") && !fire) { double r = 12, wx = px - 8, wy = py + 14; for (int k = 0; k < 2; k++) ui.imageRot("fx_rod", wx + Math.cos(e * 5 + k * Math.PI) * r * 0.5, wy + Math.sin(e * 5 + k * Math.PI) * r * 0.5, r * 2, 4, e * 5 + k * Math.PI, 255, null); }
    // Y: the chambers of a revolving gun are filled one after the other
    if (cyl && !fire) { double rr = 34, cyx = x + w * 0.80, cyy = y0 + h * 0.38; int n = Math.max(4, Math.min(6, a.shots));
      ui.circle(cyx, cyy, rr * 1.1, new double[] { 30, 36, 46 }, 255); ui.circle(cyx, cyy, rr, new double[] { 70, 78, 90 }, 255);
      for (int k = 0; k < n; k++) { double an = k * 2 * Math.PI / n - Math.PI / 2, chx = cyx + Math.cos(an) * rr * 0.6, chy = cyy + Math.sin(an) * rr * 0.6; boolean done = e * n > k; ui.circle(chx, chy, rr * 0.24, new double[] { 12, 14, 18 }, 255);
        if (done) ui.imageRot(code.startsWith("B") || code.startsWith("R") ? "fx_ball" : code.startsWith("X") ? "fx_cap" : "fx_grain", chx, chy, rr * 0.48, rr * 0.48, k, 255, null); } }
    // S: the spark, the flash, the shot and the smoke
    if (fire) {
      double fu = e; if (fu < 0.5) { double fl = fu < 0.12 ? fu / 0.12 : 1 - (fu - 0.12) / 0.38; fl = clamp01(fl);
        ui.imageRot("fx_flash", px, py - 2, 18 + 22 * fl, 18 + 22 * fl, 0, 255 * fl, null); ui.imageRot("fx_flash", mx + nx * 22, my + ny * 22, 30 + 80 * fl, 30 + 80 * fl, fu * 3, 255 * fl, null);
        for (int k = 0; k < 9; k++) { double an = bang + (k - 4) * 0.2 + 0.05 * Math.sin(k * 7.3), ln2 = (24 + 14 * ((k * 5) % 3)) * (0.4 + fl) * (1 + 3 * fu), d0 = 10 + 28 * fu; ui.imageRot("fx_spark", mx + Math.cos(an) * (d0 + ln2 / 2), my + Math.sin(an) * (d0 + ln2 / 2), ln2, 7, an, 255 * fl, null); } }
      for (int k = 0; k < 9; k++) { double t = clamp01(fu * 1.15 - 0.04 - k * 0.045); if (t <= 0) continue; double sz = 26 + 60 * t + k * 3, spx = mx + nx * (12 + 80 * t) + k * 4 + 10 * t, spy = my + ny * (12 + 80 * t) - 26 * t - k * 3; ui.imageRot("fx_smoke" + (k % 3), spx, spy, sz, sz, k + t * 0.6, 210 * (1 - t) * (1 - 0.04 * k), null); }
      for (int k = 0; k < 5; k++) { double t = clamp01(fu * 1.3 - k * 0.04); if (t <= 0) continue; ui.imageRot("fx_smoke" + (k % 3), px + 6 * t, py - 8 - 24 * t, 16 + 34 * t, 16 + 34 * t, k, 150 * (1 - t), null); }
      double bt2 = clamp01(fu * 3); if (bt2 > 0 && bt2 < 1) ui.imageRot("fx_ball", mx + nx * (20 + 520 * bt2), my + ny * (20 + 520 * bt2), 9, 9, 0, 255 * (1 - bt2), null);
      if (fu < 0.5 && si != 5) ui.text(x + w - 70, y0 + 8, 11, "recoil", HILITE, false);
    }
    ui.text(x + 8, y0 + 5, 9.5, "THE REAL PIECE, WITH THE STEP DRAWN OVER IT", DIM, false); ui.text(x + w - 8 - Ui.textWidth(lenS(a.lenCm), 10), y0 + h - 16, 10, lenS(a.lenCm), DIM, false);
  }

  /** a side-view diagram of the gun (stock left, muzzle right) that goes through the sequence; the weapon's real length decides the drawing's length */
  void demo(Ui ui, Arm a, int si, int cur, double u, double x, double y0, double w, double h) {
    ui.rect(x, y0, w, h, new double[] { 8, 24, 52 }, 150); ui.rect(x, y0, w, 1, LINE, 120); ui.rect(x, y0 + h - 1, w, 1, LINE, 120);
    U = ui; AX = x + 20; AY = y0 + h * 0.6; CR = x + w - 4; double maxCm = 150, room = (w - 70) / K; double L = Math.max(60, Math.min(room, a.lenCm / maxCm * room)), gx = AX + 14, gy = AY;   // gun left end, the bore line
    boolean fire = cur == STEPS[si].length - 1; double fu = fire ? u : 0;
    double rec = fire ? 7 * Math.exp(-fu * 14) * (fu < 0.9 ? 1 : 0) : 0; gx -= rec;
    boolean rev = si == 5; double bl = Math.max(70, L * Math.min(0.78, a.barrelCm / Math.max(1, a.lenCm) + 0.06)), lx = gx + L - bl;   // barrel starts at lx
    double bore = Math.max(3.5, Math.min(11, a.bore * 8)), bt = gy - bore, mx = gx + L;
    boolean blund = si == 6;
    // stock
    ln(gx, gy + 5, lx + 6, gy + 3, 11, WOOD, 255); ln(gx, gy - 2, lx + 6, gy, 5, WOOD2, 200); ln(gx, gy + 5, gx + 2, gy + 24, 12, WOOD, 255);
    // barrel
    ln(lx, gy, mx, gy, bore * 2, DARK, 255); ln(lx, gy - bore + 1.5, mx, gy - bore + 1.5, 1.6, STEEL, 220);
    if (blund) { ln(mx - 22, gy, mx + 6, gy, bore * 2 + 6, DARK, 255); ln(mx - 22, gy - bore, mx + 6, gy - bore - 3, 1.6, STEEL, 220); }
    ci(mx, gy, 2, STEEL, 255);
    // lock position
    double lkx = lx + 26, lky = gy - bore - 2;
    // states of the parts
    double cock = 0, fri = 0, pan = 0, rod = 0, rodD = 0, ball = 0, cap = 0, wheel = 0; int stp = cur;
    double ca = 0;   // cock angle in degrees from vertical, negative leans back
    double cockFull = -50, cockHalf = -22, cockFired = 12;
    if (si == 0 || si == 1 || si == 6) {   // the flintlock family
      switch (stp) { case 0: ca = cockHalf * smooth(u * 2); break; case 1: ca = cockHalf; fri = u < .35 ? smooth(u / .35) : u > .75 ? 1 - smooth((u - .75) / .25) : 1; pan = u > .45 ? 1 : 0; break; case 2: ca = cockHalf; pan = 1; break; case 3: ca = cockHalf; pan = 1; break; case 4: ca = cockHalf; pan = 1; break; case 5: ca = cockHalf + (cockFull - cockHalf) * smooth(u * 1.6); pan = 1; break; default: ca = fu < 0.18 ? cockFull + (cockFired - cockFull) * smooth(fu / 0.18) : cockFired; fri = fu > 0.12 ? 1 : 0; pan = fu < 0.12 ? 1 : 0; break; }
    } else if (si == 3) {
      switch (stp) { case 0: ca = cockFull; fri = 1; break; case 1: ca = cockFull; fri = 1 - smooth(u); pan = 1; break; case 2: case 3: case 4: ca = cockFull; pan = 1; break; case 5: ca = cockFull; pan = 1; break; default: ca = fu < 0.18 ? cockFull + (cockFired - cockFull) * smooth(fu / 0.18) : cockFired; fri = fu > 0.1 ? 1 : 0; pan = fu < 0.12 ? 1 : 0; }
      if (stp == 5) ca = -25 + (cockFull + 25) * smooth(u);
      if (stp <= 4) ca = -25;
    } else if (si == 4) {
      switch (stp) { case 0: ca = cockHalf * smooth(u * 2); break; case 1: case 2: case 3: ca = cockHalf; break; case 4: ca = cockHalf; cap = u; break; case 5: ca = cockHalf + (cockFull - cockHalf) * smooth(u * 1.6); cap = 1; break; default: ca = fu < 0.14 ? cockFull + (cockFired - cockFull) * smooth(fu / 0.14) : cockFired; cap = fu < 0.14 ? 1 : 0; }
    } else if (si == 2) {
      switch (stp) { case 0: wheel = 1.6 * smooth(u); ca = 40; break; case 1: wheel = 1.6; pan = u > .4 ? 1 : 0; ca = 40; break; case 2: case 3: case 4: wheel = 1.6; pan = 1; ca = 40; break; case 5: wheel = 1.6; pan = 1; ca = 40 - 40 * smooth(u); break; default: ca = 0; pan = fu < 0.2 ? 1 : 0; wheel = fu < 0.25 ? 1.6 - 1.6 * smooth(fu / 0.25) : 0; }
    }
    // ramrod
    int ramStep = si == 5 ? 3 : (si == 4 ? 3 : 4);
    if (!rev) { if (stp == ramStep) { if (u < .25) { rod = smooth(u / .25); } else if (u < .8) { rod = 2; rodD = 0.5 + 0.5 * Math.abs(Math.sin((u - .25) / .55 * Math.PI * 3)); } else { rod = 2; rodD = 0; rod = 1 - smooth((u - .8) / .2) ; } } }
    // flints, frizzen and the pan
    if (!rev) {
      double pnx = lkx + 4, pny = lky + 2;
      rc(lkx - 20, lky - 2, 44, 12, STEEL, 235); rc(lkx - 20, lky + 8, 44, 2, DARK, 200);   // lock plate
      if (si <= 1 || si == 3 || si == 6) {   // pan and frizzen
        rc(pnx - 4, pny - 4, 14, 4, BRASS, 255); if (pan > 0) for (int k = 0; k < 5; k++) ci(pnx - 1 + k * 2, pny - 5, 1, POWD, 255);
        double fa = si == 3 ? (1 - fri) * 0 : 0; double fz = fri;   // frizzen angle: closed leans back over the pan, open stands forward
        double ang = Math.toRadians(-14 + 70 * fz); ln(pnx + 10, pny - 3, pnx + 10 + Math.sin(ang) * 20, pny - 3 - Math.cos(ang) * 20, 3, STEEL, 255);
        if (si == 3) { rc(pnx - 4, pny - 6, 14, 3, STEEL, (1 - fri) * 255); }
      }
      if (si == 2) {   // the wheel and the dog
        double wr = 8, wx = lkx + 4, wy = lky + 8; ci(wx, wy, wr, STEEL, 255); ci(wx, wy, wr - 2, DARK, 255); for (int k = 0; k < 6; k++) { double aa = wheel + k * Math.PI / 3; ln(wx, wy, wx + Math.cos(aa) * wr, wy + Math.sin(aa) * wr, 1.2, STEEL, 255); }
        rc(wx - 3, wy - wr - 2, 8, 3, BRASS, pan > 0 ? 255 : 120); if (pan > 0) for (int k = 0; k < 4; k++) ci(wx - 1 + k * 2, wy - wr - 3, 1, POWD, 255);
        if (stp == 0) { double ka = wheel * 1.4; ln(wx + 22 - Math.cos(ka) * 5, wy + 22, wx + 22, wy + 22, 2, BRASS, 255); ci(wx + 22, wy + 22, 4, BRASS, 255); tt(wx + 28, wy + 20, 9.5, "spanner", DIM, false); }
      }
      // the cock / hammer
      double pivx = lkx - 8, pivy = lky - 2, rad = Math.toRadians(ca), len = si == 4 ? 17 : 21;
      double tx = pivx + Math.sin(rad) * len, ty = pivy - Math.cos(rad) * len; ln(pivx, pivy, tx, ty, 3.6, DARK, 255); ci(pivx, pivy, 2.4, STEEL, 255);
      if (si == 4) { ci(tx + Math.cos(rad) * 0, ty, 3.2, STEEL, 255); double nx = lkx + 14, ny = lky - 5; rc(nx - 1.5, ny - 5, 3, 6, BRASS, 255); if (cap > 0) ci(nx, ny - 5.5, 3, new double[] { 210, 120, 60 }, 200 * Math.min(1, cap) + 55 * (fire ? 0 : 1) * (fu < .14 ? 1 : 0)); }
      else { double jx = tx + Math.cos(rad) * 5, jy = ty + Math.sin(rad) * 3; ln(tx, ty, jx, jy, 4.2, STEEL, 255); if (si != 2) rc(tx + 3, ty + 1, 5, 3, new double[] { 150, 130, 100 }, 255); else rc(tx + 2, ty, 5, 3, new double[] { 215, 190, 60 }, 255); }
      // sparks
      if (fire && fu > 0.08 && fu < 0.3 && si != 4) { double p = (fu - .08) / .22; for (int k = 0; k < 9; k++) { double an = -1.9 + k * 0.45; ln(pnx + 3, pny - 8, pnx + 3 + Math.cos(an) * (6 + p * 22), pny - 8 + Math.sin(an) * (4 + p * 16), 1.4, FIRE, 255 * (1 - p)); } if (fu > .12) ci(pnx + 4, pny - 6, 4 + p * 9, FIRE, 200 * (1 - p)); }
      if (fire && si == 4 && fu > .12 && fu < .3) { double p = (fu - .12) / .18; ci(lkx + 14, lky - 8, 3 + p * 10, FIRE, 220 * (1 - p)); }
    } else revolver(ui, a, cur, u, gx, gy, lx, bore, lkx, lky, fu, fire);
    // powder and ball going in at the muzzle (the rear of the cylinder in a revolver is drawn separately)
    if (!rev) {
      int cs = si == 4 ? 1 : si == 6 ? 2 : si == 3 ? 2 : si == 2 ? 2 : 2; int bs = cs + 1; if (si == 6) bs = 3;
      if (stp == cs) { for (int k = 0; k < 14; k++) { double p = (u * 1.4 + k * 0.07) % 1; ci(mx - 4 + (k % 3) - 1, gy - bore - 34 + p * 30, 1.3, POWD, 255 * (1 - p * 0.3)); } ln(mx + 6, gy - bore - 40, mx - 8, gy - bore - 32, 7, new double[] { 130, 90, 50 }, 255); tt(mx + 14, gy - bore - 52, 9.5, "powder", DIM, false); }
      if (si == 6 && stp == 2) tt(mx + 14, gy - bore - 52, 9.5, "big charge", DIM, false);
      if (stp == bs) { double p = smooth(u); int n = si == 6 ? 7 : 1; for (int k = 0; k < n; k++) ci(mx - 4 + (k % 3) * 3 - 3, gy - bore - 36 + p * 33 - k * 5, si == 6 ? 2.2 : 3.2, BALL, 255 * (1 - 0.0)); tt(mx + 14, gy - bore - 52, 9.5, si == 6 ? "wad and shot" : "ball", DIM, false); }
      // the rod
      double rx = mx - 2;
      if (rod == 0 && !(stp == ramStep)) ln(lx + 20, gy + bore + 3, mx - 3, gy + bore + 3, 1.8, WOOD2, 255);   // stowed under the barrel
      else if (stp == ramStep) {
        if (rod < 1 && rod > 0 || rod == 1 || rod == 2) { double lift = rod >= 1 ? 1 : rod; double rl = 64; if (rod < 1 || rod == 1) ln(lx + 20, gy + bore + 3, mx - 3, gy + bore + 3, 1.8, WOOD2, 255 * (1 - lift)); double bot = rod == 2 ? gy - bore - 4 + 0 : gy - bore - 4 - 18 * (1 - lift); double dep = rod == 2 ? rodD * 10 : 0; ln(rx, bot - rl + (rod == 2 ? dep : 0) - (rod == 1 ? 0 : 0), rx, bot + (rod == 2 ? dep : 0), 2.4, WOOD2, 255); rc(rx - 3, bot - rl - 1 + dep, 6, 4, BRASS, 255); }
      }
    }
    // the shot, the muzzle blast, the smoke
    if (fire) { double mf = fu > 0.2 ? (fu - 0.2) / 0.8 : 0;
      if (fu > .2 && fu < .38) { double p = (fu - .2) / .18; ci(mx + 10 + p * 14, gy, 6 + p * 20, FIRE, 230 * (1 - p)); ci(mx + 6, gy, 4 + p * 8, new double[] { 255, 245, 200 }, 255 * (1 - p)); }
      if (fu > .2) { double[][] bp = null; double sx = mx + 8; if (blund) { for (int k = 0; k < 12; k++) { double sp = (k - 5.5) * 0.045, dd = (fu - .2) * 420; ci(sx + dd, gy + Math.sin(sp * 3) * dd * 0.45 + (k % 2) * 0.5, 2.1, BALL, 255 * (1 - clamp01((fu - 0.2) / .75))); } } else { double dd = (fu - .2) * 520; ci(sx + dd, gy, 3.2, BALL, 255 * (1 - clamp01((fu - 0.2) / .75))); ln(sx + dd - 18, gy, sx + dd - 3, gy, 1.5, SMK, 110 * (1 - clamp01((fu - .2) / .5))); }
        for (int k = 0; k < 7; k++) { double sx2 = mx + 6 + mf * (28 + k * 10) + 6 * k, rr = 6 + mf * (10 + k * 3), yy2 = gy - mf * (8 + k * 3) + Math.sin(k) * 4; ci(sx2, yy2, rr, SMK, 150 * (1 - mf)); }
        if (!rev) for (int k = 0; k < 4; k++) ci(lkx + 6 + mf * (12 + k * 8), lky - 8 - mf * (10 + k * 5), 4 + mf * (8 + k), SMK, 110 * (1 - mf)); }
    }
    ui.text(x + 6, y0 + 4, 10, "SCHEMATIC  (not the exact lock of this piece)   " + (cur + 1) + "/" + STEPS[si].length + "  " + STEPS[si][cur][0], DIM, false);
  }

  /** the revolver: the cylinder seen from the side as a ring of chambers that fills, seats, caps and fires */
  void revolver(Ui ui, Arm a, int cur, double u, double gx, double gy, double lx, double bore, double lkx, double lky, double fu, boolean fire) {
    double cx = lx + 40, cy = gy + 2, r = 17; int n = Math.max(5, a.shots);
    rc(cx - 8, cy - 26, 36, 8, DARK, 255); rc(cx - 6, cy + 14, 30, 10, WOOD, 255);   // frame and grip top
    ci(cx, cy, r, STEEL, 255); ci(cx, cy, r - 3, DARK, 255);
    for (int k = 0; k < n; k++) { double an = -Math.PI / 2 + k * 2 * Math.PI / n + (cur == 5 || fire ? Math.PI * 2 / n * smooth(cur == 5 ? u : 0) : 0); double qx = cx + Math.cos(an) * (r - 7), qy = cy + Math.sin(an) * (r - 7);
      boolean powder = cur >= 2 || (cur == 1 && u > k / (double) n), ball = cur >= 3 || (cur == 2 && u > k / (double) n), seated = cur >= 4 || (cur == 3 && u > k / (double) n), capd = cur >= 5 || (cur == 4 && u > k / (double) n);
      ci(qx, qy, 4, new double[] { 20, 24, 30 }, 255); if (powder) ci(qx, qy, 3.2, POWD, 255); if (ball) ci(qx, qy, seated ? 2.2 : 2.8, BALL, 255); if (capd) ci(qx + 3, qy - 3, 1.4, new double[] { 210, 120, 60 }, 255); }
    rc(cx - 9, cy - 28, 6, 10, DARK, 255);   // hammer
    double ha = cur == 0 ? -20 * smooth(u * 2) : cur >= 5 ? -45 : -10; if (fire) ha = fu < .15 ? -45 + 57 * smooth(fu / 0.15) : 12; double hr = Math.toRadians(ha); ln(cx - 14, cy - 18, cx - 14 + Math.sin(hr) * 18, cy - 18 - Math.cos(hr) * 18, 4, DARK, 255);
    if (fire && fu > .12 && fu < .3) ci(cx - 2, cy - 21, 4 + (fu - .12) / .18 * 10, FIRE, 220 * (1 - (fu - .12) / .18));
    if (cur == 3) { double lvx = lx + 20; ln(lvx, gy + bore + 4, lvx + 26, gy + bore + 4 + 12 * smooth(Math.abs(Math.sin(u * Math.PI * 3))), 3, BRASS, 255); tt(lvx + 30, gy + bore + 10, 9.5, "loading lever", DIM, false); }
  }
}
