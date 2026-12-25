package cp;

/**
 * A blade meets a body: how deep does it go? An energy balance instead of a fixed damage number.
 * The blade (and the arm behind it) carries kinetic energy; the skin takes a puncture or cutting energy, every cm of muscle takes
 * more, a rib or a long bone takes a lump of it. When the energy is spent the blade stops: a shallow cut, a stab that
 * stays in, or a blow that goes right through the limb or the body. Numbers are rough values of the cutting and
 * puncture work measured on soft tissue and bone (J and J per cm), good enough to grade a blow from a scratch to a skewer.
 */
public final class Tissue {
  public static final class Hit {
    /** how deep the blade went, the thickness it had to cross (cm), depth / thickness */
    public double depthCm, thickCm, pen;
    /** the blade went right through; it stopped on a bone; it did not even break the skin */
    public boolean through, boneStop, bounced;
    /** seconds the attacker needs to free his blade again */
    public double stuck;
    /** damage multiplier on the weapon's own figures (1 = an ordinary good blow) */
    public double dmgF;
    /** the foe is pinned on the blade: how much of the knock he would get remains */
    public double knockF = 1;
    public double energyJ, spentJ;
  }
  /** the game's blade speeds read lower than a real fencer's, so the energy is scaled up to give an ordinary good blow its usual damage */ public static final double TUNE_E = 1.6;
  /** thickness of each bone's part of the body seen from the side, cm (head, torso, upper arm, forearm, upper arm, forearm, thigh, shin, thigh, shin) */
  static final double[] TH = { 19, 24, 9, 7, 9, 7, 14, 10, 14, 10 };
  /** weapon mass in kg, from its family and length (no museum weights in the data) */
  public static double massKg(Weapon w) {
    double L = Math.max(0.3, w.lenM); switch (w.family == null ? "" : w.family) {
      case "dagger": return 0.25 + 0.5 * L;
      case "rapier": return 0.6 + 0.35 * L;
      case "sabre": return w.hands == 2 ? 1.6 + 0.7 * L : 0.7 + 0.45 * L;
      case "twohand": return 1.2 + 1.4 * L;
      case "polearm": return 1.1 + 0.55 * L;
      case "blunt": return 0.6 + 0.8 * L;
      default: return 0.8 + 0.5 * L; } }
  /**
   * @param thrust the blow is a thrust (the point goes in), else a cut (the edge draws through)
   * @param vMs the blade's speed along the blow, m/s
   * @param dirx,diry the direction of the blow
   * @param bone which bone of the body (0..9, see Wounds.BONE), ax..by its capsule, r its radius, and where the contact lies along it (0..1) and off its axis (px)
   */
  public static Hit blow(Weapon w, boolean thrust, double vMs, double dirx, double diry, int bone, double ax, double ay, double bx, double by, double contactT, double offAxisPx, double rPx, double quality) {
    Hit h = new Hit(); String fam = w.family == null ? "" : w.family; double m = massKg(w), v = Math.max(0, Math.min(12, vMs));
    double mEff = thrust ? m + 1.8 : 0.55 * m + 0.9;                       // a thrust has the arm and the body behind it, a cut the arm only
    double eff = thrust ? (fam.equals("dagger") || fam.equals("rapier") ? 0.92 : fam.equals("polearm") ? 0.88 : 0.78)
                        : (fam.equals("sabre") || fam.equals("twohand") ? 0.88 : fam.equals("polearm") ? 0.6 : fam.equals("dagger") || fam.equals("rapier") ? 0.35 : 0.7);      // the edge of a rapier or a dagger cuts badly; a sabre does not thrust as well as a rapier
    double E = TUNE_E * 0.5 * mEff * v * v * eff * Math.max(0.2, Math.min(1.3, quality)); h.energyJ = E;
    double skin = thrust ? 2.0 : 3.0, soft = thrust ? (fam.equals("dagger") || fam.equals("rapier") ? 0.7 : 1.0) : 1.1;   // J, and J per cm of muscle
    double ux = bx - ax, uy = by - ay, ul = Math.hypot(ux, uy), dl = Math.hypot(dirx, diry); double sin = ul < 1e-6 || dl < 1e-6 ? 1 : Math.abs(ux * diry - uy * dirx) / (ul * dl);
    double base = TH[Math.max(0, Math.min(9, bone))]; h.thickCm = Math.min(base * 2.2, base / Math.max(0.4, sin));      // a blow that runs along a limb has far more to go through
    double boneJ = bone == 0 ? 42 : bone == 1 ? 14 : 32; boolean hasBone = bone == 0 || (bone == 1 ? hash(contactT) < 0.42 : offAxisPx < 0.45 * rPx);   // the skull; a rib (the blade may slip between them); a long bone, when the blow is on its axis
    double rem = E - skin; if (rem <= 0) { h.bounced = true; h.dmgF = 0.15; h.knockF = 1; h.spentJ = E; return h; }
    double d1 = 0.45 * h.thickCm, need1 = d1 * soft, depth;
    if (rem < need1) { depth = rem / soft; }
    else { rem -= need1; depth = d1;
      if (hasBone) { if (rem < boneJ) { h.boneStop = true; h.pen = depth / h.thickCm; h.depthCm = depth; finish(h, bone, thrust, fam); return h; } rem -= boneJ; }
      double d2 = h.thickCm - depth, need2 = d2 * soft; if (rem >= need2) { depth = h.thickCm; h.through = true; } else depth += rem / soft; }
    h.depthCm = depth; h.pen = Math.min(1, depth / h.thickCm); h.spentJ = E - Math.max(0, rem); finish(h, bone, thrust, fam); return h; }
  static double hash(double t) { double s = Math.sin(t * 91.7 + 3.1) * 43758.5453; return s - Math.floor(s); }
  static void finish(Hit h, int bone, boolean thrust, String fam) {
    boolean vital = bone <= 1;
    h.dmgF = (vital ? 0.25 + 0.95 * h.pen + (h.through ? 0.25 : 0) : 0.35 + 0.65 * h.pen + (h.through ? 0.2 : 0)) * (h.boneStop ? 0.85 : 1);
    h.stuck = thrust ? (h.through ? 0.10 : 0.12 + 0.5 * h.pen) : 0.05 * h.pen;       // a point in the body has to be pulled out again
    h.knockF = h.through ? 0.7 : 1 - 0.6 * (thrust ? h.pen : 0.2 * h.pen); }
}
