package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.BattleSkill;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.HeroRpgState;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.ItemAffix;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.VialOfAether;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class RpgBattleSystemTest {

	@Test
	void everyHeroClassHasThreeUniqueBattleSkillsWithManaAndCooldowns() {
		assertEquals(24, BattleSkill.values().length, "8 classes x 3 skills = 24 total skills");
		Set<String> titles = new HashSet<>();

		for (HeroClass cls : HeroClass.values()) {
			BattleSkill[] skills = BattleSkill.skillsFor(cls);
			assertEquals(3, skills.length, cls + " must have 3 active skills");
			for (int i = 0; i < 3; i++) {
				BattleSkill s = skills[i];
				assertNotNull(s, cls + " missing skill slot " + i);
				assertEquals(i, s.slotIndex);
				assertTrue(s.manaCost > 0, s.title + " must cost mana");
				assertTrue(s.baseCooldown > 0, s.title + " must have a cooldown");
				assertFalse(s.title.isEmpty());
				assertFalse(s.shortTag.isEmpty());
				assertFalse(s.description.isEmpty());
				assertTrue(titles.add(s.title), "Duplicate skill title: " + s.title);
			}
		}
	}

	@Test
	void manaSpendingCooldownTickingAndRegenWorkAccurately() {
		Hero hero = new Hero();
		hero.heroClass = HeroClass.BLOODBINDER;
		hero.rpgState.initForClass(HeroClass.BLOODBINDER);

		assertEquals(36, hero.rpgState.getMaxMana());
		assertEquals(36, hero.rpgState.getMana());

		assertTrue(hero.rpgState.spendMana(16));
		assertEquals(20, hero.rpgState.getMana());
		assertFalse(hero.rpgState.spendMana(25), "Must not allow spending more mana than available");

		hero.rpgState.startCooldown(0, 3);
		assertTrue(hero.rpgState.isOnCooldown(0));
		assertEquals(3, hero.rpgState.getCooldown(0));

		// Advance 2 hero turns
		hero.rpgState.onTimePassed(hero, 1f);
		assertEquals(2, hero.rpgState.getCooldown(0));
		hero.rpgState.onTimePassed(hero, 1f);
		assertEquals(1, hero.rpgState.getCooldown(0));
		assertTrue(hero.rpgState.getMana() > 20, "Mana should passively regenerate over turns");

		// 3rd turn clears cooldown
		hero.rpgState.onTimePassed(hero, 1f);
		assertFalse(hero.rpgState.isOnCooldown(0));
		assertEquals(0, hero.rpgState.getCooldown(0));
	}

	@Test
	void levelUpAwardsStatPointsAndAttributesScaleStats() {
		Hero hero = new Hero();
		hero.heroClass = HeroClass.WARRIOR;
		hero.rpgState.initForClass(HeroClass.WARRIOR);
		hero.syncRpgStats(true);

		int baseHT = hero.HT;
		int baseMaxMana = hero.rpgState.getMaxMana();

		hero.rpgState.onLevelUp(2);
		assertEquals(4, hero.rpgState.getUnspentStatPoints());

		assertTrue(hero.rpgState.allocateStat(HeroRpgState.Stat.VITALITY, hero));
		assertEquals(baseHT + 6, hero.HT);

		assertTrue(hero.rpgState.allocateStat(HeroRpgState.Stat.ARCANA, hero));
		assertEquals(baseMaxMana + 8, hero.rpgState.getMaxMana());
		assertTrue(hero.rpgState.skillPowerMultiplier(hero) > 1.07f);

		assertTrue(hero.rpgState.allocateStat(HeroRpgState.Stat.MIGHT, hero));
		assertTrue(hero.rpgState.meleeDamageMultiplier() > 1.07f);
		assertEquals(1, hero.rpgState.accuracyBonus());

		assertTrue(hero.rpgState.allocateStat(HeroRpgState.Stat.HASTE, hero));
		assertTrue(hero.rpgState.critChance(hero) >= 0.04f);
		assertEquals(0, hero.rpgState.getUnspentStatPoints());
		assertFalse(hero.rpgState.allocateStat(HeroRpgState.Stat.HASTE, hero));

		assertEquals(1, hero.rpgState.getSkillRank(1));
		assertEquals(2, hero.rpgState.getSkillRank(4));
		assertEquals(3, hero.rpgState.getSkillRank(8));
		assertEquals(4, hero.rpgState.getSkillRank(12));
	}

	@Test
	void equippedItemAffixesUpscaleHpAndManaAndScaleWithUpgrades() {
		Hero hero = new Hero();
		hero.heroClass = HeroClass.MAGE;
		hero.rpgState.initForClass(HeroClass.MAGE);

		ClothArmor armor = new ClothArmor();
		armor.rpgAffix = new ItemAffix(6, 4, 0f, 0, 0, 0);
		WornShortsword sword = new WornShortsword();
		sword.rpgAffix = new ItemAffix(0, 8, 0.2f, 10, 5, 1);

		hero.belongings.armor = armor;
		hero.belongings.weapon = sword;
		hero.syncRpgStats(true);

		assertEquals(26, hero.HT, "20 base + 6 armor HP affix");
		assertEquals(48, hero.rpgState.getMaxMana(), "36 base + 4 armor + 8 weapon MP affix");
		assertEquals(6, hero.rpgState.effectiveCooldown(hero, 7), "1 CDR from weapon reduces 7t -> 6t");

		// Upgrade armor +2 levels -> +6 additional HP (+3/lvl) and +8 additional Mana (+4/lvl)
		armor.level(2);
		hero.syncRpgStats(true);
		assertEquals(32, hero.HT);
		assertEquals(56, hero.rpgState.getMaxMana());

		String desc = armor.rpgAffix.describe(2);
		assertTrue(desc.contains("+12 Max HP"), desc);
		assertTrue(desc.contains("+12 Max Mana"), desc);
	}

	@Test
	void rpgStateAndItemAffixRoundTripThroughBundleAndVialOfAetherHasValidAction() {
		HeroRpgState orig = new HeroRpgState();
		orig.initForClass(HeroClass.PLAGUEBEARER);
		orig.onLevelUp(1);
		orig.allocateStat(HeroRpgState.Stat.ARCANA, null);
		orig.spendMana(10);
		orig.startCooldown(1, 4);

		Bundle b = new Bundle();
		orig.storeInBundle(b);
		HeroRpgState restored = new HeroRpgState();
		restored.restoreFromBundle(b);

		assertEquals(orig.getMana(), restored.getMana());
		assertEquals(orig.getArcana(), restored.getArcana());
		assertEquals(orig.getUnspentStatPoints(), restored.getUnspentStatPoints());
		assertEquals(4, restored.getCooldown(1));

		ItemAffix aff = new ItemAffix(8, 12, 0.3f, 10, 4, 1);
		Bundle ab = new Bundle();
		aff.storeInBundle(ab);
		ItemAffix affRestored = new ItemAffix();
		affRestored.restoreFromBundle(ab);
		assertEquals(8, affRestored.baseHP);
		assertEquals(12, affRestored.baseMana);
		assertEquals(1, affRestored.cooldownReduction);

		VialOfAether vial = new VialOfAether();
		assertEquals("DRINK", vial.actionName(VialOfAether.AC_DRINK, null));
		assertFalse(vial.desc().contains("NO TEXT FOUND"));
	}

	@Test
	void sanctuaryMaxHpPenaltySurvivesStatResyncAndSaveRestore() {
		Hero hero = new Hero();
		hero.heroClass = HeroClass.WARRIOR;
		Talent.initClassTalents(hero);
		hero.rpgState.initForClass(HeroClass.WARRIOR);
		hero.syncRpgStats(true);
		assertEquals(20, hero.HT);

		// Pact of Ash style -15% Max HP penalty
		hero.sanctuaryHTMult *= 0.85f;
		hero.updateHT(false);
		hero.HP = hero.HT;
		assertEquals(17, hero.HT);

		// Equipment / stat resyncs (which run every hero turn) must keep the penalty
		hero.syncRpgStats(false);
		assertEquals(17, hero.HT, "Sanctuary penalty must not be wiped by an RPG stat resync");
		hero.rpgState.onLevelUp(1);
		hero.rpgState.allocateStat(HeroRpgState.Stat.VITALITY, hero);
		assertEquals(Math.round(26 * 0.85f), hero.HT, "Vitality HP is added before the Sanctuary multiplier");

		Bundle b = new Bundle();
		hero.storeInBundle(b);
		Hero restored = new Hero();
		restored.restoreFromBundle(b);
		restored.updateHT(false);
		assertEquals(0.85f, restored.sanctuaryHTMult, 0.0001f);
		assertEquals(hero.HT, restored.HT);
	}

	@Test
	void thrownWeaponsNeverCarryItemAttributes() {
		ThrowingKnife knife = new ThrowingKnife();
		assertFalse(ItemAffix.supportsAffix(knife));
		assertTrue(ItemAffix.rollForItem(knife).isEmpty(), "Thrown weapons never occupy a slot, so attributes would never apply");
		assertTrue(ItemAffix.supportsAffix(new WornShortsword()));
		assertTrue(ItemAffix.supportsAffix(new ClothArmor()));
		assertFalse(ItemAffix.rollForItem(new ClothArmor()).isEmpty());
	}

	@Test
	void heroSpendTicksCooldownAndManaSurgeExactlyOncePerTurn() {
		Hero hero = new Hero();
		hero.heroClass = HeroClass.BLOODBINDER;
		hero.rpgState.initForClass(HeroClass.BLOODBINDER);
		hero.rpgState.startCooldown(1, 5);
		hero.rpgState.grantManaSurge(3);

		hero.spend(1f);
		assertEquals(4, hero.rpgState.getCooldown(1), "1-turn hero.spend must tick cooldown by exactly 1, not 2");
		assertEquals(2, hero.rpgState.getManaSurgeTurns(), "1-turn hero.spend must tick mana surge by exactly 1");

		hero.spendConstant(1f);
		assertEquals(3, hero.rpgState.getCooldown(1));
		assertEquals(1, hero.rpgState.getManaSurgeTurns());
	}
}
