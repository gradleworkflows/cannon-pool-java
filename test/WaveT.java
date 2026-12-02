import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the sea's other waves: wakes, the tide, storm surge, three great waves, the meteotsunami and the volcano's tsunami */
public class WaveT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5);
    Roster R = new Roster(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), dB = Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json));
    Game.Input gi = new Game.Input(); gi.fireMin = 0.05;
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 3000); World S = World.S; Body p = S.player; S.weather.lat = 0.5; S.weather.force = 0; S.weather.begin(); S.water.waveK = 1;
    // calm sea stays sane
    double lo = 1e9, hi = -1e9; for (double x = -3000; x < 3000; x += 7) { double y = S.water.baseWave(x); lo = Math.min(lo, y); hi = Math.max(hi, y); }
    ck("calm sea within +-45 px of the level (" + (int) (lo - Data.SEA) + ".." + (int) (hi - Data.SEA) + ")", lo > Data.SEA - 45 && hi < Data.SEA + 45);
    // the tide
    double tl = 99, th = -99; for (double d = 0; d < 3; d += 0.01) { double t = Waves.tide(d); tl = Math.min(tl, t); th = Math.max(th, t); }
    ck("tide swings both ways, within 14 px (" + (int) tl + ".." + (int) th + ")", tl < -6 && th > 6 && th < 14.1 && tl > -14.1);
    // wake
    Waves.dealtWake = 0; double maxd = 0; p.vx = 110; for (int i = 0; i < 60 * 15; i++) { p.vx = Math.max(p.vx, 110); Game.update(1 / 60.0, gi); if (i > 60 * 5) for (double x = p.x - 600; x < p.x + 100; x += 12) maxd = Math.max(maxd, Math.abs(S.water.surfaceY(x) - S.water.baseWave(x))); }
    System.out.printf("   wake kicks %.1f, biggest column displacement %.1f px%n", Waves.dealtWake, maxd);
    ck("a moving ship raises a wake", Waves.dealtWake > 5 && maxd > 0.7 && maxd <= 22);
    // storm surge on a coast
    S.weather.coast = true; S.weather.force = 4; S.weather.begin(); for (int i = 0; i < 60 * 90; i++) { S.weather.step(1 / 60.0, 12); Waves.update(S, 1 / 60.0); } System.out.printf("   water level in a coastal storm %.1f px%n", S.water.level);
    ck("a storm on the coast piles the water up", S.water.level > 15); S.weather.coast = false; S.weather.force = 0; S.weather.begin();
    // three great waves
    S.water.pulses.clear(); S.water.t = 1000; S.wind.dir = 1; Waves.spawn(S, Water.SISTERS, 190, 100, 130, 4000, null); Water.Pulse sp = S.water.pulses.get(0);
    S.water.t += 10; double base0 = 0, peak = 0; for (double x = sp.x0 - 500; x < sp.x0 + 2500; x += 6) { double d = S.water.baseWave(x) - Data.SEA; } 
    double m0 = 1e9; for (int k = 0; k < 3; k++) { double cx = sp.x0 + sp.v * 10 - k * 2.3 * sp.w; double up = (S.water.baseWave(cx + 9999 * 0) ); m0 = Math.min(m0, up); }
    Water.Pulse none = null; S.water.pulses.clear(); double ref = S.water.baseWave(sp.x0 + sp.v * 10); S.water.pulses.add(sp); double with = S.water.baseWave(sp.x0 + sp.v * 10);
    System.out.printf("   at the first crest the surface is %.0f px higher%n", ref - with);
    ck("three sisters lift the sea at their crest", ref - with > 60);
    // meteotsunami steeper front than back
    S.water.pulses.clear(); Waves.spawn(S, Water.METEO, 420, 60, 260, 3000, null); Water.Pulse mp = S.water.pulses.get(0); double cx = mp.x0 + mp.v * 8; S.water.t += 8 - 0; mp.t0 = S.water.t - 8; cx = mp.x0 + mp.v * 8;
    double front = S.water.baseWave(cx + mp.dir * 100), back = S.water.baseWave(cx - mp.dir * 100); S.water.pulses.clear(); front -= S.water.baseWave(cx + mp.dir * 100); back -= S.water.baseWave(cx - mp.dir * 100); double mid = 0;
    ck("a meteotsunami has a steep front", front > back + 5);
    // tsunami: draws the sea back ahead of the crest
    S.water.pulses.clear(); Waves.spawn(S, Water.TSUNAMI, 640, 120, 900, 6000, null); Water.Pulse tp = S.water.pulses.get(0); tp.t0 = S.water.t - 8; double tc = tp.x0 + tp.dir * tp.v * 8; double ahead = S.water.baseWave(tc + tp.dir * 2.2 * tp.w), crest = S.water.baseWave(tc);
    S.water.pulses.clear(); double flat = S.water.baseWave(tc + tp.dir * 2.2 * tp.w), flatc = S.water.baseWave(tc);
    ck("a tsunami's crest is tall and the sea draws back ahead of it", flatc - crest > 80 && ahead > flat + 20);
    // the volcano
    S.water.pulses.clear(); Waves.volcanoDist = 80; int n = 0; for (int i = 0; i < 40000 && n == 0; i++) { Waves.update(S, 0.1); S.t += 0.1; for (Water.Pulse q : S.water.pulses) if (q.type == Water.TSUNAMI) n++; }
    ck("a volcano close by eventually erupts a tsunami", n > 0); Waves.volcanoDist = 1e9;
    S.water.pulses.clear(); int m = 0; for (int i = 0; i < 40000; i++) { Waves.update(S, 0.1); S.t += 0.1; for (Water.Pulse q : S.water.pulses) if (q.type == Water.TSUNAMI) m++; } ck("and far from it, never", m == 0);
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail);
  }
}
