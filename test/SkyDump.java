import cp.draw.SkyState; import java.util.*;
public class SkyDump {
  static String a(float[] v) { StringBuilder b = new StringBuilder("["); for (int i = 0; i < v.length; i++) b.append(i > 0 ? "," : "").append(v[i]); return b.append("]").toString(); }
  public static void main(String[] args) {
    StringBuilder o = new StringBuilder("{");
    for (int k = 0; k < args.length; k++) { double h = Double.parseDouble(args[k]); SkyState s = SkyState.at(h);
      o.append(k > 0 ? "," : "").append("\"").append(args[k]).append("\":{\"zen\":").append(a(s.zen)).append(",\"mid\":").append(a(s.mid)).append(",\"hor\":").append(a(s.hor)).append(",\"sunC\":").append(a(s.sunC)).append(",\"moonC\":").append(a(s.moonC)).append(",\"cLit\":").append(a(s.cLit)).append(",\"cSh\":").append(a(s.cSh)).append(",\"light\":").append(a(s.light))
       .append(",\"misc\":").append(a(new float[] { s.stars, s.glow, s.cover })).append(",\"sun\":").append(a(new float[] { s.sunX, s.sunE, s.sunV, 0 })).append(",\"moon\":").append(a(new float[] { s.moonX, s.moonE, s.moonV, 0 })).append("}"); }
    System.out.println(o.append("}"));
  }
}
