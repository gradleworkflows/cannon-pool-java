import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** where a ship settles: mean y, angle and vertical speed over the last 5 s of a 25 s drift, in calm and in rough water (compare before / after a buoyancy change): BuoyT */
public class BuoyT { public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
  for (int rough = 0; rough < 2; rough++) { Rng.seedM32(7);
    com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); com.badlogic.gdx.utils.JsonValue sa = r.get("ships").get(0); com.badlogic.gdx.utils.JsonValue iv = sa.get("inv"); int[] inv0 = new int[iv.size]; for (int i = 0; i < inv0.length; i++) inv0[i] = iv.getInt(i);
    Design DA = Design.parse(sa.get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json)), DB = Design.parse(sa.get("mirror").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
    Game.PEACE = true; Battle bt = new Battle(DA, inv0.clone(), sa.getInt("invCap")); InputState in = new InputState(); World S = World.S; if (rough == 1) { S.water.waveK = 1.8; }
    double sy = 0, sa2 = 0, sv = 0, my = 1e9, My = -1e9; int n = 0; for (int f = 0; f < 4800; f++) { bt.frame(1 / 60.0, in); if (f >= 1800) { Body p = S.player; sy += p.y; sa2 += p.ang; sv += Math.abs(p.vy); my = Math.min(my, p.y); My = Math.max(My, p.y); n++; } }
    System.out.printf("%s: mean y %.2f  mean ang %.4f  mean |vy| %.2f  y range %.1f..%.1f%n", rough == 0 ? "calm " : "rough", sy / n, sa2 / n, sv / n, my, My); } } }
