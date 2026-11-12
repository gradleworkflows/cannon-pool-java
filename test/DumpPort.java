import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import java.nio.file.*;
/** dumps what the stand-alone port editor needs: the ground heights, the pier and the baked town as a port-layout-1 file.  DumpPort outDir */
public class DumpPort {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open("aurelia"); ps.layout = null;
    PortGen g = ps.gen; StringBuilder sb = new StringBuilder("{\"step\":" + PortGen.STEP + ",\"pierH\":" + PortGen.PIER_H + ",\"dockX\":" + ps.def.dockX + ",\"dockLen\":" + ps.def.dockLen + ",\"leftShore\":" + g.leftShore + ",\"rightShore\":" + g.rightShore + ",\"h\":[");
    for (int i = 0; i < g.h.length; i++) sb.append(i > 0 ? "," : "").append(Math.round(g.h[i] * 10) / 10.0); sb.append("]}");
    Files.writeString(Paths.get(a[0], "port_data.json"), sb.toString()); Files.writeString(Paths.get(a[0], "baked_layout.json"), PortLayout.bake(ps.def, g).toJson()); System.out.println("ok " + g.h.length);
  }
}
