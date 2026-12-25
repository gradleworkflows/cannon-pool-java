package cp.app;

import com.badlogic.gdx.utils.*;
import cp.*;
import cp.draw.*;
import cp.yard.*;
import java.util.*;

/** The duel ring: one fighter against one, in a bare room, on a flat floor, no ship and no sea, to try the fight mode on its own.
 *  The same captain code as the battle (walk, crouch, jump, fight mode, guard, grip, attack keys) and the same crew fencing brain for the enemy. */
public final class DuelRing {
  public final SceneView scene = new SceneView(); public final Ui ui = new Ui();
  Design design; public Squad P, E; public Crew me, foe; double t, cx = 0, cy = -50, z = 3.2, endT; int wi = 0, wins, losses, round; String foeName = ""; final Random rnd = new Random();
  List<Weapon> wl = new ArrayList<>(); boolean won, lost, hide;
  public boolean quit; final ArrayList<double[]> sparks = new ArrayList<>();
  static final double[] INK = { 20, 30, 48 }, GOLD = { 214, 160, 60 };

  public DuelRing() {
    for (Weapon w : Weapon.all()) if (w.gunId == null) wl.add(w);
    try { String js = com.badlogic.gdx.Gdx.files != null ? com.badlogic.gdx.Gdx.files.internal("duel_ring.json").readString("UTF-8") : new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/duel_ring.json"))); design = Design.from(new JsonReader().parse(js)); } catch (Exception e) { throw new RuntimeException(e); }
    for (int i = 0; i < wl.size(); i++) if ("arming".equals(wl.get(i).id)) wi = i;
    start();
  }
  void start() {
    Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = false; won = lost = false; endT = 0; round++;
    P = Squad.of(design, null, 0, rnd.nextLong()); E = Squad.of(design, null, 1, rnd.nextLong()); P.foe = E; E.foe = P; P.makeCaptain(); me = P.captain; P.helm = false; P.showInside = E.showInside = true;
    Weapon w = wl.isEmpty() ? null : wl.get(wi % wl.size()); if (w != null) me.arm(w, null);
    Weapon fw = wl.isEmpty() ? null : wl.get(rnd.nextInt(wl.size())); foeName = fw == null ? "" : fw.name;
    me.settleForTest(P.top.get(16)); me.face = 1;
    int fn = E.top.get(E.top.size() - 16); double bd = 1e18; for (int i = 0; i < E.top.size(); i++) { int nd = E.top.get(i); double dd = Math.abs(E.nav.nodes.get(nd)[0] - (me.x + 300)); if (dd < bd) { bd = dd; fn = nd; } }      // the foe starts a few sword-lengths away, not across the whole room
    foe = new Crew(E, fn); E.crew.add(foe); foe.stationTop(fn); if (fw != null) foe.arm(fw, null);
    foe.face = -1; E.alarm(true); me.fadeA = foe.fadeA = 1; me.fadeT = foe.fadeT = 0; cx = (me.x + foe.x) / 2; cy = me.y - 38;
    double fx0 = 1e18, fx1 = -1e18; for (int nd : P.top) { double xx = P.nav.nodes.get(nd)[0]; fx0 = Math.min(fx0, xx); fx1 = Math.max(fx1, xx); } for (Squad q : new Squad[] { P, E }) { q.duelFloor = me.y; q.duelX0 = -418; q.duelX1 = 418; }      // the ring's floor: a fighter knocked down lies on it
  }
  public void frame(double dt, InputState in, boolean esc) { if (Crew.hitStop > 0) { Crew.hitStop -= dt; dt *= 0.08; }      /* a landed blow holds the whole fight still for an instant */
    cp.draw.FightPuppet.tick(dt);
    if (esc) { quit = true; return; }
    t += dt; if (in.restart) { start(); in.restart = false; }
    if (in.use) { wi++; start(); }                         // E: the next weapon, a new bout
    boolean over = me.dead() || foe.dead() || foe.yielded; if (over) { endT += dt; if (me.dead()) lost = true; else won = true; if (endT < 0.02) { if (won) wins++; else losses++; } }
    // the captain's controls, the same as in the battle
    Squad sq = P; sq.capAimOn = !(in.cx == 0 && in.cy == 0); sq.capHold = in.mouse;
    if (sq.capAimOn) { sq.capAimX = cx + (in.cx - 640) / z; sq.capAimY = cy + (in.cy - 360) / z; }
    if (in.fight) sq.capFight = !sq.capFight; if (in.grip && sq.capFight) me.cycleGrip(); if (me.dead()) sq.capFight = false; sq.capGuard = in.rmouse && sq.capFight;
    if (sq.capAimOn && sq.capFight && !Crew.CURSOR_LEAD) { double[] c = me.fightClamp(sq.capAimX, sq.capAimY); if (c[2] > 0) { sq.capAimX = c[0]; sq.capAimY = c[1]; in.warp = true; in.warpX = 640 + (c[0] - cx) * z; in.warpY = 360 + (c[1] - cy) * z; } }
    sq.capDx = (in.walkR ? 1 : 0) - (in.walkL ? 1 : 0); sq.capDy = (in.down ? 1 : 0) - (in.up ? 1 : 0); sq.capRun = in.run; if (in.jump) sq.capJump = true;
    for (int i = 0; i < 6; i++) if (in.atk[i]) sq.capAtk = Battle.ATK_VARIANT[i]; if (sq.capAtk < 0 && in.mouse && !sq.capFight) sq.capAtk = in.up ? 1 : in.down ? 2 : 0;
    if (!foe.dead() && !me.dead()) foe.duelAggro(me);
    P.update(dt); E.update(dt); P.showInside = E.showInside = true;
    for (Crew c : new Crew[] { me, foe }) if (c.rd == null && !c.dead() && c.y > P.duelFloor + 4) { int best = -1; double bd = 1e18; Squad q = c == me ? P : E; for (int nd : q.top) { double dd = Math.abs(q.nav.nodes.get(nd)[0] - c.x); if (dd < bd) { bd = dd; best = nd; } } if (best >= 0) { if (c == me) me.settleForTest(best); else c.stationTop(best); } }      // the ring has one floor: nobody drops through a hatch to a deck below
    for (Squad q : new Squad[] { P, E }) for (double[] e : q.events) if (e[0] == 3) sparks.add(new double[] { e[1], e[2], 0 });
    for (Iterator<double[]> it = sparks.iterator(); it.hasNext(); ) { double[] sp = it.next(); sp[2] += dt; if (sp[2] > 0.18) it.remove(); }
    // the camera follows the middle of the two, a little ahead of the captain
    { double span = Math.abs(me.x - foe.x), zt = P.capFight ? Math.max(3.2, Math.min(6.0, 900 / (span + 70))) : 3.2, fit = 1100 / (span + 220); zt = Math.min(zt, Math.max(0.7, fit)); z += (zt - z) * Math.min(1, dt * 3.5); }       // both fencers always in view: far apart the view pulls out, close it comes in       // fight mode: the view comes in on the two fencers
    double tx = (me.x + foe.x) / 2, ty = me.y - 38; cx += (tx - cx) * Math.min(1, dt * 4); cy += (ty - cy) * Math.min(1, dt * 4);
    if (in.hideGui) hide = !hide;
    draw();
  }
  void draw() {
    scene.top.clear(); scene.sky = false;
    Batch2 b = scene.top; double L = -430, R = 430;
    // the room: a dark back wall of planks, a floor of boards, a beam above, two lanterns' worth of light left to the renderer
    b.fill(new double[][] { { L - 600, -420 }, { R + 600, -420 }, { R + 600, 0 }, { L - 600, 0 } }, 52, 40, 32, 255);
    for (int i = 0; i < 14; i++) { double y = -420 + i * 30; b.fill(new double[][] { { L - 600, y }, { R + 600, y }, { R + 600, y + 2 }, { L - 600, y + 2 } }, 36, 28, 22, 255); }
    for (int i = -8; i <= 8; i++) { double x = i * 70; b.fill(new double[][] { { x, -420 }, { x + 3, -420 }, { x + 3, 0 }, { x, 0 } }, 40, 31, 24, 255); }
    b.fill(new double[][] { { L - 600, 0 }, { R + 600, 0 }, { R + 600, 400 }, { L - 600, 400 } }, 92, 68, 46, 255);
    for (int i = 0; i < 6; i++) { double y = i * 12; b.fill(new double[][] { { L - 600, y }, { R + 600, y }, { R + 600, y + 1.2 }, { L - 600, y + 1.2 } }, 60, 44, 30, 255); }
    b.fill(new double[][] { { L - 600, -2 }, { R + 600, -2 }, { R + 600, 4 }, { L - 600, 4 } }, 118, 88, 58, 255);
    b.fill(new double[][] { { L - 6, -420 }, { L + 6, -420 }, { L + 6, 0 }, { L - 6, 0 } }, 30, 24, 20, 255); b.fill(new double[][] { { R - 6, -420 }, { R + 6, -420 }, { R + 6, 0 }, { R - 6, 0 } }, 30, 24, 20, 255);
    CrewDraw.drawSquad(b, E, 255); CrewDraw.drawSquad(b, P, 255);
    for (double[] sp : sparks) { double r = 3 + 14 * sp[2] / 0.18, a = 255 * (1 - sp[2] / 0.18); for (int i = 0; i < 8; i++) { double an = i * Math.PI / 4 + sp[2] * 3, l = i % 2 == 0 ? r : r * 0.5; b.fill(new double[][] { { sp[0], sp[1] }, { sp[0] + Math.cos(an - 0.12) * l, sp[1] + Math.sin(an - 0.12) * l }, { sp[0] + Math.cos(an + 0.12) * l, sp[1] + Math.sin(an + 0.12) * l } }, 255, 225, 140, a); } }
    scene.camX = cx; scene.camY = cy; scene.viewW = 1280 / z; scene.viewH = 720 / z; scene.zoom = z;
    ui.clear();
    if (!hide) {
      bar(40, 30, 380, me.hp / me.maxHp, new double[] { 70, 160, 80 }, "You  " + (int) Math.max(0, me.hp)); bar(860, 30, 380, foe.hp / foe.maxHp, new double[] { 190, 70, 60 }, foeName + "  " + (int) Math.max(0, foe.hp));
      ui.text(640, 22, 16, "Duel Ring    bout " + round + "    won " + wins + "  lost " + losses, Ui.CREAM, true);
      String w = wl.isEmpty() ? "" : wl.get(wi % wl.size()).name; ui.text(640, 690, 14, "A D walk   S crouch   W jump(space)   Z fight mode   right mouse guard   G grip   E next weapon (" + w + ")   R restart   Esc leave", Ui.CREAM, true);
      if (P.capFight) { ui.plate(540, 640, 200, 24, new double[] { 90, 60, 40 }, false, false, false); ui.text(640, 645, 14, "Fight: " + me.gripName() + "  (" + Technique.of(me.wield()).style + ")   stamina " + (int) Math.round(me.fStam * 100) + "%", Ui.CREAM, true);
        ui.plate(540, 668, 200, 10, new double[] { 40, 30, 24 }, false, false, false); double sw = Math.max(0, Math.min(1, me.fStam)) * 196; if (sw > 1) ui.plate(542, 670, sw, 6, me.fStam < 0.3 ? new double[] { 190, 70, 60 } : new double[] { 90, 170, 90 }, false, false, false);
        double bp = Math.max(0, Math.min(1, me.blowPower)) * 196; ui.plate(540, 682, 200, 8, new double[] { 40, 30, 24 }, false, false, false); if (bp > 1) ui.plate(542, 683, bp, 6, new double[] { 230, 190, 80 }, false, false, false);
        if (me.recoverT > 0) ui.text(640, 612, 14, "recovering", new double[] { 230, 150, 100 }, true); }
    }
    if (won || lost) { ui.plate(440, 300, 400, 80, new double[] { 60, 40, 30 }, false, false, false); ui.text(640, 322, 28, won ? (foe.yielded && !foe.dead() ? "He yields" : "You win") : "You are down", GOLD, true); ui.text(640, 356, 14, "R: another bout    E: next weapon", Ui.CREAM, true); }
  }
  void bar(double x, double y, double w, double f, double[] col, String label) {
    ui.plate(x, y, w, 18, new double[] { 40, 30, 24 }, false, false, false); double fw = Math.max(0, Math.min(1, f)) * (w - 4); if (fw > 1) ui.plate(x + 2, y + 2, fw, 14, col, false, false, false); ui.text(x + w / 2, y + 22, 13, label, Ui.CREAM, true);
  }
}
