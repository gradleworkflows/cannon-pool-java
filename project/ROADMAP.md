# Cannon Pool: the plan for the game's future

Status: planned, nothing here is built yet. Written from the owner's plan plus the design notes agreed in chat. Open decisions are marked **(open)**.

## 1. The world map
- A chart made of three editable images (land/sea mask, region colours, danger greyscale) plus a JSON of names, ports, currents, storm frequency and lore.
- Specific areas are **super dangerous**; danger = base danger of the named sea + local hot spots (reefs, ghost fleets). **Decided: both** fixed dangerous areas and small drifting ones. First draft of names for seas, lands, cities and dangers: `WORLD.md`.
- Every sea and every land has a name (name generator with one style per culture; ports and ships too).
- Travel on the chart: **decided: both.** You can sail in real time on the map, or click a point and the ship travels there. A click-travel advances the world clock by the length of the trip (distance / ship speed, adjusted by wind and current); real-time sailing advances it as you go.
  - The same clock drives: day and night, food and water use, storm cell movement, and the cartographer's drift error.
  - Along a click-travel route the game rolls for encounters (danger of each stretch, storms, patrols); an encounter stops the trip and starts the battle at that point; weather can also interrupt it.
  - **(open)** can a click-travel be cancelled mid-way, and does the ship slow or stop at night or in a storm.
- Moving in "z depth" is faked: the battle stays a side view; a **compass GUI** (N, S, E, W) turns the heading, which rotates the backdrop, wind angle and the flank the enemy appears on, without a real 3D view.

- **The player's ship on the chart** is a **black silhouette** of the ship currently in the shipyard (like in Tempest RPG Premium): the shipyard picture of the ship (the existing yard snapshot / thumbnail) is cropped to the ship, every ship pixel turned black, scaled to a small size, and moved over the chart. It faces its heading (mirrored east/west), bobs gently and leaves a wake trail. Rebuilt whenever the shipyard ship changes. Enemy ships met on the chart can use the same silhouette method from their designs.

- **What shows on the chart (visibility rules):**
  - **Big threats only** (flagships, the Grey Admiral's Dread Fleet, voodoo strongholds, monsters, the dead navy) are drawn on the chart as black silhouettes of their ships, and they move.
  - **Small threats never appear on the chart.** They are met while sailing the open sea (the real-time sailing view and the encounter rolls), not on the map.
  - **Anomalies** (storm cells, the Pale Shroud, Red Tide, Wreck Drift, Tallow Lights, Whale Road) show on the chart **only when your ship is close enough** to them (a detection radius; the cartographer, spyglass or lookout can enlarge it later). Fixed dangers are drawn as marks once discovered.
  - Data needed in the world file: a size class per threat (big / small), a `detectRadiusPx` per anomaly, and which threats are chart-visible.

## 2. Enemies and loot
- About **14 base ships**; every enemy is a generated variation of one of them.
- Danger of the waters sets: scale (much bigger ships in dangerous seas), guns and calibre, hull material, crew skill, damage, and **loot quality** (one loot budget from the same number).
- Base hulls carry tagged slots (guns, masts, cargo, quarters) so the generator can scale and fill them; interiors must stay valid (stairs, beds) after scaling.
- The **voodoo** (Oldwaters) have the biggest ships of all, far above the normal scale curve: a separate size tier for them.
- Risk: huge ships mean huge crews; we need a crew-count ceiling or a cheaper simulation for far crew.

## 3. Storms
- Moving storm cells on the chart; inside one the battle changes (wind, waves, rain, lightning, visibility, aiming), and hides you from enemies.

## 4. Cartography (a big feature)
- Buy maps; draw or pin **new regions** the map is missing; trace the route with **rope and pins**; see where you are.
- Maps are written by a **cartographer** crew member who calculates **drift** and reads the compass: the game keeps the true position and the believed position; current, leeway and compass error separate them; skill and landmark sightings correct them. Bought maps differ in quality (some are wrong).
- More cartography items on board: tools, globe, chart table (these turn on the cartographer job).

## 5. Captain as a character
- The player's captain is a walking character: moves during boarding and battle, fights on land, and walks around the hull to grab pots, eat, drink and do chores.
- Land scenes reuse the crew combat; later than the rest.

## 6. Story and lore
- A bit of story: a short outline (factions, main thread); quests hang off regions; lore appears in the captain's log, map notes and the wiki.

## 7. GUI and in-game wiki
- The GUI feels messy and confusing: first an audit of every screen and panel (overlaps, button sizes, grouping), then a common layout grid.
- An **in-game wiki** explaining every component and every non-obvious name (rooms, ammo, weapons, jobs...), generated from the data tables where possible, with linked terms and first-time hints.

## 8. Decorations and furniture
- Far more decorations and a vast quantity of furniture and items: oil lamps, carpets, a globe, cartography tools, and much more.
- Furniture tags with effects (sleeping, cooking, lighting, navigation, comfort): lamp = light + fire risk; carpet = comfort; globe/chart table = cartography. This also gives rooms their functions.
- Art through the same atlas + JSON pipeline as the weapons.

## Suggested order
1. Vertical slice: chart with 3 seas, one port, fog, drift, an encounter that starts a battle.
2. Danger-based enemy generator.
3. Storms.
4. Cartography.
5. GUI audit and wiki (alongside the above).
6. Furniture and decorations.
7. Walking captain and land.

## Earlier open items (from battle work)
Magazine fire options (wet screens, sea-cock flooding), a cook job for galley fires, fire on sails, wind lean of flames, hammock swing/fall, loose-shot shifting physics, a room register of hold stores, closing doors as fire barriers, `Forge.TEST_TOOLS` must be false for the Steam release.

## Walking captain, ports and the ship's helm (design, from the user)
- Ports get more realistic: he will supply windows, more sand / stone textures, townsfolk sprites and a lighthouse; the captain gets a real texture (puppet parts like the crew).
- The captain walks on the ship too. A trapdoor / opening (set in the shipyard, drawn as a slightly raised plank around the hole to the stairs) takes him below, and the ship's interior is shown to him as he goes in.
- He can die if hit, so the controls are split: **captain mode** (walk, left click = sword, different attacks with click + keys) and **helm mode** (the steering wheel): clicking the wheel locks him to it and the whole ship's battle controls apply; leaving the wheel returns to captain mode. (Like the wheel in Sea of Thieves.)
- Needs: a wheel placement tool in the shipyard, a trapdoor placement in the shipyard, captain hp and a hit / death rule, a sword attack set, camera that follows him aboard and below.

- **Done (first pass)**: walking captain on the ship, helm / captain controls, hatch frame, wheel, below-deck cutaway, sword attacks, death. Still to do: shipyard tools for the wheel and the hatch, captain sprite, block / dodge, captain on land (ports), boarding by the captain.

## Game modes and enemy ships (design, from the user)
- Three modes: **campaign**, **creative** and **waves**.
- He builds a set of **base ships** for the whole game (shared by every mode). Enemies are spawned from that pool with some random aspects (colour, ...).
- A ship's **rate** (1st rate, 2nd rate, ... as in the age of sail; 1st rate = the strongest ship of the line) says how strong it is. Smaller unrated vessels (sloop, brig, schooner, ...) sit below the rated ones if he wants them. How likely a ship is to spawn depends on the **danger level of the waters / lands** you are in (dangerous regions favour the higher rates (1st, 2nd)). He will supply the table.
- **Special flagship ships** (named, unique) are separate: he will make them; they are not part of the random pool.
- Needs: a base-ship registry (id, rate, design JSON, flagship flag), a spawner that picks by region danger vs rate weights and applies the random variations (palette first), used by campaign encounters and waves alike.
- Open: what creative mode allows (free shipyard, unlimited resources?), what a wave is, which other aspects vary besides colour.
