package cp;

import cp.yard.Js;
import java.util.*;

/** What the shipyard that is open can do. The sandbox yard can do everything for free; a campaign yard belongs to a port (res/art/yards.json): its tier gives the build volume, the hands it has to move
 *  heavy guns, the woods, metals, trims, stairs and sail dyes it knows, and a price; the port's own resources add materials nobody else sells, and a master (joiner, sailmaker, gunner) removes limits
 *  its size would set. "sandbox": true makes a small hidden yard in a dangerous place as free as the sandbox. Everything is read by the yard through the why-methods: null = allowed, else the reason. */
public final class YardProfile {
  public static final YardProfile SANDBOX = new YardProfile();
  /** the yard that is open now (the sandbox unless a campaign port opened it) */
  public static YardProfile cur = SANDBOX;

  public String name = "Sandbox yard"; public int tier = 5; public boolean sandbox = true; public double vol = 1, price = 0, hands = 1e9;
  public final Set<String> extra = new HashSet<>(), craft = new HashSet<>(); public boolean lift; public String master = "";
  /** the yard's blacksmiths: how well they forge anchors and heavy ironwork (0..1); some are specialists, a few are good at everything */
  public double smithAnchor = 1, smithIron = 1; public String smith = "";
  /** the yard's shipwrights (0..1): which hard woods they can work, how thick a hull they can plank, and (with a master) how big a hull they can raise */
  public double wright = 1; public String wrightTitle = ""; public final Set<String> knows = new HashSet<>(), cannot = new HashSet<>(); public boolean exotic;

  static final double[] VOL = { 0, 0.40, 0.55, 0.70, 0.85, 1.0 }, PRICE = { 0, 0.6, 0.8, 1.0, 1.2, 1.4 }, HANDS = { 0, 6, 14, 30, 70, 1e9 }, SMITH = { 0, 0.30, 0.45, 0.60, 0.80, 1.0 }, WOODCAP = { 0, 1.0, 1.15, 1.3, 1.45, 99 };
  static final String[] TIER_NAME = { "", "hamlet slip", "small yard", "town yard", "great yard", "royal dockyard" };
  static final String[] METAL_NAMES = { "Cast iron", "Wrought iron", "Copper", "Steel" }; static final int[] METAL_TIER = { 1, 2, 3, 4 };
  static final Set<String> GOLD_TRIMS = new HashSet<>(Arrays.asList("Crowns", "Rosettes", "Filigree", "Stars", "Laurel")), MID_TRIMS = new HashSet<>(Arrays.asList("Scroll", "Panels", "Drapes", "Vine", "Lattice", "Twist"));
  static Map<String, Object> DATA;

  public static YardProfile forPort(String idOrName) {
    if (DATA == null) load(); YardProfile p = new YardProfile(); p.sandbox = false; p.name = idOrName == null ? "a yard" : idOrName;
    Map<String, Object> ports = Js.O(DATA == null ? null : DATA.get("ports")), e = null; if (ports != null && idOrName != null) for (String k : ports.keySet()) if (k.equalsIgnoreCase(idOrName)) { e = Js.O(ports.get(k)); p.name = k; break; }
    p.tier = e != null && e.get("tier") instanceof Number ? ((Number) e.get("tier")).intValue() : 3; p.tier = Math.max(1, Math.min(5, p.tier));
    p.vol = VOL[p.tier]; p.price = PRICE[p.tier]; p.hands = HANDS[p.tier];
    if (e != null) {
      if (e.get("vol") instanceof Number) p.vol = ((Number) e.get("vol")).doubleValue(); if (e.get("price") instanceof Number) p.price = ((Number) e.get("price")).doubleValue();
      if (Boolean.TRUE.equals(e.get("sandbox"))) { p.sandbox = true; p.vol = Math.max(p.vol, 1); p.hands = 1e9; }
      List<Object> ex = Js.L(e.get("extra")); if (ex != null) for (Object o : ex) p.extra.add(String.valueOf(o).toLowerCase());
      Map<String, Object> m = Js.O(e.get("master")); if (m != null) { p.master = m.get("title") == null ? "a master" : String.valueOf(m.get("title")); List<Object> c = Js.L(m.get("craft")); if (c != null) for (Object o : c) p.craft.add(String.valueOf(o)); p.lift = Boolean.TRUE.equals(m.get("lift")); }
    }
    p.smithAnchor = p.smithIron = SMITH[p.tier];
    if (e != null && !p.sandbox) { Map<String, Object> sm = Js.O(e.get("smith")); if (sm != null) { p.smith = sm.get("title") == null ? "a blacksmith" : String.valueOf(sm.get("title"));
        if (sm.get("all") instanceof Number) p.smithAnchor = p.smithIron = ((Number) sm.get("all")).doubleValue();
        if (sm.get("anchor") instanceof Number) p.smithAnchor = ((Number) sm.get("anchor")).doubleValue(); if (sm.get("iron") instanceof Number) p.smithIron = ((Number) sm.get("iron")).doubleValue(); } }
    p.wright = SMITH[p.tier];
    if (e != null && !p.sandbox) { Map<String, Object> w = Js.O(e.get("wright")); if (w != null) { p.wrightTitle = w.get("title") == null ? "a shipwright" : String.valueOf(w.get("title")); if (w.get("skill") instanceof Number) p.wright = ((Number) w.get("skill")).doubleValue();
        p.exotic = Boolean.TRUE.equals(w.get("exotic"));
        List<Object> kn = Js.L(w.get("knows")), cn = Js.L(w.get("cannot")); if (kn != null) for (Object o : kn) p.knows.add(String.valueOf(o).toLowerCase()); if (cn != null) for (Object o : cn) p.cannot.add(String.valueOf(o).toLowerCase()); }
      if (p.craft.contains("shipwright")) { p.wright = Math.max(p.wright, Math.min(1, p.wright + 0.35)); p.vol = Math.min(1, p.vol + 0.2); if (p.wrightTitle.isEmpty()) p.wrightTitle = p.master; } }
    if (p.lift && !p.sandbox) p.hands *= 3;
    return p;
  }
  static void load() { try { if (cp.draw.Art.reader != null) DATA = Js.O(Js.parse(new String(cp.draw.Art.reader.apply("yards.json"), "UTF-8"))); else DATA = Js.O(Js.parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/art/yards.json")), "UTF-8"))); } catch (Exception ex) { DATA = new HashMap<>(); } }

  public String title() { return sandbox && this == SANDBOX ? "sandbox yard (everything free)" : name + " - " + (sandbox ? "open slip" : TIER_NAME[tier]) + (master.isEmpty() ? "" : ", " + master); }
  public boolean free() { return this == SANDBOX; }
  public double limX() { return cp.yard.YardBase.LIM_X * vol; }
  public double limY() { return cp.yard.YardBase.LIM_Y * vol; }
  boolean has(String what) { return extra.contains(what.toLowerCase()); }

  /** a wood or metal (Timbers.STRUCT_MATS index): null if the yard works it */
  public String matWhy(int i) {
    if (sandbox) return null; Timbers.Timber t = Timbers.structOf(i); if (Timbers.isUltra(i)) return WoodNeed.held(t) >= 1 ? null : "you have none: " + t.name + " is among the rarest woods in the world, sold by the kilo at a few dangerous ports (or harvested)"; if (has(t.name)) return null;
    if (exotic && !Timbers.isMetal(i) && RARE.contains(t.name.toLowerCase()) && !cannot.contains(t.name.toLowerCase())) return null;      // the island yards grew up on the exotic woods: seasoning, bending and the price are no trouble
    if (Timbers.isMetal(i)) { for (int k = 0; k < METAL_NAMES.length; k++) if (METAL_NAMES[k].equalsIgnoreCase(t.name)) return tier >= METAL_TIER[k] ? null : "needs a " + TIER_NAME[METAL_TIER[k]] + " (the smiths here do not work " + t.name.toLowerCase() + ")"; return null; }
    if (t.cost > WOODCAP[tier]) return "this yard has none of " + t.name + " and cannot season it";
    String kn = knowsWhy(t); if (kn != null) return kn;
    double hard = Math.max(0, Math.min(1, (t.janka - 3000) / 14000)); return hard <= wright + 1e-9 ? null : String.format(Locale.ROOT, "too hard to work: the shipwrights here are not skilled enough for %s (hardness %.0f)%s", t.name, t.janka, wrightTitle.isEmpty() ? " - a master shipwright could"  : " (" + wrightTitle + ")");
  }
  /** a dangerous port that sells this very rare wood by the kilo (res/art/yards.json "rareMarket": the wood names) */
  public static boolean sellsRareWood(String port, String wood) {
    if (DATA == null) load(); Map<String, Object> ports = Js.O(DATA == null ? null : DATA.get("ports")); if (ports == null || port == null) return false;
    for (String k : ports.keySet()) if (k.equalsIgnoreCase(port)) { List<Object> rm = Js.L(Js.O(ports.get(k)).get("rareMarket")); if (rm != null) for (Object o : rm) if (String.valueOf(o).equalsIgnoreCase(wood)) return true; }
    return false;
  }
  /** the uncommon woods (the rest are the common timbers of every yard) */
  public static final Set<String> RARE = new HashSet<>(Arrays.asList("lignum vitae", "greenheart", "rainbowwood", "purpleheart", "gaboon ebony", "cocobolo", "zebrawood", "honduran rosewood", "ziricote", "burmese teak", "cuban mahogany", "african padauk"));
  /** a rare wood must be known to the yard's shipwrights: a master can have learned it (knows) or never worked it (cannot); otherwise a yard knows about as many of the rare woods as its skill (a fixed pick for each yard), the royal dockyards all of them */
  public String knowsWhy(Timbers.Timber t) {
    String k = t.name.toLowerCase(); if (!RARE.contains(k)) return cannot.contains(k) ? "the shipwrights here have never worked " + t.name : null;
    if (cannot.contains(k)) return "the master here has never worked " + t.name + ": it is rare and he will not risk it";
    if (knows.contains(k) || wright >= 0.999) return null;
    int h = Math.floorMod((name.toLowerCase() + "|" + k).hashCode(), 1000); if (h < wright * 1000) return null;
    return "nobody here knows " + t.name + ": it is a rare wood to season, bend and fasten" + (wrightTitle.isEmpty() ? "" : " (" + wrightTitle + " cannot)");
  }
  /** the thickest hull planking (the thickness slider, 0.5..2.5) the shipwrights here can lay; thick hulls are hard to bend and fasten */
  public double hullThickMax() { return sandbox ? 2.5 : Math.min(2.5, Math.max(1.0, Math.floor((0.5 + 2.0 * wright) * 10 + 1e-9) / 10)); }
  /** a hull wood or metal picked for a block: the same rule as the interior's */
  public String hullWoodWhy(int i) { return matWhy(i); }
  /** a stair style (GfxInside.STAIR_KINDS index) */
  public String stairWhy(int k) {
    if (sandbox || k <= 1 || craft.contains("joiner")) return null; int need = k <= 3 ? 2 : 3; return tier >= need ? null : "needs a joiner: this yard builds only plain stairs" + (need == 2 ? " and open stairs" : "");
  }
  /** a deck trim picture by name */
  public String trimWhy(String nm) {
    if (sandbox || craft.contains("joiner")) return null; if (GOLD_TRIMS.contains(nm)) return tier >= 3 ? null : "no gilder here: golden trim needs a town yard"; if (MID_TRIMS.contains(nm)) return tier >= 2 ? null : "carved trim needs a small yard or better"; return null;
  }
  /** dyeing sails (they are also protected by it, not only coloured) */
  public String dyeWhy() { return sandbox || tier >= 2 || craft.contains("sailmaker") ? null : "nobody here knows how to dye and seal sails: they stay plain cloth"; }
  /** hands needed to carry a gun of this mass (units of 100 tons) */
  public static double handsFor(double mass) { return Math.max(2, Math.ceil(mass * 100 * 2)); }
  /** an anchor (Anchors.ALL index): the yard needs the hands to forge it, hang it and heave it */
  /** the biggest anchor (a length factor, 0.5..2) the smiths here can forge: big ones are where a smith trips */
  public double anchorSizeMax() { return sandbox ? Anchors.SIZE_MAX : Math.max(1.0, Math.min(Anchors.SIZE_MAX, Math.floor((1 + smithAnchor) * 10 + 1e-9) / 10)); }
  /** the thickest iron deck, beam or wall (as a fraction of the editor's limit) the smiths here can forge */
  public double ironFrac() { return sandbox ? 1 : Math.max(0.15, smithIron); }
  public String ironWhy(double t, double tmax) { double cap = tmax * ironFrac(); return t <= cap + 1e-9 ? null : String.format(Locale.ROOT, "the smiths here cannot forge iron past %.0f px thick (%s)", Math.floor(cap), smith.isEmpty() ? "none of them is a master of heavy ironwork" : smith); }
  public String anchorWhy(int type) { return anchorWhy(type, 1); }
  public String anchorWhy(int type, double size) { if (sandbox) return null; if (size > anchorSizeMax() + 1e-9) return String.format(Locale.ROOT, "too big for the smiths here: they can forge an anchor up to x%.1f%s", anchorSizeMax(), smith.isEmpty() ? " (big anchors are where a blacksmith trips; a specialist at anchors would do it)" : " (" + smith + ")"); double need = Anchors.of(type).handsAt(size); return need <= hands ? null : String.format(Locale.ROOT, "not enough hands: this anchor needs %.0f to forge and hang it and the yard has %.0f", need, hands); }
  public String gunWhy(int gun) {
    if (sandbox || gun < 0 || gun >= Data.CANNONS.length || Data.CANNONS[gun] == null) return null; double need = handsFor(Data.CANNONS[gun].mass);
    return need <= hands ? null : String.format(Locale.ROOT, "not enough hands: this gun needs %.0f to move it and the yard has %.0f", need, hands);
  }
}
