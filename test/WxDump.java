import cp.*; import cp.draw.*; import java.util.*; import java.nio.file.*;
/** dumps sky-shader uniforms for scenarios (one cloud kind, a storm level, ...) as JSON for tools/sky/render.py:  WxDump out.json */
public class WxDump {
  static String arr(float[] a) { StringBuilder s = new StringBuilder("["); for (int i = 0; i < a.length; i++) s.append(i > 0 ? "," : "").append(a[i]); return s.append("]").toString(); }
  static boolean single;
  static String scen(String name, double hour, Weather w) {
    SkyState k = SkyState.at(hour).storm(w.darkness(), w.flash); float[] a = new float[48], b = new float[48]; w.pack(a, b);
    float baseK = single ? 0f : (float) w.baseK();
    StringBuilder s = new StringBuilder("{\"name\":\"" + name + "\",\"u\":{");
    s.append("\"uZen\":").append(arr(k.zen)).append(",\"uMid\":").append(arr(k.mid)).append(",\"uHor\":").append(arr(k.hor)).append(",\"uSunC\":").append(arr(k.sunC)).append(",\"uMoonC\":").append(arr(k.moonC)).append(",\"uCLit\":").append(arr(k.cLit)).append(",\"uCSh\":").append(arr(k.cSh));
    s.append(",\"uSun\":[").append(k.sunX).append(",").append(k.sunE).append(",").append(k.sunV).append(",0],\"uMoon\":[").append(k.moonX).append(",").append(k.moonE).append(",").append(k.moonV).append(",0],\"uMisc\":[").append(k.stars).append(",").append(k.glow).append(",").append(k.cover).append("]");
    s.append(",\"uCl0\":").append(arr(a)).append(",\"uCl1\":").append(arr(b)).append(",\"uWx\":[").append(w.darkness()).append(",").append(w.rain()).append(",").append(w.fog).append(",").append(w.flash).append("]");
    s.append(",\"uWy\":[").append(baseK).append(",").append(w.veil()).append(",0,0],\"uBolt\":[").append(w.boltX).append(",").append(w.boltSeed).append(",").append(w.bolt()).append(",").append(w.boltLen).append("]},\"rain\":").append(w.rain()).append(",\"tint\":").append(arr(k.hor)).append("}");
    return s.toString();
  }
  static Weather w(int level, double lat, boolean coast, int phase, double hour) { Weather w = new Weather(7); w.place(0, lat * 1600, 2400, 1600, Math.max(1, level), coast); w.force = level; w.hour = hour; w.begin(phase); return w; }
  public static void main(String[] a) throws Exception {
    List<String> out = new ArrayList<>(); single = true;
    for (int t = 0; t < Weather.TYPES.length - 1; t++) { Weather w = w(0, t == Weather.NACREOUS ? 0.1 : 0.5, true, Weather.FAIR, t == Weather.NACREOUS ? 6.2 : t == Weather.GLORY ? 7 : 10); w.clouds.clear();
      Weather.Cloud c = new Weather.Cloud(); c.type = t; c.alpha = 1; c.target = 1; c.x = 0; c.seed = 3.3;
      switch (t) { case Weather.CUMULUS: c.size = 160; c.base = 150; break; case Weather.CB: c.size = 120; c.base = 70; break; case Weather.LENTIC: c.size = 250; c.base = 330; break; case Weather.MAMMATUS: c.size = 330; c.base = 220; break;
        case Weather.SHELF: c.size = 620; c.base = 80; break; case Weather.ROLL: c.size = 900; c.base = 150; break; case Weather.WALL: c.size = 190; c.base = 42; break; case Weather.TAIL: c.size = 260; c.base = 56; break; case Weather.FUNNEL: c.size = 150; c.base = 140; break;
        case Weather.BANNER: c.size = 190; c.base = 150; c.x = 200; break; case Weather.GLORY: c.size = 2400; c.base = 96; break; default: c.size = 300; c.base = 200; }
      w.clouds.add(c);
      if (t == Weather.WALL || t == Weather.TAIL || t == Weather.FUNNEL || t == Weather.MAMMATUS) { Weather.Cloud cb = new Weather.Cloud(); cb.type = Weather.CB; cb.alpha = 1; cb.target = 1; cb.x = 0; cb.size = 130; cb.base = t == Weather.FUNNEL ? 140 : 70; cb.seed = 5; w.clouds.add(0, cb); if (t == Weather.WALL) w.clouds.add(0, nimbo()); }
      if (t == Weather.MAMMATUS || t == Weather.WALL || t == Weather.TAIL || t == Weather.FUNNEL) { w.sev = 4; }
      out.add(scen(Weather.TYPES[t], t == Weather.NACREOUS ? 6.2 : t == Weather.GLORY ? 7.2 : t == Weather.FUNNEL ? 15 : 11, w)); }
    single = false;
    for (int z = 0; z < 3; z++) for (int h = 0; h < 2; h++) { Weather w = w(0, new double[] { 0.12, 0.45, 0.85 }[z], z != 1, Weather.FAIR, h == 0 ? 7 : 13); w.rnd = new Random(100 + z * 3 + h); w.clouds.clear(); w.begin(Weather.FAIR); out.add(scen("fair " + new String[] { "polar", "temperate", "tropical" }[z] + (h == 0 ? " 7h" : " 13h"), h == 0 ? 7 : 13, w)); }
    for (int L = 1; L <= 5; L++) { Weather w = w(L, 0.5, false, Weather.STORM, 15); w.rnd = new Random(40 + L); w.clouds.clear(); w.begin(Weather.STORM); w.sev = L; w.flash = L >= 2 ? 0.4 : 0; if (L >= 2) { w.boltAge = 0.02; w.boltX = 0.3 + 0.1 * L; w.boltSeed = 4 + L; w.boltLen = 0.8; } out.add(scen("full storm " + L, 15, w)); }
    // storm levels
    for (int L = 1; L <= 5; L++) { Weather w = w(L, 0.5, false, Weather.STORM, 15); w.sev = L; w.flash = 0; w.boltAge = 0.02; w.boltX = 0.55; w.boltSeed = 4.2; w.boltLen = 0.8; if (L >= 2) w.flash = 0.7; out.add(scen("storm level " + L, 15, w)); }
    Weather fb = w(0, 0.2, false, Weather.FAIR, 7); fb.fog = 0.9; out.add(scen("fog bow", 6.6, fb));
    Weather cs = w(0, 0.4, false, Weather.BUILD, 12); out.add(scen("building (halo)", 12, cs));
    Files.write(Paths.get(a[0]), ("[" + String.join(",\n", out) + "]").getBytes());
  }
  static Weather.Cloud nimbo() { Weather.Cloud c = new Weather.Cloud(); c.type = Weather.NIMBO; c.alpha = 1; c.target = 1; c.seed = 2; return c; }
}
