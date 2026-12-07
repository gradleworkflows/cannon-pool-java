# Sea creatures and ship animals (plan)

One `Creatures` system (like `Bergs`): bodies moved by code, spawned by habitat (depth map `Bathy`, latitude, season, hour, weather, ice, coast), drawn as segment chains + shader (underwater ones into the water layer with a depth fade).

## Habitat table
| Creature | Where | Notes |
|---|---|---|
| Fish schools, flying fish, jellyfish, rays, seabirds, turtles | shelf < 200 m, banks, reefs | scatter from the ship, birds point to land |
| Starfish | reef and shelf floor, tide pools | scenery + collectable |
| Coral reefs | warm shelf (tropics, Heshi atolls, Drowned Crown), < 30 m | static habitat: hull damage on a grounding, rich fish life, hides wrecks; bleaching in the hot season |
| Giant clams | reef floor | pearls (loot), bite (rare), only in reefs |
| Dolphins | open sea, shelf | ride the bow wake |
| Whales (many species) | see below | Whale Road migration by season |
| Sharks | warm/temperate, any depth to 500 m | come to blood and crew overboard |
| Orca | cold/temperate | hunts seals and small whales; will worry boats |
| Seals, walruses | ice floes, icebergs, cold coasts | haul out on bergs; walrus tusk loot |
| Polar bears | ice floes, icebergs, polar coast (lat < 0.28) | swim between floes, climb aboard a ship that is frozen in or low; a boarding threat |
| Colossal squid | deep cold water, > 1000 m | rival of the sperm whale (battle seen as shadows); tentacles on the hull |
| Kraken | deep basins, trenches, The Maw | grabs hull, crushes rigging |
| Sea serpent | deep water, calm and fog | surfaces rarely |
| Leviathan | the 10 km pit at Leviathan's Rest | the boss |

## Whale species (all different size / behaviour / habitat)
Blue, fin, minke (open sea, fast, big spout), humpback (breaches, song, warm to cold migrations), right and bowhead (slow, polar, bowhead under ice), gray (coastal, shallow), sperm (deep dives, squid hunter, ambergris), orca (pod hunter), beluga and narwhal (polar, narwhal tusk), pilot (pods, strand on beaches).
Seasonal: summer in the cold feeding grounds, winter in the warm calving waters (uses `Seasons`).

## Ship animals (aboard)
- **Cats** (many coat skins): hunt rats, raise morale; one may wander the deck.
- **Dogs** (many coat skins): guard against boarders, bark at danger (a lookout warning), can be lost overboard.
- **Rats**: come aboard in ports, breed in the hold, eat food, spread sickness; more in a dirty hold and warm weather. A cat per ship keeps them down. Ties into `Roster` rations.
- Skins: palette swaps (shader tint masks) chosen when the animal joins; saved with the crew.

## Interactions
- Wakes and splashes: breaches, tail slaps and surfacing monsters kick the water columns (`Water.splash`).
- Combat: cannon fire hurts and scares; sharks circle the drowning (`Crew.rising`).
- Food: fishing (nets and lines) feeds the rations, better on banks and in season; whale oil and ambergris, pearls, tusks, bone as loot.
- Lookout: creatures seen by day, shadows in clear water, glow at night.

## Order
1. Framework + fish schools, birds, dolphins, flying fish.
2. Whales (species, Whale Road), sharks, fishing.
3. Reefs, giant clams, starfish; ice animals (seals, walruses, polar bears) on the existing bergs.
4. Ship animals (cats, dogs, rats) + skins.
5. Colossal squid, kraken, serpent; the Leviathan.

## Animation (how every animal moves)
Not hand-drawn frames: one procedural skeleton, `cp.Beast`, and a species is only data.
- **Spine** follows the head (turns curve the body); a **travelling wave** along it gives swimming (fish, whales, eels, serpents); the seal humps along the ground (arch mode).
- **Fins, flippers, flukes**: swing about a root with a phase offset; tail fins squash with the beat.
- **Tentacles** (squid arms, kraken, cat and dog tails): verlet chains that trail and wave.
- **Legs** (cats, dogs, bears): two-bone IK with a gait (stance slides back under the body, swing lifts and carries).
- Look: body outline from the spine and a width profile, belly/back colours; skins are just palettes. Later: a shader for skin, and painted part textures where a species needs more than flat colour.
- Prototype: `src/cp/Beast.java`, `test/BeastT.java`, contact sheet `test/BeastShot.java`.
Still to do: bear body/head, squid shape, orca/dolphin/shark/ray variants, a head per species (jaws, beak), idle/feed/flee/breach states, wiring into the water (splashes) and the lookout.

### Cats (pixel art, studied)
`tools/pixcat.py` paints the cat: a hand-pixelled head (open and blink) and torso, legs and tail rasterised per frame with pixel-art shading (light upper left, no dark outline). Lateral-sequence walk (hind left, fore left, hind right, fore right), 62% stance, body dips twice a cycle, head bobs a beat late, tail sways with follow-through. Skins from one set of shapes: orange/grey tabby, black, tuxedo, calico, siamese. Output `res/art/animals/cat/cat_<skin>.png`: 32x24 cells, 8 walk frames then 6 idle frames (tail sway, blink, head tilt), facing right. Next: sit, sleep curl, run, jump, pounce; the dog uses the same tool with another head/torso and gait.

### Cat at six resolutions (pixel art -> realistic)
`tools/cat_levels.py out/` renders the same walking pose at 32 (hand-pixelled), 64, 128, 256, 512 and 1024 px wide. Detail grows with the level: 20 then 40 colours and hard edges (64, 128), then smooth shading with anti-aliasing and fur noise (256), then individual hairs (512, 1024), eye highlights, whiskers, toes. Overview: `project/cat_levels.jpg`. Known weak spots at the top level: muddy muzzle, geometric ears, stubby tube legs, flat face; the next gains are a sculpted head with proper cheeks/brow, shorter-furred face with lighter hair, and ear fur.
