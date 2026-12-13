package cp;

import java.util.*;

/** The ship's bell in use. A bell is an item the smiths make and the yard hangs where a sailor can reach its rope (Interior.bellWhy); here a sailor walks to it and pulls the rope, once per strike.
 *  What the bell is rung for (Pat): the strikes of the watch at each half hour (1..8, in pairs), a fog signal, the alarm (rapid ringing and then 1, 2 or 3 strikes for fore, midships or aft),
 *  the arrival of an officer or a guest, a sailor's funeral (8), the new year (16). Nothing here touches the simulation of a ship without a bell. */
public final class ShipBell {
  private ShipBell() {}
  /** the hour of the day (0..24) of the sea the squads sail in; set by the battle each frame (-1 = unknown) */
  public static double hour = -1;
  /** a run of strikes: when each one falls (seconds from the first pull) and how hard */
  public static final class Pat { public final double[] t, a; public final String name; public final boolean urgent; /** how long the moment may wait for a hand (seconds; 0 = the usual) */ public double patience; Pat(String name, double[] t, double[] a, boolean urgent) { this.name = name; this.t = t; this.a = a; this.urgent = urgent; } public int n() { return t.length; } }
  static double[] flat(int n, double v) { double[] r = new double[n]; Arrays.fill(r, v); return r; }
  static double[] seq(int n, double t0, double dt) { double[] r = new double[n]; for (int i = 0; i < n; i++) r[i] = t0 + dt * i; return r; }
  /** the watch: n strikes (1..8) in pairs, a pair 0.45 s apart and a breath between pairs: two, two, two and one for seven */
  public static Pat watch(int n) { n = Math.max(1, Math.min(8, n)); double[] t = new double[n]; for (int k = 0; k < n; k++) t[k] = 1.35 * (k / 2) + 0.45 * (k % 2); return new Pat("watch" + n, t, flat(n, 0.9), false); }
  public static Pat fog() { Pat p = new Pat("fog", seq(9, 0, 0.6), flat(9, 1), false); p.patience = 40; return p; }
  /** zone 1 = fore, 2 = midships, 3 = aft: a rapid ringing, a pause, then that many single strikes */
  public static Pat alarm(int zone) { zone = Math.max(1, Math.min(3, zone)); int rapid = 26; double[] t = new double[rapid + zone], a = new double[rapid + zone]; for (int i = 0; i < rapid; i++) { t[i] = 0.12 * i; a[i] = i % 2 == 0 ? 1 : 0.75; } for (int k = 0; k < zone; k++) { t[rapid + k] = 0.12 * rapid + 0.9 + 0.9 * k; a[rapid + k] = 1; } return new Pat("alarm" + zone, t, a, true); }
  public static Pat arrive() { return new Pat("arrive", seq(4, 0, 0.55), flat(4, 0.9), false); }
  public static Pat funeral() { Pat p = new Pat("funeral", seq(8, 0, 1.7), flat(8, 0.85), false); p.patience = 120; return p; }
  public static Pat newYear() { Pat p = new Pat("newyear", seq(16, 0, 0.45), flat(16, 0.9), false); p.patience = 60; return p; }
  /** how many strikes at a half hour x (0..24): 1 to 8 through each four-hour watch, 8 at its end; the dog watches (16:00-20:00) are two halves of two hours */
  public static int count(double x) { if (x >= 16.4 && x <= 18.1) return (int) Math.round((x - 16) * 2); if (x >= 18.4 && x <= 19.6) return (int) Math.round((x - 18) * 2); if (Math.abs(x - 20) < 0.01) return 8; double y = ((x - 0.25) % 4 + 4) % 4; return (int) Math.floor(y * 2) + 1; }

  static final class St { boolean mourn; double lastFuneral = -999, lastFog = -999; Pat handP; double handT; int handI, handBell; double lastHalf = -1; Pat want; double waitT; boolean wasAlarm; double[] last; Crew ringer; }
  static final WeakHashMap<Squad, St> STATE = new WeakHashMap<>();
  static St st(Squad sq, int n) { St s = STATE.get(sq); if (s == null) { s = new St(); STATE.put(sq, s); } if (s.last == null || s.last.length != n) { s.last = new double[n]; Arrays.fill(s.last, -1e9); } return s; }
  /** ask for a ringing (the player, an event): the nearest sailor who can will go and do it. Returns false if the ship has no bell. */
  public static boolean request(Squad sq, Pat p) { if (sq == null || sq.body == null || sq.body.idz == null || sq.body.idz.bells.isEmpty()) return false; St s = st(sq, sq.body.idz.bells.size()); s.want = p; s.waitT = 0; return true; }
  public static boolean has(Squad sq) { return sq != null && sq.body != null && sq.body.idz != null && !sq.body.idz.bells.isEmpty(); }

  /** the fog outside (0..1), set by the battle each frame */
  public static double fog = 0;
  /** a sailor of this ship has died: when the alarm is over the bell tolls for him (eight strokes) */
  public static void mourn(Squad sq) { if (has(sq)) st(sq, sq.body.idz.bells.size()).mourn = true; }
  /** the captain rings it himself if he stands under a bell's rope, otherwise the nearest sailor is sent (the quartermaster first). Returns true if it was by his own hand. */
  public static boolean ringByHand(Squad sq, Pat p) {
    if (!has(sq)) return false; Design dz = sq.body.idz; St s = st(sq, dz.bells.size()); Crew c = sq.captain;
    if (c != null && !c.dead() && c.mode == Crew.M_PLAYER && s.handP == null) for (int i = 0; i < dz.bells.size(); i++) { int node = standNode(sq, dz, dz.bells.get(i)); if (node < 0) continue; double[] q = sq.nav.nodes.get(node); if (Math.abs(c.x - q[0]) < 24 && Math.abs(c.y - q[1]) < 16) { s.handP = p; s.handT = 0; s.handI = 0; s.handBell = i; return true; } }
    request(sq, p); return false;
  }
  /** every frame of a squad's life (called from Squad.update) */
  static void duty(Squad sq, double dt) {
    Design dz = sq.body == null ? null : sq.body.idz; if (dz == null || dz.bells.isEmpty()) return; St s = st(sq, dz.bells.size());
    if (hour >= 0) { double half = Math.floor(hour * 2) / 2; if (s.lastHalf >= 0 && half != s.lastHalf) { double d = Math.abs(half - s.lastHalf); if ((d < 0.6 || d > 23.4) && !sq.alarm && s.want == null) { s.want = watch(count(half <= 0 ? 24 : half)); s.waitT = 0; if (half == 0 && Roster.R != null && ((int) Roster.R.day + 1) % 365 == 0) { s.want = newYear(); } } } s.lastHalf = half; }
    if (sq.alarm && !s.wasAlarm) { s.want = alarm(2); s.waitT = 0; } s.wasAlarm = sq.alarm;
    if (s.handP != null) { s.handT += dt; while (s.handI < s.handP.n() && s.handT >= s.handP.t[s.handI]) { struck(sq, s.handBell, s.handP.a[s.handI]); s.handI++; } if (s.handI >= s.handP.n()) s.handP = null; }
    if (!sq.alarm && s.want == null && fog > 0.55 && sq.t - s.lastFog > 45) { s.want = fog(); s.waitT = 0; s.lastFog = sq.t; }                                  // the fog signal while the mist is thick
    if (!sq.alarm && s.want == null && s.mourn && sq.t - s.lastFuneral > 90) { s.want = funeral(); s.waitT = 0; s.lastFuneral = sq.t; s.mourn = false; }       // the dead are tolled for when the fighting is over
    if (s.want == null) return; s.waitT += dt; if (s.waitT > (s.want.urgent ? 6 : s.want.patience > 0 ? s.want.patience : 25)) { s.want = null; return; }     // nobody could ring it in time: the moment is lost
    if (sq.alarm && !s.want.urgent) { s.want = null; return; }
    if (s.ringer != null && s.ringer.mode == Crew.M_COOK && "bell".equals(s.ringer.cookAt)) return; s.ringer = null;
    Crew best = null; double bd = 1e18; int bi = 0;
    for (int i = 0; i < dz.bells.size(); i++) { Design.Bell b = dz.bells.get(i); int node = standNode(sq, dz, b); if (node < 0 || !sq.nav.reach[node]) continue; double[] pu = cp.draw.BellDraw.pull(b);
      for (Crew c : sq.crew) { if (!c.canRing(s.want.urgent)) continue; int h = c.here(); if (h < 0 || sq.comp[h] != sq.comp[node]) continue;
        double rank = "quartermaster".equals(c.sailor == null ? null : c.sailor.job) ? -200 : c.sailor != null && ("mate".equals(c.sailor.job) || "bosun".equals(c.sailor.job)) ? -60 : 0, d = Math.abs(c.x - pu[0]) + 2 * Math.abs(c.y - pu[1]) + rank; if (d < bd) { bd = d; best = c; bi = i; } } }
    if (best == null) return; best.startBell(standNode(sq, dz, dz.bells.get(bi)), bi, s.want); s.ringer = best; s.want = null;
  }
  /** the floor node a sailor stands on to ring this bell: on the deck beneath it, under the rope */
  public static int standNode(Squad sq, Design dz, Design.Bell b) { double f = Interior.bellFloor(dz, b.x, b.y, b.type); if (Double.isNaN(f)) return -1; return sq.nav.nearestWithin(b.x, f, Nav.STEP + 2, 5); }
  /** strikes made so far (a test counter) */
  public static int strikes;
  /** a strike: the bell rocks and sounds, loudest near the camera */
  static void struck(Squad sq, int bell, double amp) {
    Design dz = sq.body.idz; if (bell >= dz.bells.size()) return; Design.Bell b = dz.bells.get(bell); St s = st(sq, dz.bells.size()); s.last[bell] = sq.t; strikes++;
    double[] w = sq.body.worldOf(b.x, b.y); double h = (Double) Smiths.BELLS[b.type][3], pitch = Math.pow(26 / h, 0.6); cp.audio.BattleAudio.bellAt(w[0], amp, pitch, b.type >= 4 ? "bell_voodoo" : "bell_strike");
  }
  /** how far each bell of this ship is rocking (radians): zero if it is still */
  public static double[] swing(Body b) {
    if (b == null || b.squad == null || b.idz == null || b.idz.bells.isEmpty()) return null; St s = STATE.get(b.squad); if (s == null || s.last == null || s.last.length != b.idz.bells.size()) return null;
    double[] r = new double[s.last.length]; for (int i = 0; i < r.length; i++) { double age = b.squad.t - s.last[i]; r[i] = age < 0 || age > 4 ? 0 : 0.16 * Math.exp(-age / 0.9) * Math.sin(age * 11); } return r;
  }
}
