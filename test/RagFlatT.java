package cp;
/** a ragdoll dropped upright on the flat floor: how fast does it settle? */
public class RagFlatT {
  public static void main(String[] a) throws Exception {
    com.badlogic.gdx.utils.JsonReader x = null; cp.draw.Art.load("res/art");
    double[] J = new double[12]; String id = cp.draw.RagSprite.id(0, false); double[] dm = cp.draw.RagSprite.dims(id);
    Ragdoll rd = new Ragdoll(0, 1, J, 0, -20, Double.parseDouble(a[0]), -10, id, dm); FlatGround g = new FlatGround(0, -418, 418);
    for (int i = 0; i < 600; i++) { rd.step(1 / 60.0, 0, 980, g); if (i % 30 == 0) System.out.println(i + " px " + (int) rd.px() + " py " + (int) rd.py() + " v " + (int) rd.speed()); }
  }
}
