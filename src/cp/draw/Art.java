package cp.draw;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** The pictures (res/art/index.json, made by tools/extract_art.js): sizes, anchors and file names, by texture key. */
public final class Art {
  /** wrap modes */
  public static final int CLAMP = 0, REPEAT = 1, MIRROR = 2;
  public static final class Tex { public String key, file; public int w, h, wrap; public byte[] png; }
  /** a picture that is not an asset file (a ship's saved snapshot): registered under its key, PNG bytes */
  /** pictures made while playing that have been replaced: the renderer lets their textures go */
  public static final java.util.concurrent.ConcurrentLinkedQueue<String> RETIRED = new java.util.concurrent.ConcurrentLinkedQueue<>();
  public static void retire(String key) { if (key != null && TEX.remove(key) != null) RETIRED.add(key); }
  public static void dynamic(String key, byte[] png, int w, int h) { if (TEX.containsKey(key)) return; Tex t = new Tex(); t.key = key; t.png = png; t.w = w; t.h = h; t.wrap = CLAMP; TEX.put(key, t); }
  /** a picture made by the game (a forged gun), registered or replaced under its key */
  public static void replace(String key, byte[] png, int w, int h) { Tex t = new Tex(); t.key = key; t.png = png; t.w = w; t.h = h; t.wrap = CLAMP; TEX.put(key, t); }
  /** reads an asset file (set by the application when the art folder is not a plain directory) */
  public static java.util.function.Function<String, byte[]> reader;
  public static final class Can { public double w, h, pu, cy, th, px, py, mx, my, bot, bx = Double.NaN, by = Double.NaN, vmx = Double.NaN, vmy, vax, vay, lvl, lvdy, ofx, ofy; }
  public static final class Spar { public double w, h, sc, mean; }
  public static final class Sail { public double w, h, sc; public double[] avg; }
  public static final class Trim { public String name; public double w, h, ch, len; }
  public static final class Wood { public String name; public double w, h; public double[] avg; }
  public static final class Win { public String name; public double w, h; }
  public static final class Obj { public double w, h, ox, oy; }
  public static final HashMap<String, Obj> OBJ = new HashMap<>();

  public static String dir = "res/art";
  /** the video curtain: VC_N frames of VC_W x VC_H each for shutting ("s") and opening ("o") */
  public static final int VC_N = 24, VC_W = 480, VC_H = 270;
  public static final HashMap<String, Tex> TEX = new HashMap<>();
  public static boolean has(String key) { return TEX.containsKey(key); }
  public static final HashMap<String, Can> CAN = new HashMap<>();
  public static final HashMap<String, Spar> SPAR = new HashMap<>();
  public static final ArrayList<Sail> SAIL = new ArrayList<>();
  public static final ArrayList<Trim> TRIM = new ArrayList<>();
  public static final ArrayList<Wood> WOOD = new ArrayList<>();
  public static final ArrayList<Win> WIN = new ArrayList<>();
  public static double ropeW = 1024, ropeH = 46;
  static boolean loaded; public static final HashMap<String, JsonValue> ANIM = new HashMap<>();

  public static void tex(String key, String file, double w, double h, int wrap) { Tex t = new Tex(); t.key = key; t.file = file; t.w = (int) w; t.h = (int) h; t.wrap = wrap; TEX.put(key, t); }

  public static synchronized void load(String d) {
    if (loaded) return; if (d != null) dir = d;
    try { parse(new String(Files.readAllBytes(Paths.get(dir, "index.json")), "UTF-8")); } catch (IOException e) { throw new RuntimeException(e); }
  }
  /** from the text of index.json (the platform layer reads it from its assets) */
  public static synchronized void parse(String json) {
    if (loaded) return; loaded = true;
    {
      JsonValue r = new JsonReader().parse(json);
      for (JsonValue j = r.get("CANNON_ART").child; j != null; j = j.next) {
        Can c = new Can(); c.w = j.getDouble("w"); c.h = j.getDouble("h"); c.pu = j.getDouble("pu", 0); c.cy = j.getDouble("cy", 0); c.th = j.getDouble("th", 1);
        c.px = j.getDouble("px", 0); c.py = j.getDouble("py", 0); c.mx = j.getDouble("mx", 1); c.my = j.getDouble("my", 0); c.bot = j.getDouble("bot", 0); if (j.has("bx")) { c.bx = j.getDouble("bx"); c.by = j.getDouble("by"); } c.lvl = j.getDouble("lvl", 0); c.lvdy = j.getDouble("lvdy", 0); c.ofx = j.getDouble("ofx", 0); c.ofy = j.getDouble("ofy", 0); if (j.has("vmx")) { c.vmx = j.getDouble("vmx"); c.vmy = j.getDouble("vmy"); c.vax = j.getDouble("vax"); c.vay = j.getDouble("vay"); }
        CAN.put(j.name, c); tex("can:" + j.name, j.getString("file"), c.w, c.h, CLAMP);
      }
      for (JsonValue j = r.get("SPAR_ART").child; j != null; j = j.next) {
        Spar s = new Spar(); s.w = j.getDouble("w"); s.h = j.getDouble("h"); s.sc = j.getDouble("sc"); s.mean = j.getDouble("mean"); SPAR.put(j.name, s);
        tex("spar:" + j.name, j.getString("file"), s.w, s.h, j.name.equals("mast") || j.name.equals("yard") ? REPEAT : CLAMP);
      }
      for (JsonValue j = r.get("FX_ART").child; j != null; j = j.next) tex("fx:" + j.name, j.getString("file"), j.getDouble("w"), j.getDouble("w"), CLAMP);
      int i = 0;
      for (JsonValue j = r.get("SAIL_TEX").child; j != null; j = j.next, i++) { Sail s = new Sail(); s.w = j.getDouble("w"); s.h = j.getDouble("h"); s.sc = j.getDouble("sc"); s.avg = j.get("avg").asDoubleArray(); SAIL.add(s); tex("sail:" + i, j.getString("file"), s.w, s.h, REPEAT); }
      i = 0;
      for (JsonValue j = r.get("TRIM_ART").child; j != null; j = j.next, i++) { Trim t = new Trim(); t.name = j.getString("name"); t.w = j.getDouble("w"); t.h = j.getDouble("h"); t.ch = j.getDouble("ch", 0); t.len = j.getDouble("len", 0); TRIM.add(t); tex("trim:" + i, j.getString("file"), t.w, t.h, MIRROR); }
      i = 0;
      for (JsonValue j = r.get("WOODS").child; j != null; j = j.next, i++) { Wood w = new Wood(); w.name = j.getString("name"); w.w = j.getDouble("w"); w.h = j.getDouble("h"); w.avg = j.get("avg").asDoubleArray(); WOOD.add(w); tex("wood:" + i, j.getString("file"), w.w, w.h, REPEAT); }
      i = 0;
      for (JsonValue j = r.get("WINDOW_TEX").child; j != null; j = j.next, i++) { Win w = new Win(); w.name = j.getString("name"); w.w = j.getDouble("w"); w.h = j.getDouble("h"); WIN.add(w); tex("win:" + i, j.getString("file"), w.w, w.h, CLAMP); }
      if (r.has("OBJ_ART")) for (JsonValue j = r.get("OBJ_ART").child; j != null; j = j.next) { Obj o = new Obj(); o.w = j.getDouble("w"); o.h = j.getDouble("h"); o.ox = j.getDouble("ox"); o.oy = j.getDouble("oy"); OBJ.put(j.name, o); tex("obj:" + j.name, j.getString("file"), o.w, o.h, CLAMP); }
      if (r.has("STRUCT_TEX")) { int si = 0; for (JsonValue j = r.get("STRUCT_TEX").child; j != null; j = j.next, si++) tex("stex:" + si, j.getString("file"), j.getDouble("w"), j.getDouble("h"), REPEAT); }      // the seamless wood and metal tiles of beams, decks, walls and metal hulls
      for (String mt : new String[] { "iron", "wrought", "bronze", "steel" }) tex("metal:" + mt, "METAL_" + mt + ".png", 256, 256, REPEAT);      // metal textures for the carriages
      tex("marble:white", "OBJ_rt_marble_white_0.png", 48, 48, REPEAT); tex("marble:rose", "OBJ_rt_marble_rose_0.png", 48, 48, REPEAT);
      for (int k = 0; k < cp.Smiths.BELLS.length; k++) { int[] bs = BellDraw.size(k); tex("bell:" + k, "BELL_" + k + ".png", bs[0], bs[1], CLAMP); }      // the painted ship's bells
      for (int k = 0; k < VC_N; k++) for (String d : new String[] { "s", "o" }) tex("vc:" + d + k, "OBJ_vcurtain_" + d + String.format("%02d", k) + ".png", VC_W, VC_H, CLAMP);   // the video curtain frames (shutting, opening)
      if (r.has("GUI_ART")) for (JsonValue j = r.get("GUI_ART").child; j != null; j = j.next) tex("gui:" + j.name, j.getString("file"), j.getDouble("w"), j.getDouble("h"), j.name.startsWith("tile") ? REPEAT : CLAMP);
      try { JsonValue pj = new JsonReader().parse(text("ports/ports.json")); double pxm = pj.getDouble("pxm", 26);   // port scene art: tileable textures repeat, props do not
        for (JsonValue it = pj.get("items").child; it != null; it = it.next) { boolean rep = it.getBoolean("tileable", false); tex("port:" + it.getString("id"), "ports/" + it.getString("file"), it.getDouble("w"), it.getDouble("h"), rep ? REPEAT : CLAMP); }
      } catch (RuntimeException e) { /* no port art in this build */ }
      try { for (JsonValue j = new JsonReader().parse(text("fort/fort.json")).get("tiles").child; j != null; j = j.next) tex("fort:" + j.getString("key"), "fort/" + j.getString("file"), j.getDouble("w"), j.getDouble("h"), REPEAT); } catch (RuntimeException e) { /* no fort art in this build */ }   // fort stone, rock, roof, gate, floor and turf tiles (tools/bake_fort.py)
      try { JsonValue cj = new JsonReader().parse(text("captain/captain.json"));   // the captain's painted poses (CaptainSprite)
        for (JsonValue it = cj.get("frames").child; it != null; it = it.next) tex("cap:" + it.name, it.getString("file"), it.getDouble("w"), it.getDouble("h"), CLAMP);
      } catch (RuntimeException e) { /* no captain art in this build */ }
      try { Carriage.load(text("carriages.json")); } catch (RuntimeException e) { /* no carriages in this build */ }
      try { JsonValue chj = new JsonReader().parse(text("chars/chars.json"));   // the crew characters baked from their rigs (CaptainSprite.drawCrew)
        for (JsonValue ch = chj.get("chars").child; ch != null; ch = ch.next) for (JsonValue it = ch.get("frames").child; it != null; it = it.next) tex("chr:" + ch.name + "/" + it.name, it.getString("file"), it.getDouble("w"), it.getDouble("h"), CLAMP);
      } catch (RuntimeException e) { /* no crew character art in this build */ }
      try { JsonValue rj = new JsonReader().parse(text("ragparts.json"));   // the cut-out parts of the side-view crew (the ragdoll, RagSprite)
        for (JsonValue ch = rj.child; ch != null; ch = ch.next) for (JsonValue it = ch.get("parts").child; it != null; it = it.next) tex("rag:" + ch.name + "/" + it.name, it.getString("file"), it.getDouble("w"), it.getDouble("h"), CLAMP);
      } catch (RuntimeException e) { /* no ragdoll parts in this build */ }
      try { JsonValue aj = new JsonReader().parse(text("animals/animals.json"));   // the sea creatures baked from their rigs (CreatureDraw)
        for (JsonValue it = aj.child; it != null; it = it.next) { ANIM.put(it.name, it); tex("an:" + it.name, it.getString("file"), it.getDouble("w"), it.getDouble("h"), CLAMP); }
      } catch (RuntimeException e) { /* no creature art in this build */ }
      try { JsonValue nj = new JsonReader().parse(text("anchors/anchors.json"));   // the painted anchors (AnchorDraw)
        for (JsonValue it = nj.child; it != null; it = it.next) { ANIM.put("anc:" + it.name, it); tex("anc:" + it.name, it.getString("file"), it.getDouble("w"), it.getDouble("h"), CLAMP); }
      } catch (RuntimeException e) { /* no anchor art in this build: they are drawn as shapes */ }
      try { Atlas.load(text("atlas/atlas.json")); } catch (RuntimeException e) { /* no atlas made: the pictures are drawn bare */ }
      JsonValue rp = r.get("ROPE_TEX"); ropeW = rp.getDouble("w"); ropeH = rp.getDouble("h"); tex("rope", rp.getString("file"), ropeW, ropeH, REPEAT);
      tex("glass", "GLASS_pane.png", 128, 128, CLAMP);      // the glass pane picture: a pale tint, mostly clear, in a metal frame (the inside of it is used for windows)
      JsonValue wt = r.get("WATER_TEX"); tex("water", wt.getString("file"), wt.getDouble("w"), wt.getDouble("h"), REPEAT);
    }
  }
  /** a small text asset of the art folder (crew.json) */
  public static String text(String name) {
    try { if (reader != null) return new String(reader.apply(name), "UTF-8"); return new String(Files.readAllBytes(Paths.get(dir, name)), "UTF-8"); } catch (Exception e) { throw new RuntimeException(e); }
  }
  public static Tex tex(String key) { return TEX.get(key); }
  public static Can can(String k) { return CAN.get(k); }
  public static Wood wood(int i) { return WOOD.get(i >= 100 ? i - 100 : i); }
  public static boolean woodVert(int i) { return i >= 100 && i < METAL_TEX; }
  /** hull texture numbers from here up are the structural tiles (metal hulls): METAL_TEX + the design wood number */
  public static final int METAL_TEX = 1000;
}
