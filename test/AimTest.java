import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class AimTest { static double FDT = System.getenv("FDT") != null ? Double.parseDouble(System.getenv("FDT")) : 1 / 60.0; public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  if (a.length > 1) Forge.importText(new String(Files.readAllBytes(Paths.get(a[1]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); in.cx = 900; in.cy = 300; for (int f = 0; f < 60; f++) bt.frame(FDT, in);
  World S = World.S; Body p = S.player; Arrays.fill(S.inv, 500);
  // only the stock guns of the first type fire
  int ty = -1; for (Body.Gun c : p.cannons) if (c.type < 12) { ty = c.type; break; } Arrays.fill(S.gunOff, true); S.gunOff[ty] = false;
  long tb = System.nanoTime(); for (int f = 0; f < 30; f++) bt.frame(FDT, in); System.out.printf("30 frames without: %.2f ms/frame%n", (System.nanoTime() - tb) / 1e6 / 30);
  bt.aimOn = true; long t0 = System.nanoTime(); for (int f = 0; f < 30; f++) bt.frame(FDT, in); System.out.printf("30 frames with aim lines: %.2f ms/frame%n", (System.nanoTime() - t0) / 1e6 / 30);
  ArrayList<Aim.Path> pred = new ArrayList<>(); for (Body.Gun c : p.cannons) if (c.alive && c.type == ty) { Aim.Path q = Aim.trace(S, p, c, 1); if (q != null) pred.add(q); }
  System.out.println("gun type " + Data.CANNONS[ty].name + " guns " + pred.size() + " first end " + (int) pred.get(0).ex + "," + (int) pred.get(0).ey + " hitShip " + pred.get(0).hitShip + " pts " + pred.get(0).n);
  Set<Object> seen = new HashSet<>(); ArrayList<double[]> land = new ArrayList<>();
  in.mouse = true; for (int f = 0; f < 60 * 12; f++) { bt.frame(FDT, in); if (S.charge >= 1) { in.mouse = false; bt.frame(FDT, in); in.mouse = true; break; } }
  for (int f = 0; f < 60 * 25; f++) { in.mouse = false; bt.frame(FDT, in); for (Combat.Ball b : S.balls) if ((b.splashed || b.hit) && seen.add(b)) land.add(new double[] { b.x, b.y, b.hit ? 1 : 0 }); }
  System.out.println("real landings " + land.size());
  double worst = 0; int near = 0; ArrayList<Double> errs = new ArrayList<>(); for (Aim.Path q : pred) { double best = 1e9; for (double[] l : land) best = Math.min(best, Math.abs(l[0] - q.ex)); worst = Math.max(worst, best); errs.add(best); if (best < 150) near++; } Collections.sort(errs);
  System.out.printf("within 150 px: %d of %d, median %.0f, p90 %.0f%n", near, pred.size(), errs.get(errs.size() / 2), errs.get(errs.size() * 9 / 10));
  System.out.printf("worst |predicted - nearest real landing| in x: %.0f px (aim jitter +-1 deg)%n", worst);
  // many guns: cost
  } }
