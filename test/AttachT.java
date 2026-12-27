import cp.draw.*; import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class AttachT { public static void main(String[] a) throws Exception { Art.load("res/art");
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); int si = 0;
  for (JsonValue sj = r.get("ships").child; sj != null; sj = sj.next, si++) { Design d = Design.parse(sj.get("design").toJson(JsonWriter.OutputType.json)); for (int j = 0; j < d.masts.size(); j++) { Mast m = d.masts.get(j); if (Sails.isRopeSail(m) || Sails.isFixed(m)) continue; Sails.Shape s = Sails.mastShape(m, 1, 0, null, false); Attach.Result q = Attach.analyze(m, s);
    System.out.println("ship " + si + " mast " + j + " " + m.rig + " spars " + Arrays.toString(q.sparOk) + " sails held " + Arrays.toString(q.sailHeld)); } } } }
