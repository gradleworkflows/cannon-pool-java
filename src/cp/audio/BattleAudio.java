package cp.audio;

import cp.World;
import java.util.*;

/** Sound for a sea battle, from what the simulation already shows (muzzle flashes, splashes, impacts): it only reads the world, never changes it, so a muted game plays the same fight. */
public final class BattleAudio {
  private BattleAudio() {}
  static Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
  /** cx = the world x at the centre of the screen, range = half the width of the screen in world units */
  public static void step(World S, double cx, double range) {
    Sfx.start(); Set<Object> now = Collections.newSetFromMap(new IdentityHashMap<>()); Random r = Sfx.R;
    for (double[] m : S.muzzles) { now.add(m); if (seen.contains(m)) continue; double dx = m[0] - cx, v = Sfx.near(dx, range * 4); if (v > 0.02) Sfx.play(Math.abs(dx) < range * 1.2 ? "boom" : "boom_far", 0.35 + 0.6 * v, Sfx.pan(dx, range), 0.92 + 0.16 * r.nextDouble()); }
    for (double[] h : S.seaHits) { now.add(h); if (seen.contains(h)) continue; double dx = h[0] - cx, v = Sfx.near(dx, range * 2.5); if (v > 0.02) Sfx.play("splash_big", 0.2 + 0.5 * v, Sfx.pan(dx, range), 0.8 + 0.5 * r.nextDouble()); }
    for (World.Fx f : S.fxList) { now.add(f); if (seen.contains(f) || f.scale < 0.45) continue; double dx = f.x - cx, v = Sfx.near(dx, range * 2.5); if (v > 0.02) Sfx.play("crack", 0.15 + 0.5 * v * Math.min(1, f.scale), Sfx.pan(dx, range), 0.8 + 0.5 * r.nextDouble()); }
    seen = now;
    double rain = S.weather != null ? S.weather.rain() : 0; Sfx.ambient("waves", 0.5); Sfx.ambient("wind", 0.22 + 0.4 * (S.weather != null ? S.weather.darkness() : 0)); Sfx.ambient("rain", Math.min(1, rain * 1.3) * 0.7);
  }
}
