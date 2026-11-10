package cp.yard;

import com.badlogic.gdx.utils.*;
import java.util.*;

/** A plain JSON tree the shipyard edits: Map (LinkedHashMap, key order kept) / List / Double / String / Boolean. Mirrors how the JS shipyard treats a design as a bare object. */
public final class Js {
  private Js() {}
  public static Object parse(String s) { if (s != null && s.startsWith("﻿")) s = s.substring(1); return conv(new JsonReader().parse(s)); }
  static Object conv(JsonValue v) {
    if (v == null || v.isNull()) return null;
    if (v.isObject()) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); for (JsonValue c = v.child; c != null; c = c.next) m.put(c.name, conv(c)); return m; }
    if (v.isArray()) { ArrayList<Object> l = new ArrayList<>(); for (JsonValue c = v.child; c != null; c = c.next) l.add(conv(c)); return l; }
    if (v.isBoolean()) return v.asBoolean();
    if (v.isNumber()) return v.asDouble();
    return v.asString();
  }
  @SuppressWarnings("unchecked") public static Map<String, Object> O(Object o) { return o instanceof Map ? (Map<String, Object>) o : null; }
  @SuppressWarnings("unchecked") public static List<Object> L(Object o) { return o instanceof List ? (List<Object>) o : null; }
  /** list under key k; a missing one is created when make is true */
  public static List<Object> L(Map<String, Object> o, String k, boolean make) { List<Object> l = L(o.get(k)); if (l == null && make) { l = new ArrayList<>(); o.put(k, l); } return l; }
  public static boolean has(Map<String, Object> o, String k) { return o.get(k) != null; }
  public static double n(Object o, double dflt) { return o instanceof Double ? (Double) o : o instanceof Boolean ? ((Boolean) o ? 1 : 0) : dflt; }
  public static double n(Map<String, Object> o, String k) { return n(o.get(k), Double.NaN); }
  public static double n(Map<String, Object> o, String k, double d) { return n(o.get(k), d); }
  public static boolean b(Map<String, Object> o, String k) { Object v = o.get(k); return v instanceof Boolean ? (Boolean) v : v instanceof Double ? (Double) v != 0 : v instanceof String ? !((String) v).isEmpty() : v != null; }
  public static String s(Map<String, Object> o, String k, String d) { Object v = o.get(k); return v instanceof String ? (String) v : d; }
  public static void put(Map<String, Object> o, String k, double v) { if (Double.isNaN(v)) o.remove(k); else o.put(k, v); }
  public static double[] pt(Object p) { List<Object> l = L(p); return new double[] { n(l.get(0), 0), n(l.get(1), 0) }; }
  public static List<Object> pt(double x, double y) { ArrayList<Object> l = new ArrayList<>(2); l.add(x); l.add(y); return l; }
  public static double[][] pts(Object o) { List<Object> l = L(o); double[][] r = new double[l.size()][]; for (int i = 0; i < r.length; i++) r[i] = pt(l.get(i)); return r; }
  public static double[] pt3(Object o) { List<Object> l = L(o); return new double[] { n(l.get(0), 255), n(l.get(1), 255), n(l.get(2), 255) }; }
  public static List<Object> tint(double[] c) { ArrayList<Object> l = new ArrayList<>(); for (int i = 0; i < 3; i++) l.add((double) Math.round(c[i])); return l; }
  public static List<Object> ptsList(double[][] p) { ArrayList<Object> l = new ArrayList<>(); for (double[] q : p) l.add(pt(q[0], q[1])); return l; }

  public static Object clone(Object o) {
    if (o instanceof Map) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); for (Map.Entry<String, Object> e : O(o).entrySet()) m.put(e.getKey(), clone(e.getValue())); return m; }
    if (o instanceof List) { ArrayList<Object> l = new ArrayList<>(); for (Object x : L(o)) l.add(clone(x)); return l; }
    return o;
  }
  public static String str(Object o) { StringBuilder sb = new StringBuilder(); w(sb, o); return sb.toString(); }
  static void w(StringBuilder sb, Object o) {
    if (o == null) sb.append("null");
    else if (o instanceof Map) { sb.append('{'); boolean f = true; for (Map.Entry<String, Object> e : O(o).entrySet()) { if (!f) sb.append(','); f = false; q(sb, e.getKey()); sb.append(':'); w(sb, e.getValue()); } sb.append('}'); }
    else if (o instanceof List) { sb.append('['); boolean f = true; for (Object x : L(o)) { if (!f) sb.append(','); f = false; w(sb, x); } sb.append(']'); }
    else if (o instanceof Double) { double d = (Double) o; if (Double.isNaN(d) || Double.isInfinite(d)) sb.append("null"); else if (d == Math.rint(d) && Math.abs(d) < 1e15) sb.append((long) d); else sb.append(d); }
    else if (o instanceof Boolean) sb.append(o);
    else q(sb, String.valueOf(o));
  }
  static void q(StringBuilder sb, String s) {
    sb.append('"'); for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c == '"' || c == '\\') sb.append('\\').append(c); else if (c == '\n') sb.append("\\n"); else if (c == '\r') sb.append("\\r"); else if (c == '\t') sb.append("\\t"); else if (c < 32) sb.append(String.format("\\u%04x", (int) c)); else sb.append(c); } sb.append('"');
  }
}
