import cp.*; import java.util.*;
/** VoodooT: no smith casts a voodoo bell; a captured voodoo ship gives hers to the stores (once); an ordinary ship gives none */
public class VoodooT {
  static int bad; static void chk(String m, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + m); if (!ok) bad++; }
  public static void main(String[] a) throws Exception {
    Roster.R = new Roster(); Shop.INFINITE = false;
    chk("voodoo keys are marked", Smiths.voodoo("b:4") && Smiths.voodoo("b:5") && !Smiths.voodoo("b:3"));
    int n = 0, bad2 = 0; for (Smiths.Smith s : Smiths.at("home", 2)) { n++; if (Smiths.canMake(s, "b:4") || Smiths.canMake(s, "b:5")) bad2++; } chk("none of the " + n + " smiths (dealer included) can make b:4 / b:5", n > 0 && bad2 == 0);
    Design d = Design.parse("{\"name\":\"the vodoo brig\",\"bells\":[{\"x\":0,\"y\":0,\"type\":4},{\"x\":9,\"y\":0,\"type\":5},{\"x\":18,\"y\":0,\"type\":1}]}");
    chk("a ship called vodoo is a voodoo ship", d.voodoo);
    chk("the yard holds none before the raid", cp.yard.YardTools.bellsInStore(4) == 0);
    List<Loot.Drop> l = Loot.take(d, "the vodoo brig");
    chk("she gives her two voodoo bells (" + l.size() + " drops)", l.size() == 2 && Roster.R.stock("bell:4") == 1 && Roster.R.stock("bell:5") == 1);
    chk("the ordinary bell stays on her, the voodoo ones are taken off", d.bells.size() == 1 && d.bells.get(0).type == 1 && Loot.take(d, "the vodoo brig").isEmpty());
    chk("now the yard holds one of each", cp.yard.YardTools.bellsInStore(4) == 1);
    Design o = Design.parse("{\"name\":\"merchant\",\"bells\":[{\"x\":0,\"y\":0,\"type\":4}]}");
    chk("an ordinary ship gives no voodoo goods", Loot.take(o, "merchant").isEmpty() && Roster.R.stock("bell:4") == 1);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
