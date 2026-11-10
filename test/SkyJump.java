import cp.draw.SkyState;
/** SkyJump : the largest change of any sky value between two moments 0.02 h apart (a pop shows as a big number) */
public class SkyJump { public static void main(String[] a) { SkyState p = SkyState.at(0); double worst = 0; double wh = 0; String wn = "";
  for (double h = 0.02; h <= 24.001; h += 0.02) { SkyState s = SkyState.at(h);
    float[][] x = { s.zen, s.mid, s.hor, s.sunC, s.cLit, s.cSh, s.light }, y = { p.zen, p.mid, p.hor, p.sunC, p.cLit, p.cSh, p.light }; String[] n = { "zen", "mid", "hor", "sunC", "cLit", "cSh", "light" };
    for (int k = 0; k < x.length; k++) for (int i = 0; i < 3; i++) if (Math.abs(x[k][i] - y[k][i]) > worst) { worst = Math.abs(x[k][i] - y[k][i]); wh = h; wn = n[k]; }
    double[] v = { s.stars - p.stars, s.glow - p.glow, s.cover - p.cover, s.sunV - p.sunV, s.moonV - p.moonV }; String[] vn = { "stars", "glow", "cover", "sunV", "moonV" };
    for (int i = 0; i < v.length; i++) if (Math.abs(v[i]) > worst) { worst = Math.abs(v[i]); wh = h; wn = vn[i]; }
    if (s.sunV > 0 && Math.abs(s.sunE - p.sunE) > 0.05) System.out.println("sun pos jump at " + h); if (s.moonV > 0 && Math.abs(s.moonE - p.moonE) > 0.05) System.out.println("moon pos jump at " + h);
    p = s; }
  System.out.println("worst step " + worst + " at " + wh + " in " + wn); System.out.println(worst < 0.12 ? "ALL OK" : "JUMP"); } }
