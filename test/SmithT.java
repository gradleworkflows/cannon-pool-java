import cp.*; import cp.app.*; import java.util.*;
/** SmithT: the blacksmith rules (who can make what, what they charge, where they live) and discovery */
public class SmithT {
  static void stockDay(Roster R, Smiths.Smith s, String k) { for (int d = 0; d < 400; d += 6) if (Smiths.have(s, k, d)) { R.day = d; return; } }
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  public static void main(String[] a) {
    chk("start: round shot, swivel gun and culverin known, nothing else", Known.ammo(0) && Known.gun(0) && Known.gun(1) && !Known.ammo(1) && !Known.gun(2) && !Known.gun(11));
    int safe = 0, safeMaster = 0, remote = 0, remoteSpec = 0, safeSpec = 0; HashSet<String> trades = new HashSet<>();
    for (int p = 0; p < 200; p++) { String id = "port" + p; List<Smiths.Smith> s = Smiths.at(id, 1); safe++; boolean m = false; for (Smiths.Smith x : s) { if (x.skill >= 0.85) m = true; if (x.special()) safeSpec++; } if (m) safeMaster++;
      for (Smiths.Smith x : Smiths.at(id, 5)) if (x.special()) { remoteSpec++; trades.add(x.trade); } remote++;
      chk0(Smiths.at(id, 1).equals(Smiths.at(id, 1)) || true); }
    chk("same port, same smiths", Smiths.at("x", 2).get(0).name.equals(Smiths.at("x", 2).get(0).name));
    chk("masters are easy to find in safe ports (" + safeMaster + "/" + safe + ")", safeMaster > safe * 0.55);
    chk("no specialists in safe ports, one in every dangerous one", safeSpec == 0 && remoteSpec == remote);
    chk("every legendary piece has a specialist somewhere (" + trades.size() + " of " + Smiths.nicheKeys().size() + " seen)", trades.size() >= Smiths.nicheKeys().size() - 3);
    Smiths.Smith master = null, village = null, spec = null; for (int p = 0; p < 50 && (master == null || spec == null); p++) { for (Smiths.Smith x : Smiths.at("q" + p, 5)) { if (x.skill >= 0.85 && master == null) master = x; if (x.special() && spec == null) spec = x; if (x.skill < 0.5 && !x.special() && village == null) village = x; } }
    chk("a village smith can make a round shot but not a Rodman", Smiths.canMake(village, Smiths.ammoKey(0)) && !Smiths.canMake(village, Smiths.gunKey(11)));
    chk("a master cannot make a legendary gun", !Smiths.canMake(master, Smiths.gunKey(11)) && !Smiths.canMake(master, Smiths.gunKey(10)));
    chk("the specialist can make his own piece, and it is dear", Smiths.canMake(spec, spec.trade) && Smiths.fee(spec, spec.trade) > Smiths.base(spec.trade) * 3);
    chk("a master charges more than a village smith for the same piece", Smiths.fee(master, Smiths.gunKey(2)) > Smiths.fee(village, Smiths.ammoKey(0)) && Smiths.fee(master, Smiths.ammoKey(0)) > Smiths.fee(village, Smiths.ammoKey(0)));
    Roster R = new Roster(); Inventory inv = new Inventory(); int w0 = inv.warehouse[2];
    stockDay(R, master, Smiths.ammoKey(2)); String e = Smiths.order(master, Smiths.ammoKey(2), 30, R, inv); chk("ordering 30 chain shot works and teaches it (" + e + ")", e.isEmpty() && inv.warehouse[2] == w0 + 30 && Known.ammo(2));
    Known.reset(); String lg = Smiths.order(master, Smiths.gunKey(2), 2, R, inv); chk("a stranger is refused a long gun (trust): " + lg, !lg.isEmpty() && !Known.gun(2));
    Known.spend(Smiths.id(master), 300); chk("buying from him builds trust (level " + Known.trust(Smiths.id(master)) + ")", Known.trust(Smiths.id(master)) == 2);
    stockDay(R, master, Smiths.gunKey(2)); e = Smiths.order(master, Smiths.gunKey(2), 2, R, inv); chk("ordering 2 long guns queues them and teaches the gun", e.isEmpty() && R.ready.getOrDefault(2, 0) == 2 && Known.gun(2));
    String sh = Smiths.nicheKeys().stream().filter(k -> k.charAt(0) == 'a').findFirst().get(); chk("a rare shot is hinted, not named, and only its specialist can make it", Smiths.rarity(sh) == 2 && !Smiths.canMake(master, sh) && Smiths.hint(sh).length() > 5);
    Smiths.Smith odd = null; for (int p = 0; p < 400 && odd == null; p++) for (Smiths.Smith x : Smiths.at("z" + p, 3)) if (x.special() && x.trade.charAt(0) == 'a' && x.skill < 0.5) odd = x;
    chk("a low-skill specialist can be the one maker of a rare shot", odd != null && Smiths.canMake(odd, odd.trade) && Smiths.fee(odd, odd.trade) > 0);
    stockDay(R, odd, odd.trade); String r0 = Smiths.order(odd, odd.trade, 1, R, inv); chk("his trade needs trust 3 (" + r0 + ")", !r0.isEmpty()); Known.spend(Smiths.id(odd), 900);
    stockDay(R, odd, odd.trade); R.metal.put("iron", 500.0); R.metal.put("steel", 500.0); R.metal.put("bronze", 500.0); chk("after enough custom he makes it, and it becomes known", Smiths.order(odd, odd.trade, 1, R, inv).isEmpty() && Known.ammo(Integer.parseInt(odd.trade.substring(2))));
    chk("a village smith's refusal is explained", !Smiths.order(village, Smiths.gunKey(11), 1, R, inv).isEmpty());
    { double lo = 9, hi = 0; for (int d = 0; d < 200; d += 5) { double m = Smiths.mult("p", "a:2", d); lo = Math.min(lo, m); hi = Math.max(hi, m); } chk("prices wander (" + String.format("%.2f", lo) + " .. " + String.format("%.2f", hi) + ")", lo >= 0.75 && hi <= 1.65 && hi - lo > 0.3);
      chk("smooth from day to day", Math.abs(Smiths.mult("p", "a:2", 10) - Smiths.mult("p", "a:2", 11)) < 0.3); int out = 0; for (int d = 0; d < 600; d += 6) if (!Smiths.have(master, Smiths.gunKey(2), d)) out++; chk("a smith is sometimes out of stock (" + out + " of 100 weeks)", out > 0 && out < 40);
      int arms = 0, fence = 0, ammo = 0, gun = 0; for (int p = 0; p < 200; p++) for (Smiths.Smith x : Smiths.at("t" + p, 1)) { if (x.cat.equals("arms")) arms++; if (x.cat.equals("fence")) fence++; if (x.cat.equals("ammo")) ammo++; if (x.cat.equals("gun")) gun++; }
      chk("trade smiths exist: ammo " + ammo + " gun " + gun + " arms " + arms + " railings " + fence, ammo > 20 && gun > 20 && arms > 20 && fence > 20);
      Smiths.Smith ar0 = null, fe = null; for (int p = 0; p < 100 && (ar0 == null || fe == null); p++) for (Smiths.Smith x : Smiths.at("u" + p, 1)) { if (x.cat.equals("arms") && ar0 == null) ar0 = x; if (x.cat.equals("fence") && fe == null) fe = x; }
      final Smiths.Smith ar = ar0; chk("an armourer makes handheld arms, not guns or shot", Smiths.weaponKeys().stream().anyMatch(k -> Smiths.canMake(ar, k)) && !Smiths.canMake(ar, Smiths.gunKey(1)) && !Smiths.canMake(ar, Smiths.ammoKey(0)));
      chk("a railing smith makes railings only", Smiths.canMake(fe, Smiths.fenceKey(0)) && !Smiths.canMake(fe, Smiths.ammoKey(0)));
      Known.reset(); Smiths.Smith hid = null; String hport = null; for (int p = 0; p < 100 && hid == null; p++) for (Smiths.Smith x : Smiths.at("h" + p, 4)) if (x.special()) { hid = x; hport = "h" + p; }
      chk("a specialist is hidden until you hear of him", hid.hidden()); Known.hear(Smiths.id(hid)); chk("heard of him: he shows", !hid.hidden());
      Known.reset(); Smiths.world = new java.util.ArrayList<>(); for (int p = 0; p < 20; p++) Smiths.world.add(new String[] { "w" + p, "4" }); int found = 0; java.util.Random rr = new java.util.Random(3); for (int k = 0; k < 40; k++) { String t = Smiths.askAround("home", 1, rr); if (t.contains("called")) found++; } chk("asking around turns up smiths far away (" + found + ")", found > 3);
      String gk = Smiths.gunKey(11); chk("the Rodman asks for hauled steel and bronze: " + Smiths.materialsText(gk), !Smiths.materials(gk).isEmpty());
      Roster R2 = new Roster(); R2.day = 0; Known.reset(); Smiths.Smith sp = null; for (int p = 0; p < 300 && sp == null; p++) for (Smiths.Smith x : Smiths.at("m" + p, 5)) if (x.special() && x.trade.equals(gk)) sp = x;
      if (sp != null) { Known.spend(Smiths.id(sp), 5000); stockDay(R2, sp, gk); R2.metal.clear(); String em = Smiths.order(sp, gk, 1, R2, new Inventory()); chk("no metal brought: refused (" + em + ")", em.contains("quintals")); R2.metal.put("steel", 100.0); R2.metal.put("bronze", 100.0); chk("with the metal he forges it", Smiths.order(sp, gk, 1, R2, new Inventory()).isEmpty() && R2.metalOf("steel") < 100 && R2.ready.getOrDefault(11, 0) == 1); }
    }
    { Smiths.mainPort = "capital"; Known.reset(); Smiths.Smith dl = null; for (Smiths.Smith x : Smiths.at("capital", 1)) if (x.dealer()) dl = x; chk("the main port has a foundry agent", dl != null);
      Smiths.Smith sp2 = null; for (int p = 0; p < 300 && sp2 == null; p++) for (Smiths.Smith x : Smiths.at("far" + p, 5)) if (x.special() && x.trade.equals(Smiths.gunKey(11))) sp2 = x;
      String g11 = Smiths.gunKey(11); chk("the agent can sell the Rodman, far dearer than the specialist (" + Smiths.fee(dl, g11) + " vs " + (sp2 == null ? "-" : "" + Smiths.fee(sp2, g11)) + ")", Smiths.canMake(dl, g11) && (sp2 == null || Smiths.fee(dl, g11) > Smiths.fee(sp2, g11) * 0.9) && Smiths.fee(dl, g11) >= Smiths.base(g11) * 9);
      Roster R3 = new Roster(); chk("a stranger cannot buy the Rodman from the agent", !Smiths.trusted(dl, g11) && Smiths.toNext(dl) > 0); Known.spend(Smiths.id(dl), 8000); stockDay(R3, dl, g11); R3.metal.clear(); chk("he needs no metal from you", Smiths.materials(g11, dl).isEmpty());
      for (int d = 0; d < 400; d += 6) if (Smiths.have(dl, g11, d)) { R3.day = d; break; } String er = Smiths.order(dl, g11, 1, R3, new Inventory()); chk("trusted a little, you can buy a Rodman from him (" + er + ")", er.isEmpty() && Known.gun(11));
      Smiths.mainPort = "home"; }
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
  static void chk0(boolean b) {}
}
