package cp;

import java.util.*;

/** Barrels and crates that come off a sinking enemy ship: they fall, splash, and float for a while. Sail the player's ship over them to haul them aboard; what is inside (gold, shot, arms) goes to the stores
 *  through World.lootGot (the battle screen hands it to Loot.award). Nothing voodoo is ever in them: a voodoo ship's own goods are only won by boarding her (Loot.take). */
public final class Flotsam {
  public double x, y, vx, vy, ang, spin, age; public boolean crate, floating, claimed; public final List<Loot.Drop> drops = new ArrayList<>();
  public static final double LIFE = 240, REACH = 10; static final Random FR = new Random(0x5eed);          // its own dice, so a wreck does not shift the battle's random stream

  /** the wreck of a ship drops its cargo: most sinkings give one to three pieces */
  public static void fromWreck(World S, Body b) {
    if (b == null || FR.nextDouble() > 0.7) return; double x0 = 1e18, x1 = -1e18, top = 1e18;
    for (Body.Blk bl : b.blocks) for (double[] p : b.worldPts(bl)) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); top = Math.min(top, p[1]); }
    if (x1 < x0) return; int n = 1 + (FR.nextDouble() < 0.5 ? 1 : 0) + (FR.nextDouble() < 0.2 ? 1 : 0);
    for (int i = 0; i < n; i++) { Flotsam f = new Flotsam(); f.crate = FR.nextDouble() < 0.5; f.x = x0 + (x1 - x0) * (0.15 + 0.7 * FR.nextDouble()); f.y = Math.min(top, S.surfaceY(f.x) - 10) - 6 * FR.nextDouble();
      f.vx = b.vx + (FR.nextDouble() - 0.5) * 140; f.vy = -(30 + FR.nextDouble() * 110); f.spin = (FR.nextDouble() - 0.5) * 5; f.drops.addAll(contents(f.crate, S.wave)); S.flotsam.add(f); }
  }
  /** what the piece weighs (kg): the empty barrel or crate, and what is in it: coin by the sack, shot by the ball, arms one by one */
  public double weight() { double w = crate ? 30 : 22; for (Loot.Drop d : drops) w += d.kind.equals("gold") ? 0.25 * d.n : d.kind.equals("ammo") ? shotKg(d.id) * d.n : d.kind.equals("weapon") ? 5.0 * d.n : 4.0 * d.n; return w; }
  /** one round of this kind of shot (kg): the heavy ones are very heavy */
  static double shotKg(String id) { int i; try { i = Integer.parseInt(id); } catch (RuntimeException e) { return 4; } return i == 10 ? 14 : i >= 6 ? 7 : 4; }
  static final int[] SHOT = { 0, 1, 2, 3, 6, 10 };
  /** what a barrel or a crate holds (gold, shot, arms): barrels are mostly powder and shot, crates arms and coin */
  public static List<Loot.Drop> contents(boolean crate, int wave) {
    ArrayList<Loot.Drop> l = new ArrayList<>(); double r = FR.nextDouble(), k = 1 + 0.1 * Math.max(0, wave - 1);
    if (!crate) { if (r < 0.55) l.add(new Loot.Drop("ammo", String.valueOf(SHOT[(int) (FR.nextDouble() * SHOT.length)]), 6 + (int) (FR.nextDouble() * (FR.nextDouble() < 0.25 ? 40 : 15)))); else l.add(new Loot.Drop("gold", "", (int) ((25 + FR.nextDouble() * 65) * k))); }
    else if (r < 0.35) { List<String> w = new ArrayList<>(); try { w = Smiths.weaponKeys(); } catch (RuntimeException e) { /* no shop data: coin instead */ } if (w.isEmpty()) l.add(new Loot.Drop("gold", "", (int) (80 * k))); else l.add(new Loot.Drop("weapon", w.get((int) (FR.nextDouble() * w.size())).substring(2), 1 + (int) (FR.nextDouble() * 3))); }
    else if (r < 0.70) l.add(new Loot.Drop("gold", "", (int) ((60 + FR.nextDouble() * 160) * k)));
    else if (r < 0.88) l.add(new Loot.Drop("ammo", String.valueOf(SHOT[(int) (FR.nextDouble() * SHOT.length)]), 10 + (int) (FR.nextDouble() * 30)));
    else l.add(new Loot.Drop("gold", "", (int) ((350 + FR.nextDouble() * 600) * k)));          // a bullion chest: the heavy prize
    return l;
  }
  public static String describe(Loot.Drop d) {
    if (d.kind.equals("gold")) return d.n + " gold"; if (d.kind.equals("ammo")) { try { return d.n + " x " + Data.AMMO_ITEMS[Integer.parseInt(d.id)].name; } catch (RuntimeException e) { return d.n + " shot"; } }
    if (d.kind.equals("weapon")) return d.n + " x " + Smiths.nameOf("w:" + d.id); return d.n + " x " + d.kind;
  }
  /** one tick: pieces fall, float, drift and bob; old ones go under (the salvage boat hauls in what it is sent for: Salvage) */
  public static void step(World S, double dt) {
    if (S.flotsam.isEmpty()) return;
    for (Iterator<Flotsam> it = S.flotsam.iterator(); it.hasNext(); ) { Flotsam f = it.next(); f.age += dt; double surf = S.surfaceY(f.x);
      if (!f.floating) { f.vy += 420 * dt; f.x += f.vx * dt; f.y += f.vy * dt; f.ang += f.spin * dt; if (f.y >= surf && f.vy > 0) { f.floating = true; f.y = surf; f.vx *= 0.3; S.splash(f.x, 3, 2); } }
      else { f.vx *= Math.max(0, 1 - 0.5 * dt); f.x += f.vx * dt; f.y = surf - 1 + 1.2 * Math.sin(f.age * 2.1 + f.x * 0.05); f.ang += (0.25 * Math.sin(f.age * 1.3 + f.x * 0.02) - f.ang) * Math.min(1, 3 * dt);
      }
      if (f.age > LIFE && !f.claimed) it.remove(); }
  }
}
