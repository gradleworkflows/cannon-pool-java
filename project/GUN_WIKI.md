# Gun wiki / gun picker (design notes, not built yet)

One button opens a menu that is both the gun wiki and the way to choose a gun type.

- Shows, per gun: its picture, its specs, a short description. Never the cost: every port casts each gun at its own price.
- Grouped by category (basilisk, bombard, mortar, pounder). `Cannon.category` is a label separate from the slot number, so nothing saved is renumbered.
- Historical specialists (Pocket Pistol, Mons Meg, Jaivana, Rodman, Mallet, ...) show as a question mark until the player gets that gun's plans and specs later in the story. After that its picture and all its specs show, whether or not it was ever built.
  The known set is saved with the campaign (a list of gun keys); a story item "plans of <gun>" adds a key.
- Casting a special gun: only large ports, and only with a very high reputation there; the price differs per port. Most ports cannot cast them at all. A gun the port cannot cast shows greyed out with the reason.
- Reputation does not exist in the game yet: needs a per-port number (or global + per-port bonus), a port size/tier, and per-port casting rules and price multipliers (hook: `Shop` / `market.offers`).

Open questions: where the button lives (shipyard cannon tool, port foundry, or both); per-port vs global reputation; whether specs show what a captain would know or the game's exact stats.

New stock guns go in slots after the forge range (28+) so saved ships that use forged guns (slots 12-27) are not changed.

## Gun weights (game mass = real tons / 100)
The game's own scale already was one mass unit = 100 tons (the forge buys the real metal: a culverin of 2.5 t is 0.025; structural load `gunWeight = mass * 1000` is in quintals). Every gun is now on it:
swivel 0.1 t, culverin 2.5, long gun 3.5, carronade 2, bombard 9 (unchanged, no real figure), 36-pounder 4, mortar 3.6, carcass mortar 1.3, Basilisk (Mons Meg picture) 8, Mallet's mortar 43, Jaivana 70, Rodman 82, Pocket Pistol 7.5 (6 t barrel + about 1.5 t carriage, estimated).
The wiki prints the weight in tons (kg under 200 kg).

## Real figures (from the user's table; shown on the wiki as "THE REAL GUN")
| Game gun | Era | Calibre | Shot | Muzzle speed | Muzzle energy | Longest range | Impact speed | Impact energy |
|---|---|---|---|---|---|---|---|---|
| Jaivana | 1720 | 280 mm | 50 kg | ~450 m/s (est.) | 5.06 MJ | ~4,100 m | 142.5 m/s | 0.51 MJ |
| Mallet's mortar | 1857 | 914 mm | 1,067 kg | 191.1 m/s | 19.48 MJ | 2,523 m | 135.8 m/s | 9.83 MJ |
| Mortar (13-inch seacoast, explosive shell: assumed) | 1850s-60s | 330 mm | 90.7 kg | 331.3 m/s | 4.98 MJ | 3,872 m | 147.5 m/s | 0.99 MJ |
| Queen Elizabeth's Pocket Pistol | 1544 | 121 mm | 4.54 kg | ~480 m/s (est.) | 0.52 MJ | 1,829 m | 151.6 m/s | 0.05 MJ |
| Basilisk (the Mons Meg picture) | 1449 | 510 mm | 175 kg | 315 m/s | 8.68 MJ | 3,284 m at 45 deg | 134.7 m/s | 1.59 MJ |
| 20-inch Rodman | 1864 | 508 mm | 490 kg | 518 m/s | 65.74 MJ | 7,315 m at 25 deg | 211.6 m/s | 10.97 MJ |
| Carcass mortar (10-inch, incendiary) | 1700s-1800s | 254 mm | 40 kg | 244.1 m/s | 1.19 MJ | ~2,500 m | 121.6 m/s | 0.30 MJ |

These are display only: the game's own Power / Shot speed / Reload numbers are not derived from them yet. The Swivel gun, Culverin, Long gun, Carronade, Bombard and 36-pounder have no table yet, and no "THE REAL GUN" block.
