import cp.*; import java.util.*;
/** AmmoOf gunIndex: what a gun can and cannot fire */
public class AmmoOf { public static void main(String[] a) { Weapon.load(); Data.Cannon c = Data.CANNONS[Integer.parseInt(a[0])]; System.out.println(c.name + " cls " + c.cls + " limited " + c.limited + " shell " + (c.shell == null ? "-" : c.shell.name));
  StringBuilder y = new StringBuilder(), n = new StringBuilder(); for (Data.Ammo m : Data.shotsOf(c, true)) y.append(m.name).append(" (").append(m.kg).append(" kg); "); for (Data.Ammo m : Data.shotsOf(c, false)) n.append(m.name).append("; "); System.out.println("CAN: " + y + "\nCANNOT: " + n); } }
