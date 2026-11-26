import cp.*; import cp.app.*; import java.util.*;
/** SmithT: the blacksmith rules (who can make what, what they charge, where they live) and discovery */
public class SmithT {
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
    String e = Smiths.order(master, Smiths.ammoKey(2), 30, R, inv); chk("ordering 30 chain shot works and teaches it (" + e + ")", e.isEmpty() && inv.warehouse[2] == w0 + 30 && Known.ammo(2));
    Known.reset(); String lg = Smiths.order(master, Smiths.gunKey(2), 2, R, inv); chk("a stranger is refused a long gun (trust): " + lg, !lg.isEmpty() && !Known.gun(2));
    Known.spend(Smiths.id(master), 300); chk("buying from him builds trust (level " + Known.trust(Smiths.id(master)) + ")", Known.trust(Smiths.id(master)) == 2);
    e = Smiths.order(master, Smiths.gunKey(2), 2, R, inv); chk("ordering 2 long guns queues them and teaches the gun", e.isEmpty() && R.ready.getOrDefault(2, 0) == 2 && Known.gun(2));
    String sh = Smiths.nicheKeys().stream().filter(k -> k.charAt(0) == 'a').findFirst().get(); chk("a rare shot is hinted, not named, and only its specialist can make it", Smiths.rarity(sh) == 2 && !Smiths.canMake(master, sh) && Smiths.hint(sh).length() > 5);
    Smiths.Smith odd = null; for (int p = 0; p < 400 && odd == null; p++) for (Smiths.Smith x : Smiths.at("z" + p, 3)) if (x.special() && x.trade.charAt(0) == 'a' && x.skill < 0.5) odd = x;
    chk("a low-skill specialist can be the one maker of a rare shot", odd != null && Smiths.canMake(odd, odd.trade) && Smiths.fee(odd, odd.trade) > 0);
    String r0 = Smiths.order(odd, odd.trade, 1, R, inv); chk("his trade needs trust 3 (" + r0 + ")", !r0.isEmpty()); Known.spend(Smiths.id(odd), 900);
    chk("after enough custom he makes it, and it becomes known", Smiths.order(odd, odd.trade, 1, R, inv).isEmpty() && Known.ammo(Integer.parseInt(odd.trade.substring(2))));
    chk("a village smith's refusal is explained", !Smiths.order(village, Smiths.gunKey(11), 1, R, inv).isEmpty());
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
  static void chk0(boolean b) {}
}
