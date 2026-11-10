import cp.*;
/** ammo packing from the physics table: a 1 m x 1 m space holds ~80 round shot, a mallet shell nearly fills one */
public class AmmoPack {
  public static void main(String[] a) {
    int n0 = Data.packCount(0, 1), n9 = Data.packCount(9, 1), n9b = Data.packCount(9, 2);
    System.out.println("1 m2: round " + n0 + " heavy " + Data.packCount(1, 1) + " chain " + Data.packCount(2, 1) + " bar " + Data.packCount(6, 1) + " mortar " + Data.packCount(4, 1) + " carcass " + Data.packCount(5, 1) + " mallet " + n9 + " rodman " + Data.packCount(7, 1) + " jaivana " + Data.packCount(8, 1));
    System.out.println(n0 >= 76 && n0 <= 82 ? "ok   1 m2 holds about 80 round shot" : "FAIL round " + n0);
    System.out.println(n9 == 1 && n9b == 2 ? "ok   a mallet shell takes nearly a whole square metre" : "FAIL mallet");
    System.out.println("sizes in units: " + java.util.Arrays.deepToString(Data.AMMO_META) + "  px2 per unit " + cp.yard.Dsg.BATT_PX);
    double cap = 500.0 * 500 / cp.yard.Dsg.BATT_PX; System.out.println("a 500x500 px store = " + Math.round(cap) + " units (" + Math.round(250000 / 676.0) + " m2)");
  }
}
