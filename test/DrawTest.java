import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** renders a battle from a reference script with the software rasterizer:  DrawTest ref.json out_prefix frame,frame,...  */
public class DrawTest {
  public static void main(String[] args) throws Exception {
    Art.load("res/art");
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(args[0]))));
    Rng.seedM32(r.getInt("SEED")); Rng.count = 0; JsonValue iv = r.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Game.initDuel(Design.from(r.get("mine")), inv, r.getInt("invCap"), Design.from(r.get("enemy")), r.getDouble("DIST"));
    World S = World.S; S.camZ = r.get("init").getDouble("camz");
    JsonValue sc = r.get("script"); HashSet<Integer> shots = new HashSet<>(); for (String s : args[2].split(",")) shots.add(Integer.parseInt(s));
    SceneView scene = new SceneView();
    int NF = r.getInt("frames"); double tot = 0, mx = 0; int cnt = 0;
    for (int f = 0; f < NF; f++) {
      JsonValue q = sc.get(f); Game.Input in = new Game.Input(); in.dirIn = q.get(0).asDouble(); in.furlEdge = q.get(1).asInt() == 1; in.mouseDown = q.get(2).asInt() == 1; in.ammoKey = q.get(3).asInt(); in.aimX = q.get(4).asDouble(); in.aimY = q.get(5).asDouble();
      double dt = 1.0 / 60; S.t += dt; Game.update(dt, in);
      if (!shots.contains(f)) { long q0 = System.nanoTime(); scene.update(S, dt, S.player.x + 250, S.player.y - 40, 2560, 1440, 0.5); double ms = (System.nanoTime() - q0) / 1e6; tot += ms; mx = Math.max(mx, ms); cnt++; }
      if (shots.contains(f)) {
        int W = Integer.parseInt(args.length > 3 ? args[3] : "1280"), H = W * 9 / 16; SoftRaster sr = new SoftRaster(W, H); sr.clear(70, 120, 160);
        double z = 1.0; double cx = S.player.x + 250, cy = S.player.y - 40; if (args.length > 4) { z = Double.parseDouble(args[4]); }
        if (args.length > 6) { cx = Double.parseDouble(args[5]); cy = Double.parseDouble(args[6]); }
        sr.view(cx, cy, z); GfxCloth.setView(cx, cy, W / z, H / z, z);
        long t0 = System.nanoTime(); SceneView sv = scene; sv.update(S, dt, cx, cy, W / z, H / z, z); long t1 = System.nanoTime();
        sr.draw(sv.waterBack, null);
        for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
        sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
        System.out.println("frame " + f + " meshes built in " + (t1 - t0) / 1000000 + " ms, bodies " + S.bodies.size() + ", hull rebuilds " + sv.ships.stream().mapToInt(d -> d.v.rebuilds).sum());
        sr.save(args[1] + "_" + f + ".png");
      }
    }
    System.out.println("scene.update: avg " + tot / cnt + " ms, max " + mx + " ms over " + cnt + " frames");
  }
}
