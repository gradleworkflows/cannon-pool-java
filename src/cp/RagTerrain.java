package cp;

/** what a ragdoll stands on: the ship (RagGround) or the flat floor of a duel ring (FlatGround) */
interface RagTerrain extends Ragdoll.Terrain { void prep(Ragdoll rd); }
