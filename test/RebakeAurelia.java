import cp.*; import cp.draw.*; import cp.port.*; import java.nio.file.*;
/** re-bakes the harbour end of Port Aurelia's layout after buildings were added to the port file: the props from x0 on are regenerated, the new buildings baked in. RebakeAurelia x0 firstNewBuildingIndex */
public class RebakeAurelia { public static void main(String[] a) throws Exception {
  Art.load("res/art"); double x0 = Double.parseDouble(a[0]); int first = Integer.parseInt(a[1]);
  PortDef d = PortDef.load("aurelia"); PortGen gen = new PortGen(d); PortLayout old = PortLayout.parse(new String(Files.readAllBytes(Paths.get("res/art/ports/layout_aurelia.json")), "UTF-8"));
  PortLayout fresh = PortLayout.bake(d, gen); PortLayout out = new PortLayout(); int dropped = 0, added = 0;
  for (PortLayout.Piece p : old.pieces) { if (p.x >= x0 && PortLayout.isProp(p)) { dropped++; continue; } out.pieces.add(p); }
  for (PortLayout.Piece p : fresh.pieces) if (p.x >= x0 && PortLayout.isProp(p)) { out.pieces.add(p); added++; }
  PortLayout nb = new PortLayout(); for (int i = first; i < d.buildings.size(); i++) { PortDef.Bld b = d.buildings.get(i); if (b.type.equals("lighthouse")) continue; nb.addBuilding(b, gen.height(b.x)); }
  out.pieces.addAll(nb.pieces);
  System.out.println("dropped props " + dropped + " added props " + added + " building pieces " + nb.pieces.size() + " total " + out.pieces.size());
  Files.write(Paths.get("res/art/ports/layout_aurelia.json"), out.toJson().getBytes("UTF-8"));
}}
