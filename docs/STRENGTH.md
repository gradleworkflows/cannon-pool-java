# Strength (might)

Every fighter has a strength multiplier `Crew.str()` (1.0 = untrained, `Roster.STR_CAP` = 3.0 at the very top).

* **Trained by** `Crew.labor(w)`: fighting hits (0.15), kegs (0.6), plugging leaks (0.8), gun/heavy work (0.3). Saved per sailor (`brawn`) and for the captain (`captainBrawn`) in the roster JSON.
* **Curve**: `might = 1 - exp(-brawn / BRAWN_SCALE)` (BRAWN_SCALE 300); `str = 1 + (CAP-1)·might`. Strangers (no roster entry) get 1.0–1.6 from their skill.
* **Effects**: blow force ×str^0.7, blade speed into the tissue model ×str^0.35, arm tires slower ÷str^0.4, heavy weapons handle a little quicker (up to ×1.25), knock-back cap ×str^0.5 and a strong target resists knock-back ÷str^0.6.
* **Tiers** (`Crew.strTier()`, 0..5 = `Roster.TIERS`) are for the art: stronger-looking bodies (broader shoulders/arms, scaled), several variants per tier, based on real labour work. Not drawn yet: today only the number exists.
* Tune: `Roster.BRAWN_SCALE`, `STR_CAP`, the `labor()` amounts. Test: `./build.sh StrT`.
