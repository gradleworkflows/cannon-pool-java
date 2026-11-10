import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class SupCmp { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Forge.importText(new String(Files.readAllBytes(Paths.get(a[1])))); Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Design d = Gallery.Entry.of(g.ships.get(0)).design;
  StringBuilder sb = new StringBuilder(); for (int i = 0; i < d.mounts.size(); i++) { Struct.Support s = Struct.gunSupport(d, i); sb.append(String.format(Locale.ROOT, "%d %s %.4f %.4f%n", i, s.kind, s.ratio, s.staticRatio)); } Files.write(Paths.get(a[2]), sb.toString().getBytes()); } }
