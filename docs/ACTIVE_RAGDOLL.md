# Always a ragdoll (plan, not built yet)

Goal: every fighter is a physics body all the time (hit by cannonballs, shoved, tripped, climbing with real forces), and still moves like a man.

Today: a fighter is a *puppet* (`FightPuppet`: planted feet, IK legs/arms, damped springs) and becomes a `Ragdoll` only when knocked down; the hand-over (settle / get-up) is where most of the "buggy and unhuman" moments live (pop to standing, x/y desync, ghost blade).

Staged way there (each step shippable and testable with `InvarT`):
1. **Done**: one source of truth for position while down; no blade while down; ground stops the blade; weight affects jump/climb.
2. **Ragdoll always exists, puppet drives it**: keep the 11-point `Ragdoll` alive while standing; the puppet pose becomes *target angles* of joint motors (PD controllers on each joint, stiffness scaled by strength and balance). Cannonballs/blows add impulses to the points; motors fight back, so small hits stagger and big ones topple. No hand-over any more: "knocked down" = motors go slack.
3. **Feet**: contact with floor by the ragdoll feet (friction, planted-foot constraints replace the step state machine), balance = centre of mass over the support polygon -> real stumbles.
4. **Get-up** = motor sequence (roll, hands, knees, stand) with the same physics, no snap.
5. **Climb/jump**: leg/arm motors + carried mass (weapons) in the body mass; strength sets motor torque limits (`Crew.str()`).
Risks: stability of the 11-point model at 60 Hz (needs substeps), the cursor-led sword arm must stay kinematic-ish (arm motors very stiff), cost on ships with many crew (activate full physics only near the action).
