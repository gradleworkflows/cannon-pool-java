# Enemy ships: parity with the player, loot, boarding, base ships

What the owner decided (Dec 2026). Order = the order they are built in.

## 1. Ship variety (done: `src/cp/Variants.java`, limits in `res/art/variants.json`)
Every enemy of a base type is rolled when it spawns (`Game.spawnEnemy`). Rolled: crew size and skill, wear (timbers and look),
hull and paint tint, sail whiteness, mast heights and sail sizes **within limits** (the ropes tied to them move along; a roll that
would untie a rope is undone), a few guns swapped from the type's own `gunPool` (mostly basic guns), and now and then a *rich corsair*
with a heavy gun from `richPool` (mortar, carcass, massive pounders). The special ships with historic super-weapons are made by hand.
A base ship's own json can carry `"class"` and a `"variants"` object (same keys as variants.json plus `gunPool`, `richPool`).
Also rolled: `intent` (robber / killer / grand) and `wealth` (big ships ×3, rich ×2), used by steps 2 and 3.

## 2. Why ships want to board (next)
- Most random ships are **robbers**: they want your goods. They fire to disable (rigging, sails, rudder) rather than to sink, close in, grapple and board, plunder, leave.
- **Killers** only want you dead: they shoot to sink. **Grand** ships (very big) rarely bother with small fry and are harder to board, but are the richest prizes.
- Today only the player can board (`Game.raid()`); an AI boarding order and the enemy boarders on the player's deck are new.
- Boarding is rare today because guns shred the target first: robbers must spare their prize.

## 3. Loot (what a beaten ship gives)
Cargo and gold by class and faction (× `wealth`), guns and ammunition, arms and gear (weapons, boarding bills, bells, flags, the captain's papers),
and prisoners. Sinking scatters the floating part (barrels, crates, bullion chests: `Flotsam`); capturing hands over the lot.
**Prisoners are dangerous:** some of the captured crew want to leave that ship, others do not and may retaliate. Per-man loyalty decides: join, stay quiet, or rise.

## 4. Enemy ships run the player's systems (largest step; each part on its own)
a. Crew gunnery: enemy crews load, lay and fire through `GunService` (reload, ammo used, readiness zone, gun crew killed = gun silent).
b. Sailing and rig: steer by sails and wind, shot-away sails and masts slow them.
c. Damage control: pumps, fires, repairs, watches.
d. AI captain orders: target by flag, hold / ready, battle stations, boarding; can be tricked like the player.
Today the AI fires from a cooldown timer (`Game.update`, `Combat.aiThink`) and moves by free thrust.

## 5. Base ships (owner makes them)
Several base cannon models per type (e.g. galleon), listed in the ship's `variants.gunPool`.
