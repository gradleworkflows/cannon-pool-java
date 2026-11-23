import cp.*;
/** AngleList: every gun's elevation limits and step */
public class AngleList { public static void main(String[] a) { Weapon.load(); for (Data.Cannon c : Data.CANNONS) { if (c == null) continue; System.out.println(String.format("%2d %-26s min %5.1f max %5.1f step %4.1f cls %d", c.index, c.name, c.emin, c.emax, c.estep, c.cls)); } } }
