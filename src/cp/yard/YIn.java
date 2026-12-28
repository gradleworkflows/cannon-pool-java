package cp.yard;

import java.util.*;

/** What the shipyard needs from the keyboard and mouse each frame (filled by the application; virtual 1280 x 720 screen units). */
public final class YIn {
  public double mx, my, wheel;
  public boolean rpressed, down, pressed, released, mid, shift, ctrl, alt, space, left, right, up, downKey;
  /** keys that went down this frame: an upper-case letter, 8 backspace, 127 delete, 27 escape, 10 enter */
  public final HashSet<Integer> edge = new HashSet<>();
  /** characters typed this frame (for text fields) */
  public final StringBuilder typed = new StringBuilder();
  public boolean textFocus;               // set by Yui while a text field has the keyboard: the shortcuts stay quiet
  public boolean key(char c) { return !textFocus && edge.contains((int) c); }
  public void endFrame() { edge.clear(); typed.setLength(0); pressed = false; rpressed = false; released = false; wheel = 0; }
}
