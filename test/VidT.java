import cp.*; import cp.app.*; import cp.draw.*;
/** VidT dir seconds seed: a scripted human-like duel (approach, fight mode, probing, thrusts and cuts with the mouse, blocks, retreats), 30 frames per second as jpg into dir */
public class VidT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720); java.util.Random r = new java.util.Random(Long.parseLong(a[2]));
    new java.io.File(a[0]).mkdirs(); { Weapon fw = null, mw = null; for (Weapon q : Weapon.all()) { if (q.name.startsWith(a.length > 3 ? a[3] : "Sabre")) fw = q; if (q.name.startsWith(a.length > 4 ? a[4] : "Rapier")) mw = q; } if (fw != null) d.foe.arm(fw, null); if (mw != null) d.me.arm(mw, null); System.out.println("foe " + (fw == null ? "none" : fw.name) + " me " + (mw == null ? "none" : mw.name)); } int n = Integer.parseInt(a[1]) * 60, img = 0; double tx = 900, ty = 330; int phase = 0, pT = 0;
    for (int f = 0; f < n; f++) {
      if (f == 20) in.fight = true; else in.fight = false;
      double dist = d.foe.x - d.me.x; if (f > pT) { phase = r.nextInt(6); pT = f + 40 + r.nextInt(80); }
      in.walkR = f > 30 && ((phase == 0 || phase == 1) && dist > 70 || phase == 4 && dist > 110); in.walkL = f > 30 && (phase == 2 && dist < 200 || phase == 5);
      in.mouse = f > 40 && (phase == 1 || phase == 3) && (f % 50) < 14; in.rmouse = f > 40 && phase == 4 && (f % 60) < 30; in.jump = f > 100 && r.nextInt(400) == 0;
      double k = f * 0.11; tx = 700 + 150 * Math.sin(k) + (in.mouse ? 120 : 0); ty = 330 + 60 * Math.sin(k * 1.7 + 1); in.cx = tx; in.cy = ty;
      d.frame(1 / 60.0, in, false); in.warp = false; in.jump = false;
      if (f % 2 == 0) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "jpg", new java.io.File(String.format("%s/f%04d.jpg", a[0], img++))); }
    }
    System.out.println("frames " + img + " hits " + Crew.SW_HITS + " clangs " + Crew.SW_CLANGS + " meHp " + (int) d.me.hp + " foeHp " + (int) d.foe.hp + " falls me " + d.me.falls + " foe " + d.foe.falls);
  }
}
