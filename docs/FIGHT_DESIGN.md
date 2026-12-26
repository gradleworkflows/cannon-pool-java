# Fight mode design (agreed with the user, December 2026)

## Principles
- No canned swing animations: the arm and blade follow the mouse (the player's) or an invisible mouse (crews and enemies, pure AI).
- The same rules for everyone: arm speed limit, reach, lunge (lean + crouch), guard, fight stamina, damage from blade-tip speed. No dice.
- The cursor is held inside what the hand can reach (the lunge widens it forward).
- The captain's skill is the player's own hand. Crews and enemies get skill from experience (tremor, aim error, reaction, guard, waiting for an opening).
- Keys are remappable. Fight mode = Z; guard = right mouse button (off hand rises, turns blows from the front).
- Easy by default: basic loop is Z + mouse + guard. Everything else is optional. Assist settings later.

## Built
Fight mode (Z), cursor leads (no reach clamp, the captain walks to the cursor; a flick is a lunge, ONE per attack until the player goes back: see FUTURE_GUNS.md), jointed body (FightPuppet), bone hit capsules, wounds without blood, tip-speed damage, guard (right mouse), fight-sensitivity slider (Settings), crew fencing brain (Crew.fenceBrain), fight stamina, tremor and aim error, hit counters in FenceT.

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

## Real-fencing rules, round 2
- Hit zones: head x1.8 (and stuns), body x1.0, leg x0.65 (leg wound shortens the lunge), hand/arm x0.55 (arm wound slows and weakens that arm). Global lethality x1.4.
- A spent thrust leaves the arm out: +0.12 s recovery over a cut.
- Bind: when blades cross, the strong part (near the hilt) against the weak part (near the point) wins; the loser's arm is thrown off line (0.3-0.8 s recovery), the winner may strike at once. Stamina and stroke power also count.
- TODO: footwork as tempo, feints the AI reacts to, patient AI that punishes recovery; HUD for wounds.

## Fear and intimidation
- Each fencer has `fear` 0..1. It rises toward: the foe's menace (long two-hand blade, swung fast, close), his own wounds, hurt arm/leg, scaled down by his courage. Blows taken add fear, blows landed steady him.
- Effects: hand shakes more, reacts later, keeps farther out of reach (wantRange x(1+1.1 fear)), above 0.5 he strikes only at a sure opening (foe recovering/tired), and above 0.93 with under 60% hp he yields (`yielded`; the duel ring shows "He yields").
- Bot check: montante raises the foe's average fear to ~0.5 vs ~0.05 for an arming sword.
- TODO: player fear is not modelled; crew morale in real battles (flee) should reuse `menace`.

## Technique styles (`src/cp/Technique.java`)
The same rules for all; each weapon gets a technique profile by kind (name/family/length): iai (katana, tachi, wakizashi), odachi, knife, point (rapier/smallsword/estoc), great sword, longsword, blunt, pole, draw cut (shamshir etc.), sabre.
- Quiet movement stays slow and exact; a decisive movement (cursor far from the blade) releases a burst of extra acceleration. Katana: burst x5, so a cut starts at once from rest; great sword burst x0.3 and low acceleration, it has to be swung up to speed.
- Also per style: top arm speed, wrist, time out of play after a stroke, stroke length for full power, force, cut vs thrust strength, lunge speed.
- `test/TechT.java` measures it: time for the tip to reach 90% of its peak after a cursor step: katana 0.07 s, longsword 0.08 s, montante 0.20 s.

## Contact, parry, bind, ward (update 27)
- Crossing blades: near-parallel blades slide (blow goes on). Otherwise defence strength (strong part near the hilt, ward, off-hand guard, stamina, not recovering, blade speed) vs attack strength (blow power, speed, stamina, leverage):
  r>1.25 clean parry (attacker stopped and recovering, parrier gets a riposte window, +20% force); 0.7..1.25 bind; below that the parry is beaten (blow goes on at 60%, parrier thrown off line).
- Bind: blades lock; the blade stays within 0.1 rad of the bound pose. Pressure = how far the mouse is from the locked blade. Winner is whoever presses harder with the stronger part and more stamina; at |s|>1 the loser's blade is borne aside (recovery 0.6 s) and the winner gets a riposte. Moving the mouse >0.8 rad lets go (a moment out of line). Max 1.6 s.
- Ward: blade held nearly still >0.25 s parries better and rests the arm.
- AI: parries by aiming at the foe's blade 65% along it, ripostes at once, presses in a bind and breaks off when losing.

## Tissue physics (Dec 2026, `src/cp/Tissue.java`)
A blade can cut through a person, and how far is worked out from energy, not from a fixed damage number. The blade and the arm behind it carry kinetic energy (weapon mass from family and length, tip speed in m/s, a thrust has the body behind it). The skin takes a puncture or cutting energy, every cm of muscle takes more (a rapier or dagger point goes in easier than a broad blade), a rib, the skull or a long bone takes a lump of it (a blade may slip between ribs; a long bone only counts when the blow is on its axis). When the energy is spent the blade stops: a bounce (skin not broken), a shallow cut, a stab that stays in, a stop on bone, or through-and-through. Output: depth, penetration 0..1 of the part's thickness, `dmgF` (damage multiplier on the weapon figures), `stuck` (seconds before the attacker frees his blade: his recovery), `knockF` (a pinned man is knocked less), wound size from depth. Used for any hit on the bone capsules (the drawn body or a ragdoll lying down), not for blunt weapons. A man on the ground is hit on his ragdoll bones, +30% damage. `TUNE_E` scales the energy so an ordinary good blow has dmgF about 1. Debug: `-Dcp.dbgtissue=true`. Not done yet: a second wound on the far side of a through-and-through, bone damage (broken ribs, cut tendons), heavy bleeding is intentionally absent.

### Bones inside the body (side view)
The blade's path meets simple bones, placed as they would be seen from the side: **ribs** in the upper 62% of the trunk, a band 1.2 cm thick every 3 cm (a thrust point of 0.8 to 1.5 cm hits one about half the time; a cut across the chest scrapes up to three; a point that lands on the edge of a rib slides off into the gap); the **spine** at the back of the trunk (0.82 of the depth), a vertebra every 4.5 cm with a softer disc between (a blow that cuts the spine drops the man: balance 0, legs useless); the **skull** (a glancing blow may slide off); and the long bones of the arms and legs, met when the blow is on their axis. A bone that is stopped but taken to 60% of its strength cracks; a bone passed is broken. Effects: broken ribs drain stamina and balance; a broken arm bone cripples that arm; a broken leg bone staggers or drops him; a glance costs the attacker a moment (`recoverT`). Code: `Tissue.blow` (obstacle list) and the hit code in `Crew`. Debug output (`-Dcp.dbgtissue`) shows ribs, GLANCE, FRACTURE, SPINE.

## Arm limits, turning, get-up, blade knocks, hit-stop (Dec 24)
* Shoulder range `Crew.SH_BACK` 1.7 .. `SH_FWD` 2.9 rad, wrist `WR_MAX` 1.55: the arm can no longer spin a full circle; a slash that goes right back stops at the limit.
* The captain turns about only when the cursor has been behind him a moment (0.09 s at rest, 0.4 s while the arm is busy in a stroke/recovery).
* Get-up: `getT` 2.4 s (crouch 62%, walking slowed), no blade until `getT` <= 0.9.
* Beaten/parried blades are knocked along the blow's direction, scaled by relative strength; `Crew.hitStop` freezes the duel for 20-90 ms on a landed blow (and 40 ms on a beaten blade).

## Lib packs (Dec 26)
`./packlibs.sh [outdir]` compiles and packs the game into six reproducible jars: `cp-fight` (the duel code that changes most, ~125 KB), `cp-core`, `cp-draw`, `cp-app`, `cp-yard`, `cp-sys`, plus `libs.txt` (sha1 + size). Only the jars that changed since the last pack are copied/printed, so only those need sending over the slow line. Classpath is `lib/*`, so the six jars just sit in `lib/` (delete the old single `cannonpool.jar` or stale classes could win). The old `pack.sh` is the picture-atlas packer.
