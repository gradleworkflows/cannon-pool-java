package cp;

import java.util.*;

/** The jobs a gunsmith gives for the quest guns (see Firearms.QUESTS). A job is a list of steps done in order: pay at a port, go to a port, wait some days, sink ships,
 *  score hits with the gun he lends you, hand over an old gun, and at last collect the new one. Everything the steps need is measured by three hooks the game already
 *  has: arriving in a port (arrive), a ship sunk (onSunk) and a hit with a gun (onHit); the days come from Roster.R.day. Saved with the inventory (json / load). */
public final class Quests {
  private Quests() {}
  public static final int PAY = 0, GOTO = 1, WAIT = 2, SINK = 3, HITS = 4, GIVE = 5, COLLECT = 6;
  public static final class Step {
    public final int kind, n; public final String port, text, cls, lock;
    Step(int kind, int n, String port, String text, String cls, String lock) { this.kind = kind; this.n = n; this.port = port; this.text = text; this.cls = cls; this.lock = lock; }
  }
  public static final class Def {
    public final String gun; public final Step[] steps; public final int loanFrom;      // the gun is lent from this step on (-1: never)
    Def(String gun, int loanFrom, Step... s) { this.gun = gun; this.loanFrom = loanFrom; this.steps = s; }
    public Firearms.Quest quest() { return Firearms.questFor(gun); }
    /** the gold the whole job costs */
    public int gold() { int t = 0; for (Step s : steps) if (s.kind == PAY || s.kind == COLLECT) t += s.n; return t; }
  }
  /** where one job stands: the step it is at, the day that step began, and its count (ships, hits) */
  public static final class Run { public int step; public double since; public int prog; public boolean done; }

  static Step pay(int n, String port, String t) { return new Step(PAY, n, port, t, null, null); }
  static Step go(String port, String t) { return new Step(GOTO, 0, port, t, null, null); }
  static Step wait(int days, String t) { return new Step(WAIT, days, null, t, null, null); }
  static Step sink(int n, String t) { return new Step(SINK, n, null, t, null, null); }
  static Step hits(int n, String t) { return new Step(HITS, n, null, t, null, null); }
  static Step give(String cls, String lock, String port, String t) { return new Step(GIVE, 1, port, t, cls, lock); }
  static Step collect(int n, String port) { return new Step(COLLECT, n, port, "Collect it.", null, null); }

  public static final Def[] DEFS = {
    new Def("pistol_10", -1, pay(300, "San Corvane", "Pay the gunsmith to begin."), go("Cutlass Port", "Buy the brass and the spring steel in Cutlass Port."), pay(150, "Cutlass Port", "Pay for the brass and the steel."), go("San Corvane", "Take them back to San Corvane."), wait(20, "He builds it."), collect(450, "San Corvane")),
    new Def("pistol_11", -1, go("Rook's Rest", "Find the captain in Rook's Rest who bought the cylinder."), pay(600, "Rook's Rest", "Buy the cylinder from him."), go("Port Aurelia", "Take it to the maker in Port Aurelia."), wait(10, "He makes the pistol."), collect(500, "Port Aurelia")),
    new Def("pistol_25", -1, go("Qasr Nahr", "Find the caps at the arsenal of Qasr Nahr."), pay(300, "Qasr Nahr", "Pay the arsenal for the caps."), go("Port Aurelia", "Take them to the gunsmith in Port Aurelia."), wait(15, "He builds it."), collect(500, "Port Aurelia")),
    new Def("pistol_26", 1, pay(200, "Rook's Rest", "Leave a deposit for the pistol he lends you."), hits(15, "Score 15 hits with it in battle."), collect(1300, "Rook's Rest")),
    new Def("pistol_27", -1, sink(2, "Sink 2 ships and search the wrecks."), collect(600, "Port Aurelia")),
    new Def("long_gun_12", 1, pay(300, "Valdemar Quay", "Leave a deposit for the rifle he lends you."), hits(12, "Score 12 hits with it in battle."), collect(1500, "Valdemar Quay")),
    new Def("long_gun_26", -1, pay(500, "Qasr Nahr", "Pay the arsenal to begin."), go("Hollmgard", "Buy the good iron in Hollmgard."), pay(400, "Hollmgard", "Pay for the iron."), go("Qasr Nahr", "Bring it to Qasr Nahr."), wait(100, "The arsenal needs a hundred days."), collect(500, "Qasr Nahr")),
    new Def("long_gun_31", -1, give("musket", "flintlock", "Qasr Nahr", "Hand over a flintlock musket bought in a shop."), wait(10, "He converts it."), collect(700, "Qasr Nahr")),
    new Def("long_gun_33", -1, sink(4, "Sink 4 ships and search them for the last gun."), collect(1200, "Hollmgard")),
    new Def("pistol_06", -1, sink(8, "Sink 8 ships: whoever has the pistol is on one of them."), collect(0, "Hollmgard")),
    new Def("long_gun_14", -1, sink(6, "Sink 6 ships and take the strongroom key."), collect(0, "Castelrey")),
  };
  static final HashMap<String, Def> BY = new HashMap<>(); static { for (Def d : DEFS) BY.put(d.gun, d); }
  public static Def def(String gun) { return BY.get(gun); }
  static final LinkedHashMap<String, Run> RUN = new LinkedHashMap<>();
  public static Run run(String gun) { return RUN.get(gun); }
  public static void reset() { RUN.clear(); }

  static double day() { return Roster.R == null ? 0 : Roster.R.day; }
  static boolean spend(long c) { return Shop.pay(c); }

  /** the job is open to take: the gun exists (its year has come) and it is not taken or done */
  public static boolean open(Def d) { Firearms.Quest q = d.quest(); return RUN.get(d.gun) == null && q != null && q.state(day()) == 2; }
  public static boolean active(Def d) { Run r = RUN.get(d.gun); return r != null && !r.done; }
  public static Step current(Def d) { Run r = RUN.get(d.gun); return r == null || r.done ? null : d.steps[r.step]; }

  /** take the job (free) */
  public static String accept(String gun) {
    Def d = BY.get(gun); if (d == null || !open(d)) return "Not now."; Run r = new Run(); r.since = day(); RUN.put(gun, r); begin(d, r); return "You take the job: " + d.quest().title + ".";
  }
  /** a step begins: a count starts from zero; a step that needs nothing from the player (a port already reached) is settled by the next check */
  static void begin(Def d, Run r) { r.since = day(); r.prog = 0; }
  static void next(Def d, Run r) { r.step++; if (r.step >= d.steps.length) { r.done = true; r.step = d.steps.length - 1; return; } begin(d, r); if (r.step == d.loanFrom && Roster.R != null && !Roster.R.owns(d.gun)) Roster.R.stock.merge(d.gun, 1, Integer::sum); }      // the loan: the gun goes into the stock to be handed out

  /** days pass: a wait ends. Called whenever the log is looked at, in a port or on the chart. */
  public static void refresh() { double day = day(); for (Def d : DEFS) { Run r = RUN.get(d.gun); if (r == null || r.done) continue; Step s = d.steps[r.step]; if (s.kind == WAIT && day >= r.since + s.n) next(d, r); } }
  /** the ship is in this port */
  public static void arrive(String port) { refresh(); for (Def d : DEFS) { Run r = RUN.get(d.gun); if (r == null || r.done) continue; Step s = d.steps[r.step]; if (s.kind == GOTO && s.port.equals(port)) { next(d, r); } } }
  /** an enemy ship went down */
  public static void onSunk() { for (Def d : DEFS) { Run r = RUN.get(d.gun); if (r == null || r.done) continue; Step s = d.steps[r.step]; if (s.kind == SINK && ++r.prog >= s.n) next(d, r); } }
  /** a hit with this gun (any of his crew, or the captain's own hand) */
  public static void onHit(String gun) { Def d = BY.get(gun); if (d == null) return; Run r = RUN.get(gun); if (r == null || r.done) return; Step s = d.steps[r.step]; if (s.kind == HITS && ++r.prog >= s.n) next(d, r); }
  /** the guns lent to the player while a job runs */
  public static List<Firearms.Gun> loans() { ArrayList<Firearms.Gun> l = new ArrayList<>(); for (Def d : DEFS) { Run r = RUN.get(d.gun); if (r != null && !r.done && d.loanFrom >= 0 && r.step >= d.loanFrom) l.add(Firearms.get(d.gun)); } return l; }

  // ------------------------------------------------------------------ what the gunsmith's WORK page shows
  public static final class Card {
    public Def def; public Run run; public String title, brief, step, progress, button, hint; public boolean enabled, rumour, done, active;
  }
  /** one card per job that matters in this port: the open jobs of this port's gunsmith, every job being done, rumours of jobs not yet open, the finished ones last */
  public static List<Card> cards(String port) {
    refresh(); ArrayList<Card> l = new ArrayList<>(), rum = new ArrayList<>(), fin = new ArrayList<>(); double day = day();
    for (Def d : DEFS) {
      Firearms.Quest q = d.quest(); Run r = RUN.get(d.gun); Card c = new Card(); c.def = d; c.run = r; c.title = q.title; c.brief = q.brief;
      if (r != null && r.done) { c.done = true; c.step = "Done. The " + Firearms.get(d.gun).name + " is yours."; fin.add(c); continue; }
      if (r != null) { c.active = true; Step s = d.steps[r.step]; c.step = (r.step + 1) + "/" + d.steps.length + "  " + s.text; c.progress = progress(d, r, s, day); actions(c, d, r, s, port); l.add(c); continue; }
      int st = q.state(day);
      if (st == 2 && q.port.equals(port)) { c.step = "Cost about " + d.gold() + " gold" + (d.loanFrom >= 0 ? ", and he lends you the gun to prove it." : ".") + (d.gold() == 0 ? " It cannot be bought: it is won." : ""); c.button = "TAKE THE JOB"; c.enabled = true; l.add(c); }
      else if (st == 1) { c.rumour = true; c.step = "A rumour: " + q.brief.split("\\.")[0] + ". It will be ready in " + (Firearms.get(d.gun).from - Firearms.year(day)) + " year(s), in " + q.port + "."; rum.add(c); }
    }
    l.addAll(rum); l.addAll(fin); return l;
  }
  static String progress(Def d, Run r, Step s, double day) {
    switch (s.kind) { case WAIT: return Math.max(0, (int) Math.ceil(r.since + s.n - day)) + " days left"; case SINK: case HITS: return r.prog + " of " + s.n; case GOTO: return "go to " + s.port; case PAY: return s.n + " gold at " + s.port; case GIVE: return "1 " + s.lock + " " + s.cls; default: return s.n > 0 ? s.n + " gold at " + s.port : "at " + s.port; }
  }
  static void actions(Card c, Def d, Run r, Step s, String port) {
    boolean here = s.port != null && s.port.equals(port);
    if (s.kind == PAY) { c.button = "PAY " + s.n; c.enabled = here; if (!here) c.hint = "in " + s.port; }
    else if (s.kind == GIVE) { c.button = "HAND IT OVER"; c.enabled = here && haveGive(s); if (!here) c.hint = "in " + s.port; else if (!c.enabled) c.hint = "you have none"; }
    else if (s.kind == COLLECT) { c.button = s.n > 0 ? "PAY " + s.n + " AND COLLECT" : "COLLECT"; c.enabled = here; if (!here) c.hint = "in " + s.port; }
    else c.hint = s.kind == GOTO ? "sail to " + s.port : s.kind == WAIT ? "wait" : "in battle";
  }
  /** a bought gun of this kind is in the stores */
  static String giveId(Step s) { for (Map.Entry<String, Integer> e : Roster.R.stock.entrySet()) { if (e.getValue() <= 0) continue; Firearms.Gun g = Firearms.get(e.getKey()); if (g != null && g.cls.equals(s.cls) && g.lock.toLowerCase().contains(s.lock)) return e.getKey(); } return null; }
  static boolean haveGive(Step s) { return giveId(s) != null; }

  /** press the card's button */
  public static String act(Card c) {
    Def d = c.def; if (c.run == null) return accept(d.gun); Run r = c.run; Step s = d.steps[r.step]; Firearms.Gun g = Firearms.get(d.gun);
    if (s.kind == PAY) { if (!spend(s.n)) return "Not enough gold (" + s.n + " needed)."; next(d, r); return "Paid " + s.n + " gold."; }
    if (s.kind == GIVE) { String id = giveId(s); if (id == null) return "You have no such gun."; Roster.R.stock.merge(id, -1, Integer::sum); next(d, r); return "He takes the " + Firearms.get(id).name + "."; }
    if (s.kind == COLLECT) { if (s.n > 0 && !spend(s.n)) return "Not enough gold (" + s.n + " needed)."; if (!Firearms.grant(d.gun, day())) return "It is not ready."; r.done = true; Roster.R.dirty = true; return "The " + g.name + " is yours."; }
    return "";
  }
  /** a short line per running job, for the chart and the HUD */
  public static List<String> lines() {
    refresh(); ArrayList<String> l = new ArrayList<>(); double day = day();
    for (Def d : DEFS) { Run r = RUN.get(d.gun); if (r == null || r.done) continue; Step s = d.steps[r.step]; l.add(d.quest().title + ": " + s.text + "  (" + progress(d, r, s, day) + ")"); }
    return l;
  }

  // ------------------------------------------------------------------ saving
  public static String json() { StringBuilder b = new StringBuilder(); for (Map.Entry<String, Run> e : RUN.entrySet()) { Run r = e.getValue(); b.append(e.getKey()).append(':').append(r.step).append(':').append(r.since).append(':').append(r.prog).append(':').append(r.done ? 1 : 0).append(';'); } return b.toString(); }
  public static void load(String t) {
    RUN.clear(); if (t == null) return;
    for (String p : t.split(";")) { String[] a = p.split(":"); if (a.length < 5 || BY.get(a[0]) == null) continue; try { Run r = new Run(); r.step = Math.max(0, Math.min(BY.get(a[0]).steps.length - 1, Integer.parseInt(a[1]))); r.since = Double.parseDouble(a[2]); r.prog = Integer.parseInt(a[3]); r.done = a[4].equals("1"); RUN.put(a[0], r); } catch (NumberFormatException e) { } }
  }
}
