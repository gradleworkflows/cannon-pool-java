import cp.*; import cp.draw.*; import java.util.*;
/** every sword item has a rectangle inside the atlas, a sane length, a grip inside its picture, and no two of them overlap (two weapons may share one picture)*/
public class SwordAtlasT { public static void main(String[] a) throws Exception { Art.load("res/art"); int bad = 0, n = 0; List<Weapon> l = new ArrayList<>(Weapon.all());
  int ah = 0, aw = 1024; try { java.awt.image.BufferedImage ai = javax.imageio.ImageIO.read(new java.io.File("res/art/WEAPON_atlas.png")); ah = ai.getHeight(); aw = ai.getWidth(); } catch (Exception e) { System.out.println("FAIL cannot read atlas"); return; }
  for (Weapon w : l) { if (w.gunId != null || w.prop || w.w == 0) continue; n++; boolean sw = w.id.startsWith("sw_");
    if (w.x < 0 || w.y < 0 || w.x + w.w > aw || w.y + w.h > ah) { System.out.println("FAIL outside atlas " + w.id); bad++; }
    if (w.lenM < 0.2 || w.lenM > 4.5 || w.dmax < w.dmin) { System.out.println("FAIL stats " + w.id); bad++; }
    if (w.cx < 0 || w.cx > w.w || w.gripA < 0 || w.gripA > 1) { System.out.println("FAIL grip " + w.id); bad++; }
    if (sw && Math.abs(w.h / w.pxm - w.lenM) > 0.01) { System.out.println("FAIL scale " + w.id); bad++; }
    for (Weapon o : l) if (o != w && o.gunId == null && !o.prop && o.w > 0 && o.id.compareTo(w.id) > 0 && !(w.x == o.x && w.y == o.y && w.w == o.w && w.h == o.h) && w.x < o.x + o.w && o.x < w.x + w.w && w.y < o.y + o.h && o.y < w.y + w.h) { System.out.println("FAIL overlap " + w.id + " " + o.id); bad++; } }
  com.badlogic.gdx.utils.JsonValue ix = new com.badlogic.gdx.utils.JsonReader().parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/art/index.json")))).get("GUI_ART").get("weapon_atlas"); if ((int) ix.getDouble("h") != ah) { System.out.println("FAIL index.json says the weapon atlas is " + ix.getDouble("h") + " px high, the picture is " + ah + " (UVs would be wrong): rerun build_atlas.py"); bad++; }
  System.out.println(n + " melee weapons, atlas height " + ah + ", " + (bad == 0 ? "all fine" : bad + " problems")); } }
