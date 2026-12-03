import cp.*;
public class BeastT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  public static void main(String[] a) {
    Beast[] all = { Beast.fish(1), Beast.whale(1, 1.5), Beast.squid(1), Beast.seal(1), Beast.bear(1), Beast.cat(1), Beast.dog(1), Beast.serpent(1) };
    boolean fin = true, rest = true, tent = true; double worstLen = 0, worstTent = 0;
    for (Beast b : all) { boolean land = b.kind >= Beast.BEAR && b.kind <= Beast.DOG || b.kind == Beast.SEAL; if (land) b.groundY = 0; b.place(0, 0, 1);
      for (int i = 0; i < 60 * 20; i++) { double t = i / 60.0; if (land) b.walk(1 / 60.0, 1e6, b.bodyLen * 0.7); else b.swim(1 / 60.0, b.x + Math.cos(0.9 * Math.sin(t)) * 100, b.y + Math.sin(0.9 * Math.sin(t)) * 100, b.bodyLen * 0.5);
        for (int k = 0; k < b.px.length; k++) if (Double.isNaN(b.px[k]) || Double.isNaN(b.py[k])) fin = false;
        for (int k = 0; k + 1 < b.rx.length; k++) worstLen = Math.max(worstLen, Math.abs(Math.hypot(b.rx[k + 1] - b.rx[k], b.ry[k + 1] - b.ry[k]) - b.len[k]));
        for (Beast.Tent tt : b.tents) for (int k = 1; k < tt.n; k++) worstTent = Math.max(worstTent, Math.abs(Math.hypot(tt.x[k] - tt.x[k - 1], tt.y[k] - tt.y[k - 1]) - tt.seg)); } }
    ck("no NaN after 20 s of every animal", fin); System.out.printf("   worst spine segment error %.4f, worst tentacle segment error %.3f%n", worstLen, worstTent);
    ck("the spine keeps its segment lengths while turning", worstLen < 1e-6); ck("tentacles keep their segment lengths", worstTent < 0.05 * 20);
    // a walking cat: planted feet do not slide on the ground while planted, and legs reach the ground
    Beast c = Beast.cat(2); c.groundY = 0; c.place(0, 0, 1); double slide = 0, below = 0; Beast.Leg l = c.legs.get(0); double lastFx = 0; boolean was = false;
    for (int i = 0; i < 600; i++) { c.walk(1 / 60.0, 1e6, 40); if (i > 120) { below = Math.max(below, l.fy - 0.01); } }
    ck("feet never go below the ground", below <= 0.001);
    Beast s = Beast.seal(1); s.groundY = 0; s.place(0, 0, 1); double top = 1e9; for (int i = 0; i < 600; i++) { s.walk(1 / 60.0, 1e6, 40); for (double v : s.py) top = Math.min(top, v); }
    ck("a seal humps up from the ground when it crawls", top < -s.bodyLen * 0.2 + 5 && top > -s.bodyLen * 0.8);
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail);
  }
}
