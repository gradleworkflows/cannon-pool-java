package cp;

import java.util.*;

/** The jobs of a ship. A job is held by a sailor (a Roster.Sailor.job); the Mates have two places, every other job one.
 *  A job nobody does (vacant, or its holder is dead / not aboard / in the water) works WORSE than a job done by a green hand, and a skilled holder does it BETTER:
 *  quality q of a job runs 0 (nobody) ... 0.6 (a green sailor) ... 1 (a master); an effect is worst at q = 0, normal at q = 0.6 and best at q = 1. */
public final class Jobs {
  private Jobs() {}
  public static final int QM = 0, SM = 1, MATE = 2, BOSUN = 3, CARP = 4, GUN = 5, SURG = 6, PURSER = 7, COOK = 8, COOPER = 9, N = 10;
  public static final String[] ID = { "quartermaster", "sailing_master", "mate", "bosun", "carpenter", "gunner", "surgeon", "purser", "cook", "cooper" };
  public static final String[] NAME = { "Quartermaster", "Sailing Master", "Mate", "Boatswain", "Carpenter", "Master Gunner", "Surgeon", "Purser", "Cook", "Cooper" };
  public static final int[] SLOTS = { 1, 1, 2, 1, 1, 1, 1, 1, 1, 1 };
  public static final String[] ROLE = {
    "Represents the crew, settles disputes, keeps order, divides the plunder.",
    "Steers, reads the charts, plots the course.",
    "Officers who keep watch and oversee the deck and the rigging (two places).",
    "Keeps the rigging, the anchors and the sails.",
    "Keeps the hull watertight and mends the damage.",
    "Keeps the guns, the powder and the shot, and directs the artillery.",
    "Cares for the sick and the wounded.",
    "Issues the rations, the clothing and the supplies.",
    "Prepares and shares out the meals.",
    "Builds and keeps the barrels for water, meat and beer." };
  /** what each job does in the game, worst (nobody) -> normal -> best */
  public static final String[] EFFECT = {
    "Crew courage: nobody = -0.25 (they run sooner), a master +0.12. Later: the share of the plunder.",
    "Sail power (the ship's push): nobody x0.80, normal x1.00, master x1.10.",
    "How fast the crew wakes and mans the deck at the alarm: nobody x1.8 slower, master x0.7.",
    "Rigging kept in order: sail power nobody x0.90, master x1.05.",
    "Leaks: nobody lets the sea in x1.4 and seals nothing; a master x0.7 and plugs leaks as they come.",
    "Guns: reload time nobody x1.30, normal x1.00, master x0.85.",
    "Wounded sailors heal in the fight: nobody none, a master 1.2 hp per second.",
    "Rations: nobody wastes x1.25 of the food eaten, master x0.88.",
    "Meals: crew courage nobody -0.10, master +0.08; rations eaten nobody x1.10, master x0.94.",
    "Barrels: the food spoils nobody 2.0% a day, normal 0.8%, master 0.3%." };

  /** how well a job's holder stands hard labour (stamina): the carpenter, bosun and cooper work with their arms all day, the purser and the surgeon do not */
  public static final double[] ENDURANCE = { 0.95, 0.9, 1.0, 1.25, 1.3, 1.15, 0.9, 0.85, 1.05, 1.25 };
  public static double endurance(String job) { int i = index(job); return i < 0 ? 1.0 : ENDURANCE[i]; }
  public static int index(String id) { if (id != null) for (int i = 0; i < N; i++) if (ID[i].equals(id)) return i; return -1; }
  /** how well one sailor does a job: 0.6 for a green hand up to 1 for a master */
  public static double fit(Roster.Sailor s) { return 0.6 + 0.4 * (s == null ? 0 : s.skill()); }
  /** quality 0..1 of every job given who is at hand (aboard and able) */
  public static double[] quality(Collection<Roster.Sailor> present) {
    double[] sum = new double[N]; int[] cnt = new int[N];
    for (Roster.Sailor s : present) { int j = index(s.job); if (j < 0 || cnt[j] >= SLOTS[j]) continue; sum[j] += fit(s); cnt[j]++; }
    double[] q = new double[N]; for (int j = 0; j < N; j++) q[j] = sum[j] / SLOTS[j]; return q;
  }
  /** all ten jobs at the level of a green hand (an enemy ship, or a test) */
  public static double[] neutral() { double[] q = new double[N]; Arrays.fill(q, 0.6); return q; }
  /** worst at q = 0, normal at 0.6, best at 1 */
  public static double mult(double q, double worst, double best) { return q <= 0.6 ? worst + (1 - worst) * (q / 0.6) : 1 + (best - 1) * ((q - 0.6) / 0.4); }
  /** additive effect: worst at q = 0, 0 at 0.6, best at 1 */
  public static double add(double q, double worst, double best) { return q <= 0.6 ? worst * (1 - q / 0.6) : best * ((q - 0.6) / 0.4); }

  // ---- the effects, as numbers (q = the quality array of the ship)
  public static double courage(double[] q) { return add(q[QM], -0.25, 0.12) + add(q[COOK], -0.10, 0.08); }
  public static double sail(double[] q) { return mult(q[SM], 0.80, 1.10) * mult(q[BOSUN], 0.90, 1.05); }
  public static double wake(double[] q) { return mult(q[MATE], 1.8, 0.7); }                       // a multiplier of the waking delay: bigger = slower
  public static double inflow(double[] q) { return mult(q[CARP], 1.4, 0.7); }
  public static double plug(double[] q) { return Math.max(0, q[CARP]) * 0.012; }                // share of every leak sealed per second
  public static double reload(double[] q) { return mult(q[GUN], 1.30, 0.85); }
  public static double heal(double[] q) { return 1.2 * Math.max(0, (q[SURG] - 0.3) / 0.7); }   // hp per second: nobody none, a green hand 0.5, a master 1.2
  public static double waste(double[] q) { return mult(q[PURSER], 1.25, 0.88); }
  public static double meals(double[] q) { return mult(q[COOK], 1.10, 0.94); }
  public static double spoil(double[] q) { return q[COOPER] <= 0.6 ? 0.020 + (0.008 - 0.020) * (q[COOPER] / 0.6) : 0.008 + (0.003 - 0.008) * ((q[COOPER] - 0.6) / 0.4); }   // share of the food lost per day

  public static final String[] ABBR = { "Quarter", "Sailing M.", "Mate", "Bosun", "Carpenter", "Gunner", "Surgeon", "Purser", "Cook", "Cooper" };
  /** what the job does right now (q = its quality) */
  public static String now(int job, double q) {
    java.util.Locale L = java.util.Locale.ROOT; double[] a = new double[N]; java.util.Arrays.fill(a, 0.6); a[job] = q;
    switch (job) {
      case QM: return String.format(L, "crew courage %+.2f", add(q, -0.25, 0.12));
      case SM: return String.format(L, "sail power x%.2f", mult(q, 0.80, 1.10));
      case MATE: return String.format(L, "the crew mans the deck x%.2f as fast", 1 / mult(q, 1.8, 0.7));
      case BOSUN: return String.format(L, "sail power x%.2f", mult(q, 0.90, 1.05));
      case CARP: return String.format(L, "sea comes in x%.2f, leaks sealed %.1f%% a second", mult(q, 1.4, 0.7), plug(a) * 100);
      case GUN: return String.format(L, "guns reload x%.2f", mult(q, 1.30, 0.85));
      case SURG: return String.format(L, "wounded heal %.1f hp a second", heal(a));
      case PURSER: return String.format(L, "food and juice wasted x%.2f", mult(q, 1.25, 0.88));
      case COOK: return String.format(L, "courage %+.2f, rations eaten x%.2f", add(q, -0.10, 0.08), mult(q, 1.10, 0.94));
      default: return String.format(L, "food spoils %.1f%% a day", spoil(a) * 100);
    }
  }
  /** who holds a job (the sailors of a list, in the order of the list) */
  public static List<Roster.Sailor> holders(Collection<Roster.Sailor> from, int job) { ArrayList<Roster.Sailor> l = new ArrayList<>(); for (Roster.Sailor s : from) if (index(s.job) == job) l.add(s); return l; }
  /** give a job to a sailor; the one who held it last is relieved when the places are full */
  public static void assign(Roster R, Roster.Sailor s, int job) {
    s.job = job < 0 ? null : ID[job];
    if (job >= 0) { List<Roster.Sailor> h = holders(R.sailors, job); h.remove(s); while (h.size() >= SLOTS[job]) { h.remove(0).job = null; } }
    R.dirty = true;
  }
  /** the best-fitting sailor aboard (or ashore if nobody aboard is free) for every empty place, by skill, for the first game and the AUTO button */
  public static void autoAssign(Roster R) {
    ArrayList<Roster.Sailor> pool = new ArrayList<>(); for (Roster.Sailor s : R.sailors) if (s.aboard) pool.add(s);
    pool.sort((a, b) -> Double.compare(b.skill(), a.skill()));
    int[] order = { SM, GUN, CARP, SURG, QM, BOSUN, MATE, COOK, PURSER, COOPER };
    for (int j : order) for (int k = holders(R.sailors, j).size(); k < SLOTS[j]; k++) { Roster.Sailor pick = null; for (Roster.Sailor s : pool) if (s.job == null) { pick = s; break; } if (pick == null) break; pick.job = ID[j]; }
    R.dirty = true;
  }
}
