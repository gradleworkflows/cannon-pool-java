import cp.draw.*;
/** AnimCfgTest: the curtain numbers of the curtain animator are read, missing ones keep their defaults */
public class AnimCfgTest {
  public static void main(String[] a) throws Exception {
    AnimCfg.parse("{\"curtain\":{\"valanceH\":0.5,\"speed\":2}}"); boolean ok = AnimCfg.curtain.valanceH == 0.5 && AnimCfg.curtain.foldTop == 0.72 && AnimCfg.curtain.speed == 2;
    AnimCfg.parse("{\"valanceH\":0.3}"); ok &= AnimCfg.curtain.valanceH == 0.3 && AnimCfg.curtain.speed == 0.9;
    System.out.println((ok ? "ok" : "FAIL") + " curtain json is read"); System.out.println(ok ? "ALL OK" : "FAIL");
  }
}
