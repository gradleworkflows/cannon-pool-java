import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import cp.port.*; import java.nio.file.*; import java.util.*;
/** can the captain get everywhere he can stand, and back? The walking rules (old per-frame rule vs the new slope rule) applied between neighbouring 6 px columns of every layer, for a walking / running speed at several frame rates. PortNavT port [fps...] */
public class PortNavT {
  static final int B = 6;
  public static void main(String[] a) throws Exception { Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen();
    com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m));
    ps.open(a[0]); Island I = ps.isl; int L = I.L, hz = I.hz; double x0 = ps.minX(), x1 = ps.maxX(); int nb = (int) ((x1 - x0) / B) + 1, N = L * nb;
    boolean[][] land = new boolean[L][nb]; int allLand = 0; for (int z = 0; z < L; z++) for (int i = 0; i < nb; i++) { land[z][i] = z == hz || I.walk(x0 + i * B, z) >= 2; if (land[z][i]) allLand++; }
    int start = hz * nb + Math.max(0, Math.min(nb - 1, (int) Math.round((ps.capX - x0) / B)));
    System.out.println(a[0] + ": " + L + " layers (harbour " + hz + "), " + nb + " columns, " + allLand + " land cells");
    double[] fpsList = a.length > 1 ? Arrays.stream(a, 1, a.length).mapToDouble(Double::parseDouble).toArray() : new double[] { 144, 60, 30, 20 };
    for (int mode = 0; mode < 2; mode++) for (boolean run : new boolean[] { false, true }) for (double fps : fpsList) {
      double stepX = (run ? 330 : 190) * Math.min(0.05, 1 / fps); ArrayList<Integer>[] out = new ArrayList[N], in = new ArrayList[N]; for (int i = 0; i < N; i++) { out[i] = new ArrayList<>(); in[i] = new ArrayList<>(); }
      for (int z = 0; z < L; z++) for (int i = 0; i < nb; i++) { if (!land[z][i]) continue; int s = z * nb + i; double x = x0 + i * B, h = I.walk(x, z);
        for (int dir = -1; dir <= 1; dir += 2) { int j = i + dir; if (j < 0 || j >= nb || !land[z][j]) continue; double nx = x0 + j * B, g = I.walk(nx, z); boolean blocked;
          if (mode == 0) blocked = g - h > Nav.MAX_SLOPE * stepX + 4;                                    // the old rule, per frame step
          else { ps.capX = x; ps.capZ = z; ps.capH = h; blocked = ps.wall(x + dir * Math.min(stepX, B), stepX); }       // the new rule
          if (!blocked) { int t = z * nb + j; out[s].add(t); in[t].add(s); } }
        for (int dz = -1; dz <= 1; dz += 2) { int nz = z + dz; if (nz < 0 || nz >= L || !land[nz][i]) continue; double tg = I.walk(x, nz); boolean ok = mode == 0 ? tg - h <= 40 : Math.abs(tg - h) <= PortScreen.STEP_Z; if (ok) { int t = nz * nb + i; out[s].add(t); in[t].add(s); } } }
      boolean[] fw = new boolean[N], bw = new boolean[N]; ArrayDeque<Integer> q = new ArrayDeque<>(); fw[start] = true; q.add(start); while (!q.isEmpty()) { int c = q.poll(); for (int t : out[c]) if (!fw[t]) { fw[t] = true; q.add(t); } }
      bw[start] = true; q.add(start); while (!q.isEmpty()) { int c = q.poll(); for (int t : in[c]) if (!bw[t]) { bw[t] = true; q.add(t); } }
      int reach = 0, trap = 0, deepL = 0, deepR = 0; for (int z = 0; z < L; z++) for (int i = 0; i < nb; i++) if (land[z][i]) { int s = z * nb + i; if (fw[s]) { reach++; if (!bw[s]) trap++; } if (z >= 20) { deepL++; if (fw[s]) deepR++; } }
      System.out.printf("%s %-4s %4.0f fps (step %.1f px): reachable %6.2f%%  one-way traps %5d   z>=20 reachable %6.2f%%%n", mode == 0 ? "OLD" : "NEW", run ? "run" : "walk", fps, stepX, 100.0 * reach / allLand, trap, 100.0 * deepR / Math.max(1, deepL)); } } }
