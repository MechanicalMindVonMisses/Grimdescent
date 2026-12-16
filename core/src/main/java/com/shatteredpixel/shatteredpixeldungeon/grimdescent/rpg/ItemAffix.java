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

import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * Persistent RPG item attributes attached to equipable gear (Weapons, Armor, Rings, Artifacts).
 * Upscales Hero Max HP, Max Mana, Mana Regen, Skill Power, Crit Chance, and Cooldown Reduction,
 * and scales upward when the item is upgraded.
 */
public class ItemAffix implements Bundlable {

	private static final String KEY_HP    = "affix_hp";
	private static final String KEY_MP    = "affix_mp";
	private static final String KEY_REGEN = "affix_regen";
	private static final String KEY_SPWR  = "affix_spwr";
	private static final String KEY_CRIT  = "affix_crit";
	private static final String KEY_CDR   = "affix_cdr";

	public int baseHP;
	public int baseMana;
	public float baseManaRegen;
	public int baseSkillPowerPct;
	public int baseCritPct;
	public int cooldownReduction;

	public ItemAffix() {}

	public ItemAffix(int hp, int mana, float regen, int skillPowerPct, int critPct, int cdr) {
		this.baseHP = hp;
		this.baseMana = mana;
		this.baseManaRegen = regen;
		this.baseSkillPowerPct = skillPowerPct;
		this.baseCritPct = critPct;
		this.cooldownReduction = cdr;
	}

	public boolean isEmpty() {
		return baseHP <= 0 && baseMana <= 0 && baseManaRegen <= 0.001f
				&& baseSkillPowerPct <= 0 && baseCritPct <= 0 && cooldownReduction <= 0;
	}

	public int effectiveHP(int itemLevel) {
		if (baseHP <= 0) return 0;
		return baseHP + Math.max(0, itemLevel) * 3;
	}

	public int effectiveMana(int itemLevel) {
		if (baseMana <= 0) return 0;
		return baseMana + Math.max(0, itemLevel) * 4;
	}

	public float effectiveManaRegen(int itemLevel) {
		if (baseManaRegen <= 0f) return 0f;
		return baseManaRegen + Math.max(0, itemLevel) * 0.1f;
	}

	public int effectiveSkillPowerPct(int itemLevel) {
		if (baseSkillPowerPct <= 0) return 0;
		return baseSkillPowerPct + Math.max(0, itemLevel) * 4;
	}

	public int effectiveCritPct(int itemLevel) {
		if (baseCritPct <= 0) return 0;
		return baseCritPct + Math.max(0, itemLevel) * 2;
	}

	public int effectiveCdr() {
		return Math.max(0, cooldownReduction);
	}

	public String describe(int itemLevel) {
		if (isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		int hp = effectiveHP(itemLevel);
		int mp = effectiveMana(itemLevel);
		float rg = effectiveManaRegen(itemLevel);
		int sp = effectiveSkillPowerPct(itemLevel);
		int cr = effectiveCritPct(itemLevel);
		int cdr = effectiveCdr();

		if (hp > 0) appendStat(sb, "+" + hp + " Max HP");
		if (mp > 0) appendStat(sb, "+" + mp + " Max Mana");
		if (rg > 0.05f) appendStat(sb, String.format("+%.1f MP/turn", rg));
		if (sp > 0) appendStat(sb, "+" + sp + "% Skill Power");
		if (cr > 0) appendStat(sb, "+" + cr + "% Crit");
		if (cdr > 0) appendStat(sb, "-" + cdr + " Skill CD");
		return sb.toString();
	}

	private static void appendStat(StringBuilder sb, String part) {
		if (sb.length() > 0) sb.append(", ");
		sb.append(part);
	}

	/**
	 * Only gear that occupies an equipment slot can carry attributes. Thrown weapons and the
	 * Spirit Bow are used from the backpack/quickslots, so attributes on them would never apply.
	 */
	public static boolean supportsAffix(EquipableItem item) {
		return item != null && !(item instanceof MissileWeapon) && !(item instanceof SpiritBow);
	}

	/**
	 * Rolls balanced RPG attributes scaled to item category and tier.
	 */
	public static ItemAffix rollForItem(EquipableItem item) {
		if (!supportsAffix(item)) return new ItemAffix();

		int tier = 1;
		if (item instanceof MeleeWeapon) {
			tier = Math.max(1, ((MeleeWeapon) item).tier);
		} else if (item instanceof Armor) {
			tier = Math.max(1, ((Armor) item).tier);
		}

		if (item instanceof Armor) {
			int hp = 4 + tier * 3 + Random.Int(3);
			int mp = (tier >= 2 || Random.Int(2) == 0) ? (3 + tier * 2) : 0;
			int sp = tier >= 3 ? (4 + tier * 2) : 0;
			return new ItemAffix(hp, mp, 0f, sp, 0, 0);
		} else if (item instanceof Weapon) {
			int mp = 4 + tier * 2 + Random.Int(3);
			int sp = 5 + tier * 3;
			int crit = (tier >= 2 || Random.Int(2) == 0) ? (3 + tier) : 0;
			int hp = tier >= 3 ? (tier * 2) : 0;
			return new ItemAffix(hp, mp, 0f, sp, crit, 0);
		} else if (item instanceof Ring) {
			int roll = Random.Int(4);
			switch (roll) {
				case 0:
					return new ItemAffix(8 + Random.Int(5), 6 + Random.Int(5), 0f, 0, 0, 0);
				case 1:
					return new ItemAffix(0, 10 + Random.Int(7), 0.3f, 8, 0, 0);
				case 2:
					return new ItemAffix(4, 6, 0.2f, 10, 4, 0);
				default:
					return new ItemAffix(6, 8, 0.2f, 6, 0, 1);
			}
		} else if (item instanceof Artifact) {
			return new ItemAffix(4, 10, 0.3f, 10, 0, 0);
		} else {
			return new ItemAffix(4, 6, 0f, 5, 0, 0);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put(KEY_HP, baseHP);
		bundle.put(KEY_MP, baseMana);
		bundle.put(KEY_REGEN, baseManaRegen);
		bundle.put(KEY_SPWR, baseSkillPowerPct);
		bundle.put(KEY_CRIT, baseCritPct);
		bundle.put(KEY_CDR, cooldownReduction);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		baseHP = bundle.getInt(KEY_HP);
		baseMana = bundle.getInt(KEY_MP);
		baseManaRegen = bundle.getFloat(KEY_REGEN);
		baseSkillPowerPct = bundle.getInt(KEY_SPWR);
		baseCritPct = bundle.getInt(KEY_CRIT);
		cooldownReduction = bundle.getInt(KEY_CDR);
	}
}
