import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
public class GunFree { public static void main(String[] a) throws Exception {
  Design d = Design.from(new JsonReader().parse(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.orig.json")))).get("design"));
  int i = 0; for (Design.Mount m : d.mounts) { i++; if (m.band != Design.NOBAND) continue; System.out.println(i + " x=" + m.x + " y=" + (int) m.y + " free(y-6)=" + d.inFree(m.x, m.y - 6) + " (y-1)=" + d.inFree(m.x, m.y - 1) + " (y+3)=" + d.inFree(m.x, m.y + 3)); }
}}
