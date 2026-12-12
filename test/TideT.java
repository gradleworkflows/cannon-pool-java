import cp.*;
/** TideT: the tide is the moon's. High water when the moon crosses overhead or underfoot (twice per lunar day); springs at new and full moon, neaps at the quarters; period 12.42 h */
public class TideT { public static void main(String[] a) { int bad = 0;
  for (double d = 0; d < 60; d += 0.9137) { double T = Waves.moonTransit(d), h = (d * 24) % 24; double dh = ((h - T + 36) % 24) - 12;       // hours from the transit
    if (Math.abs(dh) < 0.05) { double t = Waves.tide(d), t6 = Waves.tide(d + 3.105 / 24); if (t < t6 + 1) { bad++; System.out.println("FAIL not high at the moon's crossing: day " + d + " tide " + t + ", 3 h later " + t6); } } }
  double maxS = 0, maxN = 0; for (double d = 0; d < 29.53; d += 0.01) { double t = Math.abs(Waves.tide(d)); double age = d % 29.53; if (Math.abs(age - 0) < 1 || Math.abs(age - 14.77) < 1 || age > 28.5) maxS = Math.max(maxS, t); if (Math.abs(age - 7.38) < 1 || Math.abs(age - 22.15) < 1) maxN = Math.max(maxN, t); }
  System.out.printf("spring range %.1f  neap range %.1f%n", maxS, maxN); if (maxS < maxN * 1.5) { bad++; System.out.println("FAIL springs not stronger than neaps"); }
  double prev = Waves.tide(0), first = -1; for (double d = 0.001; d < 3; d += 0.001) { double t = Waves.tide(d); if (prev > 0 && t <= 0) { if (first < 0) first = d; else { System.out.printf("one full cycle of zero crossings %.2f h apart%n", (d - first) * 24 * 2); break; } } prev = t; }
  System.out.println(bad == 0 ? "ALL OK" : bad + " problems"); if (bad > 0) System.exit(1); } }
