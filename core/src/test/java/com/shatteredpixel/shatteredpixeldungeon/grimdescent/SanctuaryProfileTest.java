package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.AltarBlessing;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.DarkContract;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.GothicRelic;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.SanctuaryProfile;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SanctuaryProfileTest {

	@Test
	void soulShardFormulaAndDarkContractMultipliersAreDeterministic() {
		SanctuaryProfile profile = new SanctuaryProfile();
		// (10 * 5) + (2 * 40) + (100 / 20) = 50 + 80 + 5 = 135
		assertEquals(135, profile.calculateRunSoulShards(10, 2, 100));
		assertEquals(1.00f, profile.getContractShardMultiplier(), 0.001f);

		profile.toggleContract(DarkContract.CREEPING_DREAD);
		assertEquals(1.25f, profile.getContractShardMultiplier(), 0.001f);
		assertEquals(Math.round(135 * 1.25f), profile.calculateRunSoulShards(10, 2, 100));

		profile.toggleContract(DarkContract.STARLESS_VAULT);
		profile.toggleContract(DarkContract.BLOOD_TAX);
		profile.toggleContract(DarkContract.RELENTLESS_ABYSS);
		assertEquals(2.00f, profile.getContractShardMultiplier(), 0.001f);
		assertEquals(270, profile.calculateRunSoulShards(10, 2, 100));
	}

	@Test
	void relicAndBlessingUnlocksSpendShardsSafely() {
		SanctuaryProfile profile = new SanctuaryProfile();
		assertFalse(profile.unlockRelic(GothicRelic.PLAGUE_CENSER));

		profile.addSoulShards(200);
		assertTrue(profile.unlockRelic(GothicRelic.PLAGUE_CENSER));
		assertEquals(140, profile.soulShards);
		assertTrue(profile.isRelicUnlocked(GothicRelic.PLAGUE_CENSER));
		// Duplicate unlock does not double charge
		assertFalse(profile.unlockRelic(GothicRelic.PLAGUE_CENSER));
		assertEquals(140, profile.soulShards);

		assertTrue(profile.unlockBlessing(AltarBlessing.PACT_OF_ASH));
		assertEquals(90, profile.soulShards);
		assertEquals(AltarBlessing.PACT_OF_ASH, profile.getActiveBlessing());
		// Toggling active blessing un-equips it
		profile.setActiveBlessing(AltarBlessing.PACT_OF_ASH);
		assertNull(profile.getActiveBlessing());
	}

	@Test
	void bundleRoundTripAndCorruptBundleRecovery() {
		SanctuaryProfile original = new SanctuaryProfile();
		original.addSoulShards(400);
		original.unlockRelic(GothicRelic.BONE_CHALICE);
		original.unlockRelic(GothicRelic.ASHEN_LANTERN);
		original.unlockBlessing(AltarBlessing.VEIL_OF_DUSK);
		original.toggleContract(DarkContract.BLOOD_TAX);
		original.equippedThemeId = "theme_bloodmoon";
		original.equippedFrameId = "supporter_inquisitor";
		original.setEquippedSkin(HeroClass.WARRIOR, "cursed_order");
		original.endlessUnlocked = true;

		Bundle bundle = new Bundle();
		original.storeInBundle(bundle);

		SanctuaryProfile restored = new SanctuaryProfile();
		restored.restoreFromBundle(bundle);

		assertEquals(original.soulShards, restored.soulShards);
		assertEquals(original.lifetimeSoulShards, restored.lifetimeSoulShards);
		assertTrue(restored.isRelicUnlocked(GothicRelic.BONE_CHALICE));
		assertTrue(restored.isRelicUnlocked(GothicRelic.ASHEN_LANTERN));
		assertEquals(AltarBlessing.VEIL_OF_DUSK, restored.getActiveBlessing());
		assertTrue(restored.isContractActive(DarkContract.BLOOD_TAX));
		assertEquals("theme_bloodmoon", restored.equippedThemeId);
		assertEquals("supporter_inquisitor", restored.equippedFrameId);
		assertEquals("cursed_order", restored.getEquippedSkin(HeroClass.WARRIOR));
		assertTrue(restored.endlessUnlocked);

		// Null / corrupt bundle cleanly resets to safe defaults without throwing
		restored.restoreFromBundle(null);
		assertEquals(0, restored.soulShards);
		assertEquals("default", restored.equippedThemeId);
	}
}
