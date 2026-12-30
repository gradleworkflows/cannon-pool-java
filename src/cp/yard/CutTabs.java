package cp.yard;

import cp.app.Ui;

/** The three cut systems of the ship, as tabs at the top of each of their screens: SIDE (layers, the cutaway), CROSS (body plan sections), PLAN (top-down cuts). */
final class CutTabs {
  private CutTabs() {}
  static final String[] NAMES = { "SIDE LAYERS", "CROSS SECTIONS", "PLAN CUTS" };
  /** open the cut system i (0 side, 1 cross, 2 plan) from anywhere */
  static void open(Yard y, int i) {
    y.settleDrag(); y.sec.on = false; y.pl.on = false;
    if (i == 0) { if (!y.ig.on) y.ig.enter(); } else { if (y.ig.on) y.ig.exit(); if (i == 1) y.sec.enter(); else y.pl.enter(); }
  }
  /** draws the three tabs; cur = the one that is open */
  static void draw(Yard y, Ui ui, int cur) {
    for (int i = 0; i < 3; i++) if (y.cbtn(ui, 480 + i * 152, 10, 148, 28, NAMES[i], new double[] { 40, 90, 110 }, i == cur, 11) && i != cur) { open(y, i); return; }
  }
}
