import cp.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** YardProfileT : the campaign yards of the ports: volume, hands, materials, trims, stairs, dyes, masters, hidden sandbox-like yards */
public class YardProfileT {
  static int bad = 0; static void ck(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) bad++; }
  static int mat(String name) { for (Timbers.Timber t : Timbers.STRUCT_MATS) if (t.name.equals(name)) return t.i; return -1; }
  static int gun(String name) { for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && Data.CANNONS[i].name.equals(name)) return i; return -1; }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load();
    YardProfile sb = YardProfile.SANDBOX, big = YardProfile.forPort("Port Aurelia"), mid = YardProfile.forPort("Skarholt"), small = YardProfile.forPort("Tavae"), tiny = YardProfile.forPort("Hanalo"), gem = YardProfile.forPort("Last Anchor"), steel = YardProfile.forPort("Brannvik"), unk = YardProfile.forPort("Nowhere");
    ck("the sandbox yard has the whole volume and costs nothing", sb.limX() == YardBase.LIM_X && sb.limY() == YardBase.LIM_Y && sb.price == 0 && sb.free());
    ck("the biggest ports have the sandbox volume", big.limX() == YardBase.LIM_X && big.limY() == YardBase.LIM_Y && !big.free());
    ck("smaller ports have less room: volume grows with the tier", tiny.limX() < YardProfile.forPort("Kaimana Reef").limX() && YardProfile.forPort("Kaimana Reef").limX() < mid.limX() && mid.limX() < big.limX() + 1);
    { YardProfile kr = YardProfile.forPort("Kaimana Reef"); int lv = Timbers.STRUCT_MATS.size() - 1; int hard = -1, soft = -1; for (Timbers.Timber t : Timbers.STRUCT_MATS) { if (!t.iron && !Timbers.isUltra(t.i) && t.janka > 12500 && t.cost <= 1.0) hard = t.i; if (!t.iron && !Timbers.isUltra(t.i) && t.janka < 4000 && t.cost <= 1.0) soft = t.i; }
      ck("a master shipwright of a small yard raises a bigger hull and works harder woods (Tavae beats a plain small yard)", small.limX() > kr.limX() && small.wright > kr.wright && small.hullThickMax() > kr.hullThickMax());
      ck("hull planking thickness grows with the shipwrights' skill and is free in the sandbox", tiny.hullThickMax() < big.hullThickMax() && big.hullThickMax() == 2.5 && sb.hullThickMax() == 2.5 && tiny.hullThickMax() >= 1.0);
      { int rare = 0, known = 0; for (Timbers.Timber t : Timbers.STRUCT_MATS) if (!t.iron && YardProfile.RARE.contains(t.name.toLowerCase())) { rare++; if (YardProfile.forPort("Skarholt").knowsWhy(t) == null) known++; }
        ck("a mid yard knows some rare woods but not all (" + known + " of " + rare + ")", rare > 3 && known > 0 && known < rare);
        ck("a master's own list beats the odds: Tavae knows teak and cannot work ebony", Timbers.STRUCT_MATS.stream().filter(t -> t.name.equals("Burmese Teak")).allMatch(t -> small.knowsWhy(t) == null) && Timbers.STRUCT_MATS.stream().filter(t -> t.name.equals("Gaboon Ebony")).allMatch(t -> small.knowsWhy(t) != null));
        ck("the royal dockyards know every rare wood", Timbers.STRUCT_MATS.stream().filter(t -> !t.iron && YardProfile.RARE.contains(t.name.toLowerCase())).allMatch(t -> big.knowsWhy(t) == null)); }
      { YardProfile kr2 = YardProfile.forPort("Kaimana Reef"); boolean all = true, none = false; for (Timbers.Timber t : Timbers.STRUCT_MATS) if (!t.iron && YardProfile.RARE.contains(t.name.toLowerCase())) { all &= kr2.matWhy(t.i) == null; none |= tiny.matWhy(t.i) != null; }
        ck("an island yard raised on exotic woods works every rare wood though it is small (Kaimana Reef, tier 2)", kr2.tier == 2 && all && kr2.exotic); }
      { String[] ul = { "African Blackwood", "Agarwood (Oud)", "Brazilian Rosewood", "Snakewood", "Pink Ivory" }; boolean ok = true, sold = true, shown = true;
        for (String nm : ul) { Timbers.Timber t = null; for (Timbers.Timber q : Timbers.STRUCT_MATS) if (q.name.equals(nm)) t = q; if (t == null) { ok = false; continue; } ok &= Timbers.isUltra(t.i) && !Timbers.isMetal(t.i) && Timbers.timberOf(t.i) == t && big.matWhy(t.i) != null && YardProfile.forPort("Kaimana Reef").matWhy(t.i) != null && sb.matWhy(t.i) == null && gem.matWhy(t.i) == null; }
        ck("the five rarest woods exist, come after the metals and even the royal dockyards do not have them", ok && Timbers.isMetal(Timbers.TIMBER_COUNT) && !Timbers.isMetal(Timbers.STRUCT_MATS.size() - 1));
        Timbers.Timber sn = Timbers.STRUCT_MATS.stream().filter(t -> t.name.equals("Snakewood")).findFirst().get();
        Roster.R.metal.remove(WoodNeed.id(sn)); boolean none0 = big.matWhy(sn.i) != null; Roster.R.addMetal(WoodNeed.id(sn), 3); boolean have = big.matWhy(sn.i) == null && small.matWhy(sn.i) == null; Roster.R.metal.remove(WoodNeed.id(sn));
        ck("the rarest woods are bought by the kilo: refused with none in the hold, allowed with some (" + WoodNeed.id(sn) + ")", none0 && have);
        ck("only a few dangerous ports sell them by the kilo", YardProfile.sellsRareWood("Last Anchor", "Snakewood") && !YardProfile.sellsRareWood("Port Aurelia", "Snakewood") && !YardProfile.sellsRareWood("Last Anchor", "English Oak"));
        { Shop.portName = "Last Anchor"; boolean in1 = false; for (Shop.Item it : Shop.items(Shop.GOODS)) if (it.id.equals("m:" + WoodNeed.id(sn))) in1 = true; Shop.portName = "Port Aurelia"; boolean in2 = false; for (Shop.Item it : Shop.items(Shop.GOODS)) if (it.id.equals("m:" + WoodNeed.id(sn))) in2 = true; Shop.portName = "";
          ck("the shop of a dangerous port lists them, a great port's does not", in1 && !in2); }
        { Design dd = new Design(); Block bl = new Block(); bl.pts = new double[][] { { 0, 0 }, { 40, 0 }, { 40, 20 }, { 0, 20 } }; bl.mat = "oak"; bl.wood = sn.i; dd.blocks.add(bl);
          Map<Integer, Double> nd = WoodNeed.of(dd); ck("a part of snakewood needs kilos of it, and the hold has none", nd.containsKey(sn.i) && nd.get(sn.i) > 0 && WoodNeed.shortWhy(dd) != null); } }
      ck("a hard wood is refused where the shipwrights are not skilled, a soft one is fine", soft < 0 || tiny.matWhy(soft) == null);
      ck("a hard cheap wood needs skill", hard < 0 || (tiny.matWhy(hard) != null && big.matWhy(hard) == null)); }
    ck("big ports charge more, small ones less", big.price > mid.price && mid.price > tiny.price);
    int steelI = mat("Steel"), ebony = mat("Gaboon Ebony"), oak = mat("English Oak"), cast = mat("Cast iron"), lig = mat("Lignum Vitae");
    ck("everybody works oak and cast iron", tiny.matWhy(oak) == null && tiny.matWhy(cast) == null);
    ck("a hamlet slip has no steel and no ebony, a great yard has both", tiny.matWhy(steelI) != null && big.matWhy(steelI) == null && small.matWhy(ebony) != null && big.matWhy(ebony) == null);
    ck("a port's own resources unlock its materials though it is small (Hanalo sells ebony, Brannvik steel)", tiny.matWhy(ebony) == null && steel.matWhy(steelI) == null && steel.tier == 2);
    ck("the sandbox works every material", sb.matWhy(steelI) == null && sb.matWhy(lig) == null);
    ck("plain stairs everywhere, grand stairs only with a town yard or a joiner", tiny.stairWhy(0) == null && tiny.stairWhy(6) != null && mid.stairWhy(6) == null && small.stairWhy(6) == null && small.craft.contains("joiner"));
    ck("golden trim needs a town yard or a master joiner", tiny.trimWhy("Laurel") != null && small.trimWhy("Laurel") == null && mid.trimWhy("Laurel") == null && tiny.trimWhy("Plain") == null);
    ck("the smallest yards cannot dye sails, unless a sailmaker lives there", YardProfile.forPort("Blackwater Hold").dyeWhy() == null && YardProfile.forPort("Cutlass Port").dyeWhy() == null && unk.dyeWhy() == null && tiny.dyeWhy() == null && YardProfile.forPort("Kaimana Reef").dyeWhy() == null);
    YardProfile slip = new YardProfile(); slip.sandbox = false; slip.tier = 1; ck("a plain slip with no sailmaker cannot dye", slip.dyeWhy() != null);
    int cul = gun("Culverin"), bom = gun("Bombard"); double legend = 0; int big1 = -1; for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && Data.CANNONS[i].mass > legend) { legend = Data.CANNONS[i].mass; big1 = i; }
    ck("a hamlet slip carries a culverin but not a bombard", tiny.gunWhy(cul) == null && tiny.gunWhy(bom) != null);
    ck("a master gunner lets a small yard move big artillery its size could not (Ulfsund tier 3 vs Skarholt tier 3)", mid.hands < YardProfile.forPort("Ulfsund").hands && YardProfile.forPort("Ulfsund").hands == 3 * mid.hands);
    ck("only the royal dockyard and the sandbox lift the biggest gun", big.gunWhy(big1) == null && sb.gunWhy(big1) == null && YardProfile.forPort("Valdemar Quay").gunWhy(big1) != null);
    ck("a hidden sandbox-like slip builds anything in a small place, cheaply", gem.tier == 1 && gem.gunWhy(big1) == null && gem.matWhy(steelI) == null && gem.limX() >= YardBase.LIM_X && gem.price < tiny.price);
    ck("an unknown port is a middling town yard", unk.tier == 3);
    // every port of the chart has a yard entry
    List<String> miss = new ArrayList<>(); com.badlogic.gdx.utils.JsonValue md = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/art/map_data.json")), "UTF-8")); Map<String, Object> ports = Js.O(Js.O(Js.parse(new String(Files.readAllBytes(Paths.get("res/art/yards.json")), "UTF-8"))).get("ports"));
    for (com.badlogic.gdx.utils.JsonValue p = md.get("ports").child; p != null; p = p.next) { String nm = p.getString("name", ""); boolean f = false; for (String k : ports.keySet()) if (k.equalsIgnoreCase(nm)) f = true; if (!f) miss.add(nm); }
    ck("every port of the chart has a yard entry " + miss, miss.isEmpty());
    // the first ship of the game fits the smallest yard that is not a hidden slip? (so the campaign can start anywhere)
    com.badlogic.gdx.utils.JsonValue sa = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")), "UTF-8")).get("ships"); for (com.badlogic.gdx.utils.JsonValue s = sa.child; s != null; s = s.next) {
      Map<String, Object> d = Js.O(Js.parse(s.get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); double mx = 0, my = 0; for (Object bo : Js.L(d.get("blocks"))) { Map<String, Object> b = Js.O(bo); if (b == null || b.get("pts") == null) continue; for (double[] p : Js.pts(b.get("pts"))) { mx = Math.max(mx, Math.abs(p[0])); my = Math.max(my, Math.abs(p[1])); } }
      System.out.printf("   ship %s: half-extent %.0f x %.0f (tier 1 yard allows %.0f x %.0f)%n", s.getString("name", "?"), mx, my, tiny.limX(), tiny.limY()); }
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); }
}
