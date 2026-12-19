package cp;

import java.util.ArrayList;

/** What one mast flies: the colours on the cloth, how high they are hoisted, how torn the cloth is, and whether it was shot away. The cloth itself is worked out by {@link FlagCloth}. */
public final class Flag {
  /** col: not yet set, no colours, the white flag (truce, surrender); 0..6 are the powers of {@link Factions} */
  public static final int UNSET = -3, NONE = -1, WHITE = 7;
  public int col = UNSET;
  /** 0 = at the foot of the mast, 1 = at the masthead */
  public double hoist = 1;
  /** 0 = whole cloth, 1 = shot to rags (and gone) */
  public double tear;
  /** the apparent wind along the ship (signed, the wind's own units): the flag streams downwind of it */
  public double app;
  public boolean gone, ensign = true;
  /** the cloth, simulated (made when the flag first flies); the count of changes to it (a hit, a tear) for the ship's drawing cache */
  public FlagSim sim; public int ver;
  public final long seed = (long) (Math.random() * 1e9);
  /** shot holes in cloth coordinates {u, v, radius in cloth heights} */
  public final ArrayList<double[]> holes = new ArrayList<>();
  public boolean shows() { return !gone && col >= 0 && hoist > 0.03; }
}
