import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * HdPack: puts your own full-size weapon cut-outs into the game's weapon atlas. Only needs a JDK (no pip, no libraries).
 *
 *   java tools/hd/HdPack.java <game folder> <folder with your cut-outs> [--ppm 260] [--max-height 8192] [--dry]
 *
 * Your cut-outs: PNG with a transparent background, one weapon each, named after the weapon id: KA120.png or sw_ka120.png
 * (swords from the quiz: sw_ + the code in lower case), zweihander.png, claymore.png ... Any size, any direction: the tool turns the
 * weapon so the hilt is at the top and the tip at the bottom (the game's picture rule), and mirrors strongly curved blades so they bend right.
 *
 * What it does for every picture: trims the empty border, scales it to <ppm> pixels per metre of the weapon's real length (lenM in weapons.json),
 * never larger than your picture really has (no blowing up), averages the pixels properly (alpha-weighted, no dark edges), puts it at the bottom of the
 * atlas and rewrites that item's x, y, w, h, cx and pxm. The old low-resolution picture is wiped from the atlas. Nothing else in the game changes.
 * The first run saves the originals as WEAPON_atlas.orig.png and weapons.orig.json (in res/art) and every run starts again from those, so you can
 * run it again and again with more pictures, or a different --ppm.
 */
public class HdPack {
    // ---- tiny JSON reader/writer (the file is plain data) ----
    static int p; static String s;
    static Object parse(String t) { s = t; p = 0; Object o = val(); return o; }
    static void ws() { while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++; }
    static Object val() {
        ws(); char c = s.charAt(p);
        if (c == '{') { Map<String, Object> m = new LinkedHashMap<>(); p++; ws(); if (s.charAt(p) == '}') { p++; return m; }
            while (true) { ws(); String k = str(); ws(); p++; m.put(k, val()); ws(); if (s.charAt(p++) == '}') return m; } }
        if (c == '[') { List<Object> l = new ArrayList<>(); p++; ws(); if (s.charAt(p) == ']') { p++; return l; }
            while (true) { l.add(val()); ws(); if (s.charAt(p++) == ']') return l; } }
        if (c == '"') return str();
        if (s.startsWith("true", p)) { p += 4; return Boolean.TRUE; } if (s.startsWith("false", p)) { p += 5; return Boolean.FALSE; } if (s.startsWith("null", p)) { p += 4; return null; }
        int q = p; while (p < s.length() && "+-0123456789.eE".indexOf(s.charAt(p)) >= 0) p++; return Double.valueOf(s.substring(q, p));
    }
    static String str() { StringBuilder b = new StringBuilder(); p++; while (s.charAt(p) != '"') { char c = s.charAt(p++); if (c == '\\') { c = s.charAt(p++); if (c == 'u') { b.append((char) Integer.parseInt(s.substring(p, p + 4), 16)); p += 4; } else b.append(c == 'n' ? '\n' : c == 't' ? '\t' : c); } else b.append(c); } p++; return b.toString(); }
    static void write(Object o, StringBuilder b) {
        if (o instanceof Map) { b.append('{'); boolean f = true; for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) { if (!f) b.append(','); f = false; q(e.getKey().toString(), b); b.append(':'); write(e.getValue(), b); } b.append('}'); }
        else if (o instanceof List) { b.append('['); boolean f = true; for (Object x : (List<?>) o) { if (!f) b.append(','); f = false; write(x, b); } b.append(']'); }
        else if (o instanceof String) q((String) o, b);
        else if (o instanceof Double) { double d = (Double) o; if (d == Math.rint(d) && Math.abs(d) < 1e9) b.append((long) d); else b.append(d); }
        else b.append(o);
    }
    static void q(String t, StringBuilder b) { b.append('"'); for (char c : t.toCharArray()) { if (c == '"' || c == '\\') b.append('\\').append(c); else if (c == '\n') b.append("\\n"); else if (c < 32) b.append(String.format("\\u%04x", (int) c)); else b.append(c); } b.append('"'); }

    // ---- picture work on float premultiplied RGBA ----
    static final class Img { int w, h; float[] r, g, b, a; Img(int w, int h) { this.w = w; this.h = h; r = new float[w * h]; g = new float[w * h]; b = new float[w * h]; a = new float[w * h]; } }
    static Img load(File f) throws IOException {
        BufferedImage bi = ImageIO.read(f); if (bi == null) throw new IOException("not a picture: " + f); Img m = new Img(bi.getWidth(), bi.getHeight());
        for (int y = 0; y < m.h; y++) for (int x = 0; x < m.w; x++) { int v = bi.getRGB(x, y), i = y * m.w + x; float al = (v >>> 24) / 255f; m.a[i] = al; m.r[i] = ((v >> 16) & 255) * al; m.g[i] = ((v >> 8) & 255) * al; m.b[i] = (v & 255) * al; }
        return m;
    }
    static Img crop(Img m, int x0, int y0, int x1, int y1) { Img o = new Img(x1 - x0, y1 - y0); for (int y = 0; y < o.h; y++) for (int x = 0; x < o.w; x++) { int i = (y + y0) * m.w + x + x0, j = y * o.w + x; o.r[j] = m.r[i]; o.g[j] = m.g[i]; o.b[j] = m.b[i]; o.a[j] = m.a[i]; } return o; }
    static int[] bbox(Img m, float thr) { int x0 = m.w, y0 = m.h, x1 = -1, y1 = -1; for (int y = 0; y < m.h; y++) for (int x = 0; x < m.w; x++) if (m.a[y * m.w + x] > thr) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; } return x1 < 0 ? null : new int[]{x0, y0, x1 + 1, y1 + 1}; }
    static Img rot180(Img m) { Img o = new Img(m.w, m.h); int n = m.w * m.h; for (int i = 0; i < n; i++) { int j = n - 1 - i; o.r[j] = m.r[i]; o.g[j] = m.g[i]; o.b[j] = m.b[i]; o.a[j] = m.a[i]; } return o; }
    static Img rot90(Img m) { Img o = new Img(m.h, m.w); for (int y = 0; y < m.h; y++) for (int x = 0; x < m.w; x++) { int i = y * m.w + x, j = x * o.w + (m.h - 1 - y); o.r[j] = m.r[i]; o.g[j] = m.g[i]; o.b[j] = m.b[i]; o.a[j] = m.a[i]; } return o; }
    static Img mirror(Img m) { Img o = new Img(m.w, m.h); for (int y = 0; y < m.h; y++) for (int x = 0; x < m.w; x++) { int i = y * m.w + x, j = y * m.w + (m.w - 1 - x); o.r[j] = m.r[i]; o.g[j] = m.g[i]; o.b[j] = m.b[i]; o.a[j] = m.a[i]; } return o; }
    /** area-average resize (every output pixel = the mean of the source pixels it covers), exact for any ratio */
    static Img resize(Img m, int tw, int th) {
        Img o = new Img(tw, th); double fx = (double) m.w / tw, fy = (double) m.h / th;
        for (int y = 0; y < th; y++) { double sy0 = y * fy, sy1 = (y + 1) * fy;
            for (int x = 0; x < tw; x++) { double sx0 = x * fx, sx1 = (x + 1) * fx, wr = 0, wg = 0, wb = 0, wa = 0, ws = 0;
                for (int yy = (int) sy0; yy < Math.min(m.h, (int) Math.ceil(sy1)); yy++) { double wy = Math.min(sy1, yy + 1) - Math.max(sy0, yy);
                    for (int xx = (int) sx0; xx < Math.min(m.w, (int) Math.ceil(sx1)); xx++) { double w = wy * (Math.min(sx1, xx + 1) - Math.max(sx0, xx)); int i = yy * m.w + xx; wr += m.r[i] * w; wg += m.g[i] * w; wb += m.b[i] * w; wa += m.a[i] * w; ws += w; } }
                int j = y * tw + x; if (ws > 0) { o.r[j] = (float) (wr / ws); o.g[j] = (float) (wg / ws); o.b[j] = (float) (wb / ws); o.a[j] = (float) (wa / ws); } } }
        return o;
    }
    static double[] widths(Img m) { double[] w = new double[m.h]; for (int y = 0; y < m.h; y++) { int c = 0; for (int x = 0; x < m.w; x++) if (m.a[y * m.w + x] > .16f) c++; w[y] = c; } return w; }
    /** hilt up: the end with the widest part (the guard) in its outer third is the hilt */
    static Img orient(Img m) {
        if (m.w > m.h * 1.15) m = rot90(m);                                   // lying down: stand it up
        double[] w = widths(m); int t = m.h / 3; double top = 0, bot = 0; for (int y = 0; y < t; y++) top = Math.max(top, w[y]); for (int y = m.h - t; y < m.h; y++) bot = Math.max(bot, w[y]);
        if (bot > top * 1.05) m = rot180(m);
        // a strongly curved blade should bend to the right, like the ones already in the game
        double[] cx = new double[m.h]; boolean[] ok = new boolean[m.h];
        for (int y = 0; y < m.h; y++) { double sx = 0; int c = 0; for (int x = 0; x < m.w; x++) if (m.a[y * m.w + x] > .16f) { sx += x; c++; } ok[y] = c > 0; cx[y] = c > 0 ? sx / c : 0; }
        double hx = 0, tx = 0; int hn = 0, tn = 0; for (int y = 0; y < m.h * 0.12; y++) if (ok[y]) { hx += cx[y]; hn++; } for (int y = (int) (m.h * 0.94); y < m.h; y++) if (ok[y]) { tx += cx[y]; tn++; }
        if (hn > 0 && tn > 0) { hx /= hn; tx /= tn; double dev = 0; for (int y = 0; y < m.h; y++) if (ok[y]) { double line = hx + (tx - hx) * y / (double) m.h; dev = Math.max(dev, Math.abs(cx[y] - line)); }
            if (tx < hx - 0.01 * m.w && dev / m.h > 0.02) m = mirror(m); }
        return m;
    }

    static final class Placed { String id; Img img; int x, y; }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) { System.out.println("java tools/hd/HdPack.java <game folder> <folder with your cut-outs> [--ppm 260] [--max-height 8192] [--dry]"); return; }
        File game = new File(args[0]), src = new File(args[1]); int ppm = 260, maxH = 8192; boolean dry = false;
        for (int i = 2; i < args.length; i++) { if (args[i].equals("--ppm")) ppm = Integer.parseInt(args[++i]); else if (args[i].equals("--max-height")) maxH = Integer.parseInt(args[++i]); else if (args[i].equals("--dry")) dry = true; }
        File art = new File(game, "res/art"), atlasF = new File(art, "WEAPON_atlas.png"), jsonF = new File(art, "weapons.json"), atlasO = new File(art, "WEAPON_atlas.orig.png"), jsonO = new File(art, "weapons.orig.json");
        if (!jsonF.exists()) { System.out.println("no res/art/weapons.json in " + game); return; }
        if (!atlasO.exists() && !dry) { Files.copy(atlasF.toPath(), atlasO.toPath()); Files.copy(jsonF.toPath(), jsonO.toPath()); System.out.println("saved the originals (*.orig.*)"); }
        File aSrc = atlasO.exists() ? atlasO : atlasF, jSrc = jsonO.exists() ? jsonO : jsonF;
        @SuppressWarnings("unchecked") Map<String, Object> J = (Map<String, Object>) parse(new String(Files.readAllBytes(jSrc.toPath()), "UTF-8"));
        @SuppressWarnings("unchecked") List<Map<String, Object>> items = (List<Map<String, Object>>) (List<?>) J.get("items"); Map<String, Map<String, Object>> by = new HashMap<>(); for (Map<String, Object> it : items) by.put((String) it.get("id"), it);
        BufferedImage old = ImageIO.read(aSrc);
        File[] files = src.listFiles((d, n) -> n.toLowerCase().endsWith(".png")); if (files == null || files.length == 0) { System.out.println("no .png files in " + src); return; } Arrays.sort(files);
        List<Placed> list = new ArrayList<>(); int skipped = 0;
        for (File f : files) {
            String n = f.getName().substring(0, f.getName().length() - 4), id = n.toLowerCase(); Map<String, Object> it = by.get(id); if (it == null) it = by.get("sw_" + id); if (it == null) { System.out.println("  ?? no weapon with id " + n + " (tried " + id + " and sw_" + id + ") - skipped"); skipped++; continue; }
            id = (String) it.get("id"); Img m = load(f); int[] bb = bbox(m, .16f); if (bb == null) { System.out.println("  ?? " + n + " is empty - skipped"); skipped++; continue; }
            m = crop(m, bb[0], bb[1], bb[2], bb[3]); m = orient(m); double len = ((Number) it.get("lenM")).doubleValue();
            int use = (int) Math.min(ppm, Math.floor(m.h / len)); if (use < ((Number) it.getOrDefault("pxm", 130.0)).intValue()) { System.out.println("  -- " + n + ": your picture only has " + (int) (m.h / len) + " px per metre, the game already has " + it.getOrDefault("pxm", 130.0) + " - kept the old one"); skipped++; continue; }
            int th = (int) Math.round(len * use), tw = Math.max(4, (int) Math.round(m.w * (th / (double) m.h))); Img r = resize(m, tw, th);
            // the grip axis: where the hilt part (down to the grip) sits sideways
            double gA = ((Number) it.get("gripA")).doubleValue(); int rows = Math.max(2, (int) Math.round(gA * th)); double sx = 0; int c = 0; for (int y = 0; y < rows; y++) for (int x = 0; x < tw; x++) if (r.a[y * tw + x] > .16f) { sx += x; c++; }
            double cx = c > 0 ? sx / c : tw / 2.0;
            it.put("w", (double) tw); it.put("h", (double) th); it.put("cx", Math.round(cx * 10) / 10.0); it.put("pxm", (double) use);
            Placed pl = new Placed(); pl.id = id; pl.img = r; list.add(pl);
            System.out.printf("  ok %-22s %5d x %-5d at %d px/m (from %d x %d)%n", n, tw, th, use, m.w, m.h);
        }
        System.out.println(list.size() + " pictures, " + skipped + " skipped");
        if (list.isEmpty() || dry) return;
        // wipe the old pictures, then shelf-pack the new ones under the old atlas
        int AW = Math.max(old.getWidth(), 2048), PAD = 2; BufferedImage[] none = null;
        Map<String, double[]> oldRect = new HashMap<>();
        @SuppressWarnings("unchecked") Map<String, Object> J0 = (Map<String, Object>) parse(new String(Files.readAllBytes(jSrc.toPath()), "UTF-8"));
        @SuppressWarnings("unchecked") List<Map<String, Object>> items0 = (List<Map<String, Object>>) (List<?>) J0.get("items"); for (Map<String, Object> it : items0) oldRect.put((String) it.get("id"), new double[]{((Number) it.get("x")).doubleValue(), ((Number) it.get("y")).doubleValue(), ((Number) it.get("w")).doubleValue(), ((Number) it.get("h")).doubleValue()});
        list.sort((a, b) -> b.img.h - a.img.h);
        int x = PAD, y = old.getHeight() + PAD, rowh = 0;
        for (Placed pl : list) { if (x + pl.img.w + PAD > AW) { x = PAD; y += rowh + PAD; rowh = 0; } pl.x = x; pl.y = y; x += pl.img.w + PAD; rowh = Math.max(rowh, pl.img.h); }
        int AH = y + rowh + PAD; if (AH > maxH) { System.out.println("the atlas would be " + AW + " x " + AH + " pixels, more than --max-height " + maxH + ". Use a smaller --ppm (try " + (int) (ppm * Math.sqrt((double) maxH / AH) * .9) + ") or fewer pictures."); return; }
        BufferedImage out = new BufferedImage(AW, AH, BufferedImage.TYPE_INT_ARGB); out.getGraphics().drawImage(old, 0, 0, null);
        for (Placed pl : list) { double[] o = oldRect.get(pl.id); for (int yy = (int) o[1]; yy < o[1] + o[3]; yy++) for (int xx = (int) o[0]; xx < o[0] + o[2]; xx++) out.setRGB(xx, yy, 0); }
        for (Placed pl : list) { Img r = pl.img; for (int yy = 0; yy < r.h; yy++) for (int xx = 0; xx < r.w; xx++) { int i = yy * r.w + xx; float a = r.a[i]; int ia = Math.round(Math.min(1, a) * 255), cr = 0, cg = 0, cb = 0; if (a > 0) { cr = Math.min(255, Math.round(r.r[i] / a)); cg = Math.min(255, Math.round(r.g[i] / a)); cb = Math.min(255, Math.round(r.b[i] / a)); } out.setRGB(pl.x + xx, pl.y + yy, (ia << 24) | (cr << 16) | (cg << 8) | cb); }
            Map<String, Object> it = by.get(pl.id); it.put("x", (double) pl.x); it.put("y", (double) pl.y); }
        J.put("aw", (double) AW); J.put("ah", (double) AH);
        ImageIO.write(out, "png", atlasF); StringBuilder sb = new StringBuilder(); write(J, sb); Files.write(jsonF.toPath(), sb.toString().getBytes("UTF-8"));
        System.out.println("atlas " + AW + " x " + AH + ", file " + atlasF.length() / 1024 + " KB. Start the game.");
    }
}
