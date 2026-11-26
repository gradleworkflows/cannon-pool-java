import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** DynCost [frames] : time of the moving side of a ship's drawing (masts, sails, ropes, guns, crew) per frame, and of the masts alone */
public class DynCost { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  World S = World.S; Body b = S.player; ShipView v = new ShipView(); int N = a.length > 0 ? Integer.parseInt(a[0]) : 600;
  GfxCloth.setView(b.x, b.y - 100, 2560, 1440, 0.5);
  for (int i = 0; i < 200; i++) { bt.frame(1 / 60.0, in); v.updateDynamic(b, S); }
  double tm = 0, td = 0; int nv = 0; long ck = 1469598103934665603L;
  for (int i = 0; i < N; i++) { bt.frame(1 / 60.0, in); GfxCloth.setView(b.x, b.y - 100, 2560, 1440, 0.5);
    long t0 = System.nanoTime(); v.updateDynamic(b, S); td += System.nanoTime() - t0; nv = v.dyn.n; for (int q = 0; q < v.dyn.n * Batch2.STRIDE; q++) ck = (ck ^ Float.floatToIntBits(v.dyn.v[q])) * 0x100000001b3L;
    if (a.length > 1 && i % 50 == 0) { ShipView.SAIL_HZ = 0; v.updateDynamic(b, S); Batch2 w = new Batch2(); Gfx.Tf tf0 = (x, y) -> b.worldOf(x, y); GfxCloth.setView(b.x, b.y - 100, 2560, 1440, 0.5);
      for (Mast k : b.masts) if (k.alive) GfxMast.mast(w, k, b.facing, tf0, S.t, S.wind, S.furled && b.player, k.tear, k.holes);
      // the masts are the first thing in dyn after the cutaway / doors: find them as the tail-independent block by matching the first vertex of w
      int off = -1; for (int q = 0; q + w.n <= v.dyn.n && off < 0; q++) if (Math.abs(v.dyn.v[q * 6] - w.v[0]) < 0.05 && Math.abs(v.dyn.v[q * 6 + 1] - w.v[1]) < 0.05) { boolean ok = true; for (int z = 0; z < Math.min(w.n, 40) && ok; z++) ok = Math.abs(v.dyn.v[(q + z) * 6] - w.v[z * 6]) < 0.05; if (ok) off = q; }
      double md = 0; int cd = 0; if (off >= 0) for (int q = 0; q < w.n; q++) { for (int z = 0; z < 2; z++) md = Math.max(md, Math.abs(v.dyn.v[(off + q) * 6 + z] - w.v[q * 6 + z])); for (int z = 2; z < 6; z++) if (v.dyn.v[(off + q) * 6 + z] != w.v[q * 6 + z]) { cd++; if (cd < 6) System.out.println("  vert " + q + " field " + z + ": cached " + v.dyn.v[(off + q) * 6 + z] + " world " + w.v[q * 6 + z]); } }
      System.out.println("check @" + i + ": world build " + w.n + " verts, found at " + off + ", max position diff " + md + ", other fields differing " + cd); ShipView.SAIL_HZ = 20; }
    Batch2 tmp = new Batch2(); Gfx.Tf tf = (x, y) -> b.worldOf(x, y); long t1 = System.nanoTime(); for (Mast k : b.masts) if (k.alive) GfxMast.mast(tmp, k, b.facing, tf, S.t, S.wind, S.furled && b.player, k.tear, k.holes); tm += System.nanoTime() - t1; }
  System.out.printf("masts %d, dynamic mesh %d verts: updateDynamic %.2f ms/frame, masts alone %.2f ms/frame, checksum %x%n", b.masts.size(), nv, td / N / 1e6, tm / N / 1e6, ck);
} }
