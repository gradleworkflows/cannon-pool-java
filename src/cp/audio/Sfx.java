package cp.audio;

import java.util.*;

/** The mixer: one-shots and ambient loops from Synth, mixed on a thread into the sound device (libGDX AudioDevice). Calls come from the game thread and only queue things, so a missing
 *  sound device (a server, a test) is silently quiet. `Sfx.offline(...)` mixes without a device, for tests. */
public final class Sfx {
  private Sfx() {}
  static final class Voice { float[] d; double pos, rate; float vol, pan; boolean loop; String key; float g, target; boolean dead; }
  static Map<String, float[]> bank; static final List<Voice> voices = new ArrayList<>(), pending = new ArrayList<>(); static final Map<String, Voice> loops = new HashMap<>();
  public static volatile double master = Double.parseDouble(System.getProperty("cp.volume", "0.8")); static volatile boolean running; static Thread th; public static int played; public static List<String> trace;
  static final Random R = new Random(5);

  /** makes the sounds and opens the device; safe to call again, and silent where there is no audio */
  public static synchronized void start() {
    if (running) return; running = true; th = new Thread(() -> {
      try { bank = Synth.bank(); com.badlogic.gdx.audio.AudioDevice dev = com.badlogic.gdx.Gdx.audio == null ? null : com.badlogic.gdx.Gdx.audio.newAudioDevice(Synth.SR, false); if (dev == null) { running = false; return; }
        short[] out = new short[2048]; float[] L = new float[1024], Rr = new float[1024];
        while (running) { mixBlock(L, Rr, 1024); for (int i = 0; i < 1024; i++) { out[2 * i] = s16(L[i]); out[2 * i + 1] = s16(Rr[i]); } dev.writeSamples(out, 0, 2048); }
        dev.dispose(); } catch (Throwable e) { running = false; } }, "sfx"); th.setDaemon(true); th.start();
  }
  public static synchronized void stop() { running = false; }
  static short s16(float v) { v = Math.max(-1, Math.min(1, v)); return (short) (v * 32767); }

  /** plays a one-shot: vol 0..1, pan -1 (left)..1, pitch 1 = as made. Several variants of one name ("step_cobble") are chosen from at random: pass the name without the number. */
  public static void play(String name, double vol, double pan, double pitch) {
    if (bank == null || vol < 0.01) return; float[] d = bank.get(name); if (d == null) { int k = 0; while (bank.containsKey(name + (k + 1))) k++; d = bank.get(name + R.nextInt(k + 1)); } if (d == null) return;
    Voice v = new Voice(); v.d = d; v.vol = (float) vol; v.pan = (float) Math.max(-1, Math.min(1, pan)); v.rate = pitch * (0.97 + 0.06 * R.nextDouble()); v.key = name; v.g = 1; v.target = 1; synchronized (pending) { if (pending.size() < 64) pending.add(v); } played++; if (trace != null) trace.add(name);
  }
  public static void play(String name, double vol) { play(name, vol, 0, 1); }
  /** an ambient loop at a level 0..1 (it fades to it over about a second; 0 fades it out) */
  public static void ambient(String name, double level) {
    if (bank == null) return; synchronized (loops) { Voice v = loops.get(name); if (v == null) { float[] d = bank.get(name); if (d == null) return; v = new Voice(); v.d = d; v.loop = true; v.rate = 1; v.vol = 1; v.key = name; v.g = 0; loops.put(name, v); synchronized (pending) { pending.add(v); } } v.target = (float) Math.max(0, Math.min(1, level)); }
  }
  /** how loud a sound at distance dx (px) from the listener is, and where it sits in the stereo field */
  public static double near(double dx, double range) { return Math.max(0, 1 - Math.abs(dx) / range); }
  public static double pan(double dx, double range) { return Math.max(-1, Math.min(1, dx / range)); }

  static void mixBlock(float[] L, float[] Rr, int n) {
    Arrays.fill(L, 0, n, 0); Arrays.fill(Rr, 0, n, 0);
    synchronized (pending) { voices.addAll(pending); pending.clear(); }
    float m = (float) master; for (Voice v : voices) {
      float lg = (float) Math.cos((v.pan + 1) * Math.PI / 4), rg = (float) Math.sin((v.pan + 1) * Math.PI / 4), step = (v.target - v.g) / (SRs * 1.0f);
      for (int i = 0; i < n; i++) {
        if (v.loop) { v.g += Math.max(-1e-4f, Math.min(1e-4f, (v.target - v.g) * 2e-5f * 4)); } int p = (int) v.pos; if (p >= v.d.length - 1) { if (v.loop) { v.pos -= v.d.length; p = (int) v.pos; } else { v.dead = true; break; } }
        float s = v.d[p] + (v.d[Math.min(v.d.length - 1, p + 1)] - v.d[p]) * (float) (v.pos - p); float a = s * v.vol * v.g * m; L[i] += a * lg; Rr[i] += a * rg; v.pos += v.rate;
      }
    }
    voices.removeIf(v -> v.dead); for (int i = 0; i < n; i++) { L[i] = soft(L[i]); Rr[i] = soft(Rr[i]); }
  }
  static final int SRs = Synth.SR;
  static float soft(float x) { return x < -1.5f ? -1 : x > 1.5f ? 1 : x - 0.148148f * x * x * x; }

  /** test hook: mixes `seconds` of whatever is queued, without a device, into a stereo float array [2][n] */
  public static float[][] offline(double seconds, java.util.function.DoubleConsumer tick) {
    if (bank == null) bank = Synth.bank(); int n = (int) (seconds * Synth.SR); float[][] o = new float[2][n]; float[] L = new float[1024], Rr = new float[1024];
    for (int at = 0; at < n; at += 1024) { if (tick != null) tick.accept(at / (double) Synth.SR); int m = Math.min(1024, n - at); mixBlock(L, Rr, m); System.arraycopy(L, 0, o[0], at, m); System.arraycopy(Rr, 0, o[1], at, m); }
    return o;
  }
}
