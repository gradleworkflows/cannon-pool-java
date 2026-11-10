package cp;

import com.badlogic.gdx.utils.JsonValue;

/** Small helpers for reading a ship design from JSON the way the JavaScript did (missing field = undefined). */
public final class Jx {
  private Jx() {}
  public static final double UNDEF = Double.NaN;
  public static boolean def(double v) { return !Double.isNaN(v); }
  /** JS truthiness of a number that may be undefined */
  public static boolean tr(double v) { return !Double.isNaN(v) && v != 0; }
  public static double num(JsonValue o, String k, double dflt) { JsonValue v = o == null ? null : o.get(k); return v == null || v.isNull() ? dflt : v.isBoolean() ? (v.asBoolean() ? 1 : 0) : v.asDouble(); }
  public static double num(JsonValue o, String k) { return num(o, k, UNDEF); }
  public static boolean bool(JsonValue o, String k) { JsonValue v = o == null ? null : o.get(k); if (v == null || v.isNull()) return false; if (v.isBoolean()) return v.asBoolean(); if (v.isNumber()) return v.asDouble() != 0; if (v.isString()) return !v.asString().isEmpty(); return true; }
  public static boolean has(JsonValue o, String k) { JsonValue v = o == null ? null : o.get(k); return v != null && !v.isNull(); }
  public static String str(JsonValue o, String k, String dflt) { JsonValue v = o == null ? null : o.get(k); return v == null || v.isNull() ? dflt : v.asString(); }
  public static double[][] pts(JsonValue a) { if (a == null || a.isNull()) return null; double[][] p = new double[a.size][]; int i = 0; for (JsonValue q = a.child; q != null; q = q.next) { double[] r = new double[q.size]; int j = 0; for (JsonValue c = q.child; c != null; c = c.next) r[j++] = c.asDouble(); p[i++] = r; } return p; }
  public static double[] arr(JsonValue a) { if (a == null || a.isNull()) return null; double[] r = new double[a.size]; int i = 0; for (JsonValue c = a.child; c != null; c = c.next) r[i++] = c.isNull() ? 0 : c.asDouble(); return r; }   // a null entry (a reset sail value) reads as 0
  /** V8's Math.hypot (Kahan-summed, scaled by the larger value): gives the same last digits as the JS game, and is much faster than java.lang.Math.hypot */
  public static double hypot(double x, double y) {
    double ax = Math.abs(x), ay = Math.abs(y), max = Math.max(ax, ay);
    if (Double.isNaN(x) || Double.isNaN(y)) return (Double.isInfinite(x) || Double.isInfinite(y)) ? Double.POSITIVE_INFINITY : Double.NaN;
    if (max == 0) return 0; if (Double.isInfinite(max)) return Double.POSITIVE_INFINITY;
    double n = ax / max, sum = n * n, comp = (sum - 0) - n * n;
    double m = ay / max, summand = m * m - comp, pre = sum + summand;
    return Math.sqrt(pre) * max;
  }
  /** the error function (Abramowitz and Stegun 7.1.26, error below 1.5e-7) and the standard normal cumulative distribution built on it */
  public static double erf(double x) { double sg = x < 0 ? -1 : 1, a = Math.abs(x), t = 1 / (1 + 0.3275911 * a); double y = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * Math.exp(-a * a); return sg * y; }
  public static double cdf(double x) { return 0.5 * (1 + erf(x / Math.sqrt(2))); }
}
