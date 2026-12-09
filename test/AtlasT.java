import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** The atlas: every packed picture is the same pixels as its own file (with the edge extruded), and a real scene needs far fewer draw calls with it */
public class AtlasT {
  static int fails; static void ck(String s, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + s); if (!ok) fails++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); if (!Atlas.on()) { System.out.println("SKIP: no atlas on disk, run ./pack.sh to make it"); return; }
    // 1. pixels
    HashMap<String, BufferedImage> pages = new HashMap<>(); int bad = 0, n = 0, badEdge = 0;
    for (Map.Entry<String, Atlas.Reg> e : Atlas.REG.entrySet()) {
      Art.Tex t = Art.tex(e.getKey()); Atlas.Reg g = e.getValue(); BufferedImage pg = pages.computeIfAbsent(g.page, k -> { try { return ImageIO.read(new java.io.File("res/art/" + Art.tex(k).file)); } catch (Exception x) { throw new RuntimeException(x); } });
      BufferedImage src = ImageIO.read(new java.io.File("res/art/" + t.file)); int w = src.getWidth(), h = src.getHeight(), x0 = Math.round(g.u0 * pg.getWidth()), y0 = Math.round(g.v0 * pg.getHeight()); n++;
      boolean same = Math.round((g.u1 - g.u0) * pg.getWidth()) == w && Math.round((g.v1 - g.v0) * pg.getHeight()) == h;
      for (int y = 0; y < h && same; y += Math.max(1, h / 24)) for (int x = 0; x < w; x += Math.max(1, w / 24)) if (src.getRGB(x, y) != pg.getRGB(x0 + x, y0 + y)) { same = false; break; }
      if (!same) bad++;
      int ex = 0; for (int y = 0; y < h; y += Math.max(1, h / 8)) { if (pg.getRGB(x0 - 1, y0 + y) != src.getRGB(0, y) || pg.getRGB(x0 + w, y0 + y) != src.getRGB(w - 1, y)) ex++; } if (ex > 0) badEdge++;
    }
    System.out.println("   " + n + " pictures on " + pages.size() + " pages checked"); ck("every packed picture has the pixels of its own file", bad == 0); ck("the edge is extruded (clamp-to-edge is kept)", badEdge == 0);
    // 2. a real scene
    Creatures.EVERYWHERE = false; Game.PEACE = true; Fracture.ON = true; Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design DA = Design.parse(Js.str(m));
    Game.initEndless(DA, inv, sa.getInt("invCap")); World S = World.S; S.floorM = 800; Game.Input in = new Game.Input(); SceneView sc = new SceneView();
    for (int i = 0; i < 6 * 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); } Body ship = S.player; sc.sky = true; sc.hour = 12;
    for (double zz : new double[] { 0.9, 2.2 }) {
    sc.update(S, 1 / 60.0, ship.x, ship.y - 150, 1280 / zz, 720 / zz, zz);
    ArrayList<Batch2> bs = new ArrayList<>(Arrays.asList(sc.waterBack, sc.shadow, sc.critters, sc.shade, sc.top, sc.add, sc.shots, sc.puffs, sc.waterFront)); for (SceneView.ShipDraw d : sc.ships) { bs.add(d.v.stat); bs.add(d.v.dyn); }
    int before = 0, after = 0, outside = 0, verts = 0; HashSet<String> keys = new HashSet<>(), pagesUsed = new HashSet<>(); Atlas.Packed pk = new Atlas.Packed();
    TreeMap<String, int[]> by = new TreeMap<>();
    for (Batch2 b : bs) { if (b.n == 0) continue; for (Batch2.Run q : b.runs) { if (q.count == 0) continue; String k = q.tex.contains(":") ? q.tex.substring(0, q.tex.indexOf(':')) : q.tex; int[] c = by.computeIfAbsent(k + (Atlas.REG.containsKey(q.tex) ? "*" : ""), z -> new int[2]); c[0]++; c[1] += q.count; } Atlas.pack(b, pk); before += pk.before; after += pk.after; outside += pk.outside; if (pk.outside > 0) System.out.println("     worst overshoot " + pk.maxOver + " px"); for (Map.Entry<String, Integer> e : pk.outKeys.entrySet()) System.out.println("     outside 0..1: " + e.getKey() + " x" + e.getValue()); verts += b.n; for (Batch2.Run q : b.runs) keys.add(q.tex); for (Batch2.Run q : pk.runs) pagesUsed.add(q.tex); }
    System.out.println("   zoom " + zz + ", one frame of a ship at sea: " + verts + " vertices, " + keys.size() + " different pictures; draw calls " + before + " -> " + after + " with the atlas; " + (pagesUsed.size()) + " textures bound; " + outside + " vertices outside 0..1");
    for (Map.Entry<String, int[]> e : by.entrySet()) System.out.println("     runs " + e.getKey() + "  " + e.getValue()[0] + " draw calls, " + e.getValue()[1] + " vertices");
    ck("zoom " + zz + ": the atlas takes fewer draw calls than bare pictures", after < before || before < 5); ck("zoom " + zz + ": pictures stay inside their 0..1 (nothing bleeds into a neighbour)", outside == 0);
    }
    // 3. a crowd: 60 sailors of 7 kinds, each at its own point of its walk cycle (what a boarding fight looks like)
    { Batch2 cb = new Batch2(); Random rnd = new Random(5); String[] chars = { "ch0", "ch2", "ch3", "ch4", "ch5", "ch6", "ch7" }; Atlas.Packed p2 = new Atlas.Packed();
      int[] kind = new int[60]; for (int i = 0; i < 60; i++) kind[i] = rnd.nextInt(7); Arrays.sort(kind);        // CrewDraw draws sailors of one kind together
      for (int i = 0; i < 60; i++) { String k = "chr:" + chars[kind[i]] + "/" + (rnd.nextBoolean() ? "walk_" : "run_") + String.format("%02d", rnd.nextInt(20)); Art.Tex t = Art.tex(k); if (t == null) continue; double x = i * 30;
        cb.tex(new double[][] { { x, 0 }, { x + t.w, 0 }, { x + t.w, t.h }, { x, t.h } }, k, 255, 255, 255, 255, new double[] { 1, 0, 0, 1, x, 0 }); }
      Atlas.pack(cb, p2); System.out.println("   a crowd of 60 sailors: draw calls " + p2.before + " -> " + p2.after);
      ck("a crowd of sailors takes far fewer draw calls (sailors drawn by kind)", p2.after < p2.before * 0.6); }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  } }
