import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** AimTurnTest: a gun asked to fire to the other side is turned round by its crew: it narrows (phi), comes out facing the other way; stepped guns stop on notches; historic elevation limits hold */
public class AimTurnTest {
  static int ok, bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3200, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 300; f++) bt.frame(1.0 / 60, in);
    World S = World.S; Body p = S.player; S.furled = true; S.over = false;
    { Game.Input gi = new Game.Input(); Game.AUTO_AIM = false; S.over = false; }
    Game.Input gi = new Game.Input(); Game.AUTO_AIM = false; S.over = false;
    S.bodies.removeIf(b -> b.team != p.team); for (Body.Gun g : p.cannons) { g.aimSkill = 1; g.cd = 0; g.aim = Data.clampAim(-10, Data.CANNONS[g.type]); }
    boolean[] was = new boolean[p.cannons.size()]; for (int i = 0; i < was.length; i++) was[i] = Math.cos(Math.toRadians(p.cannons.get(i).aim)) >= 0;
    double maxPhi = 0, maxE = 0; int jobsSeen = 0;
    for (int f = 0; f < 9000; f++) { S.over = false; gi.aimX = p.x - 1500 * p.facing; gi.aimY = p.y - 200; Game.update(1.0 / 60, gi); if (p.squad != null) jobsSeen = Math.max(jobsSeen, p.squad.guns.jobs.size()); for (Body.Gun g : p.cannons) maxPhi = Math.max(maxPhi, g.phi); }
    for (GunService.Job j : p.squad.guns.jobs) System.out.println("job aim=" + j.aim + " step " + j.step + " t " + j.t + " gun phi " + j.gun.phi + " aim " + j.gun.aim + " want " + j.gun.want + " team " + j.team.size() + " crew " + p.squad.crew.size() + " aimsDone " + GunService.aims);
    System.out.println("aims done " + GunService.aims + " crew " + p.squad.crew.size() + " g0 aim " + p.cannons.get(0).aim + " want " + p.cannons.get(0).want + " svc " + p.cannons.get(0).svc + " loaded " + p.cannons.get(0).loaded + " helm " + p.squad.helm);
    int turned = 0, offNotch = 0, stepGuns = 0, outOfRange = 0, alive = 0;
    for (int i = 0; i < was.length; i++) { Body.Gun g = p.cannons.get(i); if (!g.alive) continue; alive++; if ((Math.cos(Math.toRadians(g.aim)) >= 0) != was[i]) turned++; Data.Cannon t = Data.CANNONS[g.type];
      double e = Math.cos(Math.toRadians(g.aim)) >= 0 ? -g.aim : 180 + g.aim; if (e < t.eMin() - 1e-6 || e > t.eMax() + 1e-6) outOfRange++;
      if (t.estep > 0 && g.phi == 0) { stepGuns++; double k = (e - t.eMin()) / t.estep; if (Math.abs(k - Math.round(k)) > 0.02) offNotch++; } }
    System.out.println("alive " + alive + " jobs " + jobsSeen + " max phi " + maxPhi + " turned " + turned + " stepped " + stepGuns + " off notch " + offNotch + " out of range " + outOfRange);
    chk("guns narrow while they are turned round", maxPhi > 20); chk("guns came out facing the other way", turned > 0); chk("stepped guns stand on a notch", offNotch == 0 && stepGuns > 0); chk("every gun is inside its historic elevation range", outOfRange == 0);
    chk("clampAim: a long gun cannot rise past its limit", Math.abs(Data.clampAim(-80, Data.CANNONS[2]) + 15) < 1e-6 && Math.abs(Data.clampAim(-80, Data.CANNONS[6]) + 75) < 1e-6);
    { boolean all = true; for (String n : new String[] { "truck", "rammer", "sponge", "worm", "ladle", "pricker", "linstock", "handspike", "quadrant", "mallet", "ratchet_bar", "crank", "crane_mallet", "crane_rodman" }) if (!Carriage.has(n)) { all = false; System.out.println("missing " + n); } chk("every carriage, tool and crane is defined", all); }
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
