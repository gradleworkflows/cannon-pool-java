package cp;

/** the year: spring, summer, autumn, winter (a year is YEAR days; the game starts in the middle of spring). Plain data.
 *  North of the chart is cold with a long dark winter and a bright summer; the temperate belt has four seasons; the tropics hardly change in temperature but have a wet and a dry season. */
public final class Seasons {
  private Seasons() { }
  public static double YEAR = 365;                        // days in a year (a real one, no leap years); a season is a quarter
  public static final double START = 12 / 365.0;           // day 0 is the 1st of April: 12 days after the spring equinox (year 0..1 starts with spring)
  public static final String[] MONTHS = { "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December" };
  static final int[] MLEN = { 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };
  /** the calendar date of a day: day 0 is 1 April of Firearms.START_YEAR; returns {year, month 0..11, day of month from 1} */
  public static int[] date(double day) { int d = (int) Math.floor(day) + 90; int y = Firearms.START_YEAR + Math.floorDiv(d, 365); d = Math.floorMod(d, 365); int m = 0; while (d >= MLEN[m]) d -= MLEN[m++]; return new int[] { y, m, d + 1 }; }
  /** "14 June 1700, 09:30" for a day count and the hour of the day (0..24) */
  public static String dateTime(double day, double hour) { int h = (int) Math.floor(hour) % 24, m = (int) ((hour - Math.floor(hour)) * 60) % 60; return dateText(day) + ", " + String.format("%02d:%02d", h, m); }
  public static String dateText(double day) { int[] a = date(day); return a[2] + " " + MONTHS[a[1]] + " " + a[0]; }
  public static final String[] NAMES = { "Spring", "Summer", "Autumn", "Winter" };
  /** 0..1: how far through the year */
  public static double year(double day) { double d = (day / YEAR + START) % 1.0; return d < 0 ? d + 1 : d; }
  public static int index(double day) { return Math.min(3, (int) (year(day) * 4)); }
  public static String name(double day) { return NAMES[index(day)]; }
  /** which day of the season it is, from 1 */
  public static int dayOfSeason(double day) { return 1 + (int) ((year(day) * 4 - index(day)) * YEAR / 4); }
  /** -1 (the depth of winter) .. +1 (the height of summer): the temperature swing; it lags the sun a little */
  public static double warmth(double day) { return Math.sin(2 * Math.PI * (year(day) - 0.125)); }
  /** how far the seasons swing the temperature in degrees C: 16 in the polar north, 10 in the temperate belt, 2 near the line */
  public static double amp(double lat) { return lat < 0.28 ? 16 : lat < 0.6 ? 16 - 6 * ((lat - 0.28) / 0.32) : Math.max(2, 10 - 8 * Math.min(1, (lat - 0.6) / 0.15)); }
  /** hours of daylight (the sky's day is 13 hours at the equinox): 6 more in the polar summer, 2.5 in the temperate belt, hardly any near the line */
  public static double daylight(double lat, double day) { double k = lat < 0.28 ? 5.5 : lat < 0.6 ? 5.5 - 3 * ((lat - 0.28) / 0.32) : Math.max(0.3, 2.5 - 2.2 * Math.min(1, (lat - 0.6) / 0.15)); return 13 + k * Math.sin(2 * Math.PI * year(day)); }
  /** 0 (dry) .. 1 (wet): the rains of the tropics come in the summer and the autumn */
  public static double wet(double day) { return 0.5 + 0.5 * Math.cos(2 * Math.PI * (year(day) - 0.3)); }
  /** how often it storms: more in the winter of the cold seas, a rainy season in the tropics */
  public static double stormK(double lat, double day) { return lat >= 0.6 ? 0.5 + 1.1 * wet(day) : 1 - 0.35 * warmth(day); }
}
