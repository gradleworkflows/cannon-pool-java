import cp.*; import java.nio.file.*; import java.lang.reflect.*;
/** GunPoke [shipjson]: which guns have their barrel (or carriage base) inside a deck plank */
public class GunPoke { public static void main(String[] a) throws Exception {
  String f = a.length > 0 ? a[0] : "/tmp/base_galleon.orig.json";
  java.util.List<cp.yard.Dsg.Ship> sh = cp.yard.Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get(f))), "b", new int[1]); Design d = Design.parse(cp.yard.Js.str(sh.get(0).design));
  Method rp = Class.forName("cp.yard.YardInt").getDeclaredMethod("restPose", Design.class, Design.Mount.class, Band.class); rp.setAccessible(true);
  int bad = 0, deckG = 0, bandG = 0, badBand = 0;
  for (int i = 0; i < d.mounts.size(); i++) { Design.Mount m = d.mounts.get(i); Band bd = m.band >= 0 && m.band < d.bands.size() ? d.bands.get(m.band) : null; Data.Cannon t = Data.CANNONS[m.type];
    double[] gp = (double[]) rp.invoke(null, d, m, bd); if (gp == null) gp = cp.yard.YardDraw.gunPose(d, m, bd);
    double bx = m.x, by = m.y + gp[3], upx = gp[0], upy = gp[1], ph = t.ph(), px = bx + upx * ph, py = by + upy * ph, an = Math.toRadians(gp[2]), dx = Math.cos(an), dy = Math.sin(an), tl = t.len;
    int own = Interior.gunDeck(d, m); String why = null;
    for (double s = -0.4 * tl; s <= tl && why == null; s += 0.5) { double x = px + dx * s, y = py + dy * s;
      for (int k = 0; k < d.decks.size(); k++) { Design.Deck D = d.decks.get(k); if (!Interior.deckAt(D, x)) continue; double top = Interior.dkTop(D, x), bot = top + Interior.dkT(D, x);
        if (y > top + 0.8 && y < bot - 0.3) { why = (k == own ? "own deck" : "deck " + k) + String.format(" x=%.0f s=%.0f barrelY=%.1f deck %.1f..%.1f", x, s, y, top, bot); break; } } }
    if (bd == null) deckG++; else bandG++;
    if (why != null) { bad++; if (bd != null) badBand++; if (bad <= 12) System.out.printf("gun %d type %d band %d at %.0f,%.1f: %s%n", i, m.type, m.band, m.x, m.y, why); } }
  System.out.println("guns " + d.mounts.size() + " (deck " + deckG + ", band " + bandG + ") poking: " + bad + " (band " + badBand + ")");
} }
