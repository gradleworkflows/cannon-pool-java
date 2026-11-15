package cp;

import cp.Data.*;

/** Serving the guns: what a shot weighs, how many sailors it takes to load a gun with it and to haul it from the storage room, and how many a rack holds.
 *  Shot mass (kg): round shot  6 * cal^3  (a culverin, cal 1.0, throws ~6 kg = 13 lb; a bombard, cal 1.9, ~41 kg), heavy shot x1.5, chain x0.9, bar x0.8, powder keg 25 kg; the great shells have their own
 *  masses (below). Loading a gun: 1 sailor up to 12 kg, 2 up to 30 kg, 3 up to 80 kg, 4 above. Hauling a shot (from storage, up the stairs, or to the gun): one sailor carries up to 25 kg
 *  (two shot at once for the light ones), a team of ceil(kg / 30) (at most 8, with poles and a sling) hauls anything heavier. A rack holds 10 slots: a shot up to 12 kg takes 1 slot, up to 30 kg
 *  takes 2 slots, heavier ones do not fit a rack and wait on the floor. */
public final class GunCrew {
  private GunCrew() {}
  /** the kinds of shot a rack can hold, with the name of their picture */
  public static final class Kind { public final String id, obj; Kind(String id, String obj) { this.id = id; this.obj = obj; } }
  public static final Kind[] KINDS = { new Kind("round", "BallRound"), new Kind("heavy", "BallHeavy"), new Kind("chain", "BallChain"), new Kind("keg", "BallBarrel"), new Kind("bar", "BallBar"),
    new Kind("shell", "BallShell"), new Kind("rodman", "BallRodman"), new Kind("jaivana", "BallJaivana"), new Kind("mallet", "BallMallet") };
  public static final double LIGHT = 12, MID = 30, HEAVY = 80, CARRY = 25, TEAM_EACH = 30; public static final int MAX_TEAM = 8, RACK_SLOTS = 10;
  public static double shotKg(Cannon ct, Ammo am) {
    if (am == Data.SHELL_MALLET) return 400; if (am == Data.SHELL_RODMAN) return 250; if (am == Data.SHELL_JAIVANA) return 160; if (am == Data.SHELL_MORTAR) return 90; if (am == Data.SHELL_CARCASS) return 40;
    if (am == Data.AMMO_BAR) return 0.8 * 6 * Math.pow(ct.cal, 3); double k = 6 * Math.pow(ct.cal, 3);
    if (am.name.startsWith("Heavy")) return 1.5 * k; if (am.name.startsWith("Chain")) return 0.9 * k; if (am.name.startsWith("Powder")) return 25; return k;
  }
  /** sailors needed at the gun to load and run it out with a shot of this mass */
  public static int serveCrew(double kg) { return kg <= LIGHT ? 1 : kg <= MID ? 2 : kg <= HEAVY ? 3 : 4; }
  /** sailors needed to haul one such shot */
  public static int haulTeam(double kg) { return kg <= CARRY ? 1 : Math.min(MAX_TEAM, (int) Math.ceil(kg / TEAM_EACH)); }
  /** how many shot one sailor carries in one trip (the light ones in pairs) */
  public static int perTrip(double kg) { return kg <= 6 ? 2 : kg <= CARRY ? 1 : 1; }
  /** rack slots one shot takes (0 = does not fit a rack) */
  public static int slotsFor(double kg) { return kg <= LIGHT ? 1 : kg <= MID ? 2 : 0; }
  /** how many shot of this mass a rack holds */
  public static int rackHolds(double kg) { int s = slotsFor(kg); return s == 0 ? 0 : RACK_SLOTS / s; }
  public static int kindOf(Ammo am) { if (am == Data.SHELL_MALLET) return 8; if (am == Data.SHELL_RODMAN) return 6; if (am == Data.SHELL_JAIVANA) return 7; if (am == Data.SHELL_MORTAR || am == Data.SHELL_CARCASS) return 5; if (am == Data.AMMO_BAR) return 4;
    if (am.name.startsWith("Heavy")) return 1; if (am.name.startsWith("Chain")) return 2; if (am.name.startsWith("Powder")) return 3; return 0; }
}
