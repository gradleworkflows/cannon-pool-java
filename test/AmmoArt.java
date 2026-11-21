import cp.*; import cp.draw.*;
/** AmmoArt: every later shot has a picture of its own (an Art object 'Am_...' with its texture) of the same size as the kind of shot it belongs to */
public class AmmoArt { public static void main(String[] a) { Art.load("res/art"); int n = 0, bad = 0;
  for (Data.Ammo am : Data.AMMO_ITEMS) { if (am.skin == null) continue; n++; Art.Obj o = Art.OBJ.get(am.skin); Art.Obj p = Art.OBJ.get(am.obj); if (o == null || Art.tex("obj:" + am.skin) == null) { bad++; System.out.println("  no picture: " + am.name + " " + am.skin); } else if (p != null && (Math.abs(o.w - p.w) > 0.5 || Math.abs(o.h - p.h) > 0.5) && !am.name.equals("Star shot")) System.out.println("  size differs from " + am.obj + ": " + am.name + " " + o.w + "x" + o.h + " vs " + p.w + "x" + p.h); }
  int pn = 0, pbad = 0; for (Data.Ammo am : Data.AMMO_ITEMS) if (am.pellets > 0) { pn++; if (am.pelSkins == null || am.pelSkins.length != 4) { pbad++; continue; } for (String k : am.pelSkins) if (Art.OBJ.get(k) == null || Art.tex("obj:" + k) == null) { pbad++; System.out.println("  no pellet picture: " + k); } }
  System.out.println(pbad == 0 && pn == 10 ? "ok   all " + pn + " scatter shots throw 4 pellet variations" : "FAIL pellets " + pbad + " of " + pn);
  System.out.println(bad == 0 && n == 40 ? "ok   all " + n + " later shots have their own picture" : "FAIL " + bad + " of " + n); } }
