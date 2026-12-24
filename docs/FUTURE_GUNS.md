# Future guns and notes for the documentation (not built yet)

These are ideas the user wants kept in the documentation for later. Nothing here is in the game yet.

## Guns to add to the historical list (30+ guns)
- **Krupp cannons** (Krupp of Essen, the 1800s breech-loading steel guns, from the field gun to the giant exhibition and coastal guns). They go into the list of historical guns. Which models: to be chosen with the user (they will name the ones they want, with a reference photo or engraving for each, as with the other guns).
- **China's big mortar** (a very large Chinese mortar; the user does not remember the name). Possibly. The name and the exact gun to be confirmed with the user before anything is made. It would sit in the mortar category next to Mallet's mortar.

Rules that apply to every gun on this list (from the existing design): real weight with carriage, historical ammo only, loading by crane when a crew of 8 cannot lift the ball, art from a reference photo approved step by step, shown in the gun wiki as "?" until the story gives its plans, and available in the campaign only from its real date.

## Fight mode: the lunge (Dec 2026)
- **Cursor leads.** The cursor is no longer held inside the arm's reach. The arm points the blade at it as far as it goes, and the captain's feet carry him to it (walk, run when far). Switch back to the old limit with `-Dcp.oldcursor=true`.
- **A lunge is one thing, like the spear jab in Minecraft.** It starts from cursor SPEED only (a fast forward flick, any distance); slow movement never does. It is then spent: spamming does nothing. After it the fighter is back on his feet, a bit lower (lean floor 0.28) and 20% faster, until the cursor is back in the walk area (`Crew.WALK_AREA`, 1.3 body heights beyond the blade reach); then the next fast flick lunges again.
- Code: `Crew.lungeUsed`, `Crew.cursorDx`, `Crew.lungeT`; tests: `test/CursorT.java`.
