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
    /** what it met inside: ribs on the path (cut blows scrape several), the type of the last bone (1 rib, 2 skull, 3 long bone, 4 vertebra), a bone cracked or cut, the spine cut, a point that slid off a rib */
    public int ribs, boneType; public boolean fracture, spine, glance;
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
    // ---- the bones inside, as they would be seen from the side: what the blade meets on its way in (depth as a fraction of the thickness, energy to get past)
    double axisCm = Math.max(1, ul / Math.max(1e-6, pxm()) * 100), tw = thrust ? (fam.equals("dagger") ? 1.0 : fam.equals("rapier") ? 0.8 : fam.equals("sabre") ? 1.2 : 1.5) : 0;      // tip width, cm
    double[] of = new double[3], oj = new double[3]; int[] ot = new int[3]; int n = 0;      // obstacles in order: type 1 rib, 2 skull, 3 long bone, 4 vertebra
    if (bone == 1) {
      double hc = contactT * axisCm;      // cm down the trunk from the neck
      if (hc > 2 && hc < 0.62 * axisCm) { double ph = ((hc - 2) % 3.0 + 3.0) % 3.0, rib = 1.2, edge = Math.min(ph, 3.0 - ph);      // ribs: a band 1.2 cm thick every 3 cm of the chest
        boolean onRib = thrust ? ph < rib + 0.5 * tw : true; if (onRib) { h.ribs = thrust ? 1 : 3; h.glance = thrust && ph > 0.6 * rib && ph < rib + 0.5 * tw; of[n] = 0.30; oj[n] = thrust ? 14 : 5 * 3; ot[n++] = 1; } }
      double dh = ((hc % 4.5) + 4.5) % 4.5; of[n] = 0.82; oj[n] = dh < 1.1 ? 12 : 45; ot[n++] = 4;      // the spine at the back: a vertebra every 4.5 cm with a softer disc between
    } else if (bone == 0) { of[n] = 0.10; oj[n] = 42; ot[n++] = 2; h.glance = hash(contactT * 7) < 0.3;
    } else if (offAxisPx < 0.45 * rPx) { of[n] = 0.5; oj[n] = 32; ot[n++] = 3; }
    double rem = E - skin; if (rem <= 0) { h.bounced = true; h.dmgF = 0.15; h.knockF = 1; h.spentJ = E; return h; }
    double depth = 0, f0 = 0; boolean done = false;
    for (int i = 0; i < n && !done; i++) {
      double d = (of[i] - f0) * h.thickCm, need = d * soft; if (rem < need) { depth += rem / soft; rem = 0; done = true; break; }
      rem -= need; depth += d; f0 = of[i];
      if (ot[i] == 1 && h.glance && rem < oj[i]) { rem -= 3; h.glance = true; ot[i] = 0; continue; }      // the point slides off the rib into the gap and goes on
      if (rem < oj[i]) { h.boneStop = true; h.boneType = ot[i]; if (rem > 0.6 * oj[i]) h.fracture = true; done = true; break; }
      rem -= oj[i]; h.boneType = ot[i]; if (ot[i] == 1 || ot[i] == 3) h.fracture = true; if (ot[i] == 4 && oj[i] > 20) h.spine = true; if (ot[i] == 2) h.fracture = true; }
    if (!done) { double d = (1 - f0) * h.thickCm, need = d * soft; if (rem >= need) { depth += d; h.through = true; } else depth += rem / soft; }
    h.depthCm = depth; h.pen = Math.min(1, depth / h.thickCm); h.spentJ = E - Math.max(0, rem); finish(h, bone, thrust, fam); return h; }
  static double pxm() { return Nav.CREW_PX / 1.65; }
  static double hash(double t) { double s = Math.sin(t * 91.7 + 3.1) * 43758.5453; return s - Math.floor(s); }
  static void finish(Hit h, int bone, boolean thrust, String fam) {
    boolean vital = bone <= 1;
    h.dmgF = (vital ? 0.25 + 0.95 * h.pen + (h.through ? 0.25 : 0) : 0.35 + 0.65 * h.pen + (h.through ? 0.2 : 0)) * (h.boneStop ? 0.85 : 1) * (h.spine ? 1.7 : 1) * (h.fracture && !vital ? 1.15 : 1);
    h.stuck = thrust ? (h.through ? 0.10 : 0.12 + 0.5 * h.pen) : 0.05 * h.pen;       // a point in the body has to be pulled out again
    h.knockF = h.through ? 0.7 : 1 - 0.6 * (thrust ? h.pen : 0.2 * h.pen); }
}
