import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class YardDbg { public static void main(String[] a) throws Exception {
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  for (JsonValue sj = r.get("ships").child; sj != null; sj = sj.next) {
    Map<String,Object> d = Js.O(Js.parse(sj.get("design").toJson(JsonWriter.OutputType.json))); Design td = Design.parse(Js.str(d)); Dsg.Problems p = Dsg.problems(d, td);
    System.out.println(sj.getString("name") + " empty=" + p.empty + " disc=" + p.disconnected + " overlap=" + p.overlap + " folded=" + p.folded + " " + p.foldWhy + " blocks=" + td.blocks.size());
  } } }
