import cp.yard.*; import java.util.*; import java.nio.file.*;
public class ValT { public static void main(String[] a) throws Exception {
  String t = new String(Files.readAllBytes(Paths.get(a[0]))); Map<String,Object> o = Js.O(Js.parse(t)); Map<String,Object> d = Js.O(o.get("design"));
  for (int i = 0; i < cp.Data.CANNONS.length && i < 12; i++) System.out.print(i + ":" + (cp.Data.CANNONS[i] == null ? "NULL" : "ok") + " "); System.out.println();
  for (String k : new String[]{"blocks","mounts"}) System.out.println(k + " " + (d.get(k) instanceof List));
  Map<String,Object> e = new LinkedHashMap<>(d); e.put("batts", null); System.out.println("no batts valid=" + Dsg.validDesign(e));
  e = new LinkedHashMap<>(d); e.put("mounts", new ArrayList<>()); System.out.println("no mounts valid=" + Dsg.validDesign(e));
}}
