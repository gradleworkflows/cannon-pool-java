import cp.*;
/** PumhartFixed: every aim asked of the Pumhart von Steyr ends at 20 degrees up (to the right or to the left), whatever is asked */
public class PumhartFixed { public static void main(String[] a) { Data.Cannon t = Data.CANNONS[30]; int bad = 0, n = 0;
  for (double x = -360; x <= 360; x += 0.5) { double r = Data.clampAim(x, t); double e = Math.cos(r * Math.PI / 180) >= 0 ? -r : 180 + r; n++; if (Math.abs(e - 20) > 1e-9) bad++; }
  System.out.println(bad == 0 ? "ok   the Pumhart takes " + n + " asked aims and always stands at 20 deg" : "FAIL " + bad + " of " + n); } }
