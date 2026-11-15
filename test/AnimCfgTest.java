import cp.draw.*;
/** AnimCfgTest: the pieces of the curtain animator are read (open and closed rectangle, opacity), the default layout has the nine pieces */
public class AnimCfgTest {
  public static void main(String[] a) throws Exception {
    boolean ok = AnimCfg.defaults().size() == 9 && AnimCfg.defaults().get(8).id.equals("valance");
    AnimCfg.parse("{\"curtain\":{\"speed\":2,\"pieces\":[{\"id\":\"x\",\"img\":\"l0\",\"open\":[0,0,.1,1],\"closed\":[.5,0,.2,1],\"alpha\":[0,1]}]}}");
    ok &= AnimCfg.curtain.speed == 2 && AnimCfg.curtain.pieces.size() == 1 && AnimCfg.curtain.pieces.get(0).closed[2] == .2 && AnimCfg.curtain.pieces.get(0).aOpen == 0;
    System.out.println((ok ? "ok" : "FAIL") + " curtain pieces are read"); System.out.println(ok ? "ALL OK" : "FAIL");
  }
}
