package cp;

import java.util.*;

/** The surgeon at work. A wounded sailor is taken to the cockpit (the room of type "cockpit"), a theatre curtain closes over the room, and the surgeon treats him there.
 *  A bad wound (under 40% health) needs an aid crate: the surgeon walks to the surgeon's room (type "surgeon"), lifts a crate and drags it into the cockpit, all behind the closed curtain.
 *  When he has finished the curtain opens and the patient goes back to his place. One patient at a time per ship. Without a cockpit or a surgeon the old passive healing (Jobs.heal) goes on. */
public final class Surgery {
  public static final double LIGHT = 0.75, BAD = 0.4, STAY = 20;
  final Squad sq; public Crew doc, pat; public int phase = -1, cockN = -1, patN = -1, medN = -1; public double t, curtain; public boolean opening; public boolean crate; public static int cured, crates;
  public Surgery(Squad sq) { this.sq = sq; }
  public boolean noMeds;                                       // the cabinet was empty: a bad wound heals slowly
  public Design.Room cockRoom;   // the cockpit of the operation going on (a ship may have several)
  /** every room of that type in this layer */
  public ArrayList<Design.Room> rooms(String type) { ArrayList<Design.Room> l = new ArrayList<>(); Design d = sq.dz(); if (d != null) for (Design.Room r : d.rooms) if (type.equals(r.type)) l.add(r); return l; }
  /** how far the cockpit is for that man (same layer: the walk; other layers: a long way more for each layer between) */
  double cost(Crew c, Design.Room r) { ArrayList<Integer> in = nodesIn(r); if (in.isEmpty() || !can(c, in.get(in.size() / 2))) return 1e18; double[] p = sq.nav.nodes.get(in.get(in.size() / 2)); return Math.abs(c.x - p[0]) + 2 * Math.abs(c.y - p[1]) + 600.0 * Math.abs(c.layerNo() - sq.layerNo); }
  public Design.Room room(String type) { Design d = sq.dz(); if (d == null) return null; for (Design.Room r : d.rooms) if (type.equals(r.type)) return r; return null; }
  boolean hasDoc() { for (Crew c : sq.mainSq().crew) if (!c.dead() && c.sailor != null && "surgeon".equals(c.sailor.job)) return true; return false; }
  /** does the surgeon replace the passive healing on this ship? */
  public boolean on() { if (!hasDoc()) return false; if (sq.layers == null) return room("cockpit") != null; for (Squad q : sq.layers) if (q != null && q.surgery.room("cockpit") != null) return true; return false; }
  /** can this man walk to that node of this layer (his own layer's walk network, or through the layer doors)? */
  boolean can(Crew c, int node) { int h = c.here(); if (h < 0 || node < 0) return false; if (sq.layers == null || c.sq == sq) return sq.comp[h] == sq.comp[node]; return sq.net.route(c.layerNo(), h, sq.layerNo, node) != null; }
  public boolean busy() { return phase >= 0; }
  /** is an operation going on in that very room (in any layer)? */
  boolean busyRoom(Design.Room r) { return phase >= 0 && cockRoom == r; }
  /** the walkable spots inside a room, left to right */
  ArrayList<Integer> nodesIn(Design.Room r) {
    ArrayList<Integer> l = new ArrayList<>(); for (int i = 0; i < sq.nav.nodes.size(); i++) { if (!sq.nav.reach[i]) continue; double[] p = sq.nav.nodes.get(i); if (p[2] == Nav.K_STAIR) continue; if (r.contains(p[0], p[1] - 8)) l.add(i); }
    l.sort(Comparator.comparingDouble(i -> sq.nav.nodes.get(i)[0])); return l;
  }
  boolean free(Crew c) { return !c.dead() && c.job == null && (c.mode == Crew.M_STAND || c.mode == Crew.M_WATCH) && !c.away() && c.foes().isEmpty() && c.cookAt.isEmpty(); }
  public void update(double dt) {
    double goal = phase >= 1 && phase <= 4 ? 1 : 0, st = cp.draw.AnimCfg.curtain().speed * dt; if (curtain < goal) opening = false; else if (curtain > goal) opening = true; curtain = curtain < goal ? Math.min(goal, curtain + st) : Math.max(goal, curtain - st);
    if (phase < 0) { t -= dt; if (t > 0) return; t = 1; begin(); return; }
    if (doc == null || pat == null || doc.dead() || pat.dead() || doc.mode != Crew.M_CARE || pat.mode != Crew.M_CARE || !pat.foes().isEmpty()) { abort(); return; }
    boolean there = !doc.moving() && !pat.moving() && doc.xr == null && pat.xr == null && doc.sq == sq && pat.sq == sq; World S = World.S; double sk = doc.sailor != null ? doc.sailor.skill() : 0.3;
    switch (phase) {
      case 0: if (there) { phase = 1; t = 0; } break;
      case 1: { pat.hp = Math.min(pat.maxHp, pat.hp + (1.2 + 2.0 * sk) * dt); double r = pat.hp / pat.maxHp;
        if (r >= 0.95) { phase = 5; t = 0; cured++; } else if (r < BAD && curtain > 0.95 && !crate && medN >= 0) { phase = 2; t = 0; doc.goTo(medN); }; break; }
      case 2: if (!doc.moving()) { t += dt; if (t > 1.6) { if (sq.stores.has(Stores.MED) && !sq.stores.takeMed()) { noMeds = true; crate = true; phase = 4; t = 0; break; } crate = true; doc.carryOn(100); doc.goTo(cockN); phase = 3; t = 0; crates++; } } break;
      case 3: if (!doc.moving()) { t += dt; if (t > 1.0) { crate = true; doc.carry = false; doc.carryKind = -1; phase = 4; t = 0; } } break;
      case 4: pat.hp = Math.min(pat.maxHp, pat.hp + (noMeds ? 1.2 + 2.0 * sk : 3.0 + 4.0 * sk) * dt); if (pat.hp >= 0.97 * pat.maxHp) { phase = 5; t = 0; cured++; } break;
      case 5: t += dt; if (t > 1.4) { doc.endCare(); pat.endCare(); doc = pat = null; phase = -1; crate = false; t = 2; } break;   // the curtain opens; the sailor goes back
    }
  }
  void abort() { if (doc != null) doc.endCare(); if (pat != null) pat.endCare(); doc = pat = null; phase = -1; crate = false; t = 1; }
  /** a spot of the cockpit not taken by somebody who stands there (a cured man or the surgeon): the nearest free one to the surgeon's */
  int freeSpot(ArrayList<Integer> in, int near, Crew self, Crew doc) {
    double[] np = sq.nav.nodes.get(near); int best = in.get(in.size() - 1); double bd = 1e18;
    for (int n : in) { double[] q = sq.nav.nodes.get(n); boolean taken = false; for (Crew c : sq.crew) if (c.sq == sq && c != self && c != doc && c.stay > 0 && Math.abs(c.x - q[0]) < 14 && Math.abs(c.y - q[1]) < 10) taken = true;
      if (Math.abs(q[0] - np[0]) < 14) taken = true; if (taken) continue; double d = Math.abs(q[0] - np[0]); if (d < bd) { bd = d; best = n; } }
    return best;
  }
  void begin() {
    if (rooms("cockpit").isEmpty() || !hasDoc()) return;
    Crew d = null; for (Crew c : sq.mainSq().crew) if (c.sailor != null && "surgeon".equals(c.sailor.job) && free(c)) { d = c; break; } if (d == null) return;
    Design.Room cp = null; double bc = 1e18; for (Squad q : sq.layers == null ? new Squad[] { sq } : sq.layers) { if (q == null) continue; for (Design.Room r : q.surgery.rooms("cockpit")) { if (q.surgery.busyRoom(r)) continue; double c = q.surgery.cost(d, r); if (c < bc) { bc = c; cp = r; if (q.surgery != this) bc = c; } } }
    if (cp == null) return; boolean mine = false; for (Design.Room r : rooms("cockpit")) if (r == cp) mine = true; if (!mine) return;       // the nearest cockpit that is free: if it is in another layer, that layer's surgery starts it
    ArrayList<Integer> in = nodesIn(cp); if (in.isEmpty()) return;
    Crew p = null; double worst = LIGHT; for (Crew c : sq.mainSq().crew) { if (c == d || !free(c) || c.inWater) continue; double r = c.hp / c.maxHp; if (r < worst && can(c, in.get(0))) { worst = r; p = c; } }
    if (p == null) return;
    cockN = in.get(Math.min(in.size() - 1, in.size() / 3)); patN = freeSpot(in, cockN, p, d);
    cockRoom = cp; Design.Room mr = null; double md = 1e18; for (Design.Room r : rooms("surgeon")) { double dd = Math.abs((r.x0 + r.x1) / 2 - (cp.x0 + cp.x1) / 2) + 2 * Math.abs(r.y1 - cp.y1); if (dd < md) { md = dd; mr = r; } } medN = -1; if (mr != null) { ArrayList<Integer> mn = nodesIn(mr); if (!mn.isEmpty() && sq.comp[mn.get(0)] == sq.comp[in.get(0)]) medN = mn.get(mn.size() / 2); }
    noMeds = false; doc = d; pat = p; d.startCare(this, cockN, 1); p.startCare(this, patN, 0); phase = 0; t = 0; crate = false;
  }
}
