import cp.draw.*; import java.util.*;
public class AtlasStat { public static void main(String[] a) { Art.load("res/art"); TreeMap<String, long[]> g = new TreeMap<>(); long tot = 0, packable = 0; int np = 0;
  for (Art.Tex t : Art.TEX.values()) { String p = t.key.contains(":") ? t.key.substring(0, t.key.indexOf(':')) : t.key; long ar = (long) t.w * t.h; long[] s = g.computeIfAbsent(p + (t.wrap != 0 ? "(wrap)" : ""), k -> new long[3]); s[0]++; s[1] += ar; s[2] = Math.max(s[2], Math.max(t.w, t.h)); tot += ar; if (t.wrap == 0 && Math.max(t.w, t.h) <= 1024 && t.file != null) { packable += ar; np++; } }
  for (Map.Entry<String, long[]> e : g.entrySet()) System.out.printf("%-16s n=%4d  %7.2f Mpx  max side %d%n", e.getKey(), e.getValue()[0], e.getValue()[1] / 1e6, e.getValue()[2]);
  System.out.printf("total %d textures %.1f Mpx; packable (clamp, side<=1024): %d textures %.1f Mpx%n", Art.TEX.size(), tot / 1e6, np, packable / 1e6); } }
