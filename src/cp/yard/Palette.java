package cp.yard;

import cp.app.Ui;

/** ONE tool list for the whole editor: the same palette stands on the outside screen and on the inside screen. A tool of the other side takes you there by itself (the view changes, the tool is picked). Groups fold like an accordion: the group of the tool in your hand is open. */
final class Palette {
  private Palette() {}
  /** group title, then (id, label, side) triples: O = outside screen, B = inside (structure), R = inside (rooms) */
  static final String[][] G = {
    { "SHIP SHAPE", "edit", "Edit / stretch", "O", "addv", "+ Vertex (click edge)", "O", "delv", "- Vertex (click point)", "O", "struct", "Structures", "O", "multi", "Select several", "O" },
    { "INSIDE LAYERS", "sel", "Select / edit", "B", "deck", "Deck", "B", "beam", "Beam", "B", "stair", "Stairs", "B", "hdoor", "Hull door", "B", "gun", "Guns on this layer", "B", "wthick", "Wall thickness", "B" },
    { "ROOMS + FURNITURE", "room", "Room zone", "R", "ammo", "Hold stores", "R", "furn", "Furniture", "R", "bed", "Bunk bed", "R", "hammock", "Hammock", "R", "wall", "Wall", "R", "door", "Door", "R", "open", "Wall opening", "R" },
    { "DECOR", "paint", "Paint blocks", "O", "rail", "Balustrade", "O", "beak", "Beakhead", "O" },
    { "FITTINGS", "mount", "Cannons", "O", "bands", "Side bands", "O", "win", "Windows", "O", "anchor", "Anchors", "O", "bell", "Bells", "O", "sea", "Boats & cranes", "O", "ends", "Bow / stern dots", "O", "batt", "Batteries (ammo)", "O" },
    { "RIGGING", "mast", "Masts", "O", "sprit", "Bowsprit rigs", "O", "air", "Free sails", "O", "rope", "Ropes", "O" },
    { "VIEW", "view", "View mode (hide guides)", "O" } };
  static String open = "SHIP SHAPE", lastCur = "";

  /** the id and group of the tool in hand */
  static String current(Yard y) { return y.ig.on ? y.ig.tool : y.tool; }
  static boolean mine(Yard y, String side) { return y.ig.on ? (side.equals("B") && !y.ig.rooms() || side.equals("R") && y.ig.gui.g.rooms()) : side.equals("O"); }
  /** draws the palette at (x, y0) with width w; returns the y under it */
  static double draw(Yard y, Ui ui, double x, double y0, double w) {
    String cur = current(y); boolean inside = y.ig.on;
    if (!cur.equals(lastCur)) { lastCur = cur; for (String[] g : G) for (int i = 1; i < g.length; i += 3) if (g[i].equals(cur) && mine(y, g[i + 2])) open = g[0]; }
    double yy = y0;
    for (String[] g : G) {
      boolean op = g[0].equals(open); boolean inGroup = false; for (int i = 1; i < g.length; i += 3) if (g[i].equals(cur) && mine(y, g[i + 2])) inGroup = true;
      if (y.cbtn(ui, x, yy, w, 24, (op ? "- " : "+ ") + g[0], inGroup ? new double[] { 120, 94, 42 } : new double[] { 70, 58, 44 }, op, 10.5)) open = op ? "" : g[0];
      yy += 27;
      if (op) { for (int i = 1; i < g.length; i += 3) { String id = g[i], side = g[i + 2]; boolean on = id.equals(cur) && mine(y, side);
          if (y.cbtn(ui, x + 6, yy, w - 6, 26, g[i + 1], Yui.BTN, on, 10.5)) pick(y, id, side, g[0]); yy += 29; }
        yy += 4; }
    }
    return yy;
  }
  /** pick a tool; if it belongs to the other screen the view changes first */
  static void pick(Yard y, String id, String side, String group) {
    y.settleDrag();
    if (side.equals("O")) { if (y.ig.on) y.ig.exit(); y.ws = group.equals("SHIP SHAPE") ? "HULL" : group.equals("DECOR") ? "DECOR" : group.equals("RIGGING") ? "RIGGING" : group.equals("VIEW") ? "VIEW" : "FITTINGS"; y.setTool(id); }
    else { if (!y.ig.on) y.ig.enter(); y.ig.setMode(side.equals("R") ? "rooms" : "build"); y.ig.gui.setTool(id); }
    open = group; lastCur = current(y);
  }
}
