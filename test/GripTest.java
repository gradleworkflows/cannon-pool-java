import cp.*; import cp.draw.*; import java.util.*;
/** GripTest : for every two-handed weapon and every pose, how far is the free hand from the second grip? */
public class GripTest {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load(); Weapon.load(); int[] hist = new int[10]; double worst = 0; int bad = 0, n = 0; double maxStretch = 0;
    CrewRig.DBG = a.length > 0; for (Weapon w : Weapon.all()) {
      if (w.hands != 2) continue; CrewAnim.Style st = CrewAnim.style(w, null); double wg = 0; int wb = 0, wn = 0;
      ArrayList<double[]> poses = new ArrayList<>(); double[] J = new double[CrewAnim.N];
      int[] acts = { CrewAnim.A_IDLE, CrewAnim.A_WALK, CrewAnim.A_RUN, CrewAnim.A_STAIR, CrewAnim.A_GUARD, CrewAnim.A_BLOCK, CrewAnim.A_HIT };
      for (int act : acts) for (int k = 0; k < 8; k++) { CrewAnim.target(act, st, null, 0, k * 0.8, 0.6, 1.0 + k, J); poses.add(J.clone()); }
      for (CrewAnim.Atk at : st.atk) for (int k = 0; k <= 20; k++) { CrewAnim.target(CrewAnim.A_ATTACK, st, at, k / 20.0, 0, 0.5, 1, J); poses.add(J.clone()); }
      for (int fig = 0; fig < 40; fig += 7) for (double[] P : poses) {
        Batch2 b = new Batch2(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = fig; lk.style(st); CrewRig.draw(b, CrewRig.T(0, 0), P, lk); wn++; n++;
        wg = Math.max(wg, CrewRig.gap); hist[(int) Math.max(0, Math.min(9, Math.floor((CrewRig.stretch - 1) * 10)))]++; maxStretch = Math.max(maxStretch, CrewRig.stretch); if (CrewRig.gap > 1.5) { wb++; bad++; }
      }
      System.out.printf("%-12s worst gap %.1f px, %d of %d poses over 1.5 px%n", w.id, wg, wb, wn); worst = Math.max(worst, wg);
    }
    System.out.println("stretch histogram (x1.0-1.1, ...): " + Arrays.toString(hist));
    System.out.printf("overall worst gap %.1f px, %d of %d over 1.5 px, max stretch x%.2f%n", worst, bad, n, maxStretch);
  }
}
