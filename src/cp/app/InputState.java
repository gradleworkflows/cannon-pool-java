package cp.app;

/** What the player is doing this frame, in the game's own 1280 x 720 screen units (the platform layer fills it in). */
public final class InputState {
  public boolean up, down, run, helm;      // the captain: climb / down, run, take or leave the helm (held; the battle finds the edge)
  public boolean walkL, walkR, jump, use;             // the captain on foot
  public final boolean[] atk = new boolean[6];   // attack keys pressed this frame (Q E R T F C by default)
  public boolean left, right, furl, anchor, salvage, bell, bellFog, battleKey, gunSel, flagKey, zoomIn, zoomOut, panL, panR, panU, panD, recentre;
  public int digit = -1;                 // 0..9 = ammo key 1-9, 0 held, -1 none (key 1 -> 0, ..., key 9 -> 8, key 0 -> 9)
  public boolean headL, headR;            // turn the compass heading (campaign at sea): , and .
  public boolean mouse, mid, rmouse;             // left button / touch held, middle button held
  public boolean fight, grip; public boolean warp; public double warpX, warpY;   // fight mode key (pressed this frame); the battle asks for the real cursor to be put back inside the hand's reach
  public double cx, cy;                  // cursor (virtual screen px)
  public double wheel;                   // wheel delta since the last frame (browser units: ~100 per notch)
  public boolean restart, hideGui;                // R
}
