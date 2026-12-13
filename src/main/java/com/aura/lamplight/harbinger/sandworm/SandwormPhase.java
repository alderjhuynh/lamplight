package com.aura.lamplight.harbinger.sandworm;

/**
 * Coarse behaviour state of the Sandworm. Only the first two exist today.
 *
 * <p>TODO(AI): add phases as the fight is built, e.g. BURROWED (tunnelling beneath the target, head hidden),
 * LUNGING (breaching to bite), ENRAGED (below a health threshold or at high omen levels), DYING (a longer
 * death sequence than the vanilla 20 ticks).
 */
public enum SandwormPhase {
	/** Rising out of the ground; invulnerable and not yet acting. */
	EMERGING,
	/** Fully emerged. */
	ACTIVE
}
