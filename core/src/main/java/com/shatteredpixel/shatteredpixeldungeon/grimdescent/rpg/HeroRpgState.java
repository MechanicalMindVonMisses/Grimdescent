/*
 * Grimdescent — Dark-Gothic Roguelike
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

/**
 * Tracks Grimdescent's RPG leveling attributes, Mana pool, passive regeneration,
 * and active battle skill cooldowns for a Hero run.
 */
public class HeroRpgState implements Bundlable {

	public static final int SKILL_SLOTS = 3;
	public static final int STAT_POINTS_PER_LEVEL = 2;

	public enum Stat {
		VITALITY("Vitality", "VIT", "+6 Max HP & +5% Healing"),
		ARCANA("Arcana", "ARC", "+8 Max Mana, +0.25 MP/t & +8% Skill Power"),
		MIGHT("Might", "MGT", "+8% Physical Damage & +1 Accuracy"),
		HASTE("Haste", "HST", "-6% Skill Cooldown & +4% Crit/Evasion");

		public final String title;
		public final String shortName;
		public final String bonusSummary;

		Stat(String title, String shortName, String bonusSummary) {
			this.title = title;
			this.shortName = shortName;
			this.bonusSummary = bonusSummary;
		}
	}

	private static final String KEY_MANA         = "rpg_mana";
	private static final String KEY_MAX_MANA     = "rpg_max_mana";
	private static final String KEY_VIT          = "rpg_vit";
	private static final String KEY_ARC          = "rpg_arc";
	private static final String KEY_MGT          = "rpg_mgt";
	private static final String KEY_HST          = "rpg_hst";
	private static final String KEY_UNSPENT      = "rpg_unspent";
	private static final String KEY_COOLDOWNS    = "rpg_cooldowns";
	private static final String KEY_TURN_FRAC    = "rpg_turn_frac";
	private static final String KEY_SURGE_TURNS  = "rpg_mana_surge";

	private float mana = 30f;
	private int maxMana = 30;

	private int vitality = 0;
	private int arcana = 0;
	private int might = 0;
	private int haste = 0;
	private int unspentStatPoints = 0;

	private int[] cooldowns = new int[SKILL_SLOTS];
	private float turnAccumulator = 0f;
	private int manaSurgeTurns = 0;

	public void initForClass(HeroClass cls) {
		int base = baseManaForClass(cls);
		maxMana = base;
		mana = base;
		vitality = 0;
		arcana = 0;
		might = 0;
		haste = 0;
		unspentStatPoints = 0;
		cooldowns = new int[SKILL_SLOTS];
		turnAccumulator = 0f;
		manaSurgeTurns = 0;
	}

	public static int baseManaForClass(HeroClass cls) {
		if (cls == null) return 30;
		switch (cls) {
			case MAGE:
			case BLOODBINDER:
			case CLERIC:
			case PLAGUEBEARER:
				return 36;
			case WARRIOR:
				return 26;
			default:
				return 30;
		}
	}

	public static int manaPerLevelForClass(HeroClass cls) {
		if (cls == null) return 3;
		switch (cls) {
			case MAGE:
			case BLOODBINDER:
			case CLERIC:
			case PLAGUEBEARER:
				return 4;
			default:
				return 3;
		}
	}

	public static float baseRegenForClass(HeroClass cls) {
		if (cls == null) return 1.1f;
		switch (cls) {
			case MAGE:
			case BLOODBINDER:
			case CLERIC:
			case PLAGUEBEARER:
				return 1.25f;
			case WARRIOR:
				return 1.0f;
			default:
				return 1.1f;
		}
	}

	public int getMana() {
		return Math.max(0, Math.min(maxMana, (int) Math.floor(mana + 0.0001f)));
	}

	public float getManaExact() {
		return mana;
	}

	public int getMaxMana() {
		return Math.max(1, maxMana);
	}

	public int getVitality() { return vitality; }
	public int getArcana()   { return arcana; }
	public int getMight()    { return might; }
	public int getHaste()    { return haste; }
	public int getUnspentStatPoints() { return unspentStatPoints; }

	public int getStat(Stat stat) {
		switch (stat) {
			case VITALITY: return vitality;
			case ARCANA:   return arcana;
			case MIGHT:    return might;
			case HASTE:    return haste;
			default:       return 0;
		}
	}

	public int getSkillRank(int heroLevel) {
		if (heroLevel >= 12) return 4;
		if (heroLevel >= 8)  return 3;
		if (heroLevel >= 4)  return 2;
		return 1;
	}

	public void onLevelUp(int levelsGained) {
		if (levelsGained > 0) {
			unspentStatPoints += levelsGained * STAT_POINTS_PER_LEVEL;
			// Refresh a burst of Mana on level up
			restoreMana(Math.max(8, Math.round(maxMana * 0.35f)));
		}
	}

	public boolean allocateStat(Stat stat, Hero hero) {
		if (stat == null || unspentStatPoints <= 0) return false;
		unspentStatPoints--;
		switch (stat) {
			case VITALITY:
				vitality++;
				if (hero != null) hero.updateHT(true);
				break;
			case ARCANA:
				arcana++;
				if (hero != null) recomputeMaxMana(hero, true);
				break;
			case MIGHT:
				might++;
				break;
			case HASTE:
				haste++;
				break;
		}
		return true;
	}

	public void recomputeMaxMana(Hero hero, boolean boostCurrent) {
		int oldMax = maxMana;
		HeroClass cls = hero != null ? hero.heroClass : HeroClass.WARRIOR;
		int lvl = hero != null ? Math.max(1, hero.lvl) : 1;

		int computed = baseManaForClass(cls)
				+ (lvl - 1) * manaPerLevelForClass(cls)
				+ arcana * 8
				+ equippedManaBonus(hero);

		maxMana = Math.max(10, computed);
		if (boostCurrent && maxMana > oldMax) {
			mana = Math.min(maxMana, mana + (maxMana - oldMax));
		} else {
			mana = Math.min(maxMana, mana);
		}
	}

	public boolean canSpendMana(int cost) {
		return getMana() >= Math.max(0, cost);
	}

	public boolean spendMana(int cost) {
		int c = Math.max(0, cost);
		if (getMana() < c) return false;
		mana = Math.max(0f, mana - c);
		return true;
	}

	public int restoreMana(float amount) {
		if (amount <= 0f) return 0;
		int before = getMana();
		mana = Math.min(maxMana, mana + amount);
		return getMana() - before;
	}

	public void grantManaSurge(int turns) {
		manaSurgeTurns = Math.max(manaSurgeTurns, turns);
	}

	public int getManaSurgeTurns() {
		return manaSurgeTurns;
	}

	public int getCooldown(int slot) {
		if (slot < 0 || slot >= SKILL_SLOTS) return 0;
		return Math.max(0, cooldowns[slot]);
	}

	public boolean isOnCooldown(int slot) {
		return getCooldown(slot) > 0;
	}

	public void startCooldown(int slot, int turns) {
		if (slot < 0 || slot >= SKILL_SLOTS) return;
		cooldowns[slot] = Math.max(1, turns);
	}

	public int effectiveCooldown(Hero hero, int baseCooldown) {
		if (baseCooldown <= 0) return 0;
		float hasteMult = Math.max(0.55f, 1f - haste * 0.06f);
		int reduced = Math.round(baseCooldown * hasteMult) - equippedCdrBonus(hero);
		return Math.max(1, reduced);
	}

	/**
	 * Advances RPG mana regeneration and skill cooldown timers by hero time spent.
	 */
	public void onTimePassed(Hero hero, float timeSpent) {
		if (timeSpent <= 0f) return;

		float regenPerTurn = effectiveManaRegen(hero);
		if (manaSurgeTurns > 0) {
			regenPerTurn += 3.0f;
		}
		if (mana < maxMana) {
			mana = Math.min(maxMana, mana + regenPerTurn * timeSpent);
		}

		turnAccumulator += timeSpent;
		while (turnAccumulator >= 0.999f) {
			turnAccumulator -= 1f;
			for (int i = 0; i < SKILL_SLOTS; i++) {
				if (cooldowns[i] > 0) cooldowns[i]--;
			}
			if (manaSurgeTurns > 0) {
				manaSurgeTurns--;
			}
		}
	}

	public void onMeleeHit() {
		restoreMana(2f);
	}

	public void onEnemyKilled() {
		restoreMana(4f);
	}

	// ---- Computed RPG Combat Modifiers ----

	public int totalMaxHpBonus(Hero hero) {
		return vitality * 6 + equippedHpBonus(hero);
	}

	public float healingMultiplier() {
		return 1f + vitality * 0.05f;
	}

	public float effectiveManaRegen(Hero hero) {
		HeroClass cls = hero != null ? hero.heroClass : HeroClass.WARRIOR;
		return baseRegenForClass(cls) + arcana * 0.25f + equippedManaRegenBonus(hero);
	}

	public float skillPowerMultiplier(Hero hero) {
		int lvl = hero != null ? hero.lvl : 1;
		int rank = getSkillRank(lvl);
		float itemPct = equippedSkillPowerPct(hero) / 100f;
		return 1f + arcana * 0.08f + (rank - 1) * 0.15f + itemPct;
	}

	public float meleeDamageMultiplier() {
		return 1f + might * 0.08f;
	}

	public int accuracyBonus() {
		return might;
	}

	public float evasionMultiplier() {
		return 1f + haste * 0.04f;
	}

	public float critChance(Hero hero) {
		float total = haste * 0.04f + (equippedCritPct(hero) / 100f);
		return Math.min(0.60f, Math.max(0f, total));
	}

	// ---- Equipped Item Affix Aggregation ----

	public static int equippedHpBonus(Hero hero) {
		int sum = 0;
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix != null) sum += eq.rpgAffix.effectiveHP(eq.buffedLvl());
		}
		return sum;
	}

	public static int equippedManaBonus(Hero hero) {
		int sum = 0;
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix != null) sum += eq.rpgAffix.effectiveMana(eq.buffedLvl());
		}
		return sum;
	}

	public static float equippedManaRegenBonus(Hero hero) {
		float sum = 0f;
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix != null) sum += eq.rpgAffix.effectiveManaRegen(eq.buffedLvl());
		}
		return sum;
	}

	public static int equippedSkillPowerPct(Hero hero) {
		int sum = 0;
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix != null) sum += eq.rpgAffix.effectiveSkillPowerPct(eq.buffedLvl());
		}
		return sum;
	}

	public static int equippedCritPct(Hero hero) {
		int sum = 0;
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix != null) sum += eq.rpgAffix.effectiveCritPct(eq.buffedLvl());
		}
		return sum;
	}

	public static int equippedCdrBonus(Hero hero) {
		int sum = 0;
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix != null) sum += eq.rpgAffix.effectiveCdr();
		}
		return Math.min(2, sum);
	}

	/**
	 * Rolls attributes for any equipped gear that never had them (gear equipped through paths that
	 * bypass EquipableItem.execute, e.g. Duelist weapon swaps or saves from before the RPG update).
	 */
	public void ensureEquippedAffixes(Hero hero) {
		for (EquipableItem eq : equippedItems(hero)) {
			if (eq != null && eq.rpgAffix == null && ItemAffix.supportsAffix(eq)) {
				eq.ensureAffix();
			}
		}
	}

	private static EquipableItem[] equippedItems(Hero hero) {
		if (hero == null || hero.belongings == null) return new EquipableItem[0];
		return new EquipableItem[]{
				hero.belongings.weapon,
				hero.belongings.armor,
				hero.belongings.artifact,
				hero.belongings.misc,
				hero.belongings.ring
		};
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put(KEY_MANA, mana);
		bundle.put(KEY_MAX_MANA, maxMana);
		bundle.put(KEY_VIT, vitality);
		bundle.put(KEY_ARC, arcana);
		bundle.put(KEY_MGT, might);
		bundle.put(KEY_HST, haste);
		bundle.put(KEY_UNSPENT, unspentStatPoints);
		bundle.put(KEY_COOLDOWNS, cooldowns);
		bundle.put(KEY_TURN_FRAC, turnAccumulator);
		bundle.put(KEY_SURGE_TURNS, manaSurgeTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		mana = bundle.getFloat(KEY_MANA);
		maxMana = Math.max(10, bundle.getInt(KEY_MAX_MANA));
		vitality = bundle.getInt(KEY_VIT);
		arcana = bundle.getInt(KEY_ARC);
		might = bundle.getInt(KEY_MGT);
		haste = bundle.getInt(KEY_HST);
		unspentStatPoints = bundle.getInt(KEY_UNSPENT);
		int[] savedCd = bundle.getIntArray(KEY_COOLDOWNS);
		cooldowns = new int[SKILL_SLOTS];
		if (savedCd != null) {
			System.arraycopy(savedCd, 0, cooldowns, 0, Math.min(SKILL_SLOTS, savedCd.length));
		}
		turnAccumulator = bundle.getFloat(KEY_TURN_FRAC);
		manaSurgeTurns = bundle.getInt(KEY_SURGE_TURNS);
	}
}
