import cp.*; import cp.draw.*; import cp.Data.*;
/** shot masses, crews and racks for every stock gun.  GunCrewTest */
public class GunCrewTest { static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load();
    System.out.println("gun             round kg  serve  haul  per rack | heavy kg serve | shell");
    for (int i = 0; i < 12; i++) { Cannon c = Data.CANNONS[i]; if (c == null) continue; double r = GunCrew.shotKg(c, Data.AMMO[0]), h = GunCrew.shotKg(c, Data.AMMO[1]);
      String sh = c.shell == null ? "-" : String.format("%s %.0f kg: serve %d, haul team %d, rack %d", c.shell.name, GunCrew.shotKg(c, c.shell), GunCrew.serveCrew(GunCrew.shotKg(c, c.shell)), GunCrew.haulTeam(GunCrew.shotKg(c, c.shell)), GunCrew.rackHolds(GunCrew.shotKg(c, c.shell)));
      System.out.printf("%-15s %6.1f    %d      %d    %2d       | %6.1f   %d    | %s%n", c.name, r, GunCrew.serveCrew(r), GunCrew.haulTeam(r), GunCrew.rackHolds(r), h, GunCrew.serveCrew(h), sh); }
    must(GunCrew.serveCrew(5) == 1 && GunCrew.serveCrew(20) == 2 && GunCrew.serveCrew(50) == 3 && GunCrew.serveCrew(200) == 4, "crew by weight");
    must(GunCrew.haulTeam(400) == 8 && GunCrew.haulTeam(20) == 1 && GunCrew.haulTeam(60) == 2 && GunCrew.haulTeam(41) == 2, "hauling teams");
    must(GunCrew.rackHolds(6) == 10 && GunCrew.rackHolds(20) == 10 && GunCrew.rackHolds(26) == 10 && GunCrew.rackHolds(28) == 0 && GunCrew.rackHolds(90) == 0, "rack capacity by weight");
    must(Furniture.of("ball_rack") != null && Furniture.of("ball_rack").slots == 10 && Art.OBJ.get("Furn_ball_rack") != null, "the rack is furniture with art");
    must(GunCrew.home(4, 5) == GunCrew.Home.BAR_RACK && GunCrew.home(2, 5) == GunCrew.Home.FLOOR && GunCrew.home(0, 6) == GunCrew.Home.RACK && GunCrew.home(0, 41) == GunCrew.Home.LOCKER && GunCrew.home(8, 400) == GunCrew.Home.LOCKER, "where each shot is kept");
    must(Furniture.of("bar_rack").slots == 5 && Art.OBJ.get("Furn_bar_rack_iron") != null, "bar racks exist with art");
    must(Math.abs((Furniture.barPos(0)[1] - Furniture.barPos(1)[1]) - Furniture.BAR_D) < 1e-9 && Furniture.barPos(4)[1] - Furniture.BAR_D / 2 > 0, "bar shots touch each other and the five fit the rack");
    for (GunCrew.Kind k : GunCrew.KINDS) must(Art.OBJ.get(k.obj) != null, "ball picture " + k.obj);
    System.out.println("done"); } }
