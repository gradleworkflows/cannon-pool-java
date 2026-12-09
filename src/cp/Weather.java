package cp;

import java.util.*;

/** The weather of the sea the ship is in. Plain data (no libGDX): the renderer reads the numbers and the cloud list.
 *  The chart gives a danger level 1..5 for every water: 1 rain, 2 a few lightning strikes and a darker sky, 3 bigger waves, 4 and 5 more of everything.
 *  A sea is not always in a storm: it cycles fair -> building -> storm -> clearing, and the storm is as strong as the water's danger. What clouds are seen depends on the place
 *  (cold north, temperate, tropical south; near a coast), the hour and the phase. */
public final class Weather {
  public static final String[] TYPES = { "Cirrus", "Cirrocumulus", "Cirrostratus", "Altocumulus", "Altostratus", "Stratus", "Stratocumulus", "Nimbostratus", "Cumulus", "Cumulonimbus",
    "Altocumulus undulatus", "Stratocumulus lacunosus", "Altocumulus lenticularis", "Asperitas", "Mammatus", "Arcus (shelf)", "Arcus (roll)", "Wall cloud", "Tail cloud", "Funnel cloud",
    "Banner cloud", "Morning glory", "Polar stratospheric (type 2)", "Fog bow" };
  public static final int CIRRUS = 0, CIRROCU = 1, CIRROST = 2, ALTOCU = 3, ALTOST = 4, STRATUS = 5, STRATOCU = 6, NIMBO = 7, CUMULUS = 8, CB = 9, UNDULATUS = 10, LACUNOSUS = 11, LENTIC = 12, ASPERITAS = 13,
    MAMMATUS = 14, SHELF = 15, ROLL = 16, WALL = 17, TAIL = 18, FUNNEL = 19, BANNER = 20, GLORY = 21, NACREOUS = 22, FOGBOW = 23;
  /** decks cover the whole sky; the others are single clouds at a place on the screen */
  public static boolean deck(int t) { return t == CIRRUS || t == CIRROCU || t == CIRROST || t == ALTOCU || t == ALTOST || t == STRATUS || t == STRATOCU || t == NIMBO || t == UNDULATUS || t == LACUNOSUS || t == NACREOUS || t == ASPERITAS; }
  public static final int MAXC = 12;
  public static final int FAIR = 0, BUILD = 1, STORM = 2, CLEAR = 3;
  public static final String[] PHASES = { "fair", "building", "storm", "clearing" };

  /** one cloud on the sky: a type, where (x in screen px from the middle, base = height of the base over the horizon in px), size (px), how much of it is there (alpha) and a seed for its shape */
  public static final class Cloud { public int type; public double x, base, size, seed, alpha, target = 1, speed, vary; public boolean dying; }

  // ---- where the ship is
  public int danger = 1;                       // the water's danger 1..5
  public double lat = 0.5;                     // 0 = the cold north edge of the chart .. 1 = the tropical south
  public boolean coast;                        // land close by (mountain clouds)
  public int force = -1;                       // -1 = the sea decides (fair / storm cycle), 0 = always fair, 1..5 = always a storm of that level (settings, tests)
  public double hour = 12;
  public Climate.Sample sim;                   // the chart's weather over the ship (Climate), fed once a second; null = the old cycle alone
  public double date;                          // the day of the game (Roster.day): the season follows from it
  public double peak;                          // a very high peak close by: > 0 on its windward side (rain is wrung from the wind), < 0 in its rain shadow
  // ---- the kinds of rain
  public static final int K_FRONTAL = 0, K_CONVECTIVE = 1, K_DRIZZLE = 2, K_MONSOON = 3, K_OROGRAPHIC = 4;
  public static final String[] KINDS = { "frontal rain", "convective showers", "drizzle", "monsoon downpour", "mountain rain" };
  public int kind = K_FRONTAL;
  public double glaze;                         // 0..1 ice glazing decks and rigging (freezing rain)
  public Random rnd = new Random(1);
  // ---- the state
  public int phase = FAIR; public double phaseT, phaseLen = 70;
  public double sev;                           // storm strength 0..5 (follows the phase smoothly)
  public double fog;                           // 0..1 low mist
  public boolean fresh; public double flash;                         // lightning light 0..1 (decays fast)
  public double boltX = 0.5, boltSeed, boltAge = 9, boltLen;   // the last strike: where across the screen, its shape, how long ago
  public double nextBolt = 8, windPuff;
  public final ArrayList<Cloud> clouds = new ArrayList<>();
  double waveSm = 1; double rainSm; double prevHour = -1;

  public Weather() { }
  /** a fair sky over a temperate sea: what a scene has before a place is set (the harbour, the shipyard) */
  public static Weather fair() { Weather w = new Weather(11); w.place(1200, 760, 2400, 1600, 1, false); w.force = 0; w.begin(); return w; }
  public Weather(long seed) { rnd = new Random(seed); }

  // ---- what the numbers do ----
  /** rain 0..1+ (heavier with the level) */
  public double rain() { double r = smooth((sev - 0.1) / 0.9); r *= 1 + 0.16 * Math.max(0, sev - 1); r *= RAINK[kind]; if (snowK() > 0.9) r = Math.max(r, 0.22 + 0.08 * Math.sin(phaseT * 0.2)); return r; }   // the far north always has a little snow in the air
  /** how dark the sky and the light on the sea are, 0 (none) .. 0.8 */
  static final double[] RAINK = { 1.0, 1.2, 0.9, 1.3, 1.0 };
  public double darkness() { return sev <= 0 ? 0 : sev < 1 ? 0.15 * sev : 0.15 + 0.65 * (1 - Math.exp(-(sev - 1) * 0.62)); }
  /** strikes per minute */
  public double lightningRate() { if (lightRate >= 0) return lightRate; double s = sev; double r = s < 1.6 ? 0 : s < 2 ? 1.5 * (s - 1.6) / 0.4 + 1.5 : 3 + 8 * Math.pow((s - 2) / 3, 1.2) * 3.2; return r * (force > 0 ? 1 : new double[] { 0.15, 1, 0, 0.5, 0.1 }[kind]); }
  /** the sea's wave height factor (1 = calm sea; 3 and up is big) */
  public double waveK() { if (rough >= 0) return rough; double s = sev; if (sim != null && force < 0 && sim.calm && s < 0.5) return 0.55; return s <= 2 ? 1 + 0.06 * s : s <= 3 ? 1.12 + 0.43 * (s - 2) : s <= 4 ? 1.55 + 0.5 * (s - 3) : 2.05 + 0.6 * (s - 4); }
  /** air temperature in degrees C: the polar north -18..-3, the temperate sea 3..17, the tropics 23..32; colder at night and in a storm */
  public double temp() { return tempAt(lat, hour, sev, date); }
  /** with the season: the swing of the year added */
  public static double tempAt(double lat, double hour, double sev, double day) { return tempAt(lat, hour, sev) + Seasons.amp(lat) * Seasons.warmth(day); }
  public static double tempAt(double lat, double hour, double sev) { double b = lat < 0.28 ? -18 + 15 * (lat / 0.28) : lat < 0.6 ? 3 + 14 * ((lat - 0.28) / 0.32) : 23 + 9 * Math.min(1, (lat - 0.6) / 0.4); return b + 4 * Math.cos((hour - 14) / 24 * 2 * Math.PI) - 3 * Math.min(1, sev / 3); }
  /** 0..1: how much of the precipitation is snow (all of it at or below 1.5 degrees, none above 4) */
  public double snowK() { double t = temp(); if (warmLayer() && t > -4 && t < 1.5) return 0.2; return t <= 1.5 ? 1 : t >= 4 ? 0 : (4 - t) / 2.5; }
  /** frontal, drizzle and mountain rain fall through a warm layer: just under freezing they come down as freezing rain and sleet, not snow */
  boolean warmLayer() { return kind == K_FRONTAL || kind == K_DRIZZLE || kind == K_OROGRAPHIC; }
  public boolean freezingRain() { double t = temp(); return warmLayer() && t > -4 && t < 1.0 && rain() > 0.05; }
  /** convective storms in cool air throw hail, in bursts */
  public double hailK() { if (kind != K_CONVECTIVE || phase != STORM || sev < 2.6 || temp() >= 24 || phaseT > 0.7 * phaseLen) return 0; return Math.max(0, Math.sin(phaseT * 0.22)); }
  /** what falls, for the renderer: 0 rain, 1 convective downpour, 2 drizzle, 3 monsoon, 4 sleet, 5 hail, 6 snow, 7 freezing rain */
  public int precip() { if (hailK() > 0.25) return 5; double sk = snowK(); if (sk > 0.9) return 6; if (freezingRain()) return 7; if (sk > 0.1) return 4; switch (kind) { case K_CONVECTIVE: return 1; case K_DRIZZLE: return 2; case K_MONSOON: return 3; default: return 0; } }
  public String precipName() { switch (precip()) { case 5: return "hail"; case 6: return "snow"; case 7: return "freezing rain"; case 4: return "sleet"; default: return KINDS[kind]; } }
  /** how bitter it is for people in the open, 0 (mild, 12 degrees or more) .. 1 (-20 or colder); the wind makes it worse */
  public double coldK() { return coldKAt(temp() - 1.2 * (windK() - 1) * 4); }
  /** the sea's temperature, degrees C: freezing in the polar north (-1.8), cool in the temperate sea (about 12), warm in the tropics (about 23) */
  public double waterC() { return Math.max(-1.8, tempAt(lat, 14, 0, date) * 0.6 + 6); }
  /** 0..1: how fast the sea takes a swimmer's heat (about 1 in the polar sea, 0.3 in the temperate sea, nothing in the tropics) */
  public double waterK() { return Math.max(0, Math.min(1, (18 - waterC()) / 20)); }
  public static double coldKAt(double t) { return Math.max(0, Math.min(1, (12 - t) / 32)); }
  public double windK() { return 1 + 0.22 * sev + (kind == K_CONVECTIVE && phase == STORM ? 0.5 * Math.max(0, 1 - phaseT / 25) : 0); }      // a convective storm opens with a gust front
  /** the sun and moon shine through veils: how much of them is covered by the sheets of cloud */
  public double veil() { double v = 0; for (Cloud c : clouds) if (c.type == ALTOST) v += 0.6 * c.alpha; else if (c.type == NIMBO) v += 0.9 * c.alpha; else if (c.type == CIRROST) v += 0.18 * c.alpha; else if (c.type == STRATUS) v += 0.3 * c.alpha; return Math.min(1, v); }
  static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

  // ---- place ----
  /** the place of the ship on the chart (chart units), the water's danger and whether land is near */
  public void place(double x, double y, double cw, double ch, int danger, boolean coast, double peak) { this.peak = peak; place(x, y, cw, ch, danger, coast); }
  public void place(double x, double y, double cw, double ch, int danger, boolean coast) {
    this.lat = Math.max(0, Math.min(1, y / ch)); this.danger = Math.max(1, Math.min(5, danger)); this.coast = coast;
    if (!snowInit) { snowInit = true; if (snowK() > 0.9) snow = 0.25 + 0.4 * Math.random(); }
    if (clouds.isEmpty()) compose();
  }
  /** the port or the sea lies at this latitude: a cold place starts with snow on the ground */
  public void setLat(double l) { lat = Math.max(0, Math.min(1, l)); if (!snowInit) { snowInit = true; if (snowK() > 0.9) snow = 0.25 + 0.4 * Math.random(); } }
  public String zone() { return lat < 0.28 ? "polar" : lat < 0.6 ? "temperate" : "tropical"; }

  // ---- the cycle ----
  static double pStorm(int d) { return new double[] { 0, 0.22, 0.32, 0.45, 0.6, 0.78 }[d]; }
  /** the chance of a storm here and now: the sea's danger, the season, a mountain (rain on its windward side, a rain shadow behind it) */
  double stormP() { double m = Seasons.stormK(lat, date) * (peak > 0 ? 1 + 1.2 * peak : peak < 0 ? 1 + 0.6 * peak : 1); return Math.min(0.95, pStorm(danger) * m); }
  static final double[] BL = { 50, 24, 20, 34, 40 }, SL = { 150, 55, 230, 180, 230 }, CL = { 45, 22, 60, 45, 60 };
  /** which kind of rain this one is: the season, the latitude, the hour (convective showers build in the afternoon, drizzle in the mornings) and a mountain */
  int pickKind() {
    int se = Seasons.index(date); boolean tropic = lat >= 0.6, polar = lat < 0.28; double pf, pc, pd, pm = 0, po = 0;
    if (tropic) { double wet = Seasons.wet(date); pm = 0.5 * wet; pc = 0.55 - 0.1 * wet; pf = 0; pd = 0.1 + 0.1 * (1 - wet); }
    else switch (se) { case 0: pf = 0.45; pc = 0.25; pd = 0.30; break; case 1: pf = 0.2; pc = 0.55; pd = 0.25; break; case 2: pf = 0.6; pc = 0.12; pd = 0.28; break; default: pf = 0.75; pc = 0.08; pd = 0.17; }
    if (polar) { pf += pc * 0.8; pc *= 0.2; }
    if (hour >= 12 && hour <= 19) pc *= 1.7; if (hour < 9) pd *= 1.8; if (peak > 0.15) po = 0.9 * peak;
    double sum = pf + pc + pd + pm + po, r = rnd.nextDouble() * sum;
    if ((r -= pf) < 0) return K_FRONTAL; if ((r -= pc) < 0) return K_CONVECTIVE; if ((r -= pd) < 0) return K_DRIZZLE; if ((r -= pm) < 0) return K_MONSOON; return K_OROGRAPHIC;
  }
  double stormSevOf(int d) { switch (kind) { case K_CONVECTIVE: return Math.min(5, 0.9 + 0.95 * d); case K_DRIZZLE: return 0.4 + 0.1 * d; case K_MONSOON: return Math.min(5, 1.6 + 0.5 * d); case K_OROGRAPHIC: return 1.2 + 0.2 * d; default: return 0.8 + 0.45 * d; } }
  double stormFog() { return new double[] { 0.12, 0, 0.55, 0.3, 0.5 }[kind]; }
  /** with the chart feeding, a phase ends by the air's say: build goes on to storm, clear goes to fair, a storm lasts as long as the air is stormy */
  void simNext() {
    phaseT = 0;
    switch (phase) { case BUILD: phase = STORM; phaseLen = 1e9; break; case STORM: phaseLen = 1e9; break; case CLEAR: phase = FAIR; phaseLen = 1e9; break; default: phaseLen = 1e9; }
    if (phase != STORM && phase != BUILD) kind = pickKind();
  }
  void nextPhase() {
    phaseT = 0;
    if (force >= 0) { phase = force == 0 ? FAIR : STORM; phaseLen = 1e9; return; }
    switch (phase) {
      case FAIR: kind = pickKind(); phase = BUILD; phaseLen = BL[kind] + rnd.nextDouble() * 0.5 * BL[kind]; break;
      case BUILD: phase = STORM; phaseLen = SL[kind] * (0.7 + rnd.nextDouble() * 0.6); break;
      case STORM: phase = CLEAR; phaseLen = CL[kind] * (0.8 + rnd.nextDouble() * 0.5); break;
      default: if (rnd.nextDouble() < stormP()) { kind = pickKind(); phase = BUILD; phaseLen = BL[kind] * (0.6 + rnd.nextDouble() * 0.5); } else { phase = FAIR; phaseLen = (60 + rnd.nextDouble() * 90) * (lat >= 0.6 && Seasons.wet(date) < 0.4 ? 1.6 : 1); } break;
    }
    compose();
  }
  /** start now in a given phase (a new sea: it may already be raining) */
  public void begin(int ph) { phase = ph; phaseT = 0; if (ph != FAIR) kind = pickKind(); phaseLen = ph == FAIR ? 70 : ph == STORM ? SL[kind] * 0.8 : 30; clouds.clear(); sev = target(); compose(); for (Cloud c : clouds) c.alpha = c.target; }
  public void begin() { if (force >= 0) { phase = force == 0 ? FAIR : STORM; phaseLen = 1e9; if (force > 0) kind = pickKind(); sev = target(); clouds.clear(); compose(); for (Cloud c : clouds) c.alpha = c.target; return; } begin(rnd.nextDouble() < stormP() ? STORM : FAIR); }
  double target() { if (stormSev >= 0) return stormSev; if (sim != null && force < 0 && phase == STORM) return Math.max(0.6, Math.min(5, 0.5 + 1.05 * sim.storm)); int d = force > 0 ? force : danger; switch (phase) { case STORM: return force > 0 ? d : Math.min(5, stormSevOf(d)); case BUILD: return 0.25 * d; case CLEAR: return 0.3 * d; default: return 0; } }

  /** 0..1: how deep the snow lies on roofs, decks and ground; it builds while it snows, and melts when the air is above freezing */
  public double snow; boolean snowInit;
  void snowStep(double dt) {
    double sk = snowK(), fall = rain();
    if (sk > 0.9 && fall > 0.03) snow = Math.min(1, snow + dt * 0.012 * fall);
    else { double t = temp(); if (t > 0.5) snow = Math.max(0, snow - dt * 0.0025 * (t + 1)); }
    if (freezingRain()) glaze = Math.min(1, glaze + dt * 0.012 * rain()); else if (temp() > 0) glaze = Math.max(0, glaze - dt * 0.004 * (temp() + 1));
  }
  /** the chart's weather over the ship: the phase follows the storm level of the air here instead of a dice roll */
  public void feed(Climate.Sample s) {
    sim = s; if (s == null || force >= 0) return;
    double L = s.storm;
    if ((phase == FAIR || phase == CLEAR) && L >= 0.7) { kind = s.kind; phase = BUILD; phaseT = 0; phaseLen = BL[kind] * (0.5 + 0.3 * Math.random()); }
    else if (phase == STORM && L < 0.35 && phaseT > 20) { phase = CLEAR; phaseT = 0; phaseLen = CL[kind] * 0.6; }
    else if (phase == BUILD && L < 0.35) { phase = CLEAR; phaseT = 0; phaseLen = CL[kind] * 0.4; }
    else if (phase == STORM) kind = s.kind;
  }
  public void step(double dt, double hourNow) {
    hour = hourNow; phaseT += dt; if (phaseT > phaseLen) { if (sim != null && force < 0) simNext(); else nextPhase(); } snowStep(dt);
    double tg = target(), rate = (tg > sev ? 0.045 : 0.03) * Math.max(1, Math.abs(tg - sev)); if (Math.abs(tg - sev) < rate * dt) sev = tg; else sev += Math.signum(tg - sev) * rate * dt;
    // the mist lies on cold or still mornings
    double mor = hour >= 4 && hour <= 9.5 ? 1 - Math.abs(hour - 6.5) / 3.2 : 0; double wantFog = fogOv >= 0 ? fogOv : phase == FAIR ? (lat < 0.6 ? 0.5 : 0.15) * Math.max(0, mor) : phase == CLEAR ? 0.25 : phase == STORM ? stormFog() : 0; if (sim != null && force < 0 && fogOv < 0) wantFog = Math.max(wantFog, sim.fog); fog += (wantFog - fog) * Math.min(1, dt * 0.08);
    // the clouds drift and fade in or out
    for (Iterator<Cloud> it = clouds.iterator(); it.hasNext();) { Cloud c = it.next(); c.x += c.speed * dt; if (c.x > 1500) c.x -= 3000; if (c.x < -1500) c.x += 3000; double tgA = c.dying ? 0 : c.target; c.alpha += Math.signum(tgA - c.alpha) * Math.min(Math.abs(tgA - c.alpha), dt * 0.07); if (c.dying && c.alpha <= 0.001) it.remove(); }
    // lightning
    flash = Math.max(0, flash - dt * 3.2); boltAge += dt;
    double rate2 = lightningRate(); if (rate2 > 0) { nextBolt -= dt; if (nextBolt <= 0) { strike(); nextBolt = (60 / rate2) * (0.4 + rnd.nextDouble() * 1.2); } }
  }
  public void strike() { fresh = true; boltX = 0.12 + rnd.nextDouble() * 0.76; boltSeed = rnd.nextDouble() * 100; boltAge = 0; boltLen = 0.4 + rnd.nextDouble() * 0.5; flash = 0.55 + 0.45 * Math.min(1, sev / 4) * rnd.nextDouble(); }
  /** how bright the strike's bolt is right now: a quick double flash */
  public double bolt() { double a = boltAge; if (a > 0.45) return 0; return a < 0.08 ? 1 : a < 0.14 ? 0.15 : a < 0.24 ? 0.8 : Math.max(0, 0.8 * (0.45 - a) / 0.21 * 0.5); }

  // ---- which clouds ----
  /** the chance of a cloud type here: place, hour and phase. 0 = never. Used to compose the sky; testable. */
  public double weight(int t, int ph) {
    double polar = lat < 0.28 ? 1 : 0, temp = lat >= 0.28 && lat < 0.6 ? 1 : 0, trop = lat >= 0.6 ? 1 : 0; double morning = hour >= 4.5 && hour <= 9.5 ? 1 : 0, twi = (hour >= 4.3 && hour <= 7.5) || (hour >= 17 && hour <= 20.2) ? 1 : 0;
    boolean fair = ph == FAIR, build = ph == BUILD, storm = ph == STORM, clr = ph == CLEAR; int d = force > 0 ? force : danger;
    switch (t) {
      case CIRRUS: return fair ? 1.0 : build ? 0.5 : clr ? 0.4 : 0;
      case CIRROCU: return fair ? 0.35 + 0.2 * polar : clr ? 0.2 : 0;
      case CIRROST: return build ? 1.2 : fair ? 0.3 : 0;
      case ALTOCU: return fair ? 0.8 : clr ? 0.5 : 0;
      case ALTOST: return build ? 1.2 : clr ? 0.5 : 0;
      case STRATUS: return (fair ? 0.25 + 0.5 * morning * (polar + temp) : 0) + (clr ? 0.4 : 0);
      case STRATOCU: return fair ? 0.7 + 0.3 * temp : clr ? 0.6 : 0;
      case NIMBO: return storm ? 3 : clr ? 1.2 : build ? 0.6 : 0;
      case CUMULUS: return fair ? 0.5 + 1.0 * trop + 0.3 * temp : clr ? 0.3 : 0;
      case CB: return storm ? (d >= 2 ? 1.5 : 0.6) + 0.3 * d : build ? (d >= 2 ? 1.0 : 0) : 0;
      case UNDULATUS: return fair ? 0.3 : build ? 0.4 : 0;
      case LACUNOSUS: return fair ? 0.2 : clr ? 0.4 : 0;
      case LENTIC: return 0;       // the mountain-wave (lenticular) cloud is off: it looked wrong at sea
      case ASPERITAS: return (clr ? 0.55 : storm && d >= 2 && d <= 3 ? 0.18 : 0);
      case MAMMATUS: return (storm && d >= 3 ? 0.7 : clr ? 0.7 : 0) * (d >= 2 ? 1 : 0);
      case SHELF: return build && d >= 3 ? 1.1 : storm && d >= 3 ? 0.4 : 0;
      case ROLL: return build && d >= 3 ? 0.55 : 0;
      case WALL: return storm && d >= 4 ? 0.55 : 0;
      case TAIL: return storm && d >= 4 ? 0.35 : 0;
      case FUNNEL: return storm && d >= 5 ? (0.5 * (trop + temp) + 0.05 * polar) : 0;
      case BANNER: return 0;       // the mountain banner cloud is off: it looked terrible
      case GLORY: return fair && coast && morning > 0 && trop > 0 ? 0.9 : 0;
      case NACREOUS: return fair && polar > 0 && twi > 0 ? 1.6 : 0;
      case FOGBOW: return 0;     // not a cloud: it needs the mist and a low sun (drawn by the shader)
      default: return 0;
    }
  }
  /** how many of each kind are placed for a phase and level */
  void compose() {
    for (Cloud c : clouds) c.dying = true;                   // the old sky fades out, the new one fades in
    ArrayList<Cloud> add = new ArrayList<>(); int ph = phase, d = force > 0 ? force : danger;
    java.util.function.BiConsumer<Integer, Double> put = (t, a) -> { Cloud c = new Cloud(); c.type = t; c.alpha = 0; c.target = a; c.seed = rnd.nextDouble() * 50; c.alpha = 0; c.x = (rnd.nextDouble() - 0.5) * 1800; c.speed = 2 + rnd.nextDouble() * 5; if (windSpeed != 0) c.speed *= windSpeed;
      switch (t) {
        case CUMULUS: c.size = 190 + rnd.nextDouble() * 230; c.base = 90 + rnd.nextDouble() * 70; break;
        case CB: c.size = 170 + rnd.nextDouble() * 60; c.base = 80 + rnd.nextDouble() * 30; c.speed *= 0.5; break;
        case LENTIC: c.size = 320 + rnd.nextDouble() * 160; c.base = 250 + rnd.nextDouble() * 60; c.speed = 0; break;
        case MAMMATUS: c.size = 480 + rnd.nextDouble() * 200; c.base = 210 + rnd.nextDouble() * 60; break;
        case SHELF: c.size = 1000 + rnd.nextDouble() * 400; c.base = 70 + rnd.nextDouble() * 20; c.speed *= 1.4; break;
        case ROLL: c.size = 1500 + rnd.nextDouble() * 500; c.base = 120 + rnd.nextDouble() * 40; c.speed *= 1.5; break;
        case WALL: c.size = 300 + rnd.nextDouble() * 80; c.base = 70; break;
        case TAIL: c.size = 420 + rnd.nextDouble() * 120; c.base = 84; break;
        case FUNNEL: c.size = 220 + rnd.nextDouble() * 80; c.base = 200; break;
        case BANNER: c.size = 300 + rnd.nextDouble() * 100; c.base = 150; c.speed = 0; break;
        case GLORY: c.size = 2400; c.base = 96; c.speed *= 2; break;
        default: c.size = 300; c.base = 200; break;
      } add.add(c); };
    double[] w = new double[TYPES.length]; for (int t = 0; t < w.length; t++) w[t] = weight(t, ph);
    if (sky != 0) {   // a sky chosen in the sandbox's panel
      int[][] set = { {}, {}, { CUMULUS, CUMULUS, CUMULUS, CIRRUS }, { CIRRUS, CIRRUS, CIRROCU, CIRROST }, { STRATUS, STRATOCU, ALTOST, STRATOCU }, { NIMBO, STRATUS, NIMBO }, { NIMBO, CB, CB, SHELF }, { NIMBO, CB, CB, MAMMATUS, SHELF, ROLL, WALL }, { NIMBO, CB, WALL, TAIL, FUNNEL }, {} };
      if (sky == 9) { for (int i = 0, n = 3 + rnd.nextInt(5); i < n; i++) put.accept(rnd.nextInt(TYPES.length - 1), 0.5 + rnd.nextDouble() * 0.5); }
      else for (int t : set[Math.min(sky, set.length - 1)]) { put.accept(t, 0.8 + rnd.nextDouble() * 0.2); Cloud c = add.get(add.size() - 1); if (t == CB && has(add, WALL)) c.x = (rnd.nextDouble() - 0.5) * 400; }
      Cloud dom = firstCb(add); for (Cloud c : add) if (dom != null && (c.type == WALL || c.type == TAIL || c.type == FUNNEL)) { c.x = dom.x + (c.type == WALL ? 0.35 : c.type == TAIL ? -0.8 : 0.1) * dom.size; c.size = dom.size * (c.type == TAIL ? 1.3 : 0.9); c.base = dom.base + (c.type == FUNNEL ? 6 : -10); c.speed = dom.speed; }
      extras(add, put); for (Cloud c : add) clouds.add(c); while (clouds.size() > MAXC) { int k = -1; for (int i = 0; i < clouds.size(); i++) if (clouds.get(i).dying) { k = i; break; } if (k < 0) k = 0; clouds.remove(k); } return;
    }
    // sheets: one or two for the sky's layers
    if (ph == STORM || ph == BUILD && d >= 2) { put.accept(NIMBO, ph == STORM ? 1.0 : 0.5); }
    else if (ph == CLEAR) put.accept(NIMBO, 0.35);
    if (ph == BUILD) { put.accept(CIRROST, 0.8); put.accept(ALTOST, 0.8); if (kind == K_OROGRAPHIC) put.accept(LENTIC, 0.9); }
    if (ph == STORM) { if (kind == K_DRIZZLE) { put.accept(STRATUS, 1.0); put.accept(STRATOCU, 0.7); } else if (kind == K_FRONTAL) put.accept(ALTOST, 0.9); else if (kind == K_OROGRAPHIC) { put.accept(LENTIC, 1.0); put.accept(BANNER, 1.0); put.accept(STRATUS, 0.6); } }
    if (ph == FAIR || ph == CLEAR) {
      int n = 2 + rnd.nextInt(3); for (int i = 0; i < n; i++) { int t = pick(w, new int[] { CIRRUS, CIRROCU, ALTOCU, STRATOCU, STRATUS, UNDULATUS, LACUNOSUS, CIRROST, ALTOST, NACREOUS }); if (t >= 0 && !has(add, t)) put.accept(t, 0.5 + rnd.nextDouble() * 0.5); }
      if (w[NACREOUS] > 0) { put.accept(NACREOUS, 1.0); }
    }
    if (ph == FAIR) { int n = 1 + rnd.nextInt(4) + (lat >= 0.6 ? 1 : 0); for (int i = 0; i < n; i++) put.accept(CUMULUS, 0.8 + rnd.nextDouble() * 0.2); }
    // singles by their own chance
    for (int t : new int[] { GLORY, ASPERITAS }) if (w[t] > 0 && rnd.nextDouble() < Math.min(0.9, w[t])) put.accept(t, 1.0);
    boolean cvK = kind == K_CONVECTIVE || kind == K_MONSOON;
    if ((ph == STORM || ph == BUILD) && (cvK || d >= 4)) {
      int nb = ph == BUILD ? (d >= 2 ? 1 : 0) : d >= 4 ? 3 : d >= 2 ? 2 : 1;
      for (int i = 0; i < nb; i++) { put.accept(CB, 1.0); Cloud cb = add.get(add.size() - 1); if (i == 0) { cb.size = 300 + 22 * d + rnd.nextDouble() * 60; cb.base = 105 + rnd.nextDouble() * 25; cb.x = (rnd.nextDouble() - 0.5) * 500; cb.speed *= 0.5; } else { cb.size = 150 + rnd.nextDouble() * 70; cb.x = (i % 2 == 0 ? 1 : -1) * (520 + rnd.nextDouble() * 400); cb.base = 70 + rnd.nextDouble() * 30; } }
      if (rnd.nextDouble() < Math.min(0.95, w[SHELF])) put.accept(SHELF, 1.0);
      if (rnd.nextDouble() < Math.min(0.95, w[ROLL])) put.accept(ROLL, 1.0);
      if (rnd.nextDouble() < Math.min(0.95, w[MAMMATUS])) put.accept(MAMMATUS, 1.0);
      Cloud dom = firstCb(add); boolean wall = dom != null && rnd.nextDouble() < Math.min(0.95, w[WALL]);
      if (wall) { put.accept(WALL, 1.0); Cloud wc = add.get(add.size() - 1); wc.size = dom.size * 0.95; wc.base = dom.base - 14; wc.x = dom.x + dom.size * 0.35; wc.speed = dom.speed;
        if (rnd.nextDouble() < 0.7) { put.accept(TAIL, 1.0); Cloud tc = add.get(add.size() - 1); tc.size = dom.size * 1.3; tc.base = wc.base + 16; tc.x = wc.x - dom.size * 0.8; tc.speed = dom.speed; } }
      if (dom != null && rnd.nextDouble() < Math.min(0.9, w[FUNNEL])) { put.accept(FUNNEL, 1.0); Cloud fc = add.get(add.size() - 1); fc.x = dom.x + dom.size * 0.1; fc.size = dom.size * 0.75; fc.base = dom.base + 6; fc.speed = dom.speed; }
    }
    if (ph == CLEAR && rnd.nextDouble() < w[MAMMATUS]) put.accept(MAMMATUS, 1.0);
    extras(add, put);
    // keep the list within the shader's room: the fading old clouds are dropped first
    for (Cloud c : add) clouds.add(c); while (clouds.size() > MAXC) { int k = -1; for (int i = 0; i < clouds.size(); i++) if (clouds.get(i).dying) { k = i; break; } if (k < 0) k = 0; clouds.remove(k); }
  }
  /** the panel's cloud amount (fewer: the clouds are thinner; more: extra ones) and the chance of a rare cloud turning up */
  void extras(ArrayList<Cloud> add, java.util.function.BiConsumer<Integer, Double> put) {
    if (cloudMul < 1) for (Cloud c : add) c.target *= Math.max(0, cloudMul); else if (cloudMul > 1) for (int i = 0, n = (int) Math.round((cloudMul - 1) * 5); i < n; i++) put.accept(rnd.nextBoolean() ? CUMULUS : ALTOCU, 0.6 + rnd.nextDouble() * 0.4);
    if (randomP > 0) for (int t : new int[] { ASPERITAS, MAMMATUS, UNDULATUS, LACUNOSUS, CIRROCU, SHELF, GLORY }) if (rnd.nextDouble() < randomP * 0.35 && !has(add, t)) put.accept(t, 0.7 + rnd.nextDouble() * 0.3);
  }
  public double windSpeed = 1;
  // ---- the sandbox's sea panel (every value <0 / 0 = the sea decides): see applyCustom
  public double rough = -1, stormSev = -1, lightRate = -1, fogOv = -1, cloudMul = 1, randomP = 0; public int sky = 0;
  public static final String[] SKIES = { "Automatic", "Clear", "Fair: cumulus", "High cirrus", "Overcast", "Rain", "Thunderstorm", "Dramatic storm", "Tornado sky", "Mixed (random)" };
  /** show the new settings at once (the game is stopped, so nothing else would move the sky): the sky and the storm jump to their targets */
  public void preview() { clouds.removeIf(c -> c.dying); for (Cloud c : clouds) c.alpha = c.target; sev = target(); }
  public boolean custom() { return rough >= 0 || stormSev >= 0 || lightRate >= 0 || fogOv >= 0 || cloudMul != 1 || randomP > 0 || sky != 0; }
  /** the panel changed something: a set storm strength stops the fair / storm cycle and holds it, the sky is composed again */
  public void applyCustom() {
    if (stormSev >= 0) { force = stormSev > 0 ? Math.max(1, (int) Math.ceil(stormSev)) : 0; phase = force == 0 ? FAIR : STORM; phaseLen = 1e9; phaseT = 0; } else if (force < 0 && phaseLen >= 1e8) { phase = FAIR; phaseLen = 70; phaseT = 0; }
    compose();
  }
  static boolean has(List<Cloud> l, int t) { for (Cloud c : l) if (c.type == t) return true; return false; }
  static Cloud firstCb(List<Cloud> l) { for (Cloud c : l) if (c.type == CB) return c; return null; }
  static Cloud lastCb(List<Cloud> l) { for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).type == CB) return l.get(i); return null; }
  int pick(double[] w, int[] among) { double s = 0; for (int t : among) s += w[t]; if (s <= 0) return -1; double r = rnd.nextDouble() * s; for (int t : among) { r -= w[t]; if (r <= 0) return t; } return among[among.length - 1]; }

  // ---- for the renderer ----
  /** 12 clouds as two vec4 each: (x, base, size, type) and (alpha, seed, 0, 0); the last values are the fading and the rest are zero */
  public void pack(float[] a, float[] b) {
    Arrays.fill(a, 0); Arrays.fill(b, 0); int n = 0; for (Cloud c : clouds) { if (n >= MAXC) break; if (c.alpha <= 0.002) continue; a[n * 4] = (float) c.x; a[n * 4 + 1] = (float) c.base; a[n * 4 + 2] = (float) c.size; a[n * 4 + 3] = c.type; b[n * 4] = (float) c.alpha; b[n * 4 + 1] = (float) c.seed; n++; }
  }
  /** how much of the sky shader's old generic cloud layers shows (they are only an ambient fluff under the placed clouds) */
  public double baseK() { return phase == FAIR ? 0.55 : phase == STORM ? 0.0 : phase == BUILD ? 0.3 : 0.3; }
  public String describe() { StringBuilder s = new StringBuilder(PHASES[phase] + " sev " + String.format(Locale.ROOT, "%.2f", sev) + " [" + zone() + (coast ? ", coast" : "") + "] "); for (Cloud c : clouds) s.append(TYPES[c.type]).append(c.dying ? "(-) " : " "); return s.toString(); }
}
