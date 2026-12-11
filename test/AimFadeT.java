import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** each gun's aim line fades in / out smoothly (never jumps), and some guns reach full strength: AimFadeT */
public class AimFadeT { public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Rng.seedM32(7);
  com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); com.badlogic.gdx.utils.JsonValue sa = r.get("ships").get(0); com.badlogic.gdx.utils.JsonValue iv = sa.get("inv"); int[] inv0 = new int[iv.size]; for (int i = 0; i < inv0.length; i++) inv0[i] = iv.getInt(i);
  Design DA = Design.parse(sa.get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json)), DB = Design.parse(sa.get("mirror").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
  Battle bt = new Battle(DA, inv0.clone(), sa.getInt("invCap"), DB, 1400, "A", "B"); InputState in = new InputState(); in.cx = 900; in.cy = 300;
  IdentityHashMap<Object, Double> prev = new IdentityHashMap<>(); double maxStep = 0, maxV = 0; int ups = 0, downs = 0, frames = 0; boolean ok = true;
  for (int f = 0; f < 1500; f++) { in.mouse = (f / 40) % 2 == 0; bt.frame(1 / 60.0, in); frames++;
    for (Map.Entry<cp.Body.Gun, Double> e : bt.aimA.entrySet()) { double v = e.getValue(); maxV = Math.max(maxV, v); if (v < 0 || v > 1.0000001) ok = false; Double p = prev.get(e.getKey()); if (p != null) { double d = v - p; maxStep = Math.max(maxStep, Math.abs(d)); if (d > 1e-9) ups++; if (d < -1e-9) downs++; } prev.put(e.getKey(), v); }
    prev.keySet().removeIf(k -> !bt.aimA.containsKey(k)); }
  System.out.println("frames " + frames + " maxV " + maxV + " maxStep " + maxStep + " ups " + ups + " downs " + downs);
  boolean smooth = maxStep <= 1.0 / 60 / 0.18 + 1e-6; System.out.println((ok && smooth && maxV >= 0.99 && ups > 0 ? "ALL OK" : "FAIL ok=" + ok + " smooth=" + smooth)); } }
