# Fight mode design (agreed with the user, December 2026)

## Principles
- No canned swing animations: the arm and blade follow the mouse (the player's) or an invisible mouse (crews and enemies, pure AI).
- The same rules for everyone: arm speed limit, reach, lunge (lean + crouch), guard, fight stamina, damage from blade-tip speed. No dice.
- The cursor is held inside what the hand can reach (the lunge widens it forward).
- The captain's skill is the player's own hand. Crews and enemies get skill from experience (tremor, aim error, reaction, guard, waiting for an opening).
- Keys are remappable. Fight mode = Z; guard = right mouse button (off hand rises, turns blows from the front).
- Easy by default: basic loop is Z + mouse + guard. Everything else is optional. Assist settings later.

## Built
Fight mode (Z), reach clamp + cursor warp, lunge, tip-speed damage, guard (right mouse), fight-sensitivity slider (Settings), crew fencing brain (Crew.fenceBrain), fight stamina, tremor and aim error, hit counters in FenceT.

## Next (in this order)
1. Cursor area for two-handed grips (both hands must reach their grip points; hands never leave the handle).
2. Grip key cycling: normal / half-sword (includes the PUSH: hold left click, shove with the weapon as a bar) / reversed (Mordschlag, pommel strike).
3. Generic hit parts per weapon: EDGE, TIP, BLUNT (pommel, guard, head), HOOK. Each weapon lists its tags in data.
4. Generic techniques driven by tags: press/bind push, pommel strike, hook pull (trip/disarm), spine brace (off hand on the back of the blade), blade grab with the off hand (gauntlet needed or the hand is cut).
5. Clinch (body wrestling) last. Needs stamina and NPC support.
6. Optional: stamina bar on screen, feints, stepping back from a lunge.

## Weapon specials (kept = common and historical)
- Chinese hook sword: keep jia (crossed-blade press), gou (hook disarm / trip), yue ya (crescent guard trap and punch), ci (pommel spike stab). DEFER linked swing (lian huan). Hook swords come in pairs: the off hand must be able to hold the same weapon.
- Katar: thrust only, fixed to the forearm.
- Rapier / smallsword: thrust strong, edge weak (smallsword cannot cut).
- Dagger / stiletto: icepick grip, armour-gap thrust.
- War pick / war hammer / battle axe: hook the shield or limb with the beak or beard.
- Polearms: reach, shaft push, butt spike.
- Boarding bill: climbs the hull.
- Two-handers: half-sword, Mordschlag, ricasso grip, lugs (Zweihander) catch polearms.
- DROPPED as invented or disputed: flamberge wave friction, claymore V-trap, chain-whip off-hand slap, "soete" on the cavalry sabre, machete limb press.

## Skill rules (Dec 2026)
- Arm and wrist: the hand follows the cursor only inside the arm's reach (25°..155°). Past that limit the wrist keeps turning the blade (up to 65°), so the point can still be aimed; the hand stays put.
- The arm has inertia (acceleration cap) and is sluggish for a moment after a committed stroke (`recoverT`).
- Power comes from a long, smooth stroke (`blowPower`, chord length of the tip, in body heights), not from speed alone. Short flicks and tremble do almost nothing.
- Stamina drains with blade speed, lunging, guarding and shoving; below ~45% blows lose force, at 0 they are slaps. Waving the mouse empties it in seconds.
- HUD: stamina bar, blow-power bar and a "recovering" note under the fight label.
- Bot check: `test/FightBots.java` (idle / waver / steady). Waver went from 20/20 wins to 0/20. The steady bot is crude and still does not win; check by hand.
