package cp;

import static cp.Geo.clamp;

/** What a body does to the sea when it goes through the surface, worked out from physics so it scales from a minnow to the Colossus.
 *  A piece of the body of cross-section radius R and length L (px) crossing the surface at speed v displaces the volume pi R^2 L; the water is kicked in proportion to the cube root of that volume times the speed
 *  (a 22 lb ball at 1000 px/s is the unit). The parts are separate and add up: the water columns (the surface spring-sea), the white crown and column of spray (Fx.splash, sized by R), a ring of foam, and a travelling wave that
 *  only a very large body can raise: the energy of everything that has crossed the surface in the last moments builds a tsunami. */
public final class Splash {
  private Splash() {}
  static final double UNIT = 178.0;                         // cube root of (a cannonball's volume x speed)
  /** the kick, in the units of Water.splash, of a volume dm (px^3) crossing at speed v (px/s) */
  public static double kick(double dm, double v) { return Math.cbrt(dm * Math.abs(v)) / UNIT * 9.9; }
  /** one piece of a body of radius R and length L crossing the surface at (x, y) with velocity (vx, vy); entry = going down. Returns the energy it put into the sea (for the waves) */
  public static double piece(World S, double x, double y, double vx, double vy, double R, double L, boolean entry) {
    double v = Math.hypot(vx, vy), dm = Math.PI * R * R * L, k = kick(dm, v); if (k < 0.15) return 0;
    S.splash(x, clamp(k, 0.2, 90), clamp(R / 6, 1.5, 90));                                                                  // the water columns: a deep dent, then the rebound
    double sz = clamp(R / 11, 0.5, 14);                                                                                     // the picture of the splash: sized by the body, not by a cannonball
    if (S.seaHits.size() < 64) S.seaHits.add(new double[] { x, y, vx, entry ? Math.max(40, Math.abs(vy)) : -Math.max(40, Math.abs(vy)), sz * 11, 0, 0 });
    if (R > 20 && S.foams.size() < 48) for (int i = -1; i <= 1; i += 2) S.foams.add(new double[] { x + i * R * 0.8, y, clamp(R / 14, 0.5, 8), i * (40 + v * 0.1) });          // the white ring that spreads from where it went in
    return dm * v;
  }
  /** a wave that runs both ways from x with the given amplitude (px); only worth it above a few px */
  public static void wave(World S, double x, double amp, boolean tsunami) {
    if (amp < 5) return; double w = 120 + 3.2 * amp, sp = 260 + 2.6 * amp;
    for (int d = -1; d <= 1; d += 2) { Water.Pulse p = new Water.Pulse(); p.type = tsunami && amp > 60 ? Water.TSUNAMI : Water.METEO; p.x0 = x; p.v = d * sp; p.dir = d; p.amp = amp; p.w = w; p.t0 = S.water.t; p.maxAge = 70; S.water.pulses.add(p); }
    if (tsunami && amp > 60) S.say(amp > 150 ? "A huge wave is racing across the sea!" : "A great wave is spreading from the splash");
  }
  /** the amplitude (px) of the wave that an energy E (volume x speed, summed) raises */
  public static double amp(double E) { return Math.min(300, Math.cbrt(E) / 60); }
}
