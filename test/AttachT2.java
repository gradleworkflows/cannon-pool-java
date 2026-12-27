import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class AttachT2 { public static void main(String[] a) throws Exception { Art.load("res/art");
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json)); Mast m = d.masts.get(2);
  Attach.Result q = Attach.analyze(m, Sails.mastShape(m, 1, 0, null, false)); System.out.println("as is: spars " + Arrays.toString(q.sparOk) + " sails " + Arrays.toString(q.sailOk));
  m.cs[0].sp.get(0)[0] = new double[] { 1.8, 0.3 }; m.cs[0].sp.get(0)[1] = new double[] { 2.6, 0.5 };       // the spar moved away from the mast
  q = Attach.analyze(m, Sails.mastShape(m, 1, 0, null, false)); System.out.println("spar moved off: spars " + Arrays.toString(q.sparOk) + " sails " + Arrays.toString(q.sailOk)); } }
