package cp.draw;

/** Where the drawing code puts its shapes. Coordinates are already in the target space (ship-local for a ship mesh, world for loose things). Colours 0..255, alpha 0..255. */
public interface Painter {
  /** a flat filled polygon */
  void fill(double[][] P, double r, double g, double b, double a);
  /** a polygon filled with a picture; m = {a,b,c,d,tx,ty} maps picture pixels (u,v) to x = a*u + c*v + tx, y = b*u + d*v + ty (PIXI.Matrix); tint multiplies the picture */
  void tex(double[][] P, String key, double r, double g, double b, double a, double[] m);
  /** like tex, with the triangles already worked out (P is an affine copy of a polygon that was cut up once) */
  default void texTri(double[][] P, int[] tri, String key, double r, double g, double b, double a, double[] m) { tex(P, key, r, g, b, a, m); }
}
