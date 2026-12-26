import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** the crew furl the sails: press F, watch who goes to the masts and how fast the sail moves */
public class FurlCrewT { static Design withBeds(com.badlogic.gdx.utils.JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); } static Squad sq0() { return World.S.player.squad; } public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Rng.seedM32(7);
  com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); com.badlogic.gdx.utils.JsonValue sa = r.get("ships").get(0); com.badlogic.gdx.utils.JsonValue iv = sa.get("inv"); int[] inv0 = new int[iv.size]; for (int i = 0; i < iv.size; i++) inv0[i] = iv.get(i).asInt();
  Design DA = withBeds(sa.get("design")), DB = Design.parse(sa.get("mirror").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
  Battle bt = new Battle(DA, inv0.clone(), sa.getInt("invCap"), DB, 1000, "A", "B"); InputState in = new InputState(); in.cx = 900; in.cy = 300;
  for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in); World S = World.S;
  System.out.println("squad " + (S.player.squad != null) + " crew " + (S.player.squad == null ? -1 : S.player.squad.crew.size()) + " player " + S.player.player + " idz " + (S.player.idz != null));
  System.out.println("start furlK " + S.furlK + " lvl " + S.furlLvl + " rate " + S.furlRate);
  for (int step = 0; step < 3; step++) {
    S.furlLvl = new int[] { 1, 2, 0 }[step]; S.furled = S.furlLvl > 0;
    for (int f = 0; f < 60 * 40; f++) { bt.frame(1 / 60.0, in); if (f % 240 == 0) { int sail = 0, hau = 0, mv = 0; Squad sq = S.player.squad; if (sq != null) for (Crew c : sq.crew) if (c.mode == Crew.M_SAIL) { sail++; if (c.hauling) hau++; } if (f % 240 == 0 && sq0() != null) { int[] h = new int[24]; for (Crew c : sq0().crew) h[c.mode]++; System.out.println("modes " + Arrays.toString(h) + " masts " + S.player.masts.size()); } System.out.printf("lvl %d  t %5.1f  furlK %.3f  rate %.2f  sail-crew %d hauling %d%n", S.furlLvl, f / 60.0, S.furlK, S.furlRate, sail, hau); } if (Math.abs(S.furlK - S.furlLvl * 0.5) < 1e-4 && f > 60) { System.out.println("done at " + f / 60.0 + " s"); break; } }
  }
} }
