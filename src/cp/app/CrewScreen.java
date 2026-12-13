package cp.app;

import cp.Jobs;
import cp.Roster;
import cp.Weapon;
import java.util.*;

/** The crew screen, in the lobby and at sea: every sailor (aboard or in the tavern), his rank and skill, and the weapon in each hand taken from the stock (the store will fill it later).
 *  Immediate mode in 1280 x 720 units; no OpenGL. At sea (atSea) only the weapons can change; in the lobby sailors can also be sent to the tavern or taken aboard (up to the ship's bunks). */
public final class CrewScreen {
  public boolean atSea; public int cap = 16; public Runnable changed = () -> {};
  public int tab, sel = -1, jsel = 0; double off, wheel; boolean down, pressed; double mx, my; Ui ui;
  static final double[] OAK = { 43, 95, 143 }, GREEN = { 47, 122, 76 }, RED = { 138, 58, 47 }, GOLD = { 255, 232, 156 }, DIM = { 200, 186, 150 };
  static final double LX = 40, LY = 150, LW = 600, LH = 470, ROW = 46, RX = 660, RW = 580;

  boolean over(double x, double y, double w, double h) { return Ui.in(mx, my, x, y, w, h); }
  boolean btn(double x, double y, double w, double h, String label, double[] role, boolean on, double size) {
    boolean hot = over(x, y, w, h); ui.plate(x, y, w, h, role, on, hot, hot && down); double fs = ui.fit(label, size, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && pressed;
  }
  List<Roster.Sailor> shown(Roster R) { ArrayList<Roster.Sailor> l = new ArrayList<>(); for (Roster.Sailor s : R.sailors) if (atSea ? s.aboard : (tab == 0) == s.aboard) l.add(s); return l; }

  /** one frame; returns true when the player closes the screen */
  public boolean frame(Ui ui, double mx, double my, boolean down, boolean pressed, double wheel) {
    this.ui = ui; this.mx = mx; this.my = my; this.down = down; this.pressed = pressed; Roster R = Roster.R; boolean close = false;
    ui.image("bg_hold", 0, 0, 1280, 720, 255); ui.rect(0, 0, 1280, 720, new double[] { 6, 4, 4 }, 120);
    ui.panel(40, 6, 1200, 102, 240); ui.text(640, 38, 22, atSea ? "THE CREW" : "CREW & TAVERN", GOLD, true);
    ui.text(640, 63, 12, "aboard " + R.aboardCount() + " of " + cap + " bunks" + (R.aboardCount() > cap ? " (the first " + cap + " sail, the rest stay ashore)" : "") + "   -   " + (R.sailors.size() - R.aboardCount()) + " in the tavern   -   " + (atSea ? "the battle is paused; weapons change at once" : "the tavern keeps the sailors who stay ashore"), Ui.CREAM, true);
    ui.text(640, 77, 12, R.dateLabel() + "   -   food " + (int) R.feedTotal() + " ("  + days(R.foodDays()) + ")   -   lime & lemon juice " + (int) R.citrus + " (" + days(R.citrusDays()) + ")", R.foodDays() < 7 || R.citrusDays() < 7 ? new double[] { 255, 150, 120 } : Ui.CREAM, true);
    if (btn(460, 110, 140, 34, "JOBS", OAK, tab == 2, 15)) { tab = 2; sel = -1; off = 0; }
    if (tab == 2) {
      if (atSea) { if (btn(40, 110, 200, 34, "CREW", OAK, false, 15)) { tab = 0; sel = -1; } } else { if (btn(40, 110, 200, 34, "ABOARD", OAK, false, 15)) { tab = 0; sel = -1; } if (btn(250, 110, 200, 34, "TAVERN", OAK, false, 15)) { tab = 1; sel = -1; } }
      boolean c = jobs(R); if (btn(540, 640, 200, 44, "CLOSE", GREEN, false, 20)) c = true; return c;
    }
    if (!atSea) {
      if (btn(40, 110, 200, 34, "ABOARD (" + R.aboardCount() + ")", OAK, tab == 0, 15)) { tab = 0; sel = -1; off = 0; }
      if (btn(250, 110, 200, 34, "TAVERN (" + (R.sailors.size() - R.aboardCount()) + ")", OAK, tab == 1, 15)) { tab = 1; sel = -1; off = 0; }
    }
    List<Roster.Sailor> L = shown(R); ui.panel(LX, LY, LW, LH, 235);
    double vis = LH - 42, total = L.size() * ROW, maxO = Math.max(0, total - vis); if (over(LX, LY, LW, LH)) off += Math.signum(wheel) * ROW; off = Math.max(0, Math.min(maxO, off));
    if (L.isEmpty()) ui.text(LX + LW / 2, LY + 200, 18, atSea || tab == 0 ? "Nobody is aboard." : "The tavern is empty.", new double[] { 255, 224, 150 }, true);
    if (sel >= L.size()) sel = -1;
    for (int i = 0; i < L.size(); i++) {
      double y = LY + 22 + i * ROW - off; if (y < LY + 18 || y + ROW - 4 > LY + LH - 20) continue; Roster.Sailor s = L.get(i);
      boolean hot = over(LX + 22, y, LW - 60, ROW - 6); ui.plate(LX + 22, y, LW - 60, ROW - 6, OAK, i == sel, hot, hot && down); if (hot && pressed) sel = i;
      ui.text(LX + 34, y + 4, 14, Ui.clip(s.name, 14, 126), Ui.CREAM, false); ui.text(LX + 34, y + 22, 11, Ui.clip(s.rank(), 11, 126), DIM, false);
      ui.gauge(LX + 166, y + 6, 80, 8, s.skill(), new double[] { 220, 170, 50 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1);
      String m = wname(s.main), o = wname(s.off); double wr = LW - 60 - 238 - 70; ui.text(LX + 262, y + 4, 12, Ui.clip("main: " + m, 12, wr), Ui.CREAM, false); ui.text(LX + 262, y + 22, 12, Ui.clip("off: " + o, 12, wr), DIM, false);
      if (s.job != null) { String jb = Jobs.ABBR[Jobs.index(s.job)]; double jf = Ui.fitSize(jb, 12, 62); ui.text(LX + LW - 78, y + 14, jf, jb, GOLD, true); }
    }
    if (maxO > 0) { double bh = Math.max(30, vis * vis / total), by = LY + 22 + (vis - bh) * (off / maxO); ui.rect(LX + LW - 28, LY + 22, 8, vis, new double[] { 20, 12, 6 }, 170); ui.rect(LX + LW - 28, by, 8, bh, Ui.BRASS_HI, 240); }
    // the chosen sailor
    ui.panel(RX, LY, RW, LH, 235);
    if (sel >= 0 && sel < L.size()) detail(R, L.get(sel));
    else ui.text(RX + RW / 2, LY + 200, 17, "Choose a sailor on the left.", new double[] { 255, 224, 150 }, true);
    if (btn(540, 640, 200, 44, "CLOSE", GREEN, false, 20)) close = true;
    return close;
  }
  static String wname(String id) { if (id == null) return "bare hands"; Weapon w = Weapon.get(id); return w == null ? id : w.name; }
  void detail(Roster R, Roster.Sailor s) {
    double x = RX + 24, y = LY + 16; ui.text(x, y, 22, s.name, GOLD, false); ui.text(x, y + 30, 14, s.rank() + "   -   " + s.battles + " battles, " + s.kills + " kills", Ui.CREAM, false);
    ui.text(x, y + 56, 12, "SKILL", DIM, false); ui.gauge(x + 60, y + 57, 240, 12, s.skill(), new double[] { 220, 170, 50 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1);
    ui.text(x + 316, y + 56, 12, Math.round(s.skill() * 100) + "%", Ui.CREAM, false);
    ui.text(x, y + 76, 12, "drowning chance each minute in the water: " + Math.round(Roster.drownChance(s.skill()) * 100) + "%", DIM, false);
    ui.text(x, y + 92, 12, (s.hunger > 0.05 ? "hunger: " + String.format(Locale.ROOT, "%.1f", s.hunger) + " of his " + (int) s.starveAt + " days   " : "") + (s.scurvy > 0.05 ? "scurvy: " + (int) s.scurvy + " of " + (int) Roster.SCURVY_FATAL + " days" : "") + (s.cold > 0.3 ? "   cold: " + (int) s.cold + " of " + (int) Roster.COLD_FATAL : "") + (s.frost > 0.05 ? "   frostbite " + (int) (s.frost * 100) + "%" : "") + (s.maimed ? "   lost fingers and toes" : "") + (s.hunger <= 0.05 && s.scurvy <= 0.05 && s.cold <= 0.3 ? "well fed, no scurvy" : ""), s.hunger > 0.05 || s.scurvy > 14 || s.cold > 3 ? new double[] { 255, 150, 120 } : DIM, false);
    for (int h = 0; h < 2; h++) {
      double ry = y + 108 + h * 116; ui.text(x, ry, 14, h == 0 ? "MAIN HAND" : "OTHER HAND", Ui.BRASS_HI, false);
      String cur = h == 0 ? s.main : s.off; Weapon w = cur == null ? null : Weapon.get(cur); boolean blocked = h == 1 && s.main != null && Weapon.get(s.main) != null && Weapon.get(s.main).hands == 2;
      List<String> ch = R.choices(s, h); int idx = ch.indexOf(cur); if (idx < 0) idx = 0;
      if (blocked) { ui.text(x, ry + 28, 15, "(both hands are on the " + wname(s.main).toLowerCase() + ")", DIM, false); continue; }
      if (btn(x, ry + 22, 40, 36, "<", OAK, false, 20) && ch.size() > 1) pick(R, s, h, ch.get((idx + ch.size() - 1) % ch.size()));
      if (btn(x + 420, ry + 22, 40, 36, ">", OAK, false, 20) && ch.size() > 1) pick(R, s, h, ch.get((idx + 1) % ch.size()));
      ui.plate(x + 48, ry + 22, 364, 36, new double[] { 60, 50, 40 }, false, false, false);
      ui.text(x + 230, ry + 31, 17, w == null ? "bare hands" : w.name + (w.id.equals("pistol") ? "" : ""), Ui.CREAM, true);
      ui.text(x + 470, ry + 24, 12, w == null ? "" : "in stock: " + R.stock(w.id), DIM, false);
      if (w != null) ui.text(x, ry + 66, 12, String.format(Locale.ROOT, "%s   -   %.2f m   -   %s   -   damage %.0f-%.0f   speed x%.2f", w.family, w.lenM, w.hands == 2 ? "two hands" : "one hand", w.dmin, w.dmax, w.speed), DIM, false);
    }
    ui.text(x, LY + 336, 14, "JOB", Ui.BRASS_HI, false);
    if (!s.aboard) ui.text(x + 60, LY + 337, 13, "(only sailors aboard can hold a job)", DIM, false);
    else { int cj = Jobs.index(s.job);
      if (btn(x + 60, LY + 330, 36, 30, "<", OAK, false, 18)) { Jobs.assign(R, s, cj <= -1 ? Jobs.N - 1 : cj - 1); changed.run(); }
      ui.plate(x + 100, LY + 330, 250, 30, new double[] { 60, 50, 40 }, false, false, false); ui.text(x + 225, LY + 337, 15, cj < 0 ? "no job" : Jobs.NAME[cj], cj < 0 ? DIM : GOLD, true);
      if (btn(x + 354, LY + 330, 36, 30, ">", OAK, false, 18)) { Jobs.assign(R, s, cj + 1 >= Jobs.N ? -1 : cj + 1); changed.run(); }
      if (cj >= 0) ui.text(x, LY + 366, 11, Jobs.ROLE[cj], DIM, false); }
    if (!atSea) {
      if (s.aboard) { if (btn(x, LY + LH - 70, 230, 40, "Send to the tavern", RED, false, 16)) { s.aboard = false; R.dirty = true; sel = -1; changed.run(); } }
      else if (btn(x, LY + LH - 70, 230, 40, R.aboardCount() >= cap ? "No free bunk" : "Take aboard", R.aboardCount() >= cap ? RED : GREEN, false, 16) && R.aboardCount() < cap) { s.aboard = true; R.dirty = true; sel = -1; changed.run(); }
    }
  }
  void pick(Roster R, Roster.Sailor s, int hand, String id) { if (R.equip(s, hand, id)) changed.run(); }
  public static String days(double d) { return d > 900 ? "no crew" : d < 1 ? "under a day" : (int) d + " days"; }
  /** the job board: who does what, how well, and who is missing; click a job, then a sailor to give it to him */
  boolean jobs(Roster R) {
    double[] q = atSea && cp.World.S != null ? cp.World.S.jobQ : Jobs.quality(R.aboard());
    ui.panel(LX, LY, LW, LH, 235);
    for (int j = 0; j < Jobs.N; j++) {
      double y = LY + 22 + j * ROW; boolean hot = over(LX + 22, y, LW - 44, ROW - 6); ui.plate(LX + 22, y, LW - 44, ROW - 6, OAK, j == jsel, hot, hot && down); if (hot && pressed) jsel = j;
      List<Roster.Sailor> h = Jobs.holders(R.aboard(), j); StringBuilder who = new StringBuilder(); for (Roster.Sailor s : h) { if (who.length() > 0) who.append(", "); who.append(s.name); }
      boolean vacant = q[j] <= 0; ui.text(LX + 34, y + 4, 14, Jobs.NAME[j] + (Jobs.SLOTS[j] > 1 ? " (" + Math.min(h.size(), Jobs.SLOTS[j]) + "/" + Jobs.SLOTS[j] + ")" : ""), Ui.CREAM, false);
      ui.text(LX + 34, y + 22, 12, vacant ? "NOBODY DOES IT" : who.toString(), vacant ? new double[] { 255, 130, 110 } : DIM, false);
      ui.gauge(LX + 390, y + 10, 120, 10, q[j], vacant ? new double[] { 210, 60, 48 } : q[j] < 0.7 ? new double[] { 220, 170, 50 } : new double[] { 70, 170, 84 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1);
    }
    ui.panel(RX, LY, RW, LH, 235); double x = RX + 24, y = LY + 16; int j = jsel;
    ui.text(x, y, 22, Jobs.NAME[j], GOLD, false); ui.text(x, y + 30, 12, Jobs.ROLE[j], Ui.CREAM, false);
    ui.text(x, y + 50, 12, "In the game: " + Jobs.EFFECT[j], DIM, false);
    ui.text(x, y + 84, 14, "now: " + Jobs.now(j, q[j]) + (q[j] <= 0 ? "   (vacant: the worst)" : ""), q[j] <= 0 ? new double[] { 255, 130, 110 } : Ui.CREAM, false);
    ui.text(x, y + 112, 13, "GIVE IT TO (sailors aboard, best first)", Ui.BRASS_HI, false);
    ArrayList<Roster.Sailor> pool = new ArrayList<>(R.aboard()); pool.sort((a, b) -> Double.compare(b.skill(), a.skill()));
    for (int i = 0; i < Math.min(8, pool.size()); i++) {
      Roster.Sailor s = pool.get(i); double ry = y + 134 + i * 34; boolean mine = Jobs.index(s.job) == j; boolean hot = over(x, ry, RW - 48, 30);
      ui.plate(x, ry, RW - 48, 30, mine ? GREEN : OAK, mine, hot, hot && down); ui.text(x + 10, ry + 8, 13, s.name, Ui.CREAM, false);
      ui.text(x + 250, ry + 9, 12, s.job == null ? "no job" : Jobs.NAME[Jobs.index(s.job)], mine ? GOLD : DIM, false); ui.text(x + 420, ry + 9, 12, "skill " + Math.round(s.skill() * 100) + "%", DIM, false);
      if (hot && pressed) { if (mine) Jobs.assign(R, s, -1); else Jobs.assign(R, s, j); changed.run(); }
    }
    if (btn(x, LY + LH - 50, 200, 36, "AUTO-ASSIGN ALL", GREEN, false, 14)) { for (Roster.Sailor s : R.sailors) s.job = null; Jobs.autoAssign(R); changed.run(); }
    if (btn(x + 220, LY + LH - 50, 180, 36, "CLEAR ALL", RED, false, 14)) { for (Roster.Sailor s : R.sailors) s.job = null; R.dirty = true; changed.run(); }
    return false;
  }
}
