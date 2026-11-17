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
