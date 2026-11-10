import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class HeavyProbe { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  int n = Forge.importText(new String(Files.readAllBytes(Paths.get(a[0])))); System.out.println("imported " + n); Forge.Gun g = Forge.GUNS.get(0); Forge.Stats s = Forge.stats(g); Data.Cannon c = Data.CANNONS[g.slot];
  System.out.printf("len %.0f wid %.0f bore %.1f ball %.1f mass %.2f cal %.2f dmg %.2f spd %.2f%n", s.len, s.wid, g.bore, g.ball, s.mass, s.cal, s.dmg, s.spd);
  System.out.printf("reload factor %.2f  (stock Rodman 16)  ok=%s problem=%s%n", s.reload, s.ok, s.problem);
  System.out.printf("burst %.3f ratio %.2f  rec %.2f recoil %.0f weight %.0f  chargeSecs %.1f%n", s.burst, s.ratio, s.rec, Interior.gunRecoil(c), Interior.gunWeight(c), Combat.chargeSecs(c));
  for (Data.Ammo am : new Data.Ammo[] { Data.AMMO_ITEMS[0], Data.AMMO_ITEMS[3], Data.SHELL_MORTAR }) System.out.printf("  %-12s accepts %s  cd = %.1f s%n", am.name, Data.accepts(c, am), am.reload * c.reload);
  System.out.println("c.reload " + c.reload + " emin " + c.emin + " mortar " + s.mortar); } }
