import cp.*; import com.badlogic.gdx.utils.*;
/** SailTexT: a sail's cloth texture chosen in the yard (stx) wins over the shape's choice and survives a copy */
public class SailTexT {
  public static void main(String[] a) {
    JsonValue j = new JsonReader().parse("{\"x\":0,\"y\":0,\"h\":200,\"rig\":\"square\",\"tiers\":2,\"stx\":[3,null]}"); Mast m = Mast.from(j); Mast c = m.copy();
    int t0 = Combat.sailTexIdx(m, 0), t1 = Combat.sailTexIdx(m, 1), tc = Combat.sailTexIdx(c, 0);
    System.out.println("chosen " + t0 + " (want 2), auto " + t1 + " (want 0), copy " + tc);
    System.out.println(t0 == 2 && t1 == 0 && tc == 2 ? "ok   cloth texture choice works" : "FAIL");
  }
}
