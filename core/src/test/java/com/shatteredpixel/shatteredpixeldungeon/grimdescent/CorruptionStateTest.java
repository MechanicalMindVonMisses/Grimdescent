package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.CorruptionState;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CorruptionStateTest {

	@Test
	void tierBoundariesAndMultipliersMatchSpec() {
		CorruptionState state = new CorruptionState(0);
		assertEquals(CorruptionState.Tier.LUCID, state.currentTier());
		assertEquals(1.00f, state.outgoingDamageMultiplier(), 0.001f);
		assertEquals(1.00f, state.incomingDamageMultiplier(), 0.001f);
		assertEquals(0, state.visionPenalty());

		assertFalse(state.add(24));
		assertEquals(CorruptionState.Tier.LUCID, state.currentTier());

		assertTrue(state.add(1)); // 25 -> TAINTED
		assertEquals(CorruptionState.Tier.TAINTED, state.currentTier());
		assertEquals(1.12f, state.outgoingDamageMultiplier(), 0.001f);
		assertEquals(1.00f, state.incomingDamageMultiplier(), 0.001f);
		assertEquals(1, state.visionPenalty());

		assertFalse(state.add(24)); // 49 -> still TAINTED
		assertEquals(CorruptionState.Tier.TAINTED, state.currentTier());

		assertTrue(state.add(1)); // 50 -> AFFLICTED
		assertEquals(CorruptionState.Tier.AFFLICTED, state.currentTier());
		assertEquals(1.25f, state.outgoingDamageMultiplier(), 0.001f);
		assertEquals(1.12f, state.incomingDamageMultiplier(), 0.001f);
		assertEquals(0.10f, state.lifeLeechChance(), 0.001f);
		assertEquals(1, state.visionPenalty());

		assertFalse(state.add(24)); // 74 -> still AFFLICTED
		assertEquals(CorruptionState.Tier.AFFLICTED, state.currentTier());

		assertTrue(state.add(1)); // 75 -> ABYSS_TOUCHED
		assertEquals(CorruptionState.Tier.ABYSS_TOUCHED, state.currentTier());
		assertEquals(1.40f, state.outgoingDamageMultiplier(), 0.001f);
		assertEquals(1.25f, state.incomingDamageMultiplier(), 0.001f);
		assertEquals(0.18f, state.lifeLeechChance(), 0.001f);
		assertEquals(2, state.visionPenalty());

		state.add(50); // clamps to 100
		assertEquals(100, state.getValue());
		assertTrue(state.isAtMaxCorruption());
	}

	@Test
	void clarityImmunityBlocksGainButAllowsPurge() {
		CorruptionState state = new CorruptionState(40);
		state.grantClarityImmunity(15);
		assertTrue(state.isClarityImmune());

		assertFalse(state.add(20));
		assertEquals(40, state.getValue());

		assertTrue(state.purge(35)); // 40 -> 5 (TAINTED -> LUCID)
		assertEquals(5, state.getValue());
		assertEquals(CorruptionState.Tier.LUCID, state.currentTier());

		// Clamp at 0
		state.purge(50);
		assertEquals(0, state.getValue());

		for (int i = 0; i < 15; i++) {
			state.tickTurn();
		}
		assertFalse(state.isClarityImmune());
		assertTrue(state.add(30));
		assertEquals(30, state.getValue());
	}

	@Test
	void highCorruptionTurnsAndStalkerCooldownTrackProperly() {
		CorruptionState state = new CorruptionState(80);
		assertFalse(state.canTriggerStalker());
		for (int i = 0; i < CorruptionState.DEFAULT_STALKER_COOLDOWN; i++) {
			state.tickTurn();
		}
		assertEquals(CorruptionState.DEFAULT_STALKER_COOLDOWN, state.getHighCorruptionTurns());
		assertTrue(state.canTriggerStalker());
		state.resetStalkerCooldown();
		assertFalse(state.canTriggerStalker());
	}

	@Test
	void bundleRoundTripPreservesAllFields() {
		CorruptionState original = new CorruptionState(63);
		original.grantClarityImmunity(7);
		original.tickTurn();
		original.tickTurn();

		Bundle bundle = new Bundle();
		original.storeInBundle(bundle);

		CorruptionState restored = new CorruptionState();
		restored.restoreFromBundle(bundle);

		assertEquals(original.getValue(), restored.getValue());
		assertEquals(original.getClarityImmunityTurns(), restored.getClarityImmunityTurns());
		assertEquals(original.getHighCorruptionTurns(), restored.getHighCorruptionTurns());
		assertEquals(original.getStalkerCooldown(), restored.getStalkerCooldown());
		assertEquals(original.currentTier(), restored.currentTier());
	}
}
