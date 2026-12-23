package cp;

/** How a weapon is moved: its technique. Same rules for everybody, only the numbers differ by the weapon's kind.
 *  The arm follows the cursor with a speed limit and an acceleration limit. "burst" is how much extra acceleration is released when the
 *  cursor is far from where the blade is (a decisive start): a katana is slow and exact while the hand moves slowly, but a cut starts at once from rest;
 *  a great sword never does, it has to be swung up to speed. */
public final class Technique {
  public final String style;
  public final double acc;       // acceleration of the arm in quiet movement (x the base)
  public final double burst;     // extra acceleration, as a multiple of acc, released by a decisive movement
  public final double burstLo, burstHi;   // the cursor-blade distance (rad) where the burst starts and is full
  public final double vmax;      // top angular speed of the arm
  public final double wrist;     // wrist acceleration
  public final double recover;   // time out of play after a committed stroke
  public final double stroke;    // length of stroke needed for full power
  public final double power;     // force of a blow (mass behind it)
  public final double cutPow, thrustPow;   // how well it cuts / thrusts
  public final double lunge;     // speed of the radial movement (thrust, lunge)
  Technique(String style, double acc, double burst, double lo, double hi, double vmax, double wrist, double recover, double stroke, double power, double cutPow, double thrustPow, double lunge) {
    this.style = style; this.acc = acc; this.burst = burst; burstLo = lo; burstHi = hi; this.vmax = vmax; this.wrist = wrist; this.recover = recover; this.stroke = stroke; this.power = power; this.cutPow = cutPow; this.thrustPow = thrustPow; this.lunge = lunge;
  }
  static final java.util.HashMap<String, Technique> CACHE = new java.util.HashMap<>();
  static final Technique DEFAULT = new Technique("plain", 1, 1, 0.3, 0.8, 1, 1, 1, 1, 1, 1, 1, 1);

  /** the blow lands with the head only (mace, hammer, pick, club): the haft only parries */
  public static boolean headOnly(Weapon w) { return w != null && "blunt".equals(w.family) && !w.id.startsWith("flail") && !w.id.equals("chain"); }
  public static Technique of(Weapon w) {
    if (w == null) return DEFAULT;
    Technique t = CACHE.get(w.id); if (t == null) { t = make(w); CACHE.put(w.id, t); } return t;
  }
  static boolean has(String n, String... k) { for (String s : k) if (n.contains(s)) return true; return false; }
  static Technique make(Weapon w) {
    String n = w.name == null ? "" : w.name.toLowerCase(); String f = w.family == null ? "" : w.family;
    // blades with no edge (thrust only) and blades with a rounded point (cut only): the wrong kind of blow does next to nothing
    if (has(n, "smallsword", "small sword", "sword cane", "colichemarde"))
                                                                  return new Technique("smallsword: the point only, no edge", 1.0, 3.0, 0.2, 0.5, 1.1, 1.2, 0.8, 0.8, 0.8, 0.05, 2.4, 1.5);
    if (has(n, "stiletto"))                                       return new Technique("stiletto: a needle, the point only", 1.3, 2.0, 0.2, 0.6, 1.3, 1.3, 0.6, 0.55, 0.6, 0.05, 1.1, 1.3);
    if (has(n, "estoc", "tuck"))                                  return new Technique("estoc: the point only, two hands", 0.8, 1.5, 0.3, 0.8, 1.0, 0.9, 1.1, 0.9, 1.0, 0.05, 1.3, 1.2);
    if (has(n, "parrying", "main-gauche", "main gauche"))         return new Technique("parrying dagger: blunt edges, catches blades, thrusts", 1.3, 2.0, 0.2, 0.6, 1.3, 1.3, 0.6, 0.55, 0.6, 0.05, 0.9, 1.3);
    if (has(n, "executioner"))                                    return new Technique("executioner: a cut only, the point is rounded", 0.8, 1.2, 0.3, 0.8, 0.95, 0.8, 1.2, 1.1, 1.15, 1.2, 0.05, 0.9);
    if (has(n, "thrusting sword"))                                return new Technique("thrusting sword: made for the point", 1.0, 2.0, 0.25, 0.6, 1.1, 1.1, 0.9, 0.9, 0.95, 0.5, 1.25, 1.3);
    //                       style           acc  burst lo   hi   vmax wrist rec  strk pow  cut  thr  lunge
    if (has(n, "tanto", "tantō", "dirk", "dagger", "stiletto", "main-gauche", "rondel", "bollock", "misericorde", "kris", "kard", "khanjar") || f.equals("dagger"))
                                                                  return new Technique("knife: quick, short, light",  1.3, 2.0, 0.2, 0.6, 1.3, 1.3, 0.6, 0.55, 0.6, 0.8, 1.0, 1.3);
    if (has(n, "katana", "tachi", "wakizashi", "odachi", "ōdachi", "nodachi"))
      return w.lenM > 1.35 ? new Technique("odachi: a great Japanese blade, swung up to speed then released", 0.55, 2.5, 0.3, 0.8, 1.0, 0.8, 1.35, 1.25, 1.2, 1.1, 0.8, 0.9)
                           : new Technique("iai: slow and exact in quiet, instant in the cut",           0.6, 5.0, 0.25, 0.6, 1.15, 1.0, 1.1, 1.0, 1.0, 1.1, 0.9, 1.0);
    if (f.equals("rapier") || has(n, "rapier", "smallsword", "small sword", "estoc", "epee", "épée", "foil", "colichemarde", "tuck"))
                                                                  return new Technique("point: quick on the line, weak in the cut", 1.0, 3.0, 0.2, 0.5, 1.1, 1.2, 0.8, 0.8, 0.8, 0.6, 1.25, 1.5);
    if (f.equals("twohand") && w.lenM >= 1.45 || has(n, "zweihander", "montante", "doppelhander", "doppelhänder", "claymore", "flamberge", "spadone"))
                                                                  return new Technique("great sword: heavy, swung up to speed, hard to stop", 0.45, 0.3, 0.4, 1.0, 0.85, 0.7, 1.4, 1.3, 1.2, 1.1, 0.9, 0.8);
    if (f.equals("twohand") || has(n, "longsword", "bastard", "hand-and-a-half"))
                                                                  return new Technique("longsword: flowing, one cut leads into the next", 0.9, 1.5, 0.3, 0.8, 1.0, 1.0, 0.95, 1.0, 1.0, 1.0, 1.0, 1.0);
    if (f.equals("blunt") && w.hands == 1 && w.lenM <= 1.1)
                                                                  return new Technique("mace: the head carries the blow; swung, not thrust, and slow to turn back", 0.65, 0.6, 0.4, 1.0, 0.95, 0.9, 1.15, 0.9, 1.2, 1.0, 0.1, 0.7);
    if (f.equals("blunt")) return new Technique("heavy blunt: weight behind the blow, slow to start and to stop", 0.5, 0.5, 0.4, 1.0, 0.9, 0.8, 1.3, 0.9, 1.35, 1.0, 0.1, 0.6);
    if (f.equals("polearm") || f.equals("axe")) return new Technique("pole: long levers, thrust and sweep", 0.55, 0.6, 0.4, 1.0, 0.85, 0.7, 1.3, 1.2, 1.15, 0.9, 1.2, 1.0);
    if (has(n, "shamshir", "talwar", "scimitar", "kilij", "yataghan", "pulwar")) return new Technique("draw cut: a slicing curve", 0.9, 2.0, 0.25, 0.7, 1.1, 1.1, 1.0, 1.0, 0.95, 1.2, 0.8, 1.0);
    return new Technique("sabre: a cut from the arm", 0.9, 2.0, 0.25, 0.7, 1.05, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
  }
}
