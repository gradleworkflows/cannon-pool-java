package cp.yard;
import cp.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** MkCrewShip out.json [ship index] : a gallery file of one starter ship with bunks and stairs placed by Quarters.auto (for the crew tests) */
public class MkCrewShip { public static void main(String[] a) throws Exception { Art.load("res/art");
  com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  Map<String, Object> d = Js.O(Js.parse(r.get("ships").get(a.length > 1 ? Integer.parseInt(a[1]) : 0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(d);
  Map<String, Object> s = new LinkedHashMap<>(); s.put("name", "crew test"); s.put("design", d); s.put("saved", 0.0); Map<String, Object> g = new LinkedHashMap<>(); g.put("cannonPoolGallery", 1.0); g.put("ships", new ArrayList<Object>(Arrays.asList(s)));
  Files.write(Paths.get(a[0]), Js.str(g).getBytes("UTF-8")); System.out.println("beds " + Js.L(d.get("beds")).size() + " stairs " + Js.L(d.get("stairs")).size()); } }
