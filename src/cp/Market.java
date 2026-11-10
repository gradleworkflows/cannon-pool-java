package cp;

import java.util.*;

/** A place that buys and sells. For now there is one (the port at the main menu); the map will have many cities, each with its own market:
 *  a price multiplier per tab, a sell-back fraction, and what it stocks (null = everything). A city can also hold a different set of recruits. */
public class Market {
  public final String name; public double mult = 1, sell = 0.4; public final double[] tabMult = new double[16];
  /** ids on sale per tab name ("AMMUNITION" -> {"0","1"...}); a tab not listed sells everything it has */
  public final HashMap<String, Set<String>> only = new HashMap<>();
  public Market(String name) { this.name = name; Arrays.fill(tabMult, 1); }
  public boolean offers(String tab, String id) { Set<String> s = only.get(tab); return s == null || s.contains(id); }
  public double priceMult(int tab) { return mult * tabMult[tab]; }
  /** the port of the main menu: everything, at list price */
  public static final Market PORT = new Market("The port");
}
