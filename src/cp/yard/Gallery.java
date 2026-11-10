package cp.yard;

import java.util.*;

/** The ship gallery: ships by name, newest copy wins when the same name comes from several files (gallery.js / core.js mergeGalleries). */
public final class Gallery {
  public static final int MAX = 60;
  public final ArrayList<Dsg.Ship> ships = new ArrayList<>();

  public void add(Dsg.Ship s) {
    for (int i = 0; i < ships.size(); i++) if (ships.get(i).name.equalsIgnoreCase(s.name)) { if (s.saved >= ships.get(i).saved) ships.set(i, s); return; }
    if (ships.size() < MAX) ships.add(s);
  }
  public final HashMap<String, Double> tomb = new HashMap<>();      // names deleted here (so the same ship from another file does not come back)
  public void remove(Dsg.Ship s) { ships.remove(s); tomb.put(s.name.toLowerCase(), (double) System.currentTimeMillis()); }
  public int addText(String txt, String fname) { int[] bad = { 0 }; List<Dsg.Ship> l = Dsg.shipsFromText(txt, fname, bad); for (Dsg.Ship s : l) { Double t = tomb.get(s.name.toLowerCase()); if (t != null && s.saved <= t) continue; add(s); } return bad[0]; }
  /** the deleted-names list a gallery file carries */
  public void readTomb(String txt) { try { Map<String, Object> o = Js.O(Js.parse(txt)); List<Object> l = o == null ? null : Js.L(o.get("deleted")); if (l != null) for (Object x : l) { Map<String, Object> m = Js.O(x); if (m != null && m.get("name") instanceof String) tomb.merge(((String) m.get("name")).toLowerCase(), Js.n(m, "at", 0), Math::max); } } catch (RuntimeException e) { /* a file without the list */ } }

  /** {cannonPoolGallery:1, ships:[{name, design, saved}]} -- the file the JS shipyard exports and imports */
  public String toJson() {
    ArrayList<Object> l = new ArrayList<>();
    for (Dsg.Ship s : ships) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); m.put("name", s.name); m.put("design", s.design); m.put("saved", s.saved); if (s.thumb != null) m.put("thumb", s.thumb); l.add(m); }
    LinkedHashMap<String, Object> o = new LinkedHashMap<>(); o.put("cannonPoolGallery", 1.0); o.put("ships", l); ArrayList<Object> dl = new ArrayList<>(); for (Map.Entry<String, Double> e : tomb.entrySet()) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); m.put("name", e.getKey()); m.put("at", e.getValue()); dl.add(m); } if (!dl.isEmpty()) o.put("deleted", dl); return Js.str(o);
  }

  /** a ship ready for the sea */
  public static final class Entry {
    public String name, thumbKey; public cp.Design design, mirror; public int[] inv; public int cap; public boolean builtin;
    public static Entry of(Dsg.Ship s) {
      Entry e = new Entry(); e.name = s.name; e.design = cp.Design.parse(Js.str(Sea.seaD(s.design))); e.mirror = cp.Design.parse(Js.str(Sea.seaD(Dsg.mirrorDesign(s.design))));
      e.inv = Dsg.ammoLoadout(s.design); e.cap = Dsg.ammoCapacity(s.design)[3]; e.thumbKey = Thumbs.register(s.thumb); return e;
    }
  }
}
