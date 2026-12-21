package cp;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import cp.draw.Art;
import java.util.*;

/** A hand weapon. The pictures come from res/art/WEAPON_atlas.png (+ weapons.json), cut from the melee sheet and the zweihander, each drawn at its real length on the ship's scale
 *  (about 26 px per metre: a 1.5 m zweihander is 39 px long). Its family decides how it is wielded (the animation set): sabre, rapier, dagger, twohand, polearm, axe, blunt. */
public final class Weapon implements Cloneable {
  public String id, name, family, gunId; public int hands; public double lenM, gripA, gripB = -1, dmin, dmax, speed, cx; public boolean tipUp; public double x, y, w, h, pxm = ATLAS_PXM;   // atlas rectangle; pxm = this picture's own atlas pixels per metre (a few small weapons are baked at up to 2x)
  public double chainLen, ballR, ballK = 1; public String ballItem, linkItem; public boolean ballUp, chain2; public List<ChainSpec> chains;   // chains: several chains from one handle (null: the single chain above)
  /** one chain of a flail: where it hangs from (top end of the picture or the bottom, dx metres to the side), its length, link pitch, end weight and parts */
  public static final class ChainSpec { public double len, pitch = 0.055, mass = 5, ballR, ballK = 1, dx, fan, lenK = 1.75; public int sub = 2; public boolean top; public String ballItem, linkItem; }
  public double chainMass = 5;   // a flail: the picture is the handle; the chain (metres) and the spiked ball (radius, metres) are simulated and drawn by cp.draw.Chain
  public boolean prop, risky;   // risky: a chain, a whip of iron: dangerous to the men around the wielder (and to himself) unless he is experienced
  public static final String ATLAS = "gui:weapon_atlas"; public static final double ATLAS_PXM = 130;   // atlas pixels per metre
  static final ArrayList<Weapon> ALL = new ArrayList<>(); static final HashMap<String, Weapon> BY = new HashMap<>();
  /** the pistol is drawn by the rig itself, not from a picture */
  public static final Weapon PISTOL = make("pistol", "Pistol", "pistol", 1, 0.3, 30, 40, 1.0);
  static Weapon make(String id, String name, String fam, int hands, double lenM, double dmin, double dmax, double speed) { Weapon w = new Weapon(); w.id = id; w.name = name; w.family = fam; w.hands = hands; w.lenM = lenM; w.dmin = dmin; w.dmax = dmax; w.speed = speed; return w; }

  public Weapon copy() { try { return (Weapon) clone(); } catch (CloneNotSupportedException e) { throw new RuntimeException(e); } }
  /** where the blade begins along the picture (a fraction from the top): just past the grip(s) */
  double bladeStart() { return Math.max(gripA, gripB > 0 ? gripB : gripA) + 0.06; }
  /** the half-sword: the rear hand stays on the hilt, the front hand goes on the middle of the blade (a one-hander becomes a two-hander for the moment) */
  public static Weapon halfSword(Weapon w) { Weapon c = w.copy(); c.hands = 2; c.gripB = Math.max(0.5, w.bladeStart() + 0.15); return c; }
  /** the reversed grip (Mordschlag, the pommel strike): both hands on the blade, the hilt end leads. The picture is drawn turned round, hands at the fractions from the top */
  public static Weapon reversed(Weapon w) { Weapon c = w.copy(); c.hands = 2; c.gripA = w.bladeStart() + 0.04; c.gripB = c.gripA + 0.20; c.dmin = w.dmin * 0.75; c.dmax = w.dmax * 0.75; return c; }
  public static synchronized void load() {
    if (!ALL.isEmpty()) return;
    JsonValue r = new JsonReader().parse(Art.text("weapons.json"));
    for (JsonValue j = r.get("items").child; j != null; j = j.next) {
      Weapon w = new Weapon(); w.id = j.getString("id"); w.name = j.getString("name"); w.family = j.getString("family"); w.hands = j.getInt("hands"); w.lenM = j.getDouble("lenM"); w.tipUp = j.getBoolean("tipUp");
      w.gripA = j.getDouble("gripA"); w.gripB = j.has("gripB") && !j.get("gripB").isNull() ? j.getDouble("gripB") : -1; w.dmin = j.getDouble("dmin"); w.dmax = j.getDouble("dmax"); w.speed = j.getDouble("speed"); w.cx = j.getDouble("cx");
      w.x = j.getDouble("x"); w.y = j.getDouble("y"); w.w = j.getDouble("w"); w.h = j.getDouble("h"); w.prop = w.family.equals("prop"); w.risky = j.getBoolean("risky", false); w.chainLen = j.getDouble("chainLen", 0); w.ballR = j.getDouble("ballR", 0); w.ballItem = j.getString("ballItem", null); w.linkItem = j.getString("linkItem", null); w.ballUp = j.getBoolean("ballUp", false); w.chain2 = j.getBoolean("chain2", false); if (j.has("chains")) { w.chains = new ArrayList<>(); for (JsonValue c = j.get("chains").child; c != null; c = c.next) { ChainSpec cs = new ChainSpec(); cs.len = c.getDouble("len"); cs.pitch = c.getDouble("pitch", 0.055); cs.mass = c.getDouble("mass", 5); cs.ballR = c.getDouble("ballR", 0.05); cs.ballK = c.getDouble("ballK", 1); cs.dx = c.getDouble("dx", 0); cs.fan = c.getDouble("fan", 0); cs.top = c.getBoolean("top", false); cs.sub = c.getInt("sub", 2); cs.lenK = c.getDouble("lenK", 1.75); cs.ballItem = c.getString("ballItem", null); cs.linkItem = c.getString("linkItem", null); w.chains.add(cs); } } w.chainMass = j.getDouble("chainMass", 5); w.ballK = j.getDouble("ballK", 1); w.pxm = j.getDouble("pxm", ATLAS_PXM); ALL.add(w); BY.put(w.id, w);
    }
    ALL.add(PISTOL); BY.put("pistol", PISTOL); addGuns();
  }
  /** every catalogue firearm is a weapon under its own id (a sailor holds it, the crew screen hands it out); the shop's melee list leaves them out, the gunsmith sells them */
  static void addGuns() {
    try { for (Firearms.Gun g : Firearms.all()) { boolean pistol = g.cls.equals("pistol") || g.cls.equals("revolver"); double len = Math.max(0.2, g.lenCm / 100);
      Weapon w = make(g.id, g.name, pistol ? "pistol" : "longgun", pistol ? 1 : 2, len, pistol ? 8 : 10, pistol ? 14 : 18, 1.0); w.gunId = g.id; if (!pistol) { boolean short_ = g.cls.equals("blunderbuss") || g.cls.equals("carbine"); w.gripA = short_ ? 0.55 : 0.60; w.gripB = short_ ? 0.30 : 0.28; } ALL.add(w); BY.put(w.id, w); }
    } catch (RuntimeException e) { }
  }
  public static Weapon get(String id) { load(); return BY.get(id); }
  public static List<Weapon> all() { load(); return ALL; }
  /** metres to game px on the ship's scale (a 1.65 m sailor = Nav.CREW_PX) */
  public static double pxPerM() { return Nav.CREW_PX / 1.65; }
  public double lenPx() { return lenM * pxPerM(); }
  public boolean twoHanded() { return hands == 2; }
  /** how far from the sailor's chest the point reaches, in sailor heights */
  public double reach() { return family.equals("pistol") ? 4 : (twoHanded() ? 0.32 : 0.34) + 0.9 * lenM / 1.65 * (twoHanded() ? 0.9 : 0.8); }
  @Override public String toString() { return id; }
}
