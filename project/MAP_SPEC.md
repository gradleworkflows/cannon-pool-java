# MAP SPEC: how the chart must look (instructions for generating it)

Reference files (all in `project/map/`, same 2400 x 1600 px canvas, north up):
- `map_layout_guide.png`: the layout to copy (lands, seas with danger level, cities, a 400 px grid with coordinates).
- `map_land_mask.png`, `map_regions.png`, `map_danger.png`, `map_regions.json`, `map_cities.json`: draft data layers made from the same layout. They are placeholders the game can already read; replace them when the final art is done.

## 1. What to generate
Make TWO things, never mixed:
1. **The pretty chart (art only, NO text)**: an old hand-drawn sea chart. The game draws every name itself (so names can be hidden by fog, translated, or revealed by cartography). Do not let the generator write any lettering, numbers or banner text. Keep the compass rose and decorations in a separate empty margin or leave them out (the game has its own compass GUI).
2. **The three flat data layers** (see section 5), painted over the same shapes, with flat colours and no anti-aliased gradients.

## 2. Canvas and orientation
- 2400 x 1600 px (3:2). North is up. East right. Flat chart, no perspective, no curvature.
- Scale: 1 px is about 1.5 nautical miles. A sailing ship makes about 80 px per day, so crossing the whole chart is about a month.
- Keep a 60 px sea margin around the edge; the edge of the world is open dark water (Leviathan's Rest east/south-east, The Rending west).

## 3. Geography (positions in px: x, y from the top-left)
Lands:
- **Ostra** (mainland, west): a big landmass about x 370-750, y 360-930; the east coast faces the central sea; a bay (Saltmeadow Bay) cut into its north-east around (700, 500); a southern tip near (610, 900).
- **Varnheim** (north): a wide ragged land about x 680-1190, y 60-250, many fjords on the south coast. **Pale Cape** (small, icy) at about (1480, 70).
- **Qadar Coast** (east mainland): a long coast about x 2010-2400, y 400-1090 running off the east edge, with a smaller southern peninsula near (2150, 1000). Desert, few bays, river mouth near (2050, 900).
- **Heshi Atolls** (south-east): 5 small low islands with reefs around (1760-2050, 1110-1250).
- **Shrike Islands**: a chain of 3 islands about (1000-1260, 1000-1060). **Hollow Isle** (1380, 985).
- **Lantern Cay**: one small island at the exact centre of the chart (1200, 730).
- **Isle of Ashes**: a volcano island at (1650, 1300), black rock and smoke.
- **Blackwater Hold**: a small prison island at (700, 1250). **Last Anchor**: a small island at the far south-east edge (2335, 1335).
- **Bone Gate**: two rocky islets at (385, 950) and (440, 1070), a narrow gap between them (the strait); wreck-forts on both.
- The **Sunken Reach** (ruins under the Drowned Crown, around (850, 1180)) is not land: draw a ring of reefs and half-sunken columns in the sea.

Seas (danger 1 safe to 5 deadly; centre point and how it looks):
| Sea | Danger | Centre | Look |
|---|---|---|---|
| Lantern Sound | 1 | 1200, 720 | calm central sea, light turquoise |
| Gull Reach | 1 | 800, 700 | calm coast water east of Ostra |
| Saltmeadow Bay | 1 | 700, 500 | sheltered bay, pale |
| Kestrel Strait | 2 | 1580, 830 | narrow lane between the central sea and the Copper Sea |
| Copper Sea | 2 | 1860, 760 | warm, greenish, along the Qadar coast |
| Amber Shallows | 2 | 1700, 1060 | shallow sandy water, pale yellow bars |
| Wren Passage | 3 | 1150, 1010 | channels among the Shrike Islands |
| Gale Fields | 3 | 480, 250 | grey rough water, north-west, storm clouds |
| Jackal Straits | 3 | 1230, 370 | between Varnheim and the central sea |
| Frostwake | 3 | 1350, 110 | cold, ice floes, far north |
| The Drowned Crown | 4 | 850, 1180 | reef ring, ruins, wrecks |
| Cinder Reach | 4 | 1560, 1290 | dark water, ash, red glow |
| The Black Doldrums | 4 | 1150, 1260 | flat dark glass-calm water, fog |
| The Oldwaters | 4 | 1250, 1500 | very dark ancient water south of the Doldrums (voodoo) |
| Bone Gate | 5 | 330, 1000 | the strait between the two rock islets, wrecks |
| The Rending | 5 | 110, 560 | far west deep sea, giant storm spirals |
| The Maw | 5 | 260, 1330 | one huge whirlpool, far south-west |
| Leviathan's Rest | 5 | 2250, 1480 | far south-east, deep black, huge bones/monsters |
Rule: danger rises with distance from the centre: the middle is safe, the edges are deadly. Borders between seas should be soft and organic, not straight.

Cities (red dots in the guide; exact positions in `map_cities.json`): 26 ports. Draw each as a small harbour icon (a tiny town and pier) on the coast, not in open water. Capitals bigger: Port Aurelia, Hollmgard, Al-Mirsad (or Dar Safina), Tolu'ani, Rook's Rest.

## 4. Art style (use this as the base of the image prompt)
"Antique hand-drawn nautical sea chart, aged parchment paper, brown ink linework, soft watercolour washes, tiny engraved coast hatching, small ink drawings of ships and sea monsters in the margins of the sea, rhumb lines fanning from a few points, no text, no letters, no numbers, flat top-down chart view, 3:2."
Per-area additions: Ostra warm golden with green fields; Varnheim grey-green with fjords and pines; Qadar Coast sand and ochre; Heshi atolls tiny rings of reef with turquoise lagoons; Isle of Ashes black rock with a plume of smoke; Frostwake white ice floes; Black Doldrums flat grey glass sea with fog; Oldwaters very dark teal with faint green glow; The Rending spiral storm clouds; The Maw a drawn whirlpool; Leviathan's Rest giant bones and a tentacle.
Keep coast outlines identical to `map_layout_guide.png` (use it as an image-to-image / edge guide), or the data layers will no longer match.

## 5. Data layers (flat, no gradients, PNG, same size)
- `map_land_mask.png`: white = land, black = sea.
- `map_regions.png`: each sea one flat colour (colours in `map_regions.json`), land black. These define the named seas.
- `map_danger.png`: greyscale: 51 per danger level (1 = 51, 2 = 102, 3 = 153, 4 = 204, 5 = 255); land 0. Smooth transitions are fine here (the game blends them).
The game will also keep its own fog / explored layer; do not paint it.

## 6. After generating
Check, in this order: (1) coasts line up with the guide (overlay at 50%); (2) no text in the pretty chart; (3) land mask matches the land of the chart; (4) every sea region reachable by sea (there must be a sea path from Lantern Sound to every sea, narrowest at Bone Gate, Wren Passage and Kestrel Strait); (5) send the files back and I'll hook them up.


---
# REVIEW OF THE FIRST ART (`map/map_v1_art.jpg`, annotated: `map/map_v1_review.jpg`)

**Verdict: the composition is better than my guide, so v1 becomes the canonical geography.** The guide (`map_layout_guide.png`) is now only a reference for the data layers and will be redrawn from v1.

What matches: The Rending (west storms), Ostra, Varnheim, Frostwake, Qadar Coast, Cinder Reach, Isle of Ashes, Leviathan's Rest, The Maw, Black Doldrums, Heshi Atolls, Amber Shallows, Gale Fields, Copper Sea, Gull Reach, Lantern Sound, Lantern Cay (compass rose in the centre), Bone Gate, Blackwater Hold.

## Missing (numbers are on the annotated image)
1. **The Oldwaters** is not on the chart at all (voodoo waters; needs the bottom edge: very dark water with a faint green glow).
2. **Shrike Islands, Hollow Isle and Wren Passage** (the pirate chain and its channels).
3. **The Drowned Crown** (reef ring with ruined columns).
4. **Kestrel Strait**, 5. **Jackal Straits**, 6. **Pale Cape**, 7. **Last Anchor**, 8. **Saltmeadow Bay** (the notch in Ostra's coast exists but has no name).
9. **Ports / city icons**: none drawn. Leave them out of the art on purpose: the game draws them from `map_cities.json`, so they can be hidden by fog and appear when you discover them.

## Changed from the plan (decide: accept or fix)
- **Layout moved**: Copper Sea is in the north-centre, Amber Shallows and Gale Fields in the north-east, Cinder Reach next to the Qadar Coast, Heshi Atolls in the south-centre, Isle of Ashes in the south-east. I suggest accepting all of it and moving the lore with it (the Copper Sea is named for Varn copper mines; Jackal Straits are the fjord channels on Varnheim's south coast).
- **Bone Gate (danger 5) and Blackwater Hold sit right beside the safe hub.** This breaks the rule that danger rises with distance from the centre. Either make it a story feature (the dead navy guards the east door of Lantern Sound), or move them outward. Recommended: keep, and make the way east into the hub the dangerous choke point.
- The art is full of baked-in things we need as separate layers: **text labels, the compass rose, rhumb lines, ships, bones, tentacle**. Labels must go (see section 1). Rhumb lines and the compass should be separate layers so fog can hide them. Ships and monsters can stay as decoration, but they never move.

## Zoom: detail when you focus on part of the map
The chart is one 2400 x 1600 overview; at that scale small things cannot exist. So the chart is a **picture pyramid** like a web map:
| Level | Size of the whole world | What it shows | Made by |
|---|---|---|---|
| L0 overview | 2400 x 1600 (this) | seas, lands, big shapes, capitals only | the v1 art, redone without text |
| L1 region | 4800 x 3200 (cut into 512 px tiles) | coasts with real shapes, islets, reefs, sand banks, currents, depth hatching, wrecks, ports | image-to-image at low strength from the L0 crop, tile by tile with overlap |
| L2 local | 9600 x 6400 | harbours, bays, river mouths, individual rocks, soundings; also the base for the landing scenes | the same, from L1 |
Rules for the generator: keep the coast line of the level above exactly (edge guide), same ink and wash style in every tile, no text.
Details live in data too, with a minimum zoom each (`min_zoom`): small islets, shoals, wrecks, buoys, soundings (depth numbers) and wave marks are drawn by the game, not baked, so we can reveal them one by one as you explore.
**Cartography link:** every tile exists twice, a rough sketch version (rumour or bought-cheap map) and a surveyed version; places you have not surveyed show the rough one, places you sailed with a cartographer show the surveyed one.
