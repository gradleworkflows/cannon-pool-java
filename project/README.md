# Cannon Pool - Java / libGDX port (battle mode)

Layout: `src/` the game (package `cp`, draw layer `cp.draw`, app layer `cp.app`), `res/` the assets (art/, ships.json, timbers.json), `project/` Gradle skeleton.

Status (honest): the game logic was checked against the JavaScript version by replaying the same battles and comparing every number (about 450k comparisons, 0 differences beyond float tolerance).
The drawing was checked only through a software renderer (screenshots). The libGDX renderer (`cp.app.GdxRenderer`), the water shader, the app/input code and this Gradle project
have NEVER been run: they were only compiled with javac against gdx 1.14.2 (the Gradle/Android files were not even compiled).

Run on a desktop:  `cd project && gradle desktop:run`   (assets are read from res/)
Android APK:       `cd project && gradle android:assembleDebug`   (needs the Android SDK)

Controls: A/D or arrows = sail, F = furl, mouse/touch = aim and hold to charge, 1-9/0 = ammunition, wheel / E / Q = zoom, I J K L = pan, C = recentre camera, R = rematch, Esc = menu.
Touch: one finger aims/fires, two fingers pan and pinch-zoom.

## Playing your own ships
The shipyard is not ported yet. Build ships in the JavaScript (GDevelop) game, press Export in SHIP GALLERY (it saves cannon_pool_ships.json), then:

    node tools/export_ships.js res/ships.json path/to/cannon_pool_ships.json [more gallery files...]

and start the Java game again (needs Node.js). The menu then lists those ships.

## Pre-fractured hulls (new, Java only)
`cp.Fracture` splits every wooden hull block into shards when a ship is built (planks along the grain, staggered butt joints), so damage breaks a ship into
many irregular timbers instead of the straight outlines of the designed blocks. Tunables: `Fracture.ALONG` / `Fracture.ACROSS` (typical shard size, px).
It is switched on by `CannonPoolApp`; with `Fracture.ON = false` the game behaves exactly like the JavaScript version (that is what the replay tests check).

## Your own ships (no Node needed)
The menu lists the built-in ships plus every ship found in: `~/CannonPool_save.json` (the JS game's save file), `~/CannonPool_gallery.json`, and any `*.json` gallery
file dropped into `~/CannonPool/`. Press RELOAD after copying files. Pruning of parts that hang in the air, the mirrored enemy copy, balustrades and the starting ammunition
are done in Java (`cp.yard.Sea`, `cp.yard.Dsg`) and were compared with the JS game's own functions (`test/YardTest.java`).

## Shipyard (stage 3, in progress)
Menu -> SHIPYARD. Tools: view, edit/stretch, +/- vertex, structures, batteries, paint, balustrades, cannons, side bands, windows; Look panel (wood, layout, direction, tint),
hull thickness, timber, duplicate (D), undo (U), fit (H), gallery (save / load / rename / overwrite / delete / import). Your ship is autosaved to `~/CannonPool_yard.json`,
the gallery to `~/CannonPool_gallery.json`. SET SAIL starts an endless run with the ship.
Rigging (stage 3): Masts (square / lateen / gaff, crosstrees, crow's nest, wood, fittings), Bowsprit rigs (bowsprit, bowsprit + gaff, sprit topsail), Independent sails (staysail, jib),
sail size / position / cloth / colour, the sail shape editor (MOVE / ADD / DELETE / SPARS / RING), the Ropes tool (lines, shrouds, ratlines, tension arrow, red cross to delete), auto-rig, auto shrouds.
Multi-select (stage 4): "Select multiple" tool or M key in any tool: box select, shift-add, drag a group, D duplicates, Del deletes, nudge 1 px, FLIP left-right / up-down. Moves stop where something would overlap or float.
Not in yet: float test (cost / mass / "sinks" warnings, SET SAIL gating).

Font: the UI text uses Tidal Wraith (letters it lacks, such as brackets, slash, percent and plus, come from Libre Baskerville), baked at 48 px and mip-mapped; text colour is a weathered-paint yellow-white, baked into res/font/ui.fnt + ui.png (tools/MakeFont.java regenerates it from tools/LibreBaskerville-Regular.ttf: `java tools/MakeFont.java tools/AntiqueBookCover.otf res/font/ui 48`). If res/font/ui.fnt is deleted the game falls back to libGDX's default font.

GUI skin: wood-and-brass look drawn from the existing wood textures plus brass corner brackets (res/art/GUI_*.png, cut from your reference sheet). Shared helpers in cp.app.Ui: panel(), plate() (buttons, with normal / hover / pressed / selected looks), inset() (fields, slider grooves). Used by the shipyard, the gallery, the battle HUD and the main menu.

Right-click menu (shipyard): right-click on the blueprint picks what is under the cursor (like Blender) and opens a menu: select multiple / all / clear, duplicate, delete, flip left-right / up-down, undo, fit, and every tool. Drop-down lists (timbers etc.) are now floating, scrollable menus.

Battle HUD: the top-left text is gone. Red power bar with a golden border above the ammo inventory; left of it hull health, the blue SINKING bar (water / capacity, with its percent) and a flashing NO AMMO warning for the selected ammo; right of it guns ready, ammo, enemy / score, wind, sails, leaks and the key hints. Events (sea trial, hits) appear as a banner at the top centre.

## Lobby: menu, controls, settings

Main menu (Play / Shipyard / Controls / Settings / Quit). Play picks your ship (left) and the duel enemy (right); the first entry is always the ship currently in the shipyard, so a new design can be sailed or fought without saving it. SET SAIL in the shipyard opens this screen with that ship preselected. Esc in battle returns here.
Controls: click a key button, press the new key (Esc cancels, clashes turn red, Reset to defaults). Shipyard shortcuts (undo, duplicate, fit, multi-select) take letters only.
Settings: resolution, smooth sea darkness (off = the old stepped bands, cheaper), sky quality (Fancy/Mid/Simple; no effect until the skies exist), realistic penetration, pre-fractured hulls, zoom/pan speed for the shipyard and at sea. Saved to ~/CannonPool_settings.json.

## Float test (shipyard info panel)

The right-hand panel shows cost, mass, max buoyancy and a calm-water float test (freeboard, draft, list), a gust test on the rig (masts that topple, rigging load, unticd sail corners) and the heel under full sail. A ship that sinks, capsizes, tips or capsizes under sail can't be sailed: SET SAIL stays grey. The test is a port of the JS analyzeDesign (the numbers match it for every ship in ships.json) and runs on a background thread, so dragging never stutters; the panel says "(updating...)" until it catches up.

## Fleet battles, wider battlefield, hide GUI

Play screen: the left list holds all ships (scrollable with the wheel or the bar, with a picture beside each name); "+ ally" adds a ship to your team, "+ foe" to the enemy team (up to 5 each, first in the list = front, nearest the middle; YOU marks the ship you sail). Sliders set the distance between the teams (100-18000 px) and between ships of a team (0-3000 px). 1 v 1 starts a duel, anything else a fleet battle; allies are run by the AI. A small panel at the top left shows every other ship's hull.
The ship pictures are made when you save a ship to the gallery (Save / Overwrite): the shipyard view as the camera last saw it (no grid or handles), 160 x 90, stored in CannonPool_gallery.json as "thumb". The ship you are working on gets one when you leave the shipyard or press SET SAIL.
Sea camera: it can now be panned 80000 px sideways from the ship (was 6000). GUI button (top left) or F1 (rebindable) hides the whole interface; with the ammo bar closed the power bar sits in the bottom-left corner.

## Hold, ammo slots and the fire threshold

- **Fire threshold**: a released shot only fires if the power bar passed a minimum (default 10%, tick mark on the bar). Change it in Settings -> WAR (0-60%).
- **Hotbar**: ammo types you do not own are not shown. Drag a slot onto another to move/swap it; keys 1-0 follow the slots.
- **HOLD button** (battle): shows the ship's hold; click a type to load it.
- **Persistent inventory**: `~/CannonPool_inventory.json` keeps hold + warehouse between battles. Hold capacity = the ship's ammo space; whatever does not fit a newly chosen ship goes to the warehouse.
- **Lobby -> Hold & warehouse**: move items between warehouse and hold; "Free restock" stands in until the shop exists.
- Opening the hold pauses the battle (the panel says so); closing it resumes.
- The hold is now a full-screen inventory (background art, tabs: Ammunition, Goods, Consumables, Handheld arms, Heavy armament, Experimental, Exotic; only ammunition is filled so far), still pausing the battle.
- Hold screen uses grey weathered wood; ammo shows its real sprite (hold cards, hotbar, drag ghost).

## Skies
`res/shaders/sky.frag` draws the sky behind the sea: gradient, sun and moon crossing the sky, stars and parallax clouds. `cp.draw.SkyState` blends the look smoothly between keyframes for any hour 0-24 (sun 06-19 left to right, moon 19-06). Settings: where battles start (Day 12:00, Evening 18:00, Morning 07:00, Night 21:30, Midnight 00:00, Random), whether time passes in a battle and how long a whole day lasts (2-32 real minutes). The sea mirrors the sky: horizon haze, reflected sky colour, and a sun / moon glitter path (in the water shader). Settings -> Time of day at sea (or Random per battle) and Sky quality (Fancy: two cloud layers, lit cloud edges, twinkling stars; Mid: one layer; Simple: soft blobs, no stars). The time of day also tints ships, smoke and the sea (`u_light` / `uLight`). If the shader fails to compile the old flat blue sky is used and the error is logged.
- Basilisk now uses your textures: barrel + wooden carriage sprites (CANNON_ART_basilisk*.png, background removed), the gun stands 42 units above the deck on its wheels.

## Cannonballs in the water
A ball that enters the sea is no longer deleted at once: it keeps sinking, slowed by a drag far stronger than the air's (Game.WATER_DRAG = 60 times the ball's air drag, plus a viscous term WATER_VISC), with gravity mostly cancelled by buoyancy, so it settles at a slow sink speed. It is tinted and fades out, and is removed 10 s after going under (Game.WATER_LIFE). Exploding shells still burst on the surface.

## Cannonball splashes
`Fx.splash(...)` (cp/draw/Fx.java) is a procedural port of `make_splash_variants.py`: column jet, crown, droplets, mist, foam both ways along the surface, ripples, delayed backsplash and bubbles, built fresh for every ball that enters the sea (Game puts the entry into `World.seaHits`, SceneView spawns them).
- Size follows the ball radius (`ball.r`, which already includes the gun's .cal); the ball's speed sets height, number of drops and foam spread; the angle of entry leans the column forward, and a very shallow entry skips (long low spray + trail).
- Type: solid shot = column; chain and bar shot = low, wide, thin spray with sideways spin spray; explosive shells (anything with a blast) = tall fat geyser, extra mist and powder smoke, extra jets and a certain backsplash.
- Random per splash: counts, cone width, speeds, backsplash on/off and time, 0-3 extra thin jets. Splash numbers drop automatically when many particles are live.
- The water surface waves also follow the ball's size, speed and type. `test/SplashShot.java` renders a contact sheet.

## Skipping shots
A fast solid ball (over 650 px/s) that meets the water at a grazing angle skips instead of sinking: the critical angle grows with speed (about 5 deg at slow speeds up to 19 deg at 1000+ px/s; smaller for chain/bar and very big balls). Each skip bounces it back up (losing most vertical and 10% horizontal speed), throws a ricochet splash, and a ball can skip up to 4 times. Explosive shells still burst on contact.


## Interior editor and crew quarters (stage 1 of the crew update)
Shipyard > INTERIOR MODE opens the interior editor (cp/yard/YardInt.java, a port of dockint.js): the normal editor hides, the hull turns see-through and the guns become ghosts.
- Tools: Deck (one click = a floor right across the hull, drag its ends / middle, curve and thickness points like a band), Beam (two clicks, snaps to guns/decks/beams/hull), **Bunk bed** (a four-tier naval bunk: click a floor or deck; flat floor + 60 px headroom), **Stairs** (click the foot on a floor, then the top on a higher floor or the top deck), Select/edit (handles, Del removes, F turns a bed round).
- Colours show how hard each deck/beam works (green..red); a ring on each gun shows if it is held; the info panel lists every gun's support.
- **Crew**: four crew sleep in each bunk bed (four tiers, like real naval bunks); the crew carried = every bunk or the limit set with the Crew slider. 5 % of the crew (at least 1) will stay awake on watch at the lower decks.
- **Stairs are mandatory**: SET SAIL is blocked until there is at least one stair that reaches the top deck and every bunk bed can walk to the top deck by stairs (beds / stairs that cannot are drawn red). Moving a deck takes the beds and stair ends standing on it along.
- Nothing is placed automatically: no auto button, nothing added on load. Every bed and stair is the builder's choice. (Quarters.auto exists only as a test helper.) Ships without stairs show the warning and cannot sail until the builder adds them.
- Data: design JSON gets `beds: [{x, y, flip}]` (y = the floor under the feet), `stairs: [{x0, y0, x1, y1}]` (0 = foot, 1 = top) and an optional `crew` limit; mirrored enemy ships mirror them too.
- cp/Nav.java is the walking map of a ship: floor nodes along the hull bottom, every deck (only where there is 48 px of headroom (a sailor is 43 px tall, a bit less than half of the 90 px four-tier bunk (two tiers = 1.7 m))) and the weather deck, joined by stair chains; A* `path()`; `problem()` is the check above. Stages 2 and 3 (crew walking, raid, boarding, fighting) use the same graph.
- Tests: test/QuartersTest.java (auto quarters on every bundled ship + graph check), test/IntShot.java (drives the editor with clicks and drags, writes pictures), test/IntZoom.java.

A bunk bed must lie wholly inside the hull: its whole 84 x 90 px sprite, cabinet column included, is tested against the hull outline, so beds can no longer poke through the planking. Placing, dragging (also with a moved deck) and loading all use the same test; a bed that does not fit turns red and blocks sailing.

In the interior editor the hull edge is drawn as a 6 px wooden rim in the hull's own texture with thin black edges, so the boundary is clear (editor only; not drawn while sailing).

Bunk beds keep clear of the hull rim (the floor is the top of the 6 px rim, and the sides and top of the bed stay 6 px from the outline). Decks and beams cannot go through a bunk bed: placing, dragging and thickening are refused with a message, and a loaded design that breaks the rule shows the bed in red.

Beams are cut to the hull shape: you may drag a beam past the hull edge and the part outside is removed (it must still have at least 8 px inside); the drawing is also clipped to the hull pieces.

## Crew: puppet animation and AI (stage 2)

- **Art.** res/art/CREW_atlas.png + res/art/crew.json are cut from the character sheet (40 figures: 4 sailors x 2 variants x 5 outfits), each into 10 parts: head, torso, 2 x (upper arm, forearm), 2 x (thigh, shin), with joint positions. A sailor is `Nav.CREW_PX` = 43 px tall (bunk bed 84 x 90 px, headroom 48 px).
- **cp/draw/CrewRig.java** hangs the parts on joints and draws them (also the procedural sword and pistol). **cp/draw/CrewAnim.java** holds the poses: idle, walk, run, stairs, wall climb, jump, guard, block, hit, reload, death, and the attack keyframes of the four weapon states (bare hands: jab, cross, uppercut; sword: overhead cut, slash, thrust; sword and pistol: pistol shot plus the sword attacks; pistol only: shot and pistol whip). The puppet eases toward the target pose, so every change blends smoothly.
- **cp/Squad.java, cp/Crew.java** are the crew and their brain. The crew sleep in the bunks (not drawn), at the alarm they wake one after another and walk by `Nav.path` (stairs included) to a spread of spots on the top deck; 5 % (at least one) stay awake on watch and wander the lower decks. With an enemy squad near, a sailor picks a target, closes in to the range the weapon suits (a pistol keeps its distance, reloads, whips when cornered), attacks, blocks, is hurt, flees when badly wounded and dies. `Crew.loadout` (BARE, SWORD, SWORD_PISTOL, PISTOL) chooses attacks and animation; all crew are BARE until weapons exist (`Squad.arm(loadout)`).
- In the game a ship with bunks gets its Squad on first sight; the alarm sounds when an enemy ship is within 1800 px. A sailor is drawn only on the weather deck, climbing or jumping (`Crew.visible()`); the interior is never drawn at sea. Shots make a small puff.
- Not yet: the raid button, jumping or climbing between ships, fighting across two ships, and sailors reacting to a broken hull (the walking graph is built once).
- Tests: CrewLab (contact sheets of the poses), CrewBattle (muster and brawl on one ship), CrewGame (the real Battle with crewed ships).

Interior thickness: new decks are 5 px and new beams 8 px (range 3 to 24, the Thinner / Thicker buttons now move 1 px at a time). Decks already in a ship keep their thickness; select one and press Thinner.
Scale reference: the bundled galleon is 1424 px long, modelled on La Couronne (about 55 m), so about 26 px per metre: a sailor 1.7 m = 43 px, a deck gap of 2 m = about 52 px. Side-mounted guns are drawn at their real size on that scale (long gun 50 px = about 2 m); the biggest deck guns (Basilisk 120, Rodman 170) are the oversized ones.

## Melee weapons (crew)
- `res/art/WEAPON_atlas.png` + `weapons.json`: halberd, two rapiers (swept / caged hilt), basket-hilt backsword, curved sabre, spear, flame-bladed two-hander (flamberge), two longswords, arming sword, stiletto, dirk, morning star, zweihander, plus rope and hand wraps (props, not yet wieldable). All sprites are stored hilt/butt up, business end down, drawn at real length on the ship scale (26 px/m): the zweihander is 1.5 m = 39 px, rapier 1.15 m = 30 px, spear 2.1 m = 55 px.
- `Weapon`: family (sabre, rapier, dagger, twohand, polearm, blunt), hands, length, grip points (fractions from the butt), damage, speed. Reach is derived from the length.
- Pose has a 13th joint: weapon angle relative to the working forearm (180 = reversed grip). A two-hander puts the free hand on its second grip with two-bone IK.
- `CrewAnim.style(main, off)` builds the attack table, ready pose and preferred fighting distance for any combination (a two-hander leaves no free hand; a pistol or a dagger can go in the other hand). Techniques: sabre overhead/slash/thrust; rapier lunge (stoccata), cut (mandritto), overhand thrust (imbroccata) with dagger parry; dagger icepick stab, thrust, slash; longsword/zweihander Zornhau, Unterhau, Stich from the Ochs / vom Tag guards; spear thrust, halberd chop, butt strike; blunt overhead smash and side swing. Duration is divided by weapon speed; damage and range come from the weapon.
- `Squad.arm(main, off)` / `Crew.arm(main, off)` arm a crew; the old `arm(int)` loadouts still work. Test: `WeaponLab` makes contact sheets.

## Crew roster, tavern and battle rules
- `Roster` (saved as CannonPool_crew.json): every sailor has a name, figure, a weapon in each hand, experience (skill = 1 - e^(-xp/80)) and a rank (Landlubber .. Master-at-arms). Aboard sailors sail (the first N fill the ship's bunks); the rest wait in the TAVERN. Weapons come from a STOCK (placeholder until the store exists); changing a weapon returns the old one to the stock; a two-hander takes both hands. New game: 30 sailors, 20 aboard, 10 in the tavern.
- Crew screen (`CrewScreen`): lobby "Crew & tavern" (weapons, aboard/tavern) and the CREW button at sea (battle paused, weapons change at once).
- Experience: +1 per hit, +6 per kill, +4 per dodged ball, +10 per battle survived (+4 for a win). The dead leave the roster with their weapons.
- Cannonballs: a ball that hits the hull kills whoever stands where it lands (also the sleepers); a ball flying through a sailor on deck kills him. Skilled sailors (skill >= 8%) see a ball coming (the more skill, the earlier), and with chance ~ skill step away along the deck.
- Overboard (hull gone under the feet, or the ship sinking: everybody leaves, one after another): ONE roll at the splash, drowning chance 30% at skill 0 falling to 5% at max skill. Floaters stay afloat; the doomed float 1 s and go under. A floating sailor hit by a ball dies with 40% (one roll per ball). If the battle ends first (a win, or you leave), the doomed are saved. Survivors, rescued ones included, stay on the roster.
- Two-handed weapons: the free hand goes to the second grip with two-bone IK, and the arm stretches (up to x1.6) when the grip is farther than it reaches.
- Test: `CrewRules` (headless rules and statistics), `CrewShot` (screens and swimmers).
- Grips: the weapon is held at the palm (a third of the forearm picture back from the finger tips), not at the finger tips. For two-handers the free hand goes to the other grip; the front hand takes the grip toward the tip when the weapon points forward and the near grip when it points back (blended, the hands slide along the haft); the back shoulder turns toward the front one; the free arm stretches (x1.0-1.8, nearly always under x1.3) or shortens to reach. `GripTest` measures the distance between the free hand and its grip over every two-handed weapon and pose (worst: 1 px); `GripShot` makes close-ups.
- Grips: weapons are anchored at the visible hand's centre in each forearm picture (hx, hy in crew.json), not on the forearm axis.

## Raid (stage 3)
- **When**: the RAID button (red, beside CREW, pulsing) shows while an enemy is under 50% hull (`Raid.MAXHP`), afloat, has crew, and the hulls are alongside (open water between them at most `Raid.ALONG` = 110 px). A crippled enemy under 50% stops running and lets you come alongside.
- **Who goes**: everyone alive who is not on watch (the 5% on watch stay). They walk to the rail (the walkable, hull-supported top-deck spot nearest the enemy) and go one after the other, 0.14 s apart.
- **How**: if the enemy deck is not more than 30 px higher than ours they JUMP: a ballistic arc that re-aims at the moving enemy every frame, landing on the biggest connected piece of its top deck. If the enemy deck is higher they jump to its hull and CLIMB up it (28 px/s), then step onto the deck. Raiders are drawn upright in the world with weapons; they are cannonball targets in the air and on the hull (no friendly fire).
- **Fight**: a boarder becomes a guest of the enemy squad (`Squad.guests`, in that ship's own coordinates) and hunts the defenders anywhere on the ship, including below decks (invisible there, like everyone inside a hull). Defenders fight the guests the same way. A boarder's sailor stays in his home squad's `raiders` list, so XP, deaths and rescue settle as usual.
- **Capture**: when no defender is left alive aboard and a boarder stands, the ship is `captured` (it stops firing, it no longer counts as an enemy) and the battle is won. A sunk ship makes guests abandon it like everyone else (overboard roll applies).
- Test: `CrewRaid out_prefix [playerShip] [enemyShip]` (headless, software render; needs `res/ships.json`).

## Shop
- Opened from the main menu (Shop). Parts: AMMUNITION, HANDHELD ARMS, HEAVY ARMAMENT (the cannons, drawn as the ships draw them), CREW (recruits), and GOODS / CONSUMABLES / EXPERIMENTAL / EXOTIC (empty, with a note, until those things exist). Every ware sits on a dark wooden plate so the picture reads.
- BUY and SELL x1 / x10 / x100. Bought ammunition goes to the warehouse, weapons to the crew's stock (equip them on the crew screen), cannons to `Inventory.cannons` (saved, waiting for the shipyard), hired sailors to the tavern. Selling pays 40% (weapons in a sailor's hand cannot be sold).
- Gold is UNLIMITED while testing: `Shop.INFINITE = true`; the purse is `Roster.gold` (saved) and starts counting when INFINITE is turned off.
- Built for the map and loot to come: `Market` (a city: price multiplier per part, sell-back fraction, a list of what it stocks, set `Shop.market`), and `Loot.roll(shipClass, captured, rng)` / `Loot.award(...)` (empty for now; later a brig, galleon or first rate will drop different things, not only gold).
- Test: `ShopTest out_prefix` (headless clicks on the real screen: buy, sell, hire, save).

## Wooden walls (interior editor)
A **Wall** tool next to Beam. Click two points (upright unless Shift is held). Walls are partitions: the crew walking graph
never links a step that crosses one (checked at three heights of a sailor), so crew cannot pass; beams stay passable
(the hull has depth, they move between the posts). Walls are not structural (not in the frame solver) but add weight and cost.
They are cropped to the hull, cannot cut a bunk bed, mirror with the ship, are removed by hull hits, and are drawn as planked
panels behind beams and decks. Max 60 (`Interior.MAX_WALLS`). A wall that seals off a bunk from the stairs shows up in the
"crew quarters" problem text. Tests: `test/WallTest.java`, `test/WallShot.java`.

## Stairs: material and forgiving placement
Stairs have a material (the same menu as decks, beams and walls; **Iron** is the strong one). Iron stairs weigh and cost more,
and survive hull hits that destroy wooden ones (a cut must take more than half of them). The ends snap to the nearest floor, deck
or top deck within 34 px (was 18), and the top end picks the nearest surface at least 22 px above the foot, sliding back onto a
deck if the click is a few pixels past its end, so a slightly-off click is no longer refused. Test sweep: `test/StairTry.java`.

## Gun overload: the red ring
When a gun is selected in the interior editor and its support is tight or overloaded, the part that actually gives way gets a red ring
and a "Weak point" line. It is not always a deck or a beam (those are the green/yellow/red parts): it can also be the hull wall where a
support is fixed, the hull planking beside the gun (sideways recoil) or the gun's own mounting, which used to look "all green".
`test/WeakTest.java` lists what limits the overloaded guns of the bundled ships.

Stair placement fix: the first click of the stair tool no longer goes through the beam/deck-end magnets (they pulled the foot off its deck, so a deck-to-deck stair was refused unless an end was on the hull floor or top). Test: `test/StairDD2.java` re-places the auto layout's stairs by clicking their ends.

## Crew health bar and crew-dead defeat
The battle panel has a **CREW** bar under HULL: the health of the whole crew (boarders away included) as a percent of full strength; the
dead count as zero. When it reaches 0 the battle is lost at once ("YOUR CREW IS DEAD", `S.result = "crew"`). `Squad.hpFrac()`,
`World.crewFrac`, test `test/CrewHp.java`. Only the player's crew can end the battle this way for now.

Death messages: when one of the player's sailors dies (fight, ball, drowning) the top message reads "<name> died, may he rest". Several deaths are
queued one after the other (3 at most, the rest counted as "N more sailors died, may they rest"). `World.mourn`, `Crew.grieve`.

## Sinking: the water reaches the beds
When a ship is going down the sailors inside no longer jump at random moments. The water inside rises from the keel to the sea level over
`Squad.RISE_T` (9 s) and each sailor comes out where the water touches his bed (the lowest beds first). He is then under the surface in a
flooded hull: he swims up (and may not make it: the same drowning chance by skill as at the surface) and from the surface on the usual water
rules apply. Sailors on deck still jump at random times; anyone still inside after `RISE_T + 2` s is out too. `Crew.rising`,
`Squad.abandon`, test `test/CrewSink.java` (the lower the bed, the earlier the sailor is wet). The crew bar keeps updating while the ship sinks.

## Jobs, food, the calendar and scurvy
**Jobs** (CREW screen, JOBS tab, and a JOB row on every sailor; kept in the save): Quartermaster, Sailing Master, Mate (two places), Boatswain,
Carpenter, Master Gunner, Surgeon, Purser, Cook, Cooper. A job nobody does (vacant, or its holder is dead, in the water or ashore) works at its WORST;
a green hand does it normally; a skilled one does it better (`Jobs`: quality q 0..1; worst at 0, normal at 0.6, best at 1). In the game now:
Quartermaster = crew courage; Sailing Master and Boatswain = sail power; Mates = how fast the crew wakes at the alarm; Carpenter = sea coming in
and leaks plugged; Gunner = reload; Surgeon = wounded heal in the fight; Purser = food and juice wasted; Cook = courage and rations eaten;
Cooper = how fast the food spoils. AUTO-ASSIGN gives every place to the best free sailor (a new game does it); an old save has no jobs until you assign.
**Calendar and food** (`Roster.day`, `Roster.food`, `Roster.tick`): game days run at the day length of the settings (a day = 2 to 32 real minutes) in
menus, shipyard and battle alike. Every sailor aboard eats a ration a day; with an empty hold his hunger grows and he dies at HIS limit (random 14 to 28
days, saved). The hungry fight weaker (up to -40% hp). Rations are bought in the shop (CONSUMABLES) and spoil a little every day.
**Scurvy**: a sailor drinks a bottle of lime and lemon juice a week (shop, CONSUMABLES). Without juice scurvy grows (weaker up to -30%) and kills after 63
days; with juice in the hold hunger grows only 2/3 as fast. Tests: `test/JobsTest.java`, `test/JobsBattle.java`, `test/JobsShot.java`.

## The food catalog (128 foods)
`res/art/food.json` + `FOOD_atlas.png` (cut from the food sheet; `Food.java` reads them, `gui:food_atlas` in index.json). Each food has `feed` (sailor-days per unit), `price` (gold per unit), `spoil` (share lost per day at a normal cooper), `c` (sailor-days of scurvy cure per unit) and a group (fresh, veg, fruit, live, dairy, salted, pickled, canned, dry, sweet, drink, spice, juice).
- The shop's CONSUMABLES tab sells the old ration and all of them, with a row of group filters. Lemon juice (`citrus`) and lime juice add bottles to the juice stock.
- `Roster.larder` holds the stocks by id (saved as `larder`). Each day every food spoils by its own rate scaled by the cooper (x2.5 with none, x0.4 with a master); the cook serves what spoils fastest first (live animals after fresh food, then what keeps, the old rations last); a cow feeds a crew of 20 for about a day and a half, a barrel of tins for months.
- Fresh food cures scurvy first (`c` per unit eaten); the juice only covers the gap, so a crew with cabbage or lemons uses less juice. Fresh food or juice also slows hunger by a third.
- Readouts (crew screen, battle hold) show total sailor-days of food. Test: `test/FoodTest.java`, screenshot `test/FoodShot.java`.
- Second pass: the higher-resolution sheet (names read from its labels: Madeira, perry, spruce beer, wort of malt, portable soup, albatross meat...) plus 15 pictures from the extra sheet (fillets, clams, fruit basket, salt and pepper bowls, spice jars, rum and wine barrels, pot of rice, the two juice bottles). Left out as not of the 1700s-1800s: the vegetable basket (broccoli) and the cutlery. Spruce beer and wort cure scurvy a little, as Cook used them.
- Third pass: the potatoes, sweet potatoes, leeks, lemons, limes, oranges, apples, plantains, mangoes, flour (a sack), rice, cornmeal and cassava (bowls) were redrawn by the artist on a separate sheet so nothing touches; corn on the cob is new.
- Atlas now made for the GL renderer (bilinear, no mipmaps): icons pre-shrunk to at most 112 px with premultiplied filtering, 6 px gaps between them, and the edge colour bled into the transparent pixels, so no neighbour's pixels or dark fringes show at the edges.

## Artillery forge (shipyard)

Shipyard -> "ARTILLERY FORGE". Design a cannon by dragging its barrel profile (click the outline to add a point, right-click/Del removes one), set bore, trunnion and metal (cast iron, bronze, wrought iron, steel).

The charge: pick the powder (gunpowder, smokeless, guncotton), drag the two powder markers to say WHERE in the bore it lies (the shot sits against its front end), and set the FILL (how much of that space is powder, shown as area in px2). Pressure = powder strength x loading density (guncotton adds a sudden spike); it is compared with what the weakest wall can take (Lame hoop stress against a pressure that is full over the charge and falls toward the muzzle). Shot speed comes from the charge's energy, the ball's mass and the windage.
The shot: set the ball's diameter (it must be smaller than the bore; the gap is the windage: a loose ball wastes power, a tight one can jam). Damage follows the ball.
Rated for: you tick which shots the gun may fire (round, heavy, chain, keg, bomb, carcass, bar). Stock rules: explosives only from the bombard (the mortars have their own shells), heavy shot only from guns larger than a culverin, and a gun without the rating refuses the shot. A new design is pre-ticked like its size suggests; you may rate it for anything.
In battle (forged guns only): a gun whose wall cannot take its charge BURSTS (chance per shot shown in the forge: none below 80% of the safe pressure, certain at 1.5 times); the gun is destroyed and the blast (sized by the charge) hurts your own hull. The shot can JAM in the bore (tight fit, fouling powder, kind of shot): a round shot just costs 5 s to ram clear, but an explosive shell that jams goes off and takes the gun and your hull with it. A shell can also go off inside the barrel when the pressure is hard (above ~20).
Casting costs quintals of metal (shop, GOODS tab) + gold + forge days on the game calendar; finished guns land in the cannon warehouse and in the yard's cannon list (slots 12..27). A design locks after its first cast (the charge and the shot too): COPY it to change it.
Metal looks: put `res/art/METAL_iron.png`, `METAL_bronze.png`, `METAL_wrought.png`, `METAL_steel.png`; the texture is bent around the profile. Without them procedural textures are used.
Tests (headless): `ForgeTest` (screen, stats, saving), `ForgeBattle` (ammo rules, bursts, jams). Known limits: forged guns cannot be sold, enemies never use them, the powder is not an item you buy (the cost is in the shot), the ball is always round (shapes later).

Ammo fallback: when the selected shot is one a gun cannot fire, that gun fires the last shot it used (if any is left in the hold); otherwise the nearest shot (by position in the ammo list) that it accepts and has stock of, a tie picked at random. Guns that accept the selection are unaffected.

Forge size: the work area is twice the 20-inch Rodman each way (340 x 110 px); such a gun costs a fortune in metal, gold and days (forge time is capped at a year). The WALL +/- buttons in the editor thicken or thin the wall (the selected point, or the whole barrel); you can also drag any point. Little powder = a weak lob (the forge warns); more powder = a harder shot but more pressure and a greater chance to burst, so thicken the walls where the weakest-place marker shows.

Bore and shot: type the BORE and SHOT diameters in their boxes (click, type, Enter; the +/- buttons still work). CUSTOM BORE gives the bore its own profile: drag the orange points (diameter and place), click the bore's edge to add one, right-click removes; typing a new BORE scales the whole shape. Each part counts: the wall is measured against the local bore (a wide chamber thins the wall), the powder's area and loading come from the bore where it lies, and the ball must pass the narrowest bore between the powder and the muzzle (its size is clamped to 99% of it).

Weights: the metal you pay for is the real amount, but the gun's weight in the game follows the stock guns (weight = culverin x (metal volume ratio)^0.5, so a Rodman-sized forged gun weighs under half the stock Rodman), recoil follows the shot (ball size x speed) instead of the weight, and the calibre grows slowly for big balls, so big guns can be carried and fired.

Names: a new design that shares a stock gun's name (the templates) is named 'Custom <name>' (then 2, 3...), so the forged and stock guns are never mixed up in the lists.

Shipyard resize: everything that is multi-selected (or the current selection of a tool) can be scaled together with the "Size -10% / +10% / x0.5 / x1.5" buttons (left panel, next to FLIP) or the menu. It scales about the middle of the selection: hull blocks, structures, paint, windows, balustrades, bands, masts (height and width), ropes and the places of cannons (cannons keep their size, so shrinking is refused when they would overlap or leave the deck). When the whole hull is selected the decks, beams and batteries scale with it. Refused changes say why; undo works. Test: `cp.yard.ScaleTest`.

Rows of cannons: in the Cannons tool, "REPEAT ALONG A SIDE BAND": pick the band with < > (or in the Side bands tool), set the distance between cannons (slider, -1/+1/-5/+5, "Tightest"; centre to centre, never below the port size + 2), then FILL THE BAND with the chosen cannon type. Places outside the hull and places that would overlap other cannons are skipped; "Replace" swaps the band's cannons for a new row and "Remove all" clears it. One undo step. Test: `cp.yard.RowTest`.

Orphan cannons: cannons whose type no longer exists (a forge design that was deleted, or a ship saved with forged guns in a game without them) are dropped when the ship is loaded or edited, instead of crashing the shipyard or a battle (`cp.yard.OrphanTest`).

## Remelting and cheaper casting
- Metal you already hold is used first when casting: you only pay the labour plus the shortfall (bought at the metal's price). The forge panel shows "from your stock" and "buy the other N q.". No stock is no longer a refusal; gold is.
- A cast gun melts back into 90% of its metal (iron, bronze = the copper alloy, wrought iron, crucible steel). Forge screen, left column: MELT 1 / MELT ALL take guns out of the cannon warehouse and put quintals into the hold (they are then sold in the shop's GOODS tab or reused for casting).
- ERASE (two clicks) works on cast designs too: every warehouse copy, finished guns on their way and queued jobs are melted, the design disappears, and ships that carried it lose those mounts.
- Test: `test/RemeltTest.java`. Headless only; the real window was not run.

## Importing and exporting ships
- Saved ships live in `~/CannonPool_gallery.json` (written on every save/delete); the open design in `~/CannonPool_yard.json`.
- Gallery screen buttons: **Import (choose files)** opens a file chooser (several .json at once; ships with the same name are replaced only if newer), **Import (~/CannonPool)** reads `~/CannonPool_save.json` and `~/CannonPool/*.json`, **Export (file)** writes the whole gallery to `~/CannonPool/CannonPool_export.json`.
- You can also drag .json ship/gallery files from your file manager onto the game window while in the shipyard; the gallery opens and imports them.
- Test: `test/ImportTest.java` (the shipyard polling). The file chooser and window drop need the real window, which I have not run.

## Draw depth (z) on every part
- Paint, balustrades, hull blocks / structures, side bands and windows each have a **DRAW DEPTH z** number (JSON key `d`). Higher is drawn later, so in front. In the shipyard type the number in the field (Enter or click elsewhere) or use -1 / +1 / Default. It is in the Look panel (hull, structure, band, paint tools), the Balustrade panel and the Windows panel.
- Defaults: hull and structures 0, bands 0, paint -1 (behind the hull) or +1 (in front), balustrades 3, windows 4. Old ships look the same. Equal numbers draw in the order hull, bands, paint, balustrades, windows.
- So paint now goes over balustrades when its z is above theirs (e.g. paint 5, balustrade 3), and paint or a structure can be put behind or in front of anything else. Range -99..99.
- Cannons, masts and rigging are not on this scale (they stay on top of the hull). Applies in the yard, the gallery pictures and the battle view.
- Test: `test/cpy/DepthTest.java`.
- The paint block limit is now 3000 (was 200).

## Window strips
- Windows tool -> **Window strips** (button at the top of the panel). Drag on the hull to lay out a row of windows along a line; the line can be angled, and **Add bend point** makes it a curve (up to 8 points). Drag the white dots to move or bend it, drag the line to move the whole strip. Windows whose middle is not on the hull are skipped.
- Settings per strip: width and height of each window, space between windows (type the number or use -/+), window style, mirror, **windows turn with the line** (each window tilts with the line; OFF keeps them upright), draw depth z, duplicate, delete. Up to 12 strips, up to 300 windows each.
- A strip is saved as a generator (`wstrips`), so changing a number re-lays the row; the windows exist in the battle view like any window (they break with the hull). Select multiple, flip, size and the ship mirror handle strips too.
- Single windows can now be turned too (Turn left / right 5 deg).
- Test: `test/cpy/StripTest.java`. The window pictures themselves are not drawn by the headless renderer, so the tilt was checked by numbers, not by eye.

## Metal textures for forged cannons
- `res/art/METAL_wrought.png` (your first picture), `METAL_iron.png` (rough black surface), `METAL_bronze.png` (the copper-gold), `METAL_steel.png` (brushed steel), from the second picture. The forge bends them around the barrels (the loader already looked for `art/METAL_<id>.png`). They were made seamless (large lighting gradients removed, edges cross-blended) and brightness-matched, 256x256.
- To swap one, replace the file with any square picture (same name); the scrollwork quarter was not used since it is a picture, not a tile.
- The wrought iron texture is tiled 2x2 (its grain and rust spots are half the size). Put your own METAL_wrought.png over it to change.

## Fix: empty sail tint
- A mast whose per-sail tint list had a null / empty entry (after resetting a sail's colour) crashed the shipyard drawing (ArrayIndexOutOfBounds in GfxMast). Such entries now mean 'no tint'. Test: test/SctTest.java.
- The sail Whiter / colour sliders store a null for every untouched sail; a null in those lists crashed loading the mast (Jx.arr) and drawing it (GfxMast), so a sail colour could never be set on a mast without tints. Both fixed; test: test/cpy/SailTintTest.java.

## Deck limit
- The most decks a ship can have is now 100 (was 16). Beams (now 800, was 100), walls (60) and stairs (24) are unchanged.
- The beam limit is now 800 (was 100).

## Hull pieces in the interior editor
- A hull can be cut into several pieces (e.g. a tough upper part and a floaty underwater part). Stairs may now cross from one piece to another.
- Interior editor, **HULL** tool: drag corners, sides or a whole piece, with no paint, rails or windows in the way. Same size/fold rules as the outside editor; a refused edit says why.
- **JOIN pieces** (hull panel): every corner within 16 px of another piece is snapped onto it, so the pieces touch and stairs can cross.
- Stairs also bridge a small gap (up to about 9 px) between pieces; wider gaps still read as "outside the hull".
- Pieces must still follow the usual overlap rules.

## Moving the whole ship
- Moving a group that contains the whole hull (box-select everything, drag) now carries the interior too: decks, beams, walls, beds, stairs and batteries shift by the same amount, so the interior editor no longer breaks.

## Forge: big guns scale like the stock ones
- The charge is now a volume (a gun twice as big carries eight times the powder), so a scaled-up gun keeps its shot speed instead of falling off.
- Bigger shot keeps its speed better, the damage curve for big shot is steeper, reload follows the bore, and gun HP grows with size.
- A culverin scaled ~2.75x lands on the Basilisk's numbers (damage 4.4 vs 4.2, speed 2.1, reload 4.5, HP ~250 vs 230).

## Ships that refused to load
- A ship that uses a gun cast in the artillery forge (slots 12+) was rejected whenever that gun did not exist in the game loading it (forge file lost or reset, ship from another save). That is why a ship could vanish from the gallery after an error. It now loads; the missing gun's mounts are dropped with the message "N cannon(s) of a gun that no longer exists were removed from the ship". Re-cast the gun and add it again.
- Junk after the ship data (a copy that took a bit too much of the file) is ignored by the importer.

## Saving: one file per ship
- Every ship is saved in its own file: `<home>/CannonPool/ships/<name>_<hash>.json` (a file is only rewritten when the ship changed).
- Saving never removes the file of a ship that is merely missing from memory (it failed to load, a gun was missing, a bad file...). Only an explicit delete removes that one ship's file; the names deleted are kept in `ships/_deleted.json`.
- The old `CannonPool_gallery.json` is still read (so nothing is lost) but no longer rewritten; the first save copies its ships into the new folder. Files you drop in `~/CannonPool/` are still imported.
- Export gallery still writes one bundle file (`~/CannonPool/CannonPool_export.json`).

## Iron I-beams carry far more
- Solid iron structural members are 3x stronger (stress) than before, and a thick iron beam spreads its load over a wider plate on the hull (up to 2.5x the bearing at the thickest, 24 px).
- Result (iron hull, thickest iron beams, weather-deck mount): a 20-inch Rodman needs about 2 beams instead of 6+; a forged gun with 4x the Rodman's recoil is carried with ~6 beams, and huge loads with a dense iron frame. Wooden frames and hulls are unchanged, so a wooden ship still just about takes a Basilisk.
- `StructTest` compares with the old JS numbers, so it now reports differences on designs that use iron beams (intended).

## Beams up to 48 px
- The beam thickness limit is doubled (24 -> 48 px); decks and walls keep 24. A beam thicker than 24 bears on the hull even wider (up to 4x at 48 px for iron), so the same frame carries more.

## Recoil of the biggest forged guns
- The kick of a forged gun grows with its shot, but is capped at about 380 x sqrt(caliber / 1.7) x sqrt(speed / 1.9): about 0.6-0.8 thousand (twice a Rodman) for a gun of the maximum size (it was 4-12 thousand). Small and stock-size guns are unchanged.
- With that, a maximum-size gun on an iron hull is carried by about 6 thick iron beams (ratio 0.82); the same gun needs a good deck under it (the weak spot in the test was a thin deck).

## Iron decks anchor the guns too
- Only beams used to count when working out how well a frame bears on the hull; the ends of decks did not, so a gun on a deck (a fat mortar, say) always failed at the hull wall however thick the iron. An iron deck now bears on the hull like an iron beam, and a thick iron plate bears wider (up to 4x at 24 px, 6x at 48 px).
- Test: a mortar 4x the size of a Basilisk (width 66) on iron decks: wall anchor ratio 6.0 -> 0.11-0.3; a 5.3x one (width 87) 0.16-0.41. Wooden decks are unchanged.
- Forged guns also kick 40% less on the frame (heavy carriage and breeching): a forged Basilisk-sized gun now kicks about 210 (a stock Basilisk: ~400).

## Forged guns fire safely at lower power
- The burst chance of a forged gun used to be the same at any charge, so a gun rated over its limit burst even on the weakest tap. The pressure now follows the charge (shot speed is 300 + 700 x charge, pressure goes with speed squared): the forge's burst number is the chance at FULL power; holding the button for less is safer (a gun at load ratio 1.4 bursts 52% at full power, ~0.5% at 80%, never at 60% or less). A shell going off in the barrel follows the same rule. Enemy ships fire at full power as before.

## The power bar waits for the reload
- The bar used to fill while every gun was still reloading, so a gun with a long reload (big forged guns) was already at full power when it became ready: it could only fire at maximum. Now the bar does not run while all armed guns are reloading (it says "reloading...") and starts from zero the moment a gun is ready, so any strength can be picked.

## Reload of the biggest forged guns
- Reload grows more slowly past a 20-inch Rodman (16): the largest bore now loads in about 19 (gunpowder) to 31 (guncotton) times a culverin's, at most 40, instead of 27-43+ (and far more with the old formula). Smaller guns are unchanged.

## Export / import of gun designs (testing only: `Forge.TEST_TOOLS`, set it to false for the finished game)
- Artillery forge, top bar: **EXPORT DESIGNS** writes the selected design (all of them if none is selected) to `~/CannonPool/guns/<name>.json`; **IMPORT DESIGNS** reads every file in that folder as new designs. Gun files can also be dropped on the window or picked with the import chooser: they are told apart from ship files. A design already in the forge (same name and numbers) is skipped. The file holds the outline, metal, powder, charge, shot and rating, not the slot or the cast count.
- Powder no longer slows the reload of a forged gun, and the cap is 32 (twice a Rodman). A gun's reload in seconds is this factor x the shot's own factor (round 1, bar 1.4, chain 1.3, heavy 2.2, keg 3).

## Reloads keep real time on a slow computer
- The game step is cut to 1/20 s (so below 20 fps the world runs in slow motion). The reload timers and the power bar now keep real time down to 4 fps: a 26 s reload takes 26 s even while a 280-gun volley drags the frame rate down. (A frame of the Lord of the Dead right after a full volley took ~150 ms in the headless test, without drawing anything.)

## Performance (first pass, headless profile of a 283-gun ship)
Measured with a sampling profiler on the Lord of the Dead firing volleys (no drawing), average frame 56 ms -> 21 ms, worst frame 1.9-3.0 s -> 0.47 s:
- Cannonballs skip every hull block they cannot touch (a bounding circle per block) instead of building the world outline of each one (was ~50% of the time).
- The structure solver no longer builds a dense 58 MB matrix: the banded matrix is assembled straight from the members (model rebuild 350 ms -> 80-200 ms). Results are identical (all 283 guns compared with the previous build: no difference).
- A gun's support check is cached for a given structure; the checks after something breaks are spread over frames (3 ms a frame); a gun that the cached check found comfortable (load ratio <= 0.75) skips the per-shot solve (hundreds of guns firing together used to stall the game for a second).
- Test helper: `ProfSample` (test/) profiles any ship file: `java ... ProfSample ship.json gun.json`.
- Still to do: the static ship picture is rebuilt when the hull is damaged (about 30% of the slow frames), and the first support check after a change.

## Iron supports wear far slower than wood
Each hard shot (support load above 0.8 of its limit) tires the weakest beam or deck under the gun. Solid iron now tires at 12% of the wood rate and can lose at most 40% of its strength (wood: 85%), so a thick iron frame carrying a big gun lasts many times more shots instead of giving way around the 5th. A gun loaded very near the limit still wears out eventually. Headless test only; the real window was not run.

## Aim lines (button "AIM LINES", top left next to GUI)
Toggles a dashed line from every armed gun (the ON ones in the guns panel) to a circle where its ball would come down. It follows each gun's real aim, ammunition, air drag, gravity and the sea surface, and ends on the first living block of an enemy ship (red ring) or the water (yellow ring). The lines show only while the power bar is charging (every armed gun, at the power on the bar) or while a gun is reloading (that gun only, at full power; reloading guns are fainter). With the button on and everything idle there are no lines. The enemy is assumed to stand still, and the +-1 degree scatter of a real shot is not drawn. Code: `cp/Aim.java` (the flight), `Battle.drawAim` (the drawing). Headless check (`AimTest`): the predicted landing matched the real shot within 3 px for the median gun of 260 (241 of 260 within 150 px). With 260 guns the lines cost about 6 ms a frame headless (only a fifth of the guns are re-traced each frame and the lines get fewer points). Real window not run.
The aim lines are thin (1 px, circle 4 px radius) and grow only a little as the view zooms out (scale 1/zoom^0.3, between 0.8x and 1.6x), so even at the widest zoom they stay slim.

## Sails and masts under cannon fire
- A ball goes through cloth: each sail it crosses (every sail of a mast, once each) leaves one hole and slows the ball by 1.5 to 10 percent (thicker sail and smaller ball = more). A sail needs about 30 holes (`Combat.SAIL_TEAR` = 0.035 of the sail per hole, was 0.12) before it is shot to ribbons; until then every hole costs it some drive (up to 70 percent at the limit) and up to 30 holes are drawn.
- A solid ball that breaks a mast goes through it too (it keeps 55 percent of its speed and can still hit what is behind). The mast is cut at the hit point: the top part of the pole, the crosstrees above the cut, the sails and the rigging fall as wreckage and a stump (`Mast.cutH`, with 35 percent of the mast's strength) stays standing without sails, yards or pennant. A hit near the foot (lower than 12 percent of the mast) takes the whole mast. A mast that survives the hit still stops the ball as before. Fire shots cut the mast at the hit point too.
- Hull blocks still stop the ball as before. Headless test only (`SailHit`): 21 balls to wear out a sail of the Lord of the Dead, a mast hit cut at 60 percent of its height left a stump of that height and a sail-less, yard-less shape, a foot hit removed the mast. `BreakTest` (which replays the JS reference) now shows differences on masts and ropes because this behaviour is new on purpose.

### Aim lines, accuracy pass
The lines now follow the frame time the machine is really running at (`Aim.step`, smoothed): the real balls move once per frame, so a slow frame makes them drop more, and tracing them at a fixed 60 fps was visibly off at 20 fps. They also stop where the real ball would stop: at an enemy gun (the same size test as the game), at a mast pole, or at a hull block, using the real ball's radius and the same sub-steps along each move. Headless check on the Lord of the Dead against a second ship 7000 px away (`AimTest`, `AimOne`): median 13 px, 90% within 270 px, which is the +-1 degree scatter of a real shot at that range; one gun traced with its real launch direction landed within 53 to 225 px at 60 and at 20 fps. What is still not in the lines: the slowing of a ball by the sails it crosses and the enemy moving.

## The mouse marks the highest point of the arc
Every gun now raises its barrel so that the highest point of its ball's arc lies in the direction of the mouse from the gun (`Game.update`, `Ballistics.apexElev`). With no air drag the barrel elevation is atan(2 tan(angle to the mouse)) whatever the power; for guns with air drag the angle is found by bisection at full power (cached). The ball lands about twice as far as the mouse. Each gun's own limits (minimum 5 degrees, maximum elevation, forward-only guns) still apply, so a very high mouse is capped by the gun. Headless check (`ApexTest`): mouse and highest point agreed within 0.2 degrees (11.31 / 11.51, 17.74 / 17.91, 7.13 / 7.27) except where the gun's maximum elevation capped it.

## Mast hit chance
A ball that crosses a mast pole now only strikes it with the probability (`Combat.mastP`):
P = [Phi((x_r - x_aim)/s_z) - Phi((x_l - x_aim)/s_z)] x [Phi((y_top - y_aim)/s_y) - Phi((y_bot - y_aim)/s_y)]
s_z = R tan(s_azimuth + s_wind + s_roll), s_y = sqrt((R sec^2(phi) s_elev)^2 + (2 g R^2 / (v^3 cos^2(phi)) s_v)^2), Phi = standard normal CDF.
Units are game pixels (g = 980 px/s^2). R = horizontal distance from the muzzle to the mast, phi and v = the ball's launch elevation and speed. Sideways the mast is its pole width plus the ball's radius around the ship's centre line (x_aim = 0); upward it is the mast from its foot to its top (or to the stump top) and y_aim is where the ball crosses it. s_roll = |ship angle| + 0.2 x |roll speed| of the shooter (at most 0.08 rad). The constants (rad, `Combat.SIG_*`): s_azimuth 0.012, s_wind 0.006 per unit of wind speed, s_elevation 0.006, s_v 4 percent of the muzzle speed. A ball that misses the roll goes on (it can still hit what is behind), and it is not asked again for the same mast. On the Lord of the Dead's 24 px mast with a 36-pounder ball: about 76 percent at 1000 px, 30 percent at 3000 px, 12 percent at 6000 px. Sails and the hull are not rolled, only masts. The aim lines no longer stop at a mast (only at guns and hull blocks).

## Heavy balls plow through the hull, sails fall in rags
- A fast, heavy ball no longer stops at the first gun, mast or hull block it destroys: it keeps the energy it did not use (`Combat.passF`, punch-through budget `Break.lastLeft`) and goes on into the next planks, so a heavy gun can cut a hull in two instead of leaving a scratch.
- A sail now needs many more holes to give up (the mast's tear is shared by its sails, up to 60 holes shown). When it does, each sail falls as its own cloth body, torn in two ragged halves (`Combat.tearHalves`), instead of one rigid sheet. Holes have shorter, frayed rims.
- Sail holes: the rim is drawn in the sail's own colour and only along the parts of a hole's edge that are not inside another hole, so overlapping holes merge into one ragged hole (the cloth itself is cut with the union). Each hit also throws a few cloth shreds (`Combat.clothShreds`, reuse of the splinter particles with `drag`): small rags in the sail's colour that flutter and sink slowly.
- Sail holes keep the first look (light rim + torn flaps); where holes overlap, the rim line and flaps are skipped inside the other hole, so they merge into one.
- Sail holes, realistic version: a hole is a 16-point ragged outline; its rim is a frayed band of the sail's own (tinted) colour, slightly lighter, with loose threads hanging from it. Bands are skipped where another hole already removed the cloth, so overlapping holes merge. (Replaces the star flaps.)

## Ropes rip, cloth tears by ammo
- Ropes: a hit rope no longer disappears. It stretches out along the push of the ball for 0.15-0.25 s (drawn bent and thinning, `Body.RopeRt.snap`), then rips (`Combat.updateRopes`): the rope is gone and the two ends whip back as frayed tails with loose fibres (splinter particles with `drag`).
- Sail holes now depend on the shot (`Combat.tearStyle`, `addHoles`, hole = `{u,v,r,seed,sail,length,angle,width,born,growth,maxGrowth}`): round shot = clean hole that frays and widens; chain = tall diagonal slits (x2.2 tear); bar = wide horizontal gashes (x2); mortar bomb = four vertical ribbons; carcass = round holes that keep widening (burn); Rodman/Mallet/Jaivana = crater (x4); a very big ball (r >= 20, the Heavy Rothman) = big hole, +0.2 tear and the sheets/tacks tied to that sail rip (it flaps loose). Style 7 (canister/grape: ten small punctures that run together) is ready in `addHoles` but no ammo uses it yet.

## Loose ropes (hanging, falling)
- A rope that loses an end no longer vanishes or stays static. When the planks it is tied to are destroyed (`End.host`), its mast is shot away, its sail is gone, it is torn by a hit or it snaps from tension, it becomes a `World.Dangle`: a verlet chain (4-16 points, gravity, slack allowed) pinned to whatever it is still tied to (the ship, so it swings with it; or the wreck of the fallen mast, so it is dragged down with it) and free at the loose end.
- A rope with both ends loose falls and floats/sinks in the sea, then fades (9-13 s). Anchored loose ropes stay until the ship sinks. At most 160 loose ropes at once (`Combat.updateDangles`, `checkRopes`, drawn in `SceneView.dangles`). Rope rips (hit) make two such halves instead of the earlier whipping tails.
- A rope tied to the ship at one end and to a falling mast wreck at the other pulls the wreck (spring + damping, `Combat.updateDangles`): the wreck is held and swings for a moment, then the rope rips somewhere along its length when it is over-strained (`ripDangle`, with fibres): two loose ropes, each still tied at its own end.

## Interior editor: decks are cut to the hull like side bands
- Moving a deck no longer gets refused because part of it would stick out of the hull. On release (`YardInt.release`, `deckSegments`) the parts outside the hull are cut away and the deck goes on where the hull goes on: a deck that crosses a gap in the hull becomes two or more decks (same wood, thickness and curve), each at least 10 px long. A piece that reaches both hull walls is `full` again, so it keeps following the walls (the length adjust is unchanged). It is refused only when nothing of it is inside the hull, when a bed or stair on it would be left without floor, or when the pieces would exceed the deck limit. Test: `test/cpy/DeckTrim.java`.

## Damage rebalance: massive balls split the hull (`Combat.cleave`)
Specs as they stand: a hit does `dm = ammo.dmg x clamp(speed/650, 0.25, 2.6) x ammo.hull x gun.dmg` (enemy x0.75) to the block it lands on; the speed factor stops at 2.6, so before this a bigger or heavier ball did no more than a faster small one. `Break.punch` then tears a dent/tunnel (depth by `dm` and speed squared, max 640 px), and a ball that smashes a block or comes out the far side goes on with the energy left (pass-through).
New: a ball whose mass is at least `CLEAVE_MASS` (6; Basilisk heavy shot is 5, Heavy Rothman 7.9) also breaks the hull girder where it lands: a vertical strip as wide as the ball (0.85 r each side) is destroyed from the point of impact up and down, as far as `2.2 r sqrt(K/4e7)` (K = mass v^2 / 2) and as far as the energy pays (each block costs 35% of its hp, budget K/700, at most 140 blocks). That separates the ship's parts (the integrity check makes the cut-off part wreckage) so a Heavy Rothman shot can cut a galleon in two. `Combat.CLEAVE = false` switches it off. Test: `HeavyHit`.

## Cannonballs only vanish under water
A solid ball that hit something used to be removed once its age passed 4 s (so a ball on a long arc vanished the moment it hit). Now it stays: it rebounds, drops off the hull, falls into the sea and is removed WATER_LIFE (10 s) after it went under (it fades in the last 2 s) - the same countdown as a ball that missed. Explosive and incendiary shells still go off on impact. Safety: a struck ball is removed after 40 s at most, and after 6 s when more than 700 balls exist. Test: `BallLife`.

## Structure openings and room zones (interior editor)
- Structure blocks (castles, poop deck...) are hull blocks, so decks may now run from the hull into a structure and back; a deck keeps following the hull like a side band.
- **Opening tool**: click the edge of a structure to open a stretch of its wall (`"open": [[edge, t0, t1]]` in the block). Drag the two end points along the edge; Shift+click an end point to close it. At sea the stretch is carved out of the hull (`Openings.carve`); an opening facing down with only sea below is a hole to the outside. Mirroring remaps openings by geometry.
- **Room zones**: `rooms` list (`x0,y0,x1,y1,type`) with types in `Design.ROOM_TYPES` (kitchen, cartography, quartermaster, dining, captain, armoury, sick bay, store, crew quarters, other). Pure data for now: they are shifted/mirrored with the interior and drawn in the editor.
- Future: doors (assets pending), crew entering through openings, sailors falling through a hole, room-driven features.
- Test: `test/cpy/OpenTest.java`.

## Interior modes: BUILD and ROOMS
- `YardInt.mode`: **build** (hull shape, decks, beams, bunks, stairs) and **rooms** (beams hidden and not pickable; walls, room zones, hold stores, wall openings). Walls are now made only in rooms mode.
- Room catalog `Design.ROOM_TYPES` {id, name, required}: required = galley, captain's quarters, hold, ballast, bilge/well; the rest are optional (gun deck, manger, wardroom, quarter gallery, cockpit, surgeon, purser, bread room, boatswain's and carpenter's stores, cartography, quartermaster, dining, crew quarters, other).
- Hold stores are **batteries** (`batts`), edited by the rooms-mode "Hold stores" tool (it reuses the hull editor's battery handlers) and given a `kind` (`Design.STORE_TYPES`: grand magazine (required), hanging magazine, filling room, shot locker, spirit room). Existing batteries keep working (kind empty).
- Missing required rooms/stores are listed in the panel and info text (`YardInt.missing`); sailing is NOT blocked yet, so older ships still sail.
- Ballast: the room type exists and is required; its stone texture/drawing waits for the textures.

## Rooms as polygons; beds inside rooms
- A room zone is a free-form polygon (`rooms[].pts`, up to 40 corners; old rectangle rooms still load). Draw it corner by corner and click the first corner or press Enter to close it; a toggle in the Rooms panel switches to rectangles. Select it to drag corners or move it.
- Bunk beds can only be placed or moved inside a sleeping room (crew quarters, captain's cabin, wardroom, quartermaster's room, cockpit): `YardInt.sleepRoomAt`. Ships made earlier keep their beds (nothing is checked on load).
- Bunk beds are ~20% smaller (`Nav.BED_W/BED_H` 66 x 71).
- Planned, not built: hammocks, kitchenware, furniture (rooms will hold them), rooms enclosed by walls automatically.

## Furniture sprites (planned use: rooms)
`res/furniture/*.png` are full-resolution flat front-view sprites; `furniture.json` gives the in-game size of each (w, h in game px) so they are drawn scaled down at draw time, in proportion to the crew (48 px = 1.7 m, about 28 px/m). Anchor: bottom centre (the hanging mess table: top centre). Not used by the game yet.

## Room register, camera glide and furniture
- Rooms mode: a **REGISTER OF ROOMS** in the left panel lists every room; clicking one opens ("locks") it: the camera glides smoothly to frame it (`YardInt.focusRoom/tick`; wheel or panning cancels the glide) and the furniture list appears. "Leave the room" glides back to the whole ship.
- Furniture (`Furniture.TYPES`, `Design.Furn`, list `furn`): flat front-view sprites `OBJ_ART Furn_<id>` (res/art/OBJ_furn_*.png), full resolution, drawn at game size in proportion to the crew (48 px = 1.7 m). Placed on a floor/deck inside the opened room (the hanging mess table hangs from the click point); click a piece to move it; Del removes; F mirrors the next one; mirror/shift of the design handle them.
- Cost: each type needs materials from the player's stock (`Roster.metal`: wood, ceramic, iron, bronze). The shop sells **oak planks** and **crockery** in GOODS next to the metals. `YardInt.settleMaterials` keeps the stock equal to start - cost(furniture): placing charges, deleting/undo refunds. Prices/costs are first guesses (`Furniture.TYPES`, `Shop.build`).
- Not yet: furniture riding a deck that is moved, rooms with required furniture, room-driven crew behaviour.
- Test: `test/cpy/FurnTest.java`.

## Fire on ships (particles)
- A burning block, mast or gun now shows a real flame instead of puffs: `Fx.burn(x, y, size, dt)` keeps one persistent particle shot and feeds it every frame. Layers: warm glow, dark smoke (behind), flame body (additive, yellow to orange to red), white-hot core, licking tongues, rising embers. Three size tiers (0.8 / 1.15 / 1.6).
- `Combat.updateFires` only pushes `{x, y, size, dt}` into `World.flames` (the size ramps up as the fire starts and down as it dies out); `SceneView` hands them to `Fx.burn`. The game's random numbers are consumed as before, so battles are unchanged.
- Particle count adapts to `Fx.live` (fewer particles when many fires burn). Preview: `test/FireShot.java`.
- Planned: wind lean, fire on sails, fire inside rooms (galley) using the same emitter.
- Carcass shells use the same flame: a small one (size 0.5) trails the shell in flight and keeps burning where it lies, dying down over about 9 s, until the sea countdown starts (`Game` projectile loop pushes into `World.flames`). The fires it sets on a hit (block, mast, gun) use `Combat.updateFires` as before. Four size tiers now: 0.5 / 0.8 / 1.15 / 1.6.

## Fire spread (`Combat.spread`)
- Every `spec[3]` seconds a burning place looks for fuel within `spec[2]` px (the reach grows with the fire's strength, which ramps up in the first 2.5 s and dies down late in its life). Chance per candidate = 0.38 x flammability x (1 - gap/reach)^1.2 x direction x wind x wetness x strength; at most 2 new fires per look.
- Direction: flames climb (above the fire x1.7, level x1, below x0.35). Wind: downwind up to x1.5, upwind down to x0.6 (`World.wind`). Wet: nothing under the sea catches, and the first 30 px above the waterline is x0.4 (spray).
- Fuel: hull blocks by their timber's `flam`; masts (sails, tarred rigging) x2.2; blocks that burnt out are `charred` (x0.12). **Iron does not burn**: iron blocks and every gun never catch fire (`Combat.noFuel`), neither by spread nor by a carcass hit.
- Test: `test/FireSpread.java ships.json [windDir windSpeed]` prints the fires and charred blocks every 10 s.

## Crew firefighting
- `Squad.fireDuty` (every 0.5 s) looks at each burning hull block. A block needs 3 crew (2 once the fire is past half its life); the nearest free sailor on the same walkable area takes the job (`Crew.canFightFire`: standing or on watch, stamina > 0.4, hp > 40%, no foes). At most max(2, 35% of the awake crew) fight fire at once. Crew walk the stairs to the burning block.
- **Hull fire**: they chop the burning piece with their weapon (`Crew.chop`, damage = block hp x 4.5% x weapon factor x skill x stamina, through `Combat.hitBlock`); the burnt-out piece is thrown into the sea. Weapon factor: axe 1.5, two-hand 1.3, blunt/sabre 1, polearm 0.7, rapier 0.5, dagger 0.4, other 0.35.
- **Interior fire** (block inside a room, e.g. the galley): they throw **wet sand** instead (0.2 of the fire per throw, every 0.9 s, x skill x stamina). One sand is taken from the stock (`Roster.metal["sand"]`, 8 at the start; the shop sells "Sand (a barrel)" in GOODS). Without sand they chop.
- **Stamina**: a swing costs 0.045 / job endurance (`Jobs.ENDURANCE`), a throw 0.02. Skill helps. Regen 0.025/s idle, 0.07/s asleep. Tired crew (below 0.4) stop and rest until they recover.
- Optional room `lightroom` (Magazine light-room, lamp passage) added to `Design.ROOM_TYPES`; the magazine-fire battle options (wet screens, flooding the magazine) are NOT built yet.
- Test: `test/cpk/FireCrew.java ships.json [1]` (1 = fire inside a room around the block).

## Doors in walls
- Rooms mode, tool **Door**: click an interior wall (partition) to cut a doorway (`Design.Wall.DOOR_H` = 58 px tall, crew are 48 px) with its foot snapped to the nearest deck surface (within 18 px). Shift+click a doorway closes it. Walls shorter than 64 px, and overlapping doorways, are refused.
- Stored in each wall as `doors: [[t0, t1], ...]` (fractions of the wall from a to b), so mirroring and shifting a design need no extra work. Moving a wall's end point removes its doors (the fractions would no longer fit); moving the whole wall keeps them.
- `Nav.walled` only blocks at the solid stretches (`Wall.solid()`), so crew and stairs/bed reachability see the doorway. Drawn as a gap in the planking with a lighter frame post at each end.
- Not yet: closing a door (stopping fire/smoke, e.g. for the magazine), door sprites, doors in the outer structure openings.
- Test: `test/DoorTest.java`.

## Wall openings erase the border (changed)
- An opening ({edge, t0, t1} on a structure block) no longer cuts the planking out of the hull. It **erases the wooden border (rim) along that stretch**: `Openings.apply` puts a vertex at each end of the opening on the convex parts and marks the edges between them as `inner` (the same flag as a join between two hull pieces: no rim is drawn, `Nav.rimDist` ignores it). `Body.expand` does both, so the editor and the game agree. The old carving is kept in `Openings.carve` behind `ERASE_BORDER` (true = erase only).
- The crew walk on decks and stairs, and the hull rim never blocked them; the erased stretch also frees the 6 px rim for bunks and furniture. A dedicated "pass from structure to deck outside" route is not built.
- Tests: `test/cpy/OpenTest.java` (border erased), `test/OpenShot.java prefix [ship] [1|0]` (renders the sea scene zoomed on the opening).
- The editor no longer paints a dark strip over an opening; a thin cyan guide with the two end handles shows only while the Opening tool is selected.
- Openings work on **any hull piece**, not just structures, and are bigger by default (about 90 px, or the whole edge if shorter). Where two pieces touch ("two hulls together"), an opening on the shared line erases the border of **both** pieces (`Openings.segs/apply`, test `test/OpenSeg.java`). Drag the end points to make it as long as you need.

## Doors: placement fixed
- Bug: the click position along the wall was read from the wrong value, so doors could land anywhere (on the roof). Now the door's foot stands on the floor right under the click (the nearest deck or hull floor below it, never the roof); its height is the headroom there (up to 58 px, at least 40, else the click is refused with "Not enough height for a door here"). Doors only go in upright walls. Test: `test/cpy/DoorEditTest.java`.

## Touching hulls: the seam is no wall
- Where two hull pieces touch along a shared line (even with different materials), the line between them no longer counts as an outline: `Openings.seams` finds the overlapping stretches and `Body.expand` marks them `inner` (same as an opening). So `Nav.rimDist` sees no wooden rim there: bunk beds, furniture, walls and stairs may stand across the seam without the "clear of the hull rim" refusal. The pieces keep their own material, hp and look. The outer border is unchanged. Floors/headroom already used the union of the pieces.
- Test: `test/SeamTest.java`. Test aids for diagnosing a ship file: `cp.yard.SailWhy ship.json` (the yard's own status text) and `test/SailRun.java ship.json` (battle run, no input).

## Ammunition by physical size
- `Data.SHOT_PHYS`: radius (m), mass (kg) and 2D stack area per piece for the projectiles (round, heavy, chain, mortar, carcass, bar, Rodman, Jaivana, Mallet's; the powder keg keeps its old size). Scale 26 px = 1 m (`Data.PX_PER_M`). Balls: count = floor(area x 0.906 / (pi r2)) (hexagonal packing, 9.4% empty); chain and bar from their stack area (`Data.packCount`). A 1 m x 1 m space holds 80 round shot and 1 Mallet shell.
- The ammo "unit" is still one round shot, but each item's size in `AMMO_META` now comes from the table (heavy 2.2, chain 1.7, mortar 7.2, carcass 4.3, bar 3.5, Rodman 17.2, Jaivana 5.2, Mallet 55.7 units) and a battery holds area / 8.79 px2 units (it was 60 px2: a store now holds about 7x more). Structures (area / 160) and the base racks (60) are unchanged. The Batteries tab and the Rooms-mode store panel show the area in m2 and what a store holds of each kind. All stores still feed one shared pool.
- Not built: shot that shifts with the roll (`F = m g sin(theta)` along the deck), a loose Mallet shell smashing through partitions, per-store contents (shot lockers vs magazine). Ask for them next.
- Doors: a doorway that does not stand on a floor (an old door, a wall that moved) is marked with a red ring in Rooms mode and listed in the panel; Shift+click with the Door tool to remove it and place it again. Test: `test/AmmoPack.java`.

## Powder kegs are mines; the ORDERS panel; defaults; ropes
- **Kegs are never fired from a gun** (`Data.accepts` refuses `AMMO[3]` for every gun). A keg stays an item in the shop, warehouse and hold (it has no hotbar slot any more). A crewman takes one from the **grand magazine** (a battery of kind `magazine`; `Squad.magazineNode`), carries it on foot to the end of the weather deck on the chosen side (`Squad.railNode`, same walkable piece), and throws it over (`Crew.M_KEG`, `Crew.kegWork`, `Combat.throwKeg`). It costs one keg from the stock; the sailor tires a little. No magazine / no way up / no kegs: the order is refused with the reason.
- The thrown keg is a **mine** (`World.Mine`, `Combat.updateMines`): it arcs, lands, floats and bobs on the surface (4 minutes), and explodes (`Data.MINE_BLAST` {95, 150, 2.4}) when a hull piece of a ship of another team touches it. It is drawn with the `BallBarrel` sprite.
- **ORDERS panel** (button right of AMMO, bottom of the battle screen; panel on the left above the hull gauges): KEG OVER THE BOW, KEG OVER THE STERN (up to 6 queued), CALL ALL HANDS / STAND DOWN. Bow = the side the ship faces. More orders (flood the magazine, wet screens, fire teams) will go in this panel.
- **Defaults**: aim lines and the ammo belt are on when a battle starts.
- **Ropes**: a loose rope that was still tied to a plank or mast lets go and falls when that plank breaks away or the mast goes (`Combat.anchorLost`). Loose ropes now **sink** (tarred rope does not float): the water drags them but they keep going down and vanish when out of sight.
- Tests: `test/cpk/KegTest.java ships.json`, `test/cpk/RopeFall.java`, `test/OrdersShot.java ships.json out.png` (renders the panel and clicks it).

## Boarding rules (new)
- Boarding is allowed any time the enemy is afloat and within boarding range (`Raid.ALONG`); the old "enemy under half hull" condition is gone. The BOARD button (was RAID) shows whenever a target is in range. (`Raid.MAXHP` now only makes a crippled ship stop running.)
- If the enemy deck is higher than ours (`Raid.climb`), only sailors holding a **boarding bill** (`boarding_bill`, a special hooked short axe, main or off hand) can climb; the rest stay and a message says so. Same-height decks: everybody can jump.
- New game stock has 16 bills; sailors 8..15 get one in the off hand. The bill sprite in `WEAPON_atlas.png` is a placeholder.
- Future: the enemy boarding us, and both sides meeting/fighting en route (not built; enemy AI never boards).
- Tests: `BoardRule` (args: out shipIdx enemyIdx; `x 1 0` gives a climb case). `CrewRaid` capture check fails with or without bills (pre-existing scenario issue, not investigated).

## Weapon atlas update
New sheet added to `WEAPON_atlas.png` / `weapons.json`: `cavalry_sabre`, `katana`, `claymore` (plain greatsword) and a `chain` prop (unused so far). Existing weapons untouched; new ones are in the starting stock. Stats are first guesses.
- **Chain whip** is now a weapon (blunt family, 1 hand, 1.8 m reach, 14–26, fast) flagged `risky` in `weapons.json`: a sailor with skill below `Crew.CHAIN_SAFE` (0.6) has a chance per swing (up to 40%, falling with skill) to lash the nearest mate within reach, or himself, for 80% damage. Experienced sailors never backfire. Sprite is a procedural hanging chain (placeholder).

## Day/night jump fix
`SkyState`: the sun and moon used to be switched off/on abruptly at 19:00 and 06:00 while half visible. Their paths now continue below the horizon so they fade. Test `SkyJump` scans the 24 h and reports the largest step of any sky value (0.05 max, was a pop of ~0.6).
- Sky shader: the body that lights the clouds (sun or moon) was a hard switch at sun visibility 0.05; now blended by visibility (`wS`), so cloud lighting no longer jumps at dusk/dawn. Shader not compiled in the headless test.

## Speed-up button
`>> 1x/2x/3x` next to AIM LINES in the battle HUD (click cycles). The whole simulation (Game.update, scene/particles, the world clock, the time of day) runs that many steps per frame at the normal step size, so physics stays stable; paused (hold/crew screens) and after the battle ends it is 1x. Test `SpeedTest`: 10 s at 1x vs 3x gives 3x the world time and ~2.6x the distance. Not saved between battles (resets to 1x).
- Speed fix: one-shot inputs (furl click) are applied only on the first sub-step. `SpeedTest` also checks that gun reload runs 3x faster.

## Hammocks
- New interior tool **Hammock** (next to Bunk bed): `Design.Bed.hammock`, saved as `"hammock": true`. One sailor each (`Bed.cap()`; a bunk bed still holds 4), 56 px wide, needs 50 px of headroom and a deck or the roof no more than `Nav.HAM_ROPE` (120 px) higher above each end: two ropes (the normal rope picture) tie it to that ceiling and are drawn in the editor. Hammocks may stand 20 px apart; they must be in a sleeping room like bunks.
- Crew assignment goes through `Nav.slot(design, i)` / `Nav.capacity(design)` (bed index + tier), so mixed bunks and hammocks work. Sprite: `OBJ_hammock.png` / `OBJ_ART.Hammock` in `index.json`.
- Not built yet: hammocks swinging with the ship, and falling when their ceiling breaks (the sea scene does not draw interior beds at all). Tests: `HammockTest`, `HamShot` (screenshot, compile with `PFont`). `IntShot` was already failing before (it predates the sleeping-room rule).
- Future plans: see `ROADMAP.md`.
- World names: see `WORLD.md`.
- Map layout/generation instructions: see `MAP_SPEC.md` and `project/map/`.
- Final mapwright export of the world chart (all layers 2400x1600): `project/map/export/`; validate any new export with `python3 project/map/check_export.py DIR`.

## Port art (res/art/ports/)
56 cut-outs from the two port sheets: 25 textures (`tex_L_*` large, `tex_S_*` tileable) and 31 props (doors, window, crate, barrel, cart wheel, sign, plank, post, fence, stone arch, trees, rocks, bushes, grass, ivy). Re-cut from the transparent-background sheet (no white fringes). Catalogue in `ports.json` (pxm 26, id/file/kind/tileable/w/h/tags). Port scenes themselves are not built yet.

## Main menu art
`Menus.main()` uses `GUI_menu_bg.jpg` (parallax follows the mouse), `GUI_menu_title.png` and `GUI_menu_plank.png` (tinted green/red for Play/Quit, brighter on hover, nudged when pressed). If the art is missing it falls back to the old panel buttons. Test: `MenuShot` (needs test/PFont.java).

Main menu, hotspot mode: when `GUI_menu_full.jpg` (the whole mockup, title and planks painted in) exists, the menu draws it as-is and puts invisible click areas over each baked plank (`Menus.HOT_Y/HOT_H`, in mockup pixels); a plank only darkens while pressed. Delete that file (and its `menu_full` line in `res/art/index.json`) to go back to the separated title/plank art.

Main menu, layered planks: `GUI_menu_full.jpg` is the mockup with the plank areas darkened; `GUI_menu_btn_0..7.png` (Play, Shipyard, Shop, Hold, Crew, Controls, Settings, Quit) are drawn over their slots (`Menus.HOT_Y`, centre x 836 in mockup pixels), rest raised 3-4 px, darken a bit under the mouse, sink and darken more when pressed. To change a plank, replace its png (and w/h in `res/art/index.json`).

Gold frame: `GUI_frm_l/r/m.png` (cut from the two-frame sheet). `Ui.panel` (corners + rails) and `Ui.plate` for buttons at least 110 x 30 (stretched caps) draw it over the wood; smaller buttons keep the old brass edge. `Ui.frameBox`/`frameBar` are the helpers; delete the three `frm_*` entries in `res/art/index.json` to go back to the old brass look.

Menu skin (gold ornament sheet): `res/art/GUI_gold_sheet.png` is used by `Ui.frameBox` (panels: corner scrolls + rails), `Ui.frameBar` (hex bar for buttons 110-440 wide and 30-64 tall, and for wide short title panels). Wide rows (shop/crew lists, settings) keep the plain brass plank. Text is measured with the real font advances (`Ui.textWidth`, `fitSize`, `clip`), so button labels shrink and row texts are cut with ".." to stay inside. `test/MenuAudit.java` screenshots every lobby screen (`MenuAudit outPrefix`, needs test/PFont.java).

Font spacing fix: the letter "f" of the UI font (res/font/ui.fnt, id 102) has its body in the right half of its box, so words looked broken ("de faults", "le ft"). Its xoffset/xadvance were changed to -9/14. If the font is regenerated, re-apply this (original line: xoffset=0 xadvance=24).

Ornate plates: `res/art/GUI_plates.png` (brown / red / green plates, 425 x 211 each) drive `Ui.ornate`: every `Ui.panel` and every `Ui.plate` at least 110 x 30 now draws one (green and red buttons use the green / red plate; selected and hovered ones are tinted). The wood is tiled from a small patch (alternate tiles mirrored), the rails are stretched, and the centre shell and side ornament keep their size. The earlier gold hex/corner frame code (`frameBar`, `frameBox`) is still there as a fallback if the plates picture is missing.

Ornate plates, edges: the plain rail parts are now tiled (`Ui.tileX` / `tileY`, one small source strip repeated) instead of stretched; only the corner scrolls, the shell flourish and the side ornament are drawn once at their own size.

Ornate plates, sides: the left and right trims are cut from the top rail turned a quarter (`Ui.railSide`), so they are as thick as the top and bottom ones. `Ui.panelsDrawn` / `platesDrawn` record what a frame drew, and `MenuAudit` prints any button (110+ px wide) that touches a panel's gold trim; keep it silent when you move things. Rows in the Shop, Crew and Play screens were moved inward (about 22 px from the panel edge) for that reason.

Ornament kit: `res/art/GUI_kit.png` (cut from the parts sheet, white background removed; brown / red / green stacked 280 px apart) is now what `Ui.ornate` draws (`Ui.kit`): corners, the top/bottom strips (end curls + plain rail tiled + flourish at full size), the side ornament repeated down each side (a whole number of copies, each stretched a little to fit), and a wood patch repeated with every other tile mirrored. The older `GUI_plates.png` path stays as a fallback if the kit picture is missing. Panel frame scale is capped at 0.36 in `Ui.panel` (about 20 px of trim); raising it needs the rows moved further in (`MenuAudit` will say).

- Ornament kit re-cut from the transparent PNG (no white fringe); Ui.kit source rects tightened to the new bounds. MenuAudit is clean.
- Neutral plates (ship rows, Reload ships) use the grey wood so they stand out from the brown panels.
- Kit joins overlap more (rails and side pieces tuck under the corners) so no gaps show.
- Main menu: the mockup (full picture + plank cutouts) is parked behind Menus.MOCKUP_MENU=false; the main menu now uses the same panel + plates as the other screens. Art files are kept.
- Panels use darker grey wood (buttons lighter grey); main title panel enlarged so CANNON POOL sits inside.

## Ports (walkable, side view)

The harbour uses the battle's own sky, sea and ship renderer: your ship is the shipyard's current design, floating in a real World (Game.initPort / portStep), held at its mooring; the far hills are drawn into the scene's `back` layer so masts pass in front of them. The captain is the same CrewRig figure and CrewAnim walk/idle as aboard, scaled by `PortScreen.Z` (2.1) with the whole harbour. The ship is measured (half length, draft) and the sea bed west of the pier is dredged to its keel (`PortGen.dredge`), the ship lies clear of the pier end, and the camera may pan left past the map edge to see all of it.
- Main menu > **Visit a port** opens Port Aurelia: a side-on island strip (sea, pier with your ship, beach, hills, a flat town stretch, a cliff with a lighthouse). Walk with A/D or the arrows (Shift runs); stand at a door and press E (or click the prompt): Shop, Tavern (crew), Warehouse (hold), Shipyard; the pier end says "Set sail" (goes to ship choice). Esc inside any of those returns to the port; Esc in the port returns to the menu.
- A port is one file: `res/art/ports/port_<id>.json` (shore / cliff positions, base height and hills, town stretch, pier, trees, and the list of buildings with wall / roof texture ids, door position, awning, sign, chimney, stock props). Add its id to `res/art/ports/list.json`. Same file + seed = same island.
- Code: `cp/port/PortDef` (data), `cp/port/PortGen` (terrain heights, flat plots under buildings, tree / rock / bush scatter), `cp/app/PortScreen` (drawing, walking, doors). The port sheet art is registered as `port:<id>` (Art.parse reads `ports/ports.json`).
- Earth and sand use the pebble texture tinted (no dedicated dirt / grass textures yet); the moored ship and the captain are drawn in code for now.
- Tests: `test/PortShot.java` (screenshots, walking limits, door actions), and MenuShot covers the menu round trip. Headless only; the real window was not run.

## The walking captain (helm mode / captain mode)

Hull doors: Interior mode, **Hull door** tool (click the hull's edge where a floor or deck reaches it; click a door again to remove it). The hull edge is solid from every angle: the captain gets through it only by a door (walk out through it, or jump in from outside at the door's height) or by the hatch stairs to the weather deck. Doors are drawn on the hull side and saved as `hdoors` {x, y, face}.

Climbing and falling (captain): **jump** is **Space** by default (remappable). It is real physics now: gravity, steering in the air, decks are solid from below and landed on from above, the hull's planking blocks him sideways, and walking off the end of the weather deck drops him. Hands (a box above the head, in front) grab: the free end of a deck is a **ledge** (he hangs; W / jump hauls him up, S lets go) and a ratline (hands only, never the feet; jump between ratlines, or hold S to crouch and reach a low or flat one). Space on a rope jumps off it, S + Space lets go; A near-flat ratline is monkey bars: he hangs below it by his hands and swings along it with A / D (S drops). S + Space on deck goes over the rail (boarding bill, wall climb). Falls over ~70 px hurt (0.8 hp/px) and can kill.

Sword attacks (on foot): Q overhead cut, E slash, R thrust, T backhand cut, F rising cut, C pommel strike (all remappable); the left button still slashes (W + click overhead, S + click thrust). A weapon without one of these uses the nearest attack it has. Controls are now in separate worlds (tabs At the helm / On foot / Shipyard): the same key may do one thing at the helm and another on foot (e.g. F furls at the helm, rising cut on foot), clashes are only flagged inside one world, and on foot the ship's action on a captain key is switched off. Walking has its own keys (Walk left/right, default A/D).

The wheel sits on the flattest spot of the stern 40% of the weather deck, on a small level helm platform (legs reach down to a sloped deck), and the captain's feet snap to that platform while he steers. The wheel is small (about a third of the captain's height).
- The player's ship now has a captain (`Squad.captain`, a `Crew` in mode `M_PLAYER`; he is not in `Squad.crew`, so the brain, orders, raids and fire duty never touch him). He starts **at the helm**, where everything is as before (A D sail, F furl, hold the mouse to charge and fire).
- **H** (rebindable: CAPTAIN group in Controls), the **AT THE HELM / CAPTAIN** button next to ORDERS, or a click on the wheel takes or leaves the helm. Taking it only works at the wheel ("Walk to the wheel...").
- **Captain mode**: A D walk (Shift runs), **W / S** climb or go down stairs (stand on the hatch and press S; the walkable graph is `Nav`, the same one the crew use), and the **left button is the sword**: click = slash, W + click = overhead cut, S + click = thrust (the weapon's own attacks; a blow lands on the nearest boarder in front). In this mode the mouse does not charge the guns and A D do not steer or furl.
- **The wheel** is drawn at the stern of the weather deck (auto-placed for now: `Squad.makeCaptain`); the wheel turns with the steering. **The hatch**: the top end of every stair that comes out on the weather deck gets a slightly raised plank frame (`ShipView.hatches`), so stairs placed in the shipyard are the hatches.
- **Below deck** the player's ship is drawn as a cutaway while he is down there (`Squad.showInside`: dark hull with decks, beams, walls, furniture, bunks and stairs; `ShipView.cutaway`), and the crew who are awake show.
- **Death**: a cannonball that hits the captain kills him (like any sailor) and ends the battle ("THE CAPTAIN IS DEAD"). Boarders treat him as a defender.
- Not done yet: wheel and hatch placement tools in the shipyard (the wheel is auto-placed), a real captain sprite (uses crew figure 3, `Crew.CAPTAIN_FIG`), block / dodge, captain hit points beyond the one-hit rule, walking onto an enemy ship, the captain walking in ports from the ship. `Squad.CAPTAIN` (or `-Dnocaptain=true`) switches him off.
- Test: `test/CaptainTest.java` (helm / captain controls, walking, the three sword attacks, down the hatch and back, the cutaway flag, helm only at the wheel, death ends the battle). Headless only; the real window was not run. Two older tests fail with or without the captain (CrewRaid "ship was captured", CrewRules "drowns about 30%").


Hold & warehouse: each kind of ammunition has one slider, left = all in the warehouse, right = all in the hold ("40% warehouse - 60% hold"); dragging moves balls between the two (the hold's space limit still applies).


## Captain rig (baked animation frames)
The captain is drawn from frames baked from a cut-out rig made from his painted parts (`tools/rig/parts`; layout and twist settings in `res/art/captain/rig_layout.json`). `tools/rig/rig_bench.html` is the bench (open it in a browser: joints, walk, run, arm sweep, twist / blend / patch sliders, export). `tools/rig/bake.js` bakes one steady cycle of walk (38 frames) and run (21); `tools/rig/bake_actions.js` bakes the poses taken from the game's own pose tables (`CrewAnim`): idle, guard, block, hit, climb, hang, air (jump / fall, indexed by vertical speed) and the six sword attacks (overhead, slash, thrust, backhand, rising, pommel; the frame follows the attack's progress u). Frames (about 280, 17 MB of PNG) live in `res/art/captain/rig/` and are listed in `captain.json` with the hand point and the weapon angle per frame (`rig.counts` gives the frame count of each action). `CaptainSprite` picks the frame; walk / run follow the stride phase (one cycle = 2*PI, run plays at 0.70 of the phase rate because its stride is longer); climb and hang anchor the hand on the rope (`grip`), everything else stands on the feet. The rig's arm is one piece (no elbow), so sword poses use the shoulder plus a share of the elbow of the game's tables; the ready pose holds the arm forward. Still on the older painted poses / puppet: stairs (use the walk frames), dead.  `test/CapWalk.java` writes walk / run screenshots and prints the speed.

### Crew characters (more rigs from character sheets)
Each character sheet (the 8-character side-view sheet in `tools/rig/chars/sheet.png`; the captain is one of them) becomes a rig: `tools/rig/slice_sheet.py` finds each character's head+torso, leg pair and arm, cleans the white fringe, splits head / torso and thigh / boot, and aligns every part's joint to the captain's layout (`chars/pivots.json`). `tools/rig/build_bench.py` builds the bench with a Character menu; `tools/rig/bake_chars.js` bakes every character's full action set (same walk, run, idle, guard, block, hit, climb, hang, air and six attacks) at half size into `res/art/chars/<id>/` + `chars.json` (about 33 MB of PNG for seven characters). `CaptainSprite.drawCrew` draws a crew member from character `fig mod number of characters`; anything without frames (dead, swimmers) still uses the old front-facing puppet. New sheets of the same layout drop in: run the slicer, rebuild the bench, bake. `test/CharShot.java` draws every character through the game's sprite path.


### Climb and attack poses (revised)
Climb is an alternating reach-and-grab cycle: one arm reaches high and grips while the other pulls down, knees lift alternately. The climb frames' hand anchor is a fixed point (`hx=ax`, `hy=ay-H`) so the body is not dragged by the moving hand. Attacks use a wind-up, fast lunge strike and follow-through with a planted split stance; poses are in `tools/rig/rig_template.html` (`ATK`, `ACT.climb`).

Thrust, backhand, rising and pommel set the blade angle per key (14th value in the pose rows) instead of deriving it from the arm: thrust blade horizontal, backhand a downward-rearward cut, rising an upward cut, pommel a reversed blade with a punch.

### Two-handed swords (rig)
Frames with the `t_` prefix (`t_walk`, `t_run`, `t_idle`, `t_guard`, `t_guardO` (longsword Ochs guard), `t_block`, `t_hit`, `t_air`, `t_slash` (Zornhau), `t_rising` (Unterhau), `t_thrust`) have both hands on the grip: the near hand holds the blade at the baked angle and the far arm is solved so its hand lands on the second grip. `CaptainSprite.rigPick` uses them when `Crew.main.family == "twohand"`, else the normal frames. Climb, hang and the other attacks fall back to the one-handed frames. Polearms are not covered yet. Bench: tick "Two-handed sword"; baker: `tools/rig/bake_twohand.js`; hook test: `test/TwoShot.java`.

### Animator (attack animations editor)
The bench page (`tools/rig/rig_bench.html`) has an **Animator** card: create / duplicate / delete attack animations (the built-in six one-handed and five two-handed attacks are in the list as editable animations), set the first and last key (plus optional keys in between), pose a key with the Joints sliders and the body / sword sliders or by dragging the sword on the figure (tip = angle, line = grip offset), tick two-handed (the far hand follows the grip), preview with Time / Play. **Export all** gives a JSON (`cannon-pool-attack-animations`); `tools/rig/bake_custom.js anims.json outdir` bakes every animation of an export for the captain and the crew. `playsAs` says which game attack an animation replaces (`new` = a new attack that needs game code).

### Applied Animator export (user_anims_v1)
The 12 animations in `tools/rig/anims/user_anims_v1.json` are baked (`node bake_custom.js anims/user_anims_v1.json /tmp/out`) and replace the attack frames for the captain and all crew: 1H overhead/slash/thrust/rising/pommel, "1H compact slash" plays as `backhand`, 2H `t_slash/t_rising/t_thrust/t_backhand/t_pommel`, and `t_finisher` ("2H Finisher thrust"). Durations come from the export. The 2H finisher is attack variant 6 (`Crew.startSwing(6)`); nothing triggers it yet.

### Interior drawing follows the ship's tilt (fix)
`GfxInside.beds` (bunks and hammocks) and `furniture` built their sprite quads from the hull frame's x/y scale only, so they sat right on a level ship and slid out of place as it pitched or rolled; they now use the whole hull frame (`aff`). `Gfx.line` also scaled thickness by the frame's x component (shrinking toward a hairline with tilt), now by its length, which fixes decks' edge lines and stair stringers. Test: `test/BedTilt.java`.

### Tilt physics inside the ship (first version)
`cp/Loose.java` (stepped from `Squad.looseStep`, runtime only, never saved): gravity turned into the hull's frame by the ship's angle. Furniture rests until the slope passes its friction (~29 deg), then slides and falls; hanging pieces (the mess table) swing from the deckhead like hammocks, falling pieces tumble, wooden walls stop sliding things. Bunks are bolted until about 62 deg or past sideways, then tear loose. Hammocks swing on their ropes (damped pendulum, kicked by the ship's angular acceleration, `GfxInside.beds`). Anything that leaves the hull where there is no planking is lost to the water; where there is planking it bounces. Crew: `Crew.slopeF` (uphill slow, downhill quick) and `Crew.slide` (steep floors slide them). Tests: `TiltTest`, `BedTilt`. Overboard items raise a splash. Hull damage: a piece that strikes the hull (side, or the bottom/top when tipped) records an impact = size/100 x (speed/100)^2; above `Loose.IMPACT_MIN` (120) `Squad.looseStep` calls `Break.punch` on the planking there, with damage 0.35 x impact (20..400), so a cask or bunk at speed breaks planks and a sea chest or a slow slide does not. Not done: loose items (cutlery) on furniture, falling items damaging crew, crew stumbling in combat.

### Furniture: ten new pieces and what furniture does
New sprites (`res/furniture`, sliced from the user's sheet; sizes in `furniture.json` and `Furniture.TYPES`): carver armchair, chest of drawers, lowboy side table, secretary bookcase, tilt-top tea table, wing chair, dressing table, tall chest (highboy), side chair, writing table.
- **Seats** (armchair, wing chair, side chair; `Type.seat/comfort`): a tired sailor on watch walks to a free chair (`Crew.takeSeat`, modes `M_SEAT`/`M_SIT`, `Squad.seats()`), sits (`sit` frames, baked with the legs drawn in front of the body: animation flag `legsFront` in the Animator export/bake, `tools/rig/anims/sit.json`), and recovers stamina faster (comfort x1.0..2.0, x1.25 with a table beside him). One sailor per chair; the alarm, a hit, or a chair that slides or is lost gets him up.
- **Cover** (secretary, highboy, galley dresser 0.5; cask, chest of drawers, sideboard 0.35): `Squad.coverBetween` cuts the hit chance of pistol shots across it when it stands between shooter and target on the same deck; a piece that has slid or fallen no longer covers.
- **Storage** (`Type.storage`, `Furniture.stowage(design)`): stowage units each chest or cupboard holds. Only counted so far: nothing in the hold/Roster uses it yet.
Test: `test/SitTest.java`.

### Ship analysis (float test) feedback
`Analysis.analyze(d, rig, ctl)` reports progress (phase and 0..1) and can be cancelled. `Yard.analysis()` runs it on one worker; a new edit cancels the running test and replaces any waiting one (they no longer pile up), and during a drag a fresh test starts at most every 0.35 s. The info panel's first line always says what is going on: `Float test | [#####.......] 42%  gust on the rig  0.3 s` while running, `Float test: up to date (took 0.2 s)` when done; an old result is marked `OLD RESULT (re-testing NN%)` and sailing stays disabled until the test is fresh. `test/AnTime.java` times it (about 0.04..0.4 s on the shipped designs).

### Shipyard frame time (was 20-30 ms, now about 7 ms headless)
Per-frame costs found with `test/YardPerf.java` (frame time plus a sampling profile): the info panel re-derived everything from the design every frame (about 9 ms: `Yard.infoText`, `YardDraw.drawBlueprint`), and `Batch2.tris` re-triangulated every concave polygon every frame. Now `YardBase.derive()` computes sync, hanging parts and batteries once per design change, and `Batch2` keeps a 600-entry cache of triangulations.

## Animator Pro (tools/rig/rig_bench.html)

The animator page has a timeline dock at the bottom (source: `tools/rig/animator_pro.js`; `python3 tools/rig/inject_pro.py` re-appends it to both HTML pages).

- **Timeline + curves**: click/drag to scrub (snaps onto keys), drag a diamond to retime a key, double-click to add one, drag a dot on a curve to change that joint at that key. Shift-click a channel name to see only that curve.
- **On the figure**: drag any limb to turn it (Ctrl = 5 degree steps), Alt+drag moves the body. Editing between keys makes a key automatically. A path shows the hand and sword tip with a diamond per key.
- **Flow easing**: new animation default. A smooth curve runs *through* the keys (no stop at every key); a key at a peak stays a peak. Per-key easing (flow/smooth/linear/fast-then-slow/slow-then-fast/hold) is exported as `keys[].ease`. Existing animations keep `smooth` and bake identically (checked frame-for-frame).
- **Preview**: loop on/off, 0.1x/0.25x/0.5x slow motion, "Baked frames" plays exactly the poses that get baked.
- **Editing aids**: undo/redo (Ctrl+Z / Ctrl+Y), copy/paste key, swap near/far, last = first (closes the loop), set a key to the guard or idle stance (so the cross-fade into and out of the attack is seamless), Save/Load `.json` file.
- Keys: Space play, K key, Del delete, Left/Right frame, Shift+Left/Right key, L loop, B baked, T path, O ghosts.
- **Timeline in seconds + END pin**: the ruler is in seconds with room to the right of the end; drag the orange END pin to lengthen or shorten the animation (keys before it keep their time in seconds, baked frames scale with the length, Shift = 0.01 s steps; it cannot go before the last inner key). Seconds up to 3, frames up to 60.
- **Frames between keys**: select a key and set "Frames to next key" (auto = evenly spaced). Fast snaps can get many frames, slow parts few. The timeline shows a tick for every baked frame. Export carries it as `keys[].framesToNext`; the baker writes each frame's time `t` into `meta.json`, `tools/rig/merge_bake.py anims.json bakedir` puts the bake into `res/art` (keeping `t`), and `CaptainSprite.prog` picks the frame nearest in time (frames without `t` keep the old even spacing). Loops (`cyc`, e.g. sit) still assume even spacing.
- **Wrist joint** (`handN`, `handF`): the fist is cut from the arm picture across the forearm (3 px overlap each side, so no gap opens), rides the end of the arm (including the arm's trailing bend) and turns on its own wrist joint. It is a normal joint everywhere: slider ("Near wrist"/"Far wrist"), drag on the figure, curve on the timeline, exported as `angles.handN/handF`, baked into the frames and moving the grip point. Older exports/libraries without wrist angles load as straight wrists; every pose in walk, run, idle and the built-in actions keeps the wrist straight, and with the wrist at 0 the grip points bake exactly as before (the fist itself is now drawn rigid instead of sheared in a fast swing). "Sword follows wrist" (on by default) turns the sword with the near fist while you drag it. Re-bake (`bake_custom.js`) and `merge_bake.py` to bring wrist poses into the game.
- **Export options (Animator card)**: "Export all" (all animations as JSON text, as before), "Export selected" (only the chosen animation, saved as `<name>.json`) and "Download all as .zip": `anims.json`, `animations/<name>.json` for each, and optionally `frames/<name>/<name>_NN.png` + `meta.json` (baked at scale 1 or 0.5, same files `bake_custom.js` writes). The zip is stored, so it is about 12 MB with frames and tiny without ("with baked frames" off).

## Campaign (first slice)
- **Play** now opens a choice: **Campaign** or **Sandbox** (the old ship-choice / duel / fleet / endless screen, unchanged). "Visit a port" is gone from the main menu: ports are reached from the chart.
- **Campaign start**: at sea, at night (21:30), no opponent ever spawns (`Game.PEACE`). The ship is the saved ship called **Schooner** (build the small one-decker in the shipyard and save it with that name); if there is none, the first ship is used and a note says so. State is saved in `~/CannonPool_campaign.json` (Continue / New campaign).
- A yellow **arrow** points to the ship's *cartography room* (room type "cartography" painted in the shipyard). Leave the helm, walk in, press **G** (rebindable: "Use") to study the chart. The first visit gives the basic chart. A ship with no cartography room gets a CHART button at the top instead.
- **Chart** (`MapScreen`): safe waters (danger 1-2) drawn, the rest fogged. Click a port to see the route (found through safe water only) and the days it takes (110 chart units a day), then *Set sail*. Only ports with a harbour made (today: Port Aurelia) can be entered; the others say "no harbour yet". In the port, "Set sail" returns to open sea at that port.
- Chart: the Mapwright "Gale Tor" export (`project/map/gale-tor/`: world.json, danger, land mask, regions, heightmap; the heightmap is kept for exploring the mountains later). The game uses `res/art/map_data.json` (grid of danger 0-5, seas, lands, ports with docks) and `MAP_chart.jpg` (the unlabelled parchment chart, 1000 px). The basic chart shows safe waters and their coasts; everything else is blank until the ship goes there (`Campaign.seen`: the route and the port you arrive at are discovered).
- Not built yet: encounters, wind/drift at sea, hazards in dangerous waters, the schooner design itself, other harbours, travelling on the chart as an animation.

## Shadows (first step)
`cp.draw.Shadows`: the sun or moon (from `SkyState`, by the time of day) sweeps each ship's hull silhouette along the light direction and cuts it at the sea line, so every ship throws a slanted shadow into the water, longer and flatter when the sun is low, flipped from morning to evening, fainter by moon. One convex polygon per ship per frame (~3-10 microseconds for a duel, measured by `ShadowTest`); the hull's convex hull is cached and rebuilt only when the outline changes. `Shadows.ON` switches it off. Not built yet: shadows on decks/other ships, ports, islands and land, point lights (lanterns, fire).

## Performance notes
- Profile with JFR: `./build.sh ProfGame` builds the duel, then `java -XX:StartFlightRecording=filename=p.jfr,settings=<1 ms ExecutionSample> -cp out/cp:res:out/gdx.jar:out/jbox2d.jar ProfGame` and `jfr print --events jdk.ExecutionSample`. (Test builds use StrictMath, so sin/cos look slower there than in the game.)
- Aim lines were 31% of a duel frame: every probe walked every block of the foe and recomputed each block's bound (a checksum of its points). Now the foe's block circles are read once a frame (`Aim.Foe`), and the sea height for aim lines comes from a per-frame 4 px lattice (`Water.surfaceYFast`, error 0.005 px; physics still uses `surfaceY`). Aim is now ~7%; duel frame 3.9 -> 3.3 ms.
- Hull-damage hitches: a damaged hull rebuilt every band piece of every block; `Bands.Cache` (per ship drawing) now reuses the pieces of blocks whose points did not change (same mesh, checked by `BandCache`; rebuild 3.8 -> 1.8 ms). The aim probe uses a grid over the foe's block circles (`Aim.Foe`, same answers as the plain scan, checked by `TouchGrid`). Frames over 25 ms in the 7400-frame duel: 28 -> 5; average 3.9 -> ~3.0 ms.
- Next, in order: buoyancy (`Body.stepBody` calls `surfaceY` per strip; it must stay exact for the JS-reference tests), mast/cloth mesh building every frame (`GfxMast.mast`, `Batch2.tris`), the remaining rare 100+ ms frames (JIT warm-up and big breaks: `Break.integrity`, `Struct.gunSupport`, `Inside.checkSome`).

## Shadows (second step)
- Sea shadows are soft now: `Batch2.fanSoft` draws the swept silhouette as a fan with per-vertex alpha (strongest at the sea line, fading with depth, feathered sides).
- Shade on the ships: `Shadows.shade` sweeps every sail outline (collected by `GfxMast.SAILS` into `ShipView.sails` while the masts are drawn) along the light and cuts it to the hulls it falls on, so a sail shades its own deck and any other ship behind it. The hull part used is only the part below the waist of the deck line (`lowPart`), so shade never spills on the sky at bow and stern. Drawn into `SceneView.shade` after the ships.
- Cost: about 0.04-0.1 ms per frame for a duel (`ShadowTest`). Everything is behind `Shadows.ON`.
- Not done yet: ports/land occluders, point lights at night.

## Lights and ship-on-ship shade
- `cp.draw.Lights`: point lights (cannon flashes, burning ships, explosions) as soft glows drawn additively into `SceneView.add`; at most `Lights.MAX` (8) per frame, `Lights.ON` switches them off. They are brighter at night (`Lights.dark(hour)`). Lamps and candles later: `scene.lights.add(x, y, r, intensity, r, g, b, life)` with a long life, once per frame or with a long `life`.
- Ports: at night `PortScreen.night()` tints the harbour and lights the windows (lit pane plus glow).
- Ship-on-ship: `Shadows.shade` also sweeps each whole ship (hull and sails) along the light onto the lower hull of every other ship. Light does not cast shadows on the sky: shade only lands on hulls, decks and the water column.
- Not done: shadows cast by the point lights themselves, port ground/building shadows from the sun.

## Port Aurelia, remade
- `ports/port_aurelia.json`: 21 buildings along a 9,000 px harbour (shop, tavern, warehouses, shipyard, houses with different walls and roofs, lighthouse at the end), a 700 px pier.
- `PortScreen.distantTown`: two hazy layers of a town climbing the hills behind the main street (parallax 0.55 and 0.78): houses, roofs, towers, lit windows at night.
- Next: the island of Ostra behind the town, walked on the real heightmap (about 30 min across, free smooth depth with W / S).
- Buildings are 1700s-1800s town houses now: 2-4 storeys (a floor is ~125 px, the captain 100 px), a window row per floor, string courses, balcony over the door, cornice. Sizes live in `port_aurelia.json` (w 300-640, h up to 350).
- The captain in the port is the real painted one (`CaptainSprite.walker`: walk / run / idle frames with the same blend as aboard), feet on the ground. A cobbled street runs in front of the town (`PortScreen.lane`) and he walks on it.

## Port editor (F4 in a port)
- `cp.port.PortLayout`: a port as pieces (patch = tiled or 9-patch texture, pic = sprite, rect, gable roof, label board, lighthouse, smoke, stocks); each a box in world px (x left, y height of the bottom above the sea, w, h), layer 0-3 (3 = in front of the captain), margins L R T B in picture px kept at scale k. JSON: `{"format":"port-layout-1","pieces":[...]}`. `PortLayout.bake` makes the procedural town into pieces (about 460 for Aurelia, 44 KB).
- `cp.app.PortEditor`: F4 opens it (bakes on first use). Click to select, drag to move, 8 handles to resize, Tab cycles; keys: arrows pan, Shift+arrows nudge (Ctrl = 10 px), Del, C copy, F flip, `,` `.` layer, `[` `]` stacking, K J tile scale, 1-4 + - 9-patch margins, V colour, 9 0 opacity, L label text, A door action (shop / crew / hold / yard), G snap, Z undo, B re-bake, F5 save, F6 load, F8 back to the procedural town. The palette on the right lists every port texture and the special pieces.
- Files: `~/CannonPool_port_<id>.json` (your own; wins) and `res/art/ports/layout_<id>.json` (written too when run from the project; the shipped default). Door pieces with an action make the doors the captain can use.
- Tests: `LayoutTest` (baked town looks like the procedural one, JSON round trip), `PortEditTest` (pick, drag, resize, margins, copy, delete, place, save, load).
- Notes: N puts a sticky note where the pointer is, type the text, Enter ends it (select a note and Enter edits it); notes show only in the editor and travel in the saved file, so they tell me what to change. The editor opens only while `Forge.TEST_TOOLS` is true (never in the Steam release).
- Not yet editable: the terrain heights and street, the pier, the hazy background town (stage 2).

## Ground layers
- The land is drawn as a cross-section (`PortScreen.landLayers`): grass blades on top, then sand (low beach) or dirt, rocky soil, stone, darker rock below. Textures `S_ground_*` were cut from the reference strips the user supplied (seamless horizontally, 290 KB together). The seabed keeps the old pebbles.
- The procedural houses no longer have the balcony (it had no door to it); balconies come back when you place them in the editor.
- Materials: wood in the port is the plank texture now (`PortScreen.wood`, `woodBar`: pier posts, rail posts, shipyard stocks, name boards). Metal is a wrought-iron texture `S_iron_wrought` (21 KB) used by the new `railing` piece (spear-topped bars, rails, scroll rings; palette entry "new railing") for balconies.

### Texture blending
Ground layers now melt into each other: each lower band fades in over 16 px (`Batch2.texFade`, per-corner alpha), and beach sand crossfades into dirt by height. Patch pieces in the editor have a `feather` (Y / H keys, 4 px steps) that fades their rim into what is behind. Seabed/shoreline still abrupt.
Update: ground bands are 2.3x deeper (about 117 px each) with a 40 px blend, and the seabed now uses the same layered sand/rock ground (tinted by depth) instead of pebbles, so shore to seabed has no hard edge.

### Ground shader
`res/shaders/ground.frag` draws all the ground (port, seabed) in one pass: sand, dirt, rocky soil, stone and dark rock blend per pixel by depth below the surface, height above the sea and noise, so the strata wander and never show a seam. The strips are short, so each is sampled twice with smoothly changing random shifts and cross-faded (no repeating rows). `Batch2.ground(...)` emits the columns (run "@ground"), `GdxRenderer.drawGround` binds the four pictures. `SoftRaster` has a CPU copy of the same maths for headless screenshots. The real GLSL was compiled and rendered with Mesa (llvmpipe) through a Python harness, not in the libGDX window. If the shader fails to compile the ground falls back to plain dirt. The four strips were trimmed (their drawn edges removed) and made seamless.
Ground shader, second pass: each picture is sampled at two scales (own size + 0.42x, cross-faded in patches) so pebbles come in several sizes; every second patch is mirrored (UV mirroring); macro shading multiplies broad light/dark patches and a warm/cool drift over the whole ground. About 16 texture reads per ground pixel: fine on a desktop GPU, the thing to lower first if a weak GPU struggles.
Ground pictures dirt / rocky / stone now cut from the user's own painted port cross-section (made by them), trimmed, made seamless, 128 colours.
New texture S_quay_wall (painted harbour stone, from the user's painting) for the cliff retaining wall; also available in the editor palette.
Palette pieces cut from the user's painting: P_beam_post_a/b/c, P_beam_mast (crane pole, transparent), P_pilaster_b, P_pilaster_tall (church).

### Port Workshop (stand-alone editor)
`tools/port_editor/` builds a single HTML page (about 400 KB, no game needed): `test/DumpPort.java` writes `port_data.json` (ground heights, pier) and `baked_layout.json` (the procedural town as pieces), then `python3 tools/port_editor/build.py DATA_DIR OUT.html` embeds them with small copies of every texture and prop. It reads and writes the same `port-layout-1` JSON as the in-game F4 editor (which stays dev-only). The published page can send the layout to Claude through its `db` capability or save it as a file.

### Default door and shipped layout
- The default town door is now the double plank door `P_door_double` (`prop_door_double.png`, 200x259), used by the procedural town (`PortScreen`), `PortLayout.bake`, and every door in the shipped layout.
- Port Aurelia's default layout is the hand-edited one at `res/art/ports/layout_aurelia.json` (455 pieces). `~/CannonPool_port_<id>.json` still overrides it. `PortEditTest` sets the shipped file aside (it needs the procedural town) and restores it on exit.

### Port Aurelia mirrored: sea, pier and lighthouse on the right, the island runs on to the west
- The island is now ~165k px long (the chart's Ostra at this latitude, ~360 px per chart px). Everything of the old town was shifted right by `origin` = 152000 (`port_aurelia.json`, `layout_aurelia.json`); the terrain noise is measured from `origin`, so the old stretch is identical.
- New `PortDef` fields: `origin`, `mount` (low hills in the wild west), `cliffAt`, `cape`/`capeX` (the headland falls to a beach), `wildR` (generator props are drawn left of it even with a layout), `seaRight` (sea, pier and ship berth on the right).
- The lighthouse is back on the cliff (old position); the headland falls to a beach and the pier runs out to the right. The ship moors right of the pier end; the sea bed there is dredged to at least 1000 px (twice the draft for huge hulls) and extended under the hull (`PortGen.extend`).
- `PortGen.PIER_H` is 44: the boards stand above the highest wave crest. The far hills end at the coast instead of showing a seabed strip.

### Feet on the ground
- Sprites bend their legs onto the ground (`CaptainSprite.picture`): the frame is cut into a mesh and from the hip down each vertex follows a `Ground` function (forward distance -> ground offset, at most 20 px), so on a rise the front foot is raised and the back foot lowered. Port: `PortScreen.footGround` samples the terrain under each foot (a drop over 40 px is an edge, not ground). Battle: `Crew.slope()` (the stair / floor edge he is on) gives a straight line through his feet.
- Port captain: his height equals the ground (a step up or a walk down a slope is exact), a drop makes him fall under gravity (no gliding), and a face steeper than `Nav.MAX_SLOPE` stops him. The cape now falls to exactly the pier height so the boards join the ground.
- `Crew.hitBox()` is the body box for ball hits (a crouching or sitting sailor is lower). `FootTest` covers the walking, falling and slope screenshots.

### Hull wall, floors under guns, hatch frames, port tilt
- The hull rim is a wall: a sailor in the air cannot cross it (`Crew.inHull` / `Crew.wallGap`) except at a hull door or an opened stretch of wall, and a deck end inside the hull cannot be grabbed from outside (`tryLedge`). Boarders only land on the enemy weather deck, walking crew only use the stair graph, so stairs, doors and openings set in the interior editor are the only ways in. `HullWall` covers it.
- `ShipView.deckUp`: a gun standing on the weather deck, a gun deck or the hull floor tilts with that floor's slope (before: weather deck only). The raised frame of a deck stair opening (`hatches`) lies on the deck's slope.
- Side-gun ports tilt with the band's bend by default (`Mount.tilt`); the Cannons panel now has a "Port follows the band's bend: ON / OFF (level)" button for the selected side cannon.

## Interior editor layout, breaches and splinters
- Left panel: MODE (BUILD / ROOMS), then TOOLS as a two-column grid of short names with the active tool's full hint under it. Material and thickness show only for deck/beam/stair/wall/select, deck shape only with a deck selected, beds only with the bed tools, room zones only with the room tool. CREW and ACTIONS stay at the bottom.
- A hull breach (`Body.voids`, carved by shots) counts as a `Crew.wallGap`, so a shot-away side is no longer a wall.
- Flying splinters (`Break.splinterHurt`) hurt crew they strike: damage grows with area and speed squared; slow (<130 px/s) or tiny chips do nothing. A splinter hits once and loses most of its speed.
- Splinter harm is per timber (`Break.woodHarm`, stored as `Splinter.dmgK`): density^0.6 x Janka^0.5 relative to English oak, x1.6 for spear (needle) woods, x0.55 stringy, x0.8 shattering, x0.6 compressing. Lignum Vitae ~2.4, oak 1.0, white pine ~0.4.

### Background shimmer, gun carriages on a heeling ship, shadows, GL report
- `PortScreen.mountains` / `distantTown`: the ridge and ground samples now sit on a grid fixed to the layer's world coordinates (they were fixed to the screen, so hills and houses shimmered when the camera moved); houses read their height from the same function. The ridges got a lighter haze toward their foot.
- `GfxShip.cannon`: the carriage sprites (art0/art2/art3) and the barrel's pivot offset turn with the deck's up vector, so a gun on a heeling ship stays on its deck (they stayed upright and hovered). `test/GunTilt.java` renders the ship at 0 / +0.25 / -0.25 rad.
- `Shadows.ships`: the ship's shadow starts under the lowest wave beneath it, so a wave trough no longer shows shadow on the sky.
- `GdxRenderer.report()`: on start the game writes `cp_gl.txt` (GL version, card, and whether the water, sky and ground shaders compiled, with their logs). If the sky, water or ground look flat on a machine, that file says why.
- `Menus.frame`: no full-screen menu background while the port scene is showing. It was drawn in the HUD pass, after the sky and the sea, so it covered both (the "sky" was the controls-screen picture, and the sea was hidden). The headless `PortShot` never goes through `Menus`, which is why it was not seen before.

### Neck cut (torso pieces)
The torso pictures kept 7 px above the neck's narrowest row, and those rows still held jaw, beard and hair that showed under the real head when it turned. `tools/rig/fix_neck.py` clears the rows above the neck and keeps only the neck's own width in the last 3 (the head picture reaches 9 px below the valley, so nothing opens up). Applied to `parts/torso.png`, `chars/*/torso.png` and the pictures inside `rig_bench.html`. The baked game frames (`res/art/captain/rig`, the crew frames) still carry the old neck until they are baked again from the bench.
- **Animator slider edits** (`animator_pro.js`, `edTouch`): with the playhead between two keys, moving a slider used to write the whole pose into the *nearest* key, overwriting that key's other joints with the blend shown at the playhead (so a head you had posed seemed to jump back). It now makes a key at the playhead, the same as dragging on the figure, copying the pose that is shown. `ensureKey` copies the pose with the flow easing (`evalNew`).
- **Joint layout per character** (`animator_pro.js`): moving a joint/piece in Edit joints used to be lost when you switched character (each switch reloaded that character's original layout). Switching now saves the layout into the character it leaves, and it is also kept in the browser (`cp_rig_layouts_v1`) so a reload keeps it. The new **Export layouts** button (next to the character list) downloads `layouts.json` for all characters, so the edits can be put into the repo (`res/art/captain/rig_layout.json`, `tools/rig/chars/pivots.json`) and baked.

### Leftover white in the parts
The background cut left near-white pieces in some part pictures: a white sliver between the bandana tail and the neck of three crew heads (ch4, ch6, ch7), and a few bright pixels on arms, torsos and one thigh. `tools/rig/fix_white.py` clears small near-white blobs (and a pixel around them); the three heads also got a second pass over the sliver's fringe. Applied to the part pictures and the copies inside `rig_bench.html`. Baked game frames carry the old pictures until they are baked again.
- **Stuck drags** (`animator_pro.js`): a drag ends as soon as a pointer move arrives with the button up (button released outside the window or over the dock) or the window loses focus; **Esc** cancels any drag and returns to Edit joints. (Switching Edit joints / Hold / Walk / Run / Arm sweep / Play back and forth was tested and always returned to a working Edit joints; this is a safety net for a drag that never got its release.)

### Rig bench: Move tool while posing
In Hold / animation modes the toolbar of the timeline dock has **Tool: Rotate / Move** (key M; Ctrl+Alt+drag moves while in Rotate). Move slides the picked piece (its children follow) and stores the offset in the key (`key.mv = {piece:[dx,dy]}`), blended between keys with the key's easing and baked with the frames. **Reset moves** clears the offsets of the current key. Edit joints mode still edits the base layout. `patch_move.py` adds the base hooks (`MV`, `cloneMV`, `world()`) to the bench pages; the rest is in `animator_pro.js`.

### The chart: smooth route, the ship sails, names on top, steering by hand
- **Route**: A* over the sea cells (keeps a berth from the coast, avoids rough water), then string-pulled and rounded (Chaikin, dropped if it would touch land), resampled every 5 units. Safe water is tried first; if there is no way, a route through rough water is made and marked red ("rough water"). `MapScreen.plan / Route`.
- **The ship sails**: Set sail moves the ship along the line in real time (120 units/s, Speed x1/x2/x4; 110 units = 1 day). Days, hour and the discovered waters advance as it goes; Stop holds the ship at sea; Close leaves it where it is. A port is entered on arrival; a port with no harbour only stops the ship.
- **Free sailing**: click any open water (a flag marks it) or steer with Arrows / WASD; sailing into a built harbour enters it. Sailing is not limited to the ports list any more.
- **Names**: all names are drawn after the ship and the line, with a light edge so they read on the dark hull.
- Not done: moving in depth (z) in the side-view sea and on land.

### Weather: storms, rain, lightning and 23 cloud kinds
- `cp/Weather.java` (plain data, `World.weather`): the water's danger 1..5 sets the **storm level**: 1 rain, 2 a few lightning strikes and a darker sky, 3 bigger waves (long swell + chop in `Water.baseWave`, `Water.waveK`), 4 and 5 more waves, lightning, wind (`Game`: windBase x `windK`). A sea is not always in a storm: it cycles fair -> building -> storm -> clearing; the chance of a storm rises with the danger, the storm is as strong as the danger. In the campaign the level is the chart cell under the ship (`MapScreen.dangerAt / coastAt`); the settings have a **Weather** option for arena battles (Fair, levels 1-5).
- Clouds by place: the chart's y gives a zone (north polar / temperate / south tropical), plus coast and hour. 23 kinds: cirrus, cirrocumulus, cirrostratus (halo), altocumulus, altostratus, stratus, stratocumulus, nimbostratus, cumulus, cumulonimbus, altocumulus undulatus, stratocumulus lacunosus, altocumulus lenticularis, asperitas, mammatus, arcus (shelf, roll), wall cloud, tail cloud, funnel cloud, banner cloud (with its peak), morning glory, polar stratospheric type 2 (nacreous), plus the fog bow (shader, needs mist and a low sun). `Weather.weight()` is the table.
- Drawing: `res/shaders/sky.frag` (12 cloud slots from `Weather.pack`, storm darkness via `SkyState.storm`, lightning bolt and flash, mist, halo, fog bow), `res/shaders/rain.frag` (rain over the sea and ships). Tools: `test/WxDump.java` + `tools/sky/render.py` render the sky shader headless (Xvfb/Mesa) to PNG for every kind and level. Tests: `WeatherTest`, `StormSail`.
- Ports have a fair sky for now (no storms there yet). Ships barely heave in the waves (a few px): the sea shows the storm, the hull hardly answers.

### Fancy sky: volumetric clouds (sky quality "Fancy", uQ = 2)
Each cloud kind's 2D shape is its coverage; `cmarch()` in `sky.frag` marches it as a thin virtual slab in 6 steps: depth profile per kind, 3D value noise that moves through its 3rd axis with time (clouds boil and dissolve; towers scroll upward), curl advection of the noise coordinates, a slow "condensation" weather map, Beer-Lambert absorption (two exponents for multiple scattering), one extra noise tap toward the sun per step for self-shadow, and a Henyey-Greenstein phase (forward + back lobe) for the silver lining. Mid and Simple keep the old 2D look. `SKY_T=70 xvfb-run -a python3 tools/sky/render.py ...` renders a scene at another time to compare how it evolves. Cost: about 18 noise taps per cloud per pixel; if a weak machine struggles, the next step is to draw the sky at half size into a framebuffer and scale it up.

## Lightning that hits ships (`cp/Lightning.java`, `test/LightningTest.java`)
Strikes come at `Weather.lightningRate()` (per minute, from storm strength). Each strike lands at (X, Z) under the storm cell: X uniform over a cell of width `Wc = 16000 + 1000*sev`, Z exponential with scale `Z0 = 40000 / (1 + 0.35*(D-1))` (D = the water's danger 1..5; harder water = a closer, denser cell). A ship of length L whose highest mast stands H over the water attracts strikes within `r = 0.9*H`:
`P(hit | strike) = min(1, (L + 2r) / Wc) * (1 - exp(-r / Z0))`, expected hits per minute = rate x P.
A hit has energy `Q = (0.4 + u) * (0.7 + 0.15*sev)`: the struck mast loses `0.6*Q` of its hit points, hull blocks within 140 px of its foot lose `0.12*Q`, and the mast and those blocks catch fire with `p = 1 - exp(-1.6*Q*(1 - 0.6*rain))` (blocks x0.6, falling with distance; iron never burns). For the 1430 x 1126 player ship: about one hit per 3.5 min at level 5. Enemy ships are hit too. Constants are at the top of the class.

### Electrified iron
After a hit every piece of metal on the ship carries the charge `c = exp(-t / 1.5 s)` (a quick decay; sparks jump from iron blocks and guns while it lasts). A crew member (or the captain) in touch with metal - standing on or leaning on an iron block, or within one body-length of a gun - is shocked once per strike, at the moment of first contact: damage `rho * maxHp`, `rho = c * rel(s) * U(0.4, 1.9)`. At full charge on iron 60% of the touches are deadly ((1.9-1)/(1.9-0.4)); the deadly window closes 0.96 s after the strike, later touches only hurt.
`rel(s) = share(s)/share(wrought iron)`, `share = s/(s + 1e5 S/m)` with real conductivities (wrought iron 1.0e7, steel 5.5e6, gun bronze 6.7e6, cast iron 1.1e6, dry oak 1e-11, soaked oak 3e-3, seawater 4.8 S/m): metals are ~1, wood ~1e-8, so wood never shocks. Guns count as cast iron (0.93).

## Gun service: shot, crews, racks (`cp/GunCrew.java`, `test/GunCrewTest.java`)
Shot mass (kg): round `6 * cal^3`, heavy x1.5, chain x0.9, bar x0.8, powder keg 25; shells: Mortar bomb 90, Carcass 40, Jaivana 160, Rodman 250, Mallet 400. Crew to load a gun: 1 up to 12 kg, 2 up to 30, 3 up to 80, 4 above. Hauling: one sailor carries 25 kg (light shot two at a time), a team of `ceil(kg/30)` (max 8) hauls heavier ones. Cannonball rack (`ball_rack`, art `Furn_ball_rack`): 10 grooves, two rows of five; each groove is 0.187 m across, so it takes an iron shot up to ~27 kg (diameter `(6m/(pi*7800))^(1/3)`); bigger shot does not fit and is kept in the shot locker / storage room only, hauled from there each time. `Loose.rackN/rackKind` hold what lies in each rack and `GfxInside.furniture` draws the game's own ball pictures in the grooves (the rack picture itself is the empty one). The crew behaviour that uses all this (loading, hauling from storage up the stairs, racks) is the next step.
Bar shot lives in the bar-shot racks (`bar_rack`, `bar_rack_iron`: two uprights, 5 places): the bar points along z, so each shot is drawn end-on as a small ball (half the rack's width) standing between the uprights. Chain shot does not roll and may lie loose on the floor. `GunCrew.home(kind, kg)` says where each kind is kept: RACK (fits a groove), BAR_RACK, FLOOR (chain), LOCKER (too big for a groove, kegs, shells).

## Gun service by the crew (GunService)
On the player's ship a gun that has fired stays empty (`Gun.loaded=false`, its cooldown is held) until sailors bring a shot and load it.
- LOAD job: fetch the shot from a rack beside the gun (ball racks for round/heavy shot that fits the grooves, bar racks for bar shot), from a floor pile (chain shot), or - when there is none - from the shot locker (Batt kind `shot`; fallback: the magazine, else the lowest floor), carry it to the gun and ram it home. Fetching from the locker is much slower, and the only way for shot too big for a groove and for the great shells.
- REFILL job: sailors with nothing to load carry shot from the locker to the racks beside the guns (at least one sailor stays free).
- Team size per job = max(haulTeam, serveCrew) of the shot (see GunCrew); every member must arrive before a step goes on. Crew mode `M_GUN`, new acts `A_GRAB`, `A_CARRY`, `A_HAUL`, `A_LOAD`, `A_FIRE` (procedural placeholders to be tuned; `A_FIRE` is not used yet), the carried shot is a placeholder disc in `CrewDraw.carried`.
- Test: `test/GunServiceTest.java` (headless Battle). Guns the crew cannot reach (their deck has no walkable link to the sailors) are never reloaded.

## The cook (Squad.cookDuty)
A sailor whose job is `cook`, standing idle with no alarm and no foes, walks to the nearest galley stove, works it (`A_COOK`, 18-32 s), then the kitchen worktable (`A_CHOP`) and the pantry, rests 20-45 s and starts again. Without the furniture he does nothing; at the alarm he leaves at once. Pieces are the furniture whose `role` is `cook` (galley_stove, kitchen_table, pantry). Both animations are placeholders. The job bonuses (Jobs.courage / Jobs.meals) are not yet gated on the stove. Test: `test/CookTest.java`.

## The surgeon, the cockpit and the curtain (Surgery)
With a room of type `cockpit` and a sailor whose job is `surgeon`, the old passive healing (Jobs.heal) is replaced: the most wounded idle sailor under 75% health is taken to the cockpit, the theatre curtain closes over the room's bounds (your sprite sheet: `OBJ_curtain_*.png`, a valance and six folds that slide shut, drawn in `CrewDraw.curtain`), the surgeon treats him (`A_CHOP` placeholder, patient `A_SIT`). Under 40% health he needs an aid crate: he walks to the room of type `surgeon`, lifts the crate (`A_GRAB`), drags it into the cockpit (placeholder crate in `CrewDraw.crate`) and keeps treating, faster, all behind the closed curtain. When done the curtain opens and both stand upright; the cured man goes back to his labours at once, the surgeon stays standing by the cockpit for 20-30 s as if nothing had happened (unless an alarm or boarders come). One patient at a time per ship. Tests: `test/SurgeryTest.java`, `test/CurtainShot.java` (picture).

## Curtain Animator (tools/curtain_animator.html) and the crew jobs in the rig bench
- **Curtain**: open `tools/curtain_animator.html` (from the project folder; a standalone copy with the pictures built in was handed over). Pieces can be added (any of the seven pictures, as many copies as you like), duplicated, deleted, renamed, re-pictured and mirrored. Every piece (the nine default ones: valance, six folds, two fillers) has its own OPEN and CLOSED rectangle: click a piece, drag it, drag its edges to stretch it, or type the numbers; opacity per pose; bring forward / send back; room size, open/closed slider and a play loop. **Save curtain_anim.json** into `res/art/`; the game (`cp.draw.AnimCfg`, drawn by `CrewDraw.curtain`) re-reads it every second while running and slides each piece between its two poses. Without the file the built-in layout is used. Test: `test/AnimCfgTest.java`.
- **Crew animations** are made in the rig bench Animator (`tools/rig/rig_bench.html`), like the attacks. Its "Plays as" list now has the crew jobs: `grab`, `carry` (walking), `haul` (team, walking), `load`, `fire`, `cook`, `chop` and `sit` (patient). Export, bake (`bake_custom.js`) and merge (`merge_bake.py`) as for the attacks; `CaptainSprite.rigPick1` plays the baked frames of those names (carry and haul follow the stride, the others loop), and until a bake exists the procedural placeholder poses of `CrewAnim` are used.

### Video curtain
The surgeon's curtain is now the filmed one (`res/art/OBJ_vcurtain_s00..23.png` shutting, `_o00..23` opening, 480x270, green removed, 96 colours). `CrewDraw.video` picks the frame from `Surgery.curtain` (shutting forward, opening on its own clip via `Surgery.opening`). The picture keeps its shape and is scaled up evenly until its height spans the room's diagonal (so a long thin room shows the whole curtain, only bigger), never bigger than the whole building (bounding box of all rooms) and never smaller than the room; it is centred on the room and cropped at the room borders. `"video": false` in `curtain_anim.json` brings back the sprite-piece curtain.

### Gun animations (rig bench library `tools/rig/anims/crew_jobs_v1.json`)
First-pass poses for every crew job, made with `tools/rig/make_crew_anims.py` (edit and re-run, or tune in the bench: Animator > Import pasted, paste the file; the held line is the tool). "Plays as" has them all:
- carrying: `grab`, `hold` (standing with the shot, waiting for the team), `lift`, `carry`, `haul`.
- serving a gun, in this order during the loading time (shares in `Crew.SHARE`): `worm`, `swab`, `vent` (thumb over the vent), `powder`, `ram`, `lift` (the shot up to the muzzle), `wad`, `ram`, `prick`, `prime`, `cover`, `aim`; and `fire` (linstock), played by the nearest free sailor when a crew-served gun fires (`Squad.fireCue`). `load` is the old general name and plays as `ram`.
- special guns have their own clips named `<gun>_<step>` (gun = `basilisk`, `jaivana`, `mallet`, `rodman`; `GunService.keyOf`): basilisk_ram/worm/swab/fire (walks the long rammer in), jaivana_lift/ram/fire (rope sling, shove, long fuse), mallet_lift/load/fire (hoist, guide the shell, fuse and duck), rodman_lift/ram/fire (crane crank, long staves, lanyard). Where a special clip is missing the general step is used.
Bake as for the attacks (`bake_custom.js`, `merge_bake.py`); until a bake exists the old placeholder poses show. The tools themselves (rammer, worm, sponge, linstock) are not drawn in the game yet.

### Speed (a ship with 700 guns)
Measured with `test/Prof.java` (sampling profiler on a duel: `Prof seconds shipIndex guns`, e.g. `Prof 25 2 700` clones mounts up to 700 guns) and `test/GunCmp.java` (renders the ship with SoftRaster so two builds can be compared pixel by pixel). CPU frame cost with 700 guns went from 14.3 to 10.7 ms with the same picture (0.05% of pixels differ by 2 of 765): the sail-area cache key is a hash instead of a text built for every mast every frame (`Sails.key`); the gun picture's outline is cut into triangles once per gun picture instead of every gun every frame (`Gfx.gunTri`, `Painter.texTri`); the aim-line cache no longer does an O(n^2) list scan; the aim lines read the wave displacement from a per-frame array instead of a hash map (`Water.dispFast`); circles and lines of the interface skip the convexity test (`Batch2.fillConvex`). The aim code keeps `Jx.hypot`: changing it to `sqrt` changed the battle (the lines feed back into the sim).
**F10 in battle** shows the frame time split by pass (sky, back + sea, ships + effects, front sea, rain + interface), draw calls and vertices, and writes a line every 5 s to `~/CannonPool_perf.txt`. The GPU is waited for after each pass so the numbers are what each pass costs (the game runs slower while it is on). If the CPU numbers are fine and the frame is still slow, this shows which pass is eating it (the sky shader and the water shader are the heavy ones).

## Aiming by crew (player ship)
- With a crew the barrel is turned by hand: the mouse sets `Gun.want`, a GunService *aim job* turns `Gun.aim` towards it. Rate = `aimRate` (small guns fast, heavy ones slow) x team size / needed team x crew endurance. Team: Jaivana 2, Mallet 3, Rodman 4, Basilisk 3, otherwise the serving crew of the shot.
- Fire rule: a released volley waits (up to 12 s) until each gun is aimed (within 0.8 deg), then fires. Loading comes before turning barrels; at most half the crew aims, except guns with a waiting volley, which are turned first.
- Clips (rig bench, "Plays as"): `aim0` handspike, `aim1` quoin slide, `aim2` quadrant at the muzzle (generic, role by team position); special `<gun>_aim`, `<gun>_aim1` for heavy, jaivana, mallet, rodman. Regenerate with `tools/rig/make_crew_anims.py`. Horizontal traverse is flavour only (2D side view).
- Test: `./build.sh AimCrewTest`.

### Crew aim setting (Settings > WAR > "Crew aim by themselves")
- Off: crews turn barrels to the mouse, but work the angle out with an error: Gaussian, up to ~7 deg x (1 - crew skill). Re-worked when the mouse moves more than 2 deg. (`Gun.err/errFor/aimSkill`, `Game.MAX_ERR`)
- On (default): crews choose the nearest living enemy and aim at it themselves, continuously; error is 40% of the above. The mouse click is just the fire order.
- Both modes: only guns that are loaded, cooled and aimed fire; a volley waits for the rest.

### Aim line (gilt trim)
Gold stroke with a dark-gold edge and pale core; width follows the zoom, clamped 1.5-3.6 px (`Battle.AIM_WMIN/WMAX`); dash length and gap grow as the view zooms out; opacity fades along the flight (faint at the gun, almost but not fully gone at the landing); zoomed far out all lines lose up to 30% opacity; the splash ring and its dot are sized from the line width. Many guns (>60): single stroke. Shipyard max zoom is now 5.0 (`YardBase.DZ_MAX`). Crew auto-aim is the default.

### Fire at will
When the captain leaves the helm (`Squad.helm == false`) the crews fire on their own: loaded, cooled, aimed guns shoot at the nearest enemy within 3000 units, each after a random reaction that is quicker with a skilled crew (`Game.update`, `atWill`). They aim at that enemy whatever the Crew aim setting is. Leaving the helm also cancels volleys that were waiting for aim.

## Gun carriages (maths, not pictures)
- `src/cp/draw/Carriage.java` + `res/art/carriages.json`. A carriage = PARTS; a part = a material (`wood:N` from WOODS_N, `metal:iron|wrought|bronze|steel` from METAL_*.png) + SHAPES that are added (`op:add`), cut (`op:cut`) or intersected (`op:and`) with java.awt.geom.Area. Shapes: `rect` (x,y,w,h,rot,r), `poly`, `circle`, `ellipse`, `arc` (ring sector r0..r1, a0..a1 deg; 0..360 = full ring), `bar` (x0,y0,x1,y1,w,round), `dots` (rivets along a line). Every number can be an expression of `L` (barrel length), `D` (barrel thickness), the carriage's own `vars`, and sin/cos/sqrt/min/max/abs. Part options: `tint`, `ts` (texture px per unit), `grain` (deg), `edge` (dark rim width), `alpha`.
- Local frame: origin = trunnion, x towards the muzzle, y up. `anchors` name stand points for the crew (handspike, quoin, rammer, sight): `Carriage.anchor(name, anchor, L, D)`.
- Holes are handled (the shape is sliced into simple pieces), polygons are triangulated once per (carriage, L, D).
- Workbench: `./build.sh CarriageBench out.png [carriage] [zoom] [file.json] [L,D]` renders the carriage with the real textures at four gun sizes (or one L,D) with the anchors marked; edit res/art/carriages.json and re-run. `./build.sh CarriageShot out.png [ship] [zoom]` shows the ship from inside.
- In the game: seen from inside (captain below) every broadside gun gets the "truck" carriage under its barrel and the dark port squares are not drawn. Only carriage "truck" exists so far; next: crews standing at the anchors, per-gun-type carriages, recoil.

## Elevation limits, notches and turning round
- Historic elevation per gun (`Data.HIST`: min, max, step in degrees): culverin / long gun / 36-pounder 0-15 on quoin notches of 1.5 deg; carronade 0-15 (screw, continuous); bombard 5-45 (5 deg notches); mortars and carcass mortar 45-75 (5); Mallet 45-55 (5); Basilisk 0-20 (2); Jaivana 0-25 (screw); Rodman 0-30 (ratchet clicks of 1.5); swivel 0-45 (yoke). `Cannon.estep > 0` = the barrel jumps a notch at a time (`Data.clampAim` snaps the goal, the aim job moves it notch by notch). Forged guns keep their own limits.
- A gun asked to fire to the other side is turned round by its crew: `Gun.phi` (0..180 deg) grows at half the elevation speed (it depends on the gun's weight, the team, their endurance). While turning the barrel (and the interior carriage) are drawn foreshortened by cos(phi): they narrow sideways, then open out the other way (`ShipView.shown`, `GfxShip.LEN`). A gun is not "aimed" until phi is 0 again.
- Tests: `AimTurnTest` (turning, notches, limits), `AimWillTest` (skill error, auto aim, fire at will).
- Seen from inside (cutaway) the broadside guns show their WHOLE barrel (trunnion at the mount, 40% of the barrel behind it, `GfxShip.FULL`); from outside only the part that peeks out of the port is drawn (`Data.bandBarrel`).

## Gun tools, cranes, Jaivana by hand
- Hand tools are maths shapes too (same file, `res/art/carriages.json`): rammer, sponge, worm, ladle, pricker, linstock, handspike, quadrant, mallet, ratchet_bar, crank. Origin = the grip, x along the tool, L = length, D = thickness in crew px (24.6 px per metre). `./build.sh PropBench out.png [zoom]` shows them; `./build.sh ToolShot out.png` shows sailors holding them.
- `CrewDraw.props` picks the tool from the step a sailor is playing (`A_RAM/WAD` rammer, `A_SWAB` sponge, `A_WORM` worm, `A_POWDER` ladle, `A_PRICK` pricker, `A_FIRE` linstock, `A_AIM` by role: handspike / quadrant, Rodman ratchet bar + crank, Mallet mallet + crank). It is drawn in the fist in place of the sword (`CrewRig.prop`, baked frames use the baked fist and angle).
- Shell cranes: `crane_mallet` (jib crane) and `crane_rodman` (derrick), shape variable `A` = hoist 0..1. `Gun.crane` rises while a crew works a load on that gun (`GunService.update`), drawn beside the gun (`GfxShip`, `GfxShip.CRANE`). `./build.sh CraneShot out.png` shows both at 0, .5, 1.
- The Jaivana was loaded by hand: its clip is now "lift the shot by hand" (no sling).

### Crane loading sequence (Mallet, Rodman)
- The lift step of the serve order is longer for crane guns (`Crew.SHARE_CRANE`, 30 % of the load). `GunService.update` sets `Gun.crane` = `Crew.liftPhase(job progress)`; the crane drawing (`crane_mallet`, `crane_rodman`, variable `A`) plays the real order: crew haul the fall and the shell is hoisted to muzzle height (0-.25); the jib slews it inward until it hangs in front of the bore (.25-.55); it is pushed just inside the lip and rests on the bore wall (.55-.75); the hoist rope slackens and the tongs open; the tongs are hauled out of the bore (.8-.9); the jib swings back and the hook comes down (.9-1).
- The crane mast grows with the gun's elevation (`H` uses `TY`), and `GfxShip` passes the bore mouth (`Carriage.TX/TY`, relative to the crane's origin) to the drawing. Look at `test/CraneShot` (five phases).
- Headless-only testing (SoftRaster renders and unit tests).
- Rodman elevation: -6 to +25 degrees (depression 6, the 20-inch was fired at 25 for its 8,000-yard test), raised by screw (no notches). Table: `Data.HIST[11]`.
- The crane keeps one height: `H` is computed from `TM` (the bore mouth at the gun's top elevation, passed by `GfxShip`), not from the current mouth. The clips `mallet_lift` / `rodman_lift` (tools/rig/make_crew_anims.py, `rope_haul`) are now hand-over-hand hauling on the fall; they are not baked into the game yet, so in game the crew still use the placeholder pose, and a proper rope-hauling animation still has to be made and baked.
- Crane geometry (final): mast and jib are fixed (never grow or shrink); the shell hangs from a trolley that runs along the jib; `Carriage.TX/TY` (mouth), `TM` (mouth at top elevation, sets the height), `TXM` (mouth at lowest elevation, sets the jib length) and `BX/BY` (bore direction, the shell is pushed along it into the mouth) are set by `GfxShip`. The slewing-jib version in the user's historical description is not drawn because a side view would make the jib seem to shrink and grow.
- The crane shows the gun's own cannonball picture (OBJ_ball_rodman / OBJ_ball_mallet, Combat.BALL_LOOK) in the sling: `GfxShip` draws it at the carriage anchor `shell`, shown while `shellvis` > 0, size capped to the bore mouth.
- The shot enters the bore: the caller clips the cannonball picture at the muzzle face (`GfxShip`), so only the part in front of the face shows while the crane pushes it along the bore axis. The visible mouth and bore axis of a gun picture are stored in `CANNON_ART` (`vmx`, `vmy`, `vax`, `vay`, read by `Gfx.spriteMouth`); the mortar picture's declared muzzle lies outside its image, so the real mouth is measured from the picture. `test/MouthShot` shows the mouth point.
- Alignment safety: the clip only applies once the shot is being pushed in (crane phase > .55), the shot waits 1.5 radii in front of the mouth until then, and a crane gun with its shot on the crane is not turned (`GunService.craneBusy`). `test/CraneSweep type phase` renders the gun at its lowest, middle and highest elevation, facing both ways, level and heeled.
- Two rope systems on the cranes: the lifting fall (raises the shell) and the traverse line, an endless rope round a sheave at the mast and one at the jib tip with the trolley clamped on it; its tail hangs at the mast foot where a second pair hauls to run the trolley along the jib. `test/CraneOne type phase elevation zoom` shows one gun with its crane.
- Level carriage pictures: `CANNON_ART` entries may have `lvl` (degrees the picture's own floor is turned, corrected in `Gfx.sprite`, sign follows the mirroring) and `lvdy` (picture pixels moved down so the lowest wheels touch the deck). `rodman_c`: lvl 1.35, lvdy 4.7. `test/FloorTilt type` prints the height of each wheel bottom above the deck, both facings.
- `CANNON_ART` `ofx`/`ofy`: a part drawn off its place in the picture is moved by these picture pixels (`Gfx.sprite`). `rodman_s` (the far cheek) takes the same lvl and lvdy as the carriage (`rodman_c`) so it stays seated on it after the carriage was levelled.
