import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class BodyTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; if (fails < 40) System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b)); }
  static boolean eqj(double a, JsonValue v) { return v == null || v.isNull() ? Double.isNaN(a) : eq(a, v.asDouble()); }
  public static void main(String[] args) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_body.json"))));
    for (JsonValue c = r.get("cases").child; c != null; c = c.next) {
      String id = "d" + c.getInt("di") + "t" + c.getInt("team") + " "; int team = c.getInt("team");
      Design d = Design.from(c.get("sea")); Body b = Body.make(d, team); JsonValue in = c.get("init");
      ok(eqj(b.M, in.get("M")) && eqj(b.I, in.get("I")) && eqj(b.cx, in.get("cx")) && eqj(b.cy, in.get("cy")), id + "mass " + b.M + " vs " + in.get("M") + " I " + b.I + " vs " + in.get("I"));
      ok(eqj(b.maxHp, in.get("maxHp")) && eqj(b.rad, in.get("rad")) && eqj(b.wres, in.get("wres")) && eqj(b.wx, in.get("wx")) && eqj(b.wy, in.get("wy")), id + "misc");
      ok(b.blocks.size() == in.getInt("nblocks") && b.outline.size() == in.getInt("nout"), id + "counts " + b.blocks.size() + "/" + in.getInt("nblocks"));
      JsonValue bj = in.get("blocks"); for (int i = 0; i < Math.min(bj.size, b.blocks.size()); i++) { Body.Blk k = b.blocks.get(i); JsonValue j = bj.get(i); ok(k.pts.length == j.getInt("n") && eqj(k.area, j.get("area")) && eqj(k.gx, j.get("gx")) && eqj(k.io, j.get("io")) && eqj(k.hp, j.get("hp")) && k.src == j.getInt("src"), id + "blk" + i); }
      JsonValue cj = in.get("cannons"); for (int i = 0; i < cj.size; i++) { Body.Gun g = b.cannons.get(i); ok(b.blocks.indexOf(g.host) == cj.get(i).getInt("host") && eqj(g.aim, cj.get(i).get("aim")), id + "gun" + i); }
      JsonValue mj = in.get("masts"); for (int i = 0; i < mj.size; i++) { Mast k = b.masts.get(i); JsonValue j = mj.get(i);
        ok(eqj(k.hp, j.get("hp")) && eqj(k.rust, j.get("rust")) && b.blocks.indexOf(k.host) == j.getInt("host") && eqj(k.sailF, j.get("sailF")), id + "mast" + i + " sailF " + k.sailF + " vs " + j.get("sailF"));
        JsonValue pl = j.get("pulls"); ok(pl.size == k.pulls.size(), id + "pulls" + i); for (int q = 0; q < Math.min(pl.size, k.pulls.size()); q++) for (int z = 0; z < 6; z++) ok(eq(k.pulls.get(q)[z], pl.get(q).get(z).asDouble()), id + "pull");
        JsonValue sj = j.get("slackS"); ok(sj.size == k.slackS.length, id + "slack n"); for (int q = 0; q < Math.min(sj.size, k.slackS.length); q++) ok(eq(k.slackS[q], sj.get(q).asDouble()), id + "slack"); }
      JsonValue rj = in.get("ropes"); ok(rj.size == b.ropes.size(), id + "rope n");
      for (int i = 0; i < Math.min(rj.size, b.ropes.size()); i++) { Body.RopeRt p = b.ropes.get(i); JsonValue j = rj.get(i);
        ok(p.kind.equals(j.getString("kind")) && eq(p.L0, j.getDouble("L0")) && p.hb.size() == j.get("hb").size && p.mm.size() == j.get("mm").size && p.corners.size() == j.get("corners").size, id + "rope" + i + " " + p.kind + "/" + j.getString("kind"));
        JsonValue ea = j.get("ea"); ok(p.ea.h == ea.has("h") && (p.ea.h ? eq(p.ea.x, ea.getDouble("x")) : eq(p.ea.ox, ea.getDouble("ox")) && p.ea.mi == ea.getInt("mi")), id + "ea" + i); }
      ok(b.idz != null == in.getBoolean("idz"), id + "idz");
      double low = -1e9; for (Body.Blk bl : b.blocks) for (double[] p : bl.pts) low = Math.max(low, p[1]); b.placeBody(400, Data.SEA - 16 - low);
      Sails.Wind wind = new Sails.Wind(1, 0.9); int ti = 0; JsonValue tr = c.get("traj");
      for (int i = 0; i < 360; i++) {
        final double t = i / 60.0; Body.Surf surf = (x) -> Data.SEA + 8 * Math.sin(x * 0.01 + t) + 3 * Math.sin(x * 0.027 - t * 1.3);
        if (i == 150) { wind.dir = -1; wind.speed = 1.1; }
        Rig.rigStep(b, 1.0 / 60, wind, false, (bb, k) -> { k.alive = false; bb.dirty = true; }, (bb, rp, pt) -> {});
        int dir = i < 180 ? 1 : -1;
        b.stepBodySub(1.0 / 60, surf, team == 0 ? 40 * dir : 0, team == 0 ? Rig.sailForces(b, dir, wind, false) : null);
        if (i % 30 == 29) { JsonValue s = tr.get(ti++); JsonValue p = s.get("p"); String id2 = id + "f" + i + " ";
          ok(eqj(b.x, p.get("x")) && eqj(b.y, p.get("y")) && eqj(b.ang, p.get("ang")) && eqj(b.vx, p.get("vx")) && eqj(b.w, p.get("w")), id2 + "state x=" + b.x + "/" + p.get("x") + " y=" + b.y + "/" + p.get("y") + " ang=" + b.ang + "/" + p.get("ang"));
          JsonValue ms = s.get("masts"); for (int q = 0; q < ms.size; q++) ok(eqj(b.masts.get(q).phi, ms.get(q).get("phi")) && b.masts.get(q).alive == ms.get(q).getBoolean("alive"), id2 + "mast" + q + " phi " + b.masts.get(q).phi + "/" + ms.get(q).get("phi"));
          JsonValue rs = s.get("ropes"); for (int q = 0; q < rs.size; q++) ok(b.ropes.get(q).alive == rs.get(q).get(0).asBoolean() && eqj(b.ropes.get(q).T, rs.get(q).get(1)), id2 + "rope" + q); }
      }
    }
    System.out.println(checks + " checks, " + fails + " failed");
  }
}
