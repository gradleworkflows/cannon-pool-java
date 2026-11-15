import cp.draw.*;
/** AnimCfgTest: a tuned clip of the studio replaces the procedural pose, the curtain numbers are read */
public class AnimCfgTest {
  public static void main(String[] a) throws Exception {
    AnimCfg.parse("{\"crew\":{\"grab\":{\"dur\":2,\"keys\":[[0,0,.1,30,0,10,0,10,0,0,0,0,0],[1,0,.1,30,0,10,0,10,0,0,0,0,0]]}},\"curtain\":{\"valanceH\":0.5,\"speed\":2}}");
    AnimCfg.Clip c = AnimCfg.CLIPS.get("grab"); boolean ok = c != null && c.dur == 2 && c.keys.length == 2 && AnimCfg.curtain.valanceH == 0.5 && AnimCfg.curtain.foldTop == 0.72 && AnimCfg.curtain.speed == 2;
    double[] o = new double[CrewAnim.N]; CrewAnim.sample(c.keys, 0.3, o); ok &= Math.abs(o[2] - Math.toRadians(30)) < 1e-9 && Math.abs(o[1] - 0.1) < 1e-9;
    System.out.println((ok ? "ok" : "FAIL") + " studio json is read and sampled"); System.out.println(ok ? "ALL OK" : "FAIL");
  }
}
