import cp.*; import cp.app.*; import cp.draw.*;
/** AiAmmo : lists the guns for which the AI's default shot (ammo index 0) is refused by the gun */
public class AiAmmo {
  public static void main(String[] a) {
    Art.load("res/art"); int bad = 0;
    for (Data.Cannon c : Data.CANNONS) { if (c == null) continue; Data.Ammo am = Data.shotFor(c, Combat.aiAmmo(c)); if (!Data.accepts(c, am)) { bad++; System.out.println("REFUSED " + c.index + " " + c.name + " (default " + am.name + ")"); } }
    System.out.println("refused: " + bad);
  }
}
