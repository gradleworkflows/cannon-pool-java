package cp;

/** the floor of a duel ring: flat, dry, with a low wall at each end */
final class FlatGround implements RagTerrain {
  final double floor, x0, x1; FlatGround(double floor, double x0, double x1) { this.floor = floor; this.x0 = x0; this.x1 = x1; }
  public void prep(Ragdoll rd) {}
  public double depth(double x, double y) { return -1; }
  public double[] push(double x, double y, double px, double py, double r) {
    if (y + r > floor) { double d = y + r - floor; return new double[] { 0, -d, 0, -1 }; }
    if (x - r < x0) return new double[] { x0 - (x - r), 0, 1, 0 }; if (x + r > x1) return new double[] { -(x + r) - x1, 0, -1, 0 };      // a firm wall: a body past it is put back at once (a soft one fought the bones and buzzed)
    return null;
  }
}
